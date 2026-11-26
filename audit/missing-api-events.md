# Audit: Missing SpongeAPI events (api-12, MC 1.21.1)

Lens: SpongeAPI events (and nested sub-interfaces) that the implementation never posts, posts only for some of the
documented cases, posts under the wrong subtype, or posts with API surface (setters, custom lists, cancellation)
that does nothing.

Baseline: worktree `audit/events-missing-api-events` at `99127b534d` (tip of `fix/dispenser-drop-item-event`),
SpongeAPI `fb073c867`. Paths are repo-relative. `SCEF` = `src/main/java/org/spongepowered/common/event/SpongeCommonEventFactory.java`,
`mixin/` = `src/mixins/java/org/spongepowered/common/mixin/`, `tx/` =
`src/main/java/org/spongepowered/common/event/tracking/context/transaction/`.

Method: I enumerated all 332 interface declarations under `SpongeAPI/src/main/java/org/spongepowered/api/event/**`,
including nested ones. 291 of them are events once helper and cause types are filtered out. I then matched every
`create<Event>` factory call in `src`, `vanilla`, `forge` and `neoforge` (333 call sites, multi-line calls included)
and every lifecycle `*Impl` construction against them. Each event that is never posted or only partly posted was
traced to its vanilla 1.21.1 hook point (javap on the joined jar) and checked against `origin/stable-7`,
`origin/api-8` and `origin/api-14`..`origin/api-21`. The full table is in the appendix.

Headline: almost every API event has at least one posting site. The real gaps are **partial coverage** (block and
death drops, fluids, brain-AI mobs, the 1.21 Crafter, the Wither, cats), **wrong subtypes** (jukebox Start/Stop,
discard-as-expire), and one helper that lost its only caller in the 1.14 port (`PlaySoundEvent.AtEntity`).

---

### ME-01: DropItemEvent.Destruct (and block DropItemEvent.Pre) only fire for explosions and pistons
- Severity: high / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `DropItemEvent.Destruct`, `DropItemEvent.Pre`, `SpawnEntityEvent` (fired in their place)
- Context: `DropItemEvent.Destruct` is the API's "items dropped because a block or entity was destroyed" event. Its
  javadoc names `BlockType` and `Entity` destruction. Custom-drop plugins, telekinesis/auto-pickup enchants,
  graves/death-chest plugins, and loggers that record "what dropped from what" all listen to it. `DropItemEvent.Pre`
  is the only stage where a plugin can edit the stacks before any entity exists.
- History: stable-7 fired `Destruct` for every block-drop path: `TrackingUtil.spawnItemDataForBlockDrops` and
  `spawnItemEntitiesForBlockDrops` (which also fired `DropItemEvent.Pre` with the block snapshot as cause),
  `BlockDecayPhaseState`, `BlockDropItemsPhaseState`, `EntityDeathState`, `EntityDropPhaseState`,
  `InteractionPacketState` (player breaks), `AttackEntityPacketState` (player kills) and `CommandState` (`/kill`).
  During the api-8 tracker rewrite, b488c3004a "Nuke ItemDropData" (2020-08-22) and e445c2b40a "Nuke all legacy
  entity capture objects" (2020-08-23) removed all of these. fd6211ec94 (2020-11-15) then added the `parent`-aware
  `createSpawnEvent` hook, but only `ExplosionState` used it. 409005d2dd (2021-07) deleted the last
  `callDropItemDestruct` helper. 1c22ba9406 (2026-10-14, piston fix) added piston drops. api-14..api-21 match
  api-12: explosions plus pistons only. Open issue: SpongePowered/Sponge#3782 "DropItemEvent.Destruct is only
  called for blocks destroyed by explosions" (2022). Older related: #657, #2144.
- Current behavior:
  - Only two sites ever build `Destruct`. `src/main/java/org/spongepowered/common/event/tracking/phase/general/ExplosionState.java:105`
    builds it when `parent instanceof ChangeBlock`. `.../phase/tick/BlockEventTickPhaseState.java:129` builds it for
    piston block events when every spawned entity is an `ItemEntity`.
  - Every other phase falls back to `src/main/java/org/spongepowered/common/event/tracking/IPhaseState.java:372-378`,
    which builds a plain `SpongeEventFactory.createSpawnEntityEvent` for the spawns that
    `tx/world/SpawnEntityTransaction.java:102-111` collects. That covers player breaks (`ServerPlayerGameMode.destroyBlock`
    → `Block.playerDestroy` → `dropResources`), natural breaks inside the block pipeline
    (`tx/effect/PerformBlockDropsFromDestruction.java:49` and `tx/effect/SpawnDestructBlocksEffect.java:61`), fluid
    wash-outs, leaf decay, and mob and player death drops (child spawns of
    `tx/world/EntityPerformingDropsTransaction.java:129`, which posts only `HarvestEntityEvent`).
  - `SpawnEntityTransaction.getFrameMutator` (`:75-77`) already pushes the destroyed block as cause and
    `BLOCK_TARGET` when the parent is a `ChangeBlock`. The information to build `Destruct` is in hand; only the
    subtype choice is missing.
  - Block drops never fire `DropItemEvent.Pre`. The only `createDropItemEventPre` sites are `SCEF:683` (entity
    `spawnAtLocation` and player drops) and `mixin/tracker/core/dispenser/DefaultDispenseItemBehaviorMixin_Tracker.java:61`.
    Block loot is computed in `tx/effect/AddBlockLootDropsEffect.java:73` (pipeline) and in vanilla
    `Block.dropResources(BlockState, Level, BlockPos, BlockEntity, Entity, ItemStack)` (player path). Nobody sees
    the stack list before the entities exist.
- Expected behavior: item spawns caused by destroying a block or by an entity's death/harvest post
  `DropItemEvent.Destruct`, with the block snapshot or the dying entity in the cause. Block drops get a
  `DropItemEvent.Pre` whose `droppedItems()` list replaces the loot.
- Suggested fix:
  1. Move the subtype choice into the default `IPhaseState.createSpawnEvent` (or into `SpawnEntityTransaction.generateEvent`)
     so every phase gets it: build `createDropItemEventDestruct` when every entity is an `ItemEntity` and `parent` is a
     `ChangeBlock` or an `EntityPerformingDropsTransaction`. Then delete the two special cases in `ExplosionState` and
     `BlockEventTickPhaseState`. One shared change covers player, natural, fluid, decay and death drops.
  2. Player-break drops are spawned after `removeBlock` returns, so they may not be children of the `ChangeBlock`.
     Wrap `Block.playerDestroy` (or `ServerPlayerGameMode.destroyBlock` around `playerDestroy`) so its spawns are
     logged under that block's transaction, for example by pushing an effect on the `ChangeBlock` the way
     `PerformBlockDropsFromDestruction` does. This restructures the parent so the drop is its child; it is not a
     rollback.
  3. Fire `DropItemEvent.Pre` (cause: block snapshot) where the loot list is computed: `AddBlockLootDropsEffect` and a
     `@WrapOperation` on `Block.getDrops` inside `Block.dropResources`. Use the event's `droppedItems()` as the list
     to pop, and pop nothing if cancelled.
- Test idea (`src/gametest/.../block/`): place dirt, call `helper.makeMockServerPlayerInLevel().gameMode.destroyBlock(pos)`,
  record with `EventRecorder.start(helper)`, and assert an entry named `DropItemEvent.Destruct` at the dirt position.
  Today the entry is `SpawnEntityEvent`. A second test kills a cow with `/kill` and asserts `DropItemEvent.Destruct`
  with the cow in the cause. A third registers `DropItemEvent.Pre` and asserts it fires once for the dirt drop with
  the dirt `BlockSnapshot` as root.

### ME-02: ChangeBlockEvent.Pre is never fired for fluid flow, the API's own example
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `ChangeBlockEvent.Pre`
- Context: The `ChangeBlockEvent.Pre` javadoc reads "Called before running specific block logic ... such as
  `BlockTypes#WATER`", and cancelling it should "prevent block logic from running". Protection plugins
  (GriefDefender-style claim borders) use `Pre` to stop lava and water from crossing a claim edge cheaply, before any
  snapshot is captured. Without it they must invalidate every `ChangeBlockEvent.All` transaction a flow produces, one
  tick at a time.
- History: stable-7 fired `Pre` from `BlockDynamicLiquidMixin` (`canFlowInto` HEAD and `updateTick` HEAD) and from
  `BlockStaticLiquidMixin` (lava setting fire). It also fired `Pre` from `WorldServerMixin.destroyBlock`. The 1.14/1.16
  port dropped all of them: api-8's `callChangeBlockEventPre` callers are fire, piston/block events, spawn protection,
  enderman, `Player.mayBuild`. api-14..api-21 are unchanged. No fluid mixin exists in api-12 at all (no
  `world/level/material` mixin package). Related closed issues: #1439, #2320 (missing LIQUID_FLOW, a key that has
  since been removed from the API).
