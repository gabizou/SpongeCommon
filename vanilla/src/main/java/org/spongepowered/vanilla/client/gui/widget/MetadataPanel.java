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
package org.spongepowered.vanilla.client.gui.widget;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.plugin.PluginContainer;
import org.spongepowered.plugin.metadata.PluginMetadata;
import org.spongepowered.vanilla.client.gui.screen.PluginScreen;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class MetadataPanel extends AbstractScrollArea {

    private static final Component NO_RESULTS = Component.literal("No data...").withStyle(ChatFormatting.GRAY);
    private static final int BACKGROUND_COLOR = 0xA0000000;
    private static final int PADDING = 4;
    private static final int INDENT = 12;
    private static final int PLAIN_TEXT_COLOR = 0xFFCCCCCC;
    private static final int KEY_COLOR = 0xFFFFFFFF;

    private final PluginScreen screen;
    private final List<Category> categories = new ArrayList<>();
    private final List<ClickableLink> clickableLinks = new ArrayList<>();
    private @Nullable String activePluginName;
    private int totalContentHeight;
    private int maxKeyWidth;

    public MetadataPanel(final int x, final int y, final int width, final int height, final PluginScreen screen) {
        super(x, y, width, height, Component.empty());
        this.screen = screen;
    }

    public void setContainer(final @Nullable PluginContainer container) {
        this.categories.clear();
        this.clickableLinks.clear();
        this.maxKeyWidth = 0;
        this.totalContentHeight = 0;
        this.setScrollAmount(0);

        if (container == null) {
            this.activePluginName = null;
            return;
        }

        final PluginMetadata metadata = container.metadata();
        this.activePluginName = metadata.name().orElse(metadata.id());

        final Category details = new Category("Details");
        details.add(Entry.of("ID", metadata.id()));
        metadata.name().ifPresent(name -> details.add(Entry.of("Name", name)));
        details.add(Entry.of("Version", metadata.version().toString()));
        details.add(Entry.of("Entry", metadata.entrypoint()));
        metadata.description().ifPresent(desc -> details.add(Entry.of("Description", desc)));
        this.categories.add(details);

        final Category contributors = new Category("Contributors");
        metadata.contributors().forEach(c -> contributors.add(Entry.of(c.name(), c.description().orElse(""))));
        this.categories.add(contributors);

        final Category dependencies = new Category("Dependencies");
        metadata.dependencies().forEach(d -> {
            dependencies.add(Entry.of(d.id(), ""));
            dependencies.add(Entry.of("Version", d.version().toString(), 1));
            dependencies.add(Entry.of("Optional", String.valueOf(d.optional()), 1));
            dependencies.add(Entry.of("Load Order", d.loadOrder().name(), 1));
        });
        this.categories.add(dependencies);

        final Category resources = new Category("Resources");
        metadata.links().homepage().ifPresent(url -> resources.add(Entry.link("Homepage", url.toString())));
        metadata.links().issues().ifPresent(url -> resources.add(Entry.link("Issues", url.toString())));
        metadata.links().source().ifPresent(url -> resources.add(Entry.link("Source", url.toString())));
        this.categories.add(resources);

        final Category other = new Category("Other");
        for (final Map.Entry<String, Object> e : metadata.properties().entrySet()) {
            other.add(Entry.of(e.getKey(), e.getValue().toString()));
        }
        this.categories.add(other);

        this.layout();
    }

    private void layout() {
        final Font font = Minecraft.getInstance().font;
        int widest = 0;
        for (final Category category : this.categories) {
            for (final Entry entry : category.entries) {
                if (entry.rawKey == null) {
                    continue;
                }
                widest = Math.max(widest, font.width(entry.rawKey) + (entry.level * MetadataPanel.INDENT));
            }
        }
        final int maxAllowedKey = Math.max(32, (this.getWidth() - AbstractScrollArea.SCROLLBAR_WIDTH) / 3);
        this.maxKeyWidth = Math.min(widest, maxAllowedKey);

        final int valueStartX = MetadataPanel.PADDING + MetadataPanel.INDENT + this.maxKeyWidth + 4 + font.width(":") + 4;
        final int maxValueWidth = Math.max(1, this.getWidth() - valueStartX - MetadataPanel.PADDING - AbstractScrollArea.SCROLLBAR_WIDTH);

        int lineCount = 0;
        for (final Category category : this.categories) {
            if (category.entries.isEmpty()) {
                continue;
            }
            lineCount++; // category header
            for (final Entry entry : category.entries) {
                if (entry.rawValue == null || entry.rawValue.isEmpty()) {
                    entry.wrappedLines = Collections.emptyList();
                    lineCount++;
                    continue;
                }
                final Component valueComponent = entry.linkStyle == null
                    ? Component.literal(entry.rawValue)
                    : Component.literal(entry.rawValue).setStyle(entry.linkStyle);
                entry.wrappedLines = font.split(valueComponent, maxValueWidth);
                lineCount += Math.max(1, entry.wrappedLines.size());
            }
            lineCount++; // spacer after category
        }
        this.totalContentHeight = lineCount * (font.lineHeight + 1) + MetadataPanel.PADDING * 2;
    }

    @Override
    protected int contentHeight() {
        return this.totalContentHeight;
    }

    @Override
    protected double scrollRate() {
        return (Minecraft.getInstance().font.lineHeight + 1) * 3.0;
    }

    @Override
    protected void renderWidget(final GuiGraphics guiGraphics, final int mouseX, final int mouseY, final float partialTick) {
        guiGraphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), MetadataPanel.BACKGROUND_COLOR);

        if (this.categories.isEmpty() || this.categories.stream().allMatch(c -> c.entries.isEmpty())) {
            final Font font = Minecraft.getInstance().font;
            final int textWidth = font.width(MetadataPanel.NO_RESULTS);
            guiGraphics.drawString(font, MetadataPanel.NO_RESULTS,
                this.getX() + this.getWidth() / 2 - textWidth / 2,
                this.getY() + 10,
                MetadataPanel.KEY_COLOR);
            return;
        }

        this.clickableLinks.clear();
        guiGraphics.enableScissor(this.getX(), this.getY(), this.getRight(), this.getBottom());
        this.drawContent(guiGraphics);
        guiGraphics.disableScissor();
        this.renderScrollbar(guiGraphics, mouseX, mouseY);
    }

    private void drawContent(final GuiGraphics guiGraphics) {
        final Font font = Minecraft.getInstance().font;
        final int lineHeight = font.lineHeight + 1;
        final int baseX = this.getX() + MetadataPanel.PADDING;
        int y = this.getY() + MetadataPanel.PADDING - (int) this.scrollAmount();

        for (final Category category : this.categories) {
            if (category.entries.isEmpty()) {
                continue;
            }

            guiGraphics.drawString(font, category.name, baseX, y, MetadataPanel.KEY_COLOR);
            y += lineHeight;

            for (final Entry entry : category.entries) {
                final int levelOffset = entry.level * MetadataPanel.INDENT;
                final int keyX = baseX + MetadataPanel.INDENT + levelOffset;
                final int separatorX = baseX + MetadataPanel.INDENT + this.maxKeyWidth + 4;
                final int valueX = separatorX + font.width(":") + 4;

                if (entry.rawKey != null) {
                    guiGraphics.drawString(font, entry.rawKey, keyX, y, MetadataPanel.KEY_COLOR);
                    if (!entry.wrappedLines.isEmpty()) {
                        guiGraphics.drawString(font, ":", separatorX, y, MetadataPanel.KEY_COLOR);
                    }
                }

                if (entry.wrappedLines.isEmpty()) {
                    y += lineHeight;
                    continue;
                }

                for (final FormattedCharSequence line : entry.wrappedLines) {
                    guiGraphics.drawString(font, line, valueX, y, MetadataPanel.PLAIN_TEXT_COLOR);
                    if (entry.linkStyle != null) {
                        final int lineWidth = font.width(line);
                        this.clickableLinks.add(new ClickableLink(valueX, y, valueX + lineWidth, y + font.lineHeight, entry.linkStyle));
                    }
                    y += lineHeight;
                }
            }
            y += lineHeight;
        }
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (!this.isMouseOver(event.x(), event.y())) {
            return false;
        }
        if (this.updateScrolling(event)) {
            return true;
        }
        final int mouseX = (int) event.x();
        final int mouseY = (int) event.y();
        for (final ClickableLink link : this.clickableLinks) {
            if (link.contains(mouseX, mouseY)) {
                return this.screen.handleComponentClicked(link.style);
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected void updateWidgetNarration(final NarrationElementOutput output) {
        if (this.activePluginName != null) {
            output.add(NarratedElementType.TITLE, this.activePluginName);
        }
    }

    private static @Nullable Style linkStyleFor(final String urlText) {
        try {
            URI uri = new URI(urlText);
            if (uri.getScheme() == null) {
                uri = new URI("https://" + urlText);
            }
            return Style.EMPTY.withClickEvent(new ClickEvent.OpenUrl(uri))
                .withUnderlined(true)
                .withColor(ChatFormatting.BLUE);
        } catch (final URISyntaxException ignored) {
            return null;
        }
    }

    private static final class Category {

        final Component name;
        final List<Entry> entries = new ArrayList<>();

        Category(final String name) {
            this.name = Component.literal(name).withStyle(s -> s.withBold(true).withUnderlined(true));
        }

        void add(final Entry entry) {
            this.entries.add(entry);
        }
    }

    private static final class Entry {

        final @Nullable String rawKey;
        final @Nullable String rawValue;
        final int level;
        final @Nullable Style linkStyle;
        List<FormattedCharSequence> wrappedLines = Collections.emptyList();

        private Entry(final @Nullable String key, final @Nullable String value, final int level, final @Nullable Style linkStyle) {
            this.rawKey = key;
            this.rawValue = value;
            this.level = level;
            this.linkStyle = linkStyle;
        }

        static Entry of(final @Nullable String key, final @Nullable String value) {
            return new Entry(key, value, 0, null);
        }

        static Entry of(final @Nullable String key, final @Nullable String value, final int level) {
            return new Entry(key, value, level, null);
        }

        static Entry link(final String key, final String value) {
            return new Entry(key, value, 0, MetadataPanel.linkStyleFor(value));
        }
    }

    private record ClickableLink(int x0, int y0, int x1, int y1, Style style) {
        boolean contains(final int x, final int y) {
            return x >= this.x0 && x <= this.x1 && y >= this.y0 && y <= this.y1;
        }
    }
}
