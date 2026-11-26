# Audit: creator/notifier association (EventContextKeys.CREATOR / NOTIFIER)

Lens: how SpongeCommon stores, propagates and reads back the player who created a block/entity ("creator", once
"owner") and the player who last caused it to change ("notifier").

Scope: branch `audit/events-owner-notifier` at `99127b534d` (tip of `fix/dispenser-drop-item-event`, Minecraft
1.21.1, SpongeAPI 12). All paths are relative to the worktree root. The four fixes already on this branch
(22bfd6833f, 8f965bfadb, bced6ccb58, baff03836c) are not reported again; where a finding touches them, it says so.

How the system works (read this first; the findings refer back to it):

- Blocks: each `LevelChunk` keeps two maps, `Map<Short, PlayerTracker>` and `Map<Integer, PlayerTracker>`, keyed by a
  packed chunk-local position. A `PlayerTracker` holds two indexes into the world's UUID table in `PrimaryLevelData`
  (`src/mixins/java/org/spongepowered/common/mixin/core/world/level/chunk/LevelChunkMixin.java:102-103`,
  `src/mixins/java/org/spongepowered/common/mixin/core/world/level/storage/PrimaryLevelDataMixin.java:246-260`). The
  maps are written to chunk NBT under `SpongeData` (`src/mixins/java/org/spongepowered/common/mixin/tracker/world/level/chunk/storage/ChunkSerializerMixin_Tracker.java:53-127`).
- Entities, block entities, `ScheduledTick` and `SavedTick` carry two UUID fields through `CreatorTrackedBridge`
  (`src/mixins/java/org/spongepowered/common/mixin/tracker/CreatorTrackedMixin_Tracker.java:43-96`), mirrored into
  Sponge data (`Keys.CREATOR`/`Keys.NOTIFIER`) for persistence.
- Phases carry `creator`/`notifier` on `PhaseContext` (`src/main/java/org/spongepowered/common/event/tracking/PhaseContext.java:79-120`)
  and push them into the cause as `EventContextKeys.CREATOR`/`NOTIFIER` (`src/main/java/org/spongepowered/common/event/tracking/IPhaseState.java:88-100`).
- Writes back into the world happen through three per-phase hooks, all no-ops by default:
  `postBlockTransactionApplication` (after `ChangeBlockEvent.All`, from
  `src/main/java/org/spongepowered/common/event/tracking/context/transaction/type/BlockTransactionType.java:88`),
  `associateNeighborStateNotifier` (on every neighbor update, from
  `src/mixins/java/org/spongepowered/common/mixin/tracker/world/level/redstone/NeighborUpdaterMixin_Tracker.java:78`)
  and `appendNotifierPreBlockTick` / `appendContextPreExplosion` (to seed a child context).

---

### ON-01: BlockSnapshot never carries a creator or notifier
- Severity: high / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `BlockSnapshot#creator()`, `BlockSnapshot#notifier()` everywhere they appear:
  `ChangeBlockEvent.All` / `ChangeBlockEvent.Post` (`BlockTransaction#original()`, `#finalReplacement()`,
  `BlockTransactionReceipt`), `InteractBlockEvent.Primary.*` / `.Secondary` (`block()`), `TickBlockEvent` (`target()`),
  `CollideBlockEvent.Impact` target snapshot, `ServerWorld#createSnapshot`, `BlockSnapshot#toContainer()` and
  `BlockSnapshot#restore`.
- Context: the snapshot API is how logging/rollback plugins (Prism/CoreProtect-style) record who owned a block that was
  broken or replaced, and how protection plugins check the owner of the block being interacted with. The API documents
  both methods (SpongeAPI `src/main/java/org/spongepowered/api/block/BlockSnapshot.java:116-130`).
