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
package org.spongepowered.common.data.provider.world;

import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WritableLevelData;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.content.entity.living.player.gamemode.GameMode;
import org.spongepowered.api.world.SerializationBehavior;
import org.spongepowered.api.world.WorldType;
import org.spongepowered.api.content.world.difficulty.Difficulty;
import org.spongepowered.api.world.generation.config.WorldGenerationConfig;
import org.spongepowered.api.world.server.WorldArchetype;
import org.spongepowered.api.world.server.WorldArchetypeType;
import org.spongepowered.common.SpongeCommon;
import org.spongepowered.common.bridge.world.level.storage.PrimaryLevelDataBridge;
import org.spongepowered.common.bridge.world.level.storage.ServerLevelDataBridge;
import org.spongepowered.common.data.provider.DataProviderRegistrator;
import org.spongepowered.common.util.VecHelper;
import org.spongepowered.common.world.weather.SpongeWeather;
import org.spongepowered.api.content.data.ContentKeys;

public final class WorldPropertiesData {

    private WorldPropertiesData() {
    }

    // @formatter:off
    public static void register(final DataProviderRegistrator registrator) {
        registrator
                .asMutable(LevelData.class)
                    .create(ContentKeys.SPAWN_POSITION)
                        .get(h -> VecHelper.toVector3i(h.getRespawnData().pos()))
                    .create(ContentKeys.HARDCORE)
                        .get(LevelData::isHardcore)
                    .create(ContentKeys.WORLD_DIFFICULTY)
                        .get(h -> (Difficulty) (Object) h.getDifficulty())
                .asMutable(WritableLevelData.class)
                    .create(ContentKeys.SPAWN_POSITION)
                        .get(h -> VecHelper.toVector3i(h.getRespawnData().pos()))
                        .set((h, v) -> h.setSpawn(
                            new LevelData.RespawnData(new GlobalPos(
                                h.getRespawnData().dimension(),
                                VecHelper.toBlockPos(v)
                            ), h.getRespawnData().pitch(), h.getRespawnData().yaw())))
                .asMutable(ServerLevelData.class)
                    .create(ContentKeys.GAME_MODE)
                        .get(h -> (GameMode) (Object) h.getGameType())
                        .set((h, v) -> h.setGameType((GameType) (Object) v))
                    .create(ContentKeys.COMMANDS)
                        .get(ServerLevelData::isAllowCommands)
                    .create(Keys.INITIALIZED)
                        .get(ServerLevelData::isInitialized)
                .asMutable(ServerLevelDataBridge.class)
                    .create(Keys.WORLD_TYPE)
                        .get(h -> (WorldType) (Object) h.bridge$dimensionType())
                    .create(ContentKeys.PVP)
                        .get(h -> h.bridge$pvp().orElseGet(() -> SpongeCommon.server().getGameRules().get(GameRules.PVP)))
                    .create(Keys.SERIALIZATION_BEHAVIOR)
                        .get(h -> h.bridge$serializationBehavior().orElse(SerializationBehavior.AUTOMATIC))
                    .create(Keys.VIEW_DISTANCE)
                        .get(h -> h.bridge$viewDistance().orElseGet(() -> SpongeCommon.server().getPlayerList().getViewDistance()))
                    .create(Keys.DISPLAY_NAME)
                        .get(h -> h.bridge$displayName().orElse(null))
                    .create(ContentKeys.PERFORM_SPAWN_LOGIC)
                        .get(ServerLevelDataBridge::bridge$performsSpawnLogic)
                    .create(Keys.IS_LOAD_ON_STARTUP)
                        .get(ServerLevelDataBridge::bridge$loadOnStartup)
                    .create(Keys.WORLD_ARCHETYPE_TYPE)
                        .get(h -> (WorldArchetypeType) (Object) h.bridge$levelStem())
                    .create(ContentKeys.WORLD_BORDER)
                        .get(h -> h.bridge$worldBorder().bridge$asImmutable())
                .asMutable(PrimaryLevelData.class)
                    .create(ContentKeys.WORLD_DIFFICULTY)
                        .set((h, v) -> h.setDifficulty((net.minecraft.world.Difficulty) (Object) v))
                .asMutable(PrimaryLevelDataBridge.class)
                    .create(Keys.WORLD_TYPE)
                        .set((h, v) -> h.bridge$dimensionType((DimensionType) (Object) v, true))
                    .create(ContentKeys.PVP)
                        .set(PrimaryLevelDataBridge::bridge$setPvp)
                    .create(ContentKeys.HARDCORE)
                        .set(PrimaryLevelDataBridge::bridge$hardcore)
                    .create(ContentKeys.COMMANDS)
                        .set(PrimaryLevelDataBridge::bridge$allowCommands)
                    .create(Keys.SERIALIZATION_BEHAVIOR)
                        .set(PrimaryLevelDataBridge::bridge$setSerializationBehavior)
                    .create(Keys.VIEW_DISTANCE)
                        .set(PrimaryLevelDataBridge::bridge$setViewDistance)
                    .create(Keys.DISPLAY_NAME)
                        .set(PrimaryLevelDataBridge::bridge$setDisplayName)
                    .create(ContentKeys.PERFORM_SPAWN_LOGIC)
                        .set(PrimaryLevelDataBridge::bridge$setPerformsSpawnLogic)
                    .create(Keys.IS_LOAD_ON_STARTUP)
                        .set(PrimaryLevelDataBridge::bridge$setLoadOnStartup)
                    .create(Keys.WORLD_ARCHETYPE)
                        .get(h -> WorldArchetype.of((WorldArchetypeType) (Object) h.bridge$levelStem(), (WorldGenerationConfig) h.bridge$spongeData().worldGenOptions()))
                    .create(Keys.WORLD_GEN_CONFIG)
                        .get(h -> (WorldGenerationConfig) h.bridge$spongeData().worldGenOptions())
                .asMutable(ServerLevelDataBridge.class)
                    .create(ContentKeys.WEATHER)
                        .get(h -> SpongeWeather.of(h.bridge$weatherData()))
                        .set(SpongeWeather::apply)
        ;
    }
    // @formatter:on


}
