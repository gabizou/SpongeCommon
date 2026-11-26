# Event implementation issues (api-12, MC 1.21.1)

This is the compiled issue list from seven event audits of SpongeCommon at `99127b534d` (tip of
`fix/dispenser-drop-item-event`, branch `audit/events-compiled`). It is meant for review before opening GitHub issues
and fix branches. The branch names are only proposals.

| Prefix | Lens | Report |
|---|---|---|
| CT | Cause tracking | `.claude/worktrees/audit-cause-tracking/audit/cause-tracking.md` |
| ON | Player owner/notifier association | `.claude/worktrees/audit-owner-notifier/audit/owner-notifier.md` |
| TX | Transaction management | `.claude/worktrees/audit-transactions/audit/transactions.md` |
| EO | Event ordering with transactions and phase states | `.claude/worktrees/audit-event-ordering/audit/event-ordering.md` |
| ME | Missing SpongeAPI events | `.claude/worktrees/audit-missing-api-events/audit/missing-api-events.md` |
| PF | Platform (Forge/NeoForge) events | `.claude/worktrees/audit-platform-events/audit/platform-events.md` |
| MT | Migration debt (TODOs left during updates) | `.claude/worktrees/audit-migration-todos/audit/migration-todos.md` |

"adj" after a source ID means the point came from that report's "Adjacent observations" section and not from a full
finding.

## How this was produced

1. **Seven lens audits.** Each lens ran in its own worktree, on its own branch cut from `99127b534d`, and wrote one
   report:

   | Branch | Worktree | Report |
   |---|---|---|
   | `audit/events-cause-tracking` | `.claude/worktrees/audit-cause-tracking` | `audit/cause-tracking.md` |
   | `audit/events-owner-notifier` | `.claude/worktrees/audit-owner-notifier` | `audit/owner-notifier.md` |
   | `audit/events-transactions` | `.claude/worktrees/audit-transactions` | `audit/transactions.md` |
   | `audit/events-event-ordering` | `.claude/worktrees/audit-event-ordering` | `audit/event-ordering.md` |
   | `audit/events-missing-api-events` | `.claude/worktrees/audit-missing-api-events` | `audit/missing-api-events.md` |
   | `audit/events-platform-events` | `.claude/worktrees/audit-platform-events` | `audit/platform-events.md` |
   | `audit/events-migration-todos` | `.claude/worktrees/audit-migration-todos` | `audit/migration-todos.md` |

2. **Compilation.** The seven reports were merged, deduplicated and ranked into this file on `audit/events-compiled`
   (`.claude/worktrees/audit-compiled/audit/EVENT_ISSUES.md`).
3. **Adversarial verification.** A separate pass re-read the cited code at `99127b534d` and tried to refute each claim.
   It checked whether the path is reachable in vanilla 1.21.1 (`javap` on `joined-1.21.1.jar`), whether another mixin,
   phase or platform hook already handles it, whether `origin/api-14` … `origin/api-21` already fix it, whether the
   citations point at the right lines, and whether the suggested fix keeps the tracker invariant. Forge and Neo claims
   were checked against the Forge 52.1.5 expanded sources and the NeoForge 21.1.211 sources jar.
   - It covered all 19 critical or high issues, the 2 issues rated suspected, and 39 of the other 77 issues: 60 of 98
     in all.
   - Each checked issue has a **Verification:** line: confirmed, confirmed with corrections, or withdrawn.
   - None was withdrawn. Eleven needed corrections, and one severity changed: EV-04 went from high to medium.
   - The 38 unchecked issues are listed under Coverage gaps.
   - Nothing was run in this pass either.

## Conventions

- **Severity** is critical, high, medium or low, as the auditors rated it. A merged issue takes the highest rating
  given, and the issue says where the auditors disagreed. Where the verification pass changed a rating, the issue's
  Verification line says so.
- **Order.** Themes and the issues inside them are ordered by severity times blast radius, where blast radius means
  how many servers are affected and how common the code path is. The summary table follows the same order.
- **Confidence** is verified (traced in source or bytecode), likely or suspected. Nothing was run: no Gradle and no
  gametests. Every issue needs its gametest to confirm it.
- **Fix scale** is small, medium, large or transactionalize. Transactionalize means making the dependent change a
  child transaction of its cause.
- **Tracker invariant:** a cancelled child never rolls back its parent. Every suggested fix keeps to it. EV-92 rewrites
  an auditor's fix that broke it, and EV-95 carries a scope warning.
- **Compiler check** marks the points where I re-read the source at `99127b534d` to settle a disagreement between
  auditors.
- **Labels:** `type: bug` / `type: regression` (it worked on an older branch) / `type: missing-event`; `system:
  tracker` / `cause` / `inventory` / `platform` / `api`; `platform: all` / `vanilla` / `forge` / `neoforge`.
- **Path abbreviations:** `tracking/` = `src/main/java/org/spongepowered/common/event/tracking/`; `tx/` =
  `tracking/context/transaction/`; `mixin/` = `src/mixins/java/org/spongepowered/common/mixin/`; `common/` =
  `src/main/java/org/spongepowered/common/`; `SCEF` = `common/event/SpongeCommonEventFactory.java`; `forge/…` and
  `neo/…` = `forge/src/mixins/java/org/spongepowered/forge/mixin/` and
  `neoforge/src/mixins/java/org/spongepowered/neoforge/mixin/`. `FORGE:`, `NEO:` and `VANILLA:` refer to the
  Forge 52.1.5 and NeoForge 21.1.211 patched sources and the 1.21.1 joined jar, the same sources the PF report used.
- **Later branches:** "api-14 has it" means the fix already exists on api-14+, so a forward merge should keep the
  api-14 version. Forward merges follow the usual topology, 12 → 14 → 15 → 16 and 12 → 17 → … → 21; api-13 is
  skipped.

## Summary

| ID | Title | Theme | Sev | Conf | Scale | Platforms |
|---|---|---|---|---|---|---|
| EV-01 | Child batches are judged against the batch decider, not their owner | Transaction tree | high | verified | small | all |
| EV-02 | Drops prepared before their removal never attach to that removal | Transaction tree | high | verified/likely | medium | all |
| EV-03 | Cancelled falling-block removal duplicates the block (since 1.17) | Transaction tree | high | likely | medium | all |
| EV-04 | spawnAtLocation leaves an entity-drops effect open on live entities | Transaction tree | medium | likely | small | all |
| EV-05 | Forge/Neo mining leaks a drops effect; tool damage survives cancel | Transaction tree | medium | verified | small | forge, neoforge |
| EV-06 | Merged same-position changes: invalidation cancels only the first | Transaction tree | medium | verified | small | all |
| EV-07 | Absorption searches one tree level; nested removals are logged twice | Transaction tree | medium | likely | medium | all |
| EV-08 | Effects pushed without a parent attach to the last transaction | Transaction tree | low | likely | small | all |
| EV-09 | Transactions in a batch that yields no event are never restored | Transaction tree | low | verified | small | all |
| EV-10 | World pipeline checks same block where vanilla checks same state | Transaction tree | low | suspected | small | all |
| EV-11 | XP orb merging changes an existing orb outside any transaction | Transaction tree | low | verified | small | all |
| EV-12 | COLLISION and DELAYED_TASK capture changes but never unwind them | Lost captures | high | verified | small | all (forge, neoforge impact) |
| EV-13 | The unwinding context drops everything captured into it | Lost captures | medium | verified | medium | all |
| EV-14 | A leaked phase makes completePhase discard the enclosing captures | Lost captures | medium | verified | medium | all |
| EV-15 | Tracked block positions below Y=0 share entries with Y+256 | Creator/notifier | high | verified | medium | all |
| EV-16 | Interacting with an entity makes the player its creator | Creator/notifier | high | verified | small | all |
| EV-17 | Explosions after the first lose their creator and notifier (pooling) | Creator/notifier | high | verified | small | all |
| EV-18 | Creator/notifier recording is opt-in per phase and wrong where done | Creator/notifier | medium | verified | medium | all |
| EV-19 | Random ticks carry no creator or notifier | Creator/notifier | medium | verified | small | all |
| EV-20 | Creators are never cleared, so new blocks inherit old owners | Creator/notifier | medium | verified | medium | all |
| EV-21 | Neighbor notifier is written before, and kept after, a cancel | Creator/notifier | medium | verified | medium | all |
| EV-22 | Dispensers are attributed to the last player who ever notified them | Creator/notifier | medium | verified | small | all |
| EV-23 | Blocks moved by pistons do not keep their creator | Creator/notifier | medium | likely | medium | all |
| EV-24 | Spawned entities get a notifier-first creator and never a notifier | Creator/notifier | low | verified | small | all |
| EV-25 | Chunk and block-entity copies of creator/notifier drift apart | Creator/notifier | low | verified | small | all |
| EV-26 | Projectile impacts tag the notifier on the block beyond the hit face | Creator/notifier | low | verified | small | all |
| EV-27 | UUID index table can disagree with chunk data after a crash | Creator/notifier | low | likely | small | all |
| EV-28 | BlockSnapshot never carries a creator or notifier | Snapshots | high | verified | medium | all |
| EV-29 | Tracker block snapshots carry empty block-entity NBT (1.18 port) | Snapshots | medium | verified | small | all |
| EV-30 | Commands clear containers before the transaction snapshots them | Snapshots | medium | verified | medium | all |
| EV-31 | Final replacement snapshots never include block-entity data | Snapshots | medium | verified | small | all |
| EV-32 | Fluid ticks never push their LocatableBlock into the cause | Cause/context | high | verified | small | all |
| EV-33 | Player breaks lose InteractBlockEvent.Primary.Finish from the cause | Cause/context | medium | verified | small | all |
| EV-34 | Events thrown inside a command are rooted in the CommandMapping | Cause/context | medium | verified | small | all |
| EV-35 | PLAYER_INTERACT never links its parent packet context | Cause/context | medium | verified | small | all |
| EV-36 | Spawn types are guessed from the phase and override plugin values | Cause/context | medium | verified | medium | all |
| EV-37 | Bow and trident release carries BLOCK_HIT (0,0,0) and the main hand | Cause/context | medium | verified | small | all |
| EV-38 | Entity interactions put no USED_ITEM, USED_HAND or ENTITY_HIT | Cause/context | low | verified | small | all |
| EV-39 | Documented API context keys that are never set | Cause/context | low | verified | medium | all |
| EV-40 | Context keys added where they do not apply | Cause/context | low | verified | small | all |
| EV-41 | Piston and fire-spread context keys only reach the Pre event | Cause/context | low | verified | small | all |
| EV-42 | TickBlockEvent is posted before its tick context exists | Cause/context | low | verified | small | all |
| EV-43 | ChangeDataHolderEvent.ValueChange reads the server cause off-thread | Cause/context | low | verified | small | all |
| EV-44 | Causes and contexts pushed without a frame can leak | Cause/context | low | suspected | small | all |
| EV-45 | Explosion block pipeline drops vanilla onExplosionHit rules (TNT dupe) | Explosions | high | verified | transactionalize | all |
| EV-46 | Sponge-built explosions lose vanilla interaction, source and calculator | Explosions | medium | verified | medium | all |
| EV-47 | Cancelling a creeper's detonation comes after vanilla discarded it | Explosions | medium | verified | small | all |
| EV-48 | TNT blocks never fire PrimeExplosiveEvent (mixin unregistered) | Explosions | medium | verified | small | all |
| EV-49 | The Wither fires no Prime/DetonateExplosiveEvent; detonate() throws | Explosions | medium | verified | medium | all |
| EV-50 | A cancelled PrimedTnt detonation deletes the TNT instead of defusing | Explosions | low | verified | small | all |
| EV-51 | LivingEntity.die() is skipped when the phase does not track blocks | Death | high | verified | small | all |
| EV-52 | HarvestEntityEvent fires every death tick and after a cancelled Death | Death | medium | verified | small | all |
| EV-53 | Offering Keys.HEALTH = 0 skips die() (IGNORED source is null) | Death | medium | verified | medium | all |
| EV-54 | Player teleport events stop after one cross-dimension teleport | Teleport | high | verified | medium | all |
| EV-55 | Non-player portal travel fires no ChangeEntityWorldEvent.Post | Teleport | medium | verified | medium | all |
| EV-56 | ChangeEntityWorldEvent.Pre is posted twice for players | Teleport | low | verified | small | all |
| EV-57 | DropItemEvent.Destruct only fires for explosions and pistons | API events | high | verified | medium | all |
| EV-58 | ChangeBlockEvent.Pre is never fired for fluid flow | API events | medium | verified | small | all |
| EV-59 | PlaySoundEvent.AtEntity is never fired | API events | medium | verified | small | all |
| EV-60 | Jukebox PlaySoundEvent Start/Stop keyed on an obsolete data value | API events | medium | verified | small | all |
| EV-61 | SetAITargetEvent never fires for Brain-AI mobs | API events | medium | verified | medium | all |
| EV-62 | The 1.21 Crafter fires no craft, dispense or transfer events | API events | medium | verified | medium | all |
| EV-63 | DropItemEvent.Pre ignores additions and replacements in its list | API events | medium | verified | small | all |
| EV-64 | Container changes by commands and plugins fire no event | API events | low | verified | small | all |
| EV-65 | Player inventory changes during entity ticks are dropped | API events | low | verified | small | all |
| EV-66 | TameEntityEvent never fires for cats and fires for ocelot trust | API events | low | verified | small | all |
| EV-67 | Cancelling SleepingEvent.Tick does nothing | API events | low | verified | small | all |
| EV-68 | BreedingEvent: ReadyToMate cancel ignored, FindMate skips brain AI | API events | low | verified | small | all |
| EV-69 | ExpireEntityEvent fires on every discard, twice on despawn | API events | low | verified | small | all |
| EV-70 | UnleashEntityEvent is not fired for leashed boats | API events | low | verified | small | all |
| EV-71 | LightningEvent.Pre only fires for weather strikes | API events | low | verified | small | all |
| EV-72 | KickPlayerEvent only covers /kick and the API | API events | low | verified | small | all |
| EV-73 | Mob item pickups fire no ChangeInventoryEvent.Pickup events | API events | low | verified | medium | all |
| EV-74 | World-scoped registry events are never posted | API events | low | verified | small | all |
| EV-75 | Built-in permission service never posts SubjectDataUpdateEvent | API events | low | verified | small | all |
| EV-76 | ChangeSignEvent fires for signs the player cannot edit | API events | low | verified | small | all |
| EV-77 | Note blocks with a head above fire no PlaySoundEvent.NoteBlock | API events | low | verified | small | all |
| EV-78 | Cancelled container close reopens with a wrong or null title | API events | low | likely | small | all |
| EV-79 | Forge/Neo ignore DamageEntityEvent for non-player living entities | Forge/Neo hooks | critical | verified | small | forge, neoforge |
| EV-80 | Forge/Neo fire primes TNT despite a cancelled ChangeBlockEvent.Pre | Forge/Neo hooks | high | verified | small | forge, neoforge |
| EV-81 | Forge/Neo hopper and dropper moves bypass TransferInventoryEvent | Forge/Neo hooks | high | verified | medium | forge, neoforge |
| EV-82 | Forge/Neo EntityPlaceEvent never fires for item placement | Forge/Neo hooks | high | verified | medium | forge, neoforge |
| EV-83 | Forge/Neo ExplosionEvent.Start never fires for Sponge explosions | Forge/Neo hooks | high | verified | small | forge, neoforge |
| EV-84 | Forge/Neo: useItemResult=FALSE also denies the block interaction | Forge/Neo hooks | medium | verified | medium | forge, neoforge |
| EV-85 | DestructEntityEvent.Death fires before Forge/Neo LivingDeathEvent | Forge/Neo hooks | medium | verified | medium | forge, neoforge |
| EV-86 | SpawnEntityEvent lists entities that never joined the level | Forge/Neo hooks | medium | verified | small | forge, neoforge, vanilla |
| EV-87 | Forge/Neo fake players are recorded as creators and notifiers | Forge/Neo hooks | medium | verified | small | forge, neoforge |
| EV-88 | Changes made in Forge/Neo mod listeners carry no mod container | Forge/Neo hooks | medium | likely | medium | forge, neoforge |
| EV-89 | Forge EntityItemPickupEvent ALLOW skips Sponge's pickup event | Forge/Neo hooks | low | verified | small | forge |
| EV-90 | Sponge cancellation of platform-originated bridged events is lost | Dual-bus bridge | medium | verified | small | forge, neoforge |
| EV-91 | BreakEvent and ChangeBlockEvent.All are bridged both ways | Dual-bus bridge | medium | likely | medium | forge, neoforge |
| EV-92 | ItemTossEvent bridge doubles DropItemEvent.Dispense per drop | Dual-bus bridge | medium | likely | transactionalize | forge, neoforge |
| EV-93 | ServerChatEvent and PlayerChatEvent.Submit are not bridged | Dual-bus bridge | medium | verified | medium | forge, neoforge |
| EV-94 | Natural MoveEntityEvent fires after the move's block side effects | Ordering | medium | verified | transactionalize | all |
| EV-95 | Nested GROWING phase commits growth before the bone-meal use | Ordering | low | verified | transactionalize | all |
| EV-96 | Core mixins left unregistered since the 1.16 config reset | Mixin debt | low | verified | small | all |
| EV-97 | Injectors that silently stop applying after an update | Mixin debt | low | verified | small | all |
| EV-98 | Tracker per-block config is only loaded for some blocks | Mixin debt | low | likely | small | all |

Minor items that are not worth a full issue are listed as M-01 … M-30 at the end. A table mapping every source
finding ID to its EV or M entry follows them.

## Fix sequencing

### Do not ship alone

- **EV-01 and EV-02** go in one PR. Today the decider-as-parent accident is what removes fluid and piston drops when
  their removal is invalidated, so EV-01 alone turns that case into a guaranteed duplication (TX report, top note).
- **EV-45 and EV-46** go in one PR. The decay outcome depends on both the interaction passed in and the loot rule.
  Fixing either one alone flips which explosions decay (see the table in EV-45).
- **EV-95's restructure must not be applied to block placement.** Placement relies on the item use being a child of
  the placement, so that a denied placement refunds the item. EV-82 relies on that too.

### Large reworks and what they unblock

1. **Transaction parentage (R1).** Order: EV-01 + EV-02, then EV-07, EV-06 and EV-08. This adds one shared
   mechanism, a cause link: a `SpawnEntityTransaction` or `PrepareBlockDropsTransaction` can name the change it
   depends on and implement `cancelIfCauseCancelled`, the pattern `NeighborNotification` got in `17f5f96e56`. EV-03
   uses the link, and so does EV-02's smaller variant. The flint-and-steel-on-TNT case in EV-08 can't use it, because
   that spawn is posted before its removal. It needs EV-02's move-under-removal fix instead.
   Unblocks EV-57, because choosing `DropItemEvent.Destruct` needs the drop to sit under its `ChangeBlock`. It also
   unblocks the transactionalized variant of EV-45 (each pop under `latestChange`) and EV-05, which needs the
   explicit-parent `pushEffect` from EV-08.
2. **Capture accounting (R2).** Implement `PhaseContext.notAllCapturesProcessed` first, as part of EV-12, and assert
   it in gametests. It turns silent loss into a test failure. Then fix EV-12, EV-13 and EV-14. The frame-emptiness
   assertion of EV-44 belongs at the same tick-end check.
3. **Creator/notifier policy (R3).** Land EV-35 (`parentContext`) with or before EV-18, the default recording hooks:
   EV-35 revives `PlayerInteractPhase`'s forwarding of those same hooks. EV-19, EV-20, EV-22 and EV-23 then build on
   EV-18. EV-21 moves the neighbor write into the notification transaction. EV-15, EV-25 and EV-27 change the chunk
   storage format and should be one PR with one new NBT tag. EV-28 (snapshot UUIDs) only reports correct values
   after EV-15 and EV-20.
4. **Explosions (R4).** EV-45 + EV-46 together, best done by backporting the structure of `fe46fbf68b` from api-14.
   After that, EV-83 (the Forge/Neo Start hook) and EV-49 (the Wither redirect) go into the same trigger methods.
   EV-17, EV-47, EV-48 and EV-50 are independent of this.
5. **Teleport backport (R5).** `ef75430f38` from api-14 covers EV-54 and EV-55, and the single-post part of EV-56.
   Fix M-25 (the swapped Post arguments, now verified) while backporting.
6. **Dual-bus bridge (R6).** EV-90 (cancel write-back) first. Then EV-91, EV-92 and EV-93. EV-82 fills the same
   `ChangeBlockEvent_AllMixin_*` TODO as EV-91, so do them in the same PR.
7. **Death pipeline (R7).** EV-51 first; it is small. Then EV-52, which moves the drops transaction after the Death
   post, then EV-85, which on Forge/Neo moves the Death post behind `onLivingDeath`. All three touch the
   `LivingEntity.die` hooks. EV-04 changes the same `EntityPerformingDropsTransaction` usage and should be reviewed
   alongside.
8. **Transactionalize the remaining ordering (R8).** EV-94 adds a move transaction, EV-95 makes nested phases log
   into the enclosing transactor, and EV-92 makes ItemTossEvent the face of the drop transaction. Each is a design
   change and needs R1 in place.
9. **Snapshots (R9).** EV-31 and EV-28 share one change point, a lazily built final snapshot in
   `ChangeBlock.getResultingSnapshot`. EV-29 is one line and independent.
10. **Spawn types (R10).** EV-36 (one resolver) depends on EV-35 for the packet-state forwarding. EV-37 adds the
    release state; its `PROJECTILE` type comes from EV-36.

### Independent today (small, no dependency)

- **Suggested first wave**, high value and small: EV-79 (critical), EV-80, EV-32 (cherry-pick `a1e3d93a67`), EV-51,
  EV-16, EV-17, EV-12, EV-29, EV-48 and EV-04.
- **Also independent:** EV-09, EV-10, EV-11, EV-22, EV-24, EV-26, EV-33, EV-34, EV-37, EV-38, EV-41, EV-43, EV-47,
  EV-50, EV-53, EV-56, EV-58, EV-59, EV-60, EV-63, EV-64, EV-65, EV-66, EV-67, EV-68, EV-69, EV-70, EV-71, EV-72,
  EV-74, EV-75, EV-76, EV-77, EV-78, EV-86, EV-87 and EV-89.
- **Already fixed on api-14+**, so take api-14's version on forward merge: EV-32 (`a1e3d93a67`), EV-54 and EV-55
  (`ef75430f38`), EV-46 (`fe46fbf68b`), EV-48's registration (`dac0c11384`; the cancel flag is still broken there),
  EV-78's dead code (`9dd097b7c7`, `98f14b4883`), part of EV-96 (`dac0c11384`), and the creeper `unsetRemoved` part
  of EV-47 (`7a8612db5a`, which EV-47 replaces).

---

## Theme 1: Transaction tree: wrong parents, leaked effects, incomplete rollback

How rollback works: the tracker applies changes right away, batches them at unwind, and posts parents before
children. Cancelling a parent cascades through `GameTransaction.markCancelled` to everything logged under it. So
whether a drop, spawn or inventory change is rolled back depends only on where it sits in the tree. The issues below
all put a dependent change under the wrong parent, or under no parent, and the usual result is lost or duplicated
items.

### EV-01: Child batches are judged against the batch decider, not their owner
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** high / verified / small (must land with EV-02)
- **Source findings:** TX-01
- **Context:** Protection plugins invalidate individual `BlockTransaction`s, for example the blocks inside a claim
  during an explosion or a fluid flow. They expect the drops, notifications and scheduled ticks of the allowed blocks
  to go through. Loggers attribute a drop through its event's root `BlockSnapshot`.
- **History:** The child-batch loop has passed `pointer` as the parent since the api-8 port (`bed5d01333`,
  2020-08-30; `a65e89c6fa`, 2020-11-28). stable-7 had no tree. It keyed drops by position (`BlockItemDropsSupplier`)
  and removed them per invalid transaction (`TrackingUtil.clearInvalidTransactionDrops`), so invalidating one block
  could never touch another block's drops. `17f5f96e56` (2026-10-14) keeps an explosion or a water spread in one
  `ChangeBlockEvent.All`, which puts more child-bearing transactions in the middle of a batch. Related: #3451.
- **Current behavior:**
  - `TransactionalCaptureSupplier.batchTransactions` passes the batch's first transaction as the decider on a
    type or world change, and its last transaction otherwise (`tx/TransactionalCaptureSupplier.java:250-276`).
  - `generateEventForTransaction` batches every transaction's side-effect children with `parent = pointer`, the
    decider (`:327-337`, the call at `:336`).
  - Everything downstream uses that wrong parent: `EventByTransaction.isParentOrDeciderCancelled` checks it
    (`tx/EventByTransaction.java:49-51`); the frame mutators push it as cause and as `BLOCK_TARGET`
    (`tx/world/SpawnEntityTransaction.java:71-81`, `tx/block/NeighborNotification.java:133-142`); and
    `ExplosionState.createSpawnEvent` uses it to choose Destruct (`tracking/phase/general/ExplosionState.java:99-109`).
  - Example: an explosion breaks blocks A, B and C, so the batch is `[A, B, C]` and A's and B's drops get
    `parent = C`. If a plugin invalidates only C, A's and B's items are deleted although A and B broke, and their drop
    events name C.
- **Expected behavior:** Each child batch is judged against the transaction it descends from, and its cause names
  that transaction's block.
- **Suggested fix (small):** Pass `transaction` instead of `pointer` to `batchTransactions` at `:336`. Keep `pointer`
  only for the event's own frame mutator (`:305`).
- **Dependencies:** EV-02 (same PR). Unblocks EV-57.
- **Test plan:** `ChangeBlockEventGameTests`: place two isolated dirt blocks a and b. In one tracked context call
  `level.destroyBlock(a, true)` and then `level.destroyBlock(b, true)`, and have a listener invalidate only b. Assert
  that a dirt `ItemEntity` exists near a and that its `SpawnEntityEvent` has a's `BlockSnapshot` as root cause. The
  auditor's version also asserts `BLOCK_TARGET`; assert the cause instead, because EV-40 proposes removing
  `BLOCK_TARGET` from spawns.
- **Verification:** confirmed. Only `BLOCK` is a primary transaction type
  (`common/registry/loader/SpongeCommonRegistryLoader.java:43-51`), so drop spawns never end a batch: `[A, B, C]` stays
  one batch with `pointer = C`, and `:336` passes `pointer`. The same call is on api-14 (`:339`) and api-21. The fix
  judges each child batch against its own parent, so it keeps the invariant.
- **Proposed branch:** `fix/tx-child-batch-parentage` (shared with EV-02)

### EV-02: Drops prepared before their removal never attach to that removal
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** high / verified (code and vanilla call order), likely (runtime batch shapes) /
  medium
- **Source findings:** TX-02
- **Context:** This is the classic way to duplicate items past protection. Water washes torches, flowers or crops
  into a claim; a piston pushes into a protected flower; a rail or redstone loses its support. The plugin invalidates
  the removal and the block is restored, but its drop already exists.
- **History:** stable-7 removed drops by position for invalid transactions. The new tracker only links drops to a
  block change when `ChangeBlock.absorbBlockDropsPreparation` finds an existing BREAK with the same state at that
  position (`tx/block/ChangeBlock.java:193-199`). `3be5556ef8` and `3443fef307` (2025) fixed where the drop effect
  attaches after an absorption, but not the drops-first order. Related: #3451. #510 (2016) is the same symptom on the
  old tracker.
- **Current behavior:**
  - `BlockMixin_Tracker` wraps `Block.dropResources` in `logBlockDrops`
    (`mixin/tracker/world/level/block/BlockMixin_Tracker.java:67-107`).
  - `TransactionSink.logBlockDrops` logs a `PrepareBlockDropsTransaction` (P). When nothing absorbs it, it pushes the
    drops effect on P itself (`tx/TransactionSink.java:169-191`), so P ends up a sibling of the later removal.
  - Vanilla calls `dropResources` before the block change in these paths (checked with javap): `FlowingFluid.spreadTo`
    (`beforeDestroyingBlock`, then `setBlock`), `PistonBaseBlock.moveBlocks` (bytecode 257, then 271), and
    `BaseRailBlock`, `RedStoneWireBlock` and `DiodeBlock.neighborChanged`. The Forge/Neo `destroyBlock` path (EV-05)
    does the same.
  - Nothing ever cancels P. It has no `BlockTransaction` (`tx/block/BlockEventBasedTransaction.java:83-85`), so
    `markCancelledTransactions` skips it (`:130-136`). Only `NeighborNotification` implements "my cause was
    cancelled" (`:178-186`).
  - For a batch `[P1, C1, P2, C2]` (water spreading two ways in one tick), invalidating C1 restores torch 1 but keeps
    P1's item: duplication. Invalidating C2 deletes P1's item although torch 1 is gone: loss.
- **Expected behavior:** A drop belongs to the removal of the block it came from, whatever the call order.
- **Suggested fix (medium):** Keep a per-supplier map of pending P's, keyed like `latestChanges`
  (`TransactionalCaptureSupplier.java:70-73`).
  - When a `ChangeBlock` BREAK is logged at a position that has a pending P with the same original state, detach P's
    drops side effect, with its spawn children, and `addLast` it onto the new `ChangeBlock`.
  - Clear an entry when the effect P was logged under closes without a matching removal.
  - P is a marker, not a world change, so moving it puts the dependent drops under the removal and rolls nothing back
    upward.
  - Smaller variant: give P a `removal` reference that the next same-position BREAK fills in, and implement
    `cancelIfCauseCancelled` on P's spawn children through it. That fixes rollback but not the cause or
    `BLOCK_TARGET`.