- History: on stable-7 the snapshot stored `creatorUniqueId`/`notifierUniqueId` and chunk-side snapshot creation filled
  them from the chunk (`origin/stable-7:src/main/java/org/spongepowered/common/mixin/core/world/chunk/ChunkMixin.java:638-655`,
  `origin/stable-7:.../mixin/core/world/WorldServerMixin.java:1872-1875`). 9196203cd3 (2020-02-22, "Gut and clean up
  some of the SpongeBlockSnapshot implementation", api-8 port) removed the fields and hard-coded `Optional.empty()`.
  72e55ed0f9 (2020-07-26, "Start skeleton implementation of a new Transactor recorder pipeline") then built every
  transaction snapshot with `Optional::empty, Optional::empty`. Unchanged on api-11, api-14 and api-21. Reported as
  #3812 ("event#block#creator in InteractBlockEvent.Primary.Finish is always not present", open since 2021) and very
  likely part of #4227 ("Block creator/notifier are not filled", open). Older #875 was the same symptom on API 5.
- Current behavior:
  1. Storage: `SpongeBlockSnapshot(BuilderImpl, boolean)` copies state, world, position, NBT and flag but neither UUID
     (`src/main/java/org/spongepowered/common/block/SpongeBlockSnapshot.java:102-117`); `creator()` and `notifier()`
     return `Optional.empty()` (`SpongeBlockSnapshot.java:252-260`). The builder accepts both
     (`SpongeBlockSnapshot.java:510-519`) and even reads `Queries.CREATOR_ID`/`NOTIFIER_ID` back from containers
     (`SpongeBlockSnapshot.java:641-650`), then drops them in `build()` (`SpongeBlockSnapshot.java:610-616`).
     `toContainer()` never writes them (`SpongeBlockSnapshot.java:304-318`); `from(SpongeBlockSnapshot)` doesn't copy
     them (`SpongeBlockSnapshot.java:550-566`).
  2. Capture: even the code that tries to fill them is wasted. The transaction original for every tracked block change
     is built with empty suppliers (`src/mixins/java/org/spongepowered/common/mixin/tracker/world/level/chunk/LevelChunkMixin_Tracker.java:137-140`),
     as are block-event, block-drop and block-entity transactions
     (`src/main/java/org/spongepowered/common/event/tracking/context/transaction/TransactionSink.java:154-161`,
     `TransactionSink.java:175-182`, `.../transaction/block/AddTileEntity.java:80,89-90`,
     `.../transaction/block/RemoveBlockEntity.java:76`, `.../transaction/block/ReplaceBlockEntity.java:78`). The
     final snapshot is built from the new state alone (`.../transaction/block/ChangeBlock.java:175-185`).
     `ServerLevelMixin_Tracker#bridge$createSnapshot` does look the chunk up
     (`src/mixins/java/org/spongepowered/common/mixin/tracker/server/level/ServerLevelMixin_Tracker.java:515-518`) and
     8f965bfadb passes the growth's creator into its source snapshot
     (`src/main/java/org/spongepowered/common/event/tracking/phase/block/GrowablePhaseContext.java:97-98`); both are
     discarded by (1).
  3. Restore: `SpongeBlockSnapshot#restore` sets the block and block entity but never the chunk's tracked UUIDs
     (`SpongeBlockSnapshot.java:169-249`), so a plugin rollback can't restore ownership even with a correct snapshot.
- Expected behavior: a snapshot of a tracked position reports the creator/notifier stored for it at capture time; the
  originals of a `ChangeBlockEvent` carry the pre-change values and the final replacements the values the phase will
  apply; serialization round-trips them; `restore` writes them back.
- Suggested fix: restore two `@Nullable UUID` fields on `SpongeBlockSnapshot`, set from the builder, copied by both
  `from(...)` overloads, written by `toContainer()` under `Queries.CREATOR_ID`/`NOTIFIER_ID`. In
  `LevelChunkMixin_Tracker#bridge$createChunkPipeline` pass `() -> ((LevelChunkBridge) this).bridge$getBlockCreatorUUID(pos)`
  and the notifier equivalent (the chunk is `this`; two map lookups per change). Do the same in the `TransactionSink`
  and block-entity transactions. For the final snapshot, resolve the UUIDs lazily from the chunk when the receipt is
  read after `postBlockTransactionApplication` ran, or compute "what the phase will assign" up front; the former is
  simpler. In `restore`, write the snapshot's UUIDs with `bridge$setBlockCreator`/`bridge$setBlockNotifier` while in
  `RESTORING_BLOCKS` (which must then be allowed to write, see `RestoringBlockPhaseState.java:52-54`).
- Test idea: in a gametest, set `bridge$setBlockCreator(pos, A)` on a stone block, have a mock player
  (`helper.makeMockServerPlayerInLevel()`) break it through `ServerPlayerGameMode#destroyBlock`, and assert in a
  `ChangeBlockEvent.All` listener that `transactions().get(0).original().creator()` is `A`. Fails today (always empty).
  A second assertion: `world.createSnapshot(pos).creator()` equals `A` before the break.

### ON-02: Tracked block positions below Y=0 share entries with Y+256
- Severity: high / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `Keys.CREATOR`/`Keys.NOTIFIER` on `ServerLocation` and block entities; every
  `EventContextKeys.CREATOR`/`NOTIFIER` seeded from chunk data: dispensers/droppers (`DropItemEvent.Dispense`,
  `SpawnEntityEvent`), block-entity ticks (hoppers, spawners, furnaces), growth (8f965bfadb reads the sapling's
  creator), block-damage sources (`DamageEntityEvent` via `src/main/java/org/spongepowered/common/util/DamageEventUtil.java:175-176`).
- Context: protection plugins ask a location who created it; a wrong answer grants or denies the wrong player. Since
  1.18 the default overworld spans Y -64..319 and data packs allow down to -2032.
- History: the short/int split dates from stable-7, when Y was 0..255 and `pos.getY() <= 255` meant "fits in 8 bits"
  (`origin/stable-7:src/main/java/org/spongepowered/common/mixin/tracking/world/ChunkMixin_Tracker.java:138-139`).
  5ce8e0dc32 (2021-07-04, "Implement persisting CREATOR/NOTIFIER on LevelChunk") carried it over unchanged; nobody
  revisited it for the 1.18 height change. Still present on api-14, api-16 and api-21 (`LevelChunkMixin.java:271` /
  `:262`).
- Current behavior: `impl$setTrackedUUID` puts every `Y <= 255` into the short map
  (`src/mixins/java/org/spongepowered/common/mixin/core/world/level/chunk/LevelChunkMixin.java:269-272`).
  `Constants.Sponge.blockPosToShort` packs `Y & 0xFF` into 8 bits
  (`src/main/java/org/spongepowered/common/util/Constants.java:187-192`, masks at `Constants.java:451-456`), so Y=-64
  and Y=192 produce the same key, as do every Y in -64..-1 and Y+256. Reads take the same path
  (`LevelChunkMixin.java:220-236`), the entry is persisted as `pos` (`ChunkSerializerMixin_Tracker.java:66,119-121`) and
  reloaded the same way. A block placed at Y=-30 answers for Y=226 and the reverse, whichever was written last; a block
  entity at Y=226 inherits the Y=-30 placer on every chunk load
  (`src/mixins/java/org/spongepowered/common/mixin/tracker/world/level/chunk/LevelChunkMixin_Tracker.java:197-203`).
  Secondary: the invalid-UUID cleanup in `impl$getValidatedUUID` decides which map to remove from with
  `key <= Short.MAX_VALUE` (`LevelChunkMixin.java:294-298`), so int keys (Y > 255) with small values are removed from
  the short map instead, possibly deleting an unrelated short entry.
- Expected behavior: one entry per block position across the whole build height.
- Suggested fix: replace both maps with one `Int2ObjectOpenHashMap<PlayerTracker>` keyed by
  `(x & 15) | (z & 15) << 4 | (y - level.getMinBuildHeight()) << 8` (fits any legal height, removes boxing). Persist
  under a new tag (e.g. `lpos`); keep reading legacy `pos` as Y 0..255 and `ipos` as before. Legacy `pos` entries
  written since 1.18 for negative Y can't be told apart from their Y+256 twin; document that, or drop legacy `pos`
  entries in chunks whose `DataVersion` is 1.18+ when the twin position is air. Fix the cleanup to remove from the map
  the key came from.
- Test idea: in any gametest, take the test chunk, `bridge$setBlockCreator(new BlockPos(x, -30, z), A)`, then assert
  `bridge$getBlockCreatorUUID(new BlockPos(x, 226, z))` is empty. Fails today (returns `A`). Add a save/load
  round-trip through `ChunkSerializer.write`/`read` for the persisted form.

### ON-03: Interacting with an entity makes the player its creator
- Severity: high / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `Keys.CREATOR` on every entity; `InteractEntityEvent.Secondary.On`/`.At` (the trigger);
  downstream `EventContextKeys.CREATOR` on everything the entity later does in its tick (`ChangeBlockEvent.All`,
  `SpawnEntityEvent`, explosions via `EntityTickPhaseState#appendContextPreExplosion`), and `DestructEntityEvent.Death`
  (source creator, `src/main/java/org/spongepowered/common/event/SpongeCommonEventFactory.java:509-519`).
- Context: protection plugins treat an entity's creator as its owner (armor stands, item frames, boats, minecarts,
  spawned or bred animals). Any other player who right-clicks one takes it over.
- History: stable-7 originally marked the interacting player as the entity's notifier. c85c4891d0 (2019-06-21, "Split
  out entity/tileentity ownership tracking to another bridge") rewrote it as
  `if (bridge) tracked$setOwnerReference(player) else setNotifier(player)`: owner in the branch that always runs,
  notifier only in the dead branch. api-8 ported it as `tracker$setTrackedUUID(CREATOR, ...)`; f1d4fe2fb5 only renamed
  the prefix. Related: #3463 (re-assess entity notifier/creator cases).
- Current behavior: `ServerboundInteractPacket` INTERACT and INTERACT_AT map to `INTERACT_ENTITY` /
  `INTERACT_AT_ENTITY` (`src/main/java/org/spongepowered/common/event/tracking/phase/packet/PacketPhase.java:284-292`).
  Their `unwind` sets the target's CREATOR to the player before processing the captures
  (`src/main/java/org/spongepowered/common/event/tracking/phase/packet/player/InteractEntityPacketState.java:71-85`,
  `.../InteractAtEntityPacketState.java:69-86`). Every entity is a `CreatorTrackedBridge` (the mixin targets
  `Entity.class`, `CreatorTrackedMixin_Tracker.java:43`), so the `else` that offers `Keys.NOTIFIER` is dead. Packet
  states only unwind when something was captured (`src/main/java/org/spongepowered/common/event/tracking/PhaseTracker.java:391-401`,
  `PacketState#alwaysUnwinds` false at `.../packet/PacketState.java:108-110`): a fully cancelled
  `InteractEntityEvent` usually records nothing and leaves the creator alone, but any interaction that records a
  transaction (trading, feeding/breeding, shearing, leashing, name tags, dyeing, opening a chest boat or minecart,
  equipping an armor stand) rewrites it, and it does so before those transactions' events run, so it stays rewritten
  even when a plugin cancels them.
