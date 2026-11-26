# Migration debt audit: TODOs, disabled code and lost hooks in event code

Lens: TODOs, FIXMEs, commented-out code, disabled or unregistered mixins, stubs and empty hooks that Minecraft/API updates left in the event, tracker, cause, inventory-event and block/entity mixin code.
Base: `audit/events-migration-todos` at `99127b534d` (tip of `fix/dispenser-drop-item-event`, MC 1.21.1, SpongeAPI 12 at `fb073c867`).
Method: `git grep` over `src/`, `vanilla/`, `forge/`, `neoforge/`; `git blame`/`git log -S` back to the update that introduced each item; comparison with `origin/stable-7`, `origin/api-8`..`api-11` and `origin/api-14`..`api-21`; vanilla call sites checked with `javap` against `joined-1.21.1.jar`. I also diffed mixin configs against the mixin classes on disk, and checked that every injector target in the `defaultRequire: 0` inventory config exists in 1.21.1. Paths are relative to the worktree root. Nothing was run, so runtime behaviour is inferred from the code.

Findings are ordered by severity. The full TODO inventory with a disposition for each item is in the table at the end.

---

### MT-01: A player's teleport events stop firing after one cross-dimension teleport
- Severity: high / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `MoveEntityEvent` (including `MovementTypes.ENDER_PEARL`), `RotateEntityEvent`, `ChangeEntityWorldEvent.Pre`, `ChangeEntityWorldEvent.Reposition`, `ChangeEntityWorldEvent.Post`
- **Context:** Claim and region plugins cancel `MoveEntityEvent` to stop players pearling or teleporting into protected land, and to deny entry to worlds. Logging and anti-cheat plugins record these events. Hub, spawn and warp plugins move players across worlds all the time.
- **History:** The 1.21 portal rewrite, `7d4857452b` ("portals & dimension changing", 2024-05-30), sends every player teleport through `ServerPlayerMixin#bridge$changeDimension`. It guards against firing the events twice with `EntityMixin#impl$moveEventsFired`. The same commit added `this.impl$moveEventsFired = true;` to `bridge$fireRepositionEvent`. The only place that resets the flag is the portal redirect. The TODOs left in that area (`ServerPlayerMixin.java:446, 478, 503, 509-510, 514, 545, 575, 596`) show the port was never finished. api-14 fixed this in `ef75430f38` ("Refactor teleport events implementation … Fix ChangeEntityWorldEvents firing once and then never again"). That commit is on api-14..api-21 and was never backported to api-12. On api-11 (`EntityMixin#bridge$changeDimension`) the events fired on every teleport.
- **Current behavior:**
  - `src/mixins/java/org/spongepowered/common/mixin/core/world/entity/EntityMixin.java:545`: `bridge$fireRepositionEvent` sets `impl$moveEventsFired = true` and nothing resets it.
  - The flag is reset only at `EntityMixin.java:477-480`, in the `finally` of the `handlePortal` redirect.
  - The flag is set by `ServerPlayerMixin.java:569` (any non-portal cross-dimension teleport: vanilla `/tp` and `/execute in … tp` through `TeleportCommandMixin.java:125`, `teleportTo` at `ServerPlayerMixin.java:429`) and by `EntityMixin.java:249` (API `setLocation` to another world).
  - Every later teleport of that `ServerPlayer` instance reaches `ServerPlayerMixin.java:537` (`if (!this.impl$moveEventsFired)`) and skips Pre, Reposition, Move and Rotate. That covers ender pearls (`ThrownEnderpearlMixin.java:52-62` calls `changeDimension`, which is overwritten at `ServerPlayerMixin.java:958`), cross-dimension `/tp` and `teleportTo`. It lasts until the player uses a portal, dies or relogs.
  - API cross-world `setLocation` on a player also fires `ChangeEntityWorldEvent.Post` twice: once at `ServerPlayerMixin.java:516` and again at `EntityMixin.java:265`.
  - Post at `ServerPlayerMixin.java:514` ("TODO cause/context like in impl$fireDimensionTransitionEvents") is fired under whatever cause is current. The player is not pushed and there is no `MOVEMENT_TYPE` context, unlike Pre and Reposition (`ServerPlayerMixin.java:540-548`).
- **Expected behavior:** Every teleport fires its Move/Rotate or ChangeEntityWorld events once, and Post fires exactly once with the same cause frame as Pre.
- **Suggested fix:** Small fix: make the flag scoped. Set it in a try/finally around the caller (`bridge$setLocation` and the portal redirect), not inside `bridge$fireRepositionEvent`. Then remove the duplicate Post by letting `bridge$setLocation` skip its own Post when `impl$setLocation` routed through `bridge$changeDimension`. Fire Post inside the same pushed frame as Pre. Right fix: backport the structure of `ef75430f38`. That means `@ModifyVariable` on the vanilla teleport entry points plus `impl$fireTeleportCrossDimensionBefore/After`, adapted to 1.21.1's `changeDimension(DimensionTransition)` and `teleportTo(ServerLevel,…)`, with no shared mutable latch.
- **Test idea:** Make a mock server player in the overworld. Call `((ServerPlayer) player).setLocation(ServerLocation.of(nether, …))`. Then call `player.changeDimension(new DimensionTransition(overworld, pos, Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING))`, as an ender pearl does. Assert that a `MoveEntityEvent` or `ChangeEntityWorldEvent.Pre` fired for the second call and that the first call produced exactly one `ChangeEntityWorldEvent.Post`. Today the second call fires nothing and Post fires twice.

