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
package org.spongepowered.vanilla.client.gui.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.spongepowered.common.launch.Launch;
import org.spongepowered.plugin.PluginContainer;
import org.spongepowered.vanilla.client.gui.widget.MetadataPanel;
import org.spongepowered.vanilla.client.gui.widget.list.PluginSelectionList;

import java.util.ArrayList;
import java.util.List;

public final class PluginScreen extends Screen {

    private static final Component TITLE = Component.literal("Plugins");
    private static final Component SEARCH_HINT = Component.translatable("itemGroup.search");
    private static final int LIST_WIDTH_MAX = 175;
    private static final int LIST_WIDTH_MIN = 100;
    private static final int PANEL_GAP = 4;
    private static final int SEARCH_WIDTH = 200;
    private static final int SEARCH_HEIGHT = 15;
    private static final int HEADER_HEIGHT = 4 + 9 + 4 + SEARCH_HEIGHT + 4;

    private final Screen previousScreen;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private PluginSelectionList list;
    private MetadataPanel panel;
    private EditBox search;

    public PluginScreen(final Screen previousScreen) {
        super(PluginScreen.TITLE);
        this.previousScreen = previousScreen;
    }

    @Override
    protected void init() {
        this.layout.setHeaderHeight(PluginScreen.HEADER_HEIGHT);

        final LinearLayout headerLayout = this.layout.addToHeader(LinearLayout.vertical().spacing(4));
        headerLayout.defaultCellSetting().alignHorizontallyCenter();
        headerLayout.addChild(new StringWidget(this.getTitle(), this.font));
        this.search = headerLayout.addChild(new EditBox(this.font, 0, 0, PluginScreen.SEARCH_WIDTH, PluginScreen.SEARCH_HEIGHT, Component.empty()));
        this.search.setHint(PluginScreen.SEARCH_HINT);
        this.search.setResponder(this::onSearch);

        final int listWidth = this.listWidth();
        this.list = new PluginSelectionList(this.minecraft, listWidth, this.layout.getContentHeight(), this.layout.getHeaderHeight());
        this.panel = new MetadataPanel(0, this.layout.getHeaderHeight(),
            this.width - listWidth - PluginScreen.PANEL_GAP * 3,
            this.layout.getContentHeight(),
            this);
        this.list.setSelectConsumer(entry -> this.panel.setContainer(entry == null ? null : entry.container()));
        this.addRenderableWidget(this.list);
        this.addRenderableWidget(this.panel);

        final LinearLayout footerLayout = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footerLayout.addChild(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).build());

        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();

        final List<PluginContainer> plugins = new ArrayList<>(Launch.instance().pluginManager().plugins());
        this.list.populate(plugins);
        if (!plugins.isEmpty()) {
            this.panel.setContainer(plugins.get(0));
        }

        this.setInitialFocus(this.search);
    }

    @Override
    protected void repositionElements() {
        this.layout.arrangeElements();
        final int listWidth = this.listWidth();
        if (this.list != null) {
            this.list.updateSizeAndPosition(listWidth, this.layout.getContentHeight(),
                PluginScreen.PANEL_GAP, this.layout.getHeaderHeight());
        }
        if (this.panel != null) {
            final int panelX = PluginScreen.PANEL_GAP + listWidth + PluginScreen.PANEL_GAP;
            final int panelWidth = this.width - panelX - PluginScreen.PANEL_GAP;
            this.panel.setX(panelX);
            this.panel.setY(this.layout.getHeaderHeight());
            this.panel.setSize(panelWidth, this.layout.getContentHeight());
        }
    }

    private int listWidth() {
        return Math.max(PluginScreen.LIST_WIDTH_MIN, Math.min(PluginScreen.LIST_WIDTH_MAX, this.width / 3));
    }

    private void onSearch(final String query) {
        if (this.list != null) {
            this.list.applySearch(query);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.previousScreen);
    }

    @Override
    protected void handleClickEvent(final Minecraft minecraft, final ClickEvent clickEvent) {
        Screen.defaultHandleClickEvent(clickEvent, minecraft, this);
    }
}