- Current behavior: the `callChangeBlockEventPre` callers are `mixin/core/world/entity/player/PlayerMixin.java:287`,
  `mixin/core/world/level/block/FireBlockMixin.java:54`, the vanilla, Forge and Neo `FireBlockMixin_*` (`:52`/`:68`),
  `mixin/tracker/server/dedicated/DedicatedServerMixin_Tracker.java:68`, `mixin/tracker/server/level/ServerLevelMixin_Tracker.java:294`,
  and the enderman goal. Fluid ticks run under `FluidTickPhaseState` and emit only `ChangeBlockEvent.All`/`Post`.
- Expected behavior: a cancellable `Pre` at each location a fluid is about to flow into, with the fluid's
  `LocatableBlock` as cause. Cancelling it stops the flow into that position only.
- Suggested fix: add `mixin/core/world/level/material/FlowingFluidMixin`. Use `@Inject(method = "canSpreadTo", at =
  HEAD, cancellable)` (1.21.1 signature `canSpreadTo(BlockGetter, BlockPos, BlockState, Direction, BlockPos, BlockState, FluidState, Fluid)`)
  and return false when `SCEF.callChangeBlockEventPre(level, toPos)` is cancelled. Guard with
  `ShouldFire.CHANGE_BLOCK_EVENT_PRE` and `!bridge$isFake()`, as stable-7 did. Optionally add a matching inject on
  `LavaFluid.randomTick` before `setBlockAndUpdate(fire)`. Consider restoring the `Level#destroyBlock` `Pre` as well.
- Test idea: place a water source next to an air block, register a `Pre` listener that cancels at the air position,
  wait one fluid tick interval (5 ticks), and assert the air stays air. Also assert through `EventRecorder` that a
  `Pre` entry exists. Today no `Pre` is recorded and the water spreads.

### ME-03: PlaySoundEvent.AtEntity is never fired; its helper lost its only caller in the 1.14 port
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `PlaySoundEvent.AtEntity`
- Context: This is the event for almost every gameplay sound: block place/break sounds, entity sounds, item use. It
  is how plugins mute or replace sounds, and how vanish plugins keep a hidden player's sounds quiet.
  `ShouldFire.PLAY_SOUND_EVENT_AT_ENTITY` (`src/main/java/org/spongepowered/common/event/ShouldFire.java:112`) still
  exists, so listeners register without error and then never run.
- History: stable-7 `WorldMixin` injected `playSound(EntityPlayer, x, y, z, ...)` HEAD, called
  `callPlaySoundAtEntityEvent`, cancelled the sound, and also dropped sounds of vanished players. 43563806cd "Split up
  more PhaseTracker mixin code" (2020-02-24) deleted that inject along with the old `ServerWorldMixin` and never
  re-added it. `git grep 'callPlaySoundAtEntityEvent('` finds no caller on api-8, api-10, api-11, api-14, api-17 or
  api-21.
- Current behavior: `SCEF:747-755` builds and posts the event, but nothing calls it. `mixin/core/server/level/ServerLevelMixin.java:460-494`
  hooks only `globalLevelEvent` (Broadcast) and `levelEvent` (jukebox).
- Expected behavior: posted before every server-side positional or entity-attached sound. Cancelling it suppresses the
  sound packet.
- Suggested fix: in `ServerLevelMixin`, inject HEAD (cancellable) on both 1.21.1 overloads:
  `playSeededSound(Player, double, double, double, Holder<SoundEvent>, SoundSource, float, float, long)` and
  `playSeededSound(Player, Entity, Holder<SoundEvent>, SoundSource, float, float, long)`. Call the existing helper,
  passing `holder.value()` and the entity position for the second overload, and cancel on `isCancelled()`. Guard with
  the `ShouldFire` flag and `bridge$isFake()`. Re-add the vanish check that stable-7 had there.
- Test idea: register a `PlaySoundEvent.AtEntity` listener that cancels, call `level.playSound(null, pos,
  SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1, 1)`, and assert the listener ran once. Today it never runs.

### ME-04: Jukebox PlaySoundEvent Start/Stop subtypes are decided by a 1.12 data value that no longer means start or stop
- Severity: medium / Confidence: verified (subtype logic, against vanilla bytecode); likely (the eject case yields no event at all) / Platforms: all / Fix scale: small
- Events affected: `PlaySoundEvent.FromJukebox.Start`, `PlaySoundEvent.FromJukebox.Stop`
- Context: Music and region plugins use these events to block or replace disc playback and to track what a jukebox is
  playing.
- History: the logic `data == 0 ? Start : Stop` dates from stable-7 (`callPlaySoundRecordEvent`), when level event 1010
  carried the record's item id on insert and 0 on eject. That was already inverted in 1.12, since eject sent 0. The
  1.21 jukebox rewrite (`JukeboxSongPlayer`) changed the protocol and the check was never revisited (last touched by
  cda34d9784, an API rename).
- Current behavior: `mixin/core/server/level/ServerLevelMixin.java:472-494` filters on `eventID == PLAY_RECORD_EVENT`
  (1010, `src/main/java/org/spongepowered/common/util/Constants.java:425`), and `SCEF:738` picks Start when
  `data == 0`. In 1.21.1, `JukeboxSongPlayer.play` sends `levelEvent(null, 1010, pos, songRegistryId)` and
  `JukeboxSongPlayer.stop` sends `levelEvent(1011, pos, 0)` (javap). The result:
  - inserting the song whose registry id is 0 fires `Start`;
  - inserting any other disc fires `Stop`;
  - a real stop (eject, song end) uses 1011, which is filtered out, so it fires nothing.

  On eject, `setTheItem(EMPTY)` runs before `stop`, so even a 1011 handler would hit the `record.isEmpty()` early
  return.
- Expected behavior: `Start` for 1010 and `Stop` for 1011, each carrying the disc that was playing.
- Suggested fix: branch on `eventID` (1010 → Start, 1011 → Stop, with a new `STOP_RECORD_EVENT = 1011` constant) and
  stop using `data`. Resolve the `MusicDisc` from `jukebox.getSongPlayer().getSong()` (or from the
  `JukeboxSong` holder) rather than from `getItem(0)`, so the eject case still has its disc.
- Test idea: put a jukebox in a structure, `setTheItem(new ItemStack(Items.MUSIC_DISC_CAT))`, and assert a single
  `FromJukebox.Start`. Then `popOutTheItem()` and assert a `FromJukebox.Stop`. Today the first assertion sees `Stop`
  and the second sees nothing.

### ME-05: The Wither fires no PrimeExplosiveEvent or DetonateExplosiveEvent, and Wither.detonate() casts to a bridge it lacks
- Severity: medium / Confidence: verified (events); likely (runtime ClassCastException, by inspection) / Platforms: all / Fix scale: medium
- Events affected: `PrimeExplosiveEvent.Pre`, `PrimeExplosiveEvent.Post`, `DetonateExplosiveEvent`
- Context: In the API, `Wither` extends `FusedExplosive` (`SpongeAPI/.../entity/living/monster/boss/Wither.java:39`).
  Protection plugins cancel `DetonateExplosiveEvent` or shrink its radius to stop Wither spawn blasts in claims, the
  same way they handle creepers and TNT.
- History: stable-7 had a core `EntityWitherMixin` that redirected `ignite` (prime) and `updateAITasks`'
  `newExplosion` to `SpongeCommonEventFactory.detonateExplosive`. The 1.16 port kept only the API mixin
  (`WitherEntityMixin_API`). api-14..api-21 still have only `WitherEntityMixin_API` and an accessor.
- Current behavior: `src/mixins/java/org/spongepowered/common/mixin/api/minecraft/entity/boss/WitherEntityMixin_API.java:43-46`
  implements `detonate()` as `((FusedExplosiveBridge) this).bridge$setFuseTicksRemaining(1)`, but no mixin makes
  `WitherBoss` implement `FusedExplosiveBridge`. Only `CreeperMixin`, `PrimedTntMixin`, `MinecartTNTMixin` and
  `FireworkRocketEntityMixin` do. Vanilla `WitherBoss.customServerAiStep` calls `Level.explode(this, ..., 7.0F,
  false, MOB)` directly. Only the generic `ExplosionEvent.Pre`/`Detonate` fire. Priming happens in `makeInvulnerable()`,
  which posts nothing.
- Expected behavior: `PrimeExplosiveEvent.Pre`/`Post` when the Wither is summoned (`makeInvulnerable`), and
  `DetonateExplosiveEvent` before the spawn blast, with radius and fire editable. `Wither.detonate()` works.
- Suggested fix: add `mixin/core/world/entity/boss/wither/WitherBossMixin` that implements `FusedExplosiveBridge` and
  `ExplosiveBridge`. Back the fuse with `invulnerableTicks` (via `WitherBossAccessor`). Wrap `makeInvulnerable` with
  `bridge$shouldPrime()`/`bridge$postPrime()`. Redirect the `Level.explode` call in `customServerAiStep` to
  `SCEF.detonateExplosive(this, Explosion.builder()...)`, mirroring `CreeperMixin.java:147`.
- Test idea: summon a Wither in a gametest, register a `DetonateExplosiveEvent` listener that cancels, run 220 ticks,
  and assert the blocks around it are intact and the listener ran. A second test calls `wither.detonate()` and
  asserts no exception.