- Expected behavior: interaction marks the player as the entity's notifier and leaves the creator alone, and only when
  the interaction actually happened.
- Suggested fix: set `PlayerTracker.Type.NOTIFIER` in both states, after `TrackingUtil.processBlockCaptures` returns
  true (or from the `InteractEntityEvent.Secondary` success path in
  `src/mixins/java/org/spongepowered/common/mixin/core/server/network/ServerGamePacketListenerImpl_1Mixin.java:69-82`),
  and delete the dead `else`. One-line change per state.
- Test idea: spawn a sheep with `tracker$setTrackedUUID(CREATOR, A)`, have a mock player (B) holding shears interact
  with it through `ServerGamePacketListenerImpl` (or invoke the state via `PacketPhaseUtil.onProcessPacket` with a
  `ServerboundInteractPacket`), then assert the sheep's `Keys.CREATOR` is still `A` and `Keys.NOTIFIER` is `B`. Fails
  today (creator becomes `B`). Variant: cancel the `DropItemEvent` from the shearing and assert the creator is still `A`.

### ON-04: Explosions lose their creator and notifier after the first explosion
- Severity: high / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `SpawnEntityEvent` / `DropItemEvent.Destruct` from explosions (spawned entities' `Keys.CREATOR`),
  chained `PrimedTnt` creators, `ScheduleBlockUpdateEvent` and the creator of ticks scheduled during the explosion
  (fire placed by beds/anchors/fireballs), `ChangeBlockEvent.Pre` thrown from the explosion
  (`SpongeCommonEventFactory.java:255-261`), and block events queued during it (`getActiveUserUUID`).
- Context: TNT chains, end crystals, beds and respawn anchors are classic griefing tools. Protection plugins attribute
  each hop of a chain through the creator the previous explosion handed to what it spawned.
- History: `ExplosionState` seeds its context from the triggering phase in `createNewContext()`
  (`populateFromCurrentState`, 7422be0a56, 2017). 1700f27c9c (2019-08-29, "Implement pooling of PhaseContext
  creation", stable-7 and api-8) made `createPhaseContext` return pooled contexts and call `createNewContext` only when
  the pool is empty, so the seeding stopped running for reused contexts. Unchanged since.
- Current behavior: `ExplosionState#createNewContext` is the only caller of `populateFromCurrentState`
  (`src/main/java/org/spongepowered/common/event/tracking/phase/general/ExplosionState.java:73-76`,
  `.../general/ExplosionContext.java:45-49`). `PooledPhaseState#createPhaseContext` hands back the cached context
  without calling it (`src/main/java/org/spongepowered/common/event/tracking/PooledPhaseState.java:38-60`); `close()`
  resets creator/notifier and returns the context to the pool
  (`src/main/java/org/spongepowered/common/event/tracking/PhaseContext.java:336-348`). Both explosion entry points use
  the pool (`src/mixins/java/org/spongepowered/common/mixin/core/server/level/ServerLevelMixin.java:270-272`,
  `SpongeCommonEventFactory.java:645-649`). From the second explosion on, `ExplosionContext#getCreator()` is empty, so a
  `PrimedTnt` spawned by `TntBlock#wasExploded` gets no creator (`SpawnEntityTransaction#postProcessEvent` falls back
  to notifier, creator, then a `ServerPlayer` source; the source is the explosion or world,
  `.../transaction/world/SpawnEntityTransaction.java:134-144`), and the next hop has no `CREATOR` at all. The
  `EXPLOSION_MODIFIER` can't compensate for player-lit TNT: it reads the igniter's creator, and players report none
  (`ExplosionState.java:52-70`, `src/mixins/java/org/spongepowered/common/mixin/tracker/CreatorTrackedPlayerMixin_Tracker.java:36-52`).
  Separately, even a fresh context gets nothing when the trigger is a player interaction, a packet, a dispenser or
  another explosion: only entity, location-based and player ticks implement `appendContextPreExplosion`
  (`IPhaseState.java:254-256` default no-op; overrides at `.../tick/EntityTickPhaseState.java:174-179`,
  `.../tick/LocationBasedTickPhaseState.java:115-121`, `.../tick/PlayerTickPhaseState.java:60-67`). Beds and respawn
  anchors (`PLAYER_INTERACT`) and end crystals hit by a player (`ATTACK_ENTITY` packet) never seed one. (The events
  still see a `CREATOR` inherited from the parent's cause frame when there is one; what's lost is the context value
  everything spawned or scheduled inside the explosion is attributed from.)
- Expected behavior: every explosion context carries the creator/notifier of whatever triggered it.
- Suggested fix: call `populateFromCurrentState()` from `ExplosionContext#explosion(...)` (both call sites call it
  before `buildAndSwitch`) and drop it from `createNewContext`. Then give `IPhaseState#appendContextPreExplosion` a
  default that copies `applyOwnerIfAvailable(explosionContext::creator)` and the notifier, and remove the `TickPhaseState`
  no-op override (`.../tick/TickPhaseState.java:54-57`) so world/server/block-event ticks inherit the default. Audit
  other `createNewContext` overrides for the same pattern (only `EventListenerPhaseState`'s `.player()` remains, and
  its state survives `reset`).
- Test idea: detonate any explosion first (warms the pool). Then place two adjacent TNT blocks, spawn a `PrimedTnt`
  with `tracker$setTrackedUUID(CREATOR, A)` and fuse 1 next to them, wait, and assert the chained `PrimedTnt` entities
  carry creator `A`. Fails today.

### ON-05: Random ticks carry no creator or notifier, and TickBlockEvent never sees one
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `TickBlockEvent.Random`, `TickBlockEvent.Scheduled`, `ChangeBlockEvent.All`/`.Post` from random
  ticks (sugar cane, cactus, bamboo, kelp, vines, cave/twisting/weeping vines, melon/pumpkin stems, chorus, grass and
  mycelium spread, mushrooms, budding amethyst, dripstone, copper, farmland, leaf decay), `SpawnEntityEvent` from random
  ticks (turtle eggs hatching), `Keys.CREATOR` of what they place.
- Context: protection plugins need "the planter's sugar cane grew into my claim" or "the planter's vines spread",
  and logging plugins attribute growth.
- History: stable-7 ran random ticks outside any tick phase, so the default `appendNotifierPreBlockTick` read the
  chunk (`origin/stable-7:src/main/java/org/spongepowered/common/event/tracking/IPhaseState.java:723-730`). 4a68ea2500
  (2020-01-18, api-8) wrapped the whole world tick in `WORLD_TICK`, a `TickPhaseState`, whose override of that hook is
  empty. 8f965bfadb on this branch works around it for saplings only, by reading the chunk from `GrowablePhaseContext`
  when the prior context has no creator (`GrowablePhaseContext.java:87-90`).
- Current behavior: `MinecraftServerMixin_Tracker` enters `WORLD_TICK` around `ServerLevel#tick`
  (`src/mixins/java/org/spongepowered/common/mixin/tracker/server/MinecraftServerMixin_Tracker.java:78-93`).
  `ServerLevel#tickChunk` random ticks go to `TrackingUtil.randomTickBlock`
  (`ServerLevelMixin_Tracker.java:176-183`), which asks the current context to seed the tick
  (`src/main/java/org/spongepowered/common/event/tracking/TrackingUtil.java:263-267`); `WorldTickState` extends
  `TickPhaseState` (`.../tick/WorldTickState.java:41`), whose `appendNotifierPreBlockTick` does nothing
  (`TickPhaseState.java:49-52`) instead of the chunk lookup in the default (`IPhaseState.java:267-274`). Same for
  `randomTickFluid` (`TrackingUtil.java:307-309`). Scheduled ticks are fine (the tick's own UUIDs seed
  `DEFERRED_SCHEDULED_UPDATE`, `src/mixins/java/org/spongepowered/common/mixin/tracker/world/ticks/LevelTicksMixin_Tracker.java:58-68`,
  `.../generation/DeferredScheduledUpdatePhaseState.java:82-85`), but in both cases `TickBlockEvent` is posted before
  the tick context exists (`TrackingUtil.java:176-183`, `:247-254`), under `WORLD_TICK` or under
  `DEFERRED_SCHEDULED_UPDATE`, which as a generation state pushes no cause frame (`GeneralGenerationPhaseState.java:88-90`,
  `PhaseTracker.java:346-348`). So no `TickBlockEvent` ever has a `CREATOR`/`NOTIFIER`, even for a tick a player
  scheduled.
- Expected behavior: a random tick is attributed to the block's stored creator/notifier; `TickBlockEvent` carries the
  creator/notifier the tick will run with.
- Suggested fix: in `randomTickBlock`/`randomTickFluid`, seed the context from the chunk directly (the caller has the
  `LevelChunk` in `tickChunk`; pass it) with a fast path that skips the lookups when both tracker maps are empty, since
  random ticks are hot (~3 per section per chunk per tick). Then the `GrowablePhaseContext` fallback becomes redundant.
  For `TickBlockEvent`, build the tick context first (without switching) and post the event inside a frame that adds
  its creator/notifier, or add them explicitly to the frame before posting.
- Test idea: place sugar cane on sand next to water, `bridge$setBlockCreator(cane, A)`, call `TrackingUtil.randomTickBlock`
  from inside a `WORLD_TICK` context until it grows, and assert a `ChangeBlockEvent.All` listener saw
  `EventContextKeys.CREATOR == A`. Fails today. For the event: schedule a tick from a mock player's `PLAYER_INTERACT`
  context and assert `TickBlockEvent.Scheduled` has `CREATOR`.

### ON-06: Only some phases record creator/notifier; entity ticks, dispensers, explosions and player ticks never do
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `Keys.CREATOR`/`Keys.NOTIFIER` at positions changed in those phases, and through them every later
  event seeded from the chunk (ON-10 dispensers, block-entity ticks, `DamageEventUtil`), plus `NotifyNeighborBlockEvent`
  downstream attribution.
- Context: the "chain" the lens asks about. Examples that break: sand or gravel that falls and lands; endermen placing
  blocks; snow golems' trails; lightning fire from a channeling trident; a player's fire charge or flaming arrow
  setting fire; an arrow pressing a wooden button or hitting a target block (the redstone it starts gets no notifier);
  water, lava, fire, shulker boxes or pumpkins placed by a dispenser; fire placed by an explosion; frosted ice from
  Frost Walker.
- History: the hooks were opt-in on stable-7 too (`origin/stable-7:.../phase/tick/EntityTickPhaseState.java:245-276`
  handles only hanging entities; `.../phase/block/DispensePhaseState.java` and `BlockPhaseState.java` implement
  neither). The api-8 rewrite kept the shape. The gap matters more now: on stable-7, `ChunkMixin#setBlockState`
  transferred the current phase's owner to any position that got a new tile entity, whatever the phase
  (`origin/stable-7:.../mixin/core/world/chunk/ChunkMixin.java:555-570`), which the new pipeline dropped.
- Current behavior: implementations of `postBlockTransactionApplication` exist only in `PlayerInteractPhase`,
  `CommandState`, `PacketCommandState`, `PlaceBlockPacketState`, `UseItemPacketState`, `LocationBasedTickPhaseState`,
  `BlockEventTickPhaseState` (see ON-07) and `GrowablePhaseState`; `EntityTickPhaseState`'s handles only item frames
  (`.../tick/EntityTickPhaseState.java:125-171`). `associateNeighborStateNotifier` is a no-op for every
  `TickPhaseState` (`TickPhaseState.java:43-47`), which covers entity, player and world ticks. `DISPENSE` extends
  `BlockPhaseState` with neither hook (`.../block/DispensePhaseState.java:44-73`, `.../block/BlockPhaseState.java:36-68`).
  `ExplosionState` has neither (`ExplosionState.java:50-111`). Those contexts usually do have a creator (an entity's,
  the dispenser's), so the information is there and simply not written. Ticks they schedule still carry it
  (`src/mixins/java/org/spongepowered/common/mixin/core/world/ticks/LevelChunkTicksMixin.java:64-72`), which is why the
  first placed block is unowned while the fire or water spreading from it is owned.
- Expected behavior: any phase with a creator/notifier records it on what it places/changes and on what it notifies,
  unless it explicitly opts out (generation, restoring).
- Suggested fix: move the common logic into the `IPhaseState` defaults (one place every caller routes through):
  default `postBlockTransactionApplication` = notifier if present; on `PLACE` (and `GROW`, see ON-08) the creator if
  present and the position has none; default `associateNeighborStateNotifier` = context notifier, else creator. Then
  delete the near-identical overrides in `LocationBasedTickPhaseState`, `BlockEventTickPhaseState`, `GrowablePhaseState`
  where they match, and make `TickPhaseState`/`GeneralGenerationPhaseState` the explicit opt-outs only where intended
  (world/server tick have no creator anyway). Keep `EntityTickPhaseState`'s hanging-entity logic, calling `super`.
- Test idea: put sand on a block, give the sand position creator `A`, break the support with a mock player `B`, wait
  for the `FallingBlockEntity` to land on a pressure-plate-free spot, then assert the landed sand's
  `bridge$getBlockCreatorUUID` is present (the falling entity's creator). Fails today (nothing recorded; see ON-09 for
  the stale value it may show instead). Second test: a dispenser with creator `A` and a water bucket, powered; assert
  the water source block's creator is `A`.

### ON-07: Block events (pistons) overwrite notifiers with stale creators and never apply their own user
- Severity: medium / Confidence: verified (overwrite), likely (moved-block chain) / Platforms: all / Fix scale: medium
- Events affected: `ChangeBlockEvent.All`/`.Post` from block events (piston extend/retract, `MovingPistonBlockEntity`
  finalization), `Keys.CREATOR`/`Keys.NOTIFIER` of pushed blocks and of piston heads.
- Context: pistons are the main way blocks change position. Protection plugins need pushed blocks to stay their
  owner's (and pistons pushing into a claim to be attributed to whoever powered them).
- History: the same body exists on stable-7 (`origin/stable-7:.../phase/tick/BlockEventTickPhaseState.java:112-124`)
  and api-8. On stable-7 the moved block at least got the event's owner through the tile-entity transfer in
  `ChunkMixin#setBlockState` (comment: "required for TE's that get created during move such as pistons",
  `origin/stable-7:.../mixin/core/world/chunk/ChunkMixin.java:564-570`); api-8's pipeline (72e55ed0f9, 4ad83f39c2)
  dropped that. Related closed #2072 ("Unhelpful cause when piston places a block").
- Current behavior: the block event's user is captured as `getActiveUserUUID()` (notifier, else creator,
  `ServerLevelMixin_Tracker.java:261`, `PhaseContext.java:360-371`) and copied into both `creator` and `notifier` of
  `BLOCK_EVENT` (`TrackingUtil.java:329-336`). Then `postBlockTransactionApplication` ignores the context: for each
  changed position it reads the position's own creator and writes it back as CREATOR (which also sets the notifier
  index, `LevelChunkMixin.java:210-214`), then reads the notifier, now equal to the creator, and writes that
  (`.../tick/BlockEventTickPhaseState.java:93-107`). Net effect: every position a piston touches has its notifier
  replaced by its own stale creator, and the piston's trigger is never recorded on them. The `MovingPistonBlockEntity`
  copies whatever the destination position stored when it is added (`LevelChunkMixin_Tracker.java:197-203`); two ticks
  later it finalizes the moved block in a `TILE_ENTITY` tick with that copied creator/notifier
  (`TrackingUtil.java:139-148`), and `MOVING_PISTON -> stone` counts as `PLACE` (`IPhaseState.java:329-344`), so the
  moved block ends up owned by whoever owned the destination before, or by nobody. The original block's creator never
  travels with it.
- Expected behavior: a pushed block keeps its creator at its new position; the piston's trigger becomes its notifier;
  vacated positions lose the creator (ON-09).
- Suggested fix: in `BlockEventTickPhaseState`, replace the body with the ON-06 default (context notifier on changed
  positions, context creator on `PLACE` of the piston head). For moved blocks, transfer at move time: wrap
  `PistonBaseBlock#moveBlocks` (or `MovingPistonBlock.newMovingBlockEntity`) to read each source position's
  creator/notifier and stamp it on the `MovingPistonBlockEntity` and the destination position, so the finalizing
  `TILE_ENTITY` tick carries the original owner. This is a child of the piston event, so cancelling the push cancels the
  transfer; nothing rolls back upward.
- Test idea: extend `PistonGameTests` (structure `PistonGameTests.STICKY`): set creator `A` on the block in front of the
  piston and creator `B` on the destination, set notifier `Q` on the block, power the piston from a mock player `P`
  (lever use through `ServerPlayerGameMode#useItemOn`), wait until it settles, and assert the destination's creator is
  `A` and its notifier `P`. Fails today (creator `B`, notifier `B`).

### ON-08: Tick phases never give grown blocks a creator, and overwrite the notifier when they place one
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `Keys.CREATOR`/`Keys.NOTIFIER` of blocks placed or grown in block, fluid, random and block-entity
  ticks (fire spread, fluid flow, sugar cane/cactus/bamboo/stems/chorus growth, block entities placing blocks).
- Context: same consumers as ON-05/06. This is the second half of "give grown blocks their growth's creator"
  (8f965bfadb), which fixed bone meal and sapling growth only.
- History: the logic is stable-7's (`origin/stable-7:.../phase/tick/LocationBasedTickPhaseState.java:70-95`). On
  stable-7, `CREATOR` in `addTrackedBlockPosition` also set the notifier, as it does now.
- Current behavior: `LocationBasedTickPhaseState#postBlockTransactionApplication`
  (`.../tick/LocationBasedTickPhaseState.java:123-151`):
  1. Everything is nested inside `applyNotifierIfAvailable`, so a context with a creator but no notifier records
     nothing. Entities never get a notifier (no tracker path writes one; only the dead branch in ON-03 would), so ticks
     scheduled from an entity tick carry a creator only (`LevelChunkTicksMixin.java:69-70`), and fire started by a
     player's fire charge or flaming arrow spreads with the creator in context but never records it on a fire block.
  2. Only `BlockChange.PLACE` gets the creator. `BlockTickPhaseState` classifies sugar cane, cactus, stems, chorus and
     every `BonemealableBlock` growth as `GROW` (`.../tick/BlockTickPhaseState.java:65-91`), so those new blocks never
     get one.
  3. The order is notifier, then creator. `addTrackedBlockPosition(CREATOR)` sets both indexes
     (`LevelChunkMixin.java:210-214`), so the notifier written first is replaced by the creator; and the block entity
     at the position keeps the old notifier (`LevelChunkMixin.java:193-207` updates only the creator branch), so the
     chunk and block entity disagree.
- Expected behavior: a block placed or grown by a tick gets the tick's creator (if the position has none) and the tick's
  notifier; neither overwrites the other.
- Suggested fix: covered by the ON-06 default: write CREATOR first (only on `PLACE`/`GROW`, only if present), then
  NOTIFIER (if present), independently. If ON-06 is deferred, at least reorder and un-nest these two calls and add
  `GROW`.
- Test idea: place fire next to planks with a scheduled tick whose `tracker$setTrackedUUID(CREATOR, A)` is set and no
  notifier; run ticks until it spreads; assert the new fire's creator is `A`. Fails today. Second: sugar cane at
  creator `A`, notifier `B`; grow it in a context carrying both; assert the top block has creator `A`, notifier `B`.

### ON-09: Creators are never cleared, so new blocks inherit the previous block's owner
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `Keys.CREATOR` on locations and block entities, and every event seeded from chunk data.
- Context: an owner check on "who created this block" is only meaningful if the entry describes the block that is
  there now.
- History: stable-7 never cleared entries either, except for invalid UUIDs
  (`origin/stable-7:.../tracking/world/ChunkMixin_Tracker.java:281`). The impact grew with ON-06/07/08: fewer phases
  overwrite stale entries now than on stable-7.
- Current behavior: breaking only writes a NOTIFIER (`TrackingUtil#associateTrackerToTarget`,
  `src/main/java/org/spongepowered/common/event/tracking/TrackingUtil.java:420-432`; tick phases likewise); nothing in
  `LevelChunkMixin` ever removes an entry (only the invalid-UUID path at `LevelChunkMixin.java:290-299`). When a later
  change at that position records no creator (falling blocks, natural water from a spring, anything in ON-06/07/08), the
  previous block's creator answers for the new one. New block entities copy the stale entry on add
  (`LevelChunkMixin_Tracker.java:197-203`). It also skews 8f965bfadb's rule: a leaf grown into a position where some
  player once had a block keeps that player as creator and makes the grower a mere notifier
  (`.../block/GrowablePhaseState.java:79-93`). Entries for air also accumulate in memory and in chunk NBT.
- Expected behavior: when a block is broken (`BREAK`), the position's creator is cleared (the notifier becomes the
  breaker); a position whose entry is fully cleared is removed.
