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

import org.spongepowered.api.effect.VanishState;

public final class VisibleVanishState implements VanishState {
    public static final VanishState VISIBLE = new VisibleVanishState();
    private VisibleVanishState() {
    }

    @Override
    public boolean invisible() {
        return false;
    }

    @Override
    public VanishState vanish() {
        return new VanishedVanishState(true, true, false, false, false);
    }

    @Override
    public VanishState unvanish() {
        return this;
    }

    @Override
    public boolean ignoresCollisions() {
        return false;
    }

    @Override
    public VanishState ignoreCollisions(boolean ignoresCollisions) {
        return this;
    }

    @Override
    public boolean untargetable() {
        return false;
    }

    @Override
    public VanishState untargetable(boolean untargetable) {
        return this;
    }

    @Override
    public boolean affectsMonsterSpawning() {
        return true;
    }

    @Override
    public VanishState affectMonsterSpawning(boolean affectsMonsterSpawning) {
        return this;
    }

    @Override
    public boolean createsSounds() {
        return true;
    }

    @Override
    public VanishState createSounds(boolean createSounds) {
        return this;
    }

    @Override
    public boolean createsParticles() {
        return true;
    }

    @Override
    public VanishState createParticles(boolean createParticles) {
        return this;
    }

    @Override
    public String toString() {
        return "VanishState[VISIBLE]";
    }

    @Override
    public int hashCode() {
        return "VISIBLE".hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof VanishState)) {
            return false;
        }
        final VanishState state = (VanishState) obj;
        return !state.invisible() && !state.ignoresCollisions() && !state.untargetable();
    }
}