### ME-06: SetAITargetEvent never fires for Brain-AI mobs (piglins, hoglins, zoglins, wardens, axolotls, frogs, breezes)
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `SetAITargetEvent`
- Context: Spawn-protection, pet, and "peaceful zone" plugins cancel `SetAITargetEvent` to stop mobs targeting
  protected players.
- History: stable-7 (MC 1.12) had no Brain AI. Brain AI arrived with villagers (1.14), piglins and hoglins (1.16),
  and the warden, frog and breeze later. No branch from api-8 to api-21 hooks Brain memories: `git grep ATTACK_TARGET`
  on api-21 finds nothing.
- Current behavior: the only site is `mixin/core/world/entity/MobMixin.java:126-145`, an inject on `Mob.setTarget`.
  `AbstractPiglin`, `Hoglin`, `Zoglin`, `Warden`, `Axolotl`, `Frog` and `Breeze` override `getTarget()` to read
  `Brain` memory `ATTACK_TARGET` (javap: `Mob.getTargetFromBrain`). They set targets through `StartAttacking`
  (`MemoryAccessor.set`), `Warden.setAttackTarget` or `Zoglin.setAttackTarget`, which never call `Mob.setTarget`.
  The same overrides bypass the vanish-aware `@Overwrite getTarget()` in `MobMixin.java:155`.
- Expected behavior: any server-side change of a mob's attack target posts `SetAITargetEvent`. Cancelling it keeps the
  old target, and `setTarget` replaces the new one.
- Suggested fix: add a `BrainMixin` on `setMemory(MemoryModuleType, Optional)` and `setMemoryWithExpiry`, filtered to
  `MemoryModuleType.ATTACK_TARGET` with the owning `Mob` known. The `Brain` has no owner reference, so stash it from
  `Mob.<init>`/`brainProvider`, or hook the callers: `StartAttacking`'s lambda, `Warden.setAttackTarget`,
  `Zoglin.setAttackTarget`. Post the existing `SCEF.callSetAttackTargetEvent`. On cancel, skip the write. On a
  replaced target, write the replacement.
- Test idea: spawn a hoglin and a mock player in adventure mode, register a listener that cancels `SetAITargetEvent`,
  tick 40, and assert the listener ran and `hoglin.getTarget()` is null. Today the listener never runs and the hoglin
  attacks.

### ME-07: The 1.21 Crafter fires no crafting, dispense or transfer events
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `CraftItemEvent.Craft`, `CraftItemEvent.Preview`, `DropItemEvent.Pre`, `DropItemEvent.Dispense`, `TransferInventoryEvent.Pre`/`Post`
- Context: The Crafter (released in 1.21) is a redstone autocrafter. It pushes its result into the container it faces
  or ejects it as an item, exactly like a dropper. The dropper posts `TransferInventoryEvent`, the dispenser posts
  `DropItemEvent.Pre`/`Dispense`, and players crafting post `CraftItemEvent`. Claim plugins that stop droppers from
  feeding chests in other claims, and economy/anti-dupe plugins that watch crafting, are blind to Crafter automation.
- History: there is no core or tracker mixin for `CrafterBlock` or `CrafterBlockEntity`; only
  `mixin/inventory/api/world/inventory/CrafterBlockBlockEntityMixin_Inventory_API.java` exists. This is a new
  1.21 platform block never wired to events.
- Current behavior: vanilla `CrafterBlock.dispenseFrom` runs from a scheduled block tick, assembles the recipe, and
  either calls the static `HopperBlockEntity.addItem(Container, Container, ItemStack, Direction)` on the facing
  container or calls the static `DefaultDispenseItemBehavior.spawnItem(...)` (javap). The dropper hook
  (`mixin/inventory/event/world/level/block/DropperBlockMixin_Inventory.java:108-110`) and the dispenser hooks
  (`mixin/tracker/world/level/block/DispenserBlockMixin_Tracker.java:57-94`,
  `DefaultDispenseItemBehaviorMixin_Tracker.java:51`) target `DropperBlock`, `DispenserBlock` and
  `DefaultDispenseItemBehavior.execute`. `CrafterBlock` extends `BaseEntityBlock` and calls the static `spawnItem`,
  so none of them apply. The ejected item reaches the world through a plain `SpawnEntityEvent` in the block-tick phase.
- Expected behavior: the result fires `CraftItemEvent.Craft` (crafting inventory = the Crafter grid). Insertion into a
  neighbour fires `TransferInventoryEvent.Pre`/`Post`. Ejection fires `DropItemEvent.Pre` then
  `DropItemEvent.Dispense`, with the Crafter block entity as cause.
- Suggested fix: add `CrafterBlockMixin_Tracker` that wraps `dispenseFrom` in the dispense phase (as
  `DispenserBlockMixin_Tracker` does), so ejected spawns pick up `DispensePhaseState.createSpawnEvent` →
  `DropItemEvent.Dispense`. Add `CrafterBlockMixin_Inventory` with `InventoryEventFactory.callTransferPre/Post`
  around the `HopperBlockEntity.addItem` call, copying `DropperBlockMixin_Inventory`, and a `DropItemEvent.Pre`
  before `spawnItem`. `CraftItemEvent.Craft` needs a `CraftingInventory` adapter for `CrafterBlockEntity`; if that
  is too large, ship the transfer and dispense events first.
- Test idea: a Crafter with a valid recipe facing air, powered once. Assert `EventRecorder.alsoRecord(DropItemEvent.Dispense.class)`
  sees one entry at the Crafter. Facing a chest, assert a `TransferInventoryEvent.Pre`. Both are absent today.

### ME-08: DropItemEvent.Pre's mutable list is mostly ignored
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `DropItemEvent.Pre`
- Context: `droppedItems()` is documented as "the mutable list of ItemStackSnapshots to be dropped". Loot plugins add
  bonus drops or replace items here.
- History: the single-item shortcut has been in `throwDropItemAndConstructEvent` since its creation (stable-7
  "gabizou - April 19th, 2018" javadoc). The dispenser `Pre` added on this branch (bced6ccb58) honours only cancel
  and empty. This is noted as a limitation of the fix, not a re-report of it.
- Current behavior: `SCEF:676-707` posts `Pre` with one snapshot and then uses `dropEvent.droppedItems().get(0)`
  (`SCEF:702`), so any added item is silently discarded. This covers every `Entity.spawnAtLocation` (all mob loot,
  `mixin/core/world/entity/EntityMixin.java:822`) and player drops
  (`mixin/tracker/server/level/ServerPlayerMixin_Tracker.java:90`).
  `mixin/tracker/core/dispenser/DefaultDispenseItemBehaviorMixin_Tracker.java:62` checks only `isEmpty()` and
  dispenses the original `stack` even if a listener replaced the item.
- Expected behavior: every snapshot left in `droppedItems()` is dropped, and a replaced item is what spawns.
- Suggested fix: in `EntityMixin.impl$throwDropItemConstructEvent`, spawn each additional snapshot as its own
  `ItemEntity` at the same position, under the same frame. Have `throwDropItemAndConstructEvent` return the list
  rather than the first element, and let `ServerPlayerMixin_Tracker` call `wrapped` per item. In the dispenser mixin,
  when the list differs from the original, shrink `stack` by one, `spawnItem` each listed snapshot, and return.
- Test idea: register `DropItemEvent.Pre` that adds a diamond, `/kill` a zombie, and assert a diamond `ItemEntity`
  exists. It does not today.

### ME-09: TameEntityEvent never fires for cats, and fires for ocelot "trust"
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `TameEntityEvent`
- Context: Pet-protection and claim plugins rely on `TameEntityEvent` to block or attribute taming.
- History: in 1.14 cats split from ocelots, and ocelots became untameable ("trusting"). The `OcelotMixin`
  carried over unchanged, and no `CatMixin` was ever added. TameEntityEvent mixins on stable-7, api-8, api-17 and
  api-21 are the same four: Wolf, Ocelot, Parrot, RunAroundLikeCrazy.
- Current behavior: `mixin/core/world/entity/animal/OcelotMixin.java:43-58` fires on the 1-in-3 trust roll.
  `WolfMixin.java:85-99` and `ParrotMixin.java:44-53` cover those animals. Vanilla `Cat.tryToTame` (private) calls
  `tame(Player)` on `nextInt(3) == 0` and is not hooked. Only `CatMixin_API` exists.
- Expected behavior: cat taming posts a cancellable `TameEntityEvent`. Ocelot trust is either left unposted or
  documented.
- Suggested fix: add `mixin/core/world/entity/animal/CatMixin` with `@Inject(method = "tryToTame", at =
  @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Cat;tame(Lnet/minecraft/world/entity/player/Player;)V"),
  cancellable = true)`, a copy of the Wolf one. On cancel, broadcast entity event 6 (smoke) and cancel.
- Test idea: give a mock player cod, call `cat.mobInteract` until tamed (or seed the random), and assert one
  `TameEntityEvent`. Today there are none.

