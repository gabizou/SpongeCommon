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
package org.spongepowered.common.data.provider.entity;

import net.minecraft.world.entity.animal.panda.Panda;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.content.data.type.PandaGene;
import org.spongepowered.common.accessor.world.entity.animal.panda.PandaAccessor;
import org.spongepowered.common.data.provider.DataProviderRegistrator;
import org.spongepowered.common.util.SpongeTicks;
import org.spongepowered.api.content.data.ContentKeys;

public final class PandaData {

    private PandaData() {
    }

    // @formatter:off
    public static void register(final DataProviderRegistrator registrator) {
        registrator
                .asMutable(Panda.class)
                    .create(ContentKeys.HIDDEN_GENE)
                        .get(h -> ((PandaGene) (Object) h.getHiddenGene()))
                        .set((h, v) -> h.setHiddenGene((Panda.Gene) (Object) v))
                    .create(ContentKeys.IS_EATING)
                        .get(Panda::isEating)
                        .set(Panda::eat)
                    .create(ContentKeys.IS_FRIGHTENED)
                        .get(Panda::isScared)
                    .create(ContentKeys.IS_LYING_ON_BACK)
                        .get(Panda::isOnBack)
                        .set(Panda::setOnBack)
                    .create(ContentKeys.IS_ROLLING_AROUND)
                        .get(Panda::isRolling)
                        .set(Panda::roll)
                    .create(ContentKeys.IS_SNEEZING)
                        .get(Panda::isSneezing)
                        .set(Panda::sneeze)
                    .create(ContentKeys.IS_UNHAPPY)
                        .get(h -> h.getUnhappyCounter() > 0)
                    .create(ContentKeys.KNOWN_GENE)
                        .get(h -> ((PandaGene) (Object) h.getMainGene()))
                        .set((h, v) -> h.setMainGene((Panda.Gene) (Object) v))
                    .create(ContentKeys.SNEEZING_TIME)
                        .get(x -> new SpongeTicks(x.getSneezeCounter()))
                        .setAnd((h, v) -> {
                            if (v.isInfinite()) {
                                return false;
                            }
                            h.setSneezeCounter(SpongeTicks.toSaturatedIntOrInfinite(v));
                            return true;
                        })
                    .create(ContentKeys.UNHAPPY_TIME)
                        .get(x -> new SpongeTicks(x.getUnhappyCounter()))
                        .setAnd((h, v) -> {
                            if (v.isInfinite()) {
                                return false;
                            }
                            h.setUnhappyCounter(SpongeTicks.toSaturatedIntOrInfinite(v));
                            return true;
                        })
                .asMutable(PandaAccessor.class)
                    .create(ContentKeys.EATING_TIME)
                        .get(x -> new SpongeTicks(x.invoker$getEatCounter()))
                        .setAnd((h, v) -> {
                            if (v.isInfinite()) {
                                return false;
                            }
                            h.invoker$setEatCounter(SpongeTicks.toSaturatedIntOrInfinite(v));
                            return true;
                        });
    }
    // @formatter:on
}
