# Cause tracking audit (api-12, MC 1.21.1)

Lens: whether events carry the right `Cause` and `EventContext`. Tree: `audit/events-cause-tracking` at `99127b534d`
(tip of `fix/dispenser-drop-item-event`). All paths are relative to the worktree; API paths are under `SpongeAPI/`.

How causes get built here, since every finding depends on it:

- A phase registers its frame modifier as a pending provider when it switches in, if `shouldProvideModifiers`
  allows it (`PhaseTracker.java:346-348`). The first access to the cause stack afterwards pushes one frame per pending
  provider (`PhaseTracker.checkProviders`, `PhaseTracker.java:779-797`). `PhaseContext.close()` pops that frame
  *after* `completePhase` has unwound the phase (`PhaseContext.java:326-335`).
- Captured transactions turn into events while the phase unwinds. Each event's cause is taken in
  `TransactionalCaptureSupplier.generateEventForTransaction` (`TransactionalCaptureSupplier.java:305-316`): the
  phase frames, plus the transaction's own frame mutator (`ChangeBlock` adds only CREATOR/NOTIFIER,
  `ChangeBlock.java:118-122`), plus the parent event for side effects.
- Consequence: a cause frame that a mixin pushes around a vanilla call is gone by the time the phase unwinds.
  Only phase frames and transaction mutators reach the events built from captures. CT-03 is this failure.

---

### CT-01: Fluid ticks never push their LocatableBlock, so liquid flow and lava fire are rooted in the world
- Severity: high / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `ChangeBlockEvent.All` (liquid spread, liquid decay, lava igniting blocks), `SpawnEntityEvent` and
  `NotifyNeighborBlockEvent` children of fluid ticks
- Context: protection plugins stop water and lava crossing claim borders, and lava setting fire inside a claim, by
  reading the source block from `cause.first(LocatableBlock.class)`. Logging and rollback plugins attribute flows
  the same way. This change is the most frequent one on most servers.