- Suggested fix: in `BlockTransactionType#consumeEventsAndMarker`, before calling the phase hook, clear the creator for
  `BlockChange.BREAK` receipts (one place; the phase hook then writes the notifier). Remove the map entry when both
  indexes are -1, and skip such entries on save (already skipped, `ChunkSerializerMixin_Tracker.java:76-78`). Leave
  `MODIFY` alone.
- Test idea: player `A` places stone, player `B` breaks it, then `/setblock`-free path: spawn a `FallingBlockEntity`
  of sand above with no creator and let it land there; assert the landed sand's creator is not `A`. Fails today.

### ON-10: Dispensers and droppers are attributed to the last player who ever notified them
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `DropItemEvent.Dispense`, `DropItemEvent.Pre` (bced6ccb58), `SpawnEntityEvent` from dispensers
  (arrows, TNT, boats, armor stands), `ChangeBlockEvent.All` from dispensers, `EventContextKeys.NOTIFIER`/`CREATOR` on
  all of them.
- Context: dispensers fed by redstone are a standard way to grief across a claim border, so protection plugins key on
  who triggered them. Directly relevant to this branch's dispenser fixes.
- History: the same construction on stable-7, owner and notifier from the chunk
  (`origin/stable-7:src/main/java/org/spongepowered/common/mixin/core/block/BlockDispenserMixin.java:117-126`); 1.21
  kept it and `DropperBlockMixin_Tracker` copied it.
