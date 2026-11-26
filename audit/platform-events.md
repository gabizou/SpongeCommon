# Audit: Platform (Forge / NeoForge) events

Branch `audit/events-platform-events` at `99127b534d` (tip of `fix/dispenser-drop-item-event`), MC 1.21.1, SpongeAPI 12.
Forge 52.1.5, NeoForge 21.1.211.

Source references outside the repo:

- `FORGE:` is the Forge-patched source tree in the main checkout,
  `forge/build/tmp/.cache/expanded/zip_39bd46ebeb15a7c60730d83f2837bd5f/`. The runtime jar,
  `forge/build/fg_cache/net/minecraftforge/forge/1.21.1-52.1.5_mapped_official_1.21.1/forge-1.21.1-52.1.5_mapped_official_1.21.1.jar`,
  was disassembled with `javap` where bytecode mattered.
- `NEO:` is `neoforge/build/moddev/artifacts/neoforge-21.1.211-sources.jar`. Its runtime twin, `neoforge-21.1.211-merged.jar`,
  was disassembled the same way.
- `VANILLA:` is `joined-1.21.1.jar` from the VanillaGradle cache, read with `javap`.

All other paths are relative to the worktree.

How the dual-bus bridge works, which many findings below rely on:
`MinecraftForgeMixin_Forge` and `NeoForgeMixin_Neo` replace the platform bus with `ForgeEventManager` or `NeoEventManager`,
each wrapping a `SpongeEventBus`. There are two directions:

- **Platform to Sponge.** A platform event that implements `ForgeEventBridge_Forge` or `NeoEventBridge_Neo` is intercepted in
  `post(...)`. A synthetic Sponge event is created and both buses fire in `postDualBus`.
- **Sponge to platform.** A Sponge event whose `bridge$createForgeEvents()` returns events fires them in `postDualBus`.

In both directions the order is the same:

1. Sponge `beforeModifications` listeners run. Only these listeners are synced into the platform event (`syncFrom`).
2. Platform listeners run.
3. The platform result is synced back (`syncTo`).
4. All normal Sponge listeners run (`afterModifications`).

Only five events are bridged: BreakEvent, ItemTossEvent, EntityTravelToDimensionEvent, PlayerChangedDimensionEvent and
ChangeBlockEvent.All (as BreakEvent only). They came from the 2021 "Forge: Event scaffolding" PR #3503 (`29f1eccbae`), whose
commit message says "Use BlockEvent.BreakEvent as an example". ItemTossEvent was added later by `d0193461c3` (Jan 2025).

---

### PF-01: DamageEntityEvent result and cancellation are ignored for every non-player living entity on Forge and Neo
- Severity: critical / Confidence: verified / Platforms: forge, neoforge / Fix scale: small
- Events affected: `DamageEntityEvent` (and the derived `AttackEntityEvent` damage application)
- Context: protection plugins cancel damage to animals, villagers, pets and mounts inside claims. Combat plugins rewrite final
  damage with modifiers or `setBaseDamage`. Logging plugins record the damage they believe was applied.
- History:
  - The common attack implementation fires the event in `setAbsorptionAmount` during `actuallyHurt`. It then writes the result
    back by mutating the `float` argument slot of `actuallyHurt`.
  - That only works because vanilla's bytecode reuses the argument slot for the post-absorption damage.
    `VANILLA: LivingEntity.actuallyHurt` stores it at `35: fstore_2`, and the mixin's own comment calls this out.
  - Forge and Neo ship recompiled patched classes, where the final damage is a separate local `f1`.
  - `addbf5d62f` ("Fix damage event result on Neo/Forge", Feb 2026) fixed only `Player.actuallyHurt`:
    `forge/.../player/PlayerMixin_Forge_Attack_Impl.java:51` and `neoforge/.../player/PlayerMixin_Neo_Attack_Impl.java:64`.
  - The same commit added the needed fields to the living-entity mixins but no injector:
    `forge/.../LivingEntityMixin_Forge_Attack_Impl.java:39` and `neoforge/.../LivingEntityMixin_Neo_Attack_Impl.java:40`.
  - Not fixed on api-17 or api-21 (those files are gone there; the damage pipeline changed).
- Current behavior:
  - The event fires in `src/mixins/.../core/world/entity/LivingEntityMixin_Attack_Impl.java:299-326`. On cancel it sets
    `attackImpl$actuallyHurtCancelled` (`:315`) and only suppresses the absorption change.
  - The result is written back by `attackImpl$setFinalDamage` (`:332-340`), which is
    `@ModifyVariable(argsOnly = true, ordinal = 0)` after `setAbsorptionAmount`.
  - Forge runtime bytecode: `f1` is slot 3, computed at offset 46, before `setAbsorptionAmount` at 56. Slot 2
    (`p_21241_`, which the mixin writes) is used afterwards only for the absorbed-stat math. Health is set from slot 3, after
    `ForgeHooks.onLivingDamage` (`FORGE: net/minecraft/world/entity/LivingEntity.java:1740-1760`).
  - Neo runtime LVT: `p_21241_` is slot 2, `damage` slot 3, `absorbed` slot 4, `f1` slot 5. `f1` is
    `damageContainers.peek().getNewDamage()`, read after the Sponge event (`NEO: net/minecraft/world/entity/LivingEntity.java:1747-1755`).
    `LivingEntityMixin_Neo_Attack_Impl` only rewrites `absorbed` (ordinal 2). Nothing touches the damage container.
  - Result: health drops by the vanilla or mod-computed amount whatever the Sponge listeners did. `hurt` then returns `false`
    on cancel (`LivingEntityMixin_Attack_Impl.java:173-188`), so a cancelled hit still deals damage, just without knockback
    or the hurt animation.
- Expected behavior: health changes by `event.finalDamage()`, and by 0 when the event is cancelled, as on vanilla.
- Suggested fix:
  - **Forge:** add to `LivingEntityMixin_Forge_Attack_Impl` the same `@ModifyArg` on `ForgeHooks.onLivingDamage(LivingEntity, DamageSource, F)F`
    inside `actuallyHurt` that the player mixin has. Return 0 if cancelled, else `attackImpl$actuallyHurtFinalDamage`.
    `LivingDamageEvent` then sees Sponge's result.
  - **Neo:** after the Sponge event, set `damageContainers.peek().setNewDamage(cancelled ? 0 : finalDamage)` via an accessor
    plus an inject after `setAbsorptionAmount` in `LivingEntityMixin_Neo_Attack_Impl`. This keeps `LivingDamageEvent.Post`
    and `onDamageTaken` consistent. Alternatively, mirror the player `@ModifyVariable(at = @At("LOAD"))` on `f1`.
  - Make both injectors `require = 1` so a future Forge change fails at boot, not silently.
