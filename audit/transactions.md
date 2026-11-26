# Transaction management audit (api-12, MC 1.21.1)

Lens: the new tracker's transactions. That covers `TransactionalCaptureSupplier`, the `GameTransaction` tree, effects and pipelines, block, block entity, spawn and drop transactions, the inventory transactions, and the mixins that feed them.
Worktree: `audit/events-transactions` at `99127b534d`. All paths are relative to the worktree root. Shorthand used in this report:
- `block/…`, `world/…`, `effect/…`, `inventory/…` and bare transaction class files mean `src/main/java/org/spongepowered/common/event/tracking/context/transaction/…`.
- `ServerLevelMixin_Tracker.java` means `src/mixins/java/org/spongepowered/common/mixin/tracker/server/level/ServerLevelMixin_Tracker.java`.
- `TrackingUtil.java`, `IPhaseState.java`, `PhaseContext.java` and `PhaseTracker.java` are in `src/main/java/org/spongepowered/common/event/tracking/`.
- `ServerPlayerMixin_Inventory.java` means `src/mixins/java/org/spongepowered/common/mixin/inventory/event/server/level/ServerPlayerMixin_Inventory.java`.
Method: read-only source tracing. Vanilla call sites were confirmed with `javap` against `joined-1.21.1.jar`, Forge against `forge/build/tmp/.cache/expanded`, and NeoForge against `minecraft-merged-mojang-patched.jar` (21.1.93). Nothing was run.

Tracker invariant applied throughout: cancellation flows down to what followed and never up. Every fix below restructures what the parent is, so that a dependent change becomes the child. None of them rolls back a parent from a child.

Two findings interact and must be fixed together. TX-01 attaches every child batch to the batch decider. TX-02 leaves drops that were prepared before their removal as siblings of that removal. In a two-element `[drops, removal]` batch, the TX-01 bug happens to give TX-02 the right parent. Fixing TX-01 alone turns that case into a guaranteed duplication.

---

### TX-01: Child batches are parented to the batch decider, not to the transaction that owns them
- Severity: high / Confidence: verified / Platforms: all / Fix scale: small (but must land with TX-02)
- Events affected: `SpawnEntityEvent`, `DropItemEvent.Destruct`, `NotifyNeighborBlockEvent`, `ScheduleBlockUpdateEvent`, `ChangeBlockEvent.All` (via what gets rolled back), `ChangeBlockEvent.Post`
- Context: protection plugins invalidate the individual `BlockTransaction`s they deny, for example blocks inside a claim during an explosion or a fluid flow. They rely on the drops, notifications and scheduled ticks of the allowed blocks going through. They also rely on `EventContextKeys.BLOCK_TARGET` and the root `BlockSnapshot` cause of a drop event naming the block the drop came from. Logging and rollback plugins attribute drops through that context too.
- History: the child-batch loop has passed `pointer` as the parent since the api-8 port (`bed5d01333`, 2020-08-30, and `a65e89c6fa`, 2020-11-28). stable-7 had no tree. It keyed drops by position (`BlockItemDropsSupplier`, a `Multimap<BlockPos, EntityItem>`) and removed them for each invalid transaction in `TrackingUtil.clearInvalidTransactionDrops`, so a sibling's invalidation could never reach them. `17f5f96e56` (api-12, 2026-10-14) widened the exposure: notifications whose reactions don't change blocks no longer end a batch, so an explosion or water spread "stays one ChangeBlockEvent.All". That puts more child-bearing transactions in the middle of a batch. Related open issue: #3451 ("More ChangeBlockEvent.All inconsistent", 1.16).
- Current behavior:
  - `TransactionalCaptureSupplier.batchTransactions` passes one of two deciders to `generateEventForTransaction`. On a type or world change it passes the first transaction of the batch (`src/main/java/org/spongepowered/common/event/tracking/context/transaction/TransactionalCaptureSupplier.java:250-263`). On primary children, an unbatchable transaction or the end of the list, it passes the last one (`:264-276`).
  - `generateEventForTransaction` walks the side effects of every transaction in the batch and batches their children with `parent = pointer`, which is the decider (`:327-337`, the call at `:336`). It does not use `transaction`, the one that owns the side effect.
  - `EventByTransaction.isParentOrDeciderCancelled` then checks that wrong parent (`src/main/java/org/spongepowered/common/event/tracking/context/transaction/EventByTransaction.java:49-51`). `processTransactions` marks the whole child batch cancelled and later restores it, which removes the spawned entities (`TransactionalCaptureSupplier.java:191-199`, `:218-229`, and `SpawnEntityTransaction.restore` at `world/SpawnEntityTransaction.java:113-116`).
  - The frame mutators use the same parent. `SpawnEntityTransaction` pushes `parent.original` as the cause and as `BLOCK_TARGET` (`world/SpawnEntityTransaction.java:71-81`). `NeighborNotification` pushes `parent.original` (`block/NeighborNotification.java:133-142`). `ExplosionState.createSpawnEvent` decides `DropItemEvent.Destruct` from `parent instanceof ChangeBlock` (`src/main/java/org/spongepowered/common/event/tracking/phase/general/ExplosionState.java:99-109`).
  - Concrete case: an explosion in stone or dirt. Each block goes through `ExplosionMixin_Tracker` (`src/mixins/java/org/spongepowered/common/mixin/tracker/world/level/ExplosionMixin_Tracker.java:62-83`), and its drops are spawned by `SpawnDestructBlocksEffect` as non-primary children of that block's `ChangeBlock`. None of these blocks has primary children, so the batch is `[A, B, C]` with C as the decider. A's and B's drop batches get `parent = C`.
  - If a plugin invalidates only C, A's and B's drops are deleted although A and B broke. That loses items.
  - The drop events for A and B carry C's snapshot as cause and `BLOCK_TARGET`.
  - If A is invalidated instead, `markCancelled` cascades through A's own children (`GameTransaction.java:142-145`). That direction works.
- Expected behavior: each child batch is judged against the transaction it descends from, and its cause names that transaction's block. This is what stable-7 did by position.
- Suggested fix: in `generateEventForTransaction`, pass `transaction` instead of `pointer` to `batchTransactions` at `:336`. Keep `pointer` only for the event's own frame mutator at `:305`. `EventByTransaction.parent` then means "the owner", so `isParentOrDeciderCancelled` and the frame mutators become correct without further changes. Ship this together with TX-02. Today the decider-as-parent accident is what cancels fluid and piston drops when their removal is invalidated.
- Test idea (`ChangeBlockEventGameTests`): place two isolated dirt blocks a and b. In one tracked context, call `level.destroyBlock(a, true)` and then `level.destroyBlock(b, true)`. A `ChangeBlockEvent.All` listener invalidates only b's transaction. Assert that one dirt `ItemEntity` exists at a and that the recorded `SpawnEntityEvent` for it has `BLOCK_TARGET` at a. Today a's item is removed and the event names b.