### ME-10: Cancellation ignored on SleepingEvent.Tick and BreedingEvent.ReadyToMate; FindMate skips brain breeders
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `SleepingEvent.Tick`, `BreedingEvent.ReadyToMate`, `BreedingEvent.FindMate`
- Context: Both `Tick` and `ReadyToMate` are `Cancellable` in the API (`SleepingEvent.java:61`; `BreedingEvent
  extends Cancellable`). Plugins that cancel them see no effect.
- History: `SleepingEvent.Tick` has been posted without a cancellation check since stable-7 (`EntityPlayerMixin:382`),
  and that carried into api-8 and api-21. `ReadyToMate` was added in the api-8 work (7e5938cf08, 2020-02) and also
  never read its result.
- Current behavior:
  - `mixin/core/world/entity/player/PlayerMixin.java:178-192` posts `Tick` and always returns `true`.
  - `mixin/core/world/entity/AgableMobMixin.java:42-50` posts `ReadyToMate` at `setAge` RETURN when the age reaches 0
    and drops the result. That is the breeding-cooldown reset; the "made it known it is ready to breed" moment in
    1.21 is `Animal.setInLove(Player)`.
  - `BreedingEvent.FindMate` is posted only from `mixin/core/world/entity/ai/goal/BreedGoalMixin.java:69`. Brain
    breeders (axolotl, goat, frog, camel, sniffer, armadillo) pair through `AnimalMakeLove.findValidBreedPartner`
    and never fire it. They do still reach `Breed` through `AnimalMixin.finalizeSpawnChildFromBreeding`.
- Expected behavior: cancelling `Tick` wakes the sleeper (or at least stops the sleep from counting toward skipping
  the night). `ReadyToMate` fires when an animal enters love mode and cancelling keeps it out. `FindMate` fires for
  both AI styles.
- Suggested fix: in `PlayerMixin.impl$postSleepingEvent`, on cancel call `stopSleepInBed(true, true)` and return
  `false`. Move `ReadyToMate` to `Animal.setInLove(Player)` HEAD (cancellable) and keep or remove the `setAge` site.
  Add a `WrapOperation` on `AnimalMakeLove.findValidBreedPartner` that posts `FindMate` and maps DENY or cancel to
  `Optional.empty()`.
- Test idea: put a mock player to sleep in a bed, cancel `SleepingEvent.Tick`, tick 2, and assert
  `!player.isSleeping()`. Separately, feed a cow wheat while cancelling `ReadyToMate` and assert `!cow.isInLove()`.

### ME-11: ExpireEntityEvent fires for every Entity.discard(), and twice for item and XP-orb despawn
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `ExpireEntityEvent`
- Context: The javadoc describes natural expiry ("when an Endermite expires, or when LightningBolt expires").
  Loggers that record "item despawned" (lost-items reports, drop-party audits) get false positives on every pickup,
  merge, mob despawn and plugin removal, and duplicates on real despawns.
- History: 4c7108d436 "Implement generalized ExpireEntityEvent for entities being discarded" (2022-02-10) added the
  catch-all while the specific hooks stayed.
- Current behavior: `mixin/core/world/entity/EntityMixin.java:994-997` posts at `discard` TAIL for every entity.
  `mixin/core/world/entity/item/ItemEntityMixin.java:115-130` and `ExperienceOrbMixin.java:39-46` post at the
  `INVOKE discard` inside `tick` on despawn, then the TAIL hook posts again. The same applies to
  `LightningBoltMixin:97`, `EndermiteMixin:41` and the projectile hooks whenever they end in `discard()`. Item pickup
  (`ItemEntity.playerTouch` → `discard`) and merges also post it.
- Expected behavior: one `ExpireEntityEvent` per natural expiry, and none for pickup, merge or removal by other code.
- Suggested fix: delete `impl$throwExpireForDiscards` and keep the specific hooks. If the general hook is wanted for
  modded entities, restrict it to discards made outside a known removal path, or add a bridge flag set by the
  specific hooks so the TAIL hook skips.
- Test idea: spawn an item with age 5999, tick 2, and assert exactly one `ExpireEntityEvent`. Then have a mock player
  pick up a second item and assert zero.

### ME-12: UnleashEntityEvent is not fired for leashed boats (1.21 Leashable)
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `UnleashEntityEvent`
- Context: In 1.21, `Leashable` moved leash logic out of `Mob`, and boats became leashable. `LeashEntityEvent` was
  ported to the interface but `UnleashEntityEvent` was not.
- Current behavior: `mixin/core/world/entity/LeashableMixin.java:40-48` posts `LeashEntityEvent` from the static
  `Leashable.setLeashedTo(E, Entity, boolean)`. `mixin/core/world/entity/MobMixin.java:90-115` posts `Unleash` only
  inside `Mob.dropLeash`. `Boat` does not override `dropLeash`, so it runs the private static
  `Leashable.dropLeash(E, boolean, boolean)` unhooked (javap). `MobMixin` also casts to `(Living)`, though the API
  type is `Entity`.
- Suggested fix: move the unleash inject to `LeashableMixin` at HEAD of the private static `dropLeash(E, boolean,
  boolean)` (cancellable, holder pushed as cause). Then delete the `MobMixin` copy.
- Test idea: leash a boat to a fence knot, cancel `UnleashEntityEvent`, break the knot, and assert the boat is still
  leashed. Today the boat is unleashed with no event.

### ME-13: API events with no posting site at all: world-scoped registry events and SubjectDataUpdateEvent
- Severity: low / Confidence: verified (never constructed); likely (ServerWorld holds registries) / Platforms: all / Fix scale: small
- Events affected: `RegisterRegistryEvent.WorldScoped`, `RegisterRegistryValueEvent.WorldScoped`, `SubjectDataUpdateEvent`
- Current behavior: `src/main/java/org/spongepowered/common/event/lifecycle/AbstractRegisterRegistryEvent.java:108-127`
  and `AbstractRegisterRegistryValueEvent.java:126-140` define `WorldScopedImpl`, but nothing constructs them (only
  Game/Engine scopes are posted from `SpongeLifecycle.java:132-236`). The classes date from 717500b05f/38fd71f7f1
  (2020-12), and no branch through api-21 ever posted them.
  `src/main/java/org/spongepowered/common/service/server/permission/MemorySubjectData.java:52-56` tells subclasses
  to post `SubjectDataUpdateEvent` from `onUpdate()`, but the built-in service's subjects never do (no
  `createSubjectDataUpdateEvent` anywhere).
- Expected behavior: world-scoped registry events fire when a world is created or loaded, before `LoadWorldEvent`.
  The fallback permission service posts `SubjectDataUpdateEvent` asynchronously after each data change.
- Suggested fix: in `SpongeWorldManager` world load, post `WorldScopedImpl` for both events against the new world's
  registry holder. Override `onUpdate()` in the Sponge subject data to post `SubjectDataUpdateEvent` on the async
  scheduler.
- Test idea: register a `RegisterRegistryValueEvent.WorldScoped` listener and load a world with the world manager.
  Assert it ran.

### ME-14: LightningEvent.Pre fires only for weather strikes
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `LightningEvent.Pre`
- Current behavior: the only site is `mixin/core/server/level/ServerLevelMixin.java:430-440`, inside `tickChunk`.
  Channeling tridents (`ThrownTrident.onHitEntity`), `/summon lightning_bolt`, and plugin-spawned bolts skip `Pre`,
  though `LightningEvent.Strike`/`Post` still fire from `LightningBoltMixin`. stable-7 also fired `Pre` for
  `/summon` (`CommandSummonMixin:106`).
- Suggested fix: post `Pre` from a `ServerLevelMixin_Tracker.addFreshEntity`-side check for `LightningBolt` (before
  `SpawnEntityEvent.Pre`), and remove the `tickChunk` special case so every source is covered once.
- Test idea: summon a lightning bolt through the command dispatcher with a cancelling `Pre` listener, and assert no
  `LightningBolt` entity exists.

### ME-15: KickPlayerEvent covers only /kick and the API
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `KickPlayerEvent`
- Current behavior: `mixin/core/server/level/ServerPlayerMixin.java:266-286` (`bridge$kick`) is reached only from
  `KickCommandMixin` and `ServerPlayer.kick`. Vanilla disconnects through `connection.disconnect(...)` post nothing:
  `/ban` and `/ban-ip` on an online player, whitelist enforcement (`MinecraftServer.kickUnlistedPlayers`), idle
  timeout, duplicate login, and "Flying is not enabled". Coverage is the same as stable-7.
- Suggested fix: route the vanilla server-initiated kicks (ban commands, whitelist, idle, duplicate login) through
  `bridge$kick`. Leave protocol errors alone.
- Test idea: an online mock player is banned via the `/ban` dispatcher. Assert `KickPlayerEvent` fired.

