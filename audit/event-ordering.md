# Event ordering with transactions and phase states (api-12, MC 1.21.1)

Auditor lens: PhaseTracker push/pop/unwind, UnwindingState, IPhaseState unwind and post-processing, which events are batched to unwind and which fire immediately, and the Pre/Post pairs.

Worktree: `audit/events-event-ordering` at `99127b534d` (tip of `fix/dispenser-drop-item-event`). Paths are repo-relative. "Later branches" means `origin/api-14` and `origin/api-21`, which I checked for every finding.

Already fixed on this branch, so not reported here: 22bfd6833f, 8f965bfadb, bced6ccb58, baff03836c.

Every suggested fix keeps the maintainer's rule: cancelling a child never rolls back its parent. Where the order is wrong, the fix restructures what the parent is. It never adds child-to-parent rollback.

---

### EO-01: `LivingEntity.die()` is skipped entirely when the current phase doesn't track block events, is off-thread, or is in a fake world

- Severity: high / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `DestructEntityEvent.Death`, `HarvestEntityEvent`, `DropItemEvent.Pre`, `SpawnEntityEvent(.Pre)` for death drops and experience, and the vanilla death itself (`dead=true`, loot, XP, kill credit, death message, `ClientboundPlayerCombatKillPacket`, advancements, `GameEvent.ENTITY_DIE`).
- Context: The tracker wraps `LivingEntity.hurt`'s call to `die(...)` so death drops become children of an `EntityPerformingDropsTransaction`. Many systems depend on `die()` actually running: kill-tracking and economy plugins (Death, Harvest), logging/rollback (drops), protection (Death cancel), and vanilla itself (loot, XP, the player death screen).
- History: In fe01865886 (2020-08-30, "Implement EntityPreparingDrops transaction recording hooks", during the 1.15 to 1.16 api-8 port), `tracker$wrapOnDeathWithState` changed from "enter the death phase if possible, then always call `shadow$onDeath`" to three early `return;`s that skip the call. The sibling redirect `tracker$enterDeathPhase`, written in the same commit, correctly falls back to `shadow$tickDeath()` in each branch. The death redirect does not, which looks like a copy slip. The bug is unchanged on origin/api-14 and origin/api-21. I found no existing issue.
- Current behavior: `src/mixins/java/org/spongepowered/common/mixin/tracker/world/entity/LivingEntityMixin_Tracker.java:123-148`:
  - `:131-132`: `if (!instance.onSidedThread()) return;`
  - `:134-135`: `if (bridge$isFake()) return;`
  - `:138-139`: `if (!context.doesBlockEventTracking()) return;`
  - only then `:141-145` calls `this.shadow$die(cause)`.

  `doesBlockEventTracking()` is false in these cases:
  - `CompletePhase` (empty stack), `phase/general/CompletePhase.java:56`
  - every generation state, `phase/generation/GeneralGenerationPhaseState.java:73`
  - `RESTORING_BLOCKS`, `phase/block/RestoringBlockPhaseState.java:57`
  - any entity, block entity, block or fluid tick whose tracker entry has `block-event-creation=false`: `EntityTickContext.java:43`, `TileEntityTickContext.java:40`, `BlockTickContext.java:58`, `FluidTickContext.java:57`, via `EntityTickPhaseState.java:187` and `LocationBasedTickPhaseState.java:92`.

  The `UnwindingPhaseContext` copies the flag (`UnwindingPhaseContext.java:58`).

  Example: an admin sets `block-event-creation=false` for a mob, or for the conduit block entity, as a tracker performance knob. Every entity that mob or that conduit kills keeps its health at 0 with `dead == false`. `LivingEntity.tickDeath` later removes it after 20 ticks with no drops, no XP, no Death event and no kill credit. For a `ServerPlayer`, `ServerPlayer.die` never runs, so the player gets no death message and no combat-kill packet. A mob dying in its own tick, for example burning in daylight, is affected the same way when its own type has the flag off.
