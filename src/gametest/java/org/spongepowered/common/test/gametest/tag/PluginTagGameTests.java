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
package org.spongepowered.common.test.gametest.tag;

import net.minecraft.gametest.framework.GameTestHelper;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.block.BlockType;
import org.spongepowered.api.block.BlockTypes;
import org.spongepowered.api.event.lifecycle.RegisterTagEvent;
import org.spongepowered.api.registry.RegistryTypes;
import org.spongepowered.api.tag.BlockTypeTags;
import org.spongepowered.api.tag.DefaultedTag;
import org.spongepowered.common.test.gametest.GameTest;
import org.spongepowered.common.test.gametest.GameTestAssertions;
import org.spongepowered.common.test.gametest.GameTestGroup;
import org.spongepowered.common.test.gametest.SpongeGameTests;

/**
 * Tags changed through {@link RegisterTagEvent} are loaded by the time the gametests run, as they would be for a
 * plugin on a dedicated server.
 */
@GameTestGroup("plugin_tags")
public final class PluginTagGameTests {

    private static final DefaultedTag<BlockType> NEW_TAG = DefaultedTag.of(RegistryTypes.BLOCK_TYPE, ResourceKey.sponge("gametest_blocks"));

    // Gametest classes are created before the server loads its data packs, which fires the event
    PluginTagGameTests() {
        SpongeGameTests.listen(RegisterTagEvent.class, event -> {
            event.tag(PluginTagGameTests.NEW_TAG).append(BlockTypes.STONE).append(BlockTypeTags.BEDS);
            event.tag(BlockTypeTags.FLOWER_POTS).append(BlockTypes.STONE);
        });
    }

    @GameTest
    void newTagHasItsValuesAndChildren(final GameTestHelper helper) {
        GameTestAssertions.assertTrue(helper, BlockTypes.STONE.get().is(PluginTagGameTests.NEW_TAG), "minecraft:stone is not in #sponge:gametest_blocks");
        GameTestAssertions.assertTrue(helper, BlockTypes.RED_BED.get().is(PluginTagGameTests.NEW_TAG), "minecraft:red_bed is not in #sponge:gametest_blocks");
        helper.succeed();
    }

    @GameTest
    void vanillaTagGainsValuesAndKeepsItsOwn(final GameTestHelper helper) {
        GameTestAssertions.assertTrue(helper, BlockTypes.STONE.get().is(BlockTypeTags.FLOWER_POTS), "minecraft:stone is not in #minecraft:flower_pots");
        GameTestAssertions.assertTrue(helper, BlockTypes.POTTED_CACTUS.get().is(BlockTypeTags.FLOWER_POTS), "minecraft:potted_cactus is not in #minecraft:flower_pots");
        helper.succeed();
    }
}
