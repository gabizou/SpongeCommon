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
package org.spongepowered.common.world.volume.biome;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.spongepowered.api.registry.RegistryReference;
import org.spongepowered.api.world.biome.Biome;
import org.spongepowered.api.world.biome.Biomes;
import org.spongepowered.api.world.schematic.Palette;
import org.spongepowered.api.world.volume.biome.BiomeVolume;
import org.spongepowered.api.world.volume.biome.BiomeVolumeFactory;
import org.spongepowered.api.world.volume.stream.StreamOptions;
import org.spongepowered.api.world.volume.stream.VolumeApplicators;
import org.spongepowered.api.world.volume.stream.VolumeCollectors;
import org.spongepowered.api.world.volume.stream.VolumePositionTranslators;
import org.spongepowered.api.world.volume.virtual.UnrealizedBiomeVolume;
import org.spongepowered.common.world.volume.buffer.biome.ByteArrayImmutableBiomeBuffer;
import org.spongepowered.common.world.volume.buffer.biome.ByteArrayMutableBiomeBuffer;
import org.spongepowered.math.vector.Vector3i;

public class SpongeBiomeVolumeFactory implements BiomeVolumeFactory {

    @Override
    public BiomeVolume.Mutable empty(
        final Palette<Biome, Biome> palette,
        final RegistryReference<Biome> defaultState,
        final Vector3i min,
        final Vector3i max
    ) {
        return new ByteArrayMutableBiomeBuffer(palette, defaultState, min, max.sub(min));
    }

    @Override
    public BiomeVolume.Mutable copyFromRange(
        final BiomeVolume.Streamable<@NonNull ?> existing, final Vector3i newMin, final Vector3i newMax
    ) {
        final ByteArrayMutableBiomeBuffer buffer = new ByteArrayMutableBiomeBuffer(newMin, newMax.sub(newMin));
        existing.biomeStream(newMin, newMax, StreamOptions.lazily())
            .apply(VolumeCollectors.of(buffer, VolumePositionTranslators.identity(), VolumeApplicators.applyBiomes()));
        return buffer;
    }

    @Override
    public BiomeVolume.Mutable copy(final BiomeVolume.Streamable<@NonNull ?> existing
    ) {
        final ByteArrayMutableBiomeBuffer buffer = new ByteArrayMutableBiomeBuffer(existing.min(), existing.size());
        existing.biomeStream(existing.min(), existing.max(), StreamOptions.lazily())
            .apply(VolumeCollectors.of(buffer, VolumePositionTranslators.identity(), VolumeApplicators.applyBiomes()));
        return buffer;
    }

    @Override
    public BiomeVolume.Immutable immutableOf(final BiomeVolume.Streamable<@NonNull ?> existing
    ) {
        if (existing instanceof ByteArrayMutableBiomeBuffer) {
            return this.createImmutableFromBufferData((ByteArrayMutableBiomeBuffer) existing);
        }
        final ByteArrayMutableBiomeBuffer buffer = new ByteArrayMutableBiomeBuffer(

            existing.min(),
            existing.size()
        );
        existing.biomeStream(existing.min(), existing.max(), StreamOptions.lazily())
            .apply(VolumeCollectors.of(buffer, VolumePositionTranslators.identity(), VolumeApplicators.applyBiomes()));
        return this.createImmutableFromBufferData(buffer);
    }

    private ByteArrayImmutableBiomeBuffer createImmutableFromBufferData(final ByteArrayMutableBiomeBuffer arrayBuffer) {
        final Palette.Immutable<Biome, Biome> immutablePalette = arrayBuffer.getPalette().asImmutable();
        return new ByteArrayImmutableBiomeBuffer(immutablePalette, arrayBuffer.min(), arrayBuffer.size(), arrayBuffer.backingData(), Biomes.OCEAN);
    }

    @Override
    public BiomeVolume.Immutable immutableOf(final BiomeVolume.Streamable<@NonNull ?> existing, final Vector3i newMin, final Vector3i newMax
    ) {
        final ByteArrayMutableBiomeBuffer buffer = new ByteArrayMutableBiomeBuffer(newMin, newMax.sub(newMin));
        existing.biomeStream(newMin, newMax, StreamOptions.lazily())
            .apply(VolumeCollectors.of(buffer, VolumePositionTranslators.identity(), VolumeApplicators.applyBiomes()));
        return this.createImmutableFromBufferData(buffer);
    }

    @Override
    public UnrealizedBiomeVolume.Mutable empty(Vector3i min, Vector3i max) {
        return null;
    }
}