- **Dependencies:** EV-01 (same PR). Uses the R1 cause-link mechanism.
- **Test plan:**
  - Water: a source reaches two torches in the same fluid tick, and the listener invalidates torch A only. Assert
    torch A remains and no torch item lies within one block of it.
  - Piston (`PistonGameTests`): push a stone row into a dandelion and invalidate the dandelion. Assert the dandelion
    remains and no dandelion item exists.
- **Verification:** confirmed with corrections. Bytecode re-checked: `FlowingFluid.spreadTo` calls
  `beforeDestroyingBlock` (42) before `setBlock` (53), and `PistonBaseBlock.moveBlocks` calls `dropResources` (257)
  before `setBlock` (271). Correction: "nothing ever cancels P" holds only for per-transaction invalidation. Cancelling
  the whole `All` marks P and its drops cancelled through `EventByTransaction.markCancelled`, which is why
  `PistonGameTests.pushBreakCancel` passes. No existing gametest invalidates a single transaction. The fix keeps the
  invariant.
- **Proposed branch:** `fix/tx-child-batch-parentage`

### EV-03: Cancelled falling-block removal duplicates the block (since 1.17)
- **Labels:** `type: regression`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** high / likely / medium
- **Source findings:** MT-02
- **Context:** Region plugins with "no physics" or "no falling blocks" flags, and protection plugins, cancel the
  block change when sand, gravel, concrete powder or an anvil starts to fall. Cancelling it has to mean the block
  never fell.
- **History:** In 1.16 the source block was removed in `FallingBlockEntity#tick`, and
  `FallingBlockEntityMixin_Tracker#tracker$handleBlockCapture` discarded the entity when the change was cancelled.
  That was the fix for #1251. 1.17 moved the removal into the static
  `FallingBlockEntity.fall(Level, BlockPos, BlockState)`, which calls `setBlock` and then `addFreshEntity`. The
  injector was first turned into `throw "fix me"` (`b187996986`), then commented out with `// TODO @gabizou`
  (`fe2ff9dd86`, 2022-05-01). It is still open on every branch through api-21.
- **Current behavior:**
  - `mixin/tracker/world/entity/item/FallingBlockEntityMixin_Tracker.java:77-84` is commented out, and no mixin
    targets `fall`.
  - In the block tick, `fall` logs a `ChangeBlock` (sand to air) and then a top-level `SpawnEntityTransaction`. The
    entity is added at once (`mixin/tracker/server/level/ServerLevelMixin_Tracker.java:625-663`).
  - On cancel, `TransactionalCaptureSupplier.java:192-198` asks later batches `cancelIfCauseCancelled()`.
    `SpawnEntityTransaction` doesn't override it (`tx/GameTransaction.java:155` returns false), so the sand is
    restored and the falling copy lands as a second block. The next neighbor update repeats this.
- **Expected behavior:** The spawn depends on the removal and is cancelled with it.
- **Suggested fix (medium):** Add a `@WrapMethod` or `@WrapOperation` on `FallingBlockEntity.fall`. After `setBlock`,
  take `transactor.latestChange(world, pos)` and pass it to `logEntitySpawn` as a new `cause` field on
  `SpawnEntityTransaction`. Override `cancelIfCauseCancelled()` to return true when that cause is cancelled, as
  `NeighborNotification.java:179-186` does. Cancellation then flows from the removal down to the spawn. Delete the
  commented-out block.
- **Dependencies:** None hard. Shares the R1 cause-link mechanism with EV-02's smaller variant.
- **Test plan:** A structure with air below `(1,1,1)`. The listener cancels `ChangeBlockEvent.All` when a
  transaction's original is sand at `(1,2,1)`. Call `helper.setBlock((1,2,1), Blocks.SAND)` and wait 40 ticks. Assert
  sand is still at `(1,2,1)`, nothing is at `(1,1,1)`, and no `FALLING_BLOCK` entity is in the bounds.
- **Verification:** confirmed. Vanilla `FallingBlockEntity.fall` calls `setBlock` (70) and then `addFreshEntity` (76).
  No mixin targets `fall`, and the commented-out injector is still there on api-14 and api-21. The spawn is a top-level
  sibling batch, and `SpawnEntityTransaction` inherits `cancelIfCauseCancelled() == false`. The fix flows the cancel
  from the removal down to the spawn. Confidence stays likely until the gametest runs.
- **Proposed branch:** `fix/falling-block-capture`

### EV-04: spawnAtLocation leaves an entity-drops effect open on live entities
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium (the auditor rated it high; see Verification) / likely / small. One link
  is unconfirmed: that the tracker HEAD inject runs before core's cancelling HEAD inject.
- **Source findings:** TX-04
- **Context:** `HarvestEntityEvent` means "this entity is being harvested for its death drops". Plugins cancel it to
  suppress drops from named or tamed mobs, and loggers record it as a death.
- **History:** Introduced in `fe01865886` (2020-08-30). Unchanged on api-14 and api-21.
- **Current behavior:**
  - The `spawnAtLocation(ItemStack, float)` HEAD inject opens `ensureEntityDropTransactionEffect` whenever
    `tracker$dropsTransactor` is null, and stores it on the entity
    (`mixin/tracker/world/entity/EntityMixin_Tracker.java:87-110`). It is closed only at `setRemoved` RETURN
    (`:112-128`), and the field is never reset.
  - Entities that stay alive call `spawnAtLocation` too: chicken eggs, sheep, mooshroom and snow golem shearing,
    turtle scutes, panda slime and leash drops. Because the field is never reset, the first such call in an entity's
    lifetime creates an `EntityPerformingDropsTransaction` with a `HarvestEntityEvent` for a living entity
    (`tx/world/EntityPerformingDropsTransaction.java:124-130`), and later calls create none.
  - The effect stays pushed, so everything logged later in the context nests under it, for example the shears'
    durability or later block changes. Cancelling that Harvest rolls those back.
  - When the entity is finally removed, the stale `close()` pops an effect on a pooled supplier that may have been
    reused (`tx/EffectTransactor.java:52-65`, `tracking/PooledPhaseState.java:40-83`). Suspected: this can strand
    later transactions in a detached effect.
- **Expected behavior:** An entity-drops parent exists only around a death or destruction, and is closed when that
  call returns.
- **Suggested fix (small):** Replace the HEAD inject and the field with a `@WrapMethod` on
  `spawnAtLocation(ItemStack, float)`. Open `ensureEntityDropTransactionEffect` in try-with-resources, and only when
  `isDeadOrDying()` or `isRemoved()`; otherwise the spawn is a plain child of the current effect. Delete
  `tracker$dropsTransactor` and the `setRemoved` close.
- **Dependencies:** Review with EV-52, which uses the same transaction type. The auditors differ there on whether
  `tickDeath` is a real death wrap.
- **Test plan:** In a test context, call `sheep.shear(SoundSource.PLAYERS)` on a live sheep with `EventRecorder` on
  `HarvestEntityEvent`. Assert none was recorded, and that a block change made afterwards in the same context has no
  Harvest in its cause.
- **Verification:** confirmed with corrections; severity high → medium. `tracker$dropsTransactor` is written once and
  never reset (`EntityMixin_Tracker.java:107-108`; no other write in any module). So only the first `spawnAtLocation` in
  an entity's lifetime opens a Harvest effect, and later eggs or shearings drop without one. "Each one creates" should
  read "the first one per entity creates". That narrows the blast radius, hence medium. The stale-close strand stays
  suspected. The same code is on api-14 and api-21.
- **Proposed branch:** `fix/spawn-at-location-drops-effect`

### EV-05: Forge/Neo mining leaks a drops effect; tool damage survives cancel
- **Labels:** `type: bug`, `system: tracker`, `system: platform`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** medium / verified (code; the Forge and Neo `destroyBlock` order was checked) /
  small
- **Source findings:** TX-07, PF-13
- **Disagreement:** PF-13 rated this low/likely. TX-07 rated it medium/verified and adds that on Forge each denied
  ore break spawns XP, which makes ores in a claim an XP farm. I took medium.
- **Context:** On vanilla, invalidating a break also refunds the tool damage, because the inventory change is a child
  of the break (`vanilla/src/mixins/.../ServerPlayerGameModeMixin_Vanilla_Tracker.java:58-70`).