- Expected behavior: Vanilla death always runs. Not tracking block events should only skip the transaction wrapping, as `tracker$enterDeathPhase` already does at `:100-111`.
- Suggested fix: In each early-return branch of `tracker$wrapOnDeathWithState`, call `this.shadow$die(cause)` before returning. Better, fold the three branches into a single `if (!tracked) { this.shadow$die(cause); return; }`. Apply it to api-12 and forward-merge it.
- Test idea: `DeathGameTests.dieOutsideTrackedPhase`. Spawn a zombie and register a `DestructEntityEvent.Death` counter. Inside a `BlockPhase.State.RESTORING_BLOCKS` context (or with the attacker's `TrackableBridge` block-event creation set to false), call `zombie.hurt(damageSources().genericKill(), Float.MAX_VALUE)`. Assert the Death event fired once and that `zombie.dead` is true. Today it does not fire and `dead` is false.

### EO-02: `HarvestEntityEvent` fires once more on every death-animation tick (about 21 per kill), and also fires when the death was cancelled

- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `HarvestEntityEvent`, plus the ordering of `DestructEntityEvent.Death` against `HarvestEntityEvent`.
- Context: `HarvestEntityEvent` is the parent event for death drops. Cancelling it removes the drops, because they are its side-effect children. Kill counters, bounty and economy plugins, and drop-control plugins listen to it.
- History: `tracker$enterDeathPhase` redirects `LivingEntity.tickDeath()` and logs an `EntityPerformingDropsTransaction` every time it is called. That was correct in 1.15, when `onDeathUpdate` dropped experience at `deathTime == 20`. Since 1.16 the XP drop has moved into `die` → `dropAllDeathLoot` → `dropExperience`. I checked the 1.21.1 bytecode: `tickDeath` only increments `deathTime` and calls `remove(KILLED)`, but the redirect was never removed. It was introduced as DEATH_UPDATE in 2a14615098 (2020-03) and turned into the drops transaction in fe01865886. It persists on api-14 and api-21. Issue #1735 is unrelated (a TargetPlayer request).
- Current behavior:
  - `LivingEntityMixin_Tracker.java:95-116`: every tick while `isDeadOrDying()` (20 ticks) calls `TransactionSink.ensureEntityDropTransactionEffect` (`TransactionSink.java:274-281`). That logs a fresh transaction in that tick's `EntityTickContext`. It is not absorbed, because each tick has a new context.
  - `EntityPerformingDropsTransaction.java:119` marks the transaction unbatchable, and `:124-129` always generates a `HarvestEntityEvent`, even with no children.
  - `TransactionalCaptureSupplier.processTransactions` (`:180-233`) posts it at unwind (`TransactionalCaptureSupplier.java:264-275`).
  - Result: one Harvest from `die` plus about 20 Harvests with no drops. Cancelling any of the later ones does nothing, because `restore` is a TODO no-op (`:133-139`).
  - Separately, the `die` transaction is logged before `die()` runs (`:141`). If `DestructEntityEvent.Death` is cancelled at `die` HEAD (`LivingEntityMixin.java:145-159`), the entity is healed but `HarvestEntityEvent` still fires at unwind, for an entity that did not die.
- Expected behavior: Exactly one `HarvestEntityEvent` per actual death, thrown after `DestructEntityEvent.Death` and only if Death was not cancelled.
- Suggested fix:
  1. Delete the `tickDeath` redirect `tracker$enterDeathPhase`. Nothing in 1.21 `tickDeath` spawns anything.
  2. Make the drops transaction conditional on the death going through. Either log it from an `@Inject` at `die` after the Death event (inside `impl$throwDestructEntityDeath` when not cancelled), or have `EntityPerformingDropsTransaction.generateEvent` return `Optional.empty()` when `!destroyingEntity.dead`. The first option keeps the drops as children and the parent-first order.
- Test idea: `DeathGameTests.harvestOncePerDeath`. Kill a cow with `/kill`, count `HarvestEntityEvent` over 25 ticks, and assert 1 (today 21). Add a variant that cancels `DestructEntityEvent.Death` and asserts zero `HarvestEntityEvent` (today 1 or more).

### EO-03: Transactions captured while `UnwindingPhaseContext` is active are silently dropped (`UnwindingState.unwind` is a TODO)

- Severity: medium / Confidence: verified (code path); the item-frame trigger is likely / Platforms: all / Fix scale: medium
- Events affected: Any event for a world change made during unwind outside a plugin listener: `SpawnEntityEvent` (and `DropItemEvent.*`), `ChangeBlockEvent.All/Post`, `ChangeInventoryEvent`. `SpawnEntityEvent.Pre` and `DropItemEvent.Pre` still fire for these changes, so a Pre is left without its post event.
- Context: While a phase unwinds, `PhaseTracker.completePhase` pushes `GeneralPhase.Post.UNWINDING` (`UnwindingPhaseContext.unwind`, `UnwindingPhaseContext.java:42-49`). All event posting and post-processing (`postProcessEvent`, `restore`, `TransactionType.createAndProcessPostEvents` → `IPhaseState.postBlockTransactionApplication`) runs with that context current. Plugin listeners get their own `GENERAL_LISTENER` phase (`SpongeEventManager.java:367-388`), but implementation code run during unwind logs into the Unwinding context's own transactor.
- History: Up to 2020-08 the Unwinding state processed its own captures depth first (block captures and `callSpawnEntity` of captured entities). c56eb19c63 ("Remove legacy BlockTransaction and MultiBlockCaptureSupplier", 2020-08-02) and e445c2b40a ("Nuke all legacy entity capture objects", 2020-08-23) deleted that and left `// TODO - figure out what goes here.` That TODO is the same on api-14 and api-21. Issue #2032 ("Failed to process all PhaseContext captured!", 1.12, moved) is the old symptom.
- Current behavior:
  - `UnwindingState.java:79-89`: `unwind` only prints "Failed to process all PhaseContext captured!" when the parent's transactor is non-empty. It checks the wrong transactor and never processes `context`'s own.
  - `PhaseTracker.completePhase:391-408`: for the Unwinding context, `UnwindingPhaseContext.unwind` returns null (`UnwindingState.requiresPost()` is false, `UnwindingState.java:58`), so only `UnwindingState.unwind` runs. `PhaseContext.close` → `reset()` (`PhaseContext.java:336`) then discards the captures.
  - Concrete trigger: `EntityTickPhaseState.postBlockTransactionApplication` (`phase/tick/EntityTickPhaseState.java:126-170`) runs from `BlockTransactionType.consumeEventsAndMarker` (`type/BlockTransactionType.java:88`) during unwind. On a BREAK it calls `ItemFrameAccessor.invoker$dropItem(entity, true)` (`:165`). That goes through `Entity.spawnAtLocation` → `EntityMixin.impl$throwDropItemConstructEvent` (which posts DropItemEvent.Pre and ConstructEntityEvent.Pre) → `ServerLevel.addFreshEntity` → `ServerLevelMixin_Tracker.tracker$throwPreEventAndRecord` (`:629-661`, which posts SpawnEntityEvent.Pre and calls `logEntitySpawn` into the Unwinding transactor). The frame item and the frame item-stack spawn with no `SpawnEntityEvent`, and an ERROR block is logged.
  - The trigger fires when a wither, ravager, ender dragon or door-breaking zombie breaks a block that has an item frame on it.
  - In stable-7 the same item-frame code existed (`EntityTickPhaseState.java:278` there), but the Unwinding state then threw the spawn event for it.
- Expected behavior: Whatever is logged while unwinding is processed when the Unwinding context closes, as a child batch of the unwinding phase's cause.
- Suggested fix:
  1. `UnwindingState.unwind` should run `TrackingUtil.processBlockCaptures(context)` on its own context. Add a depth guard (`PhasePrinter.checkMaxBlockProcessingDepth`) against unwind-in-unwind loops, and delete the wrong-transactor print.
  2. Separately, drop or rework the 1.12-era item-frame hack in `EntityTickPhaseState`. In 1.21, `HangingEntity.tick` checks `survives()` and pops the frame in its own tracked tick.
  3. Longer term, `createAndProcessPostEvents` and `postBlockTransactionApplication` should not mutate the world.
- Test idea: `UnwindGameTests.itemFrameDropOnEntityBreak`. Put an item frame holding an item on a stone block. Inside an `EntityTickContext` sourced from an armor stand, call `level.destroyBlock(stonePos, false)` and close the context. Assert that every `ItemEntity` that appears was listed in a `SpawnEntityEvent`. Today `SpawnEntityEvent.Pre` count is 2 and `SpawnEntityEvent` count is 0.

### EO-04: Cancelling `DetonateExplosiveEvent` for a creeper arrives after vanilla has already discarded it (and spawned its effect cloud)

- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `DetonateExplosiveEvent`, `ExplosionEvent.Pre`, and the side effects that follow in vanilla: the `AreaEffectCloud` spawn (`SpawnEntityEvent`) and `triggerOnDeathMobEffects`.
- Context: Protection plugins cancel `DetonateExplosiveEvent` to stop creepers in claims. The API contract is that the explosive doesn't detonate.
- History: In 1.12, `EntityCreeper.explode` ended with `setDead()`, which set `isDead`. stable-7's `postExplode` reset `isDead = false`, which un-removed the creeper. The api-8 port mapped `isDead` to `dead` (`CreeperMixin.java:160-164`). But since 1.13 removal is `discard()`, and `dead` is only the death flag, so the reset no longer saves anything. api-14+ added `shadow$unsetRemoved()` in 7a8612db5a (2024-08-27, "start fixing explosions"), which was never backported to api-12. Even that is suspect: `discard()` has already run `levelCallback.onRemove`, which drops the entity from its section and from tracking, so `unsetRemoved` probably leaves a ghost. That needs a runtime check. There is no cancel test in `src/gametest/.../entity/Creeper*.java`. I found no existing issue.
- Current behavior: Vanilla `Creeper.explodeCreeper` (1.21.1 bytecode): `dead = true; level.explode(...); spawnLingeringCloud(); triggerOnDeathMobEffects(KILLED); discard();`. Sponge only redirects the `explode` call (`CreeperMixin.java:144-157`). On cancel it sets a flag, and vanilla then runs `spawnLingeringCloud`/`triggerOnDeathMobEffects`/`discard`. `impl$postExplode` (`:159-164`) then only clears `dead`.

  TNT has the same shape. `PrimedTnt.tick` calls `discard()` before `explode()` (bytecode offsets 77 and 91). The cancel path `offer(Keys.IS_PRIMED, false)` (`PrimedTntMixin.java:138`) is a no-op, because `FusedExplosiveData.java:40-42` registers `IS_PRIMED` with a getter only. A cancelled TNT simply vanishes. That may be acceptable, but it is not a defuse.
- Expected behavior: A cancelled detonation leaves the creeper alive, in the world and un-ignited (or defused), with no cloud and no on-death effects.
- Suggested fix: Make the cancellation the decision point before any vanilla effect. Fire `DetonateExplosiveEvent` (and `ExplosionEvent.Pre`) from an `@Inject(method = "explodeCreeper", at = @At("HEAD"), cancellable = true)`. On cancel, `ci.cancel()` and reset the swell (`bridge$postDefuse` path). Then the redirect only builds the API explosion. For TNT, either inject before the `discard()` in `tick` or give `IS_PRIMED` a setter that re-adds or defuses.
- Test idea: `CreeperExplosions.cancelledDetonationKeepsCreeper`. Give the creeper a Poison effect, cancel `DetonateExplosiveEvent`, and `ignite()`. After 40 ticks, assert `!creeper.isRemoved()`, that the creeper is still in `level.getEntities`, and that there is no `AreaEffectCloud`. Today the creeper is removed and the cloud exists.

### EO-05: Natural `MoveEntityEvent` is thrown after the movement's side effects, so cancelling it can't prevent trampling, pressure plates or tripwires

- Severity: medium / Confidence: verified / Platforms: all / Fix scale: transactionalize
- Events affected: `MoveEntityEvent` (MovementTypes.NATURAL), and the `ChangeBlockEvent.All/Post`, `CollideBlockEvent` and `DamageEntityEvent` that the move caused.
- Context: Region and claim plugins cancel `MoveEntityEvent` to keep mobs out. The API presents the event as cancellable movement, so the move's consequences should go with it.
- History: This has been the design since stable-7: `TrackingUtil.tickEntity` called `callMoveEntityEvent` after `entity.onUpdate()` (stable-7 `TrackingUtil.java:167-169`). The api-8 port kept it (f66e8d8bc7, 7025916c4f). It is the same on api-14 and api-21.
- Current behavior: `TrackingUtil.tickEntity` (`TrackingUtil.java:102-127`) runs the whole tick (`:117`), including `Entity.move` → `checkInsideBlocks` (pressure plates, tripwire, berry bush, powder snow) and `checkFallDamage` → `FarmBlock.fallOn` (trample). Those block changes are logged into the same `EntityTickContext`. Only afterwards does it call `callNaturalMoveEntityEvent` (`:119`, `SpongeCommonEventFactory.java:399-421`), which on cancel just `moveTo(xOld, yOld, zOld)` (`:416`). The captured `ChangeBlock`s are siblings, not children, so they still fire and commit at unwind. Immediate events from the move (CollideBlockEvent, DamageEntityEvent) have already been posted.
- Expected behavior: Cancelling the move cancels what the move did, because cancellation flows down from the move to its effects.
- Suggested fix (transactionalize): Make the movement a parent transaction. Wrap `Entity.move` for non-player entities (a `WrapOperation` on the `move` call inside `tick`, or `WrapMethod` on `Entity.move`, gated by `ShouldFire.MOVE_ENTITY_EVENT`) in a `MoveEntityTransaction` logged with `logTransaction` plus `pushEffect`. Inside-block, fall and collision side effects then log as its children. Its `generateEvent` is the `MoveEntityEvent`, its `restore` moves back, and cancellation cascades to the trample and plate changes through `markCancelled`. If that is too heavy per tick, a cheaper but partial fix is to fire the natural move event as a pre-move event at `Entity.move` HEAD with the proposed destination.
- Test idea: `MovementGameTests.cancelledMoveDoesNotTrample`. Drop a zombie 2 blocks onto farmland while a listener cancels `MoveEntityEvent` for zombies. Assert the farmland is still farmland. Today it is dirt.

### EO-06: A leaked phase on top of the stack makes `completePhase` discard the enclosing phase's captures without unwinding them

- Severity: medium / Confidence: verified (code path); the triggers are likely / Platforms: all / Fix scale: medium
- Events affected: Every batched event of the phase being closed (`ChangeBlockEvent.*`, `SpawnEntityEvent`, `ChangeInventoryEvent`, and so on) whenever any phase above it on the stack was not closed.
- Context: Phases must unwind even when something above them misbehaves. Logging and rollback plugins otherwise lose whole ticks of changes.
- History: The mismatch branch in `completePhase` is api-8 era. Since 49fe76a0fb and 89982a0545 (2025-02), every plugin-API `pushCauseFrame()` pushes an implicit `PLUGIN` phase (`PhaseTracker.java:602-604`, `:870-872`). A plugin that forgets to close a frame, which is a common plugin bug, now leaks a phase. Several tracker phases are also opened and closed by separate injects with no try/finally:
  - WEATHER: `ServerLevelMixin_Tracker.java:196-223`
  - chunk post-process: `LevelChunkMixin_Tracker.java:166-186`
  - chunk full-load: `ChunkStatusTasksMixin_Tracker.java:50-98`

  Any of these leaks if an exception escapes between the two injects.
- Current behavior: In `PhaseTracker.completePhase:373-380`, when the top is not the context being closed, it prints, `stack.pop()`s the top (the leaked context, which is never unwound) and returns. Then `PhaseContext.close` (`PhaseContext.java:316-341`) carries on with `reset()`, which clears the closing context's transactor, and returns it to the pool while that context is still on the stack (`:339`). So:
  - the world changes in both contexts are kept and none of their events fire;
  - the pooled object can be handed out again while still on the stack;
  - `ensureEmpty` (`PhaseTracker.java:443-451`, from `MinecraftServerMixin_Tracker.java:64-77`) cleans up only at the end of the tick.
- Expected behavior: When closing context C, any contexts above C were opened within C. They should be completed (unwound) top-down, and then C completes normally, as `popCauseFrame` already does for corrupted frames (`PhaseTracker.java:609-640`).
- Suggested fix:
  1. In `completePhase`, if `context` is in the stack below the top, close each context above it (`peek().close()`, which unwinds it) until `context` is on top, then proceed. Only if `context` is not on the stack at all, print and return without `reset()`. Have `close()` check that the pop happened before releasing to the pool.
  2. Convert the inject-pair phases to `@WrapMethod`/`@WrapOperation` with try-with-resources, as `tickServer` and `tickChildren` already are.
- Test idea: `PhaseStackGameTests.leakedFrameDoesNotEatOuterEvents`. Inside a `PluginPhase.State.PLUGIN` context, set a block, then call `Sponge.server().causeStackManager().pushCauseFrame()` and never close it. Close the outer context. Assert `ChangeBlockEvent.All` fired for the block. Today it does not, and the stack has been printed.

### EO-07: Nested GROWING phase unwinds before the enclosing item use, so the bone-meal consumption event comes after the growth it caused

- Severity: low / Confidence: verified for dispensers (existing known-issue gametest), likely for players / Platforms: all / Fix scale: transactionalize
- Events affected: `ChangeBlockEvent.All/Post` (growth) before `ChangeInventoryEvent` (bone meal used up) from players (`PLAYER_INTERACT`) and dispensers (`DISPENSE`). The same shape applies to any nested phase that unwinds on its own (GROWING, EXPLOSION inside an entity tick, PLAYER_INTERACT inside a packet state).
- Context: Under the maintainer's rule, using the item is the parent and the growth is the child. Today the child is thrown and committed first, so cancelling the consumption (an inventory-protection or economy plugin) cannot flow down. The bone meal comes back and the crop stays grown.
- History: `TrackingUtil.growWithBonemeal` (`TrackingUtil.java:354-371`) opens its own `GrowablePhaseContext`. It was centralized for all platforms in 22bfd6833f on this branch. The dispenser case is acknowledged in `src/gametest/.../block/DispenserBehaviorGameTests.java:724-732` (`boneMealSlotChangeCancelled`, `required = false`, "Known issue").
- Current behavior: In `BoneMealItem.growCrop`, `performBonemeal` runs inside GROWING, which unwinds and throws the growth at `growWithBonemeal`'s close, and only then is `stack.shrink(1)` called. For players, `ServerPlayerGameModeMixin_Tracker.impl$afterItemInteractionNotCreative` (`:194-212`) logs the `PlayerInventoryTransaction` in `PLAYER_INTERACT` after `useOn` returns. That transactor is empty here, so the transaction is top-level and thrown at `PLAYER_INTERACT` close, after the growth. For dispensers the order is the same (gametest `boneMeal`, `:361-367`: All, Post, then inventory).
- Expected behavior: The consumption is the parent event and the growth its child: ChangeInventoryEvent, then ChangeBlockEvent.All. Cancelling the consumption cancels the growth. Cancelling the growth leaves the meal consumed, as `boneMealCancelled` already asserts.
- Suggested fix: Use the "inventory first" structure that `ServerGamePacketListenerImplMixin_Inventory.impl$onHandleUseItem` (`:133-145`) already uses. Log the `PlayerInventoryTransaction` (or the dispenser's slot transaction) with `logPlayerInventoryChangeWithEffect` before the use, and have `growWithBonemeal` not open a separately unwinding phase when the enclosing context tracks block events. Instead, run the growth under an `EffectTransactor` (or a `WrapperTransaction` that carries GROWING's cause and context, for example a `BlockEventBasedTransaction` frame mutator), so the growth's `ChangeBlock`s are children of the consumption. The general rule: a nested phase whose effects belong to an enclosing transaction should log into the enclosing transactor as an effect, not unwind on its own.
- Test idea: `GrowthGameTests.playerBoneMealConsumptionCancelled`. A mock player uses bone meal on wheat while a listener cancels `ChangeInventoryEvent`. Assert age 0 and the bone meal kept. Today the wheat is grown and the bone meal kept. The dispenser variant is the existing `boneMealSlotChangeCancelled`.

---

## Coverage

Examined (read end to end):
- PhaseTracker `switchToPhase`, `completePhase`, `ensureEmpty`, implicit frame phases, and `popCauseFrame`; `PhaseContext` (build, close, reset, pool); `UnwindingPhaseContext`/`UnwindingState` and their history back to 2019; `IPhaseState` defaults.
- `TransactionalCaptureSupplier` (`logTransaction`, `processTransactions`, `batchTransactions`, `generateEventForTransaction`); `GameTransaction`, `EventByTransaction`, `TransactionFlow`, `TransactionSink`; `BlockEventBasedTransaction`, `ChangeBlock`, `SpawnEntityTransaction`, `EntityPerformingDropsTransaction`; `BlockTransactionType` Post.
- `TrackingUtil` tick wrappers and `growWithBonemeal`; `SpongeEventManager` listener phases; `EventListenerPhaseState`.
- Pre/Post pairs:
  - ChangeBlockEvent.Pre call sites, compared with stable-7 and api-8
  - SpawnEntityEvent.Pre (`addEntity`) against unwind
  - DropItemEvent.Pre/ConstructEntityEvent.Pre (`spawnAtLocation`, player drop)
  - InteractBlockEvent.Primary Start/Finish against ChangeBlock
  - InteractBlockEvent.Secondary, InteractItemEvent.Secondary, UseItemStackEvent Start/Tick/Finish/Replace/Stop/Reset, ChangeInventoryEvent (`useItem`/`useItemOn`/`completeUsingItem`)
  - ExplosionEvent.Pre/Detonate against ChangeBlock (ServerLevelMixin `triggerExplosion`, ServerLevelMixin_Tracker `triggerInternalExplosion`, ExplosionMixin, PrimedTnt, Creeper)
  - DamageEntityEvent (`LivingEntityMixin_Attack_Impl`, including the cancel reset of `invulnerableTime`/`lastHurt`), DestructEntityEvent.Death (LivingEntity, Player, ServerPlayer), HarvestEntityEvent and drops
- Natural move and rotate events; inject-pair phases (weather, chunk load, post-process).

Not covered, or covered only lightly:
- Forge and Neo `SpongeEventBus` ordering against Sponge listeners.
- Container click, crafting and trade transaction ordering.
- Pistons (recently reworked in 1c22ba9406 and 17f5f96e56).
- `LevelTicksMixin_Tracker` scheduled-tick ordering detail, commands, world generation and feature phases, portals and teleports, projectile impact against damage, leaves decay and sapling growth, end dragon, chunk-load entity spawns, async chat.

## Adjacent observations

- (missing events) The liquid-flow `ChangeBlockEvent.Pre` from stable-7 (`BlockDynamicLiquidMixin:68,77`, `BlockStaticLiquidMixin:75`) and three `WorldServerMixin` Pre call sites (`:942,1454,1629`) were not carried into api-8 and later. Only fire, enderman, player-break, spawn-protection and block-event Pre remain.
- (missing events) Mob death drops spawn as a plain `SpawnEntityEvent` with type `DROPPED_ITEM`, never `DropItemEvent.Destruct` as in stable-7. `Destruct` is only created by `ExplosionState.java:106` and `BlockEventTickPhaseState.java:130`.
- (missing events) `UseItemStackEvent.Replace` (`LivingEntityMixin.java:423-458`) only fires when `finishUsingItem` returns a different stack. Most food returns the same, shrunk stack, so it gets no Replace.
- (migration) The `entity-event-creation` tracker flag (`PhaseContext.allowsEntityEvents`, set at `EntityTickContext.java:45` and elsewhere) is never read. `SpawnEntityEvent.Pre` (`ServerLevelMixin_Tracker.java:645-655`) fires regardless.
- (transactions) When several `ChangeBlock`s at one position merge into one `BlockTransaction`, only the first gets `eventTransaction` (`BlockEventBasedTransaction.java:96-99`), so invalidating it only `markCancelled`s the first. The later `ChangeBlock`'s side-effect children (for example drops) are not cascaded. Suspected possible duplication; it needs a runtime check.
- (transactions) Restoring cancelled transactions is deferred until after every event of the unwind has been posted and post-processed (`TransactionalCaptureSupplier.java:189-229`). Listeners of later, unrelated batches see the cancelled change still applied, and a later `postProcessEvent` custom at the same position can be overwritten by the restore.
- (transactions) In `useItemOn` the hand-inventory change is pushed as a child of whatever the tail transaction is (`ServerPlayerGameModeMixin_Tracker.java:150-162,199-211`, "TODO: API 14 composite event"). For example, with flint and steel on TNT, the PrimedTnt spawn is logged before, and as a sibling of, the TNT removal, so cancelling the ChangeBlockEvent restores the TNT while the primed TNT stays. Suspected.
- (cause) A delayed survival block break (`ServerPlayerGameMode.tick` → `destroyBlock`, `ServerPlayerGameModeMixin.java:102-110`) runs in the player tick phase, not `PLAYER_INTERACT`.
- (cause) `handleSignUpdate`'s inner `UPDATE_SIGN` phase wraps only `filterTextPacket` (`ServerGamePacketListenerImplMixin.java:488-496`). With text filtering on, `ChangeSignEvent` and the sign update run later in a delayed task.
- (api semantics) Mob drops fire `DropItemEvent.Pre` once per stack with a singleton `originalDroppedItems` (`EntityMixin.java:841-860`), not one Pre per drop batch.