- Test idea: spawn a pig and register a `DamageEntityEvent` listener that cancels damage to it. Call
  `pig.hurt(level.damageSources().generic(), 4)` and assert `pig.getHealth() == pig.getMaxHealth()`. A second case uses
  `setBaseDamage(1)` and asserts health is max minus 1. Both pass on vanilla and fail on Forge and Neo today.

### PF-02: Forge/Neo `BlockEvent.EntityPlaceEvent` and `EntityMultiPlaceEvent` never fire for item placement
- Severity: high / Confidence: verified / Platforms: forge, neoforge / Fix scale: medium
- Events affected: platform `BlockEvent.EntityPlaceEvent` and `EntityMultiPlaceEvent`. On the Sponge side, the
  `ChangeBlockEvent.All` PLACE to platform bridge is missing.
- Context:
  - Claim mods (FTB Chunks, Open Parties and Claims, and similar) block placement in claims through EntityPlaceEvent.
  - Multiblock and machine mods react to it.
  - Forge produces it by snapshot capture. `ItemStack.useOn` calls `ForgeHooks.onPlaceItemIntoWorld`
    (`FORGE: net/minecraft/world/item/ItemStack.java:353`). That sets `level.captureBlockSnapshots = true`, runs
    `Item.useOn`, reads `level.capturedBlockSnapshots`, and fires the place event from that list
    (`FORGE: net/minecraftforge/common/ForgeHooks.java:450-514`; Neo `CommonHooks.onPlaceItemIntoWorld`, `NEO: net/neoforged/neoforge/common/CommonHooks.java:594-660`).
  - The list is only filled inside Forge's patched `Level.setBlock` (`FORGE: net/minecraft/world/level/Level.java:227-245`;
    `NEO: net/minecraft/world/level/Level.java:227-230`).
- History:
  - `ServerLevelMixin_Tracker` adds a `setBlock(BlockPos, BlockState, int, int)` override to `ServerLevel` that routes every
    server change through Sponge's `WorldPipeline`. The override has existed since 2016 and was renamed in the 1.16 port
    (`a5629f7ee7`).
  - The override only calls `super.setBlock` for fake worlds.
  - No branch has ever referenced `captureBlockSnapshots` (`git log --all -S captureBlockSnapshots` finds no Forge handling).
  - The Sponge to Forge bridge only produces BreakEvent, under `// TODO: Other event types may go here - break is a PoC.`
    (`forge/.../api/event/block/ChangeBlockEvent_AllMixin_Forge.java:61`, `neoforge/.../ChangeBlockEvent_AllMixin_Neo.java:61`).
- Current behavior:
  - `src/mixins/.../tracker/server/level/ServerLevelMixin_Tracker.java:427-458` never calls `Level.setBlock`, so
    `capturedBlockSnapshots` stays empty.
  - `onPlaceItemIntoWorld` finds 0 snapshots and fires neither `onBlockPlace` nor `onMultiBlockPlace`.
  - Its post-place `onPlace` and `markAndNotifyBlock` loop is also skipped. Sponge's pipeline already did that work, so
    there is no double notification.
  - Mods that cancel placement are never asked.
- Expected behavior: one EntityPlaceEvent per placed block (multi-place for beds and doors), fired before the placement is
  committed. Cancelling it reverts the placement.