- Current behavior: `DISPENSE` takes creator and notifier from the dispenser position's chunk entry only
  (`src/mixins/java/org/spongepowered/common/mixin/tracker/world/level/block/DispenserBlockMixin_Tracker.java:59-72`,
  `.../block/DropperBlockMixin_Tracker.java:47-58`), ignoring the block-tick context it runs in, which already holds the
  creator/notifier of whatever scheduled the dispense (`LevelTicksMixin_Tracker.java:58-68`). The chunk notifier is
  only written when a notifying context has a notifier (ON-06, `LocationBasedTickPhaseState.java:77-84`). So: an
  unattributed redstone clock dispenses as whoever last notified the dispenser, possibly days ago; an arrow hitting a
  button (entity tick, no association) dispenses as that same stale player, not the arrow's shooter; and a notification
  cancelled by a protection plugin still brands the dispenser (ON-11). `SpawnEntityTransaction` then picks the stale
  notifier first as the creator of what is dispensed (ON-13).
- Expected behavior: creator = the dispenser's creator (owner of the machine); notifier = the triggering tick's notifier
  (else its creator), falling back to the stored notifier only when the trigger carries none.
- Suggested fix: in both mixins, read the current context first:
  `current.applyNotifierIfAvailable(ctx::notifier)`; if nothing was applied, `current.applyOwnerIfAvailable(ctx::notifier)`;
  only then fall back to the chunk notifier. Keep the chunk creator.