### ME-16: Mob item pickups fire no ChangeInventoryEvent.Pickup.Pre or Pickup
- Severity: low / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `ChangeInventoryEvent.Pickup.Pre`, `ChangeInventoryEvent.Pickup`
- Current behavior: the posting sites are `src/main/java/org/spongepowered/common/event/inventory/InventoryEventFactory.java:91`
  (players, via `ItemEntityMixin_Inventory`) and `:143` (hoppers and hopper minecarts via the static
  `HopperBlockEntity.addItem(Container, ItemEntity)`). `Mob.pickUpItem` (zombies and other mobs with
  `canPickUpLoot`), `Allay`, `Villager`, `Piglin` and `Fox` take items with no event. Coverage is the same as
  stable-7. The API commit at this baseline adds `Keys.CAN_PICK_UP_LOOT`, so plugins can now toggle the behaviour
  but cannot veto a single pickup.
- Suggested fix: inject on `Mob.pickUpItem(ItemEntity)` HEAD (and on the `Allay`/`InventoryCarrier.pickUpItem` path)
  to post `Pickup.Pre` with the mob's equipment or carried inventory, and cancel on veto.
- Test idea: a zombie with `CAN_PICK_UP_LOOT` next to a sword item, a cancelling listener, tick 20, and assert the
  sword is still on the ground.

---

## Coverage

Examined:
- All 291 event interfaces under `org.spongepowered.api.event` (appendix). For each: every factory call or lifecycle
  `Impl` construction in `src`, `vanilla`, `forge` and `neoforge`, and the callers of the `SpongeCommonEventFactory`,
  `InventoryEventFactory` and `DamageEventUtil` helpers.
- History on `origin/stable-7`, `api-8`, `api-10`, `api-11`, `api-14`, `api-17` and `api-21` for every finding.
- Vanilla 1.21.1 call sites checked with javap: `JukeboxSongPlayer`, `JukeboxBlockEntity`, `FlowingFluid`,
  `ServerLevel` sound methods, `Leashable`, `Boat`, `Mob`, the brain-AI mobs, `StartAttacking`, `AnimalMakeLove`,
  `Cat`, `CrafterBlock` and `WitherBoss`.
- A sweep of every create site for cancellable events whose result is never read. The transaction-generated
  events (`ClickContainerEvent.*`, `ChangeInventoryEvent.*`, `ChangeBlockEvent.All`, `NotifyNeighborBlockEvent`,
  `ScheduleBlockUpdateEvent`, `SpawnEntityEvent` from transactions) take their cancellation from the transaction
  machinery and were not counted. The two real misses are ME-10.
- Mutable surface spot-checked and found honoured: `SetAITargetEvent.setTarget`, `ExplosionEvent.Detonate` filters,
  `ChangeInventoryEvent.Pickup.Pre.setCustom`, `CooldownEvent.Set.setNewCooldown`, `ChangeWeatherEvent`,
  `ChangeEntityEquipmentEvent` custom/invalid, `KickPlayerEvent.message`, `DestructEntityEvent.Death.keepInventory`
  (players), and `InteractBlockEvent.Secondary` useItem/useBlock `FALSE`.

Not covered or only partly covered:
- Setter semantics of chat, connection, command, advancement and criterion events, `CraftItemEvent.Preview` custom
  results, `EnchantItemEvent` and `UpdateAnvilEvent` outputs, and `InteractBlockEvent.Secondary` `Tristate.TRUE`
  (force-use while sneaking). I did not check whether `TRUE` forces anything.
- Damage-modifier correctness and which non-living entities post `DamageEntityEvent`/`AttackEntityEvent`. Sites
  exist for item frames, paintings, vehicles, end crystals, XP orbs, shulker bullets, items and armor stands. I did
  not check fireball deflection or interaction entities.
- Forge/Neo translation of platform events. That is another auditor's lens; I counted only their factory call sites.
- No runtime confirmation. Everything is static reading plus vanilla bytecode. The ME-04 eject case and the ME-05
  `ClassCastException` would be confirmed by the suggested gametests.
- Campfire `CookingEvent.Start` (`placeFood` posts nothing) is noted in the table only.

## Adjacent observations

- Cause tracking: these `EventContextKeys` are never set anywhere in the implementation: `NEIGHBOR_NOTIFY_SOURCE`,
  `BLOCK_EVENT_QUEUE`, `WEAPON`, `PLAYER_BREAK`, `PLUGIN`, `SIMULATED_PLAYER`.
- Transactions/migration TODO: `tx/world/EntityPerformingDropsTransaction.java:134` has a TODO `restore()` no-op, so a
  cancelled `HarvestEntityEvent` relies only on child spawn cancellation.
- Migration TODO: `mixin/core/world/entity/decoration/ArmorStandMixin.java:142` says to make `keepInventory()`
  actually prevent armor-stand drops.
- Migration TODO: `mixin/tracker/server/level/ServerLevelMixin_Tracker.java:635` skips `SpawnEntityEvent.Pre` and
  logging for off-thread entity adds ("TODO - async entity spawn logging").
- Migration TODO: `mixin/tracker/server/level/ServerPlayerGameModeMixin_Tracker.java:150`/`:199` "TODO: API 14
  composite event" for inventory changes during block use.
- Vanish: the brain-AI `getTarget()` overrides (ME-06) also bypass `MobMixin`'s vanish-aware `@Overwrite getTarget()`,
  so untargetable vanished players can still be attacked by piglins, hoglins and wardens.
- Ordering: natural `MoveEntityEvent`/`RotateEntityEvent` (`TrackingUtil.java:118-123`) fire only for root
  entities ticked by `ServerLevel`. Passengers moved by their vehicle fire none, and `ServerPlayer` ticks also run
  `callNaturalMoveEntityEvent` alongside the packet-driven move events. Worth a check for double posting.

## Appendix: coverage table

Status: `yes` (posted), `partial` (posted for some documented cases), `wrong subtype`, `over-fired`, `no` (never
posted), `base` (abstract parent, posted through its children), `n/a` (plugin-posted or helper type). "Where" lists
up to three factory call sites (file:line). Lifecycle rows give the `Impl` site in Notes.