- Suggested fix:
  - Make the place event the platform face of Sponge's block transaction instead of re-enabling Forge's capture (re-enabling
    would make Forge's post-loop notify a second time).
  - Fill the TODO in `ChangeBlockEvent_AllMixin_Forge` and `_Neo`: for PLACE transactions whose root cause is a player,
    create `EntityPlaceEvent` (or one `EntityMultiPlaceEvent` per event), with platform `BlockSnapshot`s built from
    `transaction.original()`.
  - In `syncTo`, a cancelled platform event invalidates those transactions. The tracker restores the blocks, and the item
    restore follows as a child, consistent with "cancel flows down".
  - The transaction must not fire again from `onPlaceItemIntoWorld`. It already won't, since the list stays empty.
  - Non-player placements (enderman, falling block, snow golem) already call `onBlockPlace` with a hand-made snapshot and
    need nothing.
- Test idea:
  - Forge/Neo-only gametest: a platform-bus listener counts `EntityPlaceEvent`. A mock server player holding stone runs
    `gameMode.useItemOn` against a floor block.
  - Assert the count is 1 and the stone is present. Then cancel in the listener and assert the stone is absent.
  - Today the count is 0.

### PF-03: Hopper and dropper transfers on Forge/Neo bypass `TransferInventoryEvent` entirely (IItemHandler path)
- Severity: high / Confidence: verified / Platforms: forge, neoforge / Fix scale: medium (large for full non-Container `IItemHandler` support)
- Events affected: `TransferInventoryEvent.Pre`, `TransferInventoryEvent.Post`, and the `ChangeInventoryEvent` transfer
  transactions they wrap
- Context: protection plugins stop a hopper in the wilderness from draining a claimed chest with `TransferInventoryEvent.Pre`.
  Logging and rollback plugins record hopper item flow.
- History:
  - Sponge's hopper hooks sit only on the vanilla code path:
    - `src/mixins/.../inventory/event/world/level/block/entity/HopperBlockEntityMixin_Inventory.java:57-138`, covering `suckInItems.getSlots`, `addItem.tryMoveInItem` and `tryTakeInItemFromSlot`.
    - The platform copies, which hook `ejectItems.isFullContainer`: `forge/.../HopperBlockEntityMixin_Inventory_Forge.java`
      (first added for 1.19.4 in `59ae187ad2`) and `neoforge/.../HopperBlockEntityMixin_Inventory_Neo.java`.
    - `src/mixins/.../inventory/event/world/level/block/DropperBlockMixin_Inventory.java:108-110`, covering `dispenseFrom` into `HopperBlockEntity.addItem`.
  - No commit on any branch references `VanillaInventoryCodeHooks` with a handler.
  - The API 7 SpongeForge repository had its own hooks for this. They were not ported.
- Current behavior:
  - Forge and Neo run the capability hook first and return early when it handles the transfer:
    - `FORGE: net/minecraft/world/level/block/entity/HopperBlockEntity.java:140` has `if (VanillaInventoryCodeHooks.insertHook(hopper)) return true;`.
    - `:216-217` has `extractHook`.
    - `FORGE: net/minecraft/world/level/block/DropperBlock.java:59` has `dropperInsertHook`. Neo is the same at `NEO: ...HopperBlockEntity.java:140,218` and `NEO: ...DropperBlock.java:59`.
  - Every vanilla container exposes an item handler:
    - Forge: `FORGE: net/minecraft/world/level/block/entity/BaseContainerBlockEntity.java:176`, `ChestBlockEntity.java:200`.
    - Neo: `NEO: net/neoforged/neoforge/capabilities/CapabilityHooks.java:60-99` registers chests, barrels, furnaces,
      shulkers, droppers, hoppers and more.
  - So a successful hopper push, a hopper pull and a dropper insert into any container never reach the Sponge-hooked code.
    The vanilla path only runs when the target has no handler or is full.
- Expected behavior: `TransferInventoryEvent.Pre` is cancellable before the move and `.Post` fires with the slot
  transactions, as on vanilla.
- Suggested fix:
  - Add Forge and Neo mixins on `VanillaInventoryCodeHooks.insertHook`, `extractHook` and `dropperInsertHook`.
  - **Pre:** wrap the handler lookup and fire `InventoryEventFactory.callTransferPre(source, target)` when the handler is
    found and not full (or not empty). Cancel by returning `false` (insert) or `false` (extract, so the vanilla fallback
    does not run).
  - **Post:** around `putStackInInventoryAllSlots` or `insertStack`, capture the source slot transaction as
    `HopperBlockEntityMixin_Inventory_Forge.forge$afterPutStackInSlots` does, then call `callTransferPost`.
  - Resolve the Sponge `Inventory` from the returned `destination` object (a `Container` BlockEntity or Entity) with
    `InventoryUtil.toInventory`.
  - Handlers that are not a `Container` need an `IItemHandler` adapter (stable-7 had one). That part is the large piece; the
    `Container` case covers vanilla blocks and most mod block entities.
- Test idea: a chest above a hopper holds one item, with a `TransferInventoryEvent.Pre` listener that cancels. After 40
  ticks, assert the item is still in the chest and the hopper is empty. This passes on vanilla and fails on Forge and Neo.
  Mirror it for hopper to chest and dropper to chest.

### PF-04: Forge/Neo `ExplosionEvent.Start` never fires for TNT, creepers, crystals, fireballs, wither skulls, TNT minecarts, fireworks or plugin explosions
- Severity: high / Confidence: verified / Platforms: forge, neoforge / Fix scale: small
- Events affected: platform `ExplosionEvent.Start`, and the Sponge `ExplosionEvent.Pre` to platform mapping
- Context: mods cancel `ExplosionEvent.Start` to stop explosions outright, for example creeper or TNT protection in claims
  or anti-grief mods. Forge fires it only inside `Level.explode(...)`, before `explosion.explode()`
  (`FORGE: net/minecraft/world/level/Level.java:752`, `NEO: net/minecraft/world/level/Level.java:757`).
- History:
  - Since the 1.16 port, Sponge redirects the `Level.explode` calls of every explosive entity into
    `SpongeCommonEventFactory.detonateExplosive`. Examples: `src/mixins/.../core/world/entity/item/PrimedTntMixin.java:116-139`
    and `.../monster/CreeperMixin.java:144-157`; also EndCrystal, WitherSkull, LargeFireball, MinecartTNT and FireworkRocketEntity.
  - `detonateExplosive` calls `tracker$triggerInternalExplosion`
    (`src/main/java/org/spongepowered/common/event/SpongeCommonEventFactory.java:637-652`).
  - That path, and the `ServerWorld#triggerExplosion` API path, call `mcExplosion.explode()` and `finalizeExplosion` directly:
    `src/mixins/.../tracker/server/level/ServerLevelMixin_Tracker.java:341` and
    `src/mixins/.../core/server/level/ServerLevelMixin.java:277`.
  - Neither path calls the platform hook. No branch has handled `onExplosionStart`.
- Current behavior: `ExplosionEvent.Detonate` still fires, inside `Explosion.explode` (`FORGE: .../Explosion.java:260`), but
  `Start` never does. A mod that cancels Start sees nothing, and the explosion proceeds.
- Expected behavior: Start fires once per explosion, before blocks or entities are touched. Cancelling it aborts the
  explosion, which should then be treated like a cancelled `ExplosionEvent.Pre`.
- Suggested fix:
  - Add `EventHooks.callExplosionStart(Level, Explosion)` in `src/main/java/org/spongepowered/common/hooks/EventHooks.java`,
    defaulting to `false`. Implement it on Forge with `ForgeEventFactory.onExplosionStart` and on Neo with `EventHooks.onExplosionStart`.
  - Call it in both trigger methods right after the Sponge `ExplosionEvent.Pre` and return when it is cancelled.
  - Use a hook, not an `ExplosionEvent.Pre` bridge: Pre is skipped when `!ShouldFire.EXPLOSION_EVENT_PRE`, which would
    drop Start for mod-only servers.
- Test idea: Forge/Neo gametest where a platform listener cancels `ExplosionEvent.Start`. Prime TNT next to a stone block,
  wait 90 ticks, and assert the stone survives and the listener ran once. Today the listener never runs and the stone is destroyed.

### PF-05: Fire burning TNT on Forge/Neo primes it even when `ChangeBlockEvent.Pre` is cancelled, which duplicates the TNT
- Severity: high / Confidence: verified / Platforms: forge, neoforge / Fix scale: small
- Events affected: `ChangeBlockEvent.Pre` (fire spread), `SpawnEntityEvent` for PrimedTnt
- Context: protection plugins cancel `ChangeBlockEvent.Pre` from fire ticks to stop fire burning through claims. This is
  the same shape as the bone-meal bug fixed on this branch: Forge moved the world-changing call ahead of the point where
  Sponge checks.
- History:
  - `e7b2c06082` (2016) added Pre checks on the fire `setBlock` and `removeBlock`. In vanilla, `TntBlock.explode` runs after
    them (`VANILLA: FireBlock.checkBurnOut`, `setBlock` at 86, `removeBlock` at 96, `TntBlock.explode` at 117), so
    cancelling also skips the ignition.
  - `8d84bcae74` (2021, "Split FireBlockMixin into platforms to handle forge patches") copied the same two injection points
    for Forge's changed signature, with `require = 0, expect = 0`.
  - Forge and Neo call `blockstate.onCaughtFire(level, pos, face, null)` before both (`FORGE: net/minecraft/world/level/block/FireBlock.java:255-266`,
    `NEO: .../FireBlock.java:257-268`). `TntBlock.onCaughtFire` spawns a `PrimedTnt` (`FORGE: .../TntBlock.java:142-144`, 88-93).
- Current behavior:
  - `forge/.../core/world/level/block/FireBlockMixin_Forge.java:43-71` and `neoforge/.../FireBlockMixin_Neo.java:43-71`
    cancel at `setBlock` or `removeBlock`, after `onCaughtFire` has already run.
  - When the Pre event is cancelled, the TNT block stays and a primed TNT spawns: duplication plus an explosion inside the
    protected area. The same applies to any mod block whose `onCaughtFire` changes the world.
- Expected behavior: a cancelled Pre leaves the burnable block untouched and runs nothing that fire would have triggered.
- Suggested fix: replace both injects with one cancellable `@Inject` at `INVOKE BlockState.onCaughtFire(Level, BlockPos, Direction, LivingEntity)V`
  inside `checkBurnOut`, firing the same `callChangeBlockEventPre`. Drop `require = 0 / expect = 0` so a future Forge
  reshuffle fails at boot. The vanilla mixin stays as it is.
- Test idea: use an invoker on `FireBlock.checkBurnOut` with a `RandomSource` that always returns 0, so the burn branch is
  taken. Put TNT at the target and cancel `ChangeBlockEvent.Pre` at that position. Assert the TNT block remains and no
  `PrimedTnt` exists in the test bounds. This passes on vanilla and fails on Forge and Neo.

### PF-06: On Forge/Neo, `InteractBlockEvent.Secondary#setUseItemResult(FALSE)` also denies the block interaction
- Severity: medium / Confidence: verified / Platforms: forge, neoforge / Fix scale: medium
- Events affected: `InteractBlockEvent.Secondary` (`useItemResult` and `useBlockResult`)
- Context: plugins deny item use (for example flint and steel or spawn eggs in a claim) while still allowing doors, levers
  and chests. The two tristates exist exactly for that.
- History: `42f3c70d17` (Feb 2025, "Split useItemOn overwrite into injections") replaced an `@Overwrite` with injections
  placed for vanilla bytecode order. The old overwrite also suppressed Forge's `RightClickBlock` and `onItemUseFirst`. The
  same injection points are on api-17 and api-21.
- Current behavior:
  - `src/mixins/.../tracker/server/level/ServerPlayerGameModeMixin_Tracker.java:181-187` gates item use at
    `@At("NEW" UseOnContext)`.
  - In vanilla that allocation happens after the block interaction (`VANILLA: useItemOn` offset 247, after `useItemOn` at
    145 and `useWithoutItem` at 197).
  - Forge and Neo allocate `UseOnContext` before `onItemUseFirst` and before the block interaction
    (`FORGE: net/minecraft/server/level/ServerPlayerGameMode.java:356`, `NEO: ...:354`). Returning `PASS` there skips the
    block use too.
  - `impl$endWithNoInteraction` (`:212-217`) targets `InteractionResult.PASS` with `ordinal = 1`. On Forge and Neo that is
    the `result != InteractionResult.PASS` check after `onItemUseFirst` (`NEO: :357`), not the final `return PASS`. So
    `bridge$setInteractBlockRightClickCancelled(true)` is never set when the block use was denied, and the client slot
    restore in `ServerGamePacketListenerImplMixin_Tracker.java:86-89` is skipped.
  - Separately, Sponge's Secondary fires before Forge's `RightClickBlock`, and neither one sees the other's decision.
- Expected behavior: useItem=FALSE skips only `onItemUseFirst` and `useOn`, and useBlock=FALSE skips only the block's
  `useItemOn` and `useWithoutItem`. This is identical on all platforms.
- Suggested fix: on Forge/Neo, map Sponge's decision onto the platform's own gate instead of positional injects.
  - Use `@ModifyExpressionValue` on `ForgeEventFactory.onRightClickBlock` / `CommonHooks.onRightClickBlock` inside
    `useItemOn` to set `setUseItem(DENY/FALSE)` and `setUseBlock(DENY/FALSE)` from the shared tristates. Forge already
    honors these at the right places.
  - Move the `NEW UseOnContext` inject and the `PASS ordinal = 1` inject into the vanilla module.
  - Set the right-click-cancelled flag from the tristate directly rather than from a PASS ordinal.
- Test idea: a lever on stone, and a listener that sets `useItemResult(Tristate.FALSE)` on `InteractBlockEvent.Secondary`.
  A mock player holding a stick runs `gameMode.useItemOn` on the lever; assert the lever toggled. This passes on vanilla
  and fails on Forge and Neo.

### PF-07: BreakEvent and ChangeBlockEvent.All are bridged in both directions, so one player break fires each event twice
- Severity: medium / Confidence: likely (the code path is traced; the double count needs a runtime check) / Platforms: forge, neoforge / Fix scale: medium
- Events affected: `ChangeBlockEvent.All` (Sponge) and `BlockEvent.BreakEvent` (platform)
- Context: logging and rollback plugins record every `ChangeBlockEvent.All`. Mods use BreakEvent for quest progress, XP,
  logging and protection. Duplicates corrupt counts and logs.
- History: the 2021 PoC (#3503, `29f1eccbae`) wired both directions at once. Since the tracker always posts the real event
  through `Sponge.eventManager()` (`src/main/java/.../transaction/TransactionalCaptureSupplier.java:201`), both directions
  fire for the same break.
- Current behavior, for one survival break:
  1. `ForgeHooks.onBlockBreakEvent` posts BreakEvent (`FORGE: ServerPlayerGameMode.java:247` to `ForgeHooks.java:430-432`;
     Neo `CommonHooks.fireBlockBreak`, `NEO: CommonHooks.java:582-584`).
  2. `ForgeEventManager.post` (`forge/.../launch/event/ForgeEventManager.java:115-121`) creates a synthetic one-transaction
     `ChangeBlockEvent.All` (`BlockEvent_BreakEventMixin_Forge.java:71-93`, Neo `:73-95`) and fires it to all Sponge
     listeners before anything changed.
  3. The tracker captures the real break and posts the real `ChangeBlockEvent.All`.
  4. `ChangeBlockEvent_AllMixin_Forge.java:49-64` creates a new BreakEvent for every BREAK transaction whenever any
     `Player` is in the cause. Platform listeners therefore see a second BreakEvent after the block is already air in the
     world.
  5. Step 4 also fires BreakEvents for blocks the player did not break directly, such as the cane column above a broken cane
     or attached torches. Vanilla Forge never fires those.
- Expected behavior: exactly one platform BreakEvent before the break (Forge's contract), and exactly one Sponge
  `ChangeBlockEvent.All` with the real transactions.
- Suggested fix:
  - Pick one owner per direction.
  - **Platform to Sponge:** map BreakEvent to `ChangeBlockEvent.Pre`, which is the cancellable pre-change analog with
    locations, instead of a synthetic `.All`.
  - **Sponge to platform:** create BreakEvent only for transactions that ForgeHooks did not already announce. Record the
    position in the packet context from a `@WrapOperation` on `ForgeHooks.onBlockBreakEvent` / `CommonHooks.fireBlockBreak`
    in `ServerPlayerGameModeMixin_*_Tracker`. Only create one when the cause root is the player, not "any Player somewhere
    in the cause".
  - This makes the Forge pre-check the parent decision of `destroyBlock`. Tool damage, block change and drops then hang
    under it and a cancel flows down.
- Test idea:
  - Common gametest: count `ChangeBlockEvent.All` events with a BREAK at `pos` while a mock player runs
    `gameMode.destroyBlock(pos)`. Expect 1. Vanilla gives 1; Forge and Neo give 2.
  - Forge-only variant: count platform BreakEvents and expect 1.

### PF-08: Cancelling a platform-originated bridged event from a normal Sponge listener is lost (BreakEvent on Forge; BreakEvent and ItemTossEvent on Neo)
- Severity: medium / Confidence: verified / Platforms: forge, neoforge / Fix scale: small
- Events affected: synthetic `ChangeBlockEvent.All` from BreakEvent and `DropItemEvent.Dispense` from ItemTossEvent; any
  future platform-to-Sponge bridge
- Context: Sponge listeners default to `beforeModifications = false` (`src/main/java/.../event/manager/RegisteredListener.java:102-114`),
  so they run after the platform listeners. Plugins expect `setCancelled(true)` to work.
- History: from the 2021 design; `NeoEventManager` copied it in `46fd879eba` (WIP SpongeNeo, 2024).
- Current behavior:
  - `postDualBus` syncs Sponge to platform only before the platform listeners, and only if `beforeModifications` listeners
    exist (`ForgeEventManager.java:158-167`, `NeoEventManager.java:147-156`). The `afterModifications` cancel is never
    written back (`:177`, `:166`).
  - On Forge, `post` returns the Sponge result, which only helps callers that read the return value. `ForgeHooks.onPlayerTossEvent`
    does (`ForgeHooks.java:318`). `onBlockBreakEvent` reads `event.isCanceled()` (`ForgeHooks.java:432-435`), so a Sponge
    cancel of the synthetic break is ignored.
  - On Neo, `post(T)` discards the `postDualBus` result and returns the event (`NeoEventManager.java:104-113`), and every
    Neo caller reads `isCanceled()` (`NEO: CommonHooks.java:422, 584-587`). Both bridges lose Sponge cancellation.
- Expected behavior: a cancelled Sponge event cancels the platform event it was created from.
- Suggested fix: on the platform-originated path, after the `afterModifications` listeners, apply
  `if (spongeEvent instanceof Cancellable c && c.isCancelled() && event.isCancelable()) event.setCanceled(true)`. A per-bridge
  `bridge$syncFrom` call there works too. Return that state on Forge as well, so both `post` and `isCanceled()` agree.
  PF-07 removes the BreakEvent case, but the manager fix is still needed for ItemTossEvent and any later bridge.
- Test idea: Neo gametest where a default-order Sponge listener cancels `DropItemEvent.Dispense`. Call
  `CommonHooks.onPlayerTossEvent(player, stack, true)` and assert it returns `null` and no `ItemEntity` spawned. Today it spawns.

### PF-09: The ItemTossEvent bridge doubles `DropItemEvent.Dispense` for every player drop, and a Sponge cancel follows Forge's "item is deleted" semantics
- Severity: medium / Confidence: likely (code traced; the double count needs a runtime check) / Platforms: forge, neoforge / Fix scale: transactionalize
- Events affected: `DropItemEvent.Dispense`, `ChangeInventoryEvent.Drop.Single` / `.Full`, `ClickContainerEvent.Drop*`
- Context: anti-drop plugins (spawn, jail, minigames) and item loggers listen to `DropItemEvent.Dispense`.
- History:
  - Before `d0193461c3` (Jan 2025, "remove PlayerMixin.drop overwrite"), Sponge overwrote `Player.drop(ItemStack, boolean)`.
    That bypassed Forge's toss hook, so mods never saw ItemTossEvent.
  - The commit replaced the overwrite with a platform-to-Sponge bridge (`ItemTossEventMixin_Forge.java:72-84`, `ItemTossEventMixin_Neo.java:73-85`).
    The tracker path that already produced the Sponge drop event was left in place.
- Current behavior, for a Q-drop:
  1. `ServerPlayerMixin_Inventory` opens `logDropFromPlayerInventory` (`src/mixins/.../inventory/event/server/level/ServerPlayerMixin_Inventory.java:125-140`).
  2. Forge's `ServerPlayer.drop(Z)` calls `ForgeHooks.onPlayerTossEvent` (`FORGE: ServerPlayer.java:1902`, `ForgeHooks.java:309-324`).
  3. The `ItemEntity` is created into `captureDrops`. ItemTossEvent fires the synthetic `DropItemEvent.Dispense`.
  4. `addFreshEntity` is then captured by `DropItemWithHotkeyState`
     (`src/main/java/.../phase/packet/inventory/DropItemWithHotkeyState.java:29-33`), and the packet unwinds into
     `ChangeInventoryEvent.Drop.Single`, which is also a `DropItemEvent.Dispense`
     (`src/main/java/.../transaction/inventory/DropFromPlayerInventoryTransaction.java:58-75`; API `ChangeInventoryEvent.java:85`).
  5. Listeners therefore run twice. The same applies to every `Player.drop(ItemStack, boolean)` caller, such as
     container-close returns and creative drops.
  6. On Forge, a Sponge cancel of the synthetic event returns `null` from the hook after the stack was already removed from
     the inventory. Forge documents this ("will not prevent them being removed from the inventory - and thus removed from
     the system", `FORGE: ItemTossEvent.java`).
  7. Whether the item comes back depends on the plugin also cancelling the later tracker event. Plugins that filter on
     `entities()` (now empty) delete items.
- Expected behavior: one Sponge drop event per drop. Cancelling it keeps the item in the inventory (Sponge semantics), and
  mods still get one ItemTossEvent.
- Suggested fix (transactionalize):
  - Make ItemTossEvent the platform face of the tracker's drop transaction rather than a separate synthetic event.
  - `@WrapOperation` the `EVENT_BUS.post(ItemTossEvent)` inside `ForgeHooks.onPlayerTossEvent` / `CommonHooks.onPlayerTossEvent`
    so it does not post there.
  - Bridge Sponge to platform from `DropItemEvent.Dispense` (or `ChangeInventoryEvent.Drop` with a player root cause): one
    ItemTossEvent per `ItemEntity`. A cancelled toss removes that entity from `entities()`, which marks its
    `SpawnEntityTransaction` cancelled. The drop transaction parent then restores the slot when nothing is left.
  - Interim minimal fix: return `null` from `bridge$createSpongeEvent()`, so only the tracker's event reaches Sponge.
    Forge-side cancellation then still deletes the item, which is Forge's documented behavior.
- Test idea: common gametest where a mock player holding 1 dirt runs `player.drop(false)`. Count `DropItemEvent.Dispense`
  and expect 1. Vanilla gives 1; Forge and Neo give 2. Second case: cancel every Dispense and assert the dirt is back in hand.

### PF-10: `DestructEntityEvent.Death` fires before Forge/Neo `LivingDeathEvent`, so deaths that mods cancel are still announced
- Severity: medium / Confidence: verified / Platforms: forge, neoforge / Fix scale: medium
- Events affected: `DestructEntityEvent.Death`
- Context: revive and totem mods (and graves) cancel `LivingDeathEvent`. Economy plugins charge on death, stat and kill
  trackers count deaths, and plugins edit the death message.
- History:
  - `37a4757db3` and `10a349e632` (Jan 2025) made the old `ServerPlayer.die` overwrite call `EventHooks.callPlayerDestruction`,
    which runs Forge's `onLivingDeath` first, and return when it was cancelled.
  - `7ed6f4f8de` (Jan 2025, fixes #4159) replaced that overwrite with a HEAD inject.
  - Forge's patched first line is now back in place (`FORGE: ServerPlayer.java:657`, Neo `:669`), but Sponge's inject runs
    before it.
  - `callPlayerDestruction` is now dead (`src/main/java/.../hooks/EventHooks.java:53`, `forge/.../hook/ForgeEventHooks.java:37`, `neoforge/.../hook/NeoEventHooks.java:38`).
  - Living entities never ordered the two events: `LivingEntityMixin.java:145-159` at HEAD versus `FORGE: LivingEntity.java:1368`
    and `Player.java:641`.
- Current behavior: `ServerPlayerMixin.java:634-650`, `LivingEntityMixin.java:145-159` and `PlayerMixin_Tracker.java:52-61`
  fire Death at HEAD. Forge/Neo `onLivingDeath` runs afterwards, and when a mod cancels it the entity does not die, but
  Sponge listeners already acted. A mod-cancelled player death also leaves the shared `@Share("sponge-event")` state unused.
- Expected behavior: if the platform cancels the death, no Sponge Death event is observed (or it is observed cancelled),
  and a Sponge cancel prevents the platform event.
- Suggested fix:
  - On Forge and Neo, wrap the platform call instead of injecting at HEAD: `@WrapOperation` on `ForgeEventFactory.onLivingDeath`
    / `CommonHooks.onLivingDeath` inside `LivingEntity.die`, `Player.die` and `ServerPlayer.die`.
  - Call the original first. If it is not cancelled, fire the Sponge Death event (reusing the existing `@Share` locals for
    players) and return `true` when Sponge cancels.
  - Keep the HEAD injects in the vanilla module, or gate them with a platform hook. Either delete `callPlayerDestruction`
    or make it this hook.
- Test idea: Forge/Neo gametest where a platform listener cancels `LivingDeathEvent` for a zombie and sets its health to 1,
  while a Sponge listener counts Death events. Kill it with `zombie.hurt(generic, 1000)`. Assert the zombie is alive and
  the Sponge count is 0. Today the count is 1.

### PF-11: Spawns that a mod cancels in `EntityJoinLevelEvent` are still reported in `SpawnEntityEvent` (and its Drop and Construct subtypes)
- Severity: medium / Confidence: verified / Platforms: forge, neoforge (and vanilla for duplicate-UUID adds) / Fix scale: small
- Events affected: `SpawnEntityEvent` and its subtypes (`DropItemEvent.Destruct`, `.Dispense`, `ChangeInventoryEvent.Drop`, ...)
- Context: entity limiters, mob-spawn economy, spawn logging. Mods that cancel `EntityJoinLevelEvent` (spawn control, mob
  blacklists) are common.
- History: `da8ff03cba` (2020, "Add SpawnEntityTransaction and hooks to log it") logs the transaction before
  `addNewEntity` runs.
- Current behavior:
  - `src/mixins/.../tracker/server/level/ServerLevelMixin_Tracker.java:621-661` fires `SpawnEntityEvent.Pre`, then calls
    `logEntitySpawn` at `:659`, at `INVOKE PersistentEntitySectionManager.addNewEntity`, before the call.
  - Inside `addNewEntity`, Forge and Neo post `EntityJoinLevelEvent` and return `false` when it is cancelled
    (`FORGE: net/minecraft/world/level/entity/PersistentEntitySectionManager.java:78-82`, `NEO: :79`). Vanilla returns
    `false` on a duplicate UUID.
  - The `SpawnEntityTransaction` still emits the never-added entity in the later event
    (`src/main/java/.../transaction/world/SpawnEntityTransaction.java:96-104`). Plugins act on a phantom entity.
- Expected behavior: only entities that actually joined the level are in `SpawnEntityEvent`.
- Suggested fix: replace the inject with `@WrapOperation` on `addNewEntity`. Fire Pre and return `false` on cancel as today,
  call `original`, and call `logEntitySpawn` only when it returned `true`.
- Test idea: Forge/Neo gametest where a platform listener cancels `EntityJoinLevelEvent` for pigs and a Sponge listener
  records `SpawnEntityEvent` entities. Spawn a pig inside a plugin phase and assert no event contains the pig.

### PF-12: `ServerChatEvent` and `PlayerChatEvent.Submit` are not bridged, so a Sponge mute or rewrite comes after mods have consumed the chat
- Severity: medium / Confidence: verified (ordering) / Platforms: forge, neoforge / Fix scale: medium
- Events affected: `PlayerChatEvent.Submit`
- Context: mute, anti-spam and filter plugins cancel or rewrite chat. Chat-relay mods (Discord bridges) and chat-command
  mods read `ServerChatEvent`.
- History: no bridge has existed since the api-8 SpongeForge port. API 7 SpongeForge mapped chat in its own repository.
- Current behavior:
  - Forge fires `ServerChatEvent` in `handleChat` before the chat chain (`FORGE: net/minecraft/server/network/ServerGamePacketListenerImpl.java:1211-1215`;
    Neo through `getServerChatSubmittedDecorator`, `NEO: :1256-1260`).
  - Sponge fires Submit later, wrapping `PlayerList.broadcastChatMessage` (`src/mixins/.../core/server/players/PlayerListMixin.java:617-655`).
  - Mods relay messages that Sponge then cancels, and they relay the unmodified text when Sponge rewrites it. A mod cancel
    does reach Sponge (Submit never fires), but the reverse never happens.
- Expected behavior: one cancellable chat decision visible to both buses.
- Suggested fix:
  - Fire Submit at the platform hook and make `ServerChatEvent` its platform face.
  - Bridge `ServerChatEvent` to Sponge (`ForgeEventBridge_Forge` on `ServerChatEvent`), creating Submit with the sender
    cause, syncing message and cancel, and writing the cancel back (needs PF-08).
  - Mark the message as already decided, for example with a flag on the player or packet context, so `PlayerListMixin`
    does not fire Submit a second time.
- Test idea: Forge/Neo gametest where a Sponge listener cancels Submit. Call `ForgeHooks.onServerChatSubmittedEvent(player, Component.literal("x"))`
  (Neo: the decorator) and assert it returns `null` and a platform `ServerChatEvent` listener saw it cancelled.

### PF-13: The Forge/Neo break tracker mixin leaks the drops EffectTransactor, so tool durability is not a child of the break
- Severity: low / Confidence: likely (the transaction tree was read; the restore-on-cancel outcome needs a runtime check) / Platforms: forge, neoforge / Fix scale: medium
- Events affected: `ChangeBlockEvent.All` (break), `ChangeInventoryEvent` (tool durability), `DropItemEvent.Destruct` nesting
- Context: when a protection plugin cancels a break, vanilla also restores the tool durability, because the inventory
  change is a side effect of the break transaction (`vanilla/.../ServerPlayerGameModeMixin_Vanilla_Tracker.java:58-70`
  runs after `removeBlock`).
- History: `55570ff1cf` (2021, fixes #3516, "Forge moves itemstack.mine before breaking the block") added the Forge mixin.
  It was copied to Neo in `46fd879eba`.
- Current behavior:
  - `forge/.../tracker/server/level/ServerPlayerGameModeMixin_Forge_Tracker.java:72` and `neoforge/...Neo_Tracker.java:72`
    call `transactor.logBlockDrops(...)`, which returns an `EffectTransactor`, and never close it.
  - The returned effect stays pushed (`src/main/java/.../transaction/TransactionSink.java:169-191`,
    `TransactionalCaptureSupplier.java:105-122`). The durability change and the later break `ChangeBlock` nest under that
    dangling `PrepareBlockDropsTransaction`, instead of the durability nesting under the break.
  - The break is still found by the deep iterator, so drops get absorbed.
  - Cancelling the break restores the block but likely not the tool damage. It also leaves `effect` set until the context clears.
- Expected behavior: the same tree as vanilla, with the break as parent and drops and durability as children. Per the
  invariant, the change that depends on the break belongs under it.
- Suggested fix: do not log the drops at `mineBlock`. Snapshot the original state there, which is what the comment wants
  to protect. `@WrapOperation` the patched private `ServerPlayerGameMode#removeBlock(BlockPos, …)` call. After it returns,
  push the inventory side effect onto `transactor.latestChange(world, pos)`, the break `ChangeBlock`, using
  `pushEffect(effect, parent)`. If drops still need early logging, close the transactor in a try-with-resources.
- Test idea: a survival mock player with a damaged iron pickaxe breaks stone while a Sponge listener cancels
  `ChangeBlockEvent.All`. Assert the stone is restored and the pickaxe damage is unchanged. This passes on vanilla and is
  expected to fail on Forge and Neo.

### PF-14: `ChangeEntityWorldEvent.Pre` is posted twice for player dimension changes, so mods see `EntityTravelToDimensionEvent` twice
- Severity: low / Confidence: verified / Platforms: all (the platform event doubles on forge and neoforge) / Fix scale: small
- Events affected: `ChangeEntityWorldEvent.Pre`; platform `EntityTravelToDimensionEvent`
- Context: portal and world protection plugins and mods that gate dimension travel.
- History: `7d4857452b` (May 2024, "portals & dimension changing") introduced the pattern. api-14 and later restructured
  it into a single `SpongeCommon.post(preEvent)` in `EntityMixin`.
- Current behavior:
  - `EventHooks.callChangeEntityWorldEventPre` already posts (`src/main/java/.../hooks/EventHooks.java:45-51`). Then
    `ServerPlayerMixin.java:555-556` posts the same instance again (`if (SpongeCommon.post(preEvent))`).
  - Each post also posts a fresh `EntityTravelToDimensionEvent` through `ChangeEntityWorldEvent_PreMixin_Forge` / `_Neo`.
  - On the second post, `EntityTravelToDimensionEventMixin_*.bridge$syncTo` runs `event.setCancelled(this.isCanceled())`
    from a fresh platform event, which un-cancels a Sponge cancel from the first pass until a listener cancels again.
- Expected behavior: one post. `syncTo` only ORs the platform cancel in.
- Suggested fix: change line 556 to `if (preEvent.isCancelled())`. In both dimension bridges, change `syncTo` to
  `if (this.isCanceled()) event.setCancelled(true)`.
- Test idea: count `ChangeEntityWorldEvent.Pre` while a mock player runs `teleportTo(nether, …)`. Expect 1; today it is 2
  on every platform.

### PF-15: On Forge/Neo, tracker config for modded randomly-ticking blocks is only applied after their first loot-table lookup
- Severity: low / Confidence: likely / Platforms: forge, neoforge / Fix scale: small
- Events affected: block-tick `ChangeBlockEvent.All` and `SpawnEntityEvent` capture flags (tracker.conf per-block toggles)
- Context: admins disable bulk capture or events for laggy modded crops and machines in the tracker config. Auto-populate
  is meant to list every block.
- History: vanilla initializes tracker state in `Blocks.<clinit>` (`vanilla/.../tracker/world/level/block/BlocksMixin_Vanilla_Tracker.java:33-49`).
  The Forge/Neo port hooks the lazy `lootTableSupplier` read in `BlockBehaviour.getLootTable` instead
  (`forge/.../tracker/world/level/block/state/BlockBehaviorMixin_Forge_Tracker.java`, `BlockMixin_Forge_Tracker.java`; Neo the same).
  The code carries `// TODO Not the best check`.
- Current behavior: modded blocks registered through `DeferredRegister` are not in `Blocks.<clinit>`. Their
  `bridge$refreshTrackerStates()` runs only the first time their drops are computed, so they tick with default capture
  flags until then and are not auto-populated into the config.
- Expected behavior: every registered block gets its tracker state when the registry freezes.
- Suggested fix: refresh tracker states for all `BuiltInRegistries.BLOCK` entries after the registry freeze on Forge/Neo,
  for example from `GameDataMixin_Forge` / `_Neo`, or at server start. Drop the loot-table hook.
- Test idea: use a test-plugin block registered with `randomTicks()` and a tracker config disabling block events for it.
  Random-tick it before any break and assert no `ChangeBlockEvent.All` fires. Expected to fail on Forge/Neo.

### PF-16: On Forge, an `EntityItemPickupEvent` set to `ALLOW` skips Sponge's pickup event
- Severity: low / Confidence: verified / Platforms: forge / Fix scale: small
- Events affected: `ChangeInventoryEvent.Pickup.Pre` and `ChangeInventoryEvent.Pickup` (`InventoryEventFactory.callPlayerInventoryPickupEvent`, called from the `Inventory.add` redirect)
- Context: backpack and auto-pickup mods return `Result.ALLOW` and insert the stack themselves.
- History: the redirect targets the vanilla call (`src/mixins/.../inventory/event/world/entity/item/ItemEntityMixin_Inventory.java:39-43`).
- Current behavior: Forge's `playerTouch` short-circuits `hook == 1 || i <= 0 || player.getInventory().add(itemstack)`
  (`FORGE: net/minecraft/world/entity/item/ItemEntity.java:373-376`). With `ALLOW`, the redirected `add` never runs, so
  Sponge records no pickup while the item entity is consumed. Neo still always calls `add` (`NEO: ItemEntity.java:379`).
- Expected behavior: a pickup event is observed or cancellable whenever the item entity is consumed by a player.
- Suggested fix: Forge-only `@WrapOperation` on `ForgeEventFactory.onItemPickup` in `ItemEntity.playerTouch`. When it
  returns 1, fire the Sponge pickup pre event and return -1 on cancel.
- Test idea: Forge gametest where a platform listener sets `ALLOW` and a Sponge listener counts pickup events. A mock
  player touches an item entity; expect a count of 1, today 0.

---

## Coverage

Examined in full:

- **Bridges and buses:**
  - Event bridges and managers: `ForgeEventManager`, `NeoEventManager`, both `SpongeEventBus`, and the bridge interfaces.
  - Every Forge and Neo mixin and its config (`forge/src/mixins/**`, `neoforge/src/mixins/**`): core, inventory, tracker and shared.
  - Platform hooks: `forge/.../hook/*`, `neoforge/.../hook/*`, `src/main/java/.../hooks/EventHooks.java`.
  - Every vanilla-only mixin (`vanilla/src/mixins/**`), compared against its Forge and Neo counterpart.
- **Common mixins with `require = 0`** (EnderDragon, ChunkMap, BlockMixin popResource, BoneMeal). The BoneMeal one is already fixed.
- **Common mixins on methods that Forge 52.1.5 and Neo 21.1.211 patch,** checked against the patched sources:
  - `ServerPlayerGameMode` (`destroyBlock`, `useItemOn`, `useItem`), `Level.setBlock` and snapshot capture, and `ItemStack.useOn`.
  - `Level.explode`, `Explosion.explode` and the Sponge explosion redirects.
  - `FireBlock.checkBurnOut` and `TntBlock`; `HopperBlockEntity`, `DropperBlock` and `VanillaInventoryCodeHooks`.
  - `LivingEntity.die`, `Player.die`, `ServerPlayer.die` and `LivingEntity.actuallyHurt` (Forge and Neo runtime bytecode).
  - `ServerPlayer.drop` (both overloads), `changeDimension`, `PersistentEntitySectionManager.addEntity`, `ItemEntity.playerTouch`.
  - Block drop capture (`Block.dropResources` / `popResource`, Neo `BlockDropsEvent`) and chat (`handleChat` / `broadcastChatMessage`).
  - The `AbstractFurnaceBlockEntity` mixins, diffed across the three platforms.

Not covered, or covered only lightly:

- **Inventories and fake players:**
  - Capability and `IItemHandler` inventories outside hoppers and droppers: menus, modded block-entity inventories, and
    whether `InventoryUtil.toInventory` works on non-`Container` handlers.
  - Forge `FakePlayer` handling beyond the `bridge$isFakePlayer` checks in the drop and tick paths.
- **Platform events not traced:**
  - `FluidPlaceBlockEvent`, `NeighborNotifyEvent`, `CropGrowEvent`, `FarmlandTrampleEvent`, `SaplingGrowTreeEvent`, and
    `EntityMobGriefingEvent` (only the explosion caller of `canEntityGrief` was seen).
  - `LivingDropsEvent` ordering against `DropItemEvent.Destruct` (read, looks consistent: platform first, then Sponge).
  - `AttackEntityEvent` / `PlayerInteractEvent.EntityInteract` / `LeftClickBlock` / `RightClickItem` ordering against Sponge
    interact events.
  - `ProjectileImpactEvent` against `CollideEntityEvent.Impact`, the Neo damage-container events beyond `actuallyHurt`
    (`LivingIncomingDamageEvent`, `LivingShieldBlockEvent`), and chunk and level load and unload events.
- **Not done at all:**
  - The client side. Registries and lifecycle bridging are outside this lens.
  - No runtime verification: Gradle and gametests were not run. Every "verified" finding was traced through source and,
    for PF-01, the runtime bytecode.

## Adjacent observations

- `EnderDragonMixin.impl$onCanGrief` (`src/mixins/.../core/world/entity/boss/enderdragon/EnderDragonMixin.java:52-73`) slices
  to `Material.FIRE`, a class removed in 1.20. With `require = 0` it never applies on any platform, so the dragon ignores
  its griefing flag. (migration)
- Bed, respawn-anchor and wind-charge explosions go through `Level.explode` with no Sponge `ExplosionEvent.Pre` on any
  platform. Only the entity redirects and the API path fire Pre. Suspected; not traced. (missing API events)
- `ServerPlayerMixin.java:514-522` posts `ChangeEntityWorldEvent.Post` with `// Sponge Start TODO cause/context like in impl$fireDimensionTransitionEvents`. (cause tracking)
- `ServerPlayerGameModeMixin_Tracker.java:150,199` carries `// TODO: API 14 composite event`, which flips the parent and
  child order of the inventory and block transactions depending on whether the transactor is empty. (transactions, migration)
- `AbstractFurnaceBlockEntityMixin_Forge` / `_Neo` fire `CookingEvent.Finish` before the input `shrink`; vanilla fires it
  after (`shift = AFTER`), so the inventory state in the event differs by platform. (ordering)
- The vanilla-only `LivingEntityMixin_Attack_Impl` widens the wolf owner kill credit to `TamableAnimal`; Forge and Neo lack
  it. This is a behavior parity gap, not an event. (missing behavior)
- `NeoEventManager.post(EventPriority, T)` throws `IllegalStateException` (`NeoEventManager.java:119-121`). Neo itself
  never calls it, but any mod that does will crash. (platform, low)
- Related tracking: #3503 (the 2021 Forge event scaffolding PR), #4159 (`ServerPlayer.die` overwrite, fixed by
  `7ed6f4f8de`), #3516 (Forge `mineBlock` order). No open issue matches PF-01 to PF-16 (searched: EntityPlaceEvent,
  BreakEvent forge, DamageEntityEvent forge, ExplosionEvent forge, ItemTossEvent, LivingDeathEvent, fire spread tnt).
