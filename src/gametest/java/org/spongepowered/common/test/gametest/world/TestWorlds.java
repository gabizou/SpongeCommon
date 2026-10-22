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
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.block.BlockTypes;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.world.SerializationBehavior;
import org.spongepowered.api.world.biome.Biomes;
import org.spongepowered.api.world.generation.ChunkGenerator;
import org.spongepowered.api.world.generation.config.flat.FlatGeneratorConfig;
import org.spongepowered.api.world.generation.config.flat.LayerConfig;
import org.spongepowered.api.world.server.ServerWorld;
import org.spongepowered.api.world.server.WorldTemplate;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Extra overworlds made through the {@link org.spongepowered.api.world.server.WorldManager} for a test: superflat, so
 * they generate in a few ticks, and never saved. Tests in a batch run together, so each names its own.
 */
public final class TestWorlds {

    // Bedrock, two dirt and grass from the bottom of the world: the surface is the first air block above them
    private static final int LAYERS = 4;

    public static ResourceKey key(final String name) {
        return ResourceKey.sponge("gametest_" + name);
    }

    public static CompletableFuture<ServerWorld> load(final ResourceKey key) {
        final FlatGeneratorConfig flat = FlatGeneratorConfig.builder()
            .addLayer(LayerConfig.of(1, BlockTypes.BEDROCK.get().defaultState()))
            .addLayer(LayerConfig.of(2, BlockTypes.DIRT.get().defaultState()))
            .addLayer(LayerConfig.of(1, BlockTypes.GRASS_BLOCK.get().defaultState()))
            .biome(Biomes.PLAINS)
            .populateLakes(false)
            .build();
        return Sponge.server().worldManager().loadWorld(WorldTemplate.builder()
            .from(WorldTemplate.overworld())
            .key(key)
            .add(Keys.CHUNK_GENERATOR, ChunkGenerator.flat(flat))
            .add(Keys.IS_LOAD_ON_STARTUP, false)
            .add(Keys.SERIALIZATION_BEHAVIOR, SerializationBehavior.NONE)
            .build());
    }

    /** The first air block above the superflat's layers */
    public static BlockPos surface(final ServerWorld world, final int x, final int z) {
        return new BlockPos(x, ((ServerLevel) world).getMinBuildHeight() + TestWorlds.LAYERS, z);
    }

    /** The value of a completed future, or the test's failure with its cause */
    public static <T> T joined(final CompletableFuture<T> future, final String what) {
        try {
            return future.join();
        } catch (final CompletionException e) {
            throw new GameTestAssertException(what + " failed: " + e.getCause());
        }
    }

    private TestWorlds() {
    }
}
