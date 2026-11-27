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
package org.spongepowered.common.test.gametest.world;

import net.minecraft.core.HolderOwner;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RegistryLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.event.EventListener;
import org.spongepowered.api.event.lifecycle.RegisterRegistryEvent;
import org.spongepowered.api.registry.Registry;
import org.spongepowered.api.registry.RegistryEntry;
import org.spongepowered.api.registry.RegistryRoots;
import org.spongepowered.api.registry.RegistryType;
import org.spongepowered.api.registry.RegistryTypes;
import org.spongepowered.api.world.SerializationBehavior;
import org.spongepowered.api.world.WorldTypes;
import org.spongepowered.api.world.generation.ChunkGenerator;
import org.spongepowered.api.world.generation.config.flat.FlatGeneratorConfig;
import org.spongepowered.api.world.generation.config.flat.FlatGeneratorConfigs;
import org.spongepowered.api.world.server.WorldManager;
import org.spongepowered.api.world.server.WorldTemplate;
import org.spongepowered.common.launch.Launch;
import org.spongepowered.common.test.gametest.GameTest;
import org.spongepowered.common.test.gametest.GameTestGroup;
import org.spongepowered.common.test.gametest.SpongeGameTests;
import org.spongepowered.common.world.server.SpongeWorldTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the game-scoped {@link RegistryTypes#FLAT_GENERATOR_CONFIG} registry.
 *
 * <p>The flat presets are built from the worldgen registries, and every {@code WorldLoader.load} rebuilds those.
 * Since Forge's game test server loads twice, the game answers lookups of the presets from the running server rather
 * than from the discarded first load.</p>
 */
@GameTestGroup("flat_generator_config")
public final class FlatGeneratorConfigGameTests {

    // Loading and unloading finish on Sponge's async scheduler, so give a slow machine enough ticks to finish them
    private static final int MAX_TICKS = 20 * 60 * 5;

    @GameTest
    void presetsBelongToTheServerRegistries(final GameTestHelper helper) {
        FlatGeneratorConfigGameTests.assertPresetsUsable(helper, helper.getLevel().getServer().registryAccess());
        helper.succeed();
    }

    @GameTest
    void gameLookupsAnswerFromTheServer(final GameTestHelper helper) {
        final Registry<FlatGeneratorConfig> server = Sponge.server().registry(RegistryTypes.FLAT_GENERATOR_CONFIG);
        // Plugins may build the type themselves instead of using the RegistryTypes constant
        final RegistryType<FlatGeneratorConfig> plain = RegistryType.of(
            RegistryTypes.FLAT_GENERATOR_CONFIG.root(),
            RegistryTypes.FLAT_GENERATOR_CONFIG.location()
        );

        helper.assertTrue(
            Sponge.game().registry(RegistryTypes.FLAT_GENERATOR_CONFIG) == server,
            "Game#registry did not answer from the server"
        );
        helper.assertTrue(
            Sponge.game().findRegistry(RegistryTypes.FLAT_GENERATOR_CONFIG).orElse(null) == server,
            "Game#findRegistry did not answer from the server"
        );
        helper.assertTrue(
            Sponge.game().registry(plain) == server,
            "Game#registry with a plain type did not answer from the server"
        );
        helper.assertTrue(
            FlatGeneratorConfigs.registry() == server,
            "FlatGeneratorConfigs#registry did not answer from the server"
        );
        helper.assertTrue(
            FlatGeneratorConfigs.CLASSIC_FLAT.get() == server.value(FlatGeneratorConfigs.CLASSIC_FLAT),
            "The CLASSIC_FLAT reference did not resolve to the server's preset"
        );

        final List<Registry<?>> streamed = Sponge.game()
            .streamRegistries(RegistryRoots.SPONGE)
            .filter(registry -> registry.type().equals(RegistryTypes.FLAT_GENERATOR_CONFIG))
            .toList();
        helper.assertTrue(
            streamed.size() == 1 && streamed.get(0) == server,
            "Game#streamRegistries should list the server's flat presets exactly once, got " + streamed
        );
        helper.succeed();
    }

    @GameTest
    void otherGameRegistriesStayWithTheGame(final GameTestHelper helper) {
        final Registry<?> commands = Sponge.game().registry(RegistryTypes.COMMAND_TREE_NODE_TYPE);
        helper.assertTrue(commands.stream().findAny().isPresent(), "The command tree node types are empty");
        helper.assertTrue(
            Sponge.game().findRegistry(RegistryTypes.COMMAND_TREE_NODE_TYPE).orElse(null) == commands,
            "Game#findRegistry and Game#registry disagree on a game registry"
        );
        helper.assertTrue(
            Sponge.game().streamRegistries(RegistryRoots.SPONGE).anyMatch(registry -> registry == commands),
            "Game#streamRegistries no longer lists a game registry"
        );
        helper.assertTrue(
            Sponge.server().findRegistry(RegistryTypes.COMMAND_TREE_NODE_TYPE).isEmpty(),
            "A game registry leaked into the server's registries"
        );
        helper.succeed();
    }

    @GameTest
    void repeatedLoadKeepsTheGameRegistries(final GameTestHelper helper) {
        final MinecraftServer server = helper.getLevel().getServer();
        final Registry<?> commands = Sponge.game().registry(RegistryTypes.COMMAND_TREE_NODE_TYPE);
        final AtomicInteger posts = new AtomicInteger();
        final EventListener<RegisterRegistryEvent.GameScoped> listener = event -> posts.incrementAndGet();
        SpongeGameTests.listen(RegisterRegistryEvent.GameScoped.class, listener);
        try {
            // Repeat what WorldLoaderMixin does on WorldLoader.load, since only Forge's game test server loads twice
            Launch.instance().lifecycle().establishGlobalRegistries(
                server.registries().getAccessForLoading(RegistryLayer.DIMENSIONS),
                RegistryLayer.DIMENSIONS
            );
        } finally {
            Sponge.eventManager().unregisterListeners(listener);
        }

        helper.assertTrue(posts.get() == 0, "A repeated load posted the game-scoped RegisterRegistryEvent again");
        helper.assertTrue(
            Sponge.game().registry(RegistryTypes.COMMAND_TREE_NODE_TYPE) == commands,
            "A repeated load rebuilt a game registry"
        );
        FlatGeneratorConfigGameTests.assertPresetsUsable(helper, server.registryAccess());
        helper.succeed();
    }

    @GameTest(maxTicks = FlatGeneratorConfigGameTests.MAX_TICKS)
    void presetWorldLoads(final GameTestHelper helper) {
        final ResourceKey key = ResourceKey.sponge("gametest_flat_preset");
        final WorldManager manager = Sponge.server().worldManager();
        final WorldTemplate template = FlatGeneratorConfigGameTests.template(
            key,
            FlatGeneratorConfigs.CLASSIC_FLAT.get()
        );

        final CompletableFuture<Boolean> deleted = manager.loadWorld(template)
            .thenCompose($ -> manager.unloadWorld(key))
            .thenCompose($ -> manager.deleteWorld(key));

        helper.succeedWhen(() -> {
            helper.assertTrue(deleted.isDone(), "The flat world has not finished loading, unloading and deleting");
            helper.assertTrue(
                !deleted.isCompletedExceptionally(),
                "Loading the flat world failed: " + deleted.handle(($, error) -> error).join()
            );
            helper.assertTrue(deleted.join(), "The flat world was not deleted");
        });
    }

    private static void assertPresetsUsable(final GameTestHelper helper, final RegistryAccess access) {
        final HolderOwner<Biome> biomes = access.registryOrThrow(Registries.BIOME).holderOwner();
        final List<RegistryEntry<FlatGeneratorConfig>> entries = Sponge.game()
            .registry(RegistryTypes.FLAT_GENERATOR_CONFIG)
            .streamEntries()
            .toList();
        helper.assertTrue(!entries.isEmpty(), "There are no flat generator presets");
        for (final RegistryEntry<FlatGeneratorConfig> entry : entries) {
            final FlatGeneratorConfig config = entry.value();
            helper.assertTrue(
                ((FlatLevelGeneratorSettings) (Object) config).getBiome().canSerializeIn(biomes),
                "The biome of preset " + entry.key() + " is not from the server's biome registry"
            );
            try {
                config.biome().get(Sponge.server());
                SpongeWorldTemplate.encode(
                    FlatGeneratorConfigGameTests.template(ResourceKey.sponge("gametest_flat_encode"), config),
                    access
                );
            } catch (final RuntimeException e) {
                helper.fail("Preset " + entry.key() + " is not usable: " + e);
            }
        }
    }

    private static WorldTemplate template(final ResourceKey key, final FlatGeneratorConfig config) {
        return WorldTemplate.builder()
            .key(key)
            .add(Keys.WORLD_TYPE, WorldTypes.OVERWORLD.get())
            .add(Keys.CHUNK_GENERATOR, ChunkGenerator.flat(config))
            .add(Keys.SERIALIZATION_BEHAVIOR, SerializationBehavior.AUTOMATIC)
            .add(Keys.IS_LOAD_ON_STARTUP, false)
            .add(Keys.PERFORM_SPAWN_LOGIC, false)
            .build();
    }
}
