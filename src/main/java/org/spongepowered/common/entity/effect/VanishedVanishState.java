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
package org.spongepowered.common.entity.effect;

import com.google.common.base.Objects;
import org.spongepowered.api.effect.VanishState;

public class VanishedVanishState implements VanishState {

    private final boolean ignoresCollisions;
    private final boolean untargetable;
    private final boolean affectsSpawning;
    private final boolean createsSounds;
    private final boolean createsParticles;

    public VanishedVanishState(
        final boolean collisions,
        final boolean untargetable,
        final boolean affectsSpawning,
        final boolean createsSounds,
        final boolean createsParticles
    ) {
        this.ignoresCollisions = collisions;
        this.untargetable = untargetable;
        this.affectsSpawning = affectsSpawning;
        this.createsSounds = createsSounds;
        this.createsParticles = createsParticles;
    }

    @Override
    public boolean invisible() {
        return true;
    }

    @Override
    public VanishState vanish() {
        return this;
    }

    @Override
    public VanishState unvanish() {
        return VisibleVanishState.VISIBLE;
    }

    @Override
    public boolean ignoresCollisions() {
        return this.ignoresCollisions;
    }

    @Override
    public VanishState ignoreCollisions(boolean ignoresCollisions) {
        if (this.ignoresCollisions == ignoresCollisions) {
            return this;
        }
        return new VanishedVanishState(ignoresCollisions, this.untargetable, affectsSpawning, createsSounds,
            createsParticles
        );
    }

    @Override
    public boolean untargetable() {
        return this.untargetable;
    }

    @Override
    public VanishState untargetable(boolean untargetable) {
        if (this.untargetable == untargetable) {
            return this;
        }
        return new VanishedVanishState(this.ignoresCollisions, untargetable, affectsSpawning, createsSounds,
            createsParticles
        );
    }

    @Override
    public boolean affectsMonsterSpawning() {
        return false;
    }

    @Override
    public VanishState affectMonsterSpawning(boolean affectsMonsterSpawning) {
        if (this.affectsSpawning == affectsMonsterSpawning) {
            return this;
        }
        return new VanishedVanishState(
            this.ignoresCollisions,
            this.untargetable,
            affectsMonsterSpawning,
            this.createsSounds,
            this.createsParticles
        );
    }

    @Override
    public boolean createsSounds() {
        return this.createsSounds;
    }

    @Override
    public VanishState createSounds(boolean createSounds) {
        if (this.createsSounds == createSounds) {
            return this;
        }
        return new VanishedVanishState(
            this.ignoresCollisions,
            this.untargetable,
            this.affectsSpawning,
            createSounds,
            this.createsParticles
        );
    }

    @Override
    public boolean createsParticles() {
        return this.createsParticles;
    }

    @Override
    public VanishState createParticles(boolean createParticles) {
        if (this.createsParticles == createParticles) {
            return this;
        }
        return new VanishedVanishState(
            this.ignoresCollisions,
            this.untargetable,
            this.affectsSpawning,
            this.createsSounds,
            createParticles
        );
    }

    @Override
    public String toString() {
        return "VanishedState{ignoresCollisions=" + this.ignoresCollisions + ", untargetable=" + this.untargetable + "}";
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(true, this.ignoresCollisions, this.untargetable);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof VanishState)) {
            return false;
        }
        final VanishState other = (VanishState) obj;
        return
            this.invisible() == other.invisible()
                && this.ignoresCollisions == other.ignoresCollisions()
                && this.untargetable == other.untargetable();
    }
}
