/*
 * This file is part of Sponge, licensed under the MIT License (MIT).
 *
 * Copyright (c) SpongePowered <https://www.spongepowered.org>
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.spongepowered.common.test.gametest.world;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.event.EventListener;
import org.spongepowered.api.event.block.ChangeBlockEvent;
import org.spongepowered.api.world.WorldTypes;
import org.spongepowered.api.world.server.ServerWorld;
import org.spongepowered.api.world.server.WorldManager;
import org.spongepowered.common.test.gametest.GameTest;
import org.spongepowered.common.test.gametest.GameTestGroup;
import org.spongepowered.common.test.gametest.SpongeGameTests;
import org.spongepowered.math.vector.Vector3i;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

/**
 * More than one overworld at once, made, used and removed through the {@link WorldManager} while the server runs.
 */
@GameTestGroup("multiworld")
@SuppressWarnings("removal") // makeMockServerPlayerInLevel: Mojang marks it so to keep it to tests
public final class MultiWorldGameTests {

    // Loading generates the spawn chunks off the server thread and polls for them, so this is in ticks of real work
    private static final int LOAD_TICKS = 400;

    @GameTest(maxTicks = MultiWorldGameTests.LOAD_TICKS)
    void secondOverworldLoadsAndDeletes(final GameTestHelper helper) {
        final WorldManager manager = Sponge.server().worldManager();
        final ResourceKey key = TestWorlds.key("lifecycle");
        final CompletableFuture<ServerWorld> loading = TestWorlds.load(key);
        final AtomicReference<CompletableFuture<Boolean>> deleting = new AtomicReference<>();
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(loading.isDone(), "the world loaded"))
            .thenExecute(() -> {
                final ServerWorld world = TestWorlds.joined(loading, "loading " + key);
                helper.assertValueEqual(key, world.key(), "loaded world key");
                helper.assertTrue(manager.world(key).orElse(null) == world, "the manager serves the loaded world");
                helper.assertTrue(world != helper.getLevel(), "the world is not the default one");
                helper.assertTrue(manager.worldsOfType(WorldTypes.OVERWORLD.get()).containsAll(List.of(world, (ServerWorld) helper.getLevel())),
                    "both worlds are overworlds");
                helper.assertTrue(((ServerLevel) world).dimensionType().bedWorks(), "beds work in it, as in any overworld");
                helper.assertTrue(TestWorlds.joined(TestWorlds.load(key), "loading " + key + " again") == world,
                    "loading a loaded world returns it");
                deleting.set(manager.deleteWorld(key));
            })
            .thenWaitUntil(() -> helper.assertTrue(deleting.get().isDone(), "the world was deleted"))
            .thenExecute(() -> {
                helper.assertTrue(TestWorlds.joined(deleting.get(), "deleting " + key), "deleteWorld reports the deletion");
                helper.assertTrue(manager.world(key).isEmpty(), "the deleted world is unloaded");
                helper.assertFalse(manager.worldExists(key), "the deleted world no longer exists");
            })
            .thenSucceed();
    }

    // A block change in the second world is tracked and reported as that world's, and leaves the default one alone
    @GameTest(maxTicks = MultiWorldGameTests.LOAD_TICKS)
    void blockChangesStayInTheirWorld(final GameTestHelper helper) {
        final ResourceKey key = TestWorlds.key("blocks");
        final CompletableFuture<ServerWorld> loading = TestWorlds.load(key);
        final List<ResourceKey> changed = new CopyOnWriteArrayList<>();
        final AtomicReference<BlockPos> placed = new AtomicReference<>();
        final EventListener<ChangeBlockEvent.All> listener = event -> event.transactions().forEach(transaction -> {
            final Vector3i position = transaction.original().position();
            final BlockPos at = placed.get();
            if (at != null && position.x() == at.getX() && position.y() == at.getY() && position.z() == at.getZ()) {
                changed.add(transaction.original().world());
            }
        });
        SpongeGameTests.listen(ChangeBlockEvent.All.class, listener);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(loading.isDone(), "the world loaded"))
            .thenExecute(() -> {
                final ServerLevel level = (ServerLevel) TestWorlds.joined(loading, "loading " + key);
                placed.set(TestWorlds.surface((ServerWorld) level, 0, 0));
                level.setBlockAndUpdate(placed.get(), Blocks.DIAMOND_BLOCK.defaultBlockState());
            })
            // The event fires as the tick's phase ends
            .thenExecuteAfter(2, () -> {
                final ServerLevel level = (ServerLevel) TestWorlds.joined(loading, "loading " + key);
                helper.assertTrue(level.getBlockState(placed.get()).is(Blocks.DIAMOND_BLOCK), "the block is in the second world");
                helper.assertFalse(helper.getLevel().getBlockState(placed.get()).is(Blocks.DIAMOND_BLOCK), "the default world has no such block");
                helper.assertValueEqual(List.of(key), List.copyOf(changed), "worlds of the ChangeBlockEvent transactions at the position");
                Sponge.eventManager().unregisterListeners(listener);
                Sponge.server().worldManager().deleteWorld(key);
            })
            .thenSucceed();
    }

    // A world with a player in it stays loaded; it unloads once the player has left
    @GameTest(maxTicks = MultiWorldGameTests.LOAD_TICKS)
    void worldWithPlayerRefusesToUnload(final GameTestHelper helper) {
        final WorldManager manager = Sponge.server().worldManager();
        final ResourceKey key = TestWorlds.key("occupied");
        final CompletableFuture<ServerWorld> loading = TestWorlds.load(key);
        final ServerPlayer player = helper.makeMockServerPlayerInLevel();
        final AtomicReference<CompletableFuture<Boolean>> unloading = new AtomicReference<>();
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(loading.isDone(), "the world loaded"))
            .thenExecute(() -> {
                final ServerWorld world = TestWorlds.joined(loading, "loading " + key);
                final BlockPos surface = TestWorlds.surface(world, 0, 0);
                helper.assertTrue(((org.spongepowered.api.entity.living.player.server.ServerPlayer) player)
                    .setLocation(world.location(surface.getX() + 0.5, surface.getY(), surface.getZ() + 0.5)), "the player moved to the world");
                helper.assertTrue(player.serverLevel() == world, "the player is in the world");
                unloading.set(manager.unloadWorld(key));
            })
            .thenWaitUntil(() -> helper.assertTrue(unloading.get().isDone(), "the unload finished"))
            .thenExecute(() -> {
                helper.assertTrue(unloading.get().isCompletedExceptionally(), "unloading a world with a player in it fails");
                helper.assertTrue(manager.world(key).isPresent(), "the world is still loaded");
                player.server.getPlayerList().remove(player);
                unloading.set(manager.unloadWorld(key));
            })
            .thenWaitUntil(() -> helper.assertTrue(unloading.get().isDone(), "the second unload finished"))
            .thenExecute(() -> {
                helper.assertTrue(TestWorlds.joined(unloading.get(), "unloading " + key), "the empty world unloads");
                helper.assertTrue(manager.world(key).isEmpty(), "the world is unloaded");
                manager.deleteWorld(key);
            })
            .thenSucceed();
    }
}