- History: stable-7 disabled frame modifiers for `BlockDynamicLiquid` for performance (`4c6318b8d4`, 2019). It made
  up for that with dedicated liquid events that pushed the `LocatableBlock` and `LIQUID_FLOW`/`LIQUID_MIX`/`LIQUID_BREAK`
  (stable-7 `BlockDynamicLiquidMixin`, `SpongeCommonEventFactory.callChangeBlockEventModifyLiquid*`). The 1.16 port
  dropped those events and let the generic capture throw liquid changes. `39376839d0` (2020, "Enable tracking for
  FluidState ticks") then copied `providesModifier = !(block instanceof LiquidBlock)` into the new
  `FluidTickContext`, which turns off the source push for every fluid tick. #2320 (closed, stable-7) reported the
  same missing context. **`a1e3d93a67` ("fix missing cause/context on fluid flow events", 2025-03-23) fixed
  `FluidTickContext` on api-14+, but it was never merged into api-12.** Even there, `BlockTickContext` still turns
  modifiers off for `LiquidBlock`.
- Current behavior: `TrackingUtil.updateTickFluid` (`TrackingUtil.java:203-238`) and `randomTickFluid`
  (`TrackingUtil.java:280-316`) set `source(locatable)`, where `locatable` is built from
  `fluidState.createLegacyBlock()`, which is always a `LiquidBlock`. `FluidTickContext.source` then sets
  `providesModifier = false` (`FluidTickContext.java:53`), `FluidTickPhaseState.shouldProvideModifiers` returns it
  (`FluidTickPhaseState.java:54-56`), and `PhaseTracker.switchToPhase` skips the provider (`PhaseTracker.java:346`).
  As a result `LOCATION_MODIFIER` (`LocationBasedTickPhaseState.java:54-58`) never runs. Lava also random-ticks
  through the block path (vanilla `LiquidBlock.randomTick` delegates to `FluidState.randomTick`, and
  `ServerLevel.tickChunk` calls both). That path builds a `BlockTickContext` with `providesModifier = false`
  (`BlockTickContext.java:54`). The only frames left are WORLD_TICK, which pushes the `ServerLevel`
  (`WorldTickState.java:43-49`), and SERVER_TICK. A `ChangeBlockEvent.All` for flowing water is therefore rooted in
  the `ServerWorld`, carries CREATOR/NOTIFIER from `ChangeBlock`'s mutator, and has no `LocatableBlock` in its cause.
- Expected behavior: the root is the `LocatableBlock` of the ticking fluid, as for every other block tick and as
  stable-7 had.
- Suggested fix: cherry-pick `a1e3d93a67` (`FluidTickContext.java:53` → `true`). Also set
  `BlockTickContext.java:54` to `true`, or remove `providesModifier` from both contexts and from
  `Block/FluidTickPhaseState.shouldProvideModifiers`. Lazy providers already avoid the cost of frames that are never
  read, which is what the 2019 optimisation was for.
- Test idea: a structure with a water source above an air drop. Listen to `ChangeBlockEvent.All` where a transaction
  places water at the drop, and assert `cause().first(LocatableBlock.class)` is present and is water. Today
  `cause().root()` is the `ServerWorld`. Add a second case with lava next to planks, random ticks forced, asserting the
  fire's `ChangeBlockEvent.All` has the lava as a `LocatableBlock`.

### CT-02: A SPAWN_TYPE supplied by a plugin is always overwritten by the phase's guess
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `SpawnEntityEvent.Pre`, `SpawnEntityEvent`, `DropItemEvent.*` for entities that plugins spawn
  through `ServerWorld#spawnEntity`/`spawnEntities`
- Context: the API makes SPAWN_TYPE the plugin's job. `AbstractSpawnEntityEvent.init` throws if it is absent
  (`SpongeAPI/.../event/impl/entity/AbstractSpawnEntityEvent.java:33-37`), and `ArchetypeVolume` adds it before
  applying entities (`SpongeAPI/.../volume/archetype/ArchetypeVolume.java:120`). Spawn-limiting, anti-farm and
  logging plugins filter on it, and a plugin that spawns NPCs tags them `PLUGIN` or `CUSTOM` so others leave them
  alone.
- History: the api-8 transaction rewrite (`03c8b31c64`, 2020, "Remove legacy entity spawn hooks") moved spawn type
  deduction into `IPhaseState.getSpawnTypeForTransaction` and stamped the result unconditionally. Only the volume
  stream path reads the existing context (`SpongeVolumeStream.java:267`, `VolumeStreamApplicationState.java:67-72`).
- Current behavior: `LevelAccessorMixin_API.spawnEntity` (`:160-162`) calls `addFreshEntity`, which reaches
  `ServerLevelMixin_Tracker.tracker$throwPreEventAndRecord` (`ServerLevelMixin_Tracker.java:629-660`). It pushes a
  frame and calls `addContext(SPAWN_TYPE, current.getSpawnTypeForTransaction(entityIn))` (`:648`), which replaces
  whatever the plugin set. It then logs `SpawnEntityTransaction` with the same deduction
  (`TransactionSink.java:223-225`), and the transaction's mutator adds it again when the event is built
  (`SpawnEntityTransaction.java:71-81`). Plugin phases (`BasicPluginState`, `ScheduledTaskPhaseState`,
  `EventListenerPhaseState`, the implicit PLUGIN phase from `apiAccess().pushCauseFrame()`, `PhaseTracker.java:602-604`)
  don't override the deduction, so the type becomes `PASSIVE`, or `DROPPED_ITEM` for items
  (`IPhaseState.java:365-370`). Inside a command it becomes `PLACEMENT` (`CommandState.java:105-110`).
- Expected behavior: a SPAWN_TYPE added after the phase started wins. Plugin phases default to `SpawnTypes.PLUGIN`
  when nothing is set.
- Suggested fix: in `TransactionSink.logEntitySpawn` and `tracker$throwPreEventAndRecord`, take
  `PhaseTracker.SERVER.context(SPAWN_TYPE)` when the current state is a `PluginPhaseState`, the same rule
  `VolumeStreamApplicationState` applies, and fall back to `SpawnTypes.PLUGIN`. Store the result in the transaction as
  today, so a context popped before unwind can't change it.
- Test idea: inside `Sponge.server().causeStackManager().pushCauseFrame()`, add `SPAWN_TYPE = CUSTOM` and call
  `world.spawnEntity(pig)`. Assert that both `SpawnEntityEvent.Pre` and `SpawnEntityEvent` carry `CUSTOM`. Today both
  carry `PASSIVE`.

### CT-03: The block break's ChangeBlockEvent.All loses InteractBlockEvent.Primary.Finish, and its root depends on how fast the block broke
- Severity: medium / Confidence: verified (packet paths), likely (the delayed lag-compensation path) / Platforms: all
  / Fix scale: small
- Events affected: `ChangeBlockEvent.All`, `DropItemEvent.Destruct`, `SpawnEntityEvent` (XP), `NotifyNeighborBlockEvent`
  from a player breaking a block
- Context: placement is rooted in `InteractBlockEvent.Secondary`, and the maintainer's own `GrowthGameTests`
  (`src/gametest/.../GrowthGameTests.java:85-92,146-148`) asserts that the root is "the player's interaction".
  Breaking should follow the same rule. Protection and logging plugins key the break on the Finish event or on the
  player.
- History: `d1a756c923` (2025-01-29, "Push InteractBlockEvent.Primary to a cause frame") pushed the Primary event
  inside the PLAYER_INTERACT phase, so it reached the break's unwind. `b7db3b5a84` (2025-07-31, "Fix
  InteractBlockEvent.Primary.Finish not accounting for lag compensation") moved Finish into a `destroyBlock` wrapper
  with its own short-lived frame. Since then STOP_DESTROY passes `event = null` into the phase. Still the same on
  api-14 and api-21.
- Current behavior: `ServerGamePacketListenerImplMixin.impl$callInteractBlockPrimaryEvent`
  (`ServerGamePacketListenerImplMixin.java:420-460`) opens a frame and the PLAYER_INTERACT phase, and pushes the
  Primary event only for START/ABORT (`:446-454`). `ServerPlayerGameModeMixin.impl$onDestroyBlock`
  (`ServerPlayerGameModeMixin.java:112-128`) pushes the player, USED_ITEM, BLOCK_HIT and `Primary.Finish` into a
  frame that closes when `destroyBlock` returns (`:125-126`). The broken block, its drops and its XP are captured by
  PLAYER_INTERACT, which only unwinds after that frame has closed. Result:
  - Survival break (START, then STOP later): root `ServerPlayer`, and Finish is absent from the cause.
  - Instant or creative break (START destroys): root `InteractBlockEvent.Primary.Start`.
  - Lag-compensated delayed destroy (`ServerPlayerGameMode.tick`, wrapped at `ServerPlayerGameModeMixin.java:102-110`)
    runs in the player's ENTITY tick: root `ServerPlayer`, with no USED_ITEM and no BLOCK_HIT.
  - Every case: the `SpawnEntityEvent.Pre` for the drops fires inside the Finish frame and is rooted in Finish, while
    the matching `DropItemEvent.Destruct` is not.
- Expected behavior: every player break unwinds with `InteractBlockEvent.Primary.Finish` as the root, plus that
  frame's USED_ITEM, USED_HAND and BLOCK_HIT. This matches the placement path and the bone meal test.
- Suggested fix: in `impl$onDestroyBlock`, open a `PlayerPhase.State.PLAYER_INTERACT` context inside the frame (as
  `ServerPlayerGameModeMixin_Tracker.impl$wrapItemUse` does at `:122-131`), push the Finish event after
  `buildAndSwitch`, and let that context unwind the destroy. Drop the event push at
  `ServerGamePacketListenerImplMixin.java:450-453`, or keep it as a secondary cause beneath. Finish is the decider: a
  cancelled Finish stops the destroy, so the parent relation stays the right way round.
- Test idea: a survival mock player sends START_DESTROY on dirt with an empty hand, waits about 15 ticks, then sends
  STOP_DESTROY (both through `PacketPhaseUtil.onProcessPacket`, as `GrowthGameTests` does). Assert that the dirt's
  `ChangeBlockEvent.All` has `cause().root() instanceof InteractBlockEvent.Primary.Finish`. Today the root is the
  `ServerPlayer`. Repeat with a creative player and compare roots.

### CT-04: Every event thrown while a command runs is rooted in the CommandMapping, and vanilla commands carry the "minecraft" PluginContainer
- Severity: medium / Confidence: verified (root), likely (the minecraft container for vanilla commands) / Platforms:
  all / Fix scale: small
- Events affected: everything captured in the COMMAND phase, such as `ChangeBlockEvent.All` from
  `/setblock`/`/fill`/`/clone`, `SpawnEntityEvent` from `/summon`, `DamageEntityEvent` from `/kill`, and
  `MoveEntityEvent` from `/tp`. Also events from plugin command executors.
- Context: plugins treat `cause.root()` as the actor. With the mapping as root, a player's `/fill` stops looking like
  the player's action. `cause.first(PluginContainer.class)` is how plugins recognise plugin-made changes, and it now
  returns `minecraft` for vanilla commands.
- History: `42ab7b0a6e` (2021-07-29, "Add CommandMapping to the cause for events trigged by commands") pushed the
  mapping in the COMMAND phase modifier. `74b9faa82f` (2025-03-21) added `mapping.plugin()` beneath it. Both run
  lazily, above the dispatcher frame that holds the command source. `ExecuteCommandEvent.Pre/Post` use the
  `CommandCause` built before that (`SpongeCommandDispatcher.java:143,162`), so they stay rooted in the player and
  disagree with the events in between. Unchanged on api-21.
- Current behavior: `SpongeCommandDispatcher.java:139-160` and `ExecuteCommandMixin.java:73-91` push a frame, push
  the source through `bridge$updateFrameFromCommandSource` (`CommandSourceBridge.java:33-36`), then enter COMMAND.
  When its provider frame materializes, `CommandState.COMMAND_MODIFIER` pushes the plugin and then the mapping
  (`CommandState.java:50-56`). `pushCause` adds at the head (`PhaseTracker.java:530`), so the stack reads
  `[CommandMapping, PluginContainer, ServerPlayer, ...]`. Vanilla commands are registered under the minecraft plugin
  (`CommandsMixin.java:100-106`, `BrigadierCommandRegistrar.java:94`).
- Expected behavior: the command source stays the root. The mapping, and the owning plugin if kept at all, sit
  behind it as secondary causes.
- Suggested fix: resolve the mapping before `bridge$updateFrameFromCommandSource(frame)` and push it (and
  optionally its plugin) into the dispatcher frame first, then remove the pushes from `CommandState`. Consider not
  pushing the owning plugin of vanilla commands.
- Test idea: a mock op player runs `setblock <pos> stone` through `Sponge.server().commandManager().process(...)`.
  Assert that the `ChangeBlockEvent.All` has `root() instanceof ServerPlayer`, and that `first(PluginContainer)` is
  empty for a vanilla command. Today the root is `CommandMapping` and the container is `minecraft`.

### CT-05: PLAYER_INTERACT never forwards to its packet state, so spawn eggs, placed entities and mined XP spawn as PASSIVE
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `SpawnEntityEvent(.Pre)` for spawn eggs used on blocks, armor stands, boats, minecarts, end crystals
  and item frames placed with `useOn`, and XP orbs from mining
- Context: spawn-egg limits and anti-farm plugins filter on `SPAWN_EGG`, `PLACEMENT` and `EXPERIENCE`.
- History: `491e5c4f5b` (2025-01-13, "Fix Open & Close inventory events") wrapped `ServerPlayerGameMode.useItemOn` in
  PLAYER_INTERACT. `d1a756c923` did the same for block-break actions. Spawns stopped going through
  `PlaceBlockPacketState`, which returned `SPAWN_EGG`/`PLACEMENT`. `56143923ab` (2026-02-19) added
  `PlayerInteractContext.parentContext(...)` and a forwarding `getSpawnTypeForTransaction`, but nothing ever calls
  `parentContext` (checked on api-12, api-14 and api-21).
- Current behavior: PLAYER_INTERACT is entered at `ServerPlayerGameModeMixin_Tracker.java:122-127` and
  `ServerGamePacketListenerImplMixin.java:446-450` without `parentContext`. `PlayerInteractPhase.getSpawnTypeForTransaction`
  (`PlayerInteractPhase.java:102-110`) finds `forwardContext() == null` and falls back to `IPhaseState.java:365-370`:
  `DROPPED_ITEM` for items, `PASSIVE` for everything else, including the pig from a spawn egg and the XP orb from an
  ore.
- Expected behavior: `SPAWN_EGG` for spawn eggs, `PLACEMENT` for placed entities, `EXPERIENCE` for XP orbs.
- Suggested fix: at both entry points, call `.parentContext(tracker.getCurrentState(), tracker.getPhaseContext())`
  before `buildAndSwitch`. Make `PlayerInteractPhase.getSpawnTypeForTransaction` delegate to `forward()`'s
  `getSpawnTypeForTransaction` instead of re-checking `BasicPacketContext`. That also routes breaks through
  `InteractionPacketState`, which then needs an XP case (see CT-06). The same wiring revives the dead forwarding of
  `postBlockTransactionApplication`, `associateNeighborStateNotifier` and `appendNotifierToBlockEvent` (see Adjacent).
- Test idea: a mock player sends `ServerboundUseItemOnPacket` holding a pig spawn egg against a block. Assert that
  `SpawnEntityEvent` has `SPAWN_TYPE == SPAWN_EGG`. Today it is `PASSIVE`. Mining coal ore in survival: assert the XP
  orb's `SPAWN_TYPE == EXPERIENCE`.

### CT-06: Spawn types are guessed from the phase rather than the entity: projectiles, dispensed entities, sheared drops and piston drops get the wrong type
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `SpawnEntityEvent(.Pre)`, `DropItemEvent.Dispense/Destruct`
- Context: anti-projectile-spam, dispenser-farm limits and drop logging all filter on `PROJECTILE`, `DISPENSE` and
  `DROPPED_ITEM`. `SpawnTypes.DISPENSE` is never used anywhere in the implementation.
- History: stable-7 set `DISPENSE` in `DispensePhaseState.unwind` and `PROJECTILE` for bow and throwable spawns in
  `InteractionPacketState.throwEntitySpawnEvents`. The 1.16 port (`03c8b31c64`) reduced both to per-phase defaults.
  Open issue #3045 ("Entity spawning events do not provide correct SpawnType": a snowball reports PLACEMENT) is
  still true.
- Current behavior:
  - Dispenser and dropper: `DispensePhaseState` has no override, so the default applies (`IPhaseState.java:365-370`):
    `PASSIVE` for arrows, snowballs, fireworks, TNT, boats, armor stands and spawn eggs; `DROPPED_ITEM` for items.
  - Thrown items (snowball, egg, ender pearl, potions, XP bottle, crossbow shots, fishing bobber) go through
    `UseItemPacketState.java:107-113` and come out `PLACEMENT`.
  - Bow and trident release goes through RELEASE_USE_ITEM, which maps to INTERACTION (`PacketPhase.java:356`), and
    `InteractionPacketState.java:114-119` returns `DROPPED_ITEM`.
  - Shearing a sheep or mooshroom goes through the INTERACT_ENTITY packet. `PacketState.java:87-92` returns
    `PLACEMENT` for the wool and mushrooms.
  - Blocks a piston destroys come out `CUSTOM` (`BlockEventTickPhaseState.java:114-118`) although they are thrown as
    `DropItemEvent.Destruct` (`:120-131`).
  - Only `EntityTickPhaseState.java:86-103` recognises `Projectile` and `ExperienceOrb`.
- Expected behavior: `PROJECTILE` for any `Projectile`, `EXPERIENCE` for `ExperienceOrb`, `DISPENSE` for what a
  dispenser or dropper spawns, and `DROPPED_ITEM` for items.
- Suggested fix: decide the entity-intrinsic types once, in `TransactionSink.logEntitySpawn` and
  `tracker$throwPreEventAndRecord`, before asking the phase: `Projectile` → PROJECTILE, `ExperienceOrb` → EXPERIENCE.
  Add `DispensePhaseState.getSpawnTypeForTransaction` → `DISPENSE`. Change `BlockEventTickPhaseState`'s spawn type to
  `DROPPED_ITEM`, and return `DROPPED_ITEM` for `ItemEntity` in the packet states. This is the same root as CT-02 and
  CT-05: a single helper (plugin context, then entity kind, then phase) would fix all three.
- Test idea: a dispenser holding arrows asserts `SPAWN_TYPE == DISPENSE` on the arrow's `SpawnEntityEvent`. A mock
  player's `ServerboundUseItemPacket` with a snowball asserts `PROJECTILE`. Today they are `PASSIVE` and `PLACEMENT`.

### CT-07: Releasing a bow or trident carries BLOCK_HIT for (0,0,0), the main-hand item, and MAIN_HAND
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `SpawnEntityEvent` (arrow, trident), `ChangeBlockEvent.All` and any other event captured while a
  player releases an item in use (shield, crossbow charge, spyglass)
- Context: BLOCK_HIT tells plugins which block an interaction targets. Protection plugins check it against claims,
  so a release can be judged against whoever owns (0,0,0). USED_ITEM and USED_HAND identify the weapon.
- History: stable-7 handled RELEASE_USE_ITEM separately and pushed `PROJECTILE` with the used snapshot. In api-8 and
  later it shares the dig state, whose context assumes a block position.
- Current behavior: vanilla sends `ServerboundPlayerActionPacket(RELEASE_USE_ITEM, BlockPos.ZERO, DOWN)` (confirmed in
  `MultiPlayerGameMode.releaseUsingItem` bytecode). `PacketPhase.java:356` maps it to INTERACTION.
  `InteractionPacketState.populateContext` (`InteractionPacketState.java:77-96`) snapshots the block at the packet
  position, which is (0,0,0), as `targetBlock`. It takes `getMainHandItem()` as `itemUsed` and `MAIN_HAND` as the
  hand. The modifier (`:54-65`) adds all three as BLOCK_HIT, USED_ITEM and USED_HAND. The arrow is captured there
  (via `LivingEntityMixin.impl$onStopPlayerUsing`, `LivingEntityMixin.java:467-491`, whose own frame has the right
  item but closes before unwind), so the arrow's `SpawnEntityEvent` carries BLOCK_HIT for (0,0,0), the main-hand
  item even when the bow is in the off hand, and `SPAWN_TYPE = DROPPED_ITEM` (CT-06).
- Expected behavior: no BLOCK_HIT, USED_ITEM is the item being released (`getUseItem()`, already kept as `activeItem`,
  `:85-88`), USED_HAND is `getUsedItemHand()`, and `SPAWN_TYPE = PROJECTILE`.
- Suggested fix: give RELEASE_USE_ITEM its own small state (or branch in `populateContext` and in the modifier on the
  action) that skips BLOCK_HIT and uses `activeItem` and the used hand.
- Test idea: a mock player draws a bow held in the off hand for 20 ticks, then sends RELEASE_USE_ITEM. Assert that
  the arrow's `SpawnEntityEvent` has no `BLOCK_HIT`, has `USED_ITEM.type() == BOW` and `USED_HAND == OFF_HAND`. Today
  BLOCK_HIT is at (0,0,0) and USED_ITEM is the main-hand item.

### CT-08: Entity interactions (right-click and interact-at) put no USED_ITEM, USED_HAND or ENTITY_HIT on what they cause
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: everything captured while handling `ServerboundInteractPacket` INTERACT/INTERACT_AT: shear drops,
  a mooshroom turning into a cow, bucketing an axolotl, saddling, name tags, armor stand swaps
- Context: plugins that protect animals and other entities need the tool and the target. The attack path supplies
  them (`AttackEntityPacketState.java:52-64`), and the interact paths go to the trouble of reading the item and hand.
- History: stable-7 and api-8 never added them in the packet state either. Only the `InteractEntityEvent` built in
  `SpongeCommonEventFactory.applyCommonInteractContext` (`SpongeCommonEventFactory.java:370-397`) has them.
- Current behavior: `InteractEntityPacketState.populateContext` (`InteractEntityPacketState.java:54-66`) and
  `InteractAtEntityPacketState.populateContext` (`InteractAtEntityPacketState.java:56-65`) fill `itemUsed`/`handUsed`.
  Both inherit `PacketState.BASIC_PACKET_MODIFIER` (`PacketState.java:52-56`), which only pushes the player, so the
  values are never used.
- Expected behavior: the same modifier as the attack state: USED_ITEM, USED_HAND, ENTITY_HIT (and the target as a
  secondary cause).
- Suggested fix: give both states a frame modifier that adds `USED_ITEM`, `USED_HAND` and `ENTITY_HIT` from the
  context and the packet target.
- Test idea: a mock player sends an INTERACT packet with shears on a sheep. Assert that the wool's spawn event context
  has `USED_ITEM` (shears), `USED_HAND` and `ENTITY_HIT` (the sheep). Today none of them are present.

### CT-09: Changes made in a Forge or NeoForge mod's event listener carry no mod container
- Severity: medium / Confidence: likely (the missing container is verified; the mod lookup at dispatch is not built
  yet) / Platforms: forge, neoforge / Fix scale: medium
- Events affected: every `ChangeBlockEvent`, `SpawnEntityEvent` and so on made inside a Forge/Neo event listener
- Context: Sponge's own listeners push their `PluginContainer` per listener (`SpongeEventManager.java:367-375`).
  Protection plugins on SpongeForge whitelist or blame mods by container. Without it, a mod's listener reacting to a
  player's `BlockEvent.BreakEvent` with its own block changes looks exactly like the player making them.
- History: the Forge and Neo buses were ported with `createListenerContext(event, null)`. `1123dd19d4` (2025-12-30)
  added the event but still no plugin. Same on api-14 and api-21.
- Current behavior: Forge `SpongeEventBus.post` (`forge/.../launch/event/SpongeEventBus.java:126-133`) opens an empty
  frame and a GENERAL_LISTENER context with no source per listener. Neo (`neoforge/.../launch/event/SpongeEventBus.java:44-67`)
  opens one empty frame and context for the whole bus post. `EventListenerPhaseState` pushes nothing of its own, so
  the listener's changes unwind with whatever cause was below.
- Expected behavior: each mod listener runs with its mod's `PluginContainer` pushed, as Sponge listeners do.
- Suggested fix: record the active `ModContainer` when a listener is registered (both buses go through Sponge's
  `SpongeEventBus` subclass), keep a listener → container map, and push the matching Sponge `PluginContainer` per
  listener. On Neo this needs per-listener dispatch, not one context around `super.post`.
- Test idea (Forge/Neo gametest or test mod): a test-mod `BlockEvent.BreakEvent` listener places a block. Assert that
  the `ChangeBlockEvent.All` for that placement has `first(PluginContainer)` equal to the test mod.

### CT-10: Several API context keys are never set, and some are set when they don't apply
- Severity: low / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `ChangeBlockEvent.*`, `NotifyNeighborBlockEvent` children, `SpawnEntityEvent`, `InteractBlockEvent`,
  `DamageEntityEvent`/`AttackEntityEvent`
- Context: each key is a documented contract in `SpongeAPI/.../event/EventContextKeys.java`. Plugins written against
  the docs silently get nothing.
- I checked all 35 keys in `EventContextKeys` against `src`, `vanilla/src`, `forge/src` and `neoforge/src`:

| Key | State today | History |
|---|---|---|
| `PLUGIN` | never set; the container is only pushed as a cause (`BasicPluginState.java:35-41`, `DelayedTaskPhaseState.java:40-50`, `ScheduledTaskPhaseState.java:47-60`, `SpongeEventManager.java:373`); the implicit PLUGIN phase has no container at all (`PhaseTracker.java:602-604`) | never set on any branch |
| `PLAYER_BREAK` | never set; `InteractionPacketState.java:54-65` has no counterpart to `PLAYER_PLACE` | never set |
| `NEIGHBOR_NOTIFY_SOURCE` | never set; `NeighborNotification.java:133-142` pushes the source snapshot and ticket as causes only | stable-7 `NeighborNotificationState.java:53`; lost in api-8 |
| `BLOCK_EVENT_QUEUE` | never set; queued block events fire their Pre without it (`ServerLevelMixin_Tracker.java:287-297`) | stable-7 `BlockEventQueuePhaseState` around `WorldServerMixin.java:922`; never entered in api-8+, class deleted in `79152866d0` |
| `WEAPON` | never set | api-8 sweeping attack `PlayerMixin_Attack_Impl.java:290`; removed by `1bae845e3d` (2024-06-01) |
| `GROWTH_ORIGIN` | only bone meal and saplings (`GrowablePhaseState.java:48-55`); random-tick crop, stem, cactus and chorus growth reports `Operations.GROWTH` (`BlockTickPhaseState.java:65-91`) without it, although the key is documented for that operation | n/a |
| `DAMAGE_TYPE` | only TNT primed by an explosion (`TntBlockMixin.java:92`); never on `DamageEntityEvent` | same in stable-7 |
| `SIMULATED_PLAYER` | never set (plugin-provided; informational) | — |
| `PLAYER_PLACE` | set on every use-item packet, including air clicks and container opens (`PlaceBlockPacketState.java:59-66`, `UseItemPacketState.java:61-68`) | open #2531 |
| `BLOCK_TARGET` | documented as a command key, but also stamped on every spawn that has a block parent (`SpawnEntityTransaction.java:75-78`); `CommandSourceStackMixin_API.java:99-102` reads it as the command's target block | `42ab7b0a6e`-era (`42193c1ee7`, 2020) |
| `USED_ITEM` | `ItemStackSnapshot.empty()` for an empty hand in `InteractionPacketState.java:57-61`, but absent for an empty hand in `applyCommonInteractContext` (`SpongeCommonEventFactory.java:381-383`) | — |

- Suggested fix: `PLAYER_BREAK` in `InteractionPacketState`'s modifier for START/STOP destroy, and in the CT-03
  destroy frame. `PLUGIN` next to every `pushCause(container)` and in `SpongeEventManager.post`.
  `NEIGHBOR_NOTIFY_SOURCE` in `NeighborNotification.getFrameMutator`, which already has the snapshot.
  `BLOCK_EVENT_QUEUE` around the queue-time Pre in `ServerLevelMixin_Tracker`. `GROWTH_ORIGIN` from
  `BlockTickPhaseState` when `associateBlockChangeWithSnapshot` returns GROW. Add `PLAYER_PLACE` only when a
  placement happens (#2531). Stop adding `BLOCK_TARGET` to spawns. Settle on one convention for an empty hand.
- Test idea: one gametest per key, asserting presence on the natural event. For example, a crop random tick's
  `ChangeBlockEvent.All` contains `GROWTH_ORIGIN`, and a scheduled-task `setBlock` carries `PLUGIN`.

### CT-11: Context describing the action is only on the Pre event, and fire spread is tagged inconsistently
- Severity: low / Confidence: verified / Platforms: all (FIRE_SPREAD burn-out on vanilla, forge, neoforge) / Fix
  scale: small
- Events affected: `ChangeBlockEvent.Pre`, `ChangeBlockEvent.All` for pistons and fire
- Context: plugins that block griefing by fire or pistons sometimes check the context on `All`, the event that can be
  rolled back.
- History: same as stable-7 (`SpongeCommonEventFactory.java:712-714` and `BlockFireMixin.java:57` there).
- Current behavior: `PISTON_EXTEND`/`PISTON_RETRACT` are added only around the queue-time Pre
  (`SpongeCommonEventFactory.java:208-215`). The piston's `ChangeBlockEvent.All` unwinds in BLOCK_EVENT with only
  `BLOCK_EVENT_PROCESS` (`BlockEventTickPhaseState.java:56-67`). `FIRE_SPREAD` is added only to the Pre for the
  spread `setBlock` in `FireBlock.tick` (`FireBlockMixin.java:45-61`). The burn-out Pres for fire replacing or
  removing a burning block (`FireBlockMixin_Vanilla.java:42-71`, `FireBlockMixin_Forge.java:53,69`,
  `FireBlockMixin_Neo.java:53,69`) don't carry it, and neither does the fire tick's `All`.
- Expected behavior: the key on every event that describes the action, Pre and All alike.
- Suggested fix: add `FIRE_SPREAD` in the three platform burn-out mixins. Have `BlockEventTickPhaseState`'s modifier
  add `PISTON_EXTEND/RETRACT` when the block event's block is a `PistonBaseBlock` (event id 0 or 1). A fire tick
  context (or `BlockTickPhaseState` checking for `FireBlock`) can add `FIRE_SPREAD`.
- Test idea: flammable planks next to fire with random ticks forced. Assert that every `ChangeBlockEvent.Pre` and
  `All` touching the planks has `FIRE_SPREAD`. For a piston extension, assert that `All` has `PISTON_EXTEND`.

### CT-12: ChangeDataHolderEvent.ValueChange always reads the server thread's cause stack
- Severity: low / Confidence: verified (code), likely (how often plugins hit it) / Platforms: all / Fix scale: small
- Events affected: `ChangeDataHolderEvent.ValueChange` for entity data offers
- Context: plugins do call `entity.offer(...)` from async tasks, even though it isn't thread-safe. The event came in
  with `7348084bb6` (#3992, 2024-04-19).
- Current behavior: `GenericMutableDataProviderBase.callReplacementEvent`
  (`GenericMutableDataProviderBase.java:252-269`) always calls `PhaseTracker.SERVER.currentCause()`. Off the server
  thread, `enforceMainThread` (`PhaseTracker.java:766-777`) throws `IllegalStateException` out of `offer`. The client
  thread on a SpongeVanilla client throws the same way. api-21 changed this to `PhaseTracker.getWorldInstance(world)`,
  which is still thread-bound.
- Expected behavior: use the calling thread's tracker (`PhaseTracker.getInstance()`), or skip the event off-thread.
- Suggested fix: `PhaseTracker.getInstance().currentCause()`, plus a `ShouldFire` guard.
- Test idea: offer `Keys.CUSTOM_NAME` to an entity in the world from an async scheduler task. Assert that the offer
  completes without `IllegalStateException`.

### CT-13: pushCause/addContext without a frame, so causes can leak
- Severity: low / Confidence: verified (pattern), suspected (impact outside tests) / Platforms: all / Fix scale: small
- Events affected: whatever fires later in the same frame
- Context: a cause pushed without a frame stays on the stack until the enclosing frame pops. Nothing at the tick
  boundary checks the cause stack: `ensureEmpty` only checks phases (`PhaseTracker.java:443-451`).
- Current behavior:
  - `PlayerListMixin.java:455-456` pushes `ServerSideConnectionEvent.Join` and never pops it. In production it sits
    in the task frame, which is intended (`e0ecf13796`). In a gametest, `makeMockServerPlayerInLevel` runs inside
    SERVER_TICK, so every later event in that tick carries the Join event.
  - `TeleportCommandMixin.java:120-127` adds and then removes `MOVEMENT_TYPE` on the current frame, wiping any outer
    value and leaving COMMAND behind if `teleportTo` throws.
  - `CriterionTrigger_ListenerMixin.java:100-116`, `InventoryEventFactory.java:320-358`, `DamageEventUtil.java:278-289`,
    `EntityMixin.java:612-616`, `WolfMixin.java:78-97`, `MinecartTNTMixin.java:135-139` and
    `LivingEntityMixin_Tracker.java:177-180` push and pop with no try/finally around vanilla code that can throw.
  - `UseItemPacketState.java:124` pushes the player during unwind with no pop.
- Expected behavior: a try-with-resources frame for every temporary cause or context.
- Suggested fix: convert each one to `try (frame = pushCauseFrame())`. Add a debug assertion that frames are empty at
  the end of `tracker$wrapServerTick`, next to `ensureEmpty` (`MinecraftServerMixin_Tracker.java:74-76`).
- Test idea: after `helper.makeMockServerPlayerInLevel()`, spawn a pig in the same tick. Assert that the
  `SpawnEntityEvent`'s cause has no `ServerSideConnectionEvent.Join`.

---

## Coverage

Examined:
- The cause stack machinery: `PhaseTracker` (push/pop, lazy providers, implicit plugin phase, the off-thread tracker
  instances), `SpongeCauseStackFrame`, `PhaseContext.close`, `PooledPhaseState` reuse, `UnwindingPhaseContext`, and
  event generation in `TransactionalCaptureSupplier`.
- Every `getFrameModifier`, `shouldProvideModifiers` and `getSpawnTypeForTransaction` override.
- Packet states: interaction, use-item, place-block, attack, interact (and interact-at), commands, inventory drops.
- Tick states: server, world, block, fluid, random, block event, entity, block entity, player, weather.
- Block phases: dispense, growing, leaf decay, restoring. Plus explosion, command, plugin and listener (including
  scheduler and delayed tasks), and generation (feature, chunk load).
- Direct event construction: the `SpongeCommonEventFactory` Pre/interact/collide/impact methods, `DamageEventUtil`,
  explosion Pre/Detonate, and the Forge/Neo `SpongeEventBus`.
- All 35 `EventContextKeys`, checked against stable-7, api-8, api-14 and api-21. `a1e3d93a67` is the only later fix
  that applies here.

Not covered in depth:
- `MOVEMENT_TYPE`, `PORTAL`, `PORTAL_LOGIC`, `DISMOUNT_TYPE` and `ROTATION` on teleports and portals, beyond noting
  where they are set.
- Command context keys (`AUDIENCE`, `SUBJECT`, `LOCATION`) as `CommandSourceStack` changes them through `with*`.
- Inventory transaction causes (`ClickContainerEvent`, `ChangeInventoryEvent`, `TransferInventoryEvent`) beyond the
  frameless push.
- Dragon and teleport phases, client-side tracker paths, and mod fake-player paths beyond
  `applyCommonInteractContext`. That code deliberately does not push a fake player, matching stable-7.
- Nothing was run. Every finding comes from reading the code and vanilla bytecode (`javap`).

## Adjacent observations

- Owner/notifier: `ExplosionState.createNewContext` is the only place that calls `populateFromCurrentState`
  (`ExplosionState.java:72-76`). `PooledPhaseState.createPhaseContext` hands back cached contexts
  (`PooledPhaseState.java:38-62`), so every explosion after the server's first gets no creator or notifier from the
  igniting phase. This dates from pooling, `1700f27c9c` (2019).
- Owner/notifier: `InteractEntityPacketState.unwind` and `InteractAtEntityPacketState.unwind` set the clicking player
  as the CREATOR of any entity right-clicked (`InteractEntityPacketState.java:80-81`,
  `InteractAtEntityPacketState.java:79-80`).
- Owner/notifier: `CommandState.associateNeighborStateNotifier` and `attemptWorldKey` look for `getSource(Player.class)`
  (`CommandState.java:84-89,97-103`), but the source is a `CommandSourceStack` (`SpongeCommandDispatcher.java:154`),
  so they never match.
- Owner/notifier and transactions: since `PlayerInteractContext.parentContext` is never called, PLAYER_INTERACT's
  forwarding of `postBlockTransactionApplication`, `associateNeighborStateNotifier` and `appendNotifierToBlockEvent`
  (`PlayerInteractPhase.java:64-100`) is dead code (CT-05).
- Transactions: `UnwindingState.unwind` checks the unwinding context's transactor rather than its own
  (`UnwindingState.java:79-89`). Anything captured during UNWINDING is dropped without an event ("TODO - figure out
  what goes here").
- Behavior or migration: when the current phase doesn't track block events (for example a sapling block type with
  tracking turned off in the config), `SaplingBlockMixin_Tracker.tracker$wrapTreeGrowth` returns without growing the
  tree (`SaplingBlockMixin_Tracker.java:59-72`).
- Migration: `GeneralGenerationPhaseState.shouldProvideModifiers` returns false (`GeneralGenerationPhaseState.java:87-89`),
  so `FeatureGenerationPhaseState`'s generator and feature causes are never pushed. Neither are any other generation
  modifiers except `ChunkLoadPhaseState`'s.
- Transactions: `ServerLevelMixin.bridge$triggerExplosion` passes the `Optional` itself as the phase source
  (`ServerLevelMixin.java:270-272`, the `.source(...)` at 272). The tracker path unwraps it (`ServerLevelMixin_Tracker.java:336`).
- Missing or extra events: internal offers fire plugin-visible `ChangeDataHolderEvent.ValueChange` without a
  `ShouldFire` guard, for example `Keys.NOTIFIER` in `AttackEntityPacketState.unwind`
  (`AttackEntityPacketState.java:103-110`).
- Missing or extra events: queueing any non-piston block event (chest lid, note block, bell) fires a
  `ChangeBlockEvent.Pre` at the block's own position (`ServerLevelMixin_Tracker.java:293-297`).
- Ordering: `TickBlockEvent.Scheduled/Random` fire before the tick phase is entered (`TrackingUtil.java:176-183,
  210-217, 247-255, 286-294`). They carry the world-tick cause without the block's notifier.