| Event | Status | Where | Notes |
|---|---|---|---|
| `EconomyTransactionEvent` | n/a | - | Posted by economy plugins; no impl site expected |
| `SpawnEntityEvent` | partial | IPhaseState:377, PacketCommandState:92 | Generic spawn; block and death drops land here instead of DropItemEvent.Destruct (ME-01) |
| `SpawnEntityEvent.Pre` | yes | ServerLevelMixin_Tracker:649 |  |
| `SpawnEntityEvent.Custom` | yes | EntityUtil:131 | Plugin spawns through EntityUtil |
| `AttackEntityEvent` | yes | DamageEventUtil:319, DamageEventUtil:417 |  |
| `HarvestEntityEvent` | yes | EntityPerformingDropsTransaction:129 | restore() is a TODO no-op (adjacent) |
| `ChangeEntityEquipmentEvent` | yes | InventoryEventFactory:437 |  |
| `ChangeEntityEquipmentEvent.Break` | yes | InventoryEventFactory:435 |  |
| `ChangeEntityWorldEvent` | base | - | Abstract parent |
| `ChangeEntityWorldEvent.Pre` | yes | EventHooks:46, EntityTravelToDimensionEventMixin_Forge:70, EntityTravelToDimensionEventMixin_Neo:71 |  |
| `ChangeEntityWorldEvent.Reposition` | yes | EntityMixin:546, TeleportCommandMixin:140 |  |
| `ChangeEntityWorldEvent.Post` | yes | EntityMixin:265, ServerPlayerMixin:516, TeleportCommandMixin:178 |  |
| `ExpireEntityEvent` | over-fired | EntityMixin:991, EntityMixin:996, LightningBoltMixin:97 | Every Entity.discard(), twice for item/XP-orb despawn (ME-11) |
| `InvokePortalEvent` | base | - | Abstract parent |
| `InvokePortalEvent.Enter` | yes | EntityMixin:443 |  |
| `InvokePortalEvent.Prepare` | yes | PortalProcessorMixin:101 |  |
| `InvokePortalEvent.Execute` | yes | PortalProcessorMixin:124 |  |
| `DamageEntityEvent` | yes | DamageEventUtil:333, DamageEventUtil:375 |  |
| `UnleashEntityEvent` | partial | MobMixin:110 | Mob.dropLeash only; leashed boats never fire (ME-12) |
| `MoveEntityEvent` | yes | EntityMixin:584, LivingEntityMixin:216, SpongeCommonEventFactory:464 | Packets, teleports, natural move of ticked root entities |
| `RotateEntityEvent` | yes | PlayerListMixin:544, SpongeCommonEventFactory:486, TeleportCommandMixin:157 |  |
| `InteractEntityEvent` | base | - | Abstract parent |
| `InteractEntityEvent.Primary` | yes | SpongeCommonEventFactory:275 |  |
| `InteractEntityEvent.Secondary` | base | - | Abstract parent |
| `InteractEntityEvent.Secondary.At` | yes | SpongeCommonEventFactory:290 |  |
| `InteractEntityEvent.Secondary.On` | yes | SpongeCommonEventFactory:289 |  |
| `CollideEntityEvent` | yes | SpongeCommonEventFactory:163 |  |
| `CollideEntityEvent.Impact` | yes | SpongeCommonEventFactory:624 |  |
| `ItemMergeWithItemEvent` | yes | ItemEntityMixin:141 |  |
| `AnimateHandEvent` | yes | ServerGamePacketListenerImplMixin:407 |  |
| `LeashEntityEvent` | yes | LeashableMixin:45 |  |
| `PlayerChangeClientSettingsEvent` | yes | ServerPlayerMixin:787 |  |
| `ConstructEntityEvent` | base | - | Abstract parent |
| `ConstructEntityEvent.Pre` | yes | BlockMixin:92, BlockMixin:123, EnderEyeItemMixin:96 | Best effort per API javadoc |
| `ConstructEntityEvent.Post` | yes | PersistentEntitySectionManagerMixin:78 |  |
| `RideEntityEvent` | base | - | Abstract parent |
| `RideEntityEvent.Mount` | yes | EntityMixin:613 |  |
| `RideEntityEvent.Dismount` | yes | EntityMixin:637 |  |
| `TameEntityEvent` | partial | OcelotMixin:52, ParrotMixin:53, RunAroundLikeCrazyGoalMixin:61 | Wolf, parrot, horse-likes; no cats; ocelot fires on trust (ME-09) |
| `BreedingEvent` | base | - | Abstract parent |
| `BreedingEvent.ReadyToMate` | partial | AgableMobMixin:47 | Fires on setAge(0); cancellation ignored (ME-10) |
| `BreedingEvent.FindMate` | partial | BreedGoalMixin:69 | BreedGoal only; brain breeders (axolotl, goat, frog, camel, sniffer, armadillo) skip it (ME-10) |
| `BreedingEvent.Breed` | yes | AnimalMixin:58 |  |
| `SetAITargetEvent` | partial | SpongeCommonEventFactory:633 | Mob.setTarget only; brain-AI mobs never fire (ME-06) |
| `IgniteEntityEvent` | yes | EntityMixin:885 |  |
| `KickPlayerEvent` | partial | ServerPlayerMixin:270 | /kick and API kick only; idle, /ban, whitelist, duplicate-login disconnects skip it (ME-15) |
| `DestructEntityEvent` | partial | EntityMixin_Tracker:147 | Non-living KILLED/DISCARDED only; living despawn fires nothing |
| `DestructEntityEvent.Death` | yes | SpongeCommonEventFactory:521 |  |
| `ResourcePackStatusEvent` | yes | ServerCommonPacketListenerImplMixin:148 |  |
| `BanIpEvent` | yes | SpongeBanService:185 | Vanilla lists are SpongeUserBanList/SpongeIPBanList, so commands route through the service |
| `GoalEvent` | base | - | Abstract parent |
| `GoalEvent.Add` | yes | GoalSelectorMixin:77 |  |
| `GoalEvent.Remove` | yes | GoalSelectorMixin:121 |  |
| `CooldownEvent` | base | - | Abstract parent |
| `CooldownEvent.Set` | yes | ServerItemCooldownsMixin:62 |  |
| `CooldownEvent.End` | yes | ServerItemCooldownsMixin:75 |  |
| `DefuseExplosiveEvent` | base | - | Abstract parent |
| `DefuseExplosiveEvent.Pre` | yes | FusedExplosiveBridge:66 |  |
| `DefuseExplosiveEvent.Post` | yes | FusedExplosiveBridge:75 |  |
| `RespawnPlayerEvent` | base | - | Abstract parent |
| `RespawnPlayerEvent.SelectWorld` | yes | ServerPlayerMixin:989 |  |
| `RespawnPlayerEvent.Recreate` | yes | PlayerListMixin:531 |  |
| `RespawnPlayerEvent.Post` | yes | PlayerListMixin:565 |  |
| `DetonateExplosiveEvent` | partial | SpongeCommonEventFactory:639 | No Wither spawn blast (ME-05) |
| `PrimeExplosiveEvent` | base | - | Abstract parent |
| `PrimeExplosiveEvent.Pre` | partial | FusedExplosiveBridge:49 | Creeper, TNT, TNT minecart, firework; not Wither (ME-05) |
| `PrimeExplosiveEvent.Post` | partial | FusedExplosiveBridge:58 | As Pre (ME-05) |
| `RconConnectionEvent` | base | - | Abstract parent |
| `RconConnectionEvent.Connect` | yes | RconClientMixin:112 |  |
| `RconConnectionEvent.Auth` | yes | RconClientMixin:194 |  |
| `RconConnectionEvent.Disconnect` | yes | RconClientMixin:83 |  |
| `RegisterBuilderEvent` | yes | - | RegisterBuilderEventImpl, SpongeLifecycle:116 |
| `RefreshGameEvent` | yes | SpongeCommand:444 |  |
| `RegisterRegistryEvent` | base | - | Abstract parent |
| `RegisterRegistryEvent.GameScoped` | yes | - | AbstractRegisterRegistryEvent, SpongeLifecycle:147 |
| `RegisterRegistryEvent.EngineScoped` | yes | - | SpongeLifecycle:218, :231 |
| `RegisterRegistryEvent.WorldScoped` | no | - | WorldScopedImpl never constructed (ME-13) |
| `StartedEngineEvent` | yes | SpongeLifecycle:250 |  |
| `PardonIpEvent` | yes | SpongeBanService:163 |  |
| `StoppedGameEvent` | yes | SpongeLifecycle:277 |  |
| `RegisterDataEvent` | yes | - | RegisterDataEventImpl, SpongeLifecycle:167 |
| `RegisterFactoryEvent` | yes | - | RegisterFactoryEventImpl, SpongeLifecycle:111 |
| `RegisterDataPackValueEvent` | yes | - | SpongeDataPackManager:132 |
| `ServerSideConnectionEvent` | base | - | Abstract parent |
| `ServerSideConnectionEvent.Intent` | yes | MemoryServerHandshakePacketListenerImplMixin:66, ServerHandshakePacketListenerImplMixin:85, :101 |  |
| `ServerSideConnectionEvent.ProfileScoped` | base | - | Parent of Auth/Login/Join/... |
| `ServerSideConnectionEvent.Auth` | yes | ServerLoginPacketListenerImplMixin:211 |  |
| `ServerSideConnectionEvent.Handshake` | yes | ServerLoginPacketListenerImplMixin:346 |  |
| `ServerSideConnectionEvent.Configuration` | yes | ServerConfigurationPacketListenerImplMixin:152 |  |
| `ServerSideConnectionEvent.Login` | yes | PlayerListMixin:311 |  |
| `ServerSideConnectionEvent.Join` | yes | PlayerListMixin:446 |  |
| `ServerSideConnectionEvent.Leave` | yes | ServerGamePacketListenerImplMixin:476 |  |
| `ServerSideConnectionEvent.Disconnect` | yes | SpongeEngineConnection:127 |  |
| `RegisterCommandEvent` | yes | - | RegisterCommandEventImpl, SpongeCommandManager:550 |
| `RegisterCommandEvent.Result` | n/a | - | Return type, not an event |
| `RegisterChannelEvent` | yes | - | SpongeLifecycle:183 |
| `ConstructPluginEvent` | yes | SpongeLifecycle:209 |  |
| `ProvideServiceEvent` | base | - | Abstract parent |
| `ProvideServiceEvent.GameScoped` | yes | - | SpongeGameScopedServiceProvider:63 |
| `ProvideServiceEvent.EngineScoped` | yes | - | SpongeServerScopedServiceProvider:91 |
| `RegisterRegistryValueEvent` | base | - | Abstract parent |
| `RegisterRegistryValueEvent.RegistryStep` | n/a | - | Helper type |
| `RegisterRegistryValueEvent.BuiltIn` | yes | - | SpongeLifecycle:132 |
| `RegisterRegistryValueEvent.GameScoped` | yes | - | SpongeLifecycle:155 |
| `RegisterRegistryValueEvent.EngineScoped` | yes | - | SpongeLifecycle:223, :236 |
| `RegisterRegistryValueEvent.WorldScoped` | no | - | WorldScopedImpl never constructed (ME-13) |
| `StartingEngineEvent` | yes | SpongeLifecycle:244 |  |
| `ChangeWorldBorderEvent` | base | - | Abstract parent |
| `ChangeWorldBorderEvent.World` | yes | WorldBorderMixin:161 |  |
| `ChangeWorldBorderEvent.Player` | yes | ServerPlayerMixin_API:271 |  |
| `LoadedGameEvent` | yes | SpongeLifecycle:256 |  |
| `LoadWorldEvent` | yes | MinecraftServerMixin:250, SpongeWorldManager:914 |  |
| `ExplosionEvent` | base | - | Abstract parent |
| `ExplosionEvent.Pre` | yes | ServerLevelMixin:260, ServerLevelMixin_Tracker:314 |  |
| `ExplosionEvent.Detonate` | yes | ExplosionMixin:155 |  |
| `ChunkEvent` | base | - | Abstract parent |
| `ChunkEvent.WorldScoped` | base | - | Parent of chunk events |
| `ChunkEvent.Blocks` | base | - | Abstract parent |
| `ChunkEvent.Blocks.Load` | yes | ChunkStatusTasksMixin:103 |  |
| `ChunkEvent.Blocks.Save` | base | - | Abstract parent |
| `ChunkEvent.Blocks.Save.Pre` | yes | ChunkMapMixin:148 |  |
| `ChunkEvent.Blocks.Save.Post` | yes | IOWorkerMixin:102 |  |
| `ChunkEvent.Entities` | base | - | Abstract parent |
| `ChunkEvent.Entities.Load` | yes | EntityStorageMixin:79 |  |
| `ChunkEvent.Entities.Save` | base | - | Abstract parent |
| `ChunkEvent.Entities.Save.Pre` | yes | EntityStorageMixin:96 |  |
| `ChunkEvent.Entities.Save.Post` | yes | IOWorkerMixin:110 |  |
| `ChunkEvent.Unload` | base | - | Abstract parent |
| `ChunkEvent.Unload.Pre` | yes | ChunkHolderMixin:90 |  |
| `ChunkEvent.Unload.Post` | yes | ChunkHolderMixin:100 |  |
| `ChunkEvent.Generated` | yes | GenerationChunkHolderMixin:82 |  |
| `ChunkEvent.Load` | yes | ChunkHolderMixin:78 |  |
| `RegisterTagEvent` | yes | - | RegisterTagEventImpl, SpongeLifecycle:297 |
| `RegisterTagEvent.TagStep` | n/a | - | Helper type |
| `ChangeWeatherEvent` | yes | ServerLevelMixin:399 |  |
| `PlayerChatEvent` | base | - | Abstract parent |
| `PlayerChatEvent.Submit` | yes | PlayerListMixin:635 |  |
| `PlayerChatEvent.Decorate` | yes | ServerPlayerMixin_API:220, SpongeChatDecorator:50 |  |
| `StoppingEngineEvent` | yes | SpongeLifecycle:264 |  |
| `SystemMessageEvent` | yes | PlayerListMixin:605 |  |
| `UnloadWorldEvent` | yes | MinecraftServerMixin:290, SpongeWorldManager:764 |  |
| `ClientPingServerEvent` | yes | SpongeStatusResponse:275 |  |
| `QueryServerEvent` | base | - | Abstract parent |
| `QueryServerEvent.Basic` | yes | QueryThreadGs4Mixin:76 |  |
| `QueryServerEvent.Full` | yes | QueryThreadGs4Mixin:104 |  |
| `SaveWorldEvent` | base | - | Abstract parent |
| `SaveWorldEvent.Pre` | yes | ServerLevelMixin:355 |  |
| `SaveWorldEvent.Post` | yes | ServerLevelMixin:387 |  |
| `BanUserEvent` | yes | SpongeBanService:180 |  |
| `SleepingEvent` | base | - | Abstract parent |
| `SleepingEvent.Pre` | yes | BedBlockMixin:56, VillagerMixin:60 |  |
| `SleepingEvent.Tick` | partial | PlayerMixin:186 | Cancellation ignored (ME-10) |
| `SleepingEvent.Failed` | yes | BedBlockMixin:68, ServerPlayerMixin:875 |  |
| `SleepingEvent.Finish` | yes | LivingEntityMixin:547 |  |
| `CreateMapEvent` | yes | SpongeCommonEventFactory:788 |  |
| `LightningEvent` | base | - | Abstract parent |
| `LightningEvent.Pre` | partial | ServerLevelMixin:436 | Weather strikes only; Channeling, /summon, API spawns skip it (ME-14) |
| `LightningEvent.Strike` | yes | LightningBoltMixin:73 |  |
| `LightningEvent.Post` | yes | LightningBoltMixin:95 |  |
| `DropItemEvent` | base | - | Abstract parent |
| `DropItemEvent.Pre` | partial | SpongeCommonEventFactory:683, DefaultDispenseItemBehaviorMixin_Tracker:61 | Entity spawnAtLocation, player drops, dispenser; never for block drops; extra list items dropped (ME-01, ME-08) |
| `DropItemEvent.Destruct` | partial | ExplosionState:106, BlockEventTickPhaseState:130 | Explosions and piston drops only (ME-01) |
| `DropItemEvent.Dispense` | partial | DispensePhaseState:60, DropInventoryState:60, ItemTossEventMixin_Forge:82 | Dispenser, Q-drop, Forge/Neo toss; not the Crafter (ME-07) |
| `DropItemEvent.Close` | yes | CloseWindowState:57 |  |
| `DropItemEvent.Custom` | n/a | - | Posted by plugins |
| `CraftItemEvent` | base | - | Abstract parent |
| `CraftItemEvent.Preview` | partial | ContainerBasedTransaction:292, CraftingPreviewTransaction:80 | Player menus; not the Crafter (ME-07) |
| `CraftItemEvent.Craft` | partial | ContainerBasedTransaction:273 | Player menus; not the Crafter (ME-07) |
| `PardonUserEvent` | yes | SpongeBanService:157 |  |
| `UpdateAnvilEvent` | yes | InventoryEventFactory:422 |  |
| `EnchantItemEvent` | base | - | Abstract parent |
| `EnchantItemEvent.CalculateLevelRequirement` | yes | InventoryEventFactory:453 |  |
| `EnchantItemEvent.CalculateEnchantment` | yes | InventoryEventFactory:473 |  |
| `EnchantItemEvent.Post` | yes | InventoryEventFactory:497 |  |
| `FishingEvent` | base | - | Abstract parent |
| `FishingEvent.Start` | yes | FishingRodItemMixin:81 |  |
| `FishingEvent.HookEntity` | yes | FishingHookMixin:67 |  |
| `FishingEvent.Stop` | yes | FishingHookMixin:75, :85, :97 |  |
| `InteractItemEvent` | base | - | Abstract parent |
| `InteractItemEvent.Primary` | yes | SpongeCommonEventFactory:299 |  |
| `InteractItemEvent.Secondary` | yes | SpongeCommonEventFactory:308 |  |
| `UseItemStackEvent` | base | - | Abstract parent |
| `UseItemStackEvent.Start` | yes | LivingEntityMixin:310 |  |
| `UseItemStackEvent.Tick` | yes | LivingEntityMixin:364 |  |
| `UseItemStackEvent.Stop` | yes | LivingEntityMixin:481 |  |
| `UseItemStackEvent.Finish` | yes | LivingEntityMixin:408 |  |
| `UseItemStackEvent.Replace` | yes | LivingEntityMixin:448 |  |
| `UseItemStackEvent.Reset` | yes | LivingEntityMixin:507 |  |
| `ChangeInventoryEvent` | yes | InventoryEventFactory:212, PlayerInventoryTransaction:94 |  |
| `ChangeInventoryEvent.Held` | yes | SetCarriedItemTransaction:73 |  |
| `ChangeInventoryEvent.SwapHand` | yes | PlayerInventoryTransaction:96 |  |
| `ChangeInventoryEvent.Drop` | base | - | Abstract parent |
| `ChangeInventoryEvent.Drop.Single` | yes | DropFromPlayerInventoryTransaction:77 |  |
| `ChangeInventoryEvent.Drop.Full` | yes | DropFromPlayerInventoryTransaction:74 |  |
| `ChangeInventoryEvent.Pickup` | partial | InventoryEventFactory:224, PlayerInventoryTransaction:95 | Players, hoppers; mob pickups never (ME-16) |
| `ChangeInventoryEvent.Pickup.Pre` | partial | InventoryEventFactory:95, InventoryEventFactory:149 | Players, hoppers; mob pickups never (ME-16) |
| `TransferInventoryEvent` | base | - | Abstract parent |
| `TransferInventoryEvent.Pre` | partial | InventoryEventFactory:322 | Hoppers (block and minecart), droppers; not the Crafter (ME-07) |
| `TransferInventoryEvent.Post` | partial | InventoryEventFactory:353 | As Pre (ME-07) |
| `ExecuteCommandEvent` | base | - | Abstract parent |
| `ExecuteCommandEvent.Pre` | yes | SpongeCommandDispatcher:295 |  |
| `ExecuteCommandEvent.Post` | yes | ExecuteCommandMixin:98, SpongeCommandDispatcher:163, SpongeCommandManager:345 |  |
| `ClickContainerEvent` | base | - | Abstract parent |
| `ClickContainerEvent.Primary` | yes | PrimaryInventoryClickState:60 |  |
| `ClickContainerEvent.Middle` | yes | MiddleInventoryClickState:66 |  |
| `ClickContainerEvent.Secondary` | yes | SecondaryInventoryClickState:62 |  |
| `ClickContainerEvent.Creative` | base | - | Abstract parent |
| `ClickContainerEvent.Creative.Drop` | yes | ClickCreativeMenuTransaction:94 |  |
| `ClickContainerEvent.Creative.Set` | yes | ClickCreativeMenuTransaction:84 |  |
| `ClickContainerEvent.Shift` | base | - | Abstract parent |
| `ClickContainerEvent.Shift.Primary` | yes | PrimaryInventoryShiftClick:64 |  |
| `ClickContainerEvent.Shift.Secondary` | yes | SecondaryInventoryShiftClickState:65 |  |
| `ClickContainerEvent.Double` | yes | DoubleClickInventoryState:69 |  |
| `ClickContainerEvent.Drop` | base | - | Abstract parent |
| `ClickContainerEvent.Drop.Single` | yes | DropItemInsideWindowState:72 |  |
| `ClickContainerEvent.Drop.Full` | yes | DropItemInsideWindowState:75 |  |
| `ClickContainerEvent.Drop.Outside` | base | - | Abstract parent |
| `ClickContainerEvent.Drop.Outside.Primary` | yes | DropItemOutsideWindowState:73 |  |
| `ClickContainerEvent.Drop.Outside.Secondary` | yes | DropItemOutsideWindowState:76 |  |
| `ClickContainerEvent.Drag` | base | - | Abstract parent |
| `ClickContainerEvent.Drag.Primary` | yes | PrimaryDragInventoryStopState:61 |  |
| `ClickContainerEvent.Drag.Secondary` | yes | SecondaryDragInventoryStopState:61 |  |
| `ClickContainerEvent.Drag.Middle` | yes | MiddleDragInventoryStopState:61 |  |
| `ClickContainerEvent.Recipe` | base | - | Abstract parent |
| `ClickContainerEvent.Recipe.Single` | yes | PlaceCraftingRecipeTransaction:83 |  |
| `ClickContainerEvent.Recipe.All` | yes | PlaceCraftingRecipeTransaction:77 |  |
| `ClickContainerEvent.SelectTrade` | yes | SelectTradeTransaction:71 |  |
| `ClickContainerEvent.NumberPress` | yes | SwitchHotbarNumberPressState:63 |  |
| `InteractContainerEvent` | base | - | Abstract parent |
| `InteractContainerEvent.Open` | yes | InventoryEventFactory:252, OpenMenuTransaction:84 |  |
| `InteractContainerEvent.Close` | yes | CloseMenuTransaction:93, ServerPlayerMixin_Inventory:265 |  |
| `AdvancementTreeEvent` | base | - | Abstract parent |
| `AdvancementTreeEvent.GenerateLayout` | yes | TreeNodePositionMixin:46 |  |
| `AdvancementEvent` | base | - | Abstract parent |
| `AdvancementEvent.Grant` | yes | PlayerAdvancementsMixin:197 |  |
| `AdvancementEvent.Revoke` | yes | PlayerAdvancementsMixin:223 |  |
| `SubjectDataUpdateEvent` | no | - | Built-in permission service never posts (ME-13) |
| `ChangeDataHolderEvent` | base | - | Abstract parent |
| `ChangeDataHolderEvent.ValueChange` | yes | GenericMutableDataProviderBase:262, SynchedEntityDataMixin:103, EntityMixin:897 | API offers plus a few vanilla paths; best effort |
| `PlaySoundEvent` | base | - | Abstract parent |
| `PlaySoundEvent.Broadcast` | yes | SpongeCommonEventFactory:726 | Wither spawn, dragon death, end portal (all global level events) |
| `PlaySoundEvent.FromJukebox` | base | - | Abstract parent |
| `PlaySoundEvent.FromJukebox.Start` | wrong subtype | SpongeCommonEventFactory:739 | Only for song registry id 0 (ME-04) |
| `PlaySoundEvent.FromJukebox.Stop` | wrong subtype | SpongeCommonEventFactory:741 | Fires on every other song start, never on stop (ME-04) |
| `PlaySoundEvent.AtEntity` | no | SpongeCommonEventFactory:751 (dead helper) | Helper has no caller since 43563806cd (ME-03) |
| `PlaySoundEvent.NoteBlock` | yes | SpongeCommonEventFactory:759 |  |
| `CollideBlockEvent` | base | - | Abstract parent |
| `CollideBlockEvent.Move` | yes | SpongeCommonEventFactory:559 |  |
| `CollideBlockEvent.Fall` | yes | SpongeCommonEventFactory:562 |  |
| `CollideBlockEvent.StepOn` | yes | SpongeCommonEventFactory:565 |  |
| `CollideBlockEvent.Inside` | yes | SpongeCommonEventFactory:568 |  |
| `CollideBlockEvent.Impact` | yes | SpongeCommonEventFactory:610 |  |
| `CriterionEvent` | base | - | Abstract parent |
| `CriterionEvent.Grant` | yes | AdvancementProgressMixin:277 |  |
| `CriterionEvent.Revoke` | yes | AdvancementProgressMixin:337 |  |
| `CriterionEvent.Score` | base | - | Abstract parent |
| `CriterionEvent.Score.Change` | yes | AdvancementProgressMixin:273, :332, SpongeScoreCriterionProgress:99 |  |
| `CriterionEvent.Score.Grant` | yes | AdvancementProgressMixin:270, :328, SpongeScoreCriterionProgress:96 |  |
| `CriterionEvent.Score.Revoke` | yes | AdvancementProgressMixin:267, :324, SpongeScoreCriterionProgress:93 |  |
| `CriterionEvent.Trigger` | yes | CriterionTrigger_ListenerMixin:91, SpongeCriterionTrigger:117 |  |
| `TickBlockEvent` | base | - | Abstract parent |
| `TickBlockEvent.Scheduled` | yes | TrackingUtil:178, TrackingUtil:212 |  |
| `TickBlockEvent.Random` | yes | TrackingUtil:251, TrackingUtil:290 |  |
| `ChangeBlockEvent` | base | - | Abstract parent |
| `ChangeBlockEvent.Pre` | partial | SpongeCommonEventFactory:264, EnderMan_EndermanLeaveBlockGoalMixin:97 | Fire, piston, block events, spawn protection, enderman, mayBuild; never fluids (ME-02) |
| `ChangeBlockEvent.All` | yes | BlockEventBasedTransaction:107, BlockEvent_BreakEventMixin_Forge:89, BlockEvent_BreakEventMixin_Neo:91 |  |
| `ChangeBlockEvent.Post` | yes | BlockTransactionType:98 |  |
| `ChangeSignEvent` | yes | ServerGamePacketListenerImplMixin:515 |  |
| `ScheduleBlockUpdateEvent` | yes | ScheduleUpdateTransaction:105 |  |
| `CookingEvent` | base | - | Abstract parent |
| `CookingEvent.Recipe` | base | - | Abstract parent |
| `CookingEvent.Recipe.Single` | yes | PlaceCookingRecipeTransaction:89 |  |
| `CookingEvent.Recipe.All` | yes | PlaceCookingRecipeTransaction:81 |  |
| `CookingEvent.Start` | partial | AbstractFurnaceBlockEntityMixin_Vanilla:93, _Forge:98, _Neo:93 | Furnace family; campfire placeFood fires nothing |
| `CookingEvent.ConsumeFuel` | yes | AbstractFurnaceBlockEntityMixin:85 |  |
| `CookingEvent.Tick` | yes | CampfireBlockEntityMixin:88, AbstractFurnaceBlockEntityMixin_Vanilla:99, :116 |  |
| `CookingEvent.Interrupt` | yes | AbstractFurnaceBlockEntityMixin:151 |  |
| `CookingEvent.Finish` | yes | CampfireBlockEntityMixin:107, AbstractFurnaceBlockEntityMixin_Vanilla:169 |  |
| `InteractBlockEvent` | base | - | Abstract parent |
| `InteractBlockEvent.Primary` | base | - | Abstract parent |
| `InteractBlockEvent.Primary.Start` | yes | SpongeCommonEventFactory:330 |  |
| `InteractBlockEvent.Primary.Stop` | yes | SpongeCommonEventFactory:333 |  |
| `InteractBlockEvent.Primary.Finish` | yes | SpongeCommonEventFactory:353 |  |
| `InteractBlockEvent.Secondary` | yes | SpongeCommonEventFactory:362 |  |
| `NotifyNeighborBlockEvent` | yes | NeighborNotification:163 |  |
| `BrewingEvent` | base | - | Abstract parent |
| `BrewingEvent.Start` | yes | BrewingStandBlockEntityMixin:149 |  |
| `BrewingEvent.ConsumeFuel` | yes | BrewingStandBlockEntityMixin:91 |  |
| `BrewingEvent.Tick` | yes | BrewingStandBlockEntityMixin:166 |  |
| `BrewingEvent.Interrupt` | yes | BrewingStandBlockEntityMixin:145 |  |
| `BrewingEvent.Finish` | yes | BrewingStandBlockEntityMixin:138 |  |

Filtered out of the table as non-event types: `EventContextKey*`, `CauseStackManager*`, `EventManager`,
`EventListener*`, `Cancellable`, `Event`, `GenericEvent`, `TristateResult`, `MessageCancellable`, the damage
types/modifiers/sources, `SpawnType`/`MovementType`/`DismountType`, `ClientPingServerEvent.Response*` (data
holders), and the marker parents `AffectEntityEvent`, `AffectItemStackEvent`, `AffectSlotEvent`, `AudienceMessageEvent`,
`MessageEvent`, `InteractEvent`, `CollideEvent`, `LifecycleEvent`, `EngineLifecycleEvent`.