### MT-02: Falling-block capture disabled since the 1.17 port; a cancelled sand removal duplicates the block
- Severity: high / Confidence: likely / Platforms: all / Fix scale: medium
- Events affected: `ChangeBlockEvent.All` (break of the falling block), `SpawnEntityEvent` (the `FallingBlockEntity`)
- **Context:** Region plugins with "no physics" or "no falling blocks" flags, and protection plugins, cancel the block change when sand, gravel, concrete powder or anvils start to fall. Cancelling it has to mean the block never falls. Otherwise the block is restored and a falling copy lands as well.
- **History:** In 1.16 the falling entity removed its source block in `FallingBlockEntity#tick`. `FallingBlockEntityMixin_Tracker#tracker$handleBlockCapture` (api-8, active `@Inject` at `removeBlock`) processed that capture and discarded the entity when the change was cancelled. That was the fix for the 1.11/1.12 sand dupe, issue #1251 ("Duplicate Block ChangeBlockEvent cancelled"). 1.17 moved the removal into the static `FallingBlockEntity.fall(Level, BlockPos, BlockState)` (`setBlock` then `addFreshEntity`, checked with `javap`). The injector was first turned into `throw "fix me"` (`b187996986`), then commented out with `// TODO @gabizou` (`fe2ff9dd86`, 2022-05-01). Nothing has replaced it on any branch up to api-21.
- **Current behavior:** `src/mixins/java/org/spongepowered/common/mixin/tracker/world/entity/item/FallingBlockEntityMixin_Tracker.java:77-84` is commented out and the handler below it is dead. No Sponge mixin targets `FallingBlockEntity.fall` (`git grep` finds none). During the scheduled tick (BlockTick phase), `fall` logs a `ChangeBlock` (sand to air) and then a top-level `SpawnEntityTransaction`, because no effect is pushed once `setBlock` returns. `ServerLevelMixin_Tracker.java:625-663` adds the entity right away and only records the spawn. When `ChangeBlockEvent.All` is cancelled, `TransactionalCaptureSupplier.java:192-198` calls `cancelIfCauseCancelled()` on later batches. `SpawnEntityTransaction` does not override it (`GameTransaction.java:155` returns false), so `SpawnEntityEvent` fires and the entity survives. The sand is restored with forced-restore flags and the falling copy lands as a second block. The next neighbour update repeats this.
- **Expected behavior:** Cancelling the removal means the block never fell. The spawn of the `FallingBlockEntity` depends on the removal and must be cancelled with it. Cancellation flows down to what followed. The parent is not rolled back.
- **Suggested fix:** Make the spawn depend on the change that caused it, the same way `17f5f96e56` did for neighbour notifications. In a `@WrapMethod`/`@WrapOperation` on `FallingBlockEntity.fall`, take `transactor.latestChange(world, pos)` right after the `setBlock`. Pass it to `logEntitySpawn` (a new `SpawnEntityTransaction` field `cause`). Override `cancelIfCauseCancelled()` in `SpawnEntityTransaction` to cancel when that cause is cancelled, as `NeighborNotification.java:179-186` does. Then delete the commented-out block in `FallingBlockEntityMixin_Tracker`.
- **Test idea:** In a structure with air below `(1,1,1)`, register a listener that cancels `ChangeBlockEvent.All` when a transaction's original state is sand at that position. Then `helper.setBlock((1,2,1), Blocks.SAND)`. After 40 ticks assert: sand is still at `(1,2,1)`, there is no sand at `(1,1,1)`, and there is no `EntityType.FALLING_BLOCK` in the test bounds. Today both sand blocks end up in the world.

### MT-03: `Keys.HEALTH = 0` no longer kills; the "ignored" damage source has been `null` since the 1.19.4 port
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `DestructEntityEvent.Death`, `DamageEntityEvent`, `HarvestEntityEvent`/`DropItemEvent.Destruct` (none of them fire)
- **Context:** Plugins kill entities and players with `offer(Keys.HEALTH, 0.0)`, for example `/kill` replacements, minigames and NPC removal. Death-message, economy-on-death and logging plugins rely on the resulting `DestructEntityEvent.Death`. The comment at the call site says so ("Cause DestructEntityEvent to fire first").
- **History:** On api-8..1.19.3, `SpongeDamageSources.IGNORED` was built through `DamageSourceAccessor` (bypass invulnerability, armor and magic). 1.19.4 made damage sources registry-backed (`DamageType`). `eae212852c` ("fix damage", 2023-03-05) and `a92e74cc92` ("TODO handle IGNORED damage source") replaced it with `IGNORED = null`. The code is still the same on api-21: `LivingData` and `EnderCrystalData` call `hurtServer(sl, null, …)`.
- **Current behavior:**
  - `src/main/java/org/spongepowered/common/event/cause/entity/damage/SpongeDamageSources.java:37-41` sets `IGNORED = null`.
  - `src/main/java/org/spongepowered/common/data/provider/entity/LivingData.java:169` calls `h.hurt(null, Float.MAX_VALUE)` and then `setHealth(0)`.
  - For entities whose `hurt` is `LivingEntity#hurt`, `LivingEntityMixin_Attack_Impl.java:87-99` logs "Null DamageSource" and returns false. `die()` is never called, so `LivingEntityMixin.java:145-160` (the `DestructEntityEvent.Death` hook), the loot and the death message never run. The entity just wastes away in `tickDeath`.
  - `ServerPlayer#hurt`, `EnderMan#hurt` and other overrides call `isInvulnerableTo(source)` first. `Entity#isInvulnerableTo` dereferences the source (`source.is(DamageTypeTags.IS_FIRE)`, offset 31-35 in `javap`), so offering 0 health to a player throws a NullPointerException.
  - `EnderCrystalData.java:53` hits the same NPE through `EndCrystal#hurt` → `isInvulnerableTo`.
  - `DamageEventUtil.java:338` still compares against `IGNORED`, so every null-source event is also treated as "ours".
- **Expected behavior:** Setting health to 0 kills the entity through `die()` with a recognisable Sponge source, and `DestructEntityEvent.Death` fires.
- **Suggested fix:** Register a Sponge damage type (`sponge:ignored`, with the `bypasses_invulnerability`, `bypasses_armor`, `bypasses_effects` and `bypasses_resistance` tags) through the data-pack registry Sponge already feeds. Build `IGNORED` lazily from `level.damageSources().source(key)`. A smaller interim fix: make `IGNORED` a fresh `DamageSource` wrapping `damageSources().genericKill()`, and in `LivingData` call `h.kill()`-style logic (`hurt(genericKill)`), which already bypasses invulnerability. Keep the identity check in `DamageEventUtil` working against that instance.
- **Test idea:** Spawn a cow and a mock server player. `offer(Keys.HEALTH, 0.0)` on each. Assert `DestructEntityEvent.Death` fired for both and no exception was thrown. Today the cow fires no event and the player throws an NPE.

