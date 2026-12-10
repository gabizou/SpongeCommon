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
package org.spongepowered.common.data.provider.item.stack;

import com.google.common.collect.ImmutableMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.api.data.Key;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.data.value.Value;
import org.spongepowered.common.data.provider.DataProviderRegistrator;
import org.spongepowered.api.content.data.ContentKeys;

public final class HideFlagsItemStackData {

    private HideFlagsItemStackData() {
    }

    // @formatter:off
    public static void register(final DataProviderRegistrator registrator) {
        final ImmutableMap<Key<Value<Boolean>>, DataComponentType<?>> keyToComponentMapping = new ImmutableMap.Builder<Key<Value<Boolean>>, DataComponentType<?>>()
            .put(ContentKeys.HIDE_ARMOR_TRIM, DataComponents.TRIM)
            .put(ContentKeys.HIDE_ATTRIBUTES, DataComponents.ATTRIBUTE_MODIFIERS)
            .put(ContentKeys.HIDE_BANNER_PATTERNS, DataComponents.BANNER_PATTERNS)
            .put(ContentKeys.HIDE_BUNDLE_CONTENTS, DataComponents.BUNDLE_CONTENTS)
            .put(ContentKeys.HIDE_CAN_DESTROY, DataComponents.CAN_BREAK)
            .put(ContentKeys.HIDE_CAN_PLACE, DataComponents.CAN_PLACE_ON)
            .put(ContentKeys.HIDE_COLOR, DataComponents.DYED_COLOR)
            .put(ContentKeys.HIDE_ENCHANTMENTS, DataComponents.ENCHANTMENTS)
            .put(ContentKeys.HIDE_INSTRUMENT, DataComponents.INSTRUMENT)
            .put(ContentKeys.HIDE_MISCELLANEOUS, DataComponents.CUSTOM_DATA)
            .put(ContentKeys.HIDE_MUSIC_DISC, DataComponents.JUKEBOX_PLAYABLE)
            .put(ContentKeys.HIDE_POTION_EFFECTS, DataComponents.POTION_CONTENTS)
            .put(ContentKeys.HIDE_STORED_ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS)
            .put(ContentKeys.HIDE_UNBREAKABLE, DataComponents.UNBREAKABLE)
            .build();

        final var mutableItem = registrator
                .asMutable(ItemStack.class);
        for (final var entry : keyToComponentMapping.entrySet()) {
            mutableItem
                    .create(entry.getKey())
                        .get(h -> h.has(DataComponents.TOOLTIP_DISPLAY) && !h.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).shows(entry.getValue()))
                        .set((h, v) -> h.update(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT, p -> p.withHidden(entry.getValue(), v)));
        }
        mutableItem
                    .create(ContentKeys.HIDE_TOOLTIP)
                        .get(h -> h.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).hideTooltip())
                        .set((h, v) -> h.update(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT, p -> new TooltipDisplay(p.splitLines(), v, p.hiddenComponents())))
        ;


        // TODO missing show_in_tooltip (DYED_COLOR, more?)
    }
    // @formatter:on
//
//    @NotNull
//    private static AdventureModePredicate newAdventureModePredicate(final ItemStack h, final DataComponentType<AdventureModePredicate> old, final boolean showInTooltip) {
//        return new AdventureModePredicate(((AdventureModePredicateAccessor) h.get(old)).accessor$predicates(), showInTooltip);
//    }
//
//    @NotNull
//    private static ItemEnchantments newItemEnchantments(final ItemStack h, final boolean showInTooltip) {
//        final ItemEnchantmentsAccessor enchantments = (ItemEnchantmentsAccessor) h.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);;
//        return ItemEnchantmentsAccessor.invoker$new(enchantments.accessor$enchantments(), showInTooltip);
//    }

}