### TX-02: Drops prepared before their removal never attach to the removal, so an invalidated removal keeps its drop
- Severity: high / Confidence: verified (code paths and vanilla ordering), likely (runtime batch shape) / Platforms: all / Fix scale: medium
- Events affected: `ChangeBlockEvent.All` (invalidation), `SpawnEntityEvent` and `DropItemEvent.*` for block drops
- Context: this is the classic way to duplicate items through protection. Water washes torches, flowers or crops into a claim, a piston pushes into a protected flower, or a rail or redstone loses its support. The protection plugin invalidates the removal and the block is restored, but its drop already exists and is not tied to the removal.
- History: stable-7 removed drops by position for invalid transactions (see TX-01). The new tracker only links drops to a block change when `ChangeBlock.absorbBlockDropsPreparation` finds an existing BREAK at that position with the same state (`block/ChangeBlock.java:193-199`). In every vanilla path that drops before it removes, no such `ChangeBlock` exists yet. `3be5556ef8` and `3443fef307` (2025) fixed where the drop effect attaches after an absorption, but not the drops-first ordering. Related: #3451. #510 (2016) is the same symptom on the old tracker.
- Current behavior:
  - `BlockMixin_Tracker` wraps every `Block.dropResources` call in `logBlockDrops` (`src/mixins/java/org/spongepowered/common/mixin/tracker/world/level/block/BlockMixin_Tracker.java:67-107`).
  - `TransactionSink.logBlockDrops` logs a `PrepareBlockDropsTransaction` and, when nothing absorbs it, pushes the drops effect on that transaction itself (`context/transaction/TransactionSink.java:169-191`). The drops become children of P, and P is a sibling of the later removal.
  - These vanilla methods call `dropResources` before the block change (confirmed with javap):
    - `FlowingFluid.spreadTo`, which calls `WaterFluid.beforeDestroyingBlock` and then `setBlock`
    - `PistonBaseBlock.moveBlocks` (bytecode 257 then 271)
    - `BaseRailBlock.neighborChanged`
    - `RedStoneWireBlock.neighborChanged`
    - `DiodeBlock.neighborChanged`
    - the Forge and NeoForge `ServerPlayerGameMode.destroyBlock` path (TX-07)
  - P is never cancelled with its removal. P is "not an actual block transaction", so `generateEvent` gives it no `BlockTransaction` (`block/BlockEventBasedTransaction.java:83-85`), and `markCancelledTransactions` only cancels transactions that have one (`:130-136`).
  - Whether P's drop survives depends on TX-01. For `[P, C]`, the decider C is the parent and the drop is cancelled. For `[P1, C1, P2, C2]`, as when water spreads two ways in one fluid tick or a piston push breaks one block among moved ones, the decider is the last transaction. Invalidating C1 then restores torch 1 while P1's item stays: a duplicated item. Invalidating the last one deletes P1's item while torch 1 is gone: a lost item.
  - `NeighborNotification.cancelIfCauseCancelled` (`block/NeighborNotification.java:178-186`) is the only "my cause was cancelled" hook, and P has none.