### MT-04: TNT blocks never fire `PrimeExplosiveEvent.Pre`; `TntBlockMixin` was never re-registered after the 1.16 config reset
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `PrimeExplosiveEvent.Pre` (missing for TNT blocks), `PrimeExplosiveEvent.Post` (fires without the igniter)
- **Context:** Anti-grief plugins cancel `PrimeExplosiveEvent.Pre` to stop TNT being lit (flint and steel, redstone, fire arrows, chain reactions). Logging plugins want the igniter in the cause.
- **History:** `f9255bd736` ("Shift all the mixin configs to invalid", 2020-07-03, 1.14→1.16 rewrite) moved every mixin config aside "to add mixins back a bit at a time". `block.TNTBlockMixin` was never added back, and `9895c22087` (2021-04-27) deleted the old config. The class was ported and renamed but stayed unregistered on api-8..api-12. api-14 registered it in `dac0c11384` (24w39a) and moved `use` to `useItemOn`. stable-7's `BlockTNTMixin` had the same logic.
- **Current behavior:** `src/mixins/java/org/spongepowered/common/mixin/core/world/level/block/TntBlockMixin.java` is not listed in `src/mixins/resources/mixins.sponge.core.json`. The only other `PrimeExplosiveEvent` sources are creepers, TNT minecarts and fireworks (`git grep bridge$shouldPrime`). `PrimedTntMixin.java:145-155` still fires Post on the first tick, but `impl$detonator` is only set by the dead `TntBlockMixin.java:69`, so Post never carries the igniter. The class would not apply as written: `TntBlockMixin.java:113` redirects `use`, which 1.20.5 replaced with `useItemOn` (checked with `javap`). Also, the `primeCancelled` field (`:54`) is never set to true, here, on stable-7 or on api-21, because the handler that would set it, `impl$ThrowPrimeAndMaybeCancel` (`:67`), is static. So even once the mixin is registered, cancelling Pre still removes the TNT block and destroys it.
- **Expected behavior:** Lighting a TNT block fires Pre with the igniter in context. Cancelling it leaves the block in place and spawns no `PrimedTnt`. Post names the igniter.
- **Suggested fix:** Register `world.level.block.TntBlockMixin` and retarget `use` to `useItemOn` (as `dac0c11384` does). Replace `primeCancelled` with a static (server-thread) flag set by the static handler when it cancels, and consumed by the `removeBlock`/`setBlock` redirects. Prefer `PrimedTnt#getOwner()` over the side field for the detonator. Add the `playerWillDestroy` (unstable TNT) path. Forward the registration and the cancel fix to api-14+, which still has the never-set flag.
- **Test idea:** Place TNT with a redstone block beside the power position, and register a listener that cancels `PrimeExplosiveEvent.Pre`. Power it and assert: Pre fired once, the TNT block is still there, and there is no `EntityType.TNT`. Today no Pre fires and the TNT primes.

### MT-05: Redirected vanilla explosions lose drop decay, kill credit and the used-portal damage calculator (1.19.3 port)
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `ExplosionEvent.Detonate`/`ExplosionEvent.Pre` (what they describe and what results), `DamageEntityEvent` and `DestructEntityEvent.Death` (attacker lost)
- **Context:** Vanilla 1.19.3 added `Explosion.BlockInteraction.DESTROY_WITH_DECAY`, driven by the `blockExplosionDropDecay`, `mobExplosionDropDecay` and `tntExplosionDropDecay` game rules (defaults true, true, false). 1.20.5 started passing the attacker into end-crystal and TNT-minecart explosions. Economies and farms depend on drop rates, and kill credit decides XP, player-kill loot, stats and advancements.
- **History:** The 1.19.3 bumps (`40e970001f`, `151125f157` "fixing", 2022-11-26, and `1ec456edf5`) left `// TODO ExplosionDamageCalculator & fire`, `// TODO fire?` and `// TODO smoking value correct?`. `SpongeExplosionBuilder#build` only knows `DESTROY` or `KEEP` and passes a `null` damage source and calculator. api-13 fixed this in `fe46fbf68b` ("fixing explosions", 2024-08-27) with API `ExplosionBlockInteraction` and by wrapping vanilla `explode`. That commit is on api-13..api-21, not api-12.
- **Current behavior:**
  - `src/main/java/org/spongepowered/common/world/SpongeExplosionBuilder.java:158-160` builds `new Explosion(level, source, null, null, …, shouldBreakBlocks ? DESTROY : KEEP, …)`.
  - The creeper (`CreeperMixin.java:144-157`), primed TNT (`PrimedTntMixin.java:116-139`), TNT minecart (`MinecartTNTMixin.java:143-165`, TODO at `:153`) and end crystal (`EndCrystalMixin.java:69-81`, TODOs at `:78-79`) redirects throw away vanilla's `ExplosionInteraction`, `DamageSource` and `ExplosionDamageCalculator`.
  - Results: creeper and end-crystal explosions drop every block instead of decaying (vanilla `Level#explode` uses `getDestroyType(RULE_*_EXPLOSION_DROP_DECAY)`, and `BlockBehaviour#onExplosionHit` only adds `EXPLOSION_RADIUS` for `DESTROY_WITH_DECAY`).
  - `EndCrystal#hurt` passes `damageSources().explosion(this, source.getEntity())` and `MinecartTNT#explode` passes its own source (both checked with `javap`), but Sponge drops both, so the player loses kill credit.
  - `PrimedTnt` uses `USED_PORTAL_DAMAGE_CALCULATOR` after the TNT has been through a portal, and Sponge ignores it.
