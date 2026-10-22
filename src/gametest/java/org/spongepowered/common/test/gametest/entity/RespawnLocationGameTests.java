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
package org.spongepowered.common.test.gametest.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.data.DataTransactionResult;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.util.RespawnLocation;
import org.spongepowered.api.world.server.ServerWorld;
import org.spongepowered.common.test.gametest.GameTest;
import org.spongepowered.common.test.gametest.GameTestGroup;
import org.spongepowered.common.test.gametest.world.TestWorlds;
import org.spongepowered.math.vector.Vector3d;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * {@link Keys#RESPAWN_LOCATIONS}: a respawn location per world, kept beside vanilla's single respawn point. Vanilla
 * has one in every version, so the per-world map is Sponge's alone, and each world's entry must survive what vanilla
 * does to the one point.
 */
@GameTestGroup("respawn_location")
@SuppressWarnings("removal") // makeMockServerPlayerInLevel: Mojang marks it so to keep it to tests
public final class RespawnLocationGameTests {

    private static final ResourceKey OVERWORLD = ResourceKey.minecraft("overworld");
    private static final BlockPos BED = new BlockPos(1, 1, 1);
    private static final int LOAD_TICKS = 400;

    // An offered entry for the world vanilla's point is in becomes that point
    @GameTest
    void offerSetsVanillaRespawnPoint(final GameTestHelper helper) {
        final ServerPlayer player = helper.makeMockServerPlayerInLevel();
        final BlockPos at = helper.absolutePos(RespawnLocationGameTests.BED);
        final DataTransactionResult result = RespawnLocationGameTests.api(player).offer(Keys.RESPAWN_LOCATIONS,
            Map.of(RespawnLocationGameTests.OVERWORLD, RespawnLocationGameTests.location(RespawnLocationGameTests.OVERWORLD, at, true)));
        helper.assertTrue(result.isSuccessful(), "the offer succeeds: " + result);
        helper.assertValueEqual(Level.OVERWORLD, player.getRespawnDimension(), "vanilla respawn dimension");
        helper.assertValueEqual(at, player.getRespawnPosition(), "vanilla respawn position");
        helper.assertTrue(player.isRespawnForced(), "vanilla respawn point is forced");
        RespawnLocationGameTests.leave(player);
        helper.succeed();
    }

    // Sleeping sets vanilla's point, which shows up as that world's entry
    @GameTest
    void vanillaRespawnPointMirrorsIntoKey(final GameTestHelper helper) {
        final ServerPlayer player = helper.makeMockServerPlayerInLevel();
        final BlockPos at = helper.absolutePos(RespawnLocationGameTests.BED);
        player.setRespawnPosition(Level.OVERWORLD, at, 0.0F, false, false);
        final Map<ResourceKey, RespawnLocation> locations = RespawnLocationGameTests.locations(player);
        final RespawnLocation entry = locations.get(RespawnLocationGameTests.OVERWORLD);
        helper.assertTrue(entry != null, "the overworld has an entry: " + locations);
        helper.assertValueEqual(new Vector3d(at.getX() + 0.5, at.getY(), at.getZ() + 0.5), entry.position(), "entry position");
        helper.assertFalse(entry.isForced(), "a bed's entry is not forced");
        RespawnLocationGameTests.leave(player);
        helper.succeed();
    }

    // A map whose key names another world than its entry is refused, not thrown at the plugin offering it
    @GameTest
    void mismatchedWorldKeyFailsOffer(final GameTestHelper helper) {
        final ServerPlayer player = helper.makeMockServerPlayerInLevel();
        final ResourceKey elsewhere = TestWorlds.key("nowhere");
        final DataTransactionResult result;
        try {
            result = RespawnLocationGameTests.api(player).offer(Keys.RESPAWN_LOCATIONS,
                Map.of(elsewhere, RespawnLocationGameTests.location(RespawnLocationGameTests.OVERWORLD, helper.absolutePos(RespawnLocationGameTests.BED), true)));
        } catch (final RuntimeException e) {
            RespawnLocationGameTests.leave(player);
            helper.fail("offering a mismatched entry threw " + e);
            return;
        }
        helper.assertFalse(result.isSuccessful(), "the offer fails");
        helper.assertFalse(RespawnLocationGameTests.locations(player).containsKey(elsewhere), "the mismatched entry was not kept");
        RespawnLocationGameTests.leave(player);
        helper.succeed();
    }

    // Beds in two overworlds: dying keeps both, whichever vanilla respawns the player at
    @GameTest(maxTicks = RespawnLocationGameTests.LOAD_TICKS)
    void respawnKeepsEveryWorldsBed(final GameTestHelper helper) {
        final ResourceKey key = TestWorlds.key("respawn_both");
        final CompletableFuture<ServerWorld> loading = TestWorlds.load(key);
        final ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(loading.isDone(), "the world loaded"))
            .thenExecute(() -> {
                final ServerLevel second = (ServerLevel) TestWorlds.joined(loading, "loading " + key);
                final BlockPos overworldBed = helper.absolutePos(RespawnLocationGameTests.BED);
                RespawnLocationGameTests.placeBed(helper.getLevel(), overworldBed);
                final BlockPos secondBed = TestWorlds.surface((ServerWorld) second, 0, 0);
                RespawnLocationGameTests.placeBed(second, secondBed);
                // Slept in the default world's bed, then the second's: vanilla's point is the second's
                player.setRespawnPosition(Level.OVERWORLD, overworldBed, 0.0F, false, false);
                player.setRespawnPosition(second.dimension(), secondBed, 0.0F, false, false);
                helper.assertValueEqual(Set.of(RespawnLocationGameTests.OVERWORLD, key), RespawnLocationGameTests.locations(player).keySet(), "worlds with an entry before dying");

                final ServerPlayer respawned = player.server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
                helper.assertValueEqual(Set.of(RespawnLocationGameTests.OVERWORLD, key), RespawnLocationGameTests.locations(respawned).keySet(), "worlds with an entry after respawning");
                RespawnLocationGameTests.leave(respawned);
                Sponge.server().worldManager().deleteWorld(key);
            })
            .thenSucceed();
    }

    // The bed vanilla's point names is gone: vanilla clears its point, and only that world's entry should go with it
    @GameTest(maxTicks = RespawnLocationGameTests.LOAD_TICKS)
    void missingBedDropsOnlyItsWorld(final GameTestHelper helper) {
        final ResourceKey key = TestWorlds.key("respawn_missing");
        final CompletableFuture<ServerWorld> loading = TestWorlds.load(key);
        final ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(loading.isDone(), "the world loaded"))
            .thenExecute(() -> {
                final ServerLevel second = (ServerLevel) TestWorlds.joined(loading, "loading " + key);
                final BlockPos secondBed = TestWorlds.surface((ServerWorld) second, 0, 0);
                RespawnLocationGameTests.placeBed(second, secondBed);
                player.setRespawnPosition(second.dimension(), secondBed, 0.0F, false, false);
                // The default world's point has no bed under it, as if it was broken since
                player.setRespawnPosition(Level.OVERWORLD, helper.absolutePos(RespawnLocationGameTests.BED), 0.0F, false, false);

                final ServerPlayer respawned = player.server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
                final Map<ResourceKey, RespawnLocation> locations = RespawnLocationGameTests.locations(respawned);
                RespawnLocationGameTests.leave(respawned);
                Sponge.server().worldManager().deleteWorld(key);
                helper.assertFalse(locations.containsKey(RespawnLocationGameTests.OVERWORLD), "the missing bed's entry is dropped: " + locations);
                helper.assertTrue(locations.containsKey(key), "the second world's bed is kept: " + locations);
            })
            .thenSucceed();
    }

    private static org.spongepowered.api.entity.living.player.server.ServerPlayer api(final ServerPlayer player) {
        return (org.spongepowered.api.entity.living.player.server.ServerPlayer) player;
    }

    private static Map<ResourceKey, RespawnLocation> locations(final ServerPlayer player) {
        return RespawnLocationGameTests.api(player).get(Keys.RESPAWN_LOCATIONS).orElseGet(HashMap::new);
    }

    private static RespawnLocation location(final ResourceKey world, final BlockPos at, final boolean forced) {
        return RespawnLocation.builder().world(world).position(new Vector3d(at.getX(), at.getY(), at.getZ())).forceSpawn(forced).build();
    }

    // Both halves, foot at the position and head north of it, as a placed bed is
    private static void placeBed(final ServerLevel level, final BlockPos foot) {
        final BlockState state = Blocks.RED_BED.defaultBlockState();
        level.setBlockAndUpdate(foot, state);
        level.setBlockAndUpdate(foot.relative(state.getValue(BedBlock.FACING)), state.setValue(BedBlock.PART, BedPart.HEAD));
    }

    // Mock players stay in the player list until removed, and keep their world from unloading
    private static void leave(final ServerPlayer player) {
        player.server.getPlayerList().remove(player);
    }
}
