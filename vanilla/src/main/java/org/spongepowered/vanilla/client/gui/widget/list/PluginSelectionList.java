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

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import org.spongepowered.plugin.PluginContainer;
import org.spongepowered.plugin.metadata.PluginMetadata;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public final class PluginSelectionList extends FilterableList<PluginSelectionList.Entry> {

    public static final int ENTRY_HEIGHT = 26;
    private static final int ICON_SIZE = 20;
    private static final int ICON_PADDING = 2;

    private final PluginIconCache iconCache = new PluginIconCache();

    public PluginSelectionList(final Minecraft minecraft, final int width, final int height, final int y) {
        super(minecraft, width, height, y, PluginSelectionList.ENTRY_HEIGHT);
    }

    @Override
    public int getRowWidth() {
        return this.getWidth() - 8;
    }

    public void populate(final Collection<PluginContainer> containers) {
        final List<Entry> entries = new ArrayList<>(containers.size());
        for (final PluginContainer container : containers) {
            entries.add(new Entry(this, container));
        }
        this.setAllEntries(entries);
    }

    public void applySearch(final String query) {
        final String normalized = query.toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            this.setFilter(e -> true);
            return;
        }
        this.setFilter(entry -> {
            final PluginMetadata metadata = entry.container.metadata();
            if (metadata.id().toLowerCase(Locale.ROOT).contains(normalized)) {
                return true;
            }
            return metadata.name().map(n -> n.toLowerCase(Locale.ROOT).contains(normalized)).orElse(false);
        });
    }

    public static final class Entry extends ObjectSelectionList.Entry<Entry> {

        private final PluginSelectionList list;
        final PluginContainer container;
        private final PluginMetadata metadata;

        public Entry(final PluginSelectionList list, final PluginContainer container) {
            this.list = list;
            this.container = container;
            this.metadata = container.metadata();
        }

        public PluginContainer container() {
            return this.container;
        }

        @Override
        public Component getNarration() {
            return Component.literal(this.metadata.name().orElse(this.metadata.id()));
        }

        @Override
        public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
            this.list.setSelected(this);
            return true;
        }

        @Override
        public void renderContent(final GuiGraphics guiGraphics, final int mouseX, final int mouseY,
                                  final boolean hovered, final float partialTick) {
            final Font font = Minecraft.getInstance().font;
            final int contentX = this.getContentX();
            final int contentY = this.getContentY();

            final int textX = contentX + this.drawIcon(guiGraphics, contentX, contentY);

            final String displayName = this.metadata.name().orElse(this.metadata.id());
            guiGraphics.drawString(font, displayName, textX, contentY + 1, 0xFFFFFFFF);

            final String version = "v" + this.metadata.version();
            guiGraphics.drawString(font, version, textX, contentY + 2 + font.lineHeight, 0xFFAAAAAA);
        }

        private int drawIcon(final GuiGraphics guiGraphics, final int x, final int y) {
            return this.list.iconCache.get(this.container).map(icon -> {
                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, icon.location(),
                    x, y, 0.0F, 0.0F,
                    PluginSelectionList.ICON_SIZE, PluginSelectionList.ICON_SIZE,
                    icon.width(), icon.height(),
                    icon.width(), icon.height());
                return PluginSelectionList.ICON_SIZE + PluginSelectionList.ICON_PADDING;
            }).orElse(0);
        }
    }
}
