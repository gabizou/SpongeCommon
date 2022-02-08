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
package org.spongepowered.common.world.volume.virtual;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.registry.Registry;
import org.spongepowered.api.world.biome.Biome;
import org.spongepowered.api.world.volume.biome.BiomeVolume;
import org.spongepowered.api.world.volume.stream.StreamOptions;
import org.spongepowered.api.world.volume.stream.VolumeStream;
import org.spongepowered.api.world.volume.virtual.UnrealizedBiomeVolume;
import org.spongepowered.math.vector.Vector3i;

public abstract class MutableUnrealizedBiomeVolume<M extends MutableUnrealizedBiomeVolume<M, B>, B extends BiomeVolume.Modifiable<B>> extends SpongeUnrealizedBiomeVolume<B>
implements UnrealizedBiomeVolume.Modifiable<M, B> {
    public MutableUnrealizedBiomeVolume(Vector3i start, Vector3i size) {
        super(start, size);
    }

    @Override
    public VolumeStream<M, ResourceKey> elementStream(
        Vector3i min, Vector3i max, StreamOptions options
    ) {
        return null;
    }

    @Override
    public boolean set(int x, int y, int z, ResourceKey resourceKey) {
        return false;
    }

    @Override
    public B realize(Registry<Biome> registry) {
        return null;
    }

    @Override
    public ResourceKey at(int x, int y, int z) {
        return null;
    }
}
