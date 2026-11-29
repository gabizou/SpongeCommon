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
package org.spongepowered.api.content.entity.projectile.arrow;

import org.spongepowered.api.content.data.MinecraftKeys;

import org.spongepowered.api.content.entity.projectile.arrow.Arrow;

import org.spongepowered.api.data.Keys;
import org.spongepowered.api.content.data.type.PickupRule;
import org.spongepowered.api.data.value.MapValue;
import org.spongepowered.api.data.value.Value;
import org.spongepowered.api.entity.EntityType;
import org.spongepowered.api.entity.projectile.Projectile;

/**
 * An abstract representation of an Arrow.
 */
public interface ArrowLike extends Projectile {

    /**
     * {@link org.spongepowered.api.content.data.MinecraftKeys#PICKUP_RULE}
     *
     * @return The pickup rule
     * @see org.spongepowered.api.content.data.type.PickupRules
     */
    default Value.Mutable<PickupRule> pickupRule() {
        return this.requireValue(MinecraftKeys.PICKUP_RULE).asMutable();
    }

    /**
     * {@link org.spongepowered.api.content.data.MinecraftKeys#KNOCKBACK_STRENGTH}
     *
     * @return The knockback strength
     */
    default Value.Mutable<Double> knockbackStrength() {
        return this.requireValue(MinecraftKeys.KNOCKBACK_STRENGTH).asMutable();
    }

    /**
     * {@link org.spongepowered.api.content.data.MinecraftKeys#ATTACK_DAMAGE}
     *
     * @return The attack damage
     */
    default Value.Mutable<Double> attackDamage() {
        return this.requireValue(MinecraftKeys.ATTACK_DAMAGE).asMutable();
    }

    /**
     * {@link org.spongepowered.api.content.data.MinecraftKeys#CUSTOM_ATTACK_DAMAGE}
     *
     * @return The attack damage per type
     */
    default MapValue.Mutable<EntityType<?>, Double> customAttackDamage() {
        return this.requireValue(MinecraftKeys.CUSTOM_ATTACK_DAMAGE).asMutable();
    }

    /**
     * {@link org.spongepowered.api.content.data.MinecraftKeys#IS_CRITICAL_HIT}
     *
     * @return Whether the arrow will cause a critical hit
     */
    default Value.Mutable<Boolean> criticalHit() {
        return this.requireValue(MinecraftKeys.IS_CRITICAL_HIT).asMutable();
    }
}
