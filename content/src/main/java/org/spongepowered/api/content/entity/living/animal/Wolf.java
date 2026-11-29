/*
 * This file is part of SpongeAPI, licensed under the MIT License (MIT).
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
package org.spongepowered.api.content.entity.living.animal;

import org.spongepowered.api.content.data.MinecraftKeys;

import org.spongepowered.api.content.entity.living.animal.TameableAnimal;

import org.spongepowered.api.data.Keys;
import org.spongepowered.api.data.type.DyeColor;
import org.spongepowered.api.content.data.type.WolfSoundVariant;
import org.spongepowered.api.content.data.type.WolfVariant;
import org.spongepowered.api.data.value.Value;
import org.spongepowered.api.content.entity.Angerable;

/**
 * Represents a Wolf.
 */
public interface Wolf extends TameableAnimal, Angerable {

    /**
     * {@link org.spongepowered.api.content.data.MinecraftKeys#WOLF_VARIANT}
     * @return The wolf's variant
     */
    default Value.Mutable<WolfVariant> variant() {
        return this.requireValue(MinecraftKeys.WOLF_VARIANT).asMutable();
    }

    /**
     * {@link org.spongepowered.api.content.data.MinecraftKeys#WOLF_SOUND_VARIANT}
     * @return The wolf's sound variant
     */
    default Value.Mutable<WolfSoundVariant> soundVariant() {
        return this.requireValue(MinecraftKeys.WOLF_SOUND_VARIANT).asMutable();
    }

    /**
     * {@link org.spongepowered.api.content.data.MinecraftKeys#DYE_COLOR}
     * @return The collar color
     */
    default Value.Mutable<DyeColor> collarColor() {
        return this.requireValue(MinecraftKeys.DYE_COLOR).asMutable();
    }

    /**
     * {@link org.spongepowered.api.content.data.MinecraftKeys#IS_BEGGING_FOR_FOOD}
     *
     * <p>In vanilla, a wolf begs when a player comes close
     * with food. The head of the wolf will also tilt as a result.</p>
     *
     * @return Whether this wolf is begging for food
     */
    default Value.Mutable<Boolean> beggingForFood() {
        return this.requireValue(MinecraftKeys.IS_BEGGING_FOR_FOOD).asMutable();
    }
}
