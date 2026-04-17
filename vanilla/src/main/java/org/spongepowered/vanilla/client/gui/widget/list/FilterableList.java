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
package org.spongepowered.vanilla.client.gui.widget.list;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

public abstract class FilterableList<E extends ObjectSelectionList.Entry<E>> extends ObjectSelectionList<E> {

    private static final Component NO_RESULTS = Component.literal("No results...").withStyle(ChatFormatting.GRAY);

    private final List<E> allEntries = new ArrayList<>();
    private Predicate<E> filter = e -> true;
    private @Nullable Consumer<@Nullable E> selectConsumer;

    protected FilterableList(final Minecraft minecraft, final int width, final int height, final int y, final int entryHeight) {
        super(minecraft, width, height, y, entryHeight);
    }

    public void setAllEntries(final Collection<E> entries) {
        this.allEntries.clear();
        this.allEntries.addAll(entries);
        this.applyFilter();
    }

    public void setFilter(final Predicate<E> filter) {
        this.filter = filter;
        this.applyFilter();
    }

    public void setSelectConsumer(final Consumer<@Nullable E> selectConsumer) {
        this.selectConsumer = selectConsumer;
    }

    private void applyFilter() {
        final E previousSelection = this.getSelected();
        final List<E> filtered = new ArrayList<>(this.allEntries.size());
        for (final E entry : this.allEntries) {
            if (this.filter.test(entry)) {
                filtered.add(entry);
            }
        }

        this.replaceEntries(filtered);
        this.refreshScrollAmount();

        if (previousSelection != null && filtered.contains(previousSelection)) {
            this.setSelected(previousSelection);
        } else {
            this.setSelected(filtered.isEmpty() ? null : filtered.get(0));
        }
    }

    @Override
    public void setSelected(final @Nullable E entry) {
        super.setSelected(entry);
        if (this.selectConsumer != null) {
            this.selectConsumer.accept(entry);
        }
    }

    @Override
    protected void renderListItems(final GuiGraphics guiGraphics, final int mouseX, final int mouseY, final float partialTick) {
        if (this.children().isEmpty()) {
            final Font font = this.minecraft.font;
            final int textWidth = font.width(FilterableList.NO_RESULTS);
            guiGraphics.drawString(font, FilterableList.NO_RESULTS,
                this.getX() + this.getWidth() / 2 - textWidth / 2,
                this.getY() + 10,
                0xFFFFFFFF);
            return;
        }
        super.renderListItems(guiGraphics, mouseX, mouseY, partialTick);
    }
}
