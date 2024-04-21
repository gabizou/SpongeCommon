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
package org.spongepowered.api.event.item.inventory;

import org.spongepowered.api.event.Cancellable;
import org.spongepowered.api.event.CompositeEvent;
import org.spongepowered.api.event.Event;
import org.spongepowered.api.event.action.InteractEvent;
import org.spongepowered.api.event.block.InteractBlockEvent;
import org.spongepowered.api.event.entity.InteractEntityEvent;
import org.spongepowered.api.event.entity.living.AnimateHandEvent;
import org.spongepowered.api.event.impl.AbstractCompositeEvent;
import org.spongepowered.api.item.inventory.ItemStack;
import org.spongepowered.api.item.inventory.ItemStackSnapshot;
import org.spongepowered.api.util.annotation.eventgen.GenerateFactoryMethod;
import org.spongepowered.api.util.annotation.eventgen.ImplementedBy;

/**
 * Base event for all interactions with an {@link ItemStack} in hand.
 *
 * <p>Note: Canceling this event will halt any future actions from
 * occurring.</p>
 */
public interface InteractItemEvent extends InteractEvent {

    /**
     * Gets the {@link ItemStackSnapshot} being interacted with.
     *
     * @return The item being interacted with
     */
    ItemStackSnapshot itemStack();

    /**
     * Called when a player swings its hand in the air.
     *
     * <p>For block interactions use {@link InteractBlockEvent.Primary} and
     * for entity interactions use {@link InteractEntityEvent.Primary} instead.</p>
     *
     * <p>To cancel the animation use {@link AnimateHandEvent} instead.</p>
     */
    interface Primary extends InteractItemEvent {

    }

    /**
     * Called when a player interacts with an item in hand.
     *
     * <p>Vanilla minecraft does not call an event when interacting with an empty hand in air.</p>
     */
    @GenerateFactoryMethod
    interface Secondary extends InteractItemEvent {

        /**
         * {@link Pre} is a {@link Secondary} event that gets called before
         * a {@link org.spongepowered.api.entity.living.player.Player player}
         * begins using an item, in effect able to cancel any side effects
         * that would otherwise occur. Being {@link Cancellable}, when
         * cancelled, the {@link org.spongepowered.api.entity.living.player.Player player}'s
         * {@link ItemStack} will be restored according to the {@link #itemStack()}.
         */
        interface Pre extends Secondary, Cancellable {

        }

        /**
         * {@link Post} is a {@link CompositeEvent CompositeEvent&lt;Secondary&gt;}
         * containing all side effectual events as {@link #children()}. It is possible
         * to cancel the event to prevent any further side effects from occurring,
         * however it is less likely that all side effects can be rolled back in
         * a non-vanilla environment.
         */
        @ImplementedBy(AbstractCompositeEvent.class)
        interface Post extends CompositeEvent {

            @Override
            Secondary baseEvent();

        }

    }
}