- Test idea: extend `DispenserGameTests`: dispenser with creator `A`, notifier set to `Q` via `bridge$setBlockNotifier`,
  powered by an observer clock with no creator; schedule its tick from a mock player `P`'s context; assert
  `DropItemEvent.Dispense` has `NOTIFIER == P`. Fails today (`Q`).

### ON-11: Neighbor notifiers are written before the notification is decided, and kept when it is cancelled
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `NotifyNeighborBlockEvent`; `Keys.NOTIFIER` of notified positions and their block entities; later
  events seeded from them (ON-10).
- Context: protection plugins cancel `NotifyNeighborBlockEvent` to stop redstone crossing a claim border. The notifier
  written on the protected side should not survive that cancellation.
- History: the eager call is older than the api-8 refactor b522257732 (2020-12-01), which only reshaped it inside
  `ServerLevelMixin_Tracker#neighborChanged`;
  08be843b74 (2024-06-08, "re-add tracking to neighbor notifications") moved it into `NeighborUpdaterMixin_Tracker`
  ahead of the transaction, and 17f5f96e56 (2026-10-14, "roll back neighbor notifications with their cause") made the
  notification the parent of the target's reaction but left the association outside it.
- Current behavior: `NeighborUpdaterMixin_Tracker#tracker$wrapNeighborUpdateInSideEffect` calls
  `associateNeighborStateNotifier` first, then logs the notification transaction and runs the target
  (`src/mixins/java/org/spongepowered/common/mixin/tracker/world/level/redstone/NeighborUpdaterMixin_Tracker.java:58-82`).
  Implementations write straight into the chunk (`PacketState.java:79-85`, `PlayerInteractPhase.java:76-90`,
  `LocationBasedTickPhaseState.java:77-84`, `BlockEventTickPhaseState.java:82-90`, `GrowablePhaseState.java:95-102`).
  Restores run in `RESTORING_BLOCKS`, which only blocks new writes (`RestoringBlockPhaseState.java:52-54`); nothing
  undoes this one. Cost: each notification in a player context does a chunk lookup, a UUID-index lookup and a boxed
  `HashMap.put` (`LevelChunkMixin.java:261-276`), thousands per redstone-dust or piston update.
- Expected behavior: the notifier is recorded only for notifications that were delivered; it is a dependent of the
  notification, so cancelling the notification cancels it (cancellation flowing down, as the tracker invariant
  requires). No parent is affected.
- Suggested fix: record the association in the neighbor-notification transaction: carry the context's notifier on the
  transaction and write it in its `postProcessEvent` when not cancelled (the same place `SpawnEntityTransaction`
  attributes spawns). That also batches the writes per event instead of per update.
- Test idea: in `NeighborNotificationGameTests`, a mock player `P` flips a lever next to a dispenser whose notifier is
  `Q`; a listener cancels `NotifyNeighborBlockEvent`; assert the dispenser's notifier is still `Q`. Fails today (`P`).

### ON-12: Forge and NeoForge fake players are never recognized, so they become creators and notifiers
- Severity: medium / Confidence: verified / Platforms: forge, neoforge / Fix scale: small
- Events affected: `EventContextKeys.FAKE_PLAYER` (never set), `CREATOR`/`NOTIFIER` on everything a mod machine does
  through a fake player (`ChangeBlockEvent.All`, `InteractBlockEvent.*`, `SpawnEntityEvent`), `Keys.CREATOR` of what it
  places.
- Context: mods (block breakers/placers, deployers, turtles) act through `FakePlayer`s with their own profiles.
  Protection plugins expect `FAKE_PLAYER` and the machine owner, not a synthetic UUID in `CREATOR`.
- History: stable-7 refused to track fake players at the source (`origin/stable-7:.../tracking/world/ChunkMixin_Tracker.java:101-104`,
  `SpongeImplHooks.isFakePlayer`). The api-8 rewrite added `PlatformEntityBridge#bridge$isFakePlayer` but no platform
  ever overrode it: no override on api-8, api-11, api-14 or api-21.
- Current behavior: `bridge$isFakePlayer` returns `false` unconditionally
  (`src/main/java/org/spongepowered/common/bridge/world/entity/PlatformEntityBridge.java:53-55`); nothing in `forge/`
  or `neoforge/` overrides it. So `applyCommonInteractContext`'s fake-player branch
  (`SpongeCommonEventFactory.java:374-380`) and the other checks never fire, and `PLAYER_INTERACT` records the fake
  player as creator and notifier (`src/mixins/java/org/spongepowered/common/mixin/tracker/server/level/ServerPlayerGameModeMixin_Tracker.java:122-126`,
  `src/mixins/java/org/spongepowered/common/mixin/core/server/network/ServerGamePacketListenerImplMixin.java:446-449`).
  `invalidLookupUuids` only filters the default Forge profile UUID on read
  (`src/main/java/org/spongepowered/common/launch/config/common/WorldCategory.java:57-60`); mod profiles get indexed
  into the world's UUID table and stamped on blocks.