- Expected behavior: a drop belongs to the removal of the block it came from, whatever the call order. Invalidating that removal rolls back that removal's drops and nothing else's.
- Suggested fix (restructure the parent so the drop becomes the removal's child):
  - When a `ChangeBlock` is logged with `BlockChange.BREAK`, or when the original state equals a pending P's state at the same world and position, re-parent the pending P. Detach P's `PrepareBlockDrops` side effect, with its spawn children, from its current list and `addLast` it onto the new `ChangeBlock`.
  - Track pending P's in a per-supplier map keyed like `latestChanges` (`TransactionalCaptureSupplier.java:70-73`). Clear an entry when the effect P was logged under closes without a matching removal.
  - P is a marker and not a world change, so moving it under the removal does not roll back anything upward. It makes the dependent drops the removal's children.
  - A smaller variant: give P a `removal` reference that the next same-position BREAK fills in, and implement `cancelIfCauseCancelled` on P's spawn children through it. Re-parenting is cleaner because it also fixes the cause and `BLOCK_TARGET`.
- Test idea:
  - Water case: a water source with two torches on stone that it reaches in the same fluid tick. The listener invalidates the transaction at torch A only. Assert torch A is still there and that no torch `ItemEntity` exists within 1 block of A.
  - Piston case (`PistonGameTests`): a piston pushes a stone row into a dandelion, and the dandelion's transaction is invalidated. Assert the dandelion remains and no dandelion item exists.
  - Both fail today, depending on which transaction is the batch decider.

### TX-03: Sponge's explosion block pipeline replaces `onExplosionHit` and loses vanilla's drop rules (TNT duplication, inverted decay)
- Severity: high / Confidence: verified / Platforms: all (it bypasses mod `onExplosionHit` overrides on Forge and Neo too) / Fix scale: medium, transactionalize recommended
- Events affected: `ChangeBlockEvent.All`, `DropItemEvent.Destruct`, `SpawnEntityEvent` (missing XP orbs and silverfish), `ExplosionEvent.Detonate` consumers
- Context: protection, economy and anti-duplication plugins, and every server, rely on explosions dropping what vanilla drops.
- History: `da6e70e8bc` (2025-03-08, backport of 547d7ff) removed the `finalizeExplosion` overwrite and now wraps the `BlockState.onExplosionHit` call. It kept the old effects (`AddBlockLootDropsEffect`, `ExplodeBlockEffect`, `SpawnDestructBlocksEffect`). `ExplosionState.populateLootContext` still uses the 1.16 meaning of `BlockInteraction.DESTROY`, which used to decay. Since 1.19.3, decay is `DESTROY_WITH_DECAY` and `DESTROY` keeps every drop. This is unchanged on api-14 through api-21 (`ExplosionState.java:88-89` on each). No GitHub issue found.
- Current behavior (`ExplosionMixin_Tracker.java:62-83`, effects in `context/transaction/effect/`):
  - **No `dropFromExplosion` check.** `AddBlockLootDropsEffect` always rolls the loot table (`effect/AddBlockLootDropsEffect.java:56-74`). `TntBlock.dropFromExplosion` returns false in vanilla. Under Sponge an exploded TNT block can drop a TNT item, and `ExplodeBlockEffect` (`effect/ExplodeBlockEffect.java:60-62`) also primes it through `wasExploded`: TNT duplication. The TNT loot table only has `survives_explosion`, so with no radius parameter the item always drops (see the next point).
  - **Decay is inverted.** `ExplosionState.populateLootContext` adds `EXPLOSION_RADIUS` when the interaction is `DESTROY` (`src/main/java/org/spongepowered/common/event/tracking/phase/general/ExplosionState.java:84-91`). Vanilla adds it only for `DESTROY_WITH_DECAY`: `BlockBehaviour.onExplosionHit` bytecode 127-149 is `if_acmpne` on `DESTROY_WITH_DECAY`. The result:
    - TNT explosions (`tntExplosionDropDecay=false`, `DESTROY`) decay their drops to about 1/r.
    - Creeper and mob explosions (`mobExplosionDropDecay=true`, `DESTROY_WITH_DECAY`) drop 100%, including the TNT item from the previous point.
  - **No `spawnAfterBreak`.** Vanilla calls `state.spawnAfterBreak(level, pos, EMPTY, indirectSource instanceof Player)` (bytecode 153-162). Sponge never does, so player-caused explosions give no ore XP and infested blocks don't release silverfish.
  - **Wrong origin.** The loot origin is `VecHelper.toVanillaVector3d(pos)`, the block corner, not `Vec3.atCenterOf(pos)`.
  - **Drops are no longer merged.** Vanilla merges stacks with `addOrAppendStack` and pops them after the loop. Sponge pops per block (`effect/SpawnDestructBlocksEffect.java:52-65`, with the `popResource` call suppressed at `ExplosionMixin_Tracker.java:54-60`), so it spawns more entities than vanilla.
  - **Air positions are processed.** The wrapper has no `isAir` check. A position already cleared earlier in the same explosion, such as a door's other half, reaches `bridge$startBlockChange` (`src/mixins/java/org/spongepowered/common/mixin/tracker/server/level/ServerLevelMixin_Tracker.java:365-389`). `bridge$createChunkPipeline` has already logged a `ChangeBlock` from air to air before `SetBlockToChunkSectionEffect` aborts (`src/mixins/java/org/spongepowered/common/mixin/tracker/world/level/chunk/LevelChunkMixin_Tracker.java:137-143`), so an air-to-air transaction appears in the event.
- Expected behavior: exactly vanilla's `onExplosionHit` outcome (drop rules, decay, `spawnAfterBreak`, merged stacks, mod overrides), with each block's drops as children of that block's `ChangeBlock`.
- Suggested fix:
  - Minimum:
    - Skip air.
    - Gate `AddBlockLootDropsEffect` on `block.dropFromExplosion(explosion)`.
    - Change `ExplosionState.populateLootContext` to `DESTROY_WITH_DECAY` and use `Vec3.atCenterOf`.
    - Add an effect that runs `spawnAfterBreak` inside the pipeline so its spawns are that change's children.
  - Better (transactionalize): stop replacing `onExplosionHit` and let it run. Its `level.setBlock(pos, AIR, 3)` is already captured by `ServerLevelMixin_Tracker.setBlock`. Wrap the `dropConsumer` so each `(stack, pos)` is remembered. At the end, run the vanilla `popResource` loop with each pop under `pushEffect(..., latestChange(world, pos))` (`TransactionSink.java:130`), so the merged drops become the right block's children. That keeps vanilla and mod semantics and the per-block parentage.
- Test idea: `level.explode(null, x, y, z, 3, Level.ExplosionInteraction.MOB)` next to a TNT block. Assert that no `Items.TNT` `ItemEntity` exists and that a `PrimedTnt` does. A second test explodes TNT (`DESTROY`) in a 3×3×3 dirt cube and asserts the dirt item count equals the number of broken blocks. Both fail today.

### TX-04: `Entity.spawnAtLocation` opens an entity-drops effect that is stored on the entity and closed only at removal
- Severity: high / Confidence: likely (one link: the tracker HEAD inject runs before core's cancelling HEAD inject, because the higher-priority tracker config is applied later and its HEAD callback lands first) / Platforms: all / Fix scale: small
- Events affected: `HarvestEntityEvent` (fired for entities that do not die), every event captured later in the same context (nested under it), `DropItemEvent`/`SpawnEntityEvent`
- Context: `HarvestEntityEvent` means "this entity is being harvested for its death drops". Plugins cancel it to suppress drops, for example from named or tamed mobs. Logging plugins record it as a death.
- History: introduced in the api-8 port, `fe01865886` (2020-08-30, "Implement EntityPreparingDrops transaction recording hooks"). Unchanged on api-14 and api-21 (`EntityMixin_Tracker.java:89-127`). No issue found.
- Current behavior:
  - The `spawnAtLocation(ItemStack, float)` HEAD inject opens `ensureEntityDropTransactionEffect` whenever the field `tracker$dropsTransactor` is null, and stores the transactor on the entity (`src/mixins/java/org/spongepowered/common/mixin/tracker/world/entity/EntityMixin_Tracker.java:87-110`).
  - It is closed only in `setRemoved` RETURN (`:112-128`), and the field is never reset to null.
  - `spawnAtLocation` is called by many entities that are not removed (javap): chicken eggs (`Chicken.aiStep`), sheep, mooshroom and snow golem shearing (`Sheep.shear` via `spawnAtLocation(ItemLike, int)`), turtle scute, panda slime, leash drops, and others.
  - For each of these:
    - An `EntityPerformingDropsTransaction` is recorded and its effect stays pushed for the rest of the context. `HarvestEntityEvent` is created for the living entity (`world/EntityPerformingDropsTransaction.java:124-130`). Everything logged afterwards in the same context nests under it, for example the shears' durability change or block changes later in the chicken's tick. Cancelling `HarvestEntityEvent` therefore rolls back unrelated changes.
    - The transactor stays on the entity across ticks, so later `spawnAtLocation` calls never open a new drops effect.
    - When the entity is finally removed, the stale `EffectTransactor.close()` runs `popEffect` on the old context's `TransactionalCaptureSupplier` (`context/transaction/EffectTransactor.java:52-65`, `TransactionalCaptureSupplier.java:120-122`). Phase contexts and their transactor are pooled and reused (`src/main/java/org/spongepowered/common/event/tracking/PooledPhaseState.java:40-83`). `reset()` at close does not protect against this later write (`PhaseContext.java:344-351`).
    - This sets a live or dormant supplier's current effect to a stale `previousEffect`. When that value is non-null, every later transaction in the reused context is appended to a detached effect and never processed: suspected, it needs the spawn to have happened inside another effect.
  - `ensureEntityDropTransactionEffect` itself (`TransactionSink.java:274-281`) is fine.
- Expected behavior: an entity-drops parent exists only around a death (`die` and `tickDeath`, which `LivingEntityMixin_Tracker` already wraps) or a destruction. Any effect opened for one `spawnAtLocation` call is closed when that call returns.
- Suggested fix:
  - Replace the HEAD inject and field with a `@WrapMethod` on `spawnAtLocation(ItemStack, float)` that uses try-with-resources around `ensureEntityDropTransactionEffect`.
  - Only open the effect when the entity is dying or removed (`isDeadOrDying()` or `isRemoved()`). Otherwise let the spawn be a plain child of whatever is current.
  - Delete `tracker$dropsTransactor` and the `setRemoved` close.
- Test idea: in a test context, call `sheep.shear(SoundSource.PLAYERS)` on a live sheep with `EventRecorder` on `HarvestEntityEvent`. Assert that none was recorded, and that a block change made afterwards in the same context fires its own `ChangeBlockEvent.All` with no `HarvestEntityEvent` in its cause. Today `HarvestEntityEvent` is fired for the living sheep.

### TX-05: `LivingEntity.die` is skipped entirely when the current context does not track block events
- Severity: high / Confidence: verified (code); the trigger is configuration-gated / Platforms: all / Fix scale: small
- Events affected: `DestructEntityEvent.Death`, `HarvestEntityEvent`, `DropItemEvent.Destruct`, and vanilla death handling (loot, XP, death message, killer credit, player death screen)
- Context: the tracker config lets admins turn off `block-event-creation` per entity, block or block entity type, a common performance tweak. That should only disable capture, not gameplay.
- History: added during the api-8 port (`fe01865886`, 2020-08-30; `b5222577329`, 2020-12-01, added the `doesBlockEventTracking` gate). Unchanged on api-14 through api-21. No issue found.
- Current behavior:
  - `tracker$wrapOnDeathWithState` redirects the only server-side `die` call, in `LivingEntity.hurt` (javap: `hurt` bytecode 685; the other call is in client `handleEntityEvent`).
  - The redirect returns **without calling `die`** when the level is fake or `!context.doesBlockEventTracking()` (`src/mixins/java/org/spongepowered/common/mixin/tracker/world/entity/LivingEntityMixin_Tracker.java:123-147`, returns at `:131-140`).
  - `doesBlockEventTracking` is false in these cases:
    - entity ticks whose entity type disabled block events (`phase/tick/EntityTickPhaseState.java:187-189`)
    - block, fluid and block entity ticks whose type disabled them (`LocationBasedTickPhaseState.java:92-94`)
    - generation and restoring phases
  - So a zombie killed by an arrow, when `minecraft:arrow` has block events off, or a mob killed by a conduit, when `minecraft:conduit` has them off, sits at 0 HP and is removed by `tickDeath` 20 ticks later. It gets no loot, XP, death event or advancement trigger.
  - A player in that situation never gets `ServerPlayer.die`, so the client never receives `ClientboundPlayerCombatKillPacket`.
  - The sibling `tickDeath` redirect handles the same conditions correctly by calling through (`:98-116`).
- Expected behavior: when tracking is off, `die` runs untracked.
- Suggested fix: replace the three bare `return`s with `this.shadow$die(cause); return;`.
- Test idea: create an `EntityTickContext` for a zombie with `setBlockEvents(false)`, switch to it, and call `zombie.hurt(damageSources().generic(), 1000)`. Assert that `zombie.isDeadOrDying()` holds and the `dead` field is true (accessor), and that `DestructEntityEvent.Death` fired. Today `die` never runs.

### TX-06: The `COLLISION` and `DELAYED_TASK` states capture transactions but never unwind them, so world changes go out with no events
- Severity: high / Confidence: verified (COLLISION, and the empty DELAYED_TASK unwind), likely (impact of DELAYED_TASK on Forge/Neo mod packet handlers) / Platforms: all (DELAYED_TASK impact mostly Forge/Neo) / Fix scale: small
- Events affected: `ChangeBlockEvent.All` and `.Post`, `SpawnEntityEvent` (only `.Pre` fires), `DropItemEvent.Destruct`, `HarvestEntityEvent`, inventory events. All are captured and then silently dropped.
- Context: mob farms kill by entity cramming. Mob-drop limiters, economy kill rewards and loggers expect drop and harvest events for those deaths. Forge and Neo mods apply world edits from their packet handlers through `server.execute` / `enqueueWork`, and protection plugins need `ChangeBlockEvent`s for them.
- History: `EntityCollisionState` has had no `unwind` since it was added (`8299bf2ca3`, 2020-04-30, "Rewrite entity collisions module", #2453). `DelayedTaskPhaseState.unwind` has been empty since `f558a5eb15` (2020-12-01); `49fe76a0fb`/`89982a0545` (2025) touched it without adding processing. `PhaseContext.notAllCapturesProcessed` always returns false, so the drop is silent.
- Current behavior:
  - `LivingEntity.pushEntities` runs in `EntityPhase.State.COLLISION` (`LivingEntityMixin_Tracker.java:149-165`). It includes vanilla's cramming `this.hurt(damageSources().cramming(), 6)`, which leads to `die`, death loot and XP. All of these are logged.
  - `EntityCollisionState` inherits `EntityPhaseState.unwind`, which is empty (`phase/entity/EntityCollisionState.java:29-40`, `phase/entity/EntityPhaseState.java:37-39`).
  - Every `MinecraftServer.doRunTask` task runs in `PluginPhase.State.DELAYED_TASK` (`src/mixins/java/org/spongepowered/common/mixin/tracker/server/MinecraftServerMixin_Tracker.java:109-118`), whose `unwind` is empty (`phase/plugin/DelayedTaskPhaseState.java:62-64`).
  - `PhaseTracker.completePhase` calls `unwind` only to process (`src/main/java/org/spongepowered/common/event/tracking/PhaseTracker.java:391-410`). The context then resets.
  - Entities were already added: `ServerLevelMixin_Tracker.tracker$throwPreEventAndRecord` logs and lets `addNewEntity` proceed (`:629-661`). Block changes were already applied. Neither can be cancelled.
  - The verification hook `notAllCapturesProcessed` is hard-coded to `false` (`src/main/java/org/spongepowered/common/event/tracking/PhaseContext.java:191-194`), so nothing reports this.
  - Other states with an empty base `unwind` (`TickPhaseState`, `BlockPhaseState`, `ListenerPhaseState`) are overridden by every concrete subclass except the intentional `RestoringBlockPhaseState`. `EnchantItemPacketState.unwind` is empty on purpose (its comment says so).
- Expected behavior: every state that allows block or entity tracking processes its captures, or folds them into its parent.
- Suggested fix:
  - Give `EntityCollisionState` and `DelayedTaskPhaseState` an `unwind` that calls `TrackingUtil.processBlockCaptures(context)`.
  - Make the `EntityPhaseState` base do the same, and opt out explicitly where needed.
  - Implement `notAllCapturesProcessed` as `transactor != null && !transactor.isEmpty()` after `unwind`, and have `processTransactions` clear the head when done, so a future empty `unwind` is reported.
- Test idea: put 25 cows in a 1×1 pen with `maxEntityCramming=24` and run 200 ticks. Assert that a `DropItemEvent.Destruct` or `HarvestEntityEvent` fired for every cow death. A second test calls `server.execute(() -> level.setBlock(pos, STONE, 3))` and asserts a `ChangeBlockEvent.All` fires. Both fail today.

### TX-07: Forge and Neo leak the drops effect they log before mining, so tool damage (and Forge's XP) is not a child of the break
- Severity: medium / Confidence: verified (code; the Forge and Neo `destroyBlock` order was confirmed) / Platforms: forge, neoforge (XP: forge only) / Fix scale: small
- Events affected: `ChangeBlockEvent.All` (cancellation side effects), `ChangeInventoryEvent` (tool durability), `SpawnEntityEvent` for XP orbs (Forge)
- Context: a protection plugin that invalidates the break in `ChangeBlockEvent.All` expects the attempt to have no lasting effect. On vanilla that holds: the tool damage is logged under the break and refunded. On Forge and Neo the durability is lost on every denied swing. On Forge each denied ore break spawns XP, so ores in a claim become an XP farm.
- History: `55570ff1cf` (2021-09-10, "Forge moves itemstack.mine before breaking the block", #3516) added the `logBlockDrops` call so that `pushEffect` had an owning transaction. The returned `EffectTransactor` was never closed. Unchanged on api-14, api-17 and api-21 (line 72 on each).
- Current behavior:
  - `forge/src/mixins/java/org/spongepowered/forge/mixin/tracker/server/level/ServerPlayerGameModeMixin_Forge_Tracker.java:72` and `neoforge/.../ServerPlayerGameModeMixin_Neo_Tracker.java:72` call `transactor.logBlockDrops(...)` and discard the returned `EffectTransactor`. P becomes the head, and its drops effect stays pushed for the rest of the packet context.
  - `pushEffect(InventoryEffect)` at `:76` falls back to P, because the current effect has no tail (`TransactionalCaptureSupplier.java:105-110`). The tool-damage `PlayerInventoryTransaction` is therefore P's child.
  - The actual break `ChangeBlock` from Forge's `removeBlock` is then logged into P's leaked effect. P has no `BlockTransaction`, so it has no event and is never cancelled.
  - On vanilla, `mineBlock` runs after `removeBlock` and the inventory effect attaches to the break (`vanilla/src/mixins/java/org/spongepowered/vanilla/mixin/tracker/server/level/ServerPlayerGameModeMixin_Vanilla_Tracker.java`). Forge 1.21.1 also calls `popExperience` directly in `destroyBlock`, after `playerDestroy` (`forge/build/tmp/.cache/expanded/.../ServerPlayerGameMode.java:280-282`). The orb therefore lands under P as well. NeoForge 21.1.x no longer pops XP there.
- Expected behavior: tool damage and XP from a break are children of that break's `ChangeBlock`, so invalidating the break restores both, as on vanilla.
- Suggested fix:
  - Don't log P before `mineBlock`. Let `mineBlock` mutate the stack untracked, and defer the capture: wrap Forge/Neo's private `removeBlock(BlockPos, boolean)`. After it returns, take `latestChange(world, pos)`, then:

    ```java
    try (var ignored = transactor.pushEffect(new ResultingTransactionBySideEffect(InventoryEffect.getInstance()), change)) {
        transactor.logPlayerInventoryChange(player, STANDARD);
        player.inventoryMenu.broadcastChanges();
    }
    ```

    `broadcastChanges` detects the stack change whenever it runs.
  - On Forge, wrap the `popExperience` call in `destroyBlock` the same way, under `latestChange`.
  - At minimum, close the leaked transactor with try-with-resources.
- Test idea (Forge/Neo gametest): a fake player with an iron pickaxe at full durability mines diamond ore, and a listener invalidates the transaction. Assert the ore is restored, the pickaxe damage is 0, and (Forge) no `ExperienceOrb` exists nearby. Today the damage is 1 and, on Forge, an orb exists.

### TX-08: When one batch changes the same position twice, only the first change is cancelled with its merged `BlockTransaction`
- Severity: medium / Confidence: verified (code), likely (runtime scenarios) / Platforms: all / Fix scale: small
- Events affected: `ChangeBlockEvent.All` (invalidation), and the children of the later change (`SpawnEntityEvent`, `NotifyNeighborBlockEvent`, nested `ChangeBlockEvent.All`)
- Context: commands such as `/setblock … destroy` (`destroyBlock` then `place`), plugin or WorldEdit-style code that sets a position twice in one listener, and similar paths produce two sibling changes at one position. The API exposes them as one `BlockTransaction` with intermediaries, and a protection plugin invalidates that one transaction.
- History: `4a184689df` (2025-07-23) fixed the rollback target by giving only the first transaction a `Supplier` to the merged entry ("Only the original transaction should perform the cancellation"). Later transactions at that position were left with no link.
- Current behavior:
  - `BlockEventBasedTransaction.generateEvent` merges by position and sets `eventTransaction` only when `eventTransaction == mergedEventTransaction`, that is, only for the first change (`block/BlockEventBasedTransaction.java:88-101`).
  - `markCancelledTransactions` skips transactions with a null `eventTransaction` (`:130-136`). The later change tx2 is never cancelled, so its children are never cancelled either (`GameTransaction.markCancelled`, `:142-145`).
  - The world is restored correctly, because tx1 restores the original last. But tx2's spawns, scheduled ticks and nested changes stand. Example: `/setblock` on a carved pumpkin with `destroy` over an iron golem pattern. The merged transaction is invalidated, yet the golem spawn and the clearing of the iron blocks (tx2's `BlockAddedEffect` children) still happen.
  - `latestChanges` also points at tx2 (`TransactionalCaptureSupplier.java:128-130`), so notifications from that position are never cancelled by cause.
- Expected behavior: invalidating a merged `BlockTransaction` cancels every change folded into it.
- Suggested fix: set `eventTransaction = () -> eventTransactions.get(pos)` on every merged transaction. Rollback runs in reverse (`TransactionalCaptureSupplier.java:223-226`): tx2 restores the intermediate state, then tx1 restores the original, so the final state stays correct. All children are then cancelled through `markCancelled`.
- Test idea: in one context, call `level.destroyBlock(p, false)` and then `level.setBlock(p, CARVED_PUMPKIN, 3)` on top of an iron T. The listener invalidates the single transaction at p. Assert there is no `IronGolem` and the iron blocks remain. Today a golem spawns.

### TX-09: Block entity contents change outside the transaction, and result snapshots carry no block entity data
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `ChangeBlockEvent.All` and `.Post` (snapshots), and rollback through `BlockTransaction.invalidate` or a cancel
- Context: rollback and logging plugins (CoreProtect-like) and protection plugins restore or record containers. A denied `/setblock`, `/fill`, `/clone` or structure placement should give back the chest it cleared.
- History: `ChangeBlock.getResultingSnapshot` has never included the block entity since the api-8 port. `bridge$createSnapshot` lost its block entity data in the 1.18 update, `e63455329a` (2021-11-30). There `tileEntity.save(nbt)` became `tileEntity.saveWithFullMetadata()`, which returns the tag, and the return value was dropped. `3466628d03` (2024-03-02) kept that shape. Its "TODO - custom data" dates from `4a68ea2500` (2020-01).
- Current behavior:
  - **Cleared before the transaction.** Vanilla calls `Clearable.tryClear(be)` before the block change in `SetBlockCommand` (bytecode 96 then 112), `FillCommand` (191 then 201), `CloneCommands` (577 and 734, before barrier and target sets) and `StructureTemplate.placeInWorld` (324 then the barrier set). The `ChangeBlock` snapshot is taken afterwards in `bridge$createChunkPipeline` (`LevelChunkMixin_Tracker.java:134-140`), so it holds an empty container. Cancelling restores an empty chest.
  - **Loaded after the transaction.** `BlockInput.place` and structure placement call `loadWithComponents` on the new block entity after `setBlock`. That is not captured, and `ChangeBlock.getResultingSnapshot` builds only state, position and world (`block/ChangeBlock.java:175-185`). `finalReplacement()` therefore never has block entity data, and re-applying it (redo) creates an empty container.
  - **Empty compound in the TickBlockEvent snapshot.** `ServerLevelMixin_Tracker.bridge$createSnapshot` calls `tileEntity.saveWithFullMetadata(...)`, drops the result and adds an empty `CompoundTag` (`ServerLevelMixin_Tracker.java:519-533`). `TickBlockEvent` snapshots (`TrackingUtil.java:177, 211`) therefore have a non-null, empty compound. `SpongeBlockSnapshot.restore` would load that and wipe the block entity (`src/main/java/org/spongepowered/common/block/SpongeBlockSnapshot.java:198-202`).
- Expected behavior: the original snapshot reflects the block entity as it was before the operation that replaced the block. The final snapshot reflects it when the event is built.
- Suggested fix:
  - Clear: redirect `Clearable.tryClear` at those four call sites. When the target is a `BlockEntity` and the context tracks blocks, snapshot it (`TrackingUtil.createPooledSnapshot` with the block entity) into a `pendingOriginal` map on the supplier, keyed by world and position. `bridge$createChunkPipeline` then uses it as the `ChangeBlock` original instead of the post-clear state.
  - Load: build `getResultingSnapshot` lazily with `TrackingUtil.addTileEntityToBuilder(world.getBlockEntity(pos), …)`. Events are generated at unwind, after the load.
  - `bridge$createSnapshot`: use the returned tag, as `TrackingUtil.addTileEntityToBuilder` does (`TrackingUtil.java:444-454`).
- Test idea: a chest with 5 diamonds; run `/setblock ~ ~ ~ stone` from a command source, and have the listener cancel `ChangeBlockEvent.All`. Assert the chest is back with 5 diamonds. Today it is back empty.

### TX-10: Absorption searches only one level of the tree, so nested block entity removals and drop preparations are logged twice
- Severity: medium / Confidence: verified (iterator depth), likely (event-level duplication) / Platforms: all / Fix scale: medium
- Events affected: `ChangeBlockEvent.All` (duplicate positions), `DropItemEvent.Destruct` and `SpawnEntityEvent` (missing `BLOCK_TARGET`)
- Context: loggers and protection plugins assume one `BlockTransaction` per changed position. Drop attribution needs the drop to sit under its `ChangeBlock`.
- History: `ReverseDeepIterator` has been one level deep since the api-8 port. `17f5f96e56` moved notification reactions one level deeper ("A notification's delivery now records what the target did in response as its children", `NeighborUpdaterMixin_Tracker.java:79`). Any change a target makes in `neighborChanged` is now at depth 2 or more.
- Current behavior:
  - `logTransaction` first searches `descendingIterator()` from the root tail (`TransactionalCaptureSupplier.java:138-148`).
  - `ReverseDeepIterator` visits only each root's direct children, through `reverseChildIterator`/`ReverseChildIterator` (`context/transaction/ReverseDeepIterator.java:40-79`, `GameTransaction.java:186-188, 273-338`). `DeepIterator` has the same limit.
  - The fallback `ResultingTransactionBySideEffect.addChild` searches only the current effect's own children (`ResultingTransactionBySideEffect.java:52-61`), never the transaction that owns the effect.
  - The result for a change at depth 2 or more: the `RemoveBlockEntity` that `OldBlockOnReplaceEffect` causes (`effect/OldBlockOnReplaceEffect.java:59-63`, then `ServerLevelMixin_Tracker.shadow$removeBlockEntity` at `:562-586`) is not absorbed into the `ChangeBlock` that already queued that removal (`LevelChunkMixin_Tracker.java:149-152`, `ChangeBlock.acceptTileRemoval` at `:139-152`).
  - It is recorded as a separate BLOCK child, so the position appears again as a MODIFY in a child `ChangeBlockEvent.All`.
  - The same happens to a nested `destroyBlock`'s `PrepareBlockDropsTransaction`. It stays a standalone parent of the drops, so `SpawnEntityTransaction`'s frame finds no `ChangeBlock` parent: no `BLOCK_TARGET`, and no `DropItemEvent.Destruct` in `ExplosionState`.
  - Example: a comparator on a block the player breaks. The comparator is removed in `DiodeBlock.neighborChanged` at depth 2.
- Expected behavior: a transaction that should be absorbed looks first at its own ancestors, the owner of the current effect and that owner's ancestors.
- Suggested fix: keep a stack of `(effect, parentTransaction)` in `TransactionalCaptureSupplier`. `EffectTransactor` already holds `parent`. In `logTransaction`, try the absorber against the current effect's parent chain, innermost first, before the root scan. This is cheaper than a fully deep reverse iterator and matches where absorbers live: the `ChangeBlock` whose pipeline is running.
- Test idea: stone with a comparator on top. The player breaks the stone (`ServerPlayerGameMode.destroyBlock`). Collect every `BlockTransaction` position across the context's `ChangeBlockEvent.All`s and assert the comparator's position appears exactly once. Assert the comparator drop's `SpawnEntityEvent` has `BLOCK_TARGET` at the comparator. Both fail today.

### TX-11: Transactions in a batch that produces no event are never restored
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: block events under a cancelled parent (`AddBlockEventTransaction`), and `ChangeBlockEvent.All` rollback completeness
- Context: a cancelled change should not leave queued block events (`level.blockEvent`) behind.
- History: this regressed in 2024, when these transactions stopped producing `BlockTransaction`s. `02f45e8f0b` (2024-09-27, "Ignore PrepareBlockDropsTransaction when generating ChangeBlockEvent.All") did it for drop preparations. `c3daf7d7ae` (2024-10-10, "Filter out block updates and block events from ChangeBlockEvent#All") did it for `AddBlockEventTransaction`. Before those commits, a batch of them always had an event, so its rollback ran.
- Current behavior:
  - A batch made only of non-actual block transactions makes `BlockEventBasedTransaction.generateEvent` return empty (`block/BlockEventBasedTransaction.java:103-105`). An example is a piston's queued event as the only reaction to a notification.
  - `generateEventForTransaction` then adds no `EventByTransaction` (`TransactionalCaptureSupplier.java:316-325`).
  - The rollback loop restores only transactions listed in `batched` (`:218-229`). `markCancelled` from a cancelled parent flags them, but `AddBlockEventTransaction.restore`, which removes the queued event (`block/AddBlockEventTransaction.java:86-89`), never runs.
  - Vanilla pistons re-check power when the event fires, which limits the impact. Note blocks and bells normally share a batch with their own power-state change. Mod blocks that queue block events without a state change are fully affected.
- Expected behavior: every cancelled transaction gets `restore` called.
- Suggested fix: when `generateEvent` returns empty, still record the batch, for example as an `EventByTransaction` with a null event or in a parallel list, so the rollback pass restores its cancelled transactions.
- Test idea: a test-only block whose `neighborChanged` calls `level.blockEvent(pos, this, 1, 0)` and counts `triggerEvent`. A lever is flipped next to it, and the listener invalidates the lever's transaction. Assert `triggerEvent` was not called on the next tick. Today it is.

### TX-12: The world pipeline uses the chunk's "same block" check where vanilla requires the same state
- Severity: low / Confidence: verified (difference), suspected (gameplay impact) / Platforms: all / Fix scale: small
- Events affected: `NotifyNeighborBlockEvent` (extra tickets), and the neighbor shape updates captured as `ChangeBlockEvent.All`
- Context: when `onPlace` replaces a block's own state (redstone wire setting its power, any block that re-sets itself), vanilla skips the outer `setBlock`'s client, neighbor and shape updates, because the inner `setBlock` did them.
- History: `CheckBlockPostPlacementIsSameEffect` has been in the world pipeline since `286efc6752` (2020-08-08, "Inline PhaseTracker.setBlockState to ServerWorldMixin_Tracker"). `813f52a003` (2025-01-12, "update block change pipeline to match engine") did not change it.
- Current behavior:
  - The world pipeline adds `CheckBlockPostPlacementIsSameEffect` (`ServerLevelMixin_Tracker.java:410`). That effect passes when `currentState.is(newState.getBlock())` (`effect/CheckBlockPostPlacementIsSameEffect.java:43-55`).
  - Vanilla `Level.setBlock` requires `getBlockState(pos) == state` (javap bytecode 75, `if_acmpne 252`).
  - So after a nested same-block state change, Sponge still runs `NotifyNeighborSideEffect` and `UpdateConnectingBlocksEffect` with the stale `newState`. That adds `blockUpdated` notifications and calls `updateNeighbourShapes` with a state that no longer exists.
- Expected behavior: the world-level stage matches vanilla's identity check. `WorldBlockChangeCompleteEffect` already uses identity.
- Suggested fix: give `bridge$makePipeline` a world-specific effect that returns `EffectResult(newState, true)` unless `chunk.getBlockState(pos) == newState`.
- Test idea: place redstone wire next to a redstone block with `setBlock(pos, wire, 3)` and record `NotifyNeighborBlockEvent`. Assert that no ticket's notifier state is the power-0 wire. Today one is.

### TX-13: `logPlayerInventoryChangeWithEffect` attaches its effect to the current tail after the transaction was absorbed
- Severity: low / Confidence: likely / Platforms: all / Fix scale: small
- Events affected: `ChangeInventoryEvent` and whatever else is logged inside that effect (spawns, block changes during item use)
- Context: this is the same class of bug that `3be5556ef8` and `3443fef307` (2025) fixed for `logBlockDrops`: an effect pushed after an absorbed log lands on an unrelated transaction.
- History: see above. The inventory variant was not touched.
- Current behavior:
  - `logPlayerInventoryChangeWithEffect` logs a `PlayerInventoryTransaction` and then calls `pushEffect` without an explicit parent (`TransactionSink.java:357-361`).
  - That transaction is absorbed by an earlier one for the same player and creator (`inventory/PlayerInventoryTransaction.java:79-92`). This happens inside `handleUseItem`'s effect when `setItemSlot` fires (`ServerPlayerMixin_Inventory.java:107-122`).
  - `pushEffect` then takes `effect.tail`, or the root tail, whichever happens to be last (`TransactionalCaptureSupplier.java:105-110`). For a bucket use, that is the water `ChangeBlock`. Anything logged in that effect and not absorbed becomes that change's child, and is rolled back if only the water placement is denied.
  - Also, `Objects.requireNonNull(this.tail)` in `orElse` is evaluated eagerly, even when `effect.tail` exists.
- Expected behavior: the effect is pushed on the absorbing transaction.
- Suggested fix: return the absorber from `logTransaction` (or give `AbsorbingFlowStep.absorbChildren` a default that calls `pushEffect(effect, absorber)`). Use it in `logPlayerInventoryChangeWithEffect`, mirroring `ChangeBlock.absorbBlockDropsPreparationChildren` (`block/ChangeBlock.java:201-204`). Use `orElseGet`.
- Test idea: use a water bucket on a block in a protected spot. The listener invalidates the water placement only. Assert that the bucket-to-empty-bucket `ChangeInventoryEvent` was still posted and not rolled back, and that an entity spawned by the item use, if any, survives.

### TX-14: XP orb merging changes an existing orb outside any transaction
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `SpawnEntityEvent` (XP orbs), and `ChangeBlockEvent.All` and `HarvestEntityEvent` rollbacks
- Context: rolling back a cancelled break or kill should remove its XP.
- History: vanilla `ExperienceOrb.award` merges into a nearby orb (`tryMergeToExisting`) since 1.17. Sponge has no hook for it.
- Current behavior: `ExperienceOrb.award` first tries `tryMergeToExisting`, which raises the existing orb's `count` and resets its `age` with `putfield` (javap bytecode 72 and 78). Only if that fails does it `addFreshEntity`. A merged award produces no `SpawnEntityTransaction`, so the XP from a denied ore break or kill survives in the old orb. The merge happens randomly (`nextInt(40)` by id).
- Expected behavior: XP from a cancelled cause disappears.
- Suggested fix: in tracked contexts, redirect `tryMergeToExisting` in `award` to return false. The new orb is then captured, and vanilla merges orbs later in `ExperienceOrb.tick` anyway.
- Test idea: with an orb of value 3 near a position, in a tracked context with the spawn cancelled, call `ExperienceOrb.award(level, pos, 3)` 200 times. Assert the existing orb's `count` is unchanged.

---

## Coverage

Examined end to end:
- **Core tree and processing:** `TransactionalCaptureSupplier` (`logTransaction`, `pushEffect`/`popEffect`, `processTransactions`, batching, rollback, post events), `GameTransaction` (cascade, child iterators), `DeepIterator`/`ReverseDeepIterator`, `EffectTransactor`, `ResultingTransactionBySideEffect`, `EventByTransaction`, `TransactionSink`, `TransactionFlow`/`StatefulTransaction`, `WrapperTransaction` and its use in `PortalProcessorMixin`.
- **Block transactions:** `ChangeBlock`, `BlockEventBasedTransaction` (merge and cancellation), `PrepareBlockDropsTransaction`, `AddBlockEventTransaction`, `RemoveBlockEntity`, `ReplaceBlockEntity`, `NeighborNotification`, `ScheduleUpdateTransaction`, `BlockTransactionType` (Post).
- **World transactions:** `SpawnEntityTransaction`, `EntityPerformingDropsTransaction`.
- **Pipelines and effects:** `ChunkPipeline`, `WorldPipeline` and every chunk, world and explosion effect, compared instruction by instruction with vanilla `LevelChunk.setBlockState`, `Level.setBlock` and `BlockBehaviour.onExplosionHit`.
- **Mixins feeding the tracker:**
  - `ServerLevelMixin_Tracker`: `setBlock`, `destroyBlock`, `startBlockChange`, block entity set and remove, `addEntity`, block events, `bridge$createSnapshot`
  - `LevelChunkMixin_Tracker`
  - `BlockMixin_Tracker`
  - `ExplosionMixin_Tracker` and `ExplosionState`
  - `EntityMixin_Tracker` and `LivingEntityMixin_Tracker`
  - the Forge and Neo `ServerPlayerGameMode` tracker mixins against their patched `destroyBlock`
  - `NeighborUpdaterMixin_Tracker`
  - `MinecraftServerMixin_Tracker`
- **Unwind sweep:** every phase state's `unwind` was checked for processing, which produced TX-06.
- **Inventory:** read `ContainerBasedTransaction`, `InventoryBasedTransaction`, `ClickMenuTransaction`, `PlayerInventoryTransaction`, `DropFromPlayerInventoryTransaction`, `SlotBasedTransaction`/`ContainerSlotTransaction`, and the effect-pushing inventory mixins in `ServerPlayerMixin_Inventory` and `ServerGamePacketListenerImplMixin_Inventory`.

Not covered, or covered only lightly:
- Crafting and shift-click transactions (`CraftingTransaction`, `CraftingPreviewTransaction`, `ShiftCraftingResultTransaction`, `PlaceCraftingRecipeTransaction`, `PlaceCookingRecipeTransaction`), menu open and close, trade selection, carried item, creative clicks, and the `broadcastChanges` slot capture in `AbstractContainerMenuMixin_Inventory`. Slot original and final values, cursor and shift-click correctness were not traced.
- `TileEntityPipeline`, `AddTileEntity` and `SetAndRegisterBlockEntityToLevelChunk` were only skimmed.
- `RestoringBlockPhaseState` interactions during rollback, for example nested restores that log, were not traced.
- Forge and Neo capability or modded block entity behavior.
- Async and off-thread paths (`TODO - async entity spawn logging`).
- No runtime verification: Gradle was not run. Two points need a runtime check: the HEAD-inject order for TX-04 and the batch shapes assumed in TX-01 and TX-02.

## Adjacent observations

- Missing API events: player and destroy drops outside explosions produce a plain `SpawnEntityEvent`, not `DropItemEvent.Destruct`. Only `ExplosionState` overrides `createSpawnEvent` for a `ChangeBlock` parent (`IPhaseState.java:372-378`, `ExplosionState.java:99-109`).
- Missing API events: when `allowsBulkEntityCaptures()` is false, `tracker$throwPreEventAndRecord` fires only `SpawnEntityEvent.Pre` and then lets the spawn through, with no `SpawnEntityEvent` (`ServerLevelMixin_Tracker.java:658-660`).
- Cause tracking: `generateEventForTransaction` pushes the parent event onto the same frame once per child-bearing transaction (`TransactionalCaptureSupplier.java:331`), which duplicates causes.
- Event ordering: side effects outside the world are applied before `ChangeBlockEvent.All` and never rolled back on cancel. These include stats and awards and food exhaustion in `Block.playerDestroy`, the break particles in `WorldDestroyBlockLevelEffect`, and `gameEvent(BLOCK_DESTROY)` with sculk vibration state in block entities (`ServerLevelMixin_Tracker.java:491-494`).
- Migration TODOs:
  - `EntityPerformingDropsTransaction.restore` is a TODO no-op (`world/EntityPerformingDropsTransaction.java:133-140`).
  - `TransactionSink.logSlotTransaction` drops `InventoryMenu` slot changes during `EntityTickContext` with a "TODO remove warning" (`TransactionSink.java:324-328`).
  - `ServerLevelMixin_Tracker:635` has "TODO - async entity spawn logging".
  - `SpongeBlockSnapshot.restore:170` has "TODO - rewrite".
- Dead check: `ContainerBasedTransaction.generateEvent`'s `isContainerEventAllowed` gate can never fire, because `filter(b -> !b).findAny().orElse(false)` always yields false (`inventory/ContainerBasedTransaction.java:121-127`). If it were made live, `ClickMenuTransaction.isContainerEventAllowed` would reject the normal case (`inventory/ClickMenuTransaction.java:105-113`).
- Platform events: Forge's `BlockEvent.BreakEvent` result is the only Pre-style gate on Forge breaks. The Sponge `ChangeBlockEvent.Pre` placement relative to Forge's `mineBlock` was not checked.