- **Expected behavior:** Sponge-routed explosions behave as vanilla unless a plugin changed them, and event listeners see the true interaction and source.
- **Suggested fix:** Keep the API 12 surface. In each redirect, compute vanilla's interaction (`level.getDestroyType` logic, through an accessor or by mirroring the three game rules) and pass it with the vanilla `DamageSource` and `ExplosionDamageCalculator` to the builder, through new internal setters on `SpongeExplosionBuilder` or `ExplosionBridge`. `build()` then uses them, defaulting to `DESTROY` only for plugin-built explosions. Fix `EndCrystalMixin`'s smoke flag (`modeIn.compareTo(TNT) <= 0` is not vanilla's rule). Long term: follow `fe46fbf68b` and wrap vanilla `explode` instead of rebuilding the explosion.
- **Test idea:** Listen for `ExplosionEvent.Detonate` from a creeper (`mobExplosionDropDecay=true`) and assert `((net.minecraft.world.level.Explosion) event.explosion()).getBlockInteraction() == DESTROY_WITH_DECAY`. Separately, have a mock player hit an end crystal next to a zombie, and assert the zombie's `DamageEntityEvent` source `getEntity()` is the player. Both fail today.

### MT-06: Tracker block snapshots discard block-entity NBT (1.18 port); restoring one wipes the container
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `TickBlockEvent.Scheduled`/`Random` (`block()`), `EventContextKeys.BLOCK_HIT` for packet interactions, dispenser and dropper source snapshots in the cause of every dispense event (`DropItemEvent.Dispense`/`Pre`, `SpawnEntityEvent`, `ChangeBlockEvent.All`)
- **Context:** Logging and rollback plugins store these snapshots and call `restore()`. Protection plugins resync clicked blocks from `BLOCK_HIT`.
- **History:** Before 1.18 the code was `tileEntity.save(nbt)`, which wrote into `nbt`. `e63455329a` ("Update scheduled tick handling for 1.18", 2021-11-30) changed it to `tileEntity.saveWithFullMetadata()`, which returns a fresh tag (checked with `javap`), and discarded the result. `3466628d03` (2024-03-02, "fix nbt saving") only added the registry argument. The original `// TODO - custom data.` (2020) is still there. Same code on api-14 and api-21.
- **Current behavior:** `src/mixins/java/org/spongepowered/common/mixin/tracker/server/level/ServerLevelMixin_Tracker.java:524-529` runs `final CompoundTag nbt = new CompoundTag(); … tileEntity.saveWithFullMetadata(…); builder.addUnsafeCompound(nbt);`, which adds an empty compound. Callers:
  - `TrackingUtil.java:177, 211, 248, 287` (tick events)
  - `InteractionPacketState.java:93` (`BLOCK_HIT`)
  - `DispenserBlockMixin_Tracker.java:62` and `DropperBlockMixin_Tracker.java:50` (dispense source)

  `SpongeBlockSnapshot.java:198-202` restores with `te.loadWithComponents(emptyTag)`. `ChestBlockEntity#loadAdditional` replaces `items` with a fresh list before loading (checked with `javap`), so `restore()` empties the container. `createArchetype()` (`:263-280`) gets an empty `id`. Every scheduled tick of a block entity block (comparators, for example) also serializes the block entity for nothing. Transaction snapshots are not affected: they use `TrackingUtil#addTileEntityToBuilder` (`TrackingUtil.java:444-453`), which keeps the returned tag.
- **Expected behavior:** Every Sponge block snapshot of a block entity carries its full NBT.
- **Suggested fix:** Replace `ServerLevelMixin_Tracker.java:524-532` with `TrackingUtil.addTileEntityToBuilder(tileEntity, builder);`. Remove both "custom data" TODOs: Sponge data is merged into `saveMetadata` by `BlockEntityMixin.java:85-90`, so it is already captured. Forward-merge the fix to api-14..21.
- **Test idea:** Load a dispenser with a diamond and a stack of dirt. In `DropItemEvent.Pre`, take `event.cause().first(BlockSnapshot.class)` and assert `((SpongeBlockSnapshot) snap).getCompound()` contains `Items`. Today the compound is empty.

### MT-07: The unwinding phase never processes what it captured ("TODO - figure out what goes here")
- Severity: medium / Confidence: likely / Platforms: all / Fix scale: medium
- Events affected: `SpawnEntityEvent`, `HarvestEntityEvent`, `DropItemEvent.Destruct`, `ChangeBlockEvent.All`, `ChangeInventoryEvent` for anything that happens while a phase's events are being posted (side effects of event listeners)
- **Context:** Plugins react inside listeners: they spawn rewards with `world.spawnEntity`, kill or drop entities, and change inventories. Other plugins (mob limits, loggers, drop protection) expect those effects to raise their own events.
- **History:** stable-7's `UnwindingState#unwind` processed the block, entity and item captures made during unwinding (`TrackingUtil.processBlockCaptures` on the post context, then `postProcessSpawns`/`callSpawnEntity`). The new tracker (`b522257732`, 2020-12; `627e32d5f3`, 2021-08) replaced that body with a check and a printout.
- **Current behavior:**
  - `src/main/java/org/spongepowered/common/event/tracking/UnwindingState.java:77-89` checks `unwindingContext.getTransactor()`, which is the original context's transactor and has already been processed. It never looks at the `UnwindingPhaseContext`'s own transactor.
  - `UnwindingPhaseContext` allows bulk captures (`PhaseContext.java:83-84` defaults), and `PhaseTracker.java:391-401` only calls `unwind` when `hasCaptures()`.
  - So any transaction logged while listeners run is silently dropped, and `notAllCapturesProcessed()` (`PhaseContext.java:191-194`) always returns false.
  - For example, the API's `spawnEntity` goes straight to `addFreshEntity` (`LevelAccessorMixin_API.java:160-162`). The entity is added and `SpawnEntityEvent.Pre` fires, but the recorded `SpawnEntityTransaction` never becomes a `SpawnEntityEvent`. API `setBlock` is not affected: it switches to `BLOCK_WORKER` (`LevelAccessorMixin_API.java:175`).
  - `TransactionSink.java:321-323` also drops player-inventory slot changes during unwinding on purpose.
- **Expected behavior:** Captures made during unwinding are processed under the unwinding cause (plugin listener → event), as on stable-7. Or the unwinding context refuses captures, so effects pass through uncaptured. Either way, nothing should be recorded and then thrown away.
- **Suggested fix:** In `UnwindingState#unwind`, process the context's own transactor with `TrackingUtil.processBlockCaptures(context)`, which is the same call `PacketState#unwind` uses. Push the unwinding context's source and the original state's frame modifier. Remove the misleading printout. Add a recursion guard: unwinding of the unwinding context is already prevented by `requiresPost() == false`.
- **Test idea:** In a `ChangeBlockEvent.All` listener for a scheduled-tick change (for example a dispenser test), call `world.spawnEntity(item)`. Assert that a `SpawnEntityEvent` (not just `.Pre`) is later posted containing that item. Today only `.Pre` arrives.

### MT-08: Non-player portal travel has no `ChangeEntityWorldEvent.Post`; End gateways fire `Pre` for same-world teleports (1.21 port)
- Severity: medium / Confidence: verified / Platforms: all / Fix scale: medium
- Events affected: `ChangeEntityWorldEvent.Post` (missing for non-players), `ChangeEntityWorldEvent.Pre` (spurious for same-world gateways)
- **Context:** Entity-count limiters, stacking plugins and item-through-portal dupe guards track entities that change world.
- **History:** On api-11, `EntityMixin#bridge$changeDimension(ServerLevel, PortalLogic)` fired Pre, Reposition and Post for every entity. `7d4857452b` (1.21) rewrote it and left `// TODO context/events for non-players`, `// TODO impl$fireMoveEvent when not changing dimensions (e.g. EndGateways)`, `// TODO frame.addContext(EventContextKeys.PORTAL, transition)` and `// TODO 2-dim portal?`. `ef75430f38` on api-14 ("Implement the event for all entities") fixed it there.
- **Current behavior:** `src/mixins/java/org/spongepowered/common/mixin/core/world/entity/EntityMixin.java:491-537` (reached through the overwrite at `:421`) moves the entity, or recreates it in the new level, and fires no event. For portals, `PortalProcessorMixin.java:76-152` fires `InvokePortalEvent.Prepare`, `ChangeEntityWorldEvent.Pre` (`:118`) and `InvokePortalEvent.Execute`. Execute extends `Reposition`, so Reposition is covered, but nothing fires Post for non-players. `:118` calls `callChangeEntityWorldEventPre` even when `transition.newLevel()` is the current level (End gateways), so Pre fires with `originalWorld == destinationWorld`.
- **Expected behavior:** Post after every cross-world move of any entity. No `ChangeEntityWorldEvent.Pre` for same-world gateway hops (Execute already covers them as a move).
- **Suggested fix:** In `EntityMixin#bridge$changeDimension`, fire Post for the recreated entity when `oldLevel != newLevel`, inside the cause frame the portal redirect pushed (`:463-482`). Guard `PortalProcessorMixin.java:118` with `transition.newLevel() != entity.level()`. Better: fold this into the MT-01 backport of `ef75430f38`.
- **Test idea:** Put an item entity in a nether portal (or call `changeDimension` with a nether transition from inside a pushed `PORTAL` movement frame) and assert one `ChangeEntityWorldEvent.Post` for it. Today there are none.

### MT-09: A cancelled container close reopens the screen with the wrong or a null title ("TODO get name from last open")
- Severity: low / Confidence: likely / Platforms: all / Fix scale: small
- Events affected: `InteractContainerEvent.Close` (the cancel path)
- **Context:** Menu and GUI plugins cancel Close so the player cannot dismiss a screen.
- **History:** `491e5c4f5b` (aromaa, 2025-01-13, "Fix Open & Close inventory events") turned Open and Close into pre-events in `ServerPlayerMixin_Inventory`. It left the transactional `generateEvent` short-circuited with `// TODO: API-14 post events?` / `if (true) return Optional.empty();` (`OpenMenuTransaction.java:77-80`, `CloseMenuTransaction.java:87-90`). api-14 resolved that through the API (`9dd097b7c7` splits Close into Pre/Post, `98f14b4883` removes the dead logic). The reopen code still guesses the title from the container in slot 0.
- **Current behavior:** `src/mixins/java/org/spongepowered/common/mixin/inventory/event/server/level/ServerPlayerMixin_Inventory.java:275-284` (and dead copy `CloseMenuTransaction.java:160-185`) uses `slot0.container instanceof MenuProvider ? getDisplayName() : null`. That container is not a `MenuProvider` for a crafting table's result slot, a double chest (`CompoundContainer`), an ender chest, a merchant, an anvil, a beacon or a horse. The packet is then built with a null title. The packet's `ComponentSerialization.TRUSTED_STREAM_CODEC` cannot encode null, so the player is likely disconnected with an encoder error. For a chest opened through a plugin `SimpleMenuProvider`, the reopened title is the wrong one. The last opened provider is already stored in `inventory$menuProvider` (`ServerPlayerMixin_Inventory.java:95, 194`, `ServerPlayerMixin_Shared_Inventory.java:80`), and it is not cleared on a cancelled close.
- **Expected behavior:** The screen reopens with the title it was opened with.
- **Suggested fix:** Use `inventory$menuProvider` (`MenuProvider#getDisplayName()`, or `AbstractHorse#getDisplayName()` for the horse path), falling back to `Component.empty()`, never null. Delete the unreachable `generateEvent`, `restore`, `reopen` and post-processing code in `CloseMenuTransaction`/`OpenMenuTransaction` on api-12, as api-14 did.
- **Test idea:** Open an ender chest for a mock player, cancel `InteractContainerEvent.Close`, and run the close inside the packet phase (client source). Capture the outgoing `ClientboundOpenScreenPacket` with a gametest mixin on the mock connection's `send`, and assert its title is non-null and equals "Ender Chest".

### MT-10: `ChangeSignEvent` fires for signs the player cannot edit (1.20 sign port)
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `ChangeSignEvent`
- **Context:** Loggers record sign edits, and moderation plugins filter sign text. Any client can send `ServerboundSignUpdatePacket` for any loaded sign.
- **History:** `d27dd58344` (2023-05-23, "start work on ChangeSignEvent") mirrored 1.20's `SignBlockEntity#updateSignText` but fires the event before the waxed and allowed-editor check. It left `// TODO maybe not ignore this?`, `// TODO text filtering?` and `// TODO is this still needed?`.
- **Current behavior:** `src/mixins/java/org/spongepowered/common/mixin/core/server/network/ServerGamePacketListenerImplMixin.java:497-523` posts `ChangeSignEvent`. The editability check only happens later, in `impl$updateSignText` (`:528-546`), and when it fails the change is dropped silently. The raw/filtered text split is also lost: `line.filtered()` is always used.
- **Expected behavior:** No event for a waxed sign or a non-editor. The filtered text is applied only when the player has text filtering enabled.
- **Suggested fix:** Run the `isWaxed`/`getPlayerWhoMayEdit` check before building the event. Pass vanilla's `FilteredText` through to `setMessage(i, raw, filtered)`.
- **Test idea:** Place a sign, wax it, and send `handleSignUpdate` from a mock player. Assert no `ChangeSignEvent`. One fires today.

### MT-11: Note blocks with a mob head above fire no `PlaySoundEvent.NoteBlock` ("TODO byStateAbove", 1.19.3)
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: `PlaySoundEvent.NoteBlock`
- **History:** 1.19.3 made the instrument a block-state property and added mob-head instruments that play above the note block. `c82bca0792` (1.19.3-pre3) and `40e970001f` kept the old "block above must be air" rule and the old "instrument from the block below" rule, and added `// TODO byStateAbove` and `// TODO mixin earlier to cancel tuning particles`. The same commit introduced the selector typo `"trigge    rEvent"`, which works only because Mixin strips whitespace.
- **Current behavior:** `src/mixins/java/org/spongepowered/common/mixin/core/world/level/block/NoteBlockMixin.java:53-85` returns early when the block above is not air, so a head instrument never fires the event, and it reads the instrument from the block below instead of `state.getValue(INSTRUMENT)`.
- **Suggested fix:** Map `state.getValue(NoteBlock.INSTRUMENT)` to `InstrumentType` and drop the air check (vanilla `playNote` already gates it). Fix the selector string.
- **Test idea:** Put a note block with a zombie head on top, trigger it with `level.blockEvent(pos, Blocks.NOTE_BLOCK, 0, 0)`, and assert `PlaySoundEvent.NoteBlock` fired with the zombie instrument.

### MT-12: Other core mixins never re-registered after the 1.16 config reset, and inventory injectors that can silently not apply
- Severity: low / Confidence: verified / Platforms: all / Fix scale: small
- Events affected: owner/notifier association for hopper pickups (affects later `ChangeBlockEvent` context), `Keys.CAN_GRIEF` for snow golems, the ender dragon and villager farming. Not events: raid waves, beacon custom effects, `MerchantOffer#equals`.
- **History:** Same cause as MT-04: these were never added back after `f9255bd736`. A diff of every mixin config against the mixin classes on disk finds 10 unregistered `core` mixins on api-12. api-14 (`dac0c11384`) re-registered `TntBlockMixin`, `BeaconBlockEntityMixin` and `SnowGolemMixin` (now `SnowGolemMixin_Vanilla/_Neo`). The rest are still unregistered on api-21.
- **Current behavior** (all under `src/mixins/java/org/spongepowered/common/mixin/core/`):
  - `world/level/block/entity/HopperBlockEntityMixin.java:43`: hopper pickup should mark the hopper as notified by the item's creator. Dead.
  - `world/entity/animal/SnowGolemMixin.java:39`, `world/entity/boss/enderdragon/EnderDragonMixin.java` (targets 1.19 `Material.FIRE`, which no longer exists), `world/entity/ai/behavior/HarvestFarmlandMixin.java` (handler arguments in the wrong order): `CAN_GRIEF=false` is ignored for these mobs.
  - `world/entity/raid/RaidMixin.java:44`: `RaidMixin_API.java:78,83` and `AbstractRaiderData.java:52` cast `Raid` to `RaidBridge`, which throws `ClassCastException` because the mixin is not applied.
  - `world/level/block/entity/BeaconBlockEntityMixin.java` (target `filterEffect(MobEffect)` gone), `village/MerchantOfferMixin.java`, `world/level/block/entity/DispenserBlockEntityMixin.java` (empty) and `world/level/block/entity/SpawnerBlockEntityMixin.java` (obsolete: `TileEntityTickPhaseState.java:70-75` decides `MOB_SPAWNER`).
  - Related config debt: `src/mixins/resources/mixins.sponge.inventory.json:113-115` sets `"defaultRequire": 0`. `forge/.../mixins.spongeforge.inventory.json` and `neoforge/.../mixins.spongeneo.inventory.json` have no `parent`, so Mixin's default of 0 applies. Every inventory-event injector therefore silently stops applying when an update moves its target. I checked every `method`/`target` in `src/mixins/.../mixin/inventory/**` and `vanilla/.../mixin/inventory/**` against 1.21.1 with `javap`, and all of them exist today. Forge and Neo targets were not checked.
- **Suggested fix:** Register `HopperBlockEntityMixin` and `RaidMixin`. Retarget `SnowGolemMixin` (or port the api-14 `_Vanilla`/`_Neo` split), `EnderDragonMixin` (1.21 `checkWalls` uses `BlockState#is`/`isAir`) and `HarvestFarmlandMixin` (fix the argument order). Decide on `BeaconBlockEntityMixin` (1.21 `loadEffect` takes `Holder<MobEffect>`). Delete `DispenserBlockEntityMixin`, `SpawnerBlockEntityMixin` and `MerchantOfferMixin` unless wanted. Set `defaultRequire: 1` on the inventory configs, or add `parent` for Forge and Neo, and mark the handful of genuinely optional injectors `require = 0` one by one, so updates fail loudly.
- **Test idea:** Give a snow golem `Keys.CAN_GRIEF=false`, let it walk on grass for 40 ticks, and assert no snow layer appears. Also, `Raid#waves()` on a started raid must not throw.

### MT-13: Smaller inventory and tracker stubs left during updates (grouped)
- Severity: low / Confidence: verified / Platforms: all (the last bullet: vanilla, forge, neoforge) / Fix scale: small
- Events affected: `ChangeInventoryEvent`, `ClickContainerEvent.Creative`, `CraftItemEvent.Preview`, `DestructEntityEvent.Death#keepInventory`, per-block tracker config
- Each item is current behaviour, followed by a fix:
  - `src/main/java/org/spongepowered/common/event/tracking/context/transaction/inventory/InventoryTransaction.java:45-50` (`//TODO: Actually throw event`, #3936, 2024): container changes made by commands (`/give`, `/clear`, `/item`) or by plugins are absorbed through `InventoryUtil.java:221-227` from `CommandPhaseContext.java:100-106` and `PluginPhaseContext.java:73`, and no event fires. Fix: emit `ChangeInventoryEvent` for the command case at least (cause: command source), mirroring `PlayerInventoryTransaction`.
  - `TransactionSink.java:324-327` (`// TODO remove warning when we got all cases covered`): player-inventory slot changes during an entity tick are logged as a warning and dropped with no event, for example totem use and item damage while ticking. Fix: give each of those cases a `PlayerInventoryTransaction`, as the list at `TransactionSink.java:299-313` does for the others.
  - `ServerGamePacketListenerImplMixin_Inventory.java:76` (`TODO handle vanilla sending a bunch of creative events`): stable-7 ignored repeats within 100 ms. Now every creative slot packet fires `ClickContainerEvent.Creative`.
  - `ContainerBasedTransaction.java:288-308`: a cancelled or modified `CraftItemEvent.Preview` during shift-crafting only resends slot 0 to the client. The result slot on the server is left alone (`TODO handle preview event cancel/modification during shift-crafting`). The crafting events also never push the click event into the cause (`TODO push event to cause?` at `:258, :288`).
  - `ArmorStandMixin.java:134-144` (`TODO event.keepInventory()`, `00b625514a`, 2024): `DestructEntityEvent.Death#keepInventory` is ignored for armor stands, so equipment still drops.
  - `vanilla/.../BlocksMixin_Vanilla_Tracker.java:46-53`, `forge/.../BlockMixin_Forge_Tracker.java:46` and `neoforge/.../BlockMixin_Neo_Tracker.java:46` (`TODO Not the best check…`): tracker config is loaded only for randomly-ticking blocks. Scheduled-tick-only blocks (observers, repeaters, falling blocks) get no config entry, and `BlockTickContext.java:58-59` ignores admin settings for them. Fix: refresh tracker state for every block after registry freeze, as `EntityTypeMixin_Tracker` and `BlockEntityTypeMixin_Tracker` already do.

---

## TODO and dead-code inventory (event, tracker and inventory-event related)

Dispositions:
- **relevant**: still affects api-12 behaviour
- **obsolete**: delete it, nothing is lost
- **resolved later**: fixed on a newer branch
- **n/a**: not event-related; listed so the sweep is complete

| Location | Item | Origin | Disposition |
|---|---|---|---|
| `mixin/core/world/level/block/TntBlockMixin.java` (unregistered) | PrimeExplosiveEvent for TNT blocks | f9255bd736 (1.16 reset) | relevant → MT-04; resolved later: registered in api-14 dac0c11384, but `primeCancelled` still never set |
| `mixin/core/world/level/block/entity/HopperBlockEntityMixin.java`, `SnowGolemMixin`, `EnderDragonMixin`, `HarvestFarmlandMixin`, `RaidMixin`, `BeaconBlockEntityMixin`, `MerchantOfferMixin` (unregistered) | dead mixins | f9255bd736 | relevant → MT-12 (Snow golem and Beacon resolved later in api-14) |
| `DispenserBlockEntityMixin`, `SpawnerBlockEntityMixin` (unregistered) | empty / superseded | f9255bd736 | obsolete |
| `mixins.sponge.inventory.json:114`, forge/neo inventory configs | `defaultRequire: 0` | ee8836c608 | relevant → MT-12 (no dead targets on 1.21.1 today) |
| `tracker/world/entity/item/FallingBlockEntityMixin_Tracker.java:77-84` | `// TODO @gabizou`, commented `@Inject` | b187996986 / fe2ff9dd86 (1.17) | relevant → MT-02; open on api-21 |
| `tracker/server/level/ServerLevelMixin_Tracker.java:524` | `TODO - custom data` + discarded `saveWithFullMetadata` | e63455329a (1.18) | relevant → MT-06; open on api-21 |
| `tracker/server/level/ServerLevelMixin_Tracker.java:635` | `TODO - async entity spawn logging` | 1.16 port | relevant (low): off-thread adds skip Pre and capture; the vanilla 1.17+ entity manager is not thread safe anyway |
| `tracker/server/level/ServerPlayerGameModeMixin_Tracker.java:150, 199` | `TODO: API 14 composite event` | 42f3c70d17 (2025) | resolved later: api-14 `InteractBlockEvent.Secondary.Pre` + interaction pipeline; api-12 behaviour acceptable |
| `tracker/server/dedicated/DedicatedServerMixin_Tracker.java:67` | `TODO BLOCK_PROTECTED flag` | carried over from stable-7 | obsolete (no such context key in API) |
| `event/tracking/UnwindingState.java:82` | `TODO - figure out what goes here` | api-8 rewrite | relevant → MT-07 |
| `event/tracking/context/transaction/TransactionSink.java:325` | `TODO remove warning when we got all cases covered` | 2021 inventory rewrite | relevant → MT-13 |
| `.../inventory/InventoryTransaction.java:48` | `TODO: Actually throw event` | 670aa1e15d (#3936) | relevant → MT-13 |
| `.../inventory/OpenMenuTransaction.java:77`, `CloseMenuTransaction.java:87` | `TODO: API-14 post events?` + `if (true) return` | 491e5c4f5b | resolved later (api-14 9dd097b7c7, 98f14b4883); dead code on api-12 → delete |
| `.../inventory/CloseMenuTransaction.java:169`, `inventory/event/server/level/ServerPlayerMixin_Inventory.java:279` | `TODO get name from last open` | 1.16 / 491e5c4f5b | relevant → MT-09 |
| `.../inventory/CloseMenuTransaction.java:181` | `TODO: Maybe print a warning…` | 1.16 | obsolete (unreachable on api-12) |
| `.../inventory/ContainerBasedTransaction.java:258, 288, 289, 303, 307` | crafting cause / shift-craft preview TODOs | c441ab08df (2021) | relevant → MT-13 |
| `.../inventory/ContainerBasedTransaction.java:129` | commented-out capture warning | 2021 | obsolete |
| `.../inventory/InventoryBasedTransaction.java:104` | `TODO on pickup grouping does not work?` | 2021 | relevant (low), needs a runtime check |
| `.../world/EntityPerformingDropsTransaction.java:134-139` | commented respawn in `restore` | 00b625514a | obsolete: a no-op restore is right (cancelling harvest cancels the child drops and never revives the entity) |
| `.../TransactionalCaptureSupplier.java:261` | `// accumilator.add(pointer);` | api-8 | obsolete (intentional) |
| `.../effect/*Effect.java` (NotifyClient, NotifyNeighborSide, OldBlockOnReplace, UpdateLight, UpdateConnectingBlocks, BlockAdded, ChunkChangeComplete) | commented vanilla mirror lines | api-8 | obsolete (documentation) |
| `event/tracking/TrackingUtil.java:446` | `TODO - gather custom data.` | 1.16 | obsolete (Sponge data is merged in `BlockEntityMixin#saveMetadata`) |
| `event/tracking/IPhaseState.java:222`, `PhaseStateProxy.java:164` | world-gen investigation note | api-8 | obsolete |
| `event/tracking/phase/packet/PacketState.java:69`, `player/InteractAtEntityPacketState.java:86`, `plugin/ScheduledTaskPhaseState.java:41` | "pass the supplier" note | 1.12 → api-8 | obsolete |
| `event/tracking/phase/packet/PacketPhaseUtil.java:173` | slot id lookup TODO | 1.12 | obsolete (cosmetic) |
| `event/tracking/CauseTrackerCrashHandler.java:35` | per-thread stack print | api-8 | relevant (diagnostics only) |
| `event/SpongeCommonEventFactory.java:246` | "nuke since PhaseContext has lazy frames" | 1.12 | relevant (cleanup; `ChangeBlockEvent.Pre` cause built by hand) |
| `event/SpongeCommonEventFactory.java:554` | `TODO: Add target side support` (CollideBlockEvent) | 1.12 | relevant (low) |
| `event/SpongeCommonEventFactory.java:798` | map id overflow note | 1.12 | n/a |
| `event/cause/entity/damage/SpongeDamageSources.java:38` | `TODO register sponge ignored damage type`, `IGNORED = null` | a92e74cc92 (1.19.4) | relevant → MT-03; open on api-21 |
| `event/inventory/InventoryEventFactory.java:331, 370, 400` | `TODO make sure we never got null` | 1.16 | relevant (low): Transfer Post silently skipped when source or destination is not a Sponge inventory |
| `event/filter/*`, `event/manager/SpongeEventManager.java:142` | listener baking optimisations | api-8 | n/a |
| `core/server/level/ServerPlayerMixin.java:446, 478, 503, 509, 510, 514, 545, 575, 596` | dimension-change port TODOs | 7d4857452b (1.21) | relevant → MT-01; resolved later (api-14 ef75430f38). 509 (boss bars) and 510 (close container on world change) are also relevant (low) |
| `core/world/entity/EntityMixin.java:282, 290-294, 303` | `impl$setLocation` old-code notes | 7d4857452b | relevant (low): resolved later by ef75430f38 (uses vanilla teleport) |
| `core/world/entity/EntityMixin.java:418, 475, 476, 497, 534` | portal / non-player TODOs | 7d4857452b | relevant → MT-08; resolved later (ef75430f38); `PORTAL` context TODO still open on api-21 |
| `core/server/commands/TeleportCommandMixin.java:75, 123` | relative coords before event / "still correct?" | 1.16 / 7d4857452b | relevant (low); resolved later (ef75430f38 "No longer ignore relative coordinates") |
| `core/world/entity/vehicle/MinecartTNTMixin.java:153`, `core/world/entity/boss/enderdragon/EndCrystalMixin.java:78-79` | explosion calculator / fire / smoke TODOs | 151125f157, 1ec456edf5 (1.19.3) | relevant → MT-05; resolved later (fe46fbf68b, api-13+) |
| `core/world/entity/decoration/ArmorStandMixin.java:142` | `TODO event.keepInventory()` | 00b625514a | relevant → MT-13 |
| `core/world/level/block/NoteBlockMixin.java:56, 77` (+ selector typo `:53`) | byStateAbove / particles | c82bca0792, 40e970001f (1.19.3) | relevant → MT-11 |
| `core/server/network/ServerGamePacketListenerImplMixin.java:506, 532, 544-545` | sign TODOs | d27dd58344 (1.20) | relevant → MT-10 |
| `core/server/network/ServerGamePacketListenerImplMixin.java:389` | `TODO hook for blockReachDistance?` (InteractItemEvent.Primary air-swing uses fixed 5.0) | 1.16 | relevant (low): 1.20.5 made reach an attribute (`blockInteractionRange`) |
| `core/world/entity/LivingEntityMixin_Attack_Impl.java:248`, `core/world/entity/player/PlayerMixin_Attack_Impl.java:175, 277` | direct-call / attack-strength notes | 2024 damage rewrite | relevant (low, cosmetic) |
| `vanilla/.../ServerGamePacketListenerImplMixin_Vanilla.java:90-96` | `// TODO fix me` commented reach redirect | 7c805204f6 (1.20.5) | obsolete (vanilla now uses attributes) |
| `vanilla/.../BlocksMixin_Vanilla_Tracker.java:49`, `forge/.../BlockMixin_Forge_Tracker.java:46`, `neoforge/.../BlockMixin_Neo_Tracker.java:46` | tracker config only for random ticks | ad2ef16e9f (2021) | relevant → MT-13 |
| `forge/.../ChangeBlockEvent_AllMixin_Forge.java:61`, `neoforge/.../ChangeBlockEvent_AllMixin_Neo.java:61` | "break is a PoC" | 2085fac51b (2024) | relevant: platform-events lens (see Adjacent) |
| `inventory/event/server/network/ServerGamePacketListenerImplMixin_Inventory.java:76` | creative debounce | 5d1094220f (2021) | relevant → MT-13 |
| `inventory/event/world/inventory/AbstractContainerMenuMixin_Inventory.java:301` | forge stack-equality check before listeners | 2021 | relevant (low, Forge listener spam) |
| `inventory/api/**` (`TraitMixin_*`, `ContainerMixin_Inventory_API:68`, `CraftingContainerMixin_Inventory_API:61`), `inventory/impl/**` (`SlotMixin_Lens_Inventory:54, 69`, `AbstractContainerMenuMixin_Adapter_Inventory:87`) | lens and viewer TODOs | various | n/a |
| `src/main/java/.../inventory/util/ContainerUtil.java:120` | `TODO - figure out how inventory drops will work?` | 1.12 → 1.16 | relevant (low): block-inventory drops are plain spawns with Sponge's own RNG and velocity, not vanilla's `Containers.dropItemStack` |
| `block/SpongeBlockSnapshot.java:170` | restore via PhaseTracker hook | 1.12 | obsolete (already enters `RESTORING_BLOCKS`) |
| `core/advancements/*`, `core/server/level/ServerLevelMixin.java:234-235`, `core/world/level/LevelMixin.java:117-238`, `core/world/level/storage/*`, `core/world/entity/projectile/*Mixin.java` ("Key not implemented"), `core/world/item/crafting/SimpleCookingSerializerMixin.java:117`, `core/world/level/block/entity/AbstractFurnaceBlockEntityMixin.java:158-166`, `core/world/level/block/entity/CommandBlockEntityMixin.java:39`, `core/world/entity/decoration/BlockAttachedEntityMixin.java:45`, `forge/.../SpongeForgeMod.java:64`, `*CommandManager.java`, vanilla chat/console/gui TODOs | non-event TODOs | various | n/a |

## Coverage

Examined:
- Every TODO, FIXME and XXX under `src/main/java/org/spongepowered/common/event/**`, `src/mixins/java/org/spongepowered/common/mixin/{tracker,core,inventory}/**`, `vanilla/src/**`, `forge/src/**` and `neoforge/src/**`, plus event-relevant TODOs elsewhere in `src/main`.
- Commented-out code lines and commented-out injector annotations across the same trees.
- `UnsupportedOperationException` stubs (all intentional apart from the ones noted).
- Empty overridden hooks in `event/tracking/phase/**` (none of consequence).
- Every mixin config against the classes on disk (registered set vs file set). This produced the 10 unregistered core mixins, and history shows when each was lost.
- Event factory methods with no callers (found `callPlaySoundAtEntityEvent`, see Adjacent).
- An automated check of every injector `method`/`target` in the `defaultRequire: 0` inventory mixins (common and vanilla) against 1.21.1 bytecode. No dead targets.
- History for each cluster via blame and pickaxe, back to stable-7 or api-8, and forward to api-14 and api-21.

Not covered:
- Forge and Neo inventory mixin targets against Forge- or Neo-patched classes (their configs also default to `require 0`).
- `mixin/api/**` beyond spotting `RaidBridge`.
- Data-provider TODOs other than `Keys.HEALTH`.
- Runtime confirmation: no Gradle or gametests were run, per instructions. The likely ones (MT-02, MT-07, MT-09) need a gametest.
- A full one-to-one comparison of every stable-7 event hook with the current code. That belongs to the missing-events lens.
- `generator/`, `testplugins/`, `SpongeAPI` itself.

## Adjacent observations

- **Missing API event (lost in the 1.14→1.16 port):** `PlaySoundEvent.AtEntity` is never fired. `SpongeCommonEventFactory#callPlaySoundAtEntityEvent` (`SpongeCommonEventFactory.java:747`) has no callers since its `playSound` injector was deleted in `43563806cd` (2020-02-24). stable-7 fired it from `WorldMixin.java:427`. Not restored on api-21.
- **Incorrect event:** `PlaySoundEvent.FromJukebox` Start and Stop are inverted (`data == 0 ? Start : Stop` at `SpongeCommonEventFactory.java:736-741`, the same since stable-7). 1.19.4 moved the stop to level event 1011, which `ServerLevelMixin.java:471-494` never handles. In 1.21 the play event's data is the song registry id, so almost every disc insert fires `Stop`.
- **Incorrect event:** `ChangeEntityWorldEvent.Post` arguments are swapped at `EntityMixin.java:265` and `TeleportCommandMixin.java:178`. The generated factory order is `originalWorld, destinationWorld, originalDestinationWorld`, so a Pre redirect shows up inverted in Post. Origin `ca49b0824d` (2021).
- **Ordering:** in `ArmorStandMixin`, `impl$beforeBrokenByPlayer` (`:134`) and `impl$fireDamageEventSecondPunch` (`~:157`) inject at the same `brokenByPlayer` call. Because of declaration order, `DestructEntityEvent.Death` is posted before the `DamageEntityEvent` that can still cancel the kill.
- **Platform events:** Forge and Neo bridge `ChangeBlockEvent.All` only to `BlockEvent.BreakEvent` ("break is a PoC", `ChangeBlockEvent_AllMixin_Forge.java:61`, `_Neo.java:61`). Place, multi-place and fluid events are not bridged.
- **Owner/notifier:** the dead `HopperBlockEntityMixin` (MT-12) was the only place a hopper picked up its notifier from an absorbed item's creator.
- **Transactions:** slot changes absorbed by `CloseMenuTransaction#absorbSlotTransaction` (crafting-grid returns on close) produce no event on api-12, because `generateEvent` returns empty.
- **Cause tracking:** the crafting events never push the click event into the cause (`ContainerBasedTransaction.java:258, 288`), and the player `ChangeEntityWorldEvent.Post` cause frame is unpopulated (MT-01).
- **Inventory:** `ServerPlayerMixin_Inventory.java:95` and `ServerPlayerMixin_Shared_Inventory.java:58` each declare a non-`@Unique` private `inventory$menuProvider`. Check that both configs never apply together, or that the fields merge as intended.