- Expected behavior: fake players are identified, recorded as `FAKE_PLAYER`, and not stored as creator/notifier (the
  machine's own block-entity creator should flow instead).
- Suggested fix: override `bridge$isFakePlayer` in a Forge and a NeoForge `ServerPlayer` mixin (`instanceof
  net.minecraftforge.common.util.FakePlayer` / `net.neoforged.neoforge.common.util.FakePlayer`). In
  `ServerPlayerGameModeMixin_Tracker` and `ServerGamePacketListenerImplMixin`, don't set creator/notifier for fake
  players; in `LevelChunkMixin#bridge$addTrackedBlockPosition`, drop UUIDs that belong to fake players, as stable-7 did.
- Test idea: Forge/Neo gametest: create a `FakePlayer` with a random profile, have it place a block through
  `ServerPlayerGameMode#useItemOn`, assert the `ChangeBlockEvent.All` context has `FAKE_PLAYER` and no `CREATOR` equal
  to the fake profile, and that the placed block's creator isn't the fake UUID. Fails today.

### ON-13: Spawned entities get one UUID, notifier first, and never a notifier
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `SpawnEntityEvent` and subtypes (`DropItemEvent.*`), `BreedingEvent.Breed`, entity `Keys.CREATOR`/
  `Keys.NOTIFIER`.
- Context: entity ownership for protection (whose TNT, whose mob, whose calf) and logging.
- History: the notifier-first order is stable-7's `EntityUtil.ENTITY_CREATOR_FUNCTION` (source user, notifier, owner;
  `origin/stable-7:src/main/java/org/spongepowered/common/entity/EntityUtil.java:122-131`), rewritten as
  `SpawnEntityTransaction#postProcessEvent` in 57ed00670a (2021-07-10). stable-7 also put the love-cause player in the
  breeding spawn's context (`origin/stable-7:.../tick/EntityTickPhaseState.java:137-146`). Open #3463 asks to
  re-assess these cases; #3475 asks to hand projectile creators to hit entities.
- Current behavior: `SpawnEntityTransaction#postProcessEvent` stores the first of notifier, creator, `ServerPlayer`
  source as the entity's CREATOR and never sets a NOTIFIER (`SpawnEntityTransaction.java:134-144`). Consequences: a
  dispenser owned by `A` and triggered by `B` gives `B` the TNT (and loses `A`); a dungeon spawner's mobs belong to
  whoever last notified the spawner position, once a chunk reload copies that notifier into its block entity
  (`LevelChunkMixin_Tracker.java:197-203`); bred animals get the parent's creator, and the player who bred them is
  ignored (`BreedingEvent.Breed` has no player context, `src/mixins/java/org/spongepowered/common/mixin/core/world/entity/animal/AnimalMixin.java:46-64`;
  the love cause is only used for death context, `.../tracker/world/entity/animal/AnimalMixin_Tracker.java:45-54`).
- Expected behavior: CREATOR = the context's creator (machine owner, breeding player for offspring), NOTIFIER = the
  context's notifier; fall back to the other only when one is missing.
- Suggested fix: in `postProcessEvent`, set CREATOR from `getCreator()` (else source player, else notifier) and NOTIFIER
  from `getNotifier()` when present. For breeding, add the love-cause player to the spawn frame in
  `EntityTickPhaseState#getSpawnTypeForTransaction`'s `BREEDING` branch or as the offspring's creator. This changes
  who plugins see as the owner of dispensed entities, so call it out in release notes.
- Test idea: dispenser with creator `A` and notifier `B`, loaded with TNT, powered; assert the `PrimedTnt` has creator
  `A` and notifier `B`. Fails today (creator `B`, no notifier).

### ON-14: Chunk and block-entity copies of creator/notifier drift apart
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `Keys.CREATOR`/`Keys.NOTIFIER` read from a location vs. from its block entity; block-entity tick
  contexts (hoppers, spawners, furnaces, `MovingPistonBlockEntity`).
- Context: tick contexts read the block entity's copy (`TrackingUtil.java:139-148`), location data reads the chunk's
  (`src/main/java/org/spongepowered/common/data/provider/block/location/ServerLocationData.java:101-108`).
- History: two write paths since stable-7; `setBlockNotifier`/`setBlockCreator` were added for the location data
  provider in 5ce8e0dc32 and are now used by phases too (8f965bfadb added another caller).
- Current behavior: `bridge$addTrackedBlockPosition` updates the block entity, but returns early when the block entity
  already holds the same UUID, skipping the chunk write (`LevelChunkMixin.java:193-207`); `bridge$setBlockNotifier` /
  `bridge$setBlockCreator` update only the chunk (`LevelChunkMixin.java:278-286`) and are what `PacketState`,
  `PlayerInteractPhase`, `GrowablePhaseState`, container opening
  (`src/mixins/java/org/spongepowered/common/mixin/inventory/event/server/level/ServerPlayerMixin_Shared_Inventory.java:104-110`)
  and `Keys.CREATOR`/`NOTIFIER` offers use. The two copies only reconcile on chunk load.
- Expected behavior: one write path that updates both, always.
- Suggested fix: make `setBlockNotifier`/`setBlockCreator` the only primitives, have them update the block entity at
  `pos` too, and reduce `addTrackedBlockPosition` to a dispatch on type (dropping the early return). Fix the wrong-map
  removal noted in ON-02 at the same time.
- Test idea: place a hopper, have a mock player open it (`ServerPlayerMixin_Shared_Inventory` path), then assert
  `((CreatorTrackedBridge) hopperBE).tracker$getNotifierUUID()` equals the chunk's notifier. Fails today.

### ON-15: Projectile impacts tag the notifier on the block in front of the hit face
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `CollideBlockEvent.Impact`; `Keys.NOTIFIER` of the hit block.
- Context: protection plugins want "who shot this target block / button".
- History: same code on stable-7 (`origin/stable-7:src/main/java/org/spongepowered/common/event/SpongeCommonEventFactory.java:1160-1164`).
- Current behavior: the event is built for `blockHitResult.getBlockPos()` but the notifier is written at
  `VecHelper.toBlockPos(impactPoint.blockPosition())`, the floored hit location
  (`src/main/java/org/spongepowered/common/event/SpongeCommonEventFactory.java:605-618`). A hit on the top, east or
  south face lands exactly on the next block's boundary and floors into the air block beyond it.
- Expected behavior: tag `blockPos`.
- Suggested fix: use `blockPos` (already computed at line 605).
- Test idea: shoot an arrow with creator `A` straight down onto a target block; assert the target block's notifier is
  `A` and the air above has none. Fails today.

### ON-16: The UUID index table can disagree with chunk data after a crash
- Severity: low / Confidence: likely / Platforms: all / Fix scale: small
- Events affected: `Keys.CREATOR`/`Keys.NOTIFIER` everywhere (wrong player, not just missing).
- Context: chunk entries store indexes, not UUIDs; the table lives in `level.dat`.
- History: introduced with chunk persistence in 5ce8e0dc32.
- Current behavior: a new UUID gets the next index in memory (`PrimaryLevelDataMixin.java:246-255`) without marking
  the level data dirty. Chunks are saved on unload and autosave; `level.dat` (with the table,
  `PrimaryLevelDataMixin.java:314-327`) on autosave and shutdown. After a crash between a chunk save and the next
  `level.dat` save, the chunk refers to an index the table no longer has, and the next new player is assigned that same
  index (`size()`), inheriting the crashed-away player's blocks. Not runtime-verified.