- **History:** `55570ff1cf` (2021-09-10, #3516, "Forge moves itemstack.mine before breaking the block") added the
  `logBlockDrops` call. The Neo copy came in `46fd879eba`. The returned `EffectTransactor` has never been closed; the
  same line 72 is on api-14, api-17 and api-21.
- **Current behavior:**
  - `forge/…/tracker/server/level/ServerPlayerGameModeMixin_Forge_Tracker.java:72` and
    `neo/…/tracker/server/level/ServerPlayerGameModeMixin_Neo_Tracker.java:72` discard the transactor returned by
    `logBlockDrops`, so P's drops effect stays pushed.
  - The tool-damage `pushEffect` at `:76` falls back to P (`tx/TransactionalCaptureSupplier.java:105-110`). The break
    `ChangeBlock` from `removeBlock` is then logged into P's leaked effect. P has no event and is never cancelled.
  - Forge also calls `popExperience` in `destroyBlock` after `playerDestroy` (`FORGE:
    ServerPlayerGameMode.java:280-282`), so the orb lands under P as well. Neo no longer pops XP there.
  - PF-13 notes that the drops are still absorbed by the deep iterator.
- **Expected behavior:** Tool damage and XP are children of the break, as on vanilla.
- **Suggested fix (small):** Don't log P before `mineBlock`. Wrap Forge's and Neo's private
  `removeBlock(BlockPos, boolean)`. After it returns, push `InventoryEffect` onto `transactor.latestChange(world,
  pos)`, and log the inventory change and `broadcastChanges()` inside it (code in TX-07). On Forge, wrap
  `popExperience` the same way. The minimum fix is to close the transactor with try-with-resources.
- **Dependencies:** EV-08 (explicit-parent `pushEffect`). This is also one of EV-02's drops-first paths.
- **Test plan:** Forge/Neo gametest: a player with a full-durability iron pickaxe mines diamond ore, and the listener
  invalidates the break. Assert the ore is restored and the pickaxe has 0 damage; on Forge, also assert no
  `ExperienceOrb`.
- **Verification:** confirmed. `:72` discards the transactor, and the `pushEffect` at `:76` falls back to P through
  `TransactionalCaptureSupplier.java:105-110`. The Neo copy is identical, and api-14 has the same line 72.
- **Proposed branch:** `fix/platform-break-drops-effect`

### EV-06: Merged same-position changes: invalidation cancels only the first
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified (code), likely (runtime scenarios) / small
- **Source findings:** TX-08, EO adj
- **Context:** `/setblock … destroy` (`destroyBlock` then `place`) and plugin code that sets one position twice
  produce two sibling changes there. The API shows them as one `BlockTransaction` with intermediaries, and a
  protection plugin invalidates that one transaction.
- **History:** `4a184689df` (2025-07-23) gave only the first transaction a link to the merged entry ("Only the
  original transaction should perform the cancellation"). The ordering auditor raised the same point independently.
- **Current behavior:**
  - `tx/block/BlockEventBasedTransaction.java:88-101` sets `eventTransaction` only on the first change, and
    `markCancelledTransactions` skips the others (`:130-136`).
  - The world is still restored correctly, because tx1 restores the original last. But tx2's children stand. Example:
    `/setblock` with `destroy` places a carved pumpkin on an iron T. The merged transaction is invalidated, yet the
    golem spawns and the iron is cleared.
  - `latestChanges` points at tx2 (`TransactionalCaptureSupplier.java:128-130`), so notifications from that position
    are never cancelled by cause either.
- **Expected behavior:** Invalidating a merged `BlockTransaction` cancels every change folded into it.
- **Suggested fix (small):** Set `eventTransaction = () -> eventTransactions.get(pos)` on every merged transaction.
  Rollback runs in reverse (`:223-226`), so the final state stays correct.
- **Dependencies:** After EV-01 (same code).
- **Test plan:** In one context call `level.destroyBlock(p, false)`, then `level.setBlock(p, CARVED_PUMPKIN, 3)` on
  top of an iron T, and invalidate the single transaction at p. Assert there is no `IronGolem` and the iron remains.
- **Verification:** confirmed. Only the first merged change gets `eventTransaction`
  (`BlockEventBasedTransaction.java:97-100`), and `markCancelledTransactions` checks only that link (`:132`).
- **Proposed branch:** `fix/tx-merged-position-cancel`

### EV-07: Absorption searches one tree level; nested removals are logged twice
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified (iterator depth), likely (event-level duplication) / medium
- **Source findings:** TX-10
- **Context:** Loggers and protection plugins assume one `BlockTransaction` per changed position. Drop attribution
  needs each drop under its own `ChangeBlock`.
- **History:** `ReverseDeepIterator` has been one level deep since the api-8 port. `17f5f96e56` moved notification
  reactions one level deeper (`NeighborUpdaterMixin_Tracker.java:79`), so any change a target makes in
  `neighborChanged` now sits at depth 2 or more.
- **Current behavior:**
  - `logTransaction` searches `descendingIterator()` from the root tail (`TransactionalCaptureSupplier.java:138-148`).
  - `ReverseDeepIterator` visits only each root's direct children (`tx/ReverseDeepIterator.java:40-79`,
    `GameTransaction.java:186-188, 273-338`); `DeepIterator` has the same limit.
  - The fallback, `ResultingTransactionBySideEffect.addChild`, searches only the current effect's own children
    (`tx/ResultingTransactionBySideEffect.java:52-61`).
  - So a `RemoveBlockEntity` from `OldBlockOnReplaceEffect` (`tx/effect/OldBlockOnReplaceEffect.java:59-63`) at
    depth 2 is not absorbed into the `ChangeBlock` that already queued it (`ChangeBlock.acceptTileRemoval`,
    `:139-152`). The position shows up again as a MODIFY in a child `All`.
  - A nested `destroyBlock`'s P stays standalone, so its drops have no `ChangeBlock` parent: no `BLOCK_TARGET` and no
    Destruct. Example: a comparator on a block the player breaks; the comparator is removed in
    `DiodeBlock.neighborChanged` at depth 2.
- **Expected behavior:** An absorbable transaction first looks at its own ancestors.
- **Suggested fix (medium):** Keep a stack of (effect, parent transaction) in the supplier; `EffectTransactor`
  already holds `parent`. In `logTransaction`, try the absorber along the current effect's parent chain, innermost
  first, before the root scan.
- **Dependencies:** After EV-01 and EV-02.
- **Test plan:** Stone with a comparator on top, which the player breaks. Assert the comparator's position appears
  exactly once across the context's `ChangeBlockEvent.All` events, and that the comparator drop's spawn has the
  comparator snapshot as root.
- **Verification:** confirmed (iterator depth). `ReverseChildIterator` walks each side effect's own list and never
  descends into its children (`GameTransaction.java:273-338`).
- **Proposed branch:** `fix/tx-absorb-by-ancestor`

### EV-08: Effects pushed without a parent attach to the last transaction
- **Labels:** `type: bug`, `system: tracker`, `system: inventory`, `platform: all`
- **Severity / confidence / scale:** low / likely / small
- **Source findings:** TX-13, EO adj, PF adj, MT (TODO table)
- **Context:** This is the same class of bug that `3be5556ef8` and `3443fef307` (2025) fixed for `logBlockDrops`:
  `pushEffect` without an explicit parent falls back to whatever transaction is the tail
  (`tx/TransactionalCaptureSupplier.java:105-110`).
- **Current behavior:**
  - `logPlayerInventoryChangeWithEffect` logs a `PlayerInventoryTransaction` and then calls `pushEffect` with no
    parent (`TransactionSink.java:357-361`).
  - When that transaction is absorbed by an earlier one for the same player (`PlayerInventoryTransaction.java:79-92`,
    for example inside `handleUseItem` on `setItemSlot`), the effect lands on the tail. For a bucket, the tail is the
    water `ChangeBlock`, so later captures are rolled back if only the water is denied.
  - `Objects.requireNonNull(this.tail)` inside `orElse` is evaluated eagerly.
  - In `useItemOn` the hand-inventory change is likewise pushed under the tail
    (`mixin/tracker/server/level/ServerPlayerGameModeMixin_Tracker.java:150-162, 199-211`, "TODO: API 14 composite
    event"). Parent and child swap depending on whether the transactor was empty (PF adj).
  - Likely (EO adj; the bytecode order was confirmed by the verification pass): flint and steel on TNT logs the
    PrimedTnt spawn before the TNT removal and as its sibling, so cancelling the `All` restores the TNT while the
    primed TNT stays.
- **Disagreement:** The migration auditor marks the `useItemOn` TODO "resolved later on api-14, api-12 behaviour
  acceptable". The ordering and platform auditors flag the swap and the TNT case as suspected defects. The TNT
  gametest below decides it.
- **Suggested fix (small):** Return the absorber from `logTransaction`, or give `AbsorbingFlowStep.absorbChildren` a
  default that pushes on it, and use it in `logPlayerInventoryChangeWithEffect`, mirroring
  `ChangeBlock.absorbBlockDropsPreparationChildren` (`tx/block/ChangeBlock.java:201-204`). Use `orElseGet`. In
  `useItemOn`, push onto an explicit parent (the placement's `latestChange`), never the implicit tail. For TNT, move
  the PrimedTnt spawn under the TNT removal once it is logged, as EV-02's main fix does for drops. A cause link alone
  is not enough here (see Verification).
- **Dependencies:** EV-02's move-under-removal mechanism, for the TNT part.
- **Test plan:** Use a water bucket on a protected spot and invalidate only the water placement; assert the bucket's
  `ChangeInventoryEvent` was posted and not rolled back. Use flint and steel on TNT with `All` cancelled; assert the
  TNT block is back and no `PrimedTnt` exists.
- **Verification:** confirmed with corrections. The TNT case moves from suspected to likely: `TntBlock.useItemOn` calls
  `explode` (bytecode 41) before `setBlock` (55), so the PrimedTnt spawn is logged first, as a sibling. `TntBlockMixin`,
  which would gate the ignition, is unregistered (EV-48). The `useItemOn` citations (`:150-162, 199-211`) are correct.
  Fix correction: the original "R1 cause link" fix for TNT cannot work. The spawn's batch is posted before the
  removal's `All`, and `cancelIfCauseCancelled` is only consulted for batches after a cancel
  (`TransactionalCaptureSupplier.java:193-195`). The spawn has to move under the removal instead, which keeps the
  invariant. EV-02's smaller variant and EV-03 are not affected: their spawns are posted after the parent `All`.
- **Proposed branch:** `fix/tx-explicit-effect-parent`

### EV-09: Transactions in a batch that yields no event are never restored
- **Labels:** `type: regression`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** TX-11
- **History:** Regressed by `02f45e8f0b` (2024-09-27) and `c3daf7d7ae` (2024-10-10), which filtered
  `PrepareBlockDrops` and `AddBlockEvent` out of `ChangeBlockEvent.All`.
- **Current behavior:** A batch made only of these transactions makes `generateEvent` return empty
  (`tx/block/BlockEventBasedTransaction.java:103-105`), so no `EventByTransaction` is added
  (`TransactionalCaptureSupplier.java:316-325`). The rollback loop restores only listed batches (`:218-229`), so
  `AddBlockEventTransaction.restore` (`tx/block/AddBlockEventTransaction.java:86-89`) never runs, and a queued block
  event fires after its cause was rolled back. Vanilla pistons re-check power, which limits the impact; mod blocks
  that queue block events without a state change are fully affected.
- **Expected behavior:** Every cancelled transaction gets `restore` called.
- **Suggested fix (small):** Record event-less batches too, as an `EventByTransaction` with a null event or in a
  parallel list.
- **Test plan:** A test-only block whose `neighborChanged` queues `level.blockEvent` and counts `triggerEvent`. Flip
  an adjacent lever and invalidate the lever's transaction. Assert `triggerEvent` did not run on the next tick.
- **Verification:** confirmed. `AddBlockEventTransaction.actualBlockTransaction()` returns false (`:57-58`), so a batch
  of only block events yields no event and never reaches the restore loop.
- **Proposed branch:** `fix/tx-restore-eventless-batches`

### EV-10: World pipeline checks same block where vanilla checks same state
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** low / verified (difference), suspected (gameplay impact) / small
- **Source findings:** TX-12
- **History:** `CheckBlockPostPlacementIsSameEffect` has been in the world pipeline since `286efc6752` (2020-08-08).
  `813f52a003` (2025-01-12, "update block change pipeline to match engine") left it as it was.
- **Current behavior:** The effect passes when `currentState.is(newState.getBlock())`
  (`ServerLevelMixin_Tracker.java:404-415`, `tx/effect/CheckBlockPostPlacementIsSameEffect.java:43-55`). Vanilla
  `Level.setBlock` requires the state to be identical (bytecode 75, `if_acmpne 252`). So after `onPlace` re-sets the
  state, as redstone wire does, Sponge still runs `NotifyNeighborSideEffect` and `UpdateConnectingBlocksEffect` with
  a stale state.
- **Suggested fix (small):** A world-specific effect that returns `EffectResult(newState, true)` unless
  `chunk.getBlockState(pos) == newState`.
- **Test plan:** `setBlock(pos, wire, 3)` next to a redstone block. Assert no `NotifyNeighborBlockEvent` ticket has
  the power-0 wire as its notifier state.
- **Verification:** confirmed (the difference); gameplay impact still suspected. `CheckBlockPostPlacementIsSameEffect`
  mirrors `LevelChunk.setBlockState`'s `.is(block)` check and is reused in the world pipeline
  (`ServerLevelMixin_Tracker.java:410`). Vanilla `Level.setBlock` compares identity (bytecode 72-75, `if_acmpne 252`).
- **Proposed branch:** `fix/world-pipeline-same-state`

### EV-11: XP orb merging changes an existing orb outside any transaction
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** TX-14
- **Current behavior:** `ExperienceOrb.award` first calls `tryMergeToExisting`, which raises an existing orb's
  `count` with a plain field write (bytecode 72, 78). No `SpawnEntityTransaction` is logged, so the XP from a denied
  break or kill survives in the old orb. The merge happens at random (`nextInt(40)` by entity id).
- **Suggested fix (small):** In tracked contexts, redirect `tryMergeToExisting` inside `award` to return false. The
  new orb is then captured, and vanilla merges orbs later in `ExperienceOrb.tick` anyway.
- **Test plan:** Put an orb of value 3 nearby. In a tracked context with the spawn cancelled, call `award(level, pos,
  3)` 200 times, then assert the existing orb's `count` is unchanged.
- **Verification:** confirmed. `ExperienceOrb.award` calls `tryMergeToExisting` (16) before `addFreshEntity` (44), and
  the merge writes `count` (72) and `age` (78). No mixin touches it.
- **Proposed branch:** `fix/xp-orb-merge-capture`

## Theme 2: Captured changes that never become events

The world change has already happened by the time a phase unwinds. If the phase never processes its captures, the
change stands with no event, and plugins cannot see it or roll it back. `PhaseContext.notAllCapturesProcessed` is
hard-coded to `false` (`tracking/PhaseContext.java:191-194`), so nothing reports the loss.

### EV-12: COLLISION and DELAYED_TASK capture changes but never unwind them
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** high / verified (COLLISION, and the empty DELAYED_TASK unwind), likely (impact on
  Forge/Neo mod packet handlers) / small
- **Source findings:** TX-06
- **Context:** Mob farms kill by entity cramming, and drop limiters, economy kill rewards and loggers expect drop and
  harvest events for those deaths. Forge and Neo mods apply world edits from packet handlers through `server.execute`
  and `enqueueWork`, and protection plugins need `ChangeBlockEvent`s for them.
- **History:** `EntityCollisionState` has had no `unwind` since it was added (`8299bf2ca3`, 2020-04-30, #2453).
  `DelayedTaskPhaseState.unwind` has been empty since `f558a5eb15` (2020-12-01); `49fe76a0fb` and `89982a0545` (2025)
  touched it without adding processing.
- **Current behavior:**
  - `LivingEntity.pushEntities` runs in `EntityPhase.State.COLLISION`
    (`mixin/tracker/world/entity/LivingEntityMixin_Tracker.java:149-165`). That includes cramming,
    `hurt(cramming(), 6)`, which leads to `die`, loot and XP, all of it logged.
  - `EntityCollisionState` inherits the empty `EntityPhaseState.unwind`
    (`tracking/phase/entity/EntityCollisionState.java:29-40`, `EntityPhaseState.java:37-39`).
  - Every `MinecraftServer.doRunTask` task runs in `DELAYED_TASK`
    (`mixin/tracker/server/MinecraftServerMixin_Tracker.java:109-118`), and its `unwind` is empty
    (`tracking/phase/plugin/DelayedTaskPhaseState.java:62-64`).
  - The changes are already applied, and spawned entities were added after only `SpawnEntityEvent.Pre`.
- **Expected behavior:** Every state that allows block or entity tracking processes its captures.
- **Suggested fix (small):** Give both states an `unwind` that calls `TrackingUtil.processBlockCaptures(context)`, and
  do the same in the `EntityPhaseState` base with explicit opt-outs. Implement `notAllCapturesProcessed` as
  `transactor != null && !transactor.isEmpty()` after unwind, with `processTransactions` clearing the head, so a
  future empty `unwind` is reported.
- **Dependencies:** None. The `notAllCapturesProcessed` part is the detection tool for EV-13 and EV-14; land it
  first (R2).
- **Test plan:** Put 25 cows in a 1×1 pen with `maxEntityCramming=24` and run 200 ticks; assert a Harvest or
  Destruct event for every death. Separately, `server.execute(() -> level.setBlock(pos, STONE, 3))` and assert that
  `ChangeBlockEvent.All` fires.
- **Verification:** confirmed with corrections. Both unwinds are empty here, on api-14 and on api-21. Correction: packet
  handling is not affected. Vanilla packets also run as `doRunTask` tasks, but `PacketUtilsMixin_Tracker.java:52` opens
  a packet phase inside the task, so their captures are processed. The DELAYED_TASK loss applies to non-packet tasks:
  mod `server.execute`/`enqueueWork`, and vanilla async completions. The COLLISION loss covers every cramming death, so
  the high rating stands.
- **Proposed branch:** `fix/unwind-collision-delayed-task`

### EV-13: The unwinding context drops everything captured into it
- **Labels:** `type: regression`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified (code path), likely (triggers) / medium
- **Source findings:** EO-03, MT-07, CT adj
- **Context:** While a phase unwinds, `completePhase` pushes `GeneralPhase.Post.UNWINDING`
  (`tracking/UnwindingPhaseContext.java:42-49`). All event posting and post-processing then runs with it current:
  `postProcessEvent`, `restore`, and `createAndProcessPostEvents` → `postBlockTransactionApplication`.
- **History:** Until 2020-08 the unwinding state processed its own captures, block captures first and then
  `callSpawnEntity`, as stable-7 did. `c56eb19c63` (2020-08-02) and `e445c2b40a` (2020-08-23) deleted that and left
  `// TODO - figure out what goes here`, and `b522257732` (2020-12) and `627e32d5f3` (2021-08) reshaped the code
  around it. It is the same on api-14 and api-21. #2032 is the old symptom.
- **Current behavior:**
  - `tracking/UnwindingState.java:79-89` checks the transactor of the context being unwound, which was already
    processed, and prints. It never processes its own. `PhaseContext.close` → `reset()` then discards it
    (`PhaseContext.java:336`).
  - Confirmed trigger: on a BREAK, `EntityTickPhaseState.postBlockTransactionApplication`
    (`tracking/phase/tick/EntityTickPhaseState.java:126-170`, called from `tx/type/BlockTransactionType.java:88`)
    drops item frames through `ItemFrameAccessor.invoker$dropItem` (`:165`).
  - That fires `DropItemEvent.Pre`, `ConstructEntityEvent.Pre` and `SpawnEntityEvent.Pre`, then logs the spawn into
    the unwinding transactor. No `SpawnEntityEvent` follows, and an ERROR is logged.
  - It happens when a wither, ravager, dragon or door-breaking zombie breaks a block that has an item frame on it.
  - `TransactionSink.java:321-323` also drops player-inventory slot changes during unwinding, on purpose.
- **Disagreement:** MT-07's main example is a plugin listener calling `world.spawnEntity`. EO-03 says listeners get
  their own phase. **Compiler check** supports EO-03: `UnwindingState` doesn't override `allowsEventListener`, which
  defaults to true (`tracking/IPhaseState.java:310`). `SpongeEventManager.post` switches each listener into
  `GENERAL_LISTENER` (`common/event/manager/SpongeEventManager.java:367-383, 391-404`), and
  `EventListenerPhaseState.unwind` processes its captures
  (`tracking/phase/plugin/EventListenerPhaseState.java:38-40`). So listener spawns are probably processed. MT-07's
  test is cheap and should still run.
- **Expected behavior:** Whatever is logged while unwinding is processed when the unwinding context closes, as a
  child batch under the unwinding phase's cause.
- **Suggested fix (medium):**
  - In `UnwindingState.unwind`, run `TrackingUtil.processBlockCaptures(context)` on its own context, with a depth
    guard (`PhasePrinter.checkMaxBlockProcessingDepth`). Delete the wrong-transactor print.
  - Separately, drop the 1.12-era item-frame hack: in 1.21 `HangingEntity.tick` checks `survives()` in its own tracked
    tick.
  - Longer term, post-event hooks should not mutate the world.
- **Dependencies:** EV-12 (`notAllCapturesProcessed`, for detection).
- **Test plan:** `UnwindGameTests.itemFrameDropOnEntityBreak`: an item frame holding an item on stone. Call
  `destroyBlock` inside an armor stand's `EntityTickContext` and close it. Assert every `ItemEntity` appears in a
  `SpawnEntityEvent`; today there are 2 Pre events and 0 SpawnEntityEvents. Also run MT-07's listener test: spawn an
  entity from a `ChangeBlockEvent.All` listener during a scheduled-tick change, and assert a `SpawnEntityEvent`.
- **Verification:** confirmed. `UnwindingState.unwind` only prints (`:79-89`), and
  `EntityTickPhaseState.postBlockTransactionApplication` drops the frame item at `:165`.
- **Proposed branch:** `fix/unwinding-captures`

### EV-14: A leaked phase makes completePhase discard the enclosing captures
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified (code path), likely (triggers) / medium
- **Source findings:** EO-06
- **History:** The mismatch branch dates from api-8. Since `49fe76a0fb` and `89982a0545` (2025-02), every plugin
  `pushCauseFrame()` pushes an implicit PLUGIN phase (`tracking/PhaseTracker.java:602-604, 870-872`), so a plugin
  that forgets to close a frame, a common bug, leaks a phase.
  Three tracker phases are opened and closed by separate injects with no try/finally, and leak if an exception escapes
  between them: WEATHER (`ServerLevelMixin_Tracker.java:196-223`), chunk post-process
  (`LevelChunkMixin_Tracker.java:166-186`), and chunk full-load (`ChunkStatusTasksMixin_Tracker.java:50-98`).
- **Current behavior:** When the top of the stack has a different state from the closing context,
  `PhaseTracker.completePhase:373-380` pops the top without unwinding it and returns. When the top has the same state,
  as a leaked implicit PLUGIN context inside a PLUGIN context does, the check passes and the leaked top is unwound and
  popped in place of the closing context. In both cases `PhaseContext.close` (`:316-341`) then `reset()`s the closing
  context and returns it to the pool while it is still on the stack (`:339`), and the closing context's changes
  stand with no events. The pooled object can be handed out again while still on the stack, and `ensureEmpty`
  (`PhaseTracker.java:443-451`) cleans up only at the end of the tick.
- **Expected behavior:** Contexts above the one being closed were opened within it. They are unwound top-down, and
  then it closes normally, as `popCauseFrame` already does for corrupted frames (`PhaseTracker.java:609-640`).
- **Suggested fix (medium):** In `completePhase`, compare the top against the closing context itself, not its state.
  If the context is on the stack below the top, close each context above it, unwinding each, until it is on top,
  then proceed. If it isn't on the stack at all, print and return without `reset()`. Have `close()` check that the
  pop happened before releasing to the pool. Convert the inject-pair phases to `@WrapMethod`/`@WrapOperation` with
  try-with-resources.
- **Test plan:** `PhaseStackGameTests.leakedFrameDoesNotEatOuterEvents`: inside a PLUGIN context, set a block, call
  `pushCauseFrame()` without closing it, then close the outer context. Assert `ChangeBlockEvent.All` fired for the
  block.
- **Verification:** confirmed with corrections. `completePhase` compares states, not contexts (`PhaseTracker.java:373`).
  The implicit context that a leaked `pushCauseFrame()` opens is a PLUGIN context, so inside a PLUGIN context the states
  match and nothing is printed. The leaked top is then unwound in place of the closing context and popped, and `close()`
  resets the closing context while it is still on the stack. The test plan's PLUGIN-in-PLUGIN case exercises that path,
  not the mismatch branch. The fix should compare context identity, not state.
- **Proposed branch:** `fix/phase-stack-leak-recovery`

## Theme 3: Creator/notifier storage and propagation

How it works: each `LevelChunk` keeps a short-keyed and an int-keyed map from packed position to a `PlayerTracker`.
The tracker holds two indexes into the world's UUID table in `PrimaryLevelData`, and both maps are written to chunk
NBT under `SpongeData`. Entities, block entities and ticks carry the UUIDs through `CreatorTrackedBridge`. Phases put
them into the cause as `EventContextKeys.CREATOR`/`NOTIFIER`. Three per-phase hooks write them back into the world,
and all three are no-ops by default: `postBlockTransactionApplication`, `associateNeighborStateNotifier` and
`appendNotifierPreBlockTick`/`appendContextPreExplosion`. Protection, logging and rollback plugins depend on these
values to decide who owns what. Fixes already on this branch (`22bfd6833f`, `8f965bfadb`, `bced6ccb58`, `baff03836c`)
are not re-reported.

### EV-15: Tracked block positions below Y=0 share entries with Y+256
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** high / verified / medium
- **Source findings:** ON-02
- **Context:** Protection plugins ask a location who created it, so a wrong answer grants or denies the wrong player.
  Since 1.18 the default overworld spans Y -64 to 319.
- **History:** The short/int split dates from stable-7, when Y was 0 to 255. `5ce8e0dc32` (2021-07-04) carried it
  over unchanged, and nobody revisited it for the 1.18 height change. It is still present on api-14, api-16 and
  api-21.
- **Current behavior:**
  - `impl$setTrackedUUID` sends every Y ≤ 255 to the short map
    (`mixin/core/world/level/chunk/LevelChunkMixin.java:269-272`).
  - `Constants.Sponge.blockPosToShort` keeps only `Y & 0xFF` (`common/util/Constants.java:187-192, 451-456`), so
    Y -64..-1 alias Y 192..255. This happens in memory and in chunk NBT (`ChunkSerializerMixin_Tracker.java:66,
    119-121`), and reads take the same path (`LevelChunkMixin.java:220-236`).
  - A block entity at Y=226 inherits the Y=-30 placer on every chunk load (`LevelChunkMixin_Tracker.java:197-203`).
  - The invalid-UUID cleanup chooses its map with `key <= Short.MAX_VALUE` (`LevelChunkMixin.java:294-298`), so it
    can delete an unrelated short entry.
- **Expected behavior:** One entry per block position across the whole build height.
- **Suggested fix (medium):** Use one `Int2ObjectOpenHashMap<PlayerTracker>` keyed by
  `(x & 15) | (z & 15) << 4 | (y - minBuildHeight) << 8`, and persist it under a new tag such as `lpos`. Keep
  reading legacy `pos` as Y 0..255 and `ipos` as before. Legacy `pos` entries written since 1.18 for negative Y can't
  be told apart from their Y+256 twin; either document that, or drop them in 1.18+ chunks when the twin position is
  air. Fix the cleanup to remove from the map the key came from.
- **Dependencies:** One storage PR with EV-25 and EV-27.
- **Test plan:** Set a creator at `(x, -30, z)` and assert `(x, 226, z)` reports none. Add a
  `ChunkSerializer.write`/`read` round trip.
- **Verification:** confirmed. `blockPosToShort` masks Y with `0xFF`, writes send every Y ≤ 255 to the short map, and
  reads check the int map first, which never holds Y ≤ 255. Unchanged on api-14 and api-21. The cleanup aliasing also
  hits int keys for Y 256..2047 where z & 15 == 0, since those keys are ≤ `Short.MAX_VALUE`.
- **Proposed branch:** `fix/tracker-chunk-storage`

### EV-16: Interacting with an entity makes the player its creator
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** high / verified / small
- **Source findings:** ON-03, CT adj
- **Context:** Protection plugins treat an entity's creator as its owner: armor stands, item frames, boats,
  minecarts, spawned or bred animals. Any other player who right-clicks one takes it over.
- **History:** stable-7 marked the interacting player as the notifier. `c85c4891d0` (2019-06-21) rewrote the check
  so that the owner is set in the branch that always runs and the notifier only in a dead branch. api-8 ported it as
  `tracker$setTrackedUUID(CREATOR, …)`, and `f1d4fe2fb5` only renamed it. Related: #3463.
- **Current behavior:**
  - INTERACT and INTERACT_AT map to `INTERACT_ENTITY` and `INTERACT_AT_ENTITY`
    (`tracking/phase/packet/PacketPhase.java:284-292`).
  - Their `unwind` sets the target's CREATOR to the player before the captures are processed
    (`tracking/phase/packet/player/InteractEntityPacketState.java:71-85`, `InteractAtEntityPacketState.java:69-86`).
  - Every entity is a `CreatorTrackedBridge` (`mixin/tracker/CreatorTrackedMixin_Tracker.java:43`), so the NOTIFIER
    `else` is dead.
  - Any interaction that records a transaction rewrites the creator: trading, feeding, shearing, leashing, name tags,
    dyeing, opening chest boats, equipping armor stands. It does so even when a plugin cancels those events.
- **Expected behavior:** Interacting makes the player the entity's notifier, only when the interaction happened, and
  leaves the creator alone.
- **Suggested fix (small):** Set NOTIFIER from the `InteractEntityEvent.Secondary` success path
  (`mixin/core/server/network/ServerGamePacketListenerImpl_1Mixin.java:69-82`). Don't gate it on
  `processBlockCaptures` returning true: that is false whenever any child event was cancelled, so an unrelated child
  cancel would undo the parent's attribution. Delete the dead `else`.
- **Test plan:** A sheep with creator A; player B shears it through `PacketPhaseUtil.onProcessPacket` with a
  `ServerboundInteractPacket`. Assert creator is still A and notifier is B. In a variant, cancel the shearing's
  `DropItemEvent` and assert the creator is still A.
- **Verification:** confirmed with corrections. The unwind runs only when something was captured
  (`UnwindingPhaseContext.java:43`), and the code is the same on api-14 and api-21. Fix note: prefer the
  `InteractEntityEvent.Secondary` success path. `processBlockCaptures` returns false when any child event was cancelled,
  so gating on it would let an unrelated child cancel undo the parent interaction's notifier write.
- **Proposed branch:** `fix/interact-entity-notifier`

### EV-17: Explosions after the first lose their creator and notifier (pooling)
- **Labels:** `type: regression`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** high / verified / small
- **Source findings:** ON-04, CT adj
- **Context:** TNT chains, end crystals, beds and respawn anchors are classic griefing tools. Protection plugins
  attribute each hop of a chain through the creator the previous explosion handed to what it spawned.
- **History:** `ExplosionState` seeds its context from the triggering phase in `createNewContext` (`7422be0a56`,
  2017). `1700f27c9c` (2019-08-29) pooled phase contexts, which calls `createNewContext` only when the pool is empty,
  so the seeding stopped for reused contexts.
- **Current behavior:**
  - `ExplosionState#createNewContext` is the only caller of `populateFromCurrentState`
    (`tracking/phase/general/ExplosionState.java:73-76`, `ExplosionContext.java:45-49`).
  - `PooledPhaseState#createPhaseContext` returns cached contexts (`tracking/PooledPhaseState.java:38-60`), and
    `close()` resets their creator and notifier (`PhaseContext.java:336-348`). Both explosion entry points use the
    pool (`mixin/core/server/level/ServerLevelMixin.java:270-272`, `SCEF:645-649`).
  - From the second explosion on, a PrimedTnt from `TntBlock#wasExploded` gets no creator
    (`SpawnEntityTransaction.java:134-144`), and the next hop has none at all.
  - Even fresh contexts get nothing when the trigger is a player interaction, a packet, a dispenser or another
    explosion. Only entity, location-based and player ticks implement `appendContextPreExplosion`
    (`IPhaseState.java:254-256`; overrides in `EntityTickPhaseState.java:174-179`,
    `LocationBasedTickPhaseState.java:115-121` and `PlayerTickPhaseState.java:60-67`).
  - Events still inherit `CREATOR` from the parent cause frame. What is lost is the context value that everything
    spawned or scheduled inside the explosion is attributed from.
- **Expected behavior:** Every explosion context carries the creator/notifier of what triggered it.
- **Suggested fix (small):** Call `populateFromCurrentState()` from `ExplosionContext#explosion(...)`, which both call
  sites call before `buildAndSwitch`, and drop it from `createNewContext`. Give
  `IPhaseState#appendContextPreExplosion` a default that copies creator and notifier, and remove the `TickPhaseState`
  no-op (`TickPhaseState.java:54-57`).
- **Test plan:** Warm the pool with one explosion. Then place two adjacent TNT blocks next to a PrimedTnt with
  creator A and fuse 1. Assert the chained PrimedTnt entities carry creator A.
- **Verification:** confirmed. `ExplosionState` extends `GeneralState`, a `PooledPhaseState`, and `createNewContext` is
  the only `populateFromCurrentState` caller on api-12, api-14 and api-21.
- **Proposed branch:** `fix/explosion-context-owner`

### EV-18: Creator/notifier recording is opt-in per phase and wrong where done
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** ON-06, ON-07 (the overwrite half), ON-08
- **Context:** These cases break the attribution chain today:
  - sand that falls and lands, blocks endermen place, and snow golem trails
  - fire from Channeling lightning, fire charges or flaming arrows
  - redstone started by an arrow-pressed button
  - water, lava, fire, shulker boxes or pumpkins placed by a dispenser
  - fire placed by an explosion, and Frost Walker ice
  - blocks pushed by pistons, and blocks grown by random ticks
- **History:** The hooks were opt-in on stable-7 too. But stable-7's `ChunkMixin#setBlockState` gave the current
  phase's owner to any position that got a new tile entity, and the new pipeline dropped that (`72e55ed0f9`,
  `4ad83f39c2`). The block-event and location-tick bodies are stable-7's. `8f965bfadb` on this branch fixed only bone
  meal and sapling growth.
- **Current behavior:**
  1. **Opt-in.**
     - `postBlockTransactionApplication` exists only in `PlayerInteractPhase`, `CommandState`, `PacketCommandState`,
       `PlaceBlockPacketState`, `UseItemPacketState`, `LocationBasedTickPhaseState`, `BlockEventTickPhaseState` and
       `GrowablePhaseState`. `EntityTickPhaseState` handles only item frames
       (`tracking/phase/tick/EntityTickPhaseState.java:125-171`).
     - `associateNeighborStateNotifier` is a no-op in the `TickPhaseState` base (`TickPhaseState.java:43-47`).
       Entity, player, world, server and weather ticks inherit it. Block, fluid and block-entity ticks
       (`LocationBasedTickPhaseState`) and block events override it.
     - DISPENSE (`DispensePhaseState.java:44-73`, `BlockPhaseState.java:36-68`) and `ExplosionState` (`:50-111`)
       have neither hook.
     - Ticks these phases schedule still carry the creator (`mixin/core/world/ticks/LevelChunkTicksMixin.java:64-72`).
       So the first block placed is unowned, while the fire or water spreading from it is owned.
  2. **Block events (pistons).** `BlockEventTickPhaseState#postBlockTransactionApplication`
     (`tracking/phase/tick/BlockEventTickPhaseState.java:93-107`) ignores the event's user, even though that user is
     copied into the context (`TrackingUtil.java:329-336`). For each position it writes back the position's own
     creator as CREATOR, which also resets the notifier index (`LevelChunkMixin.java:210-214`). Every position a
     piston touches ends up with its stale creator as notifier, and the piston's trigger is never recorded.
  3. **Tick phases.** `LocationBasedTickPhaseState#postBlockTransactionApplication` (`:123-151`) has three faults:
     - Everything is nested in `applyNotifierIfAvailable`, so creator-only contexts such as entity-scheduled ticks
       (`LevelChunkTicksMixin.java:69-70`) record nothing.
     - Only PLACE gets a creator, but `BlockTickPhaseState` classifies cane, cactus, stems, chorus and every
       `BonemealableBlock` as GROW (`BlockTickPhaseState.java:65-91`).
     - It writes the notifier before the creator, and the CREATOR write resets the notifier.
- **Expected behavior:** Any phase with a creator or notifier records it, unless it explicitly opts out (generation,
  restoring).
  - On PLACE or GROW, the creator is written if the position has none.
  - The notifier is written independently of the creator.
  - Neither write overwrites the other.
- **Suggested fix (medium):** Move the logic into the `IPhaseState` defaults, the one place every caller goes
  through.
  - Default `postBlockTransactionApplication`: write the creator first (PLACE/GROW, only if present and the position
    has none), then the notifier if present.
  - Default `associateNeighborStateNotifier`: the context notifier, else the creator.
  - Delete the matching overrides in `LocationBasedTickPhaseState`, `BlockEventTickPhaseState` and
    `GrowablePhaseState`. Make `TickPhaseState` and `GeneralGenerationPhaseState` explicit opt-outs only where
    intended. Keep `EntityTickPhaseState`'s hanging-entity logic, calling `super`.
  - If this is deferred, at least reorder and un-nest the two `LocationBasedTickPhaseState` calls and add GROW.
- **Dependencies:** EV-35 (it revives `PlayerInteractPhase`'s forwarding of these hooks). EV-19, EV-20, EV-22 and
  EV-23 build on this.
- **Test plan:**
  - Sand with creator A, support broken by B: the landed sand has a creator.
  - A dispenser with creator A and a water bucket: the water source has creator A.
  - Fire whose scheduled tick has creator A and no notifier: the spread fire has creator A.
  - Sugar cane with creator A and notifier B grows: the new top block has creator A and notifier B.
  - `PistonGameTests.STICKY` powered by player P: the moved block's notifier is P.
- **Verification:** confirmed with corrections (the opt-in and tick-phase parts were re-read).
  `associateNeighborStateNotifier` is a no-op in the `TickPhaseState` base, not in every tick phase:
  `LocationBasedTickPhaseState` (`:77-84`) and `BlockEventTickPhaseState` (`:82-90`) override it, as EV-21 lists.
  Entity, player, world, server and weather ticks inherit the no-op. DISPENSE and EXPLOSION have no
  `postBlockTransactionApplication`, and the nesting and order in `LocationBasedTickPhaseState` (`:129-146`) are as
  described.
- **Proposed branch:** `fix/owner-recording-defaults`

### EV-19: Random ticks carry no creator or notifier
- **Labels:** `type: regression`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** ON-05 (random-tick part)
- **Context:** Protection plugins need cases like "the planter's sugar cane grew into my claim" or "the planter's
  vines spread", and loggers attribute growth.
- **History:** stable-7 ran random ticks outside any tick phase, so the default `appendNotifierPreBlockTick` read the
  chunk. `4a68ea2500` (2020-01-18) wrapped the world tick in WORLD_TICK, a `TickPhaseState` whose override is empty.
  `8f965bfadb` works around it for saplings only (`GrowablePhaseContext.java:87-90`).
- **Current behavior:** Random ticks reach `TrackingUtil.randomTickBlock` (`ServerLevelMixin_Tracker.java:176-183`),
  which asks WORLD_TICK to seed the tick (`TrackingUtil.java:263-267`). `WorldTickState` (`WorldTickState.java:41`)
  inherits the empty `TickPhaseState.appendNotifierPreBlockTick` (`:49-52`) instead of the chunk lookup in the
  default (`IPhaseState.java:267-274`). The same holds for `randomTickFluid` (`TrackingUtil.java:307-309`).
  Affected: cane, cactus, bamboo, kelp, vines, stems, chorus, grass and mycelium spread, budding amethyst, dripstone,
  copper, farmland, leaf decay and turtle eggs.
- **Expected behavior:** A random tick is attributed to the block's stored creator/notifier.
- **Suggested fix (small):** Seed from the chunk directly in `randomTickBlock`/`randomTickFluid`, passing the
  `LevelChunk` from `tickChunk`. Skip the lookups when both tracker maps are empty, because random ticks are hot.
  That makes the `GrowablePhaseContext` fallback unnecessary.
- **Dependencies:** EV-15 (positions below Y=0). EV-42 (the TickBlockEvent half).
- **Test plan:** Sugar cane on sand next to water, with creator A. Call `randomTickBlock` inside WORLD_TICK until it
  grows, and assert the `ChangeBlockEvent.All` has `CREATOR == A`.
- **Proposed branch:** `fix/random-tick-owner`

### EV-20: Creators are never cleared, so new blocks inherit old owners
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** ON-09
- **Context:** An owner check on "who created this block" only means something if the entry describes the block that
  is there now.
- **History:** stable-7 never cleared entries either, except for invalid UUIDs. The impact grew because fewer phases
  overwrite stale entries now (EV-18).
- **Current behavior:**
  - Breaking a block writes only a NOTIFIER (`TrackingUtil#associateTrackerToTarget`, `TrackingUtil.java:420-432`).
    Nothing in `LevelChunkMixin` removes entries, except the invalid-UUID path (`:290-299`).
  - Any later change that records no creator inherits the old one: falling blocks, spring water, and the EV-18 phases.
  - New block entities copy the stale entry when they are added (`LevelChunkMixin_Tracker.java:197-203`).
  - It also skews `8f965bfadb`'s growth rule (`GrowablePhaseState.java:79-93`): a leaf grown into a position where
    someone once had a block keeps that player as its creator.
  - Entries for air pile up in memory and in NBT.
- **Expected behavior:** BREAK clears the position's creator, the notifier becomes the breaker, and a fully cleared
  entry is removed.
- **Suggested fix (medium):** In `BlockTransactionType#consumeEventsAndMarker` (`tx/type/BlockTransactionType.java:88`),
  clear the creator for BREAK receipts before the phase hook runs. Remove the entry when both indexes are -1 (save
  already skips such entries, `ChunkSerializerMixin_Tracker.java:76-78`). Leave MODIFY alone.
- **Dependencies:** EV-18, so that placing phases write a fresh creator.
- **Test plan:** A places stone and B breaks it. A falling sand with no creator then lands there; assert its creator
  isn't A.
- **Proposed branch:** `fix/owner-clear-on-break`

### EV-21: Neighbor notifier is written before, and kept after, a cancel
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** ON-11
- **Context:** Protection plugins cancel `NotifyNeighborBlockEvent` to stop redstone crossing a claim border. The
  notifier written on the protected side should not survive that cancel.
- **History:** The eager call predates `b522257732` (2020-12-01). `08be843b74` (2024-06-08) moved it into
  `NeighborUpdaterMixin_Tracker` ahead of the transaction. `17f5f96e56` (2026-10-14) made the notification the parent
  of the target's reaction but left the association outside it.
- **Current behavior:**
  - `tracker$wrapNeighborUpdateInSideEffect` calls `associateNeighborStateNotifier` (`:78`) before it logs the
    notification (`mixin/tracker/world/level/redstone/NeighborUpdaterMixin_Tracker.java:58-82`).
  - The implementations write the chunk directly (`PacketState.java:79-85`, `PlayerInteractPhase.java:76-90`,
    `LocationBasedTickPhaseState.java:77-84`, `BlockEventTickPhaseState.java:82-90`,
    `GrowablePhaseState.java:95-102`).
  - Nothing undoes the write: RESTORING_BLOCKS only blocks new writes (`RestoringBlockPhaseState.java:52-54`).
  - Each write costs a chunk lookup, a UUID-index lookup and a boxed `HashMap.put` (`LevelChunkMixin.java:261-276`),
    thousands of times per redstone-dust or piston update.
- **Expected behavior:** The notifier is recorded only for notifications that were delivered.
- **Suggested fix (medium):** Carry the context's notifier on the notification transaction and write it in that
  transaction's `postProcessEvent` when it wasn't cancelled. The write becomes the notification's dependent, so a
  cancel flows down to it. This also batches the writes per event.
- **Dependencies:** EV-18 (hook semantics).
- **Test plan:** `NeighborNotificationGameTests`: P flips a lever next to a dispenser whose notifier is Q, and a
  listener cancels `NotifyNeighborBlockEvent`. Assert the dispenser's notifier is still Q.
- **Proposed branch:** `fix/neighbor-notifier-transactional`

### EV-22: Dispensers are attributed to the last player who ever notified them
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** ON-10
- **Context:** Dispensers fed by redstone are a standard way to grief across a claim border. This bears directly on
  this branch's dispenser fixes.
- **History:** stable-7 had the same construction (`BlockDispenserMixin.java:117-126`), and
  `DropperBlockMixin_Tracker` copied it.
- **Current behavior:**
  - DISPENSE takes creator and notifier only from the dispenser position's chunk entry
    (`mixin/tracker/world/level/block/DispenserBlockMixin_Tracker.java:59-72`, `DropperBlockMixin_Tracker.java:47-58`).
  - It ignores the block-tick context, which already holds the creator/notifier of whatever scheduled the dispense
    (`mixin/tracker/world/ticks/LevelTicksMixin_Tracker.java:58-68`).
  - Consequences:
    - An unattributed redstone clock dispenses as whoever last notified the dispenser.
    - An arrow pressing a button dispenses as a stale player, not the shooter.
    - A cancelled notification still brands the dispenser (EV-21).
    - The stale notifier becomes the creator of what is dispensed (EV-24).
- **Expected behavior:** The creator is the dispenser's creator. The notifier is the trigger's notifier, else its
  creator, and the stored notifier is used only when the trigger carries neither.
- **Suggested fix (small):** In both mixins, call `current.applyNotifierIfAvailable(ctx::notifier)`; if that applied
  nothing, `applyOwnerIfAvailable(ctx::notifier)`; only then fall back to the chunk notifier. Keep the chunk creator.
- **Test plan:** `DispenserGameTests`: a dispenser with creator A and notifier Q, powered by an observer clock whose
  tick was scheduled from P's context. Assert `DropItemEvent.Dispense` has `NOTIFIER == P`.
- **Verification:** confirmed. DISPENSE takes creator and notifier only from the chunk entry
  (`DispenserBlockMixin_Tracker.java:67-68`).
- **Proposed branch:** `fix/dispenser-notifier-from-context`

### EV-23: Blocks moved by pistons do not keep their creator
- **Labels:** `type: regression`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / likely / medium
- **Source findings:** ON-07 (the moved-block half)
- **History:** On stable-7, `ChunkMixin#setBlockState` handed the event's owner to tile entities created during a
  move ("required for TE's that get created during move such as pistons"). The api-8 pipeline dropped that. Related
  closed issue: #2072.
- **Current behavior:** The `MovingPistonBlockEntity` copies whatever the destination position stored when it is
  added (`LevelChunkMixin_Tracker.java:197-203`). Two ticks later it finalizes the moved block in a TILE_ENTITY tick
  with that copy (`TrackingUtil.java:139-148`), and `MOVING_PISTON` → stone counts as PLACE
  (`IPhaseState.java:329-344`). So the moved block ends up owned by the destination's previous owner, or by nobody.
- **Expected behavior:** A pushed block keeps its creator at the new position.
- **Suggested fix (medium):** Wrap `PistonBaseBlock#moveBlocks`, or `MovingPistonBlock.newMovingBlockEntity`, to read
  each source position's creator/notifier and stamp it on the moving block entity and the destination. This is a
  child of the piston event, so cancelling the push cancels the transfer.
- **Dependencies:** EV-18 (the notifier half), EV-20 (vacated positions lose their creator).
- **Test plan:** `PistonGameTests.STICKY`: the block in front of the piston has creator A, the destination has
  creator B, and player P powers the piston with a lever. Assert the destination ends with creator A and notifier P.
- **Proposed branch:** `fix/piston-owner-transfer`

### EV-24: Spawned entities get a notifier-first creator and never a notifier
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ON-13
- **History:** The notifier-first order is stable-7's `EntityUtil.ENTITY_CREATOR_FUNCTION`, rewritten as
  `SpawnEntityTransaction#postProcessEvent` in `57ed00670a` (2021-07-10). stable-7 also put the love-cause player in
  the breeding context. Open issues: #3463, #3475.
- **Current behavior:** `tx/world/SpawnEntityTransaction.java:134-144` stores the first of notifier, creator and a
  `ServerPlayer` source as CREATOR, and never sets NOTIFIER. A dispenser owned by A and triggered by B gives B the
  TNT. Spawner mobs belong to the last notifier. Bred animals ignore the breeding player
  (`mixin/core/world/entity/animal/AnimalMixin.java:46-64`).
- **Suggested fix (small):** Set CREATOR from `getCreator()`, else the source player, else the notifier, and set
  NOTIFIER from `getNotifier()`. Make the love-cause player the offspring's creator. This changes who owns dispensed
  entities, so mention it in the release notes.
- **Test plan:** A dispenser with creator A and notifier B fires TNT. Assert the PrimedTnt has creator A and notifier
  B.
- **Verification:** confirmed. `SpawnEntityTransaction.java:134-144` takes notifier first and sets only CREATOR.
- **Proposed branch:** `fix/spawn-creator-notifier`

### EV-25: Chunk and block-entity copies of creator/notifier drift apart
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ON-14
- **Current behavior:**
  - `bridge$addTrackedBlockPosition` updates the block entity, but returns early without the chunk write when the
    block entity already holds that UUID (`LevelChunkMixin.java:193-207`).
  - `setBlockNotifier` and `setBlockCreator` update only the chunk (`:278-286`). Packet states, `PlayerInteractPhase`,
    `GrowablePhaseState`, container opening (`ServerPlayerMixin_Shared_Inventory.java:104-110`) and key offers all
    use them.
  - Tick contexts read the block entity's copy (`TrackingUtil.java:139-148`), while location data reads the chunk's
    (`ServerLocationData.java:101-108`). The two only reconcile on chunk load.
- **Suggested fix (small):** Make `set*` the only primitives and have them update the block entity too. Reduce
  `addTrackedBlockPosition` to a dispatch with no early return.
- **Dependencies:** Same storage PR as EV-15.
- **Test plan:** A mock player opens a hopper. Assert the hopper block entity's notifier equals the chunk's.
- **Proposed branch:** `fix/tracker-chunk-storage`

### EV-26: Projectile impacts tag the notifier on the block beyond the hit face
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ON-15
- **History:** The same code was on stable-7.
- **Current behavior:** The event is built for `blockHitResult.getBlockPos()`, but the notifier is written at the
  floored impact point (`SCEF:605-618`). Hits on the top, east or south face land on the boundary and floor into the
  air block beyond.
- **Suggested fix (small):** Write the notifier at `blockPos`, already computed at `:605`.
- **Test plan:** An arrow with creator A falls straight onto a target block. Assert the target's notifier is A and
  the air above has none.
- **Verification:** confirmed. `targetPos` is built from `impactPoint` at `SCEF:616`, while `blockPos` is at `:605`.
- **Proposed branch:** `fix/impact-notifier-position`

### EV-27: UUID index table can disagree with chunk data after a crash
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** low / likely / small
- **Source findings:** ON-16
- **History:** Introduced with chunk persistence in `5ce8e0dc32`.
- **Current behavior:** A new UUID takes the next in-memory index without marking `level.dat` dirty
  (`PrimaryLevelDataMixin.java:246-255`), and the table is saved only on autosave and shutdown (`:314-327`). After a
  crash between a chunk save and the next `level.dat` save, the chunk points at an index the reloaded table hands to
  the next new player, who then inherits those blocks. Not runtime-verified.
- **Suggested fix (small):** Store the UUID itself (two longs) in chunk NBT, which also removes the table lookup on
  every read. Alternatively, force a `level.dat` save or an append-only side file whenever the table grows.
- **Dependencies:** Same format change as EV-15.
- **Test plan:** Unit-level: assign a new UUID, serialize a chunk, reload `PrimaryLevelData` from an earlier
  serialization, and assign a different new UUID. Reload the chunk and assert its creator isn't the second UUID.
- **Proposed branch:** `fix/tracker-chunk-storage`

## Theme 4: Block snapshots lose state

Logging and rollback plugins store `BlockSnapshot`s and call `restore()`. Protection plugins read their owner. Each
issue below loses part of that state.

### EV-28: BlockSnapshot never carries a creator or notifier
- **Labels:** `type: regression`, `system: tracker`, `system: api`, `platform: all`
- **Severity / confidence / scale:** high / verified / medium
- **Source findings:** ON-01
- **Context:** `BlockSnapshot#creator()` and `#notifier()` (SpongeAPI `BlockSnapshot.java:116-130`) are always empty
  where plugins read them:
  - `ChangeBlockEvent.All`/`Post` originals and replacements
  - `InteractBlockEvent.block()`, `TickBlockEvent.target()` and `CollideBlockEvent.Impact`
  - `ServerWorld#createSnapshot`, `toContainer()` and `restore()`
- **History:** stable-7 stored both UUIDs and filled them from the chunk. `9196203cd3` (2020-02-22) removed the
  fields and hard-coded `Optional.empty()`. `72e55ed0f9` (2020-07-26) then built every transaction snapshot with
  `Optional::empty`. Unchanged on api-11, api-14 and api-21.
  - Issues: #3812 (open since 2021) and very likely part of #4227 (open); #875 was the same on API 5.
  - The owner auditor notes that #4227 (`/sponge info` on a fresh placement) reads `ServerLocation` → chunk, not a
    snapshot, so this issue alone doesn't explain it, and EV-15 only explains it below Y=0. Its root cause needs a
    runtime trace of PLAYER_INTERACT → `BlockTransactionType#consumeEventsAndMarker` → `associateTrackerToTarget`.
- **Current behavior:**
  1. **Storage:** `common/block/SpongeBlockSnapshot.java:102-117` copies neither UUID, and `creator()`/`notifier()`
     return empty (`:252-260`). The builder accepts both (`:510-519`) and reads `Queries.CREATOR_ID`/`NOTIFIER_ID`
     (`:641-650`), then drops them in `build()` (`:610-616`). `toContainer()` never writes them (`:304-318`), and
     `from()` doesn't copy them (`:550-566`).
  2. **Capture:** tracked change originals are built with empty suppliers (`LevelChunkMixin_Tracker.java:137-140`),
     and so are block-event, drop and block-entity transactions (`TransactionSink.java:154-161, 175-182`,
     `AddTileEntity.java:80, 89-90`, `RemoveBlockEntity.java:76`, `ReplaceBlockEntity.java:78`). The final snapshot is
     built from the new state alone (`ChangeBlock.java:175-185`). Two places do fill the values, and (1) discards
     both: `bridge$createSnapshot`'s chunk lookup (`ServerLevelMixin_Tracker.java:515-518`) and `8f965bfadb`'s
     growth creator (`GrowablePhaseContext.java:97-98`).
  3. **Restore:** `restore` never writes the tracked UUIDs (`SpongeBlockSnapshot.java:169-249`).
- **Expected behavior:** A snapshot reports the creator and notifier stored at capture time, and serialization
  round-trips them. `ChangeBlockEvent` originals carry the values from before the change, and final replacements
  carry what the phase applied. `restore` writes them back.
- **Suggested fix (medium):**
  - Add two `@Nullable UUID` fields: set from the builder, copied by both `from(...)` overloads, written by
    `toContainer()`.
  - Pass the chunk lookups into `bridge$createChunkPipeline`, `TransactionSink` and the block-entity transactions.
  - Resolve the final snapshot lazily from the chunk after `postBlockTransactionApplication` ran.
  - In `restore`, write the UUIDs from inside RESTORING_BLOCKS, which must then allow the write
    (`RestoringBlockPhaseState.java:52-54`).
- **Dependencies:** EV-15 and EV-20 for the values to be right. Shares the lazy final snapshot with EV-31.
- **Test plan:** Set creator A on stone, and have a mock player break it through `destroyBlock`. Assert the `All`
  transaction's `original().creator()` is A, and that `world.createSnapshot(pos).creator()` was A before the break.
- **Verification:** confirmed. `creator()`/`notifier()` also return empty on api-14 and api-21. The builder stores both
  UUIDs, and the constructor never reads them.
- **Proposed branch:** `fix/block-snapshot-owner`

### EV-29: Tracker block snapshots carry empty block-entity NBT (1.18 port)
- **Labels:** `type: regression`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** MT-06, TX-09 (third part), ON adj
- **History:** Before 1.18 the code was `tileEntity.save(nbt)`, which wrote into `nbt`. `e63455329a` (2021-11-30)
  switched to `saveWithFullMetadata()`, which returns a new tag, and dropped the result. `3466628d03` (2024-03-02)
  only added the registry argument. The `// TODO - custom data` dates from `4a68ea2500` (2020-01). The same code is
  on api-14 and api-21.
- **Current behavior:**
  - `ServerLevelMixin_Tracker.java:519-533` adds an empty `CompoundTag` to the snapshot.
  - The empty snapshots reach `TickBlockEvent` (`TrackingUtil.java:177, 211, 248, 287`), `BLOCK_HIT`
    (`InteractionPacketState.java:93`) and the dispenser and dropper source causes
    (`DispenserBlockMixin_Tracker.java:62`, `DropperBlockMixin_Tracker.java:50`).
  - `SpongeBlockSnapshot.java:198-202` restores with `loadWithComponents(empty)`. `ChestBlockEntity` resets its items
    before loading, so restore empties the chest, and `createArchetype()` gets an empty id.
  - Every scheduled tick of a block-entity block serializes it for nothing.
  - Transaction snapshots are unaffected: they use `TrackingUtil#addTileEntityToBuilder` (`:444-453`).
- **Suggested fix (small):** Replace the body with `TrackingUtil.addTileEntityToBuilder(tileEntity, builder)`. Delete
  both custom-data TODOs: Sponge data is already merged by `BlockEntityMixin.java:85-90`. Forward-merge to api-14..21.
- **Test plan:** Load a dispenser with a diamond and dirt. In `DropItemEvent.Pre`, assert the cause `BlockSnapshot`'s
  compound contains `Items`.
- **Verification:** confirmed. `:528` drops the returned tag. The API `ServerWorld#createSnapshot` takes a different
  path (`ServerLevelBridge.bridge$createSnapshot(int, int, int)`) and is not affected by this line.
- **Proposed branch:** `fix/tracker-snapshot-nbt`

### EV-30: Commands clear containers before the transaction snapshots them
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** TX-09 (first part)
- **Context:** A denied `/setblock`, `/fill`, `/clone` or structure placement should give back the chest it cleared.
- **Current behavior:** Vanilla calls `Clearable.tryClear(be)` before the block change in `SetBlockCommand`
  (bytecode 96, then 112), `FillCommand` (191, then 201), `CloneCommands` (577 and 734) and
  `StructureTemplate.placeInWorld` (324, then the barrier set). The `ChangeBlock` original is taken afterwards in
  `bridge$createChunkPipeline` (`LevelChunkMixin_Tracker.java:134-140`), so a cancel restores an empty chest.
- **Suggested fix (medium):** Redirect `Clearable.tryClear` at those four call sites. When the target is a block
  entity and the context tracks blocks, snapshot it into a `pendingOriginal` map keyed by world and position, with
  `TrackingUtil.createPooledSnapshot` including the block entity. `bridge$createChunkPipeline` then uses that
  snapshot as the original.
- **Test plan:** A chest with 5 diamonds. Run `/setblock ~ ~ ~ stone` from a command source and cancel
  `ChangeBlockEvent.All`. Assert the chest is back with 5 diamonds.
- **Verification:** confirmed for `/setblock`: `Clearable.tryClear` (bytecode 96) runs before `BlockInput.place` (112),
  and no Sponge mixin touches `tryClear`. The fill, clone and structure offsets were not re-checked.
- **Proposed branch:** `fix/clearable-original-snapshot`

### EV-31: Final replacement snapshots never include block-entity data
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** TX-09 (second part)
- **History:** It has never included block-entity data since the api-8 port.
- **Current behavior:** `BlockInput.place` and structure placement call `loadWithComponents` on the new block entity
  after `setBlock`. `ChangeBlock.getResultingSnapshot` builds only state, position and world
  (`tx/block/ChangeBlock.java:175-185`). So `finalReplacement()` never has block-entity data, and re-applying it
  (redo) creates an empty container.
- **Suggested fix (small):** Build the final snapshot lazily when the event is generated, with
  `TrackingUtil.addTileEntityToBuilder(world.getBlockEntity(pos), …)`. Events are generated at unwind, after the load.
- **Dependencies:** Same change point as EV-28.
- **Test plan:** `/setblock` a chest with item NBT. Assert `finalReplacement()` has `Items` and that restoring it
  recreates them.
- **Proposed branch:** `fix/final-snapshot-block-entity`

## Theme 5: Cause and context assembly

How causes get built: a phase registers its frame modifier as a lazy provider when it is switched in, if
`shouldProvideModifiers` allows it (`tracking/PhaseTracker.java:346-348`). `PhaseContext.close()` pops that frame only
after the phase has unwound. Events built from captures therefore see only the phase frames, the transaction's own
frame mutator, and the parent event. A frame that a mixin pushes around a vanilla call is already gone by the time
the phase unwinds.

### EV-32: Fluid ticks never push their LocatableBlock into the cause
- **Labels:** `type: regression`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** high / verified / small
- **Source findings:** CT-01, ON adj
- **Context:** Protection plugins stop water and lava crossing claim borders, and lava setting fire, by reading
  `cause.first(LocatableBlock.class)`. Loggers attribute flows the same way. On most servers this is the most
  frequent change.
- **History:** stable-7 turned off frame modifiers for `BlockDynamicLiquid` for performance (`4c6318b8d4`, 2019). It
  made up for that with dedicated liquid events that pushed the `LocatableBlock` and the `LIQUID_*` keys. The 1.16
  port dropped those events. `39376839d0` (2020) then copied `providesModifier = !(block instanceof LiquidBlock)`
  into `FluidTickContext`. #2320 reported the missing context. **`a1e3d93a67` (2025-03-23) fixed `FluidTickContext`
  on api-14+, but it was never merged into api-12.** Even there, `BlockTickContext` still turns the modifier off.
- **Current behavior:**
  - `updateTickFluid` (`TrackingUtil.java:203-238`) and `randomTickFluid` (`:280-316`) set the source from
    `createLegacyBlock()`, which is always a `LiquidBlock`.
  - `FluidTickContext.java:53` therefore sets `providesModifier = false`, `FluidTickPhaseState.java:54-56` returns
    it, and `PhaseTracker.java:346` skips the provider.
  - Lava's block-path random tick has the same problem (`BlockTickContext.java:54`).
  - Only the WORLD_TICK and SERVER_TICK frames remain. Flowing water's `All` is rooted in the `ServerWorld`, with
    CREATOR/NOTIFIER coming only from the `ChangeBlock` mutator. Other events during fluid ticks get neither (ON adj).
- **Expected behavior:** The root is the ticking fluid's `LocatableBlock`, as for every other block tick and as on
  stable-7.
- **Suggested fix (small):** Cherry-pick `a1e3d93a67`, which changes `FluidTickContext.java:53` to `true`, and set
  `BlockTickContext.java:54` to `true` as well. Alternatively, remove `providesModifier` altogether: lazy providers
  already make unread frames cheap.
- **Test plan:** A water source above an air drop. Assert the `All` that places water has the water
  `LocatableBlock` in its cause. A second case: lava next to planks with random ticks forced; the fire's `All` has
  the lava `LocatableBlock`.
- **Verification:** confirmed. `a1e3d93a67` is on api-14 and is not an ancestor of `99127b534d`. It changes only
  `FluidTickContext.java:53`; `BlockTickContext.java:54` is unchanged on every branch.
- **Proposed branch:** `fix/fluid-tick-cause`

### EV-33: Player breaks lose InteractBlockEvent.Primary.Finish from the cause
- **Labels:** `type: regression`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** medium / verified (packet paths), likely (lag-compensated path) / small
- **Source findings:** CT-03, EO adj
- **Context:** Placement is rooted in `InteractBlockEvent.Secondary`, and `GrowthGameTests:85-92, 146-148` asserts
  that the root is the player's interaction. Breaking should follow the same rule.
- **History:** `d1a756c923` (2025-01-29) pushed Primary inside PLAYER_INTERACT. `b7db3b5a84` (2025-07-31, lag
  compensation) then moved Finish into a `destroyBlock` wrapper with its own short-lived frame. It is the same on
  api-14 and api-21.
- **Current behavior:**
  - `ServerGamePacketListenerImplMixin.java:420-460` opens PLAYER_INTERACT and pushes Primary only for START/ABORT
    (`:446-454`).
  - `ServerPlayerGameModeMixin.java:112-128` pushes the player, USED_ITEM, BLOCK_HIT and Finish in a frame that
    closes when `destroyBlock` returns, before PLAYER_INTERACT unwinds. So the break's events never see that frame,
    and the root depends on the path:

    | Break | Root of the break's events | Missing |
    |---|---|---|
    | Survival | `ServerPlayer` | Finish |
    | Instant or creative | `Primary.Start` | Finish |
    | Lag-compensated delayed destroy, in the player's tick (`:102-110`) | `ServerPlayer` | USED_ITEM, BLOCK_HIT |

  - The drops' `SpawnEntityEvent.Pre` is rooted in Finish, but the matching drop event isn't.
- **Expected behavior:** Every player break unwinds with `Primary.Finish` as the root, plus that frame's context.
- **Suggested fix (small):** In `impl$onDestroyBlock`, open a PLAYER_INTERACT context inside the frame, as
  `impl$wrapItemUse` does (`ServerPlayerGameModeMixin_Tracker.java:122-131`). Push Finish after `buildAndSwitch`, and
  let that context unwind the destroy. Drop the push at `ServerGamePacketListenerImplMixin.java:450-453`, or keep it
  as a secondary cause. Finish is the decider: cancelling it stops the destroy, so the parent/child order stays
  correct.
- **Test plan:** A survival mock player sends START_DESTROY on dirt, waits about 15 ticks, then sends STOP_DESTROY
  through `PacketPhaseUtil.onProcessPacket`. Assert the `All` root is `Primary.Finish`. Repeat with a creative player
  and expect the same root.
- **Verification:** confirmed. The destroy frame closes at `ServerPlayerGameModeMixin.java:127`, before PLAYER_INTERACT
  unwinds. For START, Primary stays on the frame opened at `ServerGamePacketListenerImplMixin.java:446-452`, which
  matches the table.
- **Proposed branch:** `fix/break-cause-finish`

### EV-34: Events thrown inside a command are rooted in the CommandMapping
- **Labels:** `type: bug`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** medium / verified (root), likely (the minecraft container) / small
- **Source findings:** CT-04
- **Context:** Plugins treat `cause.root()` as the actor, and use `first(PluginContainer)` to recognise
  plugin-made changes.
- **History:** `42ab7b0a6e` (2021-07-29) pushed the mapping in the COMMAND modifier. `74b9faa82f` (2025-03-21) added
  `mapping.plugin()` beneath it. `ExecuteCommandEvent.Pre/Post` use the `CommandCause` built before either, so they
  are rooted in the player and disagree with the events in between. Unchanged on api-21.
- **Current behavior:** The dispatcher (`SpongeCommandDispatcher.java:139-160`, `ExecuteCommandMixin.java:73-91`)
  pushes the source and then enters COMMAND. `CommandState.COMMAND_MODIFIER` then pushes the plugin and the mapping at
  the head (`tracking/phase/general/CommandState.java:50-56`), so the stack reads `[CommandMapping, PluginContainer,
  ServerPlayer, …]`. Vanilla commands are registered under the minecraft plugin (`CommandsMixin.java:100-106`).
- **Expected behavior:** The command source stays the root, and the mapping is a secondary cause.
- **Suggested fix (small):** Resolve the mapping before `bridge$updateFrameFromCommandSource` and push it (optionally
  with its plugin) into the dispatcher frame first. Remove the pushes from `CommandState`, and consider not pushing
  minecraft for vanilla commands.
- **Test plan:** An op mock player runs `setblock <pos> stone` through `commandManager().process`. Assert the `All`
  root is the `ServerPlayer` and `first(PluginContainer)` is empty.
- **Verification:** confirmed. The push order at `CommandState.java:53-54` makes the mapping the root.
- **Proposed branch:** `fix/command-cause-root`

### EV-35: PLAYER_INTERACT never links its parent packet context
- **Labels:** `type: regression`, `system: cause`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** CT-05, ON adj, CT adj
- **Context:** Spawn-egg limits and anti-farm plugins filter on `SPAWN_EGG`, `PLACEMENT` and `EXPERIENCE`. The same
  missing link disables the creator/notifier forwarding.
- **History:** `491e5c4f5b` (2025-01-13) wrapped `useItemOn` in PLAYER_INTERACT, and `d1a756c923` did the same for
  breaking. After that, spawns no longer went through `PlaceBlockPacketState`, which used to return `SPAWN_EGG` and
  `PLACEMENT`. `56143923ab` (2026-02-19) added `PlayerInteractContext.parentContext(...)` and a forwarding
  `getSpawnTypeForTransaction`, but nothing ever calls `parentContext`; that holds on api-12, api-14 and api-21.
- **Current behavior:**
  - Both entry points build PLAYER_INTERACT without `parentContext` (`ServerPlayerGameModeMixin_Tracker.java:122-127`,
    `ServerGamePacketListenerImplMixin.java:446-450`).
  - `PlayerInteractPhase.getSpawnTypeForTransaction` (`tracking/phase/player/PlayerInteractPhase.java:102-110`) falls
    back to the default (`IPhaseState.java:365-370`): PASSIVE for spawn-egg mobs, placed entities and mined XP.
  - The forwarding of `postBlockTransactionApplication`, `associateNeighborStateNotifier` and
    `appendNotifierToBlockEvent` (`PlayerInteractPhase.java:64-100`) is dead code.
- **Suggested fix (small):** Call `.parentContext(tracker.getCurrentState(), tracker.getPhaseContext())` before
  `buildAndSwitch` at both entry points, and delegate `getSpawnTypeForTransaction` to `forward()`. Breaks then route
  through `InteractionPacketState`, which needs an XP case (EV-36).
- **Dependencies:** EV-36. Land with or before EV-18, because it revives those hooks.
- **Test plan:** A `ServerboundUseItemOnPacket` with a pig spawn egg spawns a pig with `SPAWN_EGG`. Mining coal ore
  in survival spawns an XP orb with `EXPERIENCE`.
- **Verification:** confirmed. `parentContext(` has no caller on api-12 or api-21.
- **Proposed branch:** `fix/player-interact-parent-context`

### EV-36: Spawn types are guessed from the phase and override plugin values
- **Labels:** `type: bug`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** CT-02, CT-06. They are merged because the auditor notes one resolver fixes both, and CT-05
  (EV-35) as well.
- **Context:**
  - The API makes SPAWN_TYPE the plugin's job: `AbstractSpawnEntityEvent.init` throws if it is missing, and
    `ArchetypeVolume.java:120` adds it.
  - Spawn limiters, anti-farm, logging and NPC plugins (which tag spawns `PLUGIN` or `CUSTOM`) filter on it.
  - Anti-projectile-spam and dispenser-farm limits use `PROJECTILE`, `DISPENSE` and `DROPPED_ITEM`.
  - `SpawnTypes.DISPENSE` is never used anywhere.
- **History:** `03c8b31c64` (2020) moved the deduction into `IPhaseState.getSpawnTypeForTransaction` and stamps it
  unconditionally. Only volume streams read the existing context (`VolumeStreamApplicationState.java:67-72`).
  stable-7 set `DISPENSE` and `PROJECTILE` itself. #3045 (open) reports a snowball as `PLACEMENT`.
- **Current behavior:**
  - **Plugin value overwritten.** `LevelAccessorMixin_API.spawnEntity` (`:160-162`) reaches
    `tracker$throwPreEventAndRecord`, which adds the phase's guess as SPAWN_TYPE (`ServerLevelMixin_Tracker.java:648`).
    `TransactionSink.java:223-225` logs the same guess, and the mutator adds it again (`SpawnEntityTransaction.java:71-81`).
    In plugin, scheduler and listener phases the guess is PASSIVE or DROPPED_ITEM; in a command it is PLACEMENT
    (`CommandState.java:105-110`).
  - **Entity kind ignored.** Only `EntityTickPhaseState:86-103` recognises `Projectile`. Elsewhere:

    | Source | Path | Type today |
    |---|---|---|
    | Dispensers and droppers | default | PASSIVE, or DROPPED_ITEM for items |
    | Thrown items | `UseItemPacketState.java:107-113` | PLACEMENT |
    | Bow and trident release | `InteractionPacketState.java:114-119` | DROPPED_ITEM |
    | Shear drops | `PacketState.java:87-92` | PLACEMENT |
    | Piston drops | `BlockEventTickPhaseState.java:114-118` | CUSTOM |
- **Expected behavior:** In order: a plugin-set SPAWN_TYPE wins, with PLUGIN as the default in plugin phases. Then
  `PROJECTILE` for any projectile and `EXPERIENCE` for orbs. Then `DISPENSE` for what a dispenser or dropper spawns,
  and `DROPPED_ITEM` for items.
- **Suggested fix (medium):** Write one resolver and use it from both `TransactionSink.logEntitySpawn` and
  `tracker$throwPreEventAndRecord`. It checks, in order:
  1. the context's SPAWN_TYPE when the current state is a `PluginPhaseState`, falling back to PLUGIN;
  2. the entity kind;
  3. the phase.

  Add `DispensePhaseState` → DISPENSE, `BlockEventTickPhaseState` → DROPPED_ITEM, and `ItemEntity` → DROPPED_ITEM in
  the packet states. Store the result in the transaction, as today.
- **Dependencies:** EV-35, EV-37.
- **Test plan:** Inside `pushCauseFrame()`, add `SPAWN_TYPE = CUSTOM` and call `spawnEntity(pig)`: Pre and Event
  both carry CUSTOM. Dispenser arrows carry DISPENSE. A snowball use carries PROJECTILE.
- **Proposed branch:** `fix/spawn-type-resolution`

### EV-37: Bow and trident release carries BLOCK_HIT (0,0,0) and the main hand
- **Labels:** `type: bug`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** CT-07
- **Context:** Protection plugins check `BLOCK_HIT` against claims, so a release is judged against whoever owns
  (0,0,0). `USED_ITEM` and `USED_HAND` identify the weapon.
- **History:** stable-7 handled `RELEASE_USE_ITEM` separately. Since api-8 it shares the dig state.
- **Current behavior:** Vanilla sends `RELEASE_USE_ITEM` with `BlockPos.ZERO`, and `PacketPhase.java:356` maps it to
  INTERACTION. `InteractionPacketState.populateContext` (`:77-96`) snapshots (0,0,0) and takes the main-hand item and
  `MAIN_HAND`, and the modifier (`:54-65`) adds all three to the context. The arrow is captured there; the frame of
  `LivingEntityMixin.impl$onStopPlayerUsing` (`:467-491`) has the right item but closes before unwind.
- **Suggested fix (small):** Give the release its own state, or branch on it: no BLOCK_HIT, `USED_ITEM` = the
  `activeItem` already kept (`:85-88`), and `USED_HAND` = `getUsedItemHand()`.
- **Dependencies:** EV-36 supplies PROJECTILE.
- **Test plan:** Draw an off-hand bow for 20 ticks and release. The arrow's spawn has no BLOCK_HIT, `USED_ITEM` is a
  BOW and `USED_HAND` is `OFF_HAND`.
- **Verification:** confirmed.
- **Proposed branch:** `fix/release-use-item-context`

### EV-38: Entity interactions put no USED_ITEM, USED_HAND or ENTITY_HIT
- **Labels:** `type: bug`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** CT-08
- **Current behavior:** `InteractEntityPacketState` (`:54-66`) and `InteractAtEntityPacketState` (`:56-65`) fill
  `itemUsed` and `handUsed`, but they inherit `BASIC_PACKET_MODIFIER` (`PacketState.java:52-56`), which pushes only
  the player. The attack state supplies these keys (`AttackEntityPacketState.java:52-64`). They were not set on
  stable-7 or api-8 either.
- **Suggested fix (small):** Give both states a modifier that adds `USED_ITEM`, `USED_HAND` and `ENTITY_HIT`, plus
  the target as a secondary cause.
- **Test plan:** Shears on a sheep through an INTERACT packet. The wool spawn's context has the shears, the hand and
  the sheep.
- **Proposed branch:** `fix/interact-entity-context`

### EV-39: Documented API context keys that are never set
- **Labels:** `type: bug`, `system: cause`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / medium
- **Source findings:** CT-10 (the never-set keys), ME adj
- **Context:** Each key is documented in `EventContextKeys`, so plugins written against the docs silently get
  nothing.
- **Current behavior:**

  | Key | Today | History |
  |---|---|---|
  | `PLUGIN` | Never set. The container is only pushed as a cause (`BasicPluginState.java:35-41`, `DelayedTaskPhaseState.java:40-50`, `ScheduledTaskPhaseState.java:47-60`, `SpongeEventManager.java:373`). The implicit PLUGIN phase has no container (`PhaseTracker.java:602-604`). | never set on any branch |
  | `PLAYER_BREAK` | Never set. `InteractionPacketState.java:54-65` has no counterpart to `PLAYER_PLACE`. | never set |
  | `NEIGHBOR_NOTIFY_SOURCE` | Never set. `NeighborNotification.java:133-142` pushes the source only as a cause. | lost in api-8 |
  | `BLOCK_EVENT_QUEUE` | Never set on the queue-time Pre (`ServerLevelMixin_Tracker.java:287-297`). | lost in api-8; class deleted in `79152866d0` |
  | `WEAPON` | Never set. | removed by `1bae845e3d` (2024-06-01) |
  | `GROWTH_ORIGIN` | Only bone meal and saplings (`GrowablePhaseState.java:48-55`). Random-tick growth reports GROWTH without it (`BlockTickPhaseState.java:65-91`). | — |
  | `DAMAGE_TYPE` | Only on TNT primed by an explosion (`TntBlockMixin.java:92`), and that mixin is unregistered (EV-48), so in practice never set. Never on `DamageEntityEvent`. | same on stable-7 |
  | `SIMULATED_PLAYER` | Never set (ME adj; added by the verification pass). | — |
- **Suggested fix (medium):**
  - `PLAYER_BREAK` in `InteractionPacketState`'s modifier for START/STOP, and in EV-33's destroy frame.
  - `PLUGIN` next to every `pushCause(container)` and in `SpongeEventManager.post`.
  - `NEIGHBOR_NOTIFY_SOURCE` in `NeighborNotification.getFrameMutator`.
  - `BLOCK_EVENT_QUEUE` around the queue-time Pre.
  - `GROWTH_ORIGIN` when the tick reports GROW.
  - `WEAPON` restored for sweep attacks.
- **Dependencies:** EV-33 (for `PLAYER_BREAK`), EV-48 (for `DAMAGE_TYPE`).
- **Test plan:** One assertion per key on its natural event. For example, a crop random tick's `All` has
  `GROWTH_ORIGIN`, and a scheduled-task `setBlock` carries `PLUGIN`.
- **Verification:** confirmed with corrections. `SIMULATED_PLAYER` is never set either (ME adj); add it to the table. A
  grep finds no use of `PLUGIN`, `PLAYER_BREAK`, `NEIGHBOR_NOTIFY_SOURCE`, `BLOCK_EVENT_QUEUE`, `WEAPON` or
  `SIMULATED_PLAYER` in any module, and `DAMAGE_TYPE` appears only in the unregistered `TntBlockMixin`.
- **Proposed branch:** `fix/context-keys-missing`

### EV-40: Context keys added where they do not apply
- **Labels:** `type: bug`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** CT-10 (the misapplied keys)
- **Current behavior:**
  - `PLAYER_PLACE` is added on every use-item packet, including air clicks and container opens
    (`PlaceBlockPacketState.java:59-66`, `UseItemPacketState.java:61-68`). Open issue: #2531.
  - `BLOCK_TARGET` is documented as a command key: "Used during command execution, indicates the BlockSnapshot that
    is the target of the invocation" (SpongeAPI `EventContextKeys.java:103-107`). Yet it is stamped on every spawn
    with a block parent (`SpawnEntityTransaction.java:75-78`), while `CommandSourceStackMixin_API.java:99-102` reads it
    as the command's target block.
  - For an empty hand, `USED_ITEM` is `ItemStackSnapshot.empty()` in `InteractionPacketState.java:57-61` but absent
    in `applyCommonInteractContext` (`SCEF:381-383`).
- **Disagreement:** TX-01's test and ME-01's design both use `BLOCK_TARGET` on drop spawns. Both still work without
  it: the same mutator pushes the destroyed block's `BlockSnapshot` as a cause. So remove only the context key, and
  have tests and EV-57 read the cause instead.
- **Suggested fix (small):** Add `PLAYER_PLACE` only when a placement happens, stop adding `BLOCK_TARGET` to spawns,
  and pick one empty-hand convention.
- **Test plan:** An air right-click has no `PLAYER_PLACE`. A drop spawn has no `BLOCK_TARGET` but has the
  `BlockSnapshot` cause.
- **Proposed branch:** `fix/context-keys-misapplied`

### EV-41: Piston and fire-spread context keys only reach the Pre event
- **Labels:** `type: bug`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** CT-11
- **History:** The same as on stable-7.
- **Current behavior:**
  - `PISTON_EXTEND`/`PISTON_RETRACT` are added only around the queue-time Pre (`SCEF:208-215`). The piston's `All`
    unwinds with only `BLOCK_EVENT_PROCESS` (`BlockEventTickPhaseState.java:56-67`).
  - `FIRE_SPREAD` is added only on the spread Pre (`mixin/core/world/level/block/FireBlockMixin.java:45-61`).
  - The burn-out Pres on all three platforms lack it (`FireBlockMixin_Vanilla.java:42-71`,
    `FireBlockMixin_Forge.java:53, 69`, `FireBlockMixin_Neo.java:53, 69`), and so does the fire tick's `All`.
- **Suggested fix (small):** Add `FIRE_SPREAD` in the three burn-out mixins and in a fire tick context. Have
  `BlockEventTickPhaseState`'s modifier add `PISTON_EXTEND/RETRACT` for piston events 0 and 1.
- **Dependencies:** EV-80 rewrites the same Forge/Neo injects.
- **Test plan:** Every Pre and `All` touching planks next to fire has `FIRE_SPREAD`. A piston extension's `All` has
  `PISTON_EXTEND`.
- **Proposed branch:** `fix/action-context-on-all`

### EV-42: TickBlockEvent is posted before its tick context exists
- **Labels:** `type: bug`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** low / verified / small (ON rated the combined ON-05 medium)
- **Source findings:** ON-05 (the TickBlockEvent part), CT adj
- **Current behavior:** `TickBlockEvent.Scheduled` and `Random` are posted before the tick phase is entered
  (`TrackingUtil.java:176-183, 210-217, 247-255, 286-294`). They run under WORLD_TICK, or under
  DEFERRED_SCHEDULED_UPDATE, which pushes no frame (`GeneralGenerationPhaseState.java:88-90`). So no TickBlockEvent
  ever has CREATOR or NOTIFIER, even for a tick a player scheduled. The ticks themselves are seeded correctly
  (`LevelTicksMixin_Tracker.java:58-68`).
- **Suggested fix (small):** Build the tick context first, without switching to it, and post inside a frame that
  carries its creator and notifier.
- **Dependencies:** EV-19.
- **Test plan:** A tick scheduled from a PLAYER_INTERACT context. Its `TickBlockEvent.Scheduled` has `CREATOR`.
- **Proposed branch:** `fix/tick-block-event-context`

### EV-43: ChangeDataHolderEvent.ValueChange reads the server cause off-thread
- **Labels:** `type: bug`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** low / verified (code), likely (how often plugins hit it) / small
- **Source findings:** CT-12
- **History:** The event came in with `7348084bb6` (#3992, 2024-04-19). api-21 uses `getWorldInstance(world)`, which
  is still thread-bound.
- **Current behavior:** `GenericMutableDataProviderBase.callReplacementEvent`
  (`common/data/provider/GenericMutableDataProviderBase.java:252-269`) always calls
  `PhaseTracker.SERVER.currentCause()`. Off the server thread, `enforceMainThread` (`PhaseTracker.java:766-777`) then
  throws `IllegalStateException` out of `offer`. The client thread on a SpongeVanilla client throws the same way.
- **Suggested fix (small):** Use `PhaseTracker.getInstance().currentCause()` behind a `ShouldFire` guard, or skip the
  event off-thread.
- **Test plan:** Offer `CUSTOM_NAME` to an entity from an async task, and assert no `IllegalStateException`.
- **Verification:** confirmed.
- **Proposed branch:** `fix/value-change-cause-thread`

### EV-44: Causes and contexts pushed without a frame can leak
- **Labels:** `type: bug`, `system: cause`, `platform: all`
- **Severity / confidence / scale:** low / verified (pattern), suspected (impact outside tests) / small
- **Source findings:** CT-13
- **Current behavior:**
  - `PlayerListMixin.java:455-456` pushes `ServerSideConnectionEvent.Join` and never pops it. In production it sits
    in the task frame, which is intended (`e0ecf13796`). In gametests the mock player is made inside SERVER_TICK, so
    the rest of that tick carries Join.
  - `TeleportCommandMixin.java:120-127` adds and then removes `MOVEMENT_TYPE` on the current frame. That wipes any
    outer value, and if `teleportTo` throws, COMMAND is left behind.
  - Several push/pop pairs have no try/finally: `CriterionTrigger_ListenerMixin.java:100-116`,
    `InventoryEventFactory.java:320-358`, `DamageEventUtil.java:278-289`, `EntityMixin.java:612-616`,
    `WolfMixin.java:78-97`, `MinecartTNTMixin.java:135-139` and `LivingEntityMixin_Tracker.java:177-180`.
  - `UseItemPacketState.java:124` pushes the player during unwind and never pops it.
  - `ensureEmpty` checks only phases (`PhaseTracker.java:443-451`), never the cause stack.
- **Suggested fix (small):** Use a try-with-resources frame for every temporary cause or context. Add a debug
  assertion that the frames are empty at the end of `tracker$wrapServerTick` (`MinecraftServerMixin_Tracker.java:74-76`).
- **Dependencies:** R2 (same tick-end checks as EV-14).
- **Test plan:** After `makeMockServerPlayerInLevel()`, spawn a pig in the same tick. Assert its spawn cause has no
  Join event.
- **Verification:** confirmed (the pattern); impact outside tests still suspected. Most of these pushes land in a
  phase's frame and are popped when that phase closes, which bounds `UseItemPacketState.java:124`.
  `PlayerListMixin.java:456` and the `TeleportCommandMixin` `removeContext` are as described.
- **Proposed branch:** `fix/cause-frame-hygiene`

## Theme 6: Explosions

### EV-45: Explosion block pipeline drops vanilla onExplosionHit rules (TNT dupe)
- **Labels:** `type: regression`, `system: tracker`, `platform: all`. On Forge/Neo it also bypasses mods'
  `onExplosionHit` overrides.
- **Severity / confidence / scale:** high / verified / transactionalize recommended (minimum fix: medium)
- **Source findings:** TX-03, MT-05 (the decay part)
- **Context:** Protection, economy and anti-duplication plugins rely on explosions dropping what vanilla drops, and
  so does every server.
- **History:** `da6e70e8bc` (2025-03-08, a backport of 547d7ff) removed the `finalizeExplosion` overwrite and wraps
  `BlockState.onExplosionHit` instead. It kept the old effects (`AddBlockLootDropsEffect`, `ExplodeBlockEffect`,
  `SpawnDestructBlocksEffect`). `ExplosionState.populateLootContext` still uses the 1.16 meaning of `DESTROY`; since
  1.19.3, decay is `DESTROY_WITH_DECAY`. Unchanged on api-14 through api-21. No GitHub issue found.
- **Current behavior** (`mixin/tracker/world/level/ExplosionMixin_Tracker.java:62-83`):
  - **No `dropFromExplosion` check.** `AddBlockLootDropsEffect` always rolls the loot table
    (`tx/effect/AddBlockLootDropsEffect.java:56-74`), although `TntBlock.dropFromExplosion` returns false.
    `ExplodeBlockEffect` (`:60-62`) also primes the TNT through `wasExploded`, so exploded TNT both drops and primes:
    duplication.
  - **Decay keyed on the wrong interaction.** `EXPLOSION_RADIUS` is added for `DESTROY`
    (`tracking/phase/general/ExplosionState.java:84-91`). Vanilla adds it only for `DESTROY_WITH_DECAY`
    (`BlockBehaviour.onExplosionHit` bytecode 127-149).
  - **No `spawnAfterBreak`** (bytecode 153-162): player-caused explosions give no ore XP, and infested blocks
    release no silverfish.
  - **Smaller divergences:** the loot origin is the block corner, not `Vec3.atCenterOf`. Drops are not merged
    (`SpawnDestructBlocksEffect.java:52-65`), so there are more item entities than vanilla. Air positions are
    processed, which puts air-to-air transactions into the event (`ServerLevelMixin_Tracker.java:365-389`).
- **What decays today (compiler check reconciling TX-03 and MT-05):** TX-03 says mob explosions drop 100%, and MT-05
  says creeper and crystal drops stop decaying. Neither holds for Sponge-routed explosions, for three reasons:
  `SpongeExplosionBuilder.build` only ever passes `DESTROY` or `KEEP` (`common/world/SpongeExplosionBuilder.java:158-160`);
  every server explosion goes through the wrapper above; and `populateLootContext` adds the radius for `DESTROY`
  (`ExplosionState.java:88-90`). The result, which needs gametest confirmation:

  | Explosion | Vanilla 1.21.1 | Sponge api-12 today |
  |---|---|---|
  | Redirected creeper, end crystal (decay rule true) | decays | decays (right by accident) |
  | Redirected primed TNT, TNT minecart (`tntExplosionDropDecay=false`) | no decay | decays (wrong) |
  | Not redirected: beds, respawn anchors (`Level.explode`, `DESTROY_WITH_DECAY`) | decays | 100% drops (wrong) |
  | Plugin-built explosions | — | decay |

  The TNT duplication happens in every row. With no radius, `survives_explosion` always passes; with one it passes
  1/r of the time; and the TNT primes either way. Fixing EV-46 without this issue makes redirected creepers drop
  100%, and the reverse is also true, so land them together.
- **Expected behavior:** Exactly vanilla's `onExplosionHit` outcome: drop rules, decay, `spawnAfterBreak`, merged
  stacks and mod overrides. Each block's drops are children of that block's `ChangeBlock`.
- **Suggested fix:**
  - *Minimum (medium):* skip air. Gate `AddBlockLootDropsEffect` on `block.dropFromExplosion(explosion)`. Key the
    radius on `DESTROY_WITH_DECAY` and use `Vec3.atCenterOf`. Add an effect that runs `spawnAfterBreak` inside the
    pipeline, so its spawns are that change's children.
  - *Better (transactionalize):* stop replacing `onExplosionHit` and let it run; its `setBlock(AIR, 3)` is already
    captured. Wrap the `dropConsumer` to remember each `(stack, pos)`. Then run vanilla's `popResource` loop with each
    pop under `pushEffect(..., latestChange(world, pos))` (`TransactionSink.java:130`). That keeps vanilla and mod
    semantics and the per-block parentage.
- **Dependencies:** EV-46 (same PR). EV-01 (per-block drop parentage). EV-57 (Destruct for these drops).
- **Test plan:**
  - `level.explode(null, x, y, z, 3, MOB)` next to TNT: no `Items.TNT` entity, and one `PrimedTnt`.
  - TNT in a 3×3×3 dirt cube: the dirt item count equals the number of broken blocks.
  - A bed explosion with `blockExplosionDropDecay=true` decays its drops.
- **Verification:** confirmed. Vanilla `BlockBehaviour.onExplosionHit` bytecode: the `isAir` check (1),
  `dropFromExplosion` (39), `Vec3.atCenterOf` (89), the `DESTROY_WITH_DECAY` radius (130-149), `spawnAfterBreak` (162),
  `setBlock` (193) and `wasExploded` (203). The Sponge wrapper skips the air, drop-rule and `spawnAfterBreak` steps and
  keys decay on `DESTROY`. On api-14 and api-21, `ServerExplosionMixin_Tracker` still uses `AddBlockLootDropsEffect` and
  `ExplosionState` still checks `DESTROY`. Beds and anchors: no module overrides `ServerLevel.explode`, so they reach
  the wrapper from the triggering phase, with no radius.
- **Proposed branch:** `fix/explosion-block-pipeline`

### EV-46: Sponge-built explosions lose vanilla interaction, source and calculator
- **Labels:** `type: regression`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** MT-05
- **Context:** 1.19.3 added `DESTROY_WITH_DECAY`, driven by game rules for block, mob and TNT explosions (defaults
  true, true and false). 1.20.5 started passing the attacker into end-crystal and TNT-minecart explosions. Kill credit
  decides XP, player-kill loot, stats and advancements.
- **History:** The 1.19.3 bumps (`40e970001f`, `151125f157`, `1ec456edf5`) left TODOs about the calculator, fire and
  smoke. api-13+ fixed this in `fe46fbf68b` (2024-08-27) by wrapping vanilla `explode`. That commit isn't on api-12;
  backport it from api-14, since api-13 is unmaintained.
- **Current behavior:**
  - The builder passes a null damage source and calculator, with `DESTROY` or `KEEP` only
    (`SpongeExplosionBuilder.java:158-160`).
  - The creeper (`CreeperMixin.java:144-157`), primed TNT (`PrimedTntMixin.java:116-139`), TNT minecart
    (`MinecartTNTMixin.java:143-165`) and end crystal (`EndCrystalMixin.java:69-81`) redirects throw away vanilla's
    interaction, `DamageSource` and calculator.
  - Players lose kill credit through crystals and TNT minecarts. TNT that went through a portal loses
    `USED_PORTAL_DAMAGE_CALCULATOR`.
  - `EndCrystalMixin`'s smoke flag (`modeIn.compareTo(TNT) <= 0`) is not vanilla's rule.
  - For the decay outcome see EV-45's table: MT-05's "creeper drops no longer decay" does not hold, because the
    pipeline decays `DESTROY`.
- **Suggested fix (medium):** Keep the API 12 surface. In each redirect, compute vanilla's interaction and pass it,
  with the vanilla source and calculator, through new internal setters on `SpongeExplosionBuilder` or
  `ExplosionBridge`. `build()` falls back to `DESTROY` only for plugin explosions. Fix the smoke flag. Long term,
  follow `fe46fbf68b`.
- **Dependencies:** EV-45 (same PR). EV-83 and EV-49 then land in the same trigger methods.
- **Test plan:** A creeper's `Detonate` with `mobExplosionDropDecay=true` reports `DESTROY_WITH_DECAY`. A mock player
  hits an end crystal next to a zombie; the zombie's `DamageEntityEvent` source entity is the player.
- **Proposed branch:** `fix/explosion-vanilla-parameters`

### EV-47: Cancelling a creeper's detonation comes after vanilla discarded it
- **Labels:** `type: regression`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** EO-04 (the creeper part)
- **Context:** Protection plugins cancel `DetonateExplosiveEvent` to stop creepers in claims. The API contract is
  that the explosive does not detonate.
- **History:**
  - In 1.12, `explode` ended with `setDead()`, and stable-7 reset `isDead` to un-remove the creeper.
  - api-8 mapped that to `dead`. Since 1.13, removal is `discard()` and `dead` is only the death flag, so the reset
    saves nothing (`CreeperMixin.java:160-164`).
  - api-14+ added `shadow$unsetRemoved()` in `7a8612db5a` (2024-08-27). That is not on api-12, and it is suspect
    too: `discard()` has already removed the entity from its section and from tracking, so it probably leaves a ghost.
    This needs a runtime check.
  - There is no cancel test.
- **Current behavior:** Vanilla `explodeCreeper` runs `dead = true; explode; spawnLingeringCloud;
  triggerOnDeathMobEffects; discard`. Sponge redirects only `explode` (`CreeperMixin.java:144-157`), so on cancel the
  cloud, the on-death effects and the discard still happen.
- **Suggested fix (small):** Fire `DetonateExplosiveEvent` and `ExplosionEvent.Pre` from a cancellable HEAD inject on
  `explodeCreeper`. On cancel, cancel the method and reset the swell (the `bridge$postDefuse` path). On forward merge,
  replace api-14's `unsetRemoved` approach with this.
- **Test plan:** `CreeperExplosions.cancelledDetonationKeepsCreeper`: a creeper with Poison, the listener cancels, the
  creeper is ignited, and the test waits 40 ticks. Assert the creeper is not removed, is in `getEntities`, and there
  is no `AreaEffectCloud`.
- **Verification:** confirmed. Vanilla `explodeCreeper` sets `dead` (25), then calls `explode` (55),
  `spawnLingeringCloud` (60), `triggerOnDeathMobEffects` (67) and `discard` (71).
- **Proposed branch:** `fix/creeper-detonate-cancel`

### EV-48: TNT blocks never fire PrimeExplosiveEvent (mixin unregistered)
- **Labels:** `type: regression`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** MT-04
- **Context:** Anti-grief plugins cancel `PrimeExplosiveEvent.Pre` to stop TNT being lit by flint and steel,
  redstone, fire arrows or chain reactions. Loggers want the igniter in the cause.
- **History:** `f9255bd736` (2020-07-03) moved every mixin config aside, and `TNTBlockMixin` was never added back.
  `9895c22087` (2021-04-27) deleted the old config. api-14 registered it in `dac0c11384` and moved `use` to
  `useItemOn`. The `primeCancelled` field has never been set to true, here, on stable-7 or on api-21, because the
  handler that would set it (`:67`) is static.
- **Current behavior:** **Compiler check:** `TntBlockMixin` is absent from `src/mixins/resources/mixins.sponge.core.json`.
  Only creepers, TNT minecarts and fireworks prime through Sponge. `PrimedTntMixin.java:145-155` fires Post, but the
  detonator is only set by the dead `TntBlockMixin.java:69`. As written the class wouldn't apply anyway: `:113`
  redirects `use`, which no longer exists.
- **Suggested fix (small):** Register the mixin and retarget it to `useItemOn`, as `dac0c11384` did. Replace
  `primeCancelled` with a static server-thread flag that the static handler sets and the `removeBlock`/`setBlock`
  redirects consume. Prefer `PrimedTnt#getOwner()` for the detonator, and add the `playerWillDestroy` path for
  unstable TNT. Forward the cancel fix to api-14+.
- **Dependencies:** EV-96 (same config sweep).
- **Test plan:** TNT with a redstone block beside the power position, and a listener that cancels Pre. Power it and
  assert Pre fired once, the TNT block is still there, and no TNT entity exists.
- **Verification:** confirmed. `TntBlockMixin` is absent from `mixins.sponge.core.json` and present in api-14's
  (`:245`).
- **Proposed branch:** `fix/tnt-block-prime-event`

### EV-49: The Wither fires no Prime/DetonateExplosiveEvent; detonate() throws
- **Labels:** `type: regression`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified (events), likely (the runtime ClassCastException) / medium
- **Source findings:** ME-05
- **Context:** In the API, `Wither` extends `FusedExplosive`. Protection plugins cancel or shrink the Wither's spawn
  blast in claims.
- **History:** stable-7 redirected the Wither's prime and blast to `detonateExplosive`. The 1.16 port kept only the
  API mixin, and api-14..21 are the same.
- **Current behavior:** `WitherEntityMixin_API.java:43-46` casts to `FusedExplosiveBridge`, which `WitherBoss` doesn't
  implement. `customServerAiStep` calls `Level.explode(this, …, 7.0F, false, MOB)` directly, so only the generic
  `ExplosionEvent.Pre`/`Detonate` fire, and `makeInvulnerable()` primes with no event.
- **Suggested fix (medium):** Add a `WitherBossMixin` that implements `FusedExplosiveBridge` and `ExplosiveBridge`,
  with the fuse backed by `invulnerableTicks`. Wrap `makeInvulnerable` with `shouldPrime`/`postPrime`. Redirect the
  blast to `SCEF.detonateExplosive`, mirroring `CreeperMixin.java:147`.
- **Dependencies:** After EV-46, so the new redirect passes vanilla's parameters.
- **Test plan:** Summon a Wither, cancel `Detonate` and wait 220 ticks; the surrounding blocks are intact. Calling
  `wither.detonate()` throws nothing.
- **Proposed branch:** `fix/wither-explosive-events`

### EV-50: A cancelled PrimedTnt detonation deletes the TNT instead of defusing
- **Labels:** `type: bug`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** EO-04 (the TNT part)
- **Current behavior:** `PrimedTnt.tick` calls `discard()` before `explode()` (bytecode 77, then 91). The cancel path
  `offer(Keys.IS_PRIMED, false)` (`PrimedTntMixin.java:138`) is a no-op, because `IS_PRIMED` is registered getter-only
  (`common/data/provider/entity/FusedExplosiveData.java:40-42`). A cancelled TNT just vanishes. The auditor notes
  this may be acceptable, but it is not a defuse.
- **Suggested fix (small):** Decide whether cancel should defuse or consume, and document it. To defuse, inject
  before `discard()` in `tick`, or give `IS_PRIMED` a setter that re-adds the block or defuses.
- **Test plan:** Cancel `Detonate` for a primed TNT and assert the agreed outcome.
- **Verification:** confirmed. `discard` (77) runs before `explode` (91), and `IS_PRIMED` has a getter only.
- **Proposed branch:** `fix/primed-tnt-detonate-cancel`

## Theme 7: Entity death pipeline

### EV-51: LivingEntity.die() is skipped when the phase does not track blocks
- **Labels:** `type: regression`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** high / verified / small
- **Source findings:** EO-01, TX-05, CT adj (the sapling case)
- **Context:** The tracker wraps `hurt`'s call to `die` so that death drops become children of the drops
  transaction. Kill tracking, economy, logging, protection, and vanilla itself (loot, XP, the death screen) all need
  `die()` to run. Admins set `block-event-creation=false` per type as a tracker performance knob, and that should
  disable capture, not gameplay.
- **History:** `fe01865886` (2020-08-30) changed "enter the death phase if possible, then always call `die`" into
  three early returns. The sibling `tickDeath` redirect from the same commit falls back correctly, so this looks like
  a copy slip. `b5222577329` (2020-12-01) added the block-event gate. Unchanged on api-14 and api-21, and no issue was
  found.
- **Current behavior:**
  - `mixin/tracker/world/entity/LivingEntityMixin_Tracker.java:123-148` redirects the only server-side `die` call.
    It returns without calling `die` when off-thread (`:131-132`), in a fake level (`:134-135`), or when
    `!doesBlockEventTracking()` (`:138-139`).
  - `doesBlockEventTracking()` is false in `CompletePhase`, every generation state, RESTORING_BLOCKS, and any
    entity, block-entity, block or fluid tick whose type has `block-event-creation=false`.
  - Example: a zombie killed by an arrow when `minecraft:arrow` has block events off sits at 0 HP with
    `dead == false`. `tickDeath` removes it 20 ticks later, with no loot, XP, Death event or kill credit.
  - A player in that case never gets `ServerPlayer.die`, so the client gets no death screen.
- **Related (CT adj):** `SaplingBlockMixin_Tracker.tracker$wrapTreeGrowth` returns without growing the tree in the
  same untracked case (`mixin/tracker/world/level/block/SaplingBlockMixin_Tracker.java:59-72`). Sweep for other
  wrappers that skip the original when untracked, in the same PR.
- **Suggested fix (small):** One `if (!tracked) { this.shadow$die(cause); return; }` before the tracked path, and the
  same for the sapling wrapper.
- **Test plan:** `DeathGameTests.dieOutsideTrackedPhase`: inside RESTORING_BLOCKS, or an `EntityTickContext` with
  `setBlockEvents(false)`, call `zombie.hurt(genericKill, MAX)`. Assert the Death event fired once and `dead` is true.
  Repeat with a mock player.
- **Verification:** confirmed. `hurt` is the only server-side `die` caller; the other caller is `handleEntityEvent`,
  which is client-side. Unchanged on api-14 and api-21. Precondition: on a default config it needs a non-tracking phase
  (generation, RESTORING_BLOCKS, CompletePhase) or a fake or off-thread level. With `block-event-creation=false` on any
  entity, block or block-entity type, it becomes common.
- **Proposed branch:** `fix/die-untracked`

### EV-52: HarvestEntityEvent fires every death tick and after a cancelled Death
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** EO-02
- **Context:** `HarvestEntityEvent` is the parent of death drops. Kill counters, bounty, economy and drop-control
  plugins listen to it.
- **History:** The `tickDeath` redirect logs a drops transaction every time it runs. That was right in 1.15, when XP
  dropped at `deathTime == 20`. Since 1.16 the XP drop happens in `die`, and the 1.21.1 `tickDeath` only increments
  `deathTime` and removes the entity (bytecode checked). It started as DEATH_UPDATE in `2a14615098` (2020-03) and
  became the drops transaction in `fe01865886`. It persists on api-14 and api-21.
- **Current behavior:**
  - Every dying tick (`LivingEntityMixin_Tracker.java:95-116`) logs a fresh, unbatchable transaction in that tick's
    context. Each always yields a Harvest event, even with no children (`EntityPerformingDropsTransaction.java:119,
    124-129`), so a kill fires about 21 of them.
  - The `die`-time transaction is logged before `die()` runs (`:141`). If `DestructEntityEvent.Death` is cancelled at
    `die` HEAD (`mixin/core/world/entity/LivingEntityMixin.java:145-159`), the entity is healed but Harvest still
    fires.
- **Disagreements:**
  - TX-04 treats `tickDeath` as a legitimate death wrap. EO-02 checked the bytecode, which shows it spawns nothing; I
    follow EO-02.
  - EO-02 and the ME/TX adjacent notes say `restore()` being a no-op (`:133-139`) means a cancel does nothing. MT says
    the no-op is correct, because cancelling Harvest should cancel the child drops and never revive the entity.
  - Both views lead to the same fix: stop creating the spurious transactions, and leave `restore` alone.
- **Suggested fix (small):** Delete `tracker$enterDeathPhase`. Log the drops transaction after the Death event, only
  when it wasn't cancelled. That keeps the drops as children, posted after their parent. Alternatively, have
  `generateEvent` return empty when `!dead`.
- **Dependencies:** EV-51 (same redirect). EV-85 moves the Death post on Forge/Neo.
- **Test plan:** `DeathGameTests.harvestOncePerDeath`: `/kill` a cow and count Harvest events over 25 ticks; expect
  1. Cancel Death and expect 0.
- **Verification:** confirmed. The 1.21.1 `tickDeath` only broadcasts and removes (bytecode), and the Death cancel at
  `LivingEntityMixin.java:152-155` heals the entity.
- **Proposed branch:** `fix/harvest-once-per-death`

### EV-53: Offering Keys.HEALTH = 0 skips die() (IGNORED source is null)
- **Labels:** `type: regression`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** MT-03
- **Context:** Plugins kill entities with `offer(Keys.HEALTH, 0.0)`: `/kill` replacements, minigames, NPC removal.
  The call site's comment says "Cause DestructEntityEvent to fire first".
- **History:** Up to 1.19.3, `IGNORED` was built through an accessor. 1.19.4 made damage sources registry-backed, and
  `eae212852c` and `a92e74cc92` ("TODO handle IGNORED damage source") set it to null. The same code is on api-21.
- **Current behavior:** `SpongeDamageSources.java:37-41` sets `IGNORED = null`, and `LivingData.java:169` calls
  `hurt(null, MAX)`. Plain `LivingEntity#hurt` logs "Null DamageSource" and returns false
  (`LivingEntityMixin_Attack_Impl.java:87-99`), so `die()`, Death, loot and the death message never run. `ServerPlayer`,
  `EnderMan` and `EndCrystal` call `isInvulnerableTo(null)` first and throw an NPE (`EnderCrystalData.java:53` too).
  `DamageEventUtil.java:338` still compares sources against `IGNORED`.
- **Suggested fix (medium):** Register a `sponge:ignored` damage type tagged to bypass invulnerability, armor,
  effects and resistance, and build `IGNORED` lazily from it. As an interim fix, wrap `damageSources().genericKill()`
  and keep `DamageEventUtil`'s identity check working.
- **Test plan:** Offer `HEALTH = 0` to a cow and to a mock player. Assert Death fired for both and nothing threw.
- **Verification:** confirmed with corrections. The entity is not left alive: `LivingData.java:171` still sets health to
  0, so `baseTick` runs `tickDeath` and removes it 20 ticks later, without `die()`, the Death event, loot or the death
  message. Players still throw the NPE as described.
- **Proposed branch:** `fix/ignored-damage-source`

## Theme 8: Teleport and dimension-change events (1.21 port)

The 1.21 portal rewrite (`7d4857452b`, 2024-05-30) left a run of TODOs in `ServerPlayerMixin` and `EntityMixin`.
api-14 replaced the whole structure in `ef75430f38`, which was never backported. These three issues should be one
backport.

### EV-54: Player teleport events stop after one cross-dimension teleport
- **Labels:** `type: regression`, `system: api`, `platform: all`
- **Severity / confidence / scale:** high / verified / medium
- **Source findings:** MT-01
- **Context:** Claim and region plugins cancel `MoveEntityEvent` to stop players pearling or teleporting into
  protected land, and to deny entry to worlds. Logging and anti-cheat plugins record these events. Hub and warp
  plugins move players across worlds all the time.
- **History:** `7d4857452b` guards against double-firing with `EntityMixin#impl$moveEventsFired`, sets it in
  `bridge$fireRepositionEvent`, and resets it only in the portal redirect. TODOs were left at
  `ServerPlayerMixin.java:446, 478, 503, 509-510, 514, 545, 575, 596`. api-14 fixed this in `ef75430f38` ("Fix
  ChangeEntityWorldEvents firing once and then never again"). On api-11 the events fired on every teleport.
- **Current behavior:**
  - `mixin/core/world/entity/EntityMixin.java:545` sets the latch, and only the portal redirect's `finally` resets it
    (`:477-480`).
  - Any non-portal cross-dimension teleport sets it: `/tp`, `/execute in … tp`, `teleportTo`
    (`ServerPlayerMixin.java:569`), and API `setLocation` to another world (`EntityMixin.java:249`).
  - From then on that player's teleports skip Pre, Reposition, Move and Rotate (`ServerPlayerMixin.java:537`),
    including ender pearls (`ThrownEnderpearlMixin.java:52-62`). This lasts until the player uses a portal, dies or
    relogs.
  - API cross-world `setLocation` fires Post twice (`ServerPlayerMixin.java:516` and `EntityMixin.java:265`).
  - Post at `:514` fires under whatever cause is current, with no player and no `MOVEMENT_TYPE`.
- **Expected behavior:** Every teleport fires its events once, and Post fires once in the same frame as Pre.
- **Suggested fix (medium):** Backport the structure of `ef75430f38`: `@ModifyVariable` on the vanilla teleport entry
  points plus `impl$fireTeleportCrossDimensionBefore/After`, adapted to 1.21.1's `changeDimension(DimensionTransition)`
  and `teleportTo(ServerLevel, …)`, with no shared latch. As an interim fix, scope the flag in a try/finally around
  each caller, skip the duplicate Post, and fire Post in Pre's frame.
- **Dependencies:** One backport with EV-55 and EV-56. Fix M-25 (verified) while doing it.
- **Test plan:** Call `setLocation` to the nether on a mock player, then `changeDimension(... DO_NOTHING)` back to
  the overworld, as a pearl does. Assert the second call fires Move or Pre, and the first produced exactly one Post.
- **Verification:** confirmed. `impl$moveEventsFired` is written at `EntityMixin.java:477, 480, 545` and read only at
  `ServerPlayerMixin.java:537`. `ef75430f38` is on api-14 only, and its message lists "Fix ChangeEntityWorldEvents
  firing once and then never again".
- **Proposed branch:** `fix/teleport-events-backport`

### EV-55: Non-player portal travel fires no ChangeEntityWorldEvent.Post
- **Labels:** `type: regression`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** MT-08
- **Context:** Entity-count limiters, stacking plugins and item-through-portal dupe guards track entities that change
  world.
- **History:** On api-11, `bridge$changeDimension` fired Pre, Reposition and Post for every entity. `7d4857452b` left
  TODOs for non-player events, end gateways and the `PORTAL` context. `ef75430f38` fixed it on api-14; the `PORTAL`
  context TODO is still open on api-21.
- **Current behavior:** `EntityMixin.java:491-537` moves or recreates the entity without any event.
  `PortalProcessorMixin.java:76-152` fires Prepare, Pre (`:118`) and Execute (which extends Reposition), but nothing
  fires Post for non-players. Line `:118` also fires Pre when the destination is the current world, as with end
  gateways.
- **Suggested fix (medium):** Fire Post for the recreated entity when the old and new levels differ, inside the
  portal redirect's frame (`:463-482`). Guard `:118` with `newLevel != level`. Better, do both as part of the EV-54
  backport.
- **Test plan:** Send an item entity through a nether portal and assert exactly one Post.
- **Proposed branch:** `fix/teleport-events-backport`

### EV-56: ChangeEntityWorldEvent.Pre is posted twice for players
- **Labels:** `type: bug`, `system: api`, `system: platform`, `platform: all`. The doubled platform event affects
  Forge and NeoForge.
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** PF-14
- **History:** Introduced by `7d4857452b`. api-14 restructured it into a single post.
- **Current behavior:** `EventHooks.callChangeEntityWorldEventPre` already posts (`common/hooks/EventHooks.java:45-51`),
  and `ServerPlayerMixin.java:555-556` posts the same instance again. Each post also creates a fresh
  `EntityTravelToDimensionEvent`. On the second post, the bridge's `syncTo`
  (`forge/…/EntityTravelToDimensionEventMixin_Forge.java:62-64`) un-cancels a Sponge cancel.
- **Suggested fix (small):** Change `:556` to `if (preEvent.isCancelled())`. Make both bridges' `syncTo` only OR the
  platform cancel in.
- **Test plan:** Count Pre events during `teleportTo(nether, …)`; expect 1.
- **Verification:** confirmed. The double post happens on every platform; the platform un-cancel happens only on Forge
  and Neo.
- **Proposed branch:** `fix/teleport-events-backport`

## Theme 9: API events missing, partial, or with ignored surface

Of the 291 SpongeAPI event interfaces, almost all have at least one posting site. The gaps are partial coverage left
by the api-8 rewrite and by vanilla updates, wrong subtypes, and API surface (lists, cancellation) that does nothing.

### EV-57: DropItemEvent.Destruct only fires for explosions and pistons
- **Labels:** `type: regression`, `type: missing-event`, `system: api`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** high / verified / medium
- **Source findings:** ME-01, EO adj, TX adj
- **Context:** `DropItemEvent.Destruct` is the API's "items dropped because a block or entity was destroyed" event.
  Custom-drop plugins, telekinesis and auto-pickup enchants, graves, and loggers listen to it.
  `DropItemEvent.Pre` is the only place to edit the stacks before any entity exists.
- **History:** stable-7 fired Destruct on every block-drop and death path, and fired Pre for block drops.
  `b488c3004a` (2020-08-22) and `e445c2b40a` (2020-08-23) removed all of them. `fd6211ec94` (2020-11-15) added the
  parent-aware `createSpawnEvent`, but only `ExplosionState` uses it. `409005d2dd` (2021-07) deleted the last helper,
  and `1c22ba9406` (2026-10-14) added piston drops. api-14..21 behave the same as api-12. Open issue: #3782; older
  related ones are #657 and #2144.
- **Current behavior:**
  - Only two sites build Destruct: `ExplosionState.java:105-106` and the piston case in
    `BlockEventTickPhaseState.java:129-130`.
  - Every other drop gets a plain `SpawnEntityEvent` from the default (`IPhaseState.java:372-378`): player breaks,
    natural breaks, fluid wash-outs, leaf decay, and mob and player death drops.
  - Block drops never fire `DropItemEvent.Pre`. It is only fired for `spawnAtLocation` and player drops (`SCEF:683`)
    and for dispensers.
  - The data to build Destruct is already at hand: `SpawnEntityTransaction` pushes the destroyed block as cause
    (`:75-77`).
- **Expected behavior:** Item spawns caused by destroying a block or by an entity's death post Destruct, with the
  block snapshot or the dying entity in the cause. Block drops also get a Pre whose list replaces the loot.
- **Suggested fix (medium):**
  1. Move the subtype choice into the default `createSpawnEvent`: Destruct when every entity is an `ItemEntity` and
     the parent is a `ChangeBlock` or an `EntityPerformingDropsTransaction`. Delete the two special cases.
  2. Player-break drops are spawned after `removeBlock` returns, so they may not be children of the `ChangeBlock`.
     Wrap `Block.playerDestroy` and push an effect on that block's `ChangeBlock`, as
     `PerformBlockDropsFromDestruction` does. That restructures the parent; it rolls nothing back.
  3. Fire Pre where block loot is computed: in `AddBlockLootDropsEffect`, and with a `WrapOperation` on
     `Block.getDrops` inside `dropResources`. Pop the event's list, and nothing if it is cancelled.
- **Dependencies:** EV-01, EV-02, EV-07 (the correct `ChangeBlock` parent), EV-63 (Pre list semantics), EV-40 (read
  the cause, not `BLOCK_TARGET`).
- **Test plan:** A mock player breaks dirt: `EventRecorder` records `DropItemEvent.Destruct` at the dirt. `/kill` a
  cow: Destruct has the cow in its cause. A Pre listener fires once for the dirt drop, with the dirt snapshot as root.
- **Verification:** confirmed with corrections (citations). There are only two `createDropItemEventDestruct` sites on
  api-12, api-14 and api-21: `ExplosionState.java:105-106` and `BlockEventTickPhaseState.java:129-130`.
- **Proposed branch:** `fix/drop-item-destruct`

### EV-58: ChangeBlockEvent.Pre is never fired for fluid flow
- **Labels:** `type: regression`, `type: missing-event`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** ME-02, EO adj
- **Context:** The `Pre` javadoc uses water as its example. Claim plugins use Pre to stop lava and water crossing a
  border cheaply, before any snapshot is taken.
- **History:** stable-7 fired Pre from the flowing-liquid mixin (`canFlowInto` and `updateTick`), the static-liquid
  mixin (lava fire) and three `WorldServerMixin` sites. The 1.14/1.16 port dropped all of them, and api-12 has no
  fluid mixin package at all. Related closed issues: #1439, #2320.
- **Current behavior:** Pre callers are fire, piston and block events, spawn protection, the enderman and
  `mayBuild`. Fluid ticks emit only `All` and `Post`.
- **Suggested fix (small):** Add a `FlowingFluidMixin` with a cancellable HEAD inject on the 1.21.1 `canSpreadTo`
  that returns false when `SCEF.callChangeBlockEventPre(level, toPos)` is cancelled. Guard it with `ShouldFire` and
  `!bridge$isFake()`. Optionally hook `LavaFluid.randomTick` too.
- **Dependencies:** EV-32, so the Pre's cause has the fluid.
- **Test plan:** A water source next to air, with a listener that cancels Pre at the air position. Wait 5 ticks and
  assert the air stays air and a Pre was recorded.
- **Proposed branch:** `fix/fluid-change-block-pre`

### EV-59: PlaySoundEvent.AtEntity is never fired
- **Labels:** `type: regression`, `type: missing-event`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** ME-03, MT adj
- **Context:** Almost every gameplay sound goes through this event, and it is how plugins mute or replace sounds
  and keep vanished players quiet. `ShouldFire.PLAY_SOUND_EVENT_AT_ENTITY` still exists, so listeners register
  fine and never run.
- **History:** stable-7 injected `playSound` HEAD, which also dropped vanished players' sounds. `43563806cd`
  (2020-02-24) deleted that inject. There has been no caller on any branch from api-8 to api-21.
- **Current behavior:** `SCEF:747-755` builds and posts the event, but nothing calls it. `ServerLevelMixin.java:460-494`
  hooks only the Broadcast and jukebox paths.
- **Suggested fix (small):** Add cancellable HEAD injects on both 1.21.1 `playSeededSound` overloads. Guard them with
  `ShouldFire` and `bridge$isFake()`, and re-add the vanish check.
- **Test plan:** A cancelling listener and `level.playSound(null, pos, ANVIL_LAND, BLOCKS, 1, 1)`. Assert the
  listener ran once.
- **Verification:** confirmed. No module calls `callPlaySoundAtEntityEvent`.
- **Proposed branch:** `fix/play-sound-at-entity`

### EV-60: Jukebox PlaySoundEvent Start/Stop keyed on an obsolete data value
- **Labels:** `type: bug`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified (against bytecode), likely (eject yields no event at all) /
  small
- **Source findings:** ME-04, MT adj
- **History:** `data == 0 ? Start : Stop` dates from stable-7. The auditors differ on when the protocol changed: ME
  points at the 1.21 `JukeboxSongPlayer` rewrite, and MT says 1.19.4 moved the stop to level event 1011. Both agree on
  the current state: level event 1010 carries the song's registry id, and stopping uses 1011.
- **Current behavior:** `ServerLevelMixin.java:472-494` filters on 1010, and `SCEF:738` picks Start when
  `data == 0`. As a result:
  - inserting the song whose registry id is 0 fires Start;
  - inserting any other disc fires Stop;
  - a real stop uses event 1011, which is filtered out, so it fires nothing.

  On eject the item is cleared before `stop` runs, so a naive 1011 handler would also find no disc.
- **Suggested fix (small):** Branch on the event id: 1010 is Start, and 1011, a new constant, is Stop. Resolve the
  disc from the jukebox's song player rather than from `getItem(0)`.
- **Test plan:** `setTheItem(MUSIC_DISC_CAT)` fires exactly one Start, and `popOutTheItem()` fires one Stop.
- **Verification:** confirmed. `JukeboxSongPlayer.play` sends 1010 with the registry id (bytecode 36-52), and `stop`
  sends 1011 (36-44).
- **Proposed branch:** `fix/jukebox-sound-events`

### EV-61: SetAITargetEvent never fires for Brain-AI mobs
- **Labels:** `type: missing-event`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** ME-06, ME adj (vanish)
- **Context:** Spawn-protection, pet and peaceful-zone plugins cancel `SetAITargetEvent` to keep mobs off protected
  players.
- **History:** Brain AI has existed since 1.14, and no branch from api-8 to api-21 hooks the brain memories.
- **Current behavior:** The only hook is `Mob.setTarget` (`MobMixin.java:126-145`). Piglins, hoglins, zoglins,
  wardens, axolotls, frogs and breezes read `ATTACK_TARGET` from their brain and set it through `StartAttacking` or
  `setAttackTarget`, never through `setTarget`. The same overrides bypass the vanish-aware `getTarget()` overwrite
  (`MobMixin.java:155`), so these mobs can attack vanished players.
- **Suggested fix (medium):** Hook `Brain.setMemory` and `setMemoryWithExpiry` for `ATTACK_TARGET`, with the owning
  mob stashed on the brain, or hook the callers. Post the existing event; skip the write on cancel, and write the
  replacement target when one is set. Apply the vanish filter there too.
- **Test plan:** A hoglin and an adventure-mode mock player, with a cancelling listener. After 40 ticks, the listener
  has run and `getTarget()` is null.
- **Proposed branch:** `fix/brain-attack-target-event`

### EV-62: The 1.21 Crafter fires no craft, dispense or transfer events
- **Labels:** `type: missing-event`, `system: api`, `system: inventory`, `platform: all`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** ME-07
- **Context:** The Crafter is an autocrafter that pushes into the container it faces or ejects like a dropper. Claim,
  economy and anti-dupe plugins can't see it.
- **History:** There is no core or tracker mixin for it; only an inventory API mixin exists.
- **Current behavior:** `CrafterBlock.dispenseFrom` calls the static `HopperBlockEntity.addItem` and
  `DefaultDispenseItemBehavior.spawnItem`, which the dropper and dispenser hooks don't cover
  (`DropperBlockMixin_Inventory.java:108-110`, `DispenserBlockMixin_Tracker.java:57-94`). The ejected item reaches
  the world as a plain `SpawnEntityEvent`.
- **Suggested fix (medium):** Wrap `dispenseFrom` in the dispense phase, so ejected items produce Dispense. Fire
  `TransferInventoryEvent.Pre`/`Post` around `addItem`, copying `DropperBlockMixin_Inventory`, and fire
  `DropItemEvent.Pre` before `spawnItem`. `CraftItemEvent.Craft` needs a `CraftingInventory` adapter; ship the transfer
  and dispense events first if that is too large.
- **Dependencies:** EV-22 (dispense owner). EV-81 (on Forge/Neo, transfers skip vanilla `addItem` too).
- **Test plan:** A Crafter facing air and powered once fires one Dispense. A Crafter facing a chest fires
  `TransferInventoryEvent.Pre`.
- **Proposed branch:** `fix/crafter-events`

### EV-63: DropItemEvent.Pre ignores additions and replacements in its list
- **Labels:** `type: bug`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** ME-08, EO adj
- **Context:** `droppedItems()` is documented as the mutable list of what will drop. Loot plugins add or replace
  items there.
- **History:** The single-item shortcut has been there since stable-7. The dispenser Pre added on this branch
  (`bced6ccb58`) honors only cancel and empty.
- **Current behavior:**
  - `SCEF:676-707` posts Pre with one snapshot and then spawns only `get(0)` (`:702`). That covers every
    `spawnAtLocation` (`EntityMixin.java:822`) and every player drop.
  - The dispenser path (`DefaultDispenseItemBehaviorMixin_Tracker.java:62`) checks only `isEmpty()` and dispenses the
    original stack.
  - Mob drops fire one Pre per stack, each with a single-item original list (`EntityMixin.java:841-860`, EO adj).
- **Suggested fix (small):** Return the whole list and spawn each extra snapshot as its own item entity under the same
  frame. For the dispenser, when the list differs from the original, shrink the stack by one and spawn each listed
  snapshot. One Pre per drop batch is a follow-up for EV-57.
- **Test plan:** A Pre listener adds a diamond, then `/kill` a zombie. Assert a diamond item entity exists.
- **Verification:** confirmed.
- **Proposed branch:** `fix/drop-item-pre-list`

### EV-64: Container changes by commands and plugins fire no event
- **Labels:** `type: missing-event`, `system: inventory`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** MT-13 (`InventoryTransaction`)
- **History:** `670aa1e15d` (#3936, 2024) left `//TODO: Actually throw event`.
- **Current behavior:** `tx/inventory/InventoryTransaction.java:45-50` absorbs changes made by `/give`, `/clear`,
  `/item` or plugins (`InventoryUtil.java:221-227`, `CommandPhaseContext.java:100-106`, `PluginPhaseContext.java:73`)
  and fires no event.
- **Suggested fix (small):** Emit `ChangeInventoryEvent` with the command source in the cause, at least for commands,
  mirroring `PlayerInventoryTransaction`.
- **Test plan:** `/clear` on a mock player fires a `ChangeInventoryEvent` with the command source in its cause.
- **Proposed branch:** `fix/inventory-transaction-event`

### EV-65: Player inventory changes during entity ticks are dropped
- **Labels:** `type: missing-event`, `system: inventory`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** MT-13 (entity-tick slot changes)
- **Current behavior:** `TransactionSink.java:324-327` ("TODO remove warning when we got all cases covered") logs a
  warning and drops player-inventory slot changes made during entity ticks, such as totem use or item damage. No
  event fires.
- **Suggested fix (small):** Give each case a `PlayerInventoryTransaction`, as the list at `:299-313` does for the
  others.
- **Test plan:** A totem pops during an entity tick: a `ChangeInventoryEvent` fires and no warning is logged.
- **Verification:** confirmed (citation).
- **Proposed branch:** `fix/entity-tick-inventory-changes`

### EV-66: TameEntityEvent never fires for cats and fires for ocelot trust
- **Labels:** `type: missing-event`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ME-09
- **History:** Cats split from ocelots in 1.14. `OcelotMixin` was carried over and no `CatMixin` was added; the same
  four mixins exist from stable-7 to api-21.
- **Current behavior:** `OcelotMixin.java:43-58` fires on the trust roll, and `Cat.tryToTame`'s `tame(Player)` call is
  not hooked.
- **Suggested fix (small):** Add a `CatMixin` that injects cancellably at the `tame` call in `tryToTame`, copying the
  wolf mixin. Decide whether ocelot trust should keep firing.
- **Test plan:** A seeded tame of a cat fires one `TameEntityEvent`.
- **Verification:** confirmed. There is no `CatMixin` besides the API mixin, and `OcelotMixin` is registered.
- **Proposed branch:** `fix/cat-tame-event`

### EV-67: Cancelling SleepingEvent.Tick does nothing
- **Labels:** `type: bug`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ME-10 (the sleeping part)
- **History:** Posted without a cancel check since stable-7.
- **Current behavior:** `PlayerMixin.java:178-192` posts `Tick` and always returns true.
- **Suggested fix (small):** On cancel, call `stopSleepInBed(true, true)` and return false.
- **Test plan:** Cancel `Tick` and wait 2 ticks; the player is no longer sleeping.
- **Verification:** confirmed.
- **Proposed branch:** `fix/sleeping-tick-cancel`

### EV-68: BreedingEvent: ReadyToMate cancel ignored, FindMate skips brain AI
- **Labels:** `type: bug`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ME-10 (the breeding part)
- **History:** `ReadyToMate` was added in `7e5938cf08` (2020-02) and has never read its result.
- **Current behavior:**
  - `AgableMobMixin.java:42-50` posts `ReadyToMate` when the age reaches 0, which is the breeding-cooldown reset, and
    drops the result. The "ready" moment in 1.21 is `Animal.setInLove`.
  - `FindMate` comes only from `BreedGoalMixin.java:69`. Brain breeders (axolotl, goat, frog, camel, sniffer,
    armadillo) pair through `AnimalMakeLove` and never fire it.
- **Suggested fix (small):** Move `ReadyToMate` to a cancellable HEAD inject on `setInLove(Player)`. Post `FindMate`
  around `AnimalMakeLove.findValidBreedPartner`, and treat DENY or cancel as no partner.
- **Test plan:** With `ReadyToMate` cancelled, a cow fed wheat is not in love. Breeding axolotls fires `FindMate`.
- **Proposed branch:** `fix/breeding-events`

### EV-69: ExpireEntityEvent fires on every discard, twice on despawn
- **Labels:** `type: bug`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ME-11
- **History:** `4c7108d436` (2022-02-10) added a catch-all hook and kept the specific ones.
- **Current behavior:** `EntityMixin.java:994-997` posts Expire at the end of every `discard()`, including pickups
  and merges. Item and XP-orb despawns post it twice (`ItemEntityMixin.java:115-130`,
  `ExperienceOrbMixin.java:39-46`).
- **Suggested fix (small):** Delete the catch-all, or skip it with a bridge flag that the specific hooks set.
- **Test plan:** An item at age 5999, after 2 ticks, fires exactly one Expire. A player pickup fires none.
- **Verification:** confirmed.
- **Proposed branch:** `fix/expire-entity-event`

### EV-70: UnleashEntityEvent is not fired for leashed boats
- **Labels:** `type: missing-event`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ME-12
- **Current behavior:** Leash moved to `LeashableMixin`, but Unleash fires only from `Mob.dropLeash`
  (`MobMixin.java:90-115`). `Boat` uses the private static `Leashable.dropLeash`, which is not hooked. `MobMixin`
  also casts to `Living`.
- **Suggested fix (small):** Move the inject to `LeashableMixin`, at the HEAD of the static `dropLeash`, and delete
  the `MobMixin` copy.
- **Test plan:** Cancel Unleash and break the fence knot; the boat stays leashed.
- **Verification:** confirmed. `Boat` uses `Leashable`'s default `dropLeash`, which calls the private static one, and
  `LeashableMixin` hooks only `setLeashedTo`.
- **Proposed branch:** `fix/unleash-leashable`

### EV-71: LightningEvent.Pre only fires for weather strikes
- **Labels:** `type: missing-event`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ME-14
- **Current behavior:** The only Pre site is in `tickChunk` (`ServerLevelMixin.java:430-440`). Channeling tridents,
  `/summon` and plugin bolts skip it; stable-7 covered `/summon`. Strike and Post still fire.
- **Suggested fix (small):** Fire Pre for any lightning bolt from the `addFreshEntity` side, before
  `SpawnEntityEvent.Pre`, and drop the special case.
- **Test plan:** `/summon lightning_bolt` with a cancelling Pre listener leaves no bolt.
- **Proposed branch:** `fix/lightning-pre`

### EV-72: KickPlayerEvent only covers /kick and the API
- **Labels:** `type: missing-event`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ME-15
- **Current behavior:** `bridge$kick` (`ServerPlayerMixin.java:266-286`) is reached only from `/kick` and the API.
  `/ban` on an online player, whitelist enforcement, idle timeout, duplicate login and "Flying is not enabled" kicks
  all bypass it. This is unchanged since stable-7.
- **Suggested fix (small):** Route the server-initiated kicks through `bridge$kick`, and leave protocol errors
  alone.
- **Test plan:** `/ban` an online mock player; `KickPlayerEvent` fires.
- **Proposed branch:** `fix/kick-player-coverage`

### EV-73: Mob item pickups fire no ChangeInventoryEvent.Pickup events
- **Labels:** `type: missing-event`, `system: inventory`, `platform: all`
- **Severity / confidence / scale:** low / verified / medium
- **Source findings:** ME-16
- **Current behavior:** Only players (`InventoryEventFactory.java:91`) and hoppers (`:143`) post pickup events.
  `Mob.pickUpItem`, allays, villagers, piglins and foxes post none. The API baseline adds `Keys.CAN_PICK_UP_LOOT`,
  which lets plugins switch pickup off but not veto a single pickup.
- **Suggested fix (medium):** Hook `Mob.pickUpItem` and the `InventoryCarrier` path to post `Pickup.Pre`, and cancel on
  veto.
- **Test plan:** A zombie that can pick up loot stands next to a sword, with a cancelling listener. After 20 ticks
  the sword is still on the ground.
- **Proposed branch:** `fix/mob-pickup-events`

### EV-74: World-scoped registry events are never posted
- **Labels:** `type: missing-event`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified (never constructed), likely (`ServerWorld` holds registries) /
  small
- **Source findings:** ME-13 (registry part)
- **Current behavior:** The `WorldScopedImpl` classes in `AbstractRegisterRegistryEvent.java:108-127` and
  `AbstractRegisterRegistryValueEvent.java:126-140` exist since 2020-12 (`717500b05f`, `38fd71f7f1`) and have never
  been constructed on any branch.
- **Suggested fix (small):** Post both world-scoped events from `SpongeWorldManager` when a world loads, before
  `LoadWorldEvent`.
- **Test plan:** A `RegisterRegistryValueEvent.WorldScoped` listener runs when a world is loaded.
- **Proposed branch:** `fix/world-scoped-registry-events`

### EV-75: Built-in permission service never posts SubjectDataUpdateEvent
- **Labels:** `type: missing-event`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** ME-13 (permission part)
- **Current behavior:** `MemorySubjectData.java:52-56` tells subclasses to post the event from `onUpdate()`. The
  built-in subjects never do.
- **Suggested fix (small):** Override `onUpdate()` to post the event on the async scheduler.
- **Test plan:** Setting a permission through the fallback service posts the event.
- **Proposed branch:** `fix/subject-data-update-event`

### EV-76: ChangeSignEvent fires for signs the player cannot edit
- **Labels:** `type: bug`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** MT-10, EO adj
- **Context:** Loggers and moderation plugins see edits that never happened. Any client can send a sign-update
  packet for any loaded sign.
- **History:** `d27dd58344` (2023-05-23) posts the event before the waxed and allowed-editor check, and left TODOs
  about text filtering.
- **Current behavior:**
  - `ServerGamePacketListenerImplMixin.java:497-523` posts the event; the editability check runs later, at `:528-546`.
  - The raw/filtered split is lost: the filtered text is always used.
  - Related (EO adj): the `UPDATE_SIGN` phase wraps only `filterTextPacket` (`:488-496`). With text filtering on, the
    event and the update therefore run in a delayed task, which is the DELAYED_TASK phase of EV-12.
- **Suggested fix (small):** Run the waxed and editor check before building the event, and pass vanilla's
  `FilteredText` through to `setMessage`.
- **Test plan:** A sign-update packet for a waxed sign fires no `ChangeSignEvent`.
- **Proposed branch:** `fix/change-sign-event-guard`

### EV-77: Note blocks with a head above fire no PlaySoundEvent.NoteBlock
- **Labels:** `type: bug`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** MT-11
- **History:** 1.19.3 made the instrument a block-state property and added mob-head instruments. `c82bca0792` kept
  the old rules and left `// TODO byStateAbove`. It also introduced the selector typo `"trigge    rEvent"`, which only
  works because Mixin strips whitespace.
- **Current behavior:** `NoteBlockMixin.java:53-85` returns early unless the block above is air, and reads the
  instrument from the block below.
- **Suggested fix (small):** Map the `INSTRUMENT` property to the API instrument, drop the air check, and fix the
  selector.
- **Test plan:** A note block with a zombie head on top fires `NoteBlock` with the zombie instrument.
- **Proposed branch:** `fix/note-block-sound-event`

### EV-78: Cancelled container close reopens with a wrong or null title
- **Labels:** `type: bug`, `system: inventory`, `platform: all`
- **Severity / confidence / scale:** low / likely / small
- **Source findings:** MT-09
- **History:** `491e5c4f5b` (2025-01-13) turned Open and Close into pre-events and short-circuited the transactional
  versions (`if (true) return Optional.empty();`). api-14 cleaned this up in `9dd097b7c7` and `98f14b4883`.
- **Current behavior:** The reopen takes its title from the slot-0 container
  (`ServerPlayerMixin_Inventory.java:275-284`). For double chests, ender chests, crafting tables, merchants, anvils,
  beacons and horses, that container isn't a `MenuProvider`, so the title is null. The open-screen packet can't
  encode a null title, so the player is likely disconnected. The real provider is already stored in
  `inventory$menuProvider`.
- **Suggested fix (small):** Use the stored provider, falling back to `Component.empty()` and never null. Delete the
  dead Open/Close transaction code, as api-14 did.
- **Test plan:** Open an ender chest, cancel Close, and capture the reopen packet; its title is "Ender Chest".
- **Proposed branch:** `fix/close-container-reopen-title`

## Theme 10: Forge/NeoForge patches that skip Sponge hooks

Forge and NeoForge patch vanilla methods in ways that silently undo Sponge mixins written for vanilla bytecode order.
Every issue here was checked against the Forge 52.1.5 and NeoForge 21.1.211 patched sources. A repeated suggestion is
to make platform injectors `require = 1`, so that the next Forge reshuffle fails at boot instead of silently (EV-97).

### EV-79: Forge/Neo ignore DamageEntityEvent for non-player living entities
- **Labels:** `type: bug`, `system: platform`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** critical / verified (runtime bytecode) / small
- **Source findings:** PF-01
- **Context:** Protection plugins cancel damage to animals, villagers, pets and mounts in claims. Combat plugins
  rewrite final damage, and loggers record the damage they believe was applied.
- **History:** The common mixin writes the final damage back into `actuallyHurt`'s argument slot. That works only
  because vanilla reuses that slot for the post-absorption damage (`35: fstore_2`). The recompiled Forge and Neo
  classes keep the final damage in a separate local, `f1`. `addbf5d62f` (2026-02) fixed only `Player.actuallyHurt`.
  It added the needed fields to the living-entity mixins but no injector (`forge/…/LivingEntityMixin_Forge_Attack_Impl.java:39`,
  `neo/…/LivingEntityMixin_Neo_Attack_Impl.java:40`). No `*_Attack_Impl` file exists on api-14 through api-21, so the
  fix is api-12 only.
- **Current behavior:**
  - The event fires in `LivingEntityMixin_Attack_Impl.java:299-326`. On cancel, Sponge only suppresses the absorption
    change.
  - The result is written to argument slot 2 (`:332-340`). Forge computes health from slot 3 after
    `ForgeHooks.onLivingDamage`. Neo reads `f1` from `damageContainers.peek().getNewDamage()`, which nothing updates.
  - So health drops by the vanilla or mod-computed amount whatever Sponge listeners did. `hurt` still returns false on
    cancel (`:173-188`): a cancelled hit deals full damage, just without knockback or the hurt animation.
- **Expected behavior:** Health changes by `finalDamage()`, or by 0 when cancelled, as on vanilla.
- **Suggested fix (small):**
  - Forge: add the player mixin's `@ModifyArg` on `ForgeHooks.onLivingDamage` inside `actuallyHurt`. Return 0 when
    cancelled, else Sponge's final damage.
  - Neo: after the event, `damageContainers.peek().setNewDamage(cancelled ? 0 : finalDamage)` via an accessor and an
    inject after `setAbsorptionAmount`. Alternatively, mirror the player `@ModifyVariable(at = LOAD)` on `f1`.
  - Make both injectors `require = 1`.
- **Test plan:** A listener cancels damage to a pig, and `pig.hurt(generic, 4)` leaves it at full health. A second
  case with `setBaseDamage(1)` leaves it at max health minus 1. Both pass on vanilla and fail on Forge/Neo today.
- **Verification:** confirmed with corrections. Forge's `actuallyHurt` computes `f1` before the `setAbsorptionAmount`
  call where Sponge fires the event (`FORGE: LivingEntity.java:1746-1756`). Neo reads `f1` from
  `damageContainers.peek().getNewDamage()` (`NEO: :1747`), and `LivingEntityMixin_Neo_Attack_Impl` modifies only the
  absorbed amount. History: no `*_Attack_Impl` file exists on any of api-14 through api-21, not just api-17 and api-21,
  so this fix is api-12 only and has nothing to forward-merge into.
- **Proposed branch:** `fix/platform-living-damage-result`

### EV-80: Forge/Neo fire primes TNT despite a cancelled ChangeBlockEvent.Pre
- **Labels:** `type: bug`, `system: platform`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** high / verified / small
- **Source findings:** PF-05
- **Context:** Protection plugins cancel fire's Pre to stop fire burning through a claim. This is the same shape as the
  bone-meal bug fixed on this branch: Forge moved the world-changing call ahead of Sponge's check.
- **History:** `e7b2c06082` (2016) added Pre checks on fire's `setBlock` and `removeBlock`. In vanilla, `TntBlock.explode`
  runs after both, so a cancel also skips the ignition. `8d84bcae74` (2021) copied the two injection points for Forge
  with `require = 0, expect = 0`. Forge and Neo, however, call `onCaughtFire` (which spawns a PrimedTnt) before both
  (`FORGE: FireBlock.java:255-266`, `NEO: :257-268`).
- **Current behavior:** `FireBlockMixin_Forge.java:43-71` and `FireBlockMixin_Neo.java:43-71` cancel after
  `onCaughtFire` has already run. The TNT block stays and a primed TNT spawns, which is duplication plus an explosion
  inside the protected area. Any mod block with a world-changing `onCaughtFire` is affected the same way.
- **Suggested fix (small):** Replace both injects with one cancellable inject at the
  `BlockState.onCaughtFire(Level, BlockPos, Direction, LivingEntity)` call in `checkBurnOut`, and drop
  `require = 0 / expect = 0`.
- **Dependencies:** EV-41 (the burn-out `FIRE_SPREAD` key goes into the same new inject).
- **Test plan:** Invoke `checkBurnOut` with a random source that always returns 0, on TNT, and cancel Pre at that
  position. Assert the TNT block remains and no `PrimedTnt` exists.
- **Verification:** confirmed. Neo's `checkBurnOut` calls `onCaughtFire` (`:261`) before `setBlock`/`removeBlock`
  (`:265`, `:267`), and Neo's `TntBlock.onCaughtFire` calls `explode`, which spawns the PrimedTnt. Forge has the same
  order at `:255`.
- **Proposed branch:** `fix/platform-fire-tnt-prime`

### EV-81: Forge/Neo hopper and dropper moves bypass TransferInventoryEvent
- **Labels:** `type: bug`, `system: platform`, `system: inventory`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** high / verified / medium (large for full non-`Container` `IItemHandler` support)
- **Source findings:** PF-03
- **Context:** Protection plugins use `TransferInventoryEvent.Pre` to stop a hopper outside a claim from draining a
  claimed chest. Loggers record hopper item flow.
- **History:** Sponge's hooks sit only on the vanilla code path (`HopperBlockEntityMixin_Inventory.java:57-138`, the
  platform `ejectItems` copies, and `DropperBlockMixin_Inventory.java:108-110`). No branch has ever hooked
  `VanillaInventoryCodeHooks`. API 7 SpongeForge had its own hooks, which were never ported.
- **Current behavior:** Forge and Neo run `insertHook`, `extractHook` and `dropperInsertHook` first and return early
  when they handle the move (`FORGE: HopperBlockEntity.java:140, 216-217`, `DropperBlock.java:59`; Neo the same).
  Every vanilla container exposes an item handler. So successful hopper pushes and pulls and dropper inserts never
  reach Sponge's code; the vanilla path runs only when the target has no handler or is full.
- **Expected behavior:** Pre is cancellable before the move, and Post fires with the slot transactions, as on vanilla.
- **Suggested fix (medium):** Add Forge and Neo mixins on the three hooks.
  - Pre: fire `callTransferPre(source, target)` when a usable handler is found. Return false on cancel, so the
    vanilla fallback doesn't run either.
  - Post: capture the slot transaction around the insert, as `forge$afterPutStackInSlots` does, then call
    `callTransferPost`.
  - Resolve the Sponge inventory with `InventoryUtil.toInventory`. Handlers that aren't a `Container` need an
    `IItemHandler` adapter; that is the large part.
- **Test plan:** A chest above a hopper holds one item, and a listener cancels Pre. After 40 ticks the item is still
  in the chest. Mirror the test for hopper → chest and dropper → chest. All pass on vanilla and fail on Forge/Neo
  today.
- **Verification:** confirmed. Forge and Neo call the hooks first (`FORGE: HopperBlockEntity.java:140, 216`,
  `DropperBlock.java:59`). Neo registers item-handler capabilities for vanilla containers (`CapabilityHooks`,
  `registerBlockEntity(ItemHandler.BLOCK, …)` with `InvWrapper`/`SidedInvWrapper`), so vanilla containers take the
  hook path. No branch references `VanillaInventoryCodeHooks`.
- **Proposed branch:** `fix/platform-hopper-transfer-events`

### EV-82: Forge/Neo EntityPlaceEvent never fires for item placement
- **Labels:** `type: bug`, `system: platform`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** high / verified / medium
- **Source findings:** PF-02
- **Context:** Claim mods (FTB Chunks, Open Parties and Claims) block placement through `EntityPlaceEvent`, and
  multiblock mods react to it.
  - Forge produces the event by snapshot capture. `onPlaceItemIntoWorld` sets `captureBlockSnapshots`, runs
    `Item.useOn`, and fires the event from `capturedBlockSnapshots` (`FORGE: ForgeHooks.java:450-514`; Neo
    `CommonHooks.java:594-660`).
  - That list is filled only inside Forge's patched `Level.setBlock`.
- **History:** `ServerLevelMixin_Tracker`'s `setBlock` override has routed every server change through Sponge's
  pipeline since 2016. It calls `super.setBlock` only for fake worlds. No branch has ever handled
  `captureBlockSnapshots`. The Sponge→Forge bridge does only BreakEvent, under `// TODO: Other event types may go here
  - break is a PoC.` (`ChangeBlockEvent_AllMixin_Forge.java:61`, `_Neo.java:61`).
- **Current behavior:** `ServerLevelMixin_Tracker.java:427-458` never calls `Level.setBlock`, so the snapshot list
  stays empty and neither `onBlockPlace` nor `onMultiBlockPlace` fires. Forge's post-place notify loop is skipped too,
  which is fine because Sponge's pipeline already did that work.
- **Expected behavior:** One `EntityPlaceEvent` per placed block, or a multi-place event for beds and doors, fired
  before the placement is committed. Cancelling it reverts the placement.
- **Suggested fix (medium):** Make the place event the platform face of Sponge's block transaction. Don't re-enable
  Forge's capture, because its notify loop would then run a second time.
  - Fill the TODO: for PLACE transactions whose root cause is a player, create `EntityPlaceEvent` or
    `EntityMultiPlaceEvent` from `transaction.original()`.
  - In `syncTo`, a cancelled platform event invalidates those transactions. The block is restored, and the item
    refund follows as the placement's child, so the cancel flows down.
  - Non-player placements already call `onBlockPlace` and need nothing.
- **Dependencies:** EV-91 (same mixin TODO; do them together), EV-90 (cancel write-back). The item refund relies on
  the item use staying a child of the placement; see EV-95's warning.
- **Test plan:** A platform listener counts `EntityPlaceEvent`, and a mock player with stone runs `useItemOn`. The
  count is 1 and the stone is placed. With the listener cancelling, the stone is absent.
- **Verification:** confirmed. Forge's `Level.setBlock` fills `capturedBlockSnapshots` (`FORGE: Level.java:228-230`).
  Sponge's override never calls it for non-fake worlds, and no Sponge code reads `captureBlockSnapshots`.
- **Proposed branch:** `fix/platform-entity-place-event`

### EV-83: Forge/Neo ExplosionEvent.Start never fires for Sponge explosions
- **Labels:** `type: bug`, `system: platform`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** high / verified / small
- **Source findings:** PF-04
- **Context:** Mods cancel `ExplosionEvent.Start` to stop explosions outright. Forge fires it only inside
  `Level.explode` (`FORGE: Level.java:752`, `NEO: :757`).
- **History:** Since the 1.16 port, Sponge redirects every explosive entity's `Level.explode` (TNT, creeper, crystal,
  fireballs, wither skull, TNT minecart, firework) into `detonateExplosive`. That calls `explode()` and
  `finalizeExplosion` directly (`ServerLevelMixin_Tracker.java:341`, `ServerLevelMixin.java:277`), and so does the
  API `triggerExplosion`. No branch has ever called the platform hook.
- **Current behavior:** `Detonate` still fires, but `Start` never does. A mod that cancels Start sees nothing, and the
  explosion proceeds.
- **Suggested fix (small):** Add `EventHooks.callExplosionStart(Level, Explosion)`, defaulting to false, and implement
  it with `onExplosionStart` on Forge and Neo. Call it in both trigger methods right after Sponge's Pre, and return
  when it is cancelled. Use a hook rather than a Pre bridge, because Pre is skipped when no Sponge plugin listens,
  which would drop Start on mod-only servers.
- **Dependencies:** After EV-45/EV-46, which reshape the same trigger methods.
- **Test plan:** A platform listener cancels Start. Prime TNT next to stone and wait 90 ticks: the stone survives and
  the listener ran once.
- **Verification:** confirmed. `onExplosionStart` is only called from `FORGE: Level.java:752`, no Sponge module
  references it, and both trigger paths call `explode()` and `finalizeExplosion` directly. Forge's
  `ExplosionEvent.Detonate`, which fires inside `explode()`, still reaches mods, so they can still filter blocks and
  entities; only Start-based cancels are lost.
- **Proposed branch:** `fix/platform-explosion-start`

### EV-84: Forge/Neo: useItemResult=FALSE also denies the block interaction
- **Labels:** `type: bug`, `system: platform`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** PF-06
- **Context:** Plugins deny item use (flint and steel, spawn eggs) while still allowing doors, levers and chests;
  that is what the two tristates on `InteractBlockEvent.Secondary` are for.
- **History:** `42f3c70d17` (2025-02) split the `useItemOn` overwrite into injections placed for vanilla's bytecode
  order. The same injection points are on api-17 and api-21.
- **Current behavior:**
  - The item gate injects at `NEW UseOnContext` (`ServerPlayerGameModeMixin_Tracker.java:181-187`). Vanilla allocates
    it after the block interaction, but Forge and Neo allocate it before `onItemUseFirst` and before the block use, so
    returning PASS there skips the block too.
  - The `PASS ordinal = 1` inject (`:212-217`) hits a different PASS on Forge/Neo, so the cancel flag and the client
    slot restore (`ServerGamePacketListenerImplMixin_Tracker.java:86-89`) never happen.
  - Sponge's Secondary fires before Forge's `RightClickBlock`, and neither sees the other's decision.
- **Suggested fix (medium):** On Forge/Neo, map Sponge's tristates onto the platform's own gate: a
  `@ModifyExpressionValue` on `onRightClickBlock` that sets `setUseItem`/`setUseBlock`. Move the positional injects
  into the vanilla module, and set the cancelled flag from the tristate directly.
- **Test plan:** A lever on stone, and a listener that sets `useItemResult(FALSE)`. A mock player with a stick uses
  the lever, and the lever toggles.
- **Proposed branch:** `fix/platform-use-item-gates`

### EV-85: DestructEntityEvent.Death fires before Forge/Neo LivingDeathEvent
- **Labels:** `type: regression`, `system: platform`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** medium / verified / medium
- **Source findings:** PF-10
- **Context:** Revive, totem and grave mods cancel `LivingDeathEvent`. Economy plugins charge on death, and stat
  trackers count deaths.
- **History:** `37a4757db3` and `10a349e632` (2025-01) made the old `ServerPlayer.die` overwrite call
  `EventHooks.callPlayerDestruction`, which ran Forge's `onLivingDeath` first. `7ed6f4f8de` (2025-01, #4159) replaced
  the overwrite with a HEAD inject that runs before Forge's patched first line, and `callPlayerDestruction` is now
  dead code. For other living entities the two events were never ordered.
- **Current behavior:** `ServerPlayerMixin.java:634-650`, `LivingEntityMixin.java:145-159` and
  `PlayerMixin_Tracker.java:52-61` fire Death at HEAD. When a mod then cancels `LivingDeathEvent`, the entity lives,
  but Sponge listeners have already acted.
- **Suggested fix (medium):** On Forge/Neo, wrap the platform `onLivingDeath` call in the three `die` methods with
  `@WrapOperation`. Call the original first; if it wasn't cancelled, fire Sponge's Death, and return true when Sponge
  cancels. Keep the HEAD injects in the vanilla module. Delete `callPlayerDestruction`, or make it this hook.
- **Dependencies:** EV-51, EV-52.
- **Test plan:** A platform listener cancels `LivingDeathEvent` for a zombie and heals it, while a Sponge listener
  counts Death events. After `hurt(generic, 1000)`, the zombie is alive and the count is 0.
- **Proposed branch:** `fix/platform-death-order`

### EV-86: SpawnEntityEvent lists entities that never joined the level
- **Labels:** `type: bug`, `system: tracker`, `system: platform`, `platform: forge`, `platform: neoforge`,
  `platform: vanilla`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** PF-11
- **Context:** Entity limiters, mob-spawn economy plugins and spawn loggers act on these events. Mods that cancel
  `EntityJoinLevelEvent` are common.
- **History:** `da8ff03cba` (2020) logs the transaction before `addNewEntity` runs.
- **Current behavior:** `ServerLevelMixin_Tracker.java:621-661` calls `logEntitySpawn` before `addNewEntity`. Forge and
  Neo post `EntityJoinLevelEvent` inside `addNewEntity` and return false when it is cancelled; vanilla returns false
  on a duplicate UUID. The never-added entity is still emitted (`SpawnEntityTransaction.java:96-104`).
- **Suggested fix (small):** Use `@WrapOperation` on `addNewEntity`. Fire Pre and return false on cancel as today,
  call the original, and log the spawn only when it returned true.
- **Test plan:** A platform listener cancels `EntityJoinLevelEvent` for pigs. Spawn a pig in a plugin phase; no
  `SpawnEntityEvent` contains it.
- **Verification:** confirmed. The inject sits at the `addNewEntity` INVOKE and logs the spawn before the call.
- **Proposed branch:** `fix/spawn-event-after-join`

### EV-87: Forge/Neo fake players are recorded as creators and notifiers
- **Labels:** `type: bug`, `system: platform`, `system: tracker`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** ON-12
- **Context:** Mod machines (block breakers and placers, deployers, turtles) act through `FakePlayer`s. Protection
  plugins expect `FAKE_PLAYER` and the machine owner, not a synthetic UUID as `CREATOR`.
- **History:** stable-7 refused to track fake players at the source (`SpongeImplHooks.isFakePlayer`). The api-8
  rewrite added `bridge$isFakePlayer`, but no platform has overridden it on api-8, api-11, api-14 or api-21.
- **Current behavior:** `PlatformEntityBridge.java:53-55` always returns false. So the fake-player branch in
  `applyCommonInteractContext` (`SCEF:374-380`) never runs, and PLAYER_INTERACT records the fake player as creator and
  notifier (`ServerPlayerGameModeMixin_Tracker.java:122-126`). Only the default Forge profile is filtered, and only on
  read (`WorldCategory.java:57-60`).
- **Suggested fix (small):** Override `bridge$isFakePlayer` in a Forge and a Neo `ServerPlayer` mixin with an
  `instanceof FakePlayer` check. Skip creator/notifier for fake players in PLAYER_INTERACT, and drop their UUIDs in
  `addTrackedBlockPosition`, as stable-7 did.
- **Test plan:** A `FakePlayer` places a block. The event has `FAKE_PLAYER`, its `CREATOR` isn't the fake profile, and
  the block isn't owned by the fake UUID.
- **Verification:** confirmed. No module overrides `bridge$isFakePlayer`.
- **Proposed branch:** `fix/platform-fake-player`

### EV-88: Changes made in Forge/Neo mod listeners carry no mod container
- **Labels:** `type: bug`, `system: platform`, `system: cause`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** medium / likely (the missing container is verified; the mod lookup at dispatch
  isn't built yet) / medium
- **Source findings:** CT-09
- **Context:** Sponge listeners push their `PluginContainer` (`SpongeEventManager.java:367-375`). Protection plugins
  on SpongeForge whitelist or blame mods by container. Without it, a mod reacting to a player's BreakEvent with its
  own block changes looks exactly like the player.
- **History:** Both buses were ported with `createListenerContext(event, null)`. `1123dd19d4` (2025-12-30) added the
  event, still without a plugin. The same holds on api-14 and api-21.
- **Current behavior:** Forge's `SpongeEventBus.post` (`forge/…/launch/event/SpongeEventBus.java:126-133`) opens an
  empty frame and listener context per listener. Neo (`:44-67`) opens one for the whole post.
- **Suggested fix (medium):** Record the active `ModContainer` when each listener is registered, and push the matching
  `PluginContainer` per listener. On Neo this needs per-listener dispatch.
- **Test plan:** A test-mod BreakEvent listener places a block. The placement's `first(PluginContainer)` is the test
  mod.
- **Proposed branch:** `fix/platform-listener-plugin-cause`

### EV-89: Forge EntityItemPickupEvent ALLOW skips Sponge's pickup event
- **Labels:** `type: bug`, `system: platform`, `system: inventory`, `platform: forge`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** PF-16
- **Context:** Backpack and auto-pickup mods return ALLOW and insert the stack themselves.
- **Current behavior:** Forge's `playerTouch` short-circuits with `hook == 1 || … || add(...)`
  (`FORGE: ItemEntity.java:373-376`), so Sponge's redirected `add` (`ItemEntityMixin_Inventory.java:39-43`) never runs.
  Neo still always calls `add`.
- **Suggested fix (small):** A Forge-only `@WrapOperation` on `onItemPickup`. When it returns 1, fire Sponge's Pre and
  return -1 on cancel.
- **Test plan:** A platform listener returns ALLOW and a Sponge counter sees one pickup.
- **Proposed branch:** `fix/forge-pickup-allow`

## Theme 11: Dual-bus event bridge (Forge/NeoForge)

How the bridge works: `ForgeEventManager` and `NeoEventManager` wrap the platform bus, and five events are bridged
(BreakEvent, ItemTossEvent, EntityTravelToDimensionEvent, PlayerChangedDimensionEvent, and `ChangeBlockEvent.All` as
BreakEvent only). Both directions use the same order:
1. Sponge `beforeModifications` listeners run, and only they are synced into the platform event.
2. Platform listeners run.
3. The platform result is synced back.
4. The normal Sponge listeners run.

The design comes from the 2021 proof of concept, PR #3503 (`29f1eccbae`). The PF auditor's overall advice is to make
each platform event the face of the matching Sponge transaction, rather than a parallel synthetic event.

### EV-90: Sponge cancellation of platform-originated bridged events is lost
- **Labels:** `type: bug`, `system: platform`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** medium / verified / small
- **Source findings:** PF-08
- **Context:** Sponge listeners default to running after modifications (`RegisteredListener.java:102-114`), after the
  platform listeners, and plugins expect `setCancelled(true)` to work.
- **History:** The 2021 design; `NeoEventManager` copied it in `46fd879eba`.
- **Current behavior:** `postDualBus` never writes a cancel from the normal Sponge listeners back to the platform
  event (`ForgeEventManager.java:158-179`, `NeoEventManager.java:147-168`). Forge's `post` returns Sponge's result,
  but `onBlockBreakEvent` reads `isCanceled()`. Neo's `post(T)` discards the result entirely (`:104-113`). So the
  synthetic BreakEvent cancel (Forge, Neo) and the ItemToss cancel (Neo) are lost.
- **Suggested fix (small):** After the normal listeners run, copy a Sponge cancel onto the platform event when it is
  cancellable. Return that state from Forge's `post` too.
- **Dependencies:** EV-91, EV-92 and EV-93 build on this.
- **Test plan:** Neo: a default-order Sponge listener cancels Dispense. `onPlayerTossEvent` returns null and no item
  spawns.
- **Verification:** confirmed. `postDualBus` ends with the after-modifications Sponge post and writes nothing back, and
  `ForgeHooks.onBlockBreakEvent` reads `event.isCanceled()`.
- **Proposed branch:** `fix/bridge-cancel-writeback`

### EV-91: BreakEvent and ChangeBlockEvent.All are bridged both ways
- **Labels:** `type: bug`, `system: platform`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** medium / likely (the path is traced; the double count needs a runtime check) /
  medium
- **Source findings:** PF-07
- **Context:** Loggers record every `ChangeBlockEvent.All`, and mods use BreakEvent for quests, XP and protection.
  Duplicate events corrupt both.
- **History:** The 2021 proof of concept wired both directions at once.
- **Current behavior:** For one survival break:
  1. Forge posts BreakEvent, which the bridge turns into a synthetic one-transaction `All` for Sponge, before
     anything has changed (`BlockEvent_BreakEventMixin_Forge.java:71-93`).
  2. The tracker posts the real `All`.
  3. `ChangeBlockEvent_AllMixin_Forge.java:49-64` then creates a second BreakEvent for every BREAK transaction with
     any player anywhere in the cause, after the block is already air. That includes indirect breaks, such as the cane
     above a broken cane.
- **Expected behavior:** Exactly one platform BreakEvent, before the break, and one real Sponge `All`.
- **Suggested fix (medium):** Map platform BreakEvent to Sponge `ChangeBlockEvent.Pre`, not to a synthetic `All`.
  Create a Sponge→platform BreakEvent only for transactions Forge didn't already announce, recording the positions
  with a `@WrapOperation` on `onBlockBreakEvent`/`fireBlockBreak`, and only when the cause root is the player. The
  Forge pre-check then becomes the parent decision of `destroyBlock`, and tool damage, the block change and the drops
  hang under it.
- **Dependencies:** EV-90. Same PR as EV-82.
- **Test plan:** A mock player's `destroyBlock` produces one `All` with a BREAK at the position (vanilla gives 1,
  Forge/Neo give 2 today). On Forge, it also produces one BreakEvent.
- **Proposed branch:** `fix/bridge-break-event`

### EV-92: ItemTossEvent bridge doubles DropItemEvent.Dispense per drop
- **Labels:** `type: bug`, `system: platform`, `system: inventory`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** medium / likely (the double count needs a runtime check) / transactionalize
- **Source findings:** PF-09
- **Context:** Anti-drop plugins (spawn, jail, minigames) and item loggers listen to `DropItemEvent.Dispense`.
- **History:** Before `d0193461c3` (2025-01), Sponge overwrote `Player.drop`, so mods never saw ItemTossEvent. That
  commit added a platform→Sponge bridge but left the tracker path, which already produces the drop event.
- **Current behavior:** On a Q-drop, ItemTossEvent fires a synthetic Dispense
  (`ItemTossEventMixin_Forge.java:72-84`), and then the packet unwinds into `ChangeInventoryEvent.Drop`, which is also a
  `DropItemEvent.Dispense` (`DropFromPlayerInventoryTransaction.java:58-75`). Listeners run twice. On Forge, a Sponge
  cancel of the synthetic event returns null after the stack has already left the inventory, which is Forge's
  documented "removed from the system" behavior. Whether the item comes back depends on the plugin also cancelling the
  second event.
- **Expected behavior:** One Sponge drop event per drop. Cancelling it keeps the item, and mods still see exactly one
  ItemTossEvent.
- **Suggested fix (transactionalize). Rewritten to keep the invariant:** The auditor proposed letting a cancelled
  toss remove its entity from `entities()`, so that its spawn is cancelled and "the drop transaction parent then
  restores the slot". That has a child cancel roll back its parent, so I changed it:
  - Stop posting ItemTossEvent inside `onPlayerTossEvent`, with a `@WrapOperation` on the bus post.
  - Bridge Sponge→platform from the drop transaction's own event (`ChangeInventoryEvent.Drop` with a player root),
    one ItemTossEvent per drop. A Q-press drops a single stack.
  - A platform cancel cancels that parent drop event. The slot restore and the item-entity removal follow as its
    children.
  - A plugin removing entities from `entities()` keeps today's semantics, and no parent restore is inferred from a
    cancelled child.
  - Interim minimal fix: return null from `bridge$createSpongeEvent()`, so only the tracker's event reaches Sponge.
- **Dependencies:** EV-90.
- **Test plan:** A mock player holding one dirt calls `drop(false)`: one Dispense (two today on Forge/Neo). With
  every Dispense cancelled, the dirt is back in hand.
- **Proposed branch:** `fix/bridge-item-toss`

### EV-93: ServerChatEvent and PlayerChatEvent.Submit are not bridged
- **Labels:** `type: bug`, `system: platform`, `platform: forge`, `platform: neoforge`
- **Severity / confidence / scale:** medium / verified (ordering) / medium
- **Source findings:** PF-12
- **Context:** Mute, anti-spam and filter plugins cancel or rewrite chat, while Discord-bridge mods read
  `ServerChatEvent`.
- **History:** No bridge since the api-8 SpongeForge port. API 7 SpongeForge mapped chat in its own repository.
- **Current behavior:** Forge fires `ServerChatEvent` in `handleChat` (`FORGE: ServerGamePacketListenerImpl.java:1211-1215`).
  Sponge fires Submit later, around `broadcastChatMessage` (`PlayerListMixin.java:617-655`). Mods relay messages that
  Sponge then cancels, and relay the original text when Sponge rewrites it. A mod's cancel does reach Sponge, but not
  the other way round.
- **Suggested fix (medium):** Fire Submit at the platform hook, with `ServerChatEvent` as its platform face (a
  `ForgeEventBridge_Forge` that syncs message and cancel). Mark the message as decided, so `PlayerListMixin` doesn't
  fire Submit a second time.
- **Dependencies:** EV-90.
- **Test plan:** A Sponge listener cancels Submit. The Forge chat hook returns null, and a platform `ServerChatEvent`
  listener sees it cancelled.
- **Proposed branch:** `fix/bridge-chat-submit`

## Theme 12: Cancellation that arrives after the effect

The parent/child design works only when the cancellable decision is the parent of what it permits. In both issues
below, the decision is posted after its consequences have been committed as siblings.

### EV-94: Natural MoveEntityEvent fires after the move's block side effects
- **Labels:** `type: bug`, `system: tracker`, `system: api`, `platform: all`
- **Severity / confidence / scale:** medium / verified / transactionalize
- **Source findings:** EO-05
- **Context:** Region plugins cancel `MoveEntityEvent` to keep mobs out. The API presents it as cancellable movement,
  so the move's consequences should go with it.
- **History:** It has been designed this way since stable-7, where `TrackingUtil.tickEntity` posted the move event
  after `onUpdate`. The same holds on api-14 and api-21.
- **Current behavior:** `TrackingUtil.tickEntity` (`:102-127`) runs the whole tick first. That includes
  `Entity.move`, which presses plates and tripwires and triggers berry bushes and powder snow, and `checkFallDamage`,
  which tramples farmland. Only then does it post the move event (`:119`, `SCEF:399-421`). On cancel it just calls
  `moveTo(old)`. The block changes are siblings, so they still commit, and `CollideBlockEvent` and
  `DamageEntityEvent` have already been posted.
- **Expected behavior:** Cancelling the move cancels what the move did.
- **Suggested fix (transactionalize):** Make the movement a parent transaction. Wrap `Entity.move` for non-player
  entities, gated by `ShouldFire.MOVE_ENTITY_EVENT`, in a `MoveEntityTransaction` logged with `logTransaction` plus
  `pushEffect`. Its event is the `MoveEntityEvent`, its `restore` moves the entity back, and the trample and plate
  changes nest under it and cascade on cancel. A cheaper, partial alternative is a pre-move event at `Entity.move`
  HEAD with the proposed destination.
- **Dependencies:** R1.
- **Test plan:** `MovementGameTests.cancelledMoveDoesNotTrample`: a zombie falls 2 blocks onto farmland while moves are
  cancelled. The farmland stays farmland.
- **Verification:** confirmed. The move event is posted inside the entity tick context, after `tick.run()`
  (`TrackingUtil.java:117-119`).
- **Proposed branch:** `fix/natural-move-transaction`

### EV-95: Nested GROWING phase commits growth before the bone-meal use
- **Labels:** `type: bug`, `system: tracker`, `platform: all`
- **Severity / confidence / scale:** low / verified for dispensers (an existing known-issue gametest), likely for
  players / transactionalize
- **Source findings:** EO-07
- **Context:** Under the invariant, the use of the item is the parent and the growth its child. Today the growth is
  posted and committed first, so a plugin that cancels the bone-meal consumption can't stop the growth.
- **History:** `TrackingUtil.growWithBonemeal` (`:354-371`) opens its own GROWING phase; `22bfd6833f` centralized it
  on this branch. The dispenser case is a known issue: `DispenserBehaviorGameTests.java:724-732`,
  `boneMealSlotChangeCancelled`, `required = false`.
- **Current behavior:** GROWING unwinds and posts the growth before `stack.shrink(1)`. For players, the inventory
  transaction is logged afterwards (`ServerPlayerGameModeMixin_Tracker.java:194-212`) and posted at PLAYER_INTERACT's
  close.
- **Expected behavior:** `ChangeInventoryEvent` first, then the growth's `ChangeBlockEvent.All`. Cancelling the
  consumption cancels the growth. Cancelling the growth leaves the meal consumed, as `boneMealCancelled` already
  asserts.
- **Suggested fix (transactionalize):** Use the "inventory first" structure of
  `ServerGamePacketListenerImplMixin_Inventory.impl$onHandleUseItem` (`:133-145`). Log the consumption with
  `logPlayerInventoryChangeWithEffect` before the use. When the enclosing context tracks blocks, run the growth under
  that effect instead of a separately unwinding phase.
- **Scope warning (added):** EO-07 states this as a general rule for nested phases. Do not apply it to block
  placement. There the item use must stay a child of the placement, so that a denied placement refunds the item, which
  is today's behavior and what EV-82 relies on. Limit the change to consumptions whose block change is a consequence
  of the use, like bone meal, where `boneMealCancelled` already fixes the semantics.
- **Dependencies:** R1, EV-08.
- **Test plan:** `GrowthGameTests.playerBoneMealConsumptionCancelled`: cancel `ChangeInventoryEvent`, and the wheat
  stays at age 0 with the meal kept. Flip `boneMealSlotChangeCancelled` to `required = true`.
- **Proposed branch:** `fix/bonemeal-consumption-parent`

## Theme 13: Mixin registration and configuration debt

### EV-96: Core mixins left unregistered since the 1.16 config reset
- **Labels:** `type: regression`, `system: api`, `platform: all`
- **Severity / confidence / scale:** low / verified / small. The `RaidMixin` part is a hard API failure, worth raising
  if Raid API use matters.
- **Source findings:** MT-12 (registration part), PF adj (EnderDragon)
- **History:** `f9255bd736` (2020-07-03) moved every mixin config aside to add mixins back "a bit at a time". Diffing
  the configs against the classes on disk finds 10 core mixins still unregistered on api-12. api-14 (`dac0c11384`)
  re-registered `TntBlockMixin`, `BeaconBlockEntityMixin` and `SnowGolemMixin`; the rest are still missing on api-21.
- **Current behavior:** **Compiler check:** none of the names below appear in `mixins.sponge.core.json`.
  - `HopperBlockEntityMixin` is the only place a hopper took its notifier from an absorbed item's creator, so that
    attribution is dead.
  - `RaidMixin` is missing, so `RaidMixin_API.java:78, 83` and `AbstractRaiderData.java:52` cast to `RaidBridge` and
    throw `ClassCastException`.
  - `Keys.CAN_GRIEF=false` is ignored for snow golems, the ender dragon and villager farming. `SnowGolemMixin` is
    unregistered. `EnderDragonMixin` targets the removed `Material.FIRE` and wouldn't apply even if registered (the
    PF auditor saw it as a `require = 0` slice that never applies; both readings end the same). `HarvestFarmlandMixin`
    has its handler arguments in the wrong order.
  - `BeaconBlockEntityMixin` targets a method that no longer exists. `MerchantOfferMixin` is unregistered too.
    `DispenserBlockEntityMixin` (empty) and `SpawnerBlockEntityMixin` are obsolete.
- **Suggested fix (small):**
  - Register `HopperBlockEntityMixin` and `RaidMixin`.
  - Retarget `SnowGolemMixin` (or port api-14's `_Vanilla`/`_Neo` split). Retarget `EnderDragonMixin` to 1.21
    `checkWalls`, and fix `HarvestFarmlandMixin`'s argument order.
  - Decide on `BeaconBlockEntityMixin`. Delete `DispenserBlockEntityMixin`, `SpawnerBlockEntityMixin` and
    `MerchantOfferMixin` unless they are wanted.
- **Dependencies:** EV-48 (the TNT mixin is part of the same sweep). EV-97.
- **Test plan:** A snow golem with `CAN_GRIEF=false` walks on grass for 40 ticks and leaves no snow. `Raid#waves()` on
  a started raid doesn't throw.
- **Verification:** confirmed in part. `TntBlockMixin`, `RaidMixin`, `SnowGolemMixin`, `HopperBlockEntityMixin`,
  `EnderDragonMixin`, `BeaconBlockEntityMixin` and `MerchantOfferMixin` are absent from `mixins.sponge.core.json`, and
  the registered `RaidMixin_API` casts to `RaidBridge`. The retarget details were not re-checked.
- **Proposed branch:** `fix/register-lost-core-mixins`

### EV-97: Injectors that silently stop applying after an update
- **Labels:** `type: bug`, `system: platform`, `platform: all`
- **Severity / confidence / scale:** low / verified / small
- **Source findings:** MT-12 (config part), PF-01 and PF-05 (require advice), PF adj
- **Context:** Several update breaks above (EV-79, EV-80, EV-96's ender dragon) were silent because the injector was
  allowed to match nothing.
- **Current behavior:** `src/mixins/resources/mixins.sponge.inventory.json:113-115` sets `"defaultRequire": 0`. The
  Forge and Neo inventory configs have no `parent`, so Mixin's default of 0 applies to them too. `FireBlockMixin_Forge`
  and `_Neo` use `require = 0, expect = 0`. The MT auditor checked every common and vanilla inventory target against
  1.21.1 and found all of them present today; Forge and Neo targets were not checked.
- **Suggested fix (small):** Set `defaultRequire: 1` on the inventory configs, or give the Forge and Neo configs a
  `parent`. Mark the few genuinely optional injectors `require = 0` one by one, and drop `require = 0` from the fire
  and damage injectors as EV-79 and EV-80 rewrite them.
- **Test plan:** The server boots on all three platforms with `require` at 1. A deliberately broken target fails at
  boot.
- **Proposed branch:** `fix/mixin-require-defaults`

### EV-98: Tracker per-block config is only loaded for some blocks
- **Labels:** `type: bug`, `system: tracker`, `system: platform`, `platform: all`
- **Severity / confidence / scale:** low / likely / small
- **Source findings:** MT-13 (tracker-config part), PF-15
- **Context:** Admins disable bulk capture or events for laggy crops and machines in the tracker config, and
  auto-populate is meant to list every block.
- **History:** The vanilla initialization runs in `Blocks.<clinit>` and skips non-random-ticking blocks
  (`BlocksMixin_Vanilla_Tracker.java:46-53`, `TODO Not the best check`). Forge and Neo hook the lazy
  `lootTableSupplier` read in `BlockBehaviour.getLootTable` instead (`BlockBehaviorMixin_Forge_Tracker`,
  `BlockMixin_Forge_Tracker.java:46`, `BlockMixin_Neo_Tracker.java:46`), from `ad2ef16e9f` (2021).
- **Current behavior:** Blocks with only scheduled ticks (observers, repeaters, falling blocks) get no config entry,
  so `BlockTickContext.java:58-59` ignores admin settings for them. Modded blocks registered through `DeferredRegister`
  tick with default flags until their drops are first computed, and are not auto-populated.
- **Suggested fix (small):** Refresh tracker state for every `BuiltInRegistries.BLOCK` entry after the registry
  freezes, as `EntityTypeMixin_Tracker` and `BlockEntityTypeMixin_Tracker` already do, and drop the loot-table hook.
- **Test plan:** A test block with `randomTicks()` and block events disabled in the tracker config is random-ticked
  before any break, and no `ChangeBlockEvent.All` fires. Repeat with an observer.
- **Proposed branch:** `fix/tracker-config-all-blocks`

---

## Minor

These are low-value items, adjacent observations, and cleanups. Each is worth a line in an umbrella issue or a
drive-by fix, but not an issue of its own. Items marked *unverified* were seen in passing and need checking first.

- **M-01** (ON-17, CT adj): Every creator/notifier write re-serializes the holder's Sponge data compound
  (`CreatorTrackedMixin_Tracker.java:60-77` → `DataHolderProcessor.java:45-67`). That happens twice per attributed
  scheduled tick, and on every block-entity add, including chunk load. Fix: set the fields only, and sync on save.
  Relatedly, internal offers such as `Keys.NOTIFIER` in `AttackEntityPacketState.unwind` (`:103-110`) fire
  plugin-visible `ValueChange` events without a `ShouldFire` guard. *Reasoned, not measured.*
- **M-02** (MT-13): No creative-click debounce (`ServerGamePacketListenerImplMixin_Inventory.java:76`), so every
  creative slot packet fires `ClickContainerEvent.Creative`. stable-7 ignored repeats within 100 ms.
- **M-03** (MT-13): A cancelled or modified shift-craft `CraftItemEvent.Preview` only resends slot 0 to the client,
  and the server result slot is left alone (`ContainerBasedTransaction.java:288-308`). The crafting events never put
  the click event in their cause (`:258, :288`).
- **M-04** (MT-13, ME adj): Armor stands ignore `DestructEntityEvent.Death#keepInventory`
  (`ArmorStandMixin.java:134-144`, `TODO event.keepInventory()`).
- **M-05** (MT adj): In `ArmorStandMixin`, `impl$beforeBrokenByPlayer` (`:134`) and `impl$fireDamageEventSecondPunch`
  (~`:157`) inject at the same call. Because of declaration order, Death is posted before the `DamageEntityEvent` that
  can still cancel the kill.
- **M-06** (CT adj): `CommandState.associateNeighborStateNotifier` and `attemptWorldKey` look for
  `getSource(Player.class)` (`CommandState.java:84-89, 97-103`), but the source is a `CommandSourceStack`, so they
  never match. Commands therefore record no notifier.
- **M-07** (CT adj): `GeneralGenerationPhaseState.shouldProvideModifiers` returns false (`:87-89`), so feature
  generation's generator and feature causes are never pushed.
- **M-08** (CT adj): `ServerLevelMixin.bridge$triggerExplosion` passes the `Optional` itself as the phase source
  (`ServerLevelMixin.java:270-272`). The tracker path unwraps it.
- **M-09** (CT adj): Queueing any non-piston block event (chest lid, note block, bell) fires a `ChangeBlockEvent.Pre`
  at the block's own position (`ServerLevelMixin_Tracker.java:293-297`).
- **M-10** (ON adj, outside the event lens): `ChunkSerializerMixin_Tracker#impl$readSpongeLevelData` redirects
  `ChunkAccess#setLightCorrect` and never calls it (`:91-127`). Every loaded chunk keeps `isLightCorrect == false`,
  and has since `5ce8e0dc32`. *Verify the lighting impact.*
- **M-11** (ON adj, likely): `AnimalMixin#impl$cancelSpawnResultIfMarked` adds the offspring itself, and vanilla
  then adds it again (`AnimalMixin.java:46-64`). *Verification:* the order is confirmed in bytecode.
  `Animal.spawnChildFromBreeding` calls `finalizeSpawnChildFromBreeding` (39) and then `addFreshEntityWithPassengers`
  (44). The second add fails on the duplicate UUID, but per EV-86 its spawn is logged first, so the offspring is
  likely listed twice in `SpawnEntityEvent`.
- **M-12** (ON, TX, ME, MT adj): Off-thread entity adds skip `SpawnEntityEvent.Pre` and capture ("TODO - async entity
  spawn logging", `ServerLevelMixin_Tracker.java:634-636`). The vanilla entity manager isn't thread-safe anyway.
- **M-13** (ON adj): The interact-entity packet states unwind only when something was captured, so interactions that
  capture nothing fire nothing afterwards. That is the gap #3463 describes.
- **M-14** (TX adj): `generateEventForTransaction` pushes the parent event onto the same frame once per child-bearing
  transaction (`TransactionalCaptureSupplier.java:331`), which duplicates causes.
- **M-15** (TX adj, design): Side effects outside the world are applied before `ChangeBlockEvent.All` and are never
  rolled back on cancel. Examples: stats, awards and food exhaustion in `Block.playerDestroy`, break particles, and
  `gameEvent(BLOCK_DESTROY)` sculk state (`ServerLevelMixin_Tracker.java:491-494`).
- **M-16** (TX adj): When `allowsBulkEntityCaptures()` is false, `tracker$throwPreEventAndRecord` fires only
  `SpawnEntityEvent.Pre` and lets the spawn through, with no `SpawnEntityEvent` (`ServerLevelMixin_Tracker.java:658-660`).
- **M-17** (TX adj): The `isContainerEventAllowed` gate in `ContainerBasedTransaction.generateEvent` is dead code
  (`filter(b -> !b).findAny().orElse(false)`, `:121-127`). If it were made live, `ClickMenuTransaction` would reject
  the normal case (`:105-113`).
- **M-18** (EO adj): `UseItemStackEvent.Replace` fires only when `finishUsingItem` returns a different stack
  (`LivingEntityMixin.java:423-458`). Most food returns the same, shrunk stack, so it never fires.
- **M-19** (EO adj): The `entity-event-creation` tracker flag (`PhaseContext.allowsEntityEvents`) is never read, and
  `SpawnEntityEvent.Pre` fires regardless (`ServerLevelMixin_Tracker.java:645-655`).
- **M-20** (EO adj, design): Cancelled transactions are restored only after every event of the unwind has been posted
  (`TransactionalCaptureSupplier.java:189-229`). Listeners of later batches see the cancelled change still applied, and
  a later `postProcessEvent` at the same position can be overwritten by the restore.
- **M-21** (ME adj, *unverified*): Natural move and rotate events (`TrackingUtil.java:118-123`) fire only for
  root-ticked entities, so passengers fire none. `ServerPlayer` ticks also run `callNaturalMoveEntityEvent` alongside
  the packet-driven move events; check for double posting.
- **M-22** (ME coverage table): A campfire's `placeFood` fires no `CookingEvent.Start`. `DestructEntityEvent` fires
  only for non-living removal (`EntityMixin_Tracker:147`), so a living entity's despawn posts nothing.
- **M-23** (PF adj, verified in code): Bed, respawn-anchor and wind-charge explosions go through `Level.explode` with
  no Sponge `ExplosionEvent.Pre`. See EV-45 for the decay side. *Verification:* `createExplosionEventPre` is built only
  in `ServerLevelMixin.java:260` and `ServerLevelMixin_Tracker.java:314`, and no module overrides or injects
  `ServerLevel.explode`.
- **M-24** (PF adj): On Forge/Neo, `AbstractFurnaceBlockEntityMixin_Forge`/`_Neo` fire `CookingEvent.Finish` before the
  input is shrunk, and vanilla fires it after (`shift = AFTER`), so the inventory state in the event differs by
  platform.
- **M-25** (MT adj, verified): The `ChangeEntityWorldEvent.Post` arguments are swapped at `EntityMixin.java:265-271`
  and `TeleportCommandMixin.java:178-184`. The generated factory order is `originalWorld, destinationWorld,
  originalDestinationWorld` (`ca49b0824d`, 2021). Fix it during the EV-54 backport. *Verification:* the generated
  `ChangeEntityWorldEvent$Post$Impl` constructor assigns its arguments in that order
  (`SpongeAPI/build/generated/event-factory`).
  Both sites pass `originalDestinationWorld` third and `destinationWorld` fourth, so a Pre redirect shows up inverted.
  `ServerPlayerMixin.java:515-521` passes them in the right order.
- **M-26** (PF adj): `NeoEventManager.post(EventPriority, T)` throws `IllegalStateException` (`:119-121`). Neo never
  calls it, but any mod that does will crash.
- **M-27** (PF adj, parity): The vanilla-only `LivingEntityMixin_Attack_Impl` widens wolf-owner kill credit to
  `TamableAnimal`, and the Forge/Neo mixins don't.
- **M-28** (MT adj): On api-12, `CloseMenuTransaction#absorbSlotTransaction` (crafting-grid returns on close) produces
  no event. Also, `ServerPlayerMixin_Inventory.java:95` and `ServerPlayerMixin_Shared_Inventory.java:58` both declare a
  non-`@Unique` private `inventory$menuProvider`; check that the two configs never apply together.
- **M-29** (MT TODO table, relevant but low):
  - Transfer Post is silently skipped when the source or destination isn't a Sponge inventory
    (`InventoryEventFactory.java:331, 370, 400`).
  - Pickup grouping (`InventoryBasedTransaction.java:104`).
  - Block-inventory drops use Sponge's RNG and velocity instead of `Containers.dropItemStack` (`ContainerUtil.java:120`).
  - The `InteractItemEvent.Primary` air swing uses a fixed reach of 5.0, though reach has been an attribute since
    1.20.5 (`ServerGamePacketListenerImplMixin.java:389`).
  - Forge listener spam (`AbstractContainerMenuMixin_Inventory.java:301`).
  - Boss bars and closing containers on a world change (`ServerPlayerMixin.java:509-510`).
  - `CollideBlockEvent` target side (`SCEF:554`), and the hand-built Pre cause (`SCEF:246`).
  - The per-thread stack print in `CauseTrackerCrashHandler.java:35`.
- **M-30** (MT TODO table, obsolete; delete):
  - The unreachable `generateEvent`, `restore` and `reopen` in `OpenMenuTransaction`/`CloseMenuTransaction`. api-14
    already removed them.
  - `DedicatedServerMixin_Tracker.java:67`'s `BLOCK_PROTECTED` TODO.
  - `TrackingUtil.java:446`'s "gather custom data".
  - `ContainerBasedTransaction.java:129`'s commented-out warning.
  - The commented-out reach redirect in `ServerGamePacketListenerImplMixin_Vanilla.java:90-96`.
  - The commented vanilla mirror lines in the `*Effect` classes. Keep them if they are wanted as documentation.

## Coverage gaps

This section merges what each lens report listed as not covered, adds what the verification pass found that no lens
examined, and lists the issues the verification pass did not re-check. None of the auditors or the verifier ran Gradle
or gametests. Every finding comes from reading source and `javap` output. These areas were left open:

- **Not re-checked by the verification pass** (their confidence is still the compiler's): EV-19, EV-20, EV-21, EV-23,
  EV-25, EV-27, EV-31, EV-36, EV-38, EV-40, EV-41, EV-42, EV-46, EV-49, EV-55, EV-58, EV-61, EV-62, EV-64, EV-68,
  EV-71, EV-72, EV-73, EV-74, EV-75, EV-76, EV-77, EV-78, EV-84, EV-85, EV-88, EV-89, EV-91, EV-92, EV-93, EV-95,
  EV-97, EV-98. Of the Minor items, only M-11, M-23 and M-25 were re-checked.
- **Needs a runtime check before or while fixing:**
  - batch shapes (EV-01, EV-02) and the HEAD-inject order (EV-04)
  - the stale `close()` strand in a pooled supplier (EV-04)
  - the falling-block duplication (EV-03), the unwinding triggers (EV-13) and the null-title disconnect (EV-78)
  - the flint-and-steel TNT duplication (EV-08) and the duplicate offspring add (M-11)
  - double counts on Forge/Neo (EV-91, EV-92)
  - the piston owner chain (EV-23), the api-14 creeper ghost (EV-47) and the jukebox eject case (EV-60)
  - the Wither `ClassCastException` (EV-49), crash consistency (EV-27), and the explosion decay table (EV-45)
  - the gameplay impact of the same-block check (EV-10) and of frameless cause pushes (EV-44)
  - the root cause of #4227
- **Inventory:**
  - crafting and shift-click transactions, menu open and close, trade selection, carried-item and creative clicks
  - `broadcastChanges` slot capture, and the causes of `ClickContainerEvent`, `ChangeInventoryEvent` and
    `TransferInventoryEvent`
  - container, crafting and trade ordering
  - `CraftItemEvent.Preview` custom results, `EnchantItemEvent` and `UpdateAnvilEvent` outputs
- **Tracker internals:** `TileEntityPipeline`, `AddTileEntity`, `SetAndRegisterBlockEntityToLevelChunk`,
  `RestoringBlockPhaseState` nested restores, and async or off-thread capture. The verification pass found that
  `completePhase` matches by state (EV-14). Nobody audited the other places where the tracker compares states where
  it means contexts.
- **Forge/Neo:**
  - `IItemHandler` and capability inventories beyond hoppers and droppers, including whether
    `InventoryUtil.toInventory` works on non-`Container` handlers
  - Forge/Neo inventory mixin targets checked against the patched classes (their configs also default to `require 0`)
  - `SpongeEventBus` ordering relative to Sponge listeners, and fake players beyond the bridge checks
  - Forge's own place and break events feeding the tracker, and mod block entities that don't extend vanilla tickers
    (ON)
  - where Sponge's `ChangeBlockEvent.Pre` sits relative to Forge's `mineBlock` on a break (TX)
  - Platform events not traced: `FluidPlaceBlockEvent`, `NeighborNotifyEvent`, `CropGrowEvent`,
    `FarmlandTrampleEvent`, `SaplingGrowTreeEvent` and `EntityMobGriefingEvent`. Chunk and level load and unload
    platform events were not traced either. `LivingDropsEvent` against `DropItemEvent.Destruct` was only read; it looks
    consistent.
  - Ordering not checked: `AttackEntityEvent`, `EntityInteract`, `LeftClickBlock` and `RightClickItem` against Sponge's
    interact events; `ProjectileImpactEvent` against `CollideEntityEvent.Impact`; Neo's damage-container events beyond
    `actuallyHurt` (`LivingIncomingDamageEvent`, `LivingShieldBlockEvent`).
  - The api-14+ damage restructure: no `*_Attack_Impl` mixins exist there, so nobody checked whether EV-79's class of
    bug exists in the new Forge/Neo damage code.
- **Cause:** `MOVEMENT_TYPE`, `PORTAL`, `PORTAL_LOGIC`, `DISMOUNT_TYPE` and `ROTATION` on teleports; the command keys
  `AUDIENCE`, `SUBJECT` and `LOCATION`; dragon and teleport phases; client-side tracker paths; mod fake-player paths
  beyond `applyCommonInteractContext`.
- **Owner:**
  - entity creator carry-over on a dimension change
  - item-entity merges, vehicle and hanging-entity drops, raids, weather lightning, and TNT and hopper minecarts
  - plugin-driven phases (`BlockWorker`, scheduled tasks, volume streams), traced individually
- **Ordering:** pistons (recently reworked in `1c22ba9406` and `17f5f96e56`), scheduled-tick ordering, the command and
  worldgen phases, portals, projectile impact against damage, leaf decay, sapling growth, the end dragon, chunk-load
  spawns and async chat.
- **API surface:**
  - setter semantics of chat, connection, command, advancement and criterion events
  - whether `InteractBlockEvent.Secondary`'s `Tristate.TRUE` forces anything
  - `DamageEntityEvent` coverage for non-living entities (fireball deflection and interaction entities weren't
    checked), and damage-modifier correctness
  - campfire `CookingEvent.Start` (`placeFood` posts nothing) appears only in ME's coverage table
- **Never examined by any lens (noticed during verification):**
  - World and chunk lifecycle events (`LoadWorldEvent`, `UnloadWorldEvent`, `ChunkEvent.*`): their causes, ordering
    and cancellation. ME only counted their posting sites.
  - Connection and login events (`ServerSideConnectionEvent.*`): causes and ordering against vanilla's join and
    leave work, beyond EV-44's Join leak and EV-72's kick coverage.
  - `GoalEvent`, `ChangeWeatherEvent`, raid and villager-trade events: checked for existence only.
  - Scheduler async tasks, and which cause an async-scheduled plugin sees. Only EV-43 touches the off-thread cause.
  - The generated event factory's argument order at every call site. M-25 turned out to be real, so the other
    multi-world or multi-snapshot factory calls deserve the same check.
- **Migration:** `mixin/api/**` beyond `RaidBridge`; data-provider TODOs other than `Keys.HEALTH`; a full one-to-one
  comparison of stable-7 hooks; `generator/`, `testplugins/` and SpongeAPI itself.

## Appendix: Withdrawn findings

None. The verification pass re-checked 60 of the 98 issues and could not refute any of them. Each one held in source or
bytecode at `99127b534d`, is reachable in vanilla 1.21.1 or on the named platform, and no other mixin, phase or
platform hook already handles it. The ones marked as fixed on a later branch were already recorded that way. The
pass downgraded one severity (EV-04, high → medium) and corrected eleven issues: EV-02, EV-04, EV-08, EV-12, EV-14,
EV-16, EV-18, EV-39, EV-53, EV-57 and EV-79. One correction changes a suggested fix: EV-08's TNT case can't use the
R1 cause link. Another tightens one: EV-16 must not gate on `processBlockCaptures`, because that would let a child
cancel undo the parent's attribution.

## Source finding index

| Lens | Finding → issue |
|---|---|
| CT | CT-01 EV-32 · CT-02 EV-36 · CT-03 EV-33 · CT-04 EV-34 · CT-05 EV-35 · CT-06 EV-36 · CT-07 EV-37 · CT-08 EV-38 · CT-09 EV-88 · CT-10 EV-39, EV-40 · CT-11 EV-41 · CT-12 EV-43 · CT-13 EV-44 |
| ON | ON-01 EV-28 · ON-02 EV-15 · ON-03 EV-16 · ON-04 EV-17 · ON-05 EV-19, EV-42 · ON-06 EV-18 · ON-07 EV-18, EV-23 · ON-08 EV-18 · ON-09 EV-20 · ON-10 EV-22 · ON-11 EV-21 · ON-12 EV-87 · ON-13 EV-24 · ON-14 EV-25 · ON-15 EV-26 · ON-16 EV-27 · ON-17 M-01 |
| TX | TX-01 EV-01 · TX-02 EV-02 · TX-03 EV-45 · TX-04 EV-04 · TX-05 EV-51 · TX-06 EV-12 · TX-07 EV-05 · TX-08 EV-06 · TX-09 EV-29, EV-30, EV-31 · TX-10 EV-07 · TX-11 EV-09 · TX-12 EV-10 · TX-13 EV-08 · TX-14 EV-11 |
| EO | EO-01 EV-51 · EO-02 EV-52 · EO-03 EV-13 · EO-04 EV-47, EV-50 · EO-05 EV-94 · EO-06 EV-14 · EO-07 EV-95 |
| ME | ME-01 EV-57 · ME-02 EV-58 · ME-03 EV-59 · ME-04 EV-60 · ME-05 EV-49 · ME-06 EV-61 · ME-07 EV-62 · ME-08 EV-63 · ME-09 EV-66 · ME-10 EV-67, EV-68 · ME-11 EV-69 · ME-12 EV-70 · ME-13 EV-74, EV-75 · ME-14 EV-71 · ME-15 EV-72 · ME-16 EV-73 |
| PF | PF-01 EV-79 · PF-02 EV-82 · PF-03 EV-81 · PF-04 EV-83 · PF-05 EV-80 · PF-06 EV-84 · PF-07 EV-91 · PF-08 EV-90 · PF-09 EV-92 · PF-10 EV-85 · PF-11 EV-86 · PF-12 EV-93 · PF-13 EV-05 · PF-14 EV-56 · PF-15 EV-98 · PF-16 EV-89 |
| MT | MT-01 EV-54 · MT-02 EV-03 · MT-03 EV-53 · MT-04 EV-48 · MT-05 EV-46 (decay part in EV-45) · MT-06 EV-29 · MT-07 EV-13 · MT-08 EV-55 · MT-09 EV-78 · MT-10 EV-76 · MT-11 EV-77 · MT-12 EV-96, EV-97 · MT-13 EV-64, EV-65, EV-98, M-02, M-03, M-04 |