- Expected behavior: indexes on disk always resolve to the UUID that was meant.
- Suggested fix: store the UUID itself (two longs) in chunk NBT, or force a `level.dat` save (or append-only side
  file) whenever the table grows. The first also removes the table lookup on every read.
- Test idea: unit-level: assign a new UUID, serialize a chunk, reload `PrimaryLevelData` from its previous
  serialization, assign a different new UUID, reload the chunk, and assert its creator isn't the second UUID. Fails today.

### ON-17: Every creator/notifier write re-serializes the holder's Sponge data
- Severity: low / Confidence: likely (performance) / Platforms: all / Fix scale: small
- Events affected: none directly; tick-time cost on attributed redstone, fluids, chunk loads.
- Context: the lens asks about the cost of resolving creators. There is no UUID-to-User resolution on these paths any
  more (PR #3474 moved users to async loading; nothing under `event/` or `mixin/tracker` loads a `User`). The cost moved
  here instead.
- History: `CreatorTrackedMixin_Tracker` mirrors the fields into data keys since the API 8 data rewrite.
- Current behavior: `tracker$setTrackedUUID` calls `bridge$offer`/`bridge$remove` (`CreatorTrackedMixin_Tracker.java:60-77`),
  which sets the manipulator and runs `DataUtil.syncDataToTag`, copying and re-serializing the holder's Sponge data
  compound each time (`src/main/java/org/spongepowered/common/bridge/data/DataHolderProcessor.java:45-67`,
  `src/main/java/org/spongepowered/common/data/DataUtil.java:173-...`). Callers: every tick scheduled in an attributed
  context, twice (`LevelChunkTicksMixin.java:69-70`); every block entity added, twice, including on chunk load and
  worldgen (`LevelChunkMixin_Tracker.java:201-202`, with `null` → `bridge$remove`); every spawned entity.
- Expected behavior: the fields are the source of truth; data is synced when the holder is saved.
- Suggested fix: set the fields only, and write them into the data compound in the existing save hooks (`SavedTickMixin`,
  entity/block-entity save); skip the remove when the field was already null.
- Test idea: none functional; a JMH or gametest timing of scheduling 10k fluid ticks in a player context before/after.

---

## Coverage

Examined end to end:
- Storage: `LevelChunkMixin` tracker maps and packing, `Constants.Sponge.blockPosToShort/Int`, `PlayerTracker`,
  `PrimaryLevelDataMixin` UUID table, `ChunkSerializerMixin_Tracker` read/write, `CreatorTrackedMixin_Tracker`,
  `CreatorTrackedPlayerMixin_Tracker`, `CreatorTrackedData`, `ServerLocationData` keys, `SavedTickMixin`,
  `LevelChunkTicksMixin` (tick save/unpack), block-entity add on load.
- Propagation: `PhaseContext` creator/notifier and frame modifiers, `IPhaseState` defaults, every override of
  `postBlockTransactionApplication`, `associateNeighborStateNotifier`, `appendNotifierPreBlockTick`,
  `appendContextPreExplosion`; `TrackingUtil` tick entry points and `fireMinecraftBlockEvent`; `PooledPhaseState`;
  `NeighborUpdaterMixin_Tracker`; `SpawnEntityTransaction`; `BlockTransactionType`; `TransactionalCaptureSupplier`
  processing and the unwind gate in `PhaseTracker#completePhase`.
- Phases: player interact (place/break/use), use-item packet (buckets), packet states, interact-entity states,
  command states, block/fluid/random/block-entity/entity/player/world ticks, deferred scheduled updates, block events
  (pistons), dispense (dispenser and dropper), growth (as fixed on this branch), explosions, hoppers, collisions and
  projectile impacts, breeding.
- History against origin/stable-7, origin/api-8 and spot checks on api-11/14/16/21; GitHub #875, #2072, #3463, #3475,
  #3812, #4227, PR #3474.

Not covered, or covered without runtime confirmation:
- No runtime check (no Gradle, per rules). ON-16 and ON-17 are reasoned, not measured. #4227 (`/sponge info` showing no
  creator on freshly placed blocks) reads through `ServerLocation` -> chunk, not through snapshots, so ON-01 doesn't
  explain it alone; ON-02 explains it only below Y=0. Its root cause needs a runtime trace of a plain placement
  (`PLAYER_INTERACT` -> `BlockTransactionType#consumeEventsAndMarker` -> `associateTrackerToTarget`).
- Forge/NeoForge-specific hooks beyond fake players and bone meal (e.g. Forge's own place/break events feeding the
  tracker, mod block entities that don't extend vanilla tickers).
- Entity creator carry-over on dimension change (`Entity#restoreFrom`), item-entity merging, vehicle/hanging-entity
  drops, raids and villages, lightning from weather, minecart variants (TNT/hopper minecarts) beyond the general entity
  tick path.
- Plugin-driven changes (`BlockWorkerPhaseState`, scheduled tasks, volume streams) only checked for the missing hooks
  (they have none; see ON-06), not traced individually.

## Adjacent observations

- (migration) `ChunkSerializerMixin_Tracker#impl$readSpongeLevelData` `@Redirect`s `ChunkAccess#setLightCorrect` and
  never calls it, so every loaded chunk keeps `isLightCorrect == false` (`ChunkSerializerMixin_Tracker.java:91-127`,
  vanilla call at `ChunkSerializer.read` bytecode offset 937); since 5ce8e0dc32 (2021).
- (cause tracking) `ServerLevelMixin_Tracker#bridge$createSnapshot` discards `saveWithFullMetadata`'s result and adds
  an empty compound, so API snapshots of block entities carry no NBT (`ServerLevelMixin_Tracker.java:524-531`).
- (cause tracking) `PlayerInteractContext#parentContext` is never called, so `PlayerInteractPhase`'s forwarding is
  dead and spawn eggs used on blocks get the default spawn type, not `SPAWN_EGG` (`PlayerInteractPhase.java:64-109`).
- (cause tracking) Fluid ticks never push a cause frame (`FluidTickContext.java:53` sets `providesModifier = false` for
  every `LiquidBlock`); `ChangeBlockEvent` gets `CREATOR` through `ChangeBlock#getFrameMutator`, but other events fired
  during fluid ticks don't.
- (transactions) `AnimalMixin#impl$cancelSpawnResultIfMarked` adds the offspring itself when `BreedingEvent.Breed`
  passes, and vanilla `Animal#spawnChildFromBreeding` then calls `addFreshEntityWithPassengers` on it again
  (`AnimalMixin.java:46-64`); suspected duplicate add.
- (migration TODO) Off-thread entity spawns skip `SpawnEntityEvent.Pre` and transactions entirely ("TODO - async entity
  spawn logging", `ServerLevelMixin_Tracker.java:634-636`).
- (transactions) `InteractEntityPacketState`/`InteractAtEntityPacketState` only unwind when something was captured, so
  interactions with no captures fire nothing post-hoc (the gap #3463 describes).
