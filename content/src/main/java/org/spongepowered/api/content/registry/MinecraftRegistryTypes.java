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
package org.spongepowered.api.content.registry;

import java.util.Objects;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.advancement.Advancement;
import org.spongepowered.api.advancement.AdvancementType;
import org.spongepowered.api.advancement.criteria.trigger.Trigger;
import org.spongepowered.api.adventure.ChatType;
import org.spongepowered.api.adventure.ResolveOperation;
import org.spongepowered.api.block.BlockType;
import org.spongepowered.api.block.entity.BlockEntityType;
import org.spongepowered.api.block.transaction.Operation;
import org.spongepowered.api.command.parameter.managed.ValueParameter;
import org.spongepowered.api.command.parameter.managed.clientcompletion.ClientCompletionType;
import org.spongepowered.api.command.parameter.managed.operator.Operator;
import org.spongepowered.api.command.registrar.CommandRegistrarType;
import org.spongepowered.api.command.registrar.tree.CommandCompletionProvider;
import org.spongepowered.api.command.registrar.tree.CommandTreeNodeType;
import org.spongepowered.api.command.selector.SelectorSortAlgorithm;
import org.spongepowered.api.command.selector.SelectorType;
import org.spongepowered.api.content.data.type.ArmorMaterial;
import org.spongepowered.api.content.data.type.ArtType;
import org.spongepowered.api.content.data.type.AttachmentSurface;
import org.spongepowered.api.content.data.type.AxolotlVariant;
import org.spongepowered.api.content.data.type.BambooLeavesType;
import org.spongepowered.api.content.data.type.BannerPatternShape;
import org.spongepowered.api.content.data.type.BellAttachmentType;
import org.spongepowered.api.content.data.type.CatType;
import org.spongepowered.api.content.data.type.ChestAttachmentType;
import org.spongepowered.api.content.data.type.ChickenVariant;
import org.spongepowered.api.content.data.type.ComparatorMode;
import org.spongepowered.api.content.data.type.CopperGolemPose;
import org.spongepowered.api.content.data.type.CopperOxidation;
import org.spongepowered.api.content.data.type.CowVariant;
import org.spongepowered.api.content.data.type.CreakingHeartState;
import org.spongepowered.api.content.data.type.DoorHinge;
import org.spongepowered.api.content.data.type.DripstoneSegment;
import org.spongepowered.api.content.data.type.FoxType;
import org.spongepowered.api.content.data.type.FrogType;
import org.spongepowered.api.content.data.type.HorseColor;
import org.spongepowered.api.content.data.type.HorseStyle;
import org.spongepowered.api.content.data.type.ItemActionType;
import org.spongepowered.api.content.data.type.ItemTier;
import org.spongepowered.api.content.data.type.JigsawBlockOrientation;
import org.spongepowered.api.content.data.type.LlamaType;
import org.spongepowered.api.content.data.type.MatterType;
import org.spongepowered.api.content.data.type.MooshroomType;
import org.spongepowered.api.content.data.type.PandaGene;
import org.spongepowered.api.content.data.type.ParrotType;
import org.spongepowered.api.content.data.type.PhantomPhase;
import org.spongepowered.api.content.data.type.PickupRule;
import org.spongepowered.api.content.data.type.PigType;
import org.spongepowered.api.content.data.type.PistonType;
import org.spongepowered.api.content.data.type.PortionType;
import org.spongepowered.api.content.data.type.PotentSulfurState;
import org.spongepowered.api.content.data.type.ProfessionType;
import org.spongepowered.api.content.data.type.PushReaction;
import org.spongepowered.api.content.data.type.RabbitType;
import org.spongepowered.api.content.data.type.RailDirection;
import org.spongepowered.api.content.data.type.SalmonSize;
import org.spongepowered.api.content.data.type.SculkSensorState;
import org.spongepowered.api.content.data.type.SideChain;
import org.spongepowered.api.content.data.type.SlabPortion;
import org.spongepowered.api.content.data.type.SpellType;
import org.spongepowered.api.content.data.type.StairShape;
import org.spongepowered.api.content.data.type.StructureMode;
import org.spongepowered.api.content.data.type.TestBlockMode;
import org.spongepowered.api.content.data.type.Tilt;
import org.spongepowered.api.content.data.type.TrialSpawnerState;
import org.spongepowered.api.content.data.type.TropicalFishShape;
import org.spongepowered.api.content.data.type.VaultState;
import org.spongepowered.api.content.data.type.VillagerType;
import org.spongepowered.api.content.data.type.WallConnectionState;
import org.spongepowered.api.content.data.type.WireAttachmentType;
import org.spongepowered.api.content.data.type.WolfSoundVariant;
import org.spongepowered.api.content.data.type.WolfVariant;
import org.spongepowered.api.content.entity.display.BillboardType;
import org.spongepowered.api.content.entity.display.ItemDisplayType;
import org.spongepowered.api.content.entity.display.TextAlignment;
import org.spongepowered.api.content.entity.living.monster.boss.dragon.phase.DragonPhaseType;
import org.spongepowered.api.content.item.recipe.smithing.TrimMaterial;
import org.spongepowered.api.content.item.recipe.smithing.TrimPattern;
import org.spongepowered.api.data.persistence.DataFormat;
import org.spongepowered.api.data.type.BodyPart;
import org.spongepowered.api.data.type.DyeColor;
import org.spongepowered.api.data.type.HandPreference;
import org.spongepowered.api.data.type.HandType;
import org.spongepowered.api.data.type.InstrumentType;
import org.spongepowered.api.data.type.NotePitch;
import org.spongepowered.api.data.type.RaidStatus;
import org.spongepowered.api.data.type.SkinPart;
import org.spongepowered.api.effect.particle.ParticleOption;
import org.spongepowered.api.effect.particle.ParticleType;
import org.spongepowered.api.effect.potion.PotionEffectType;
import org.spongepowered.api.effect.sound.SoundType;
import org.spongepowered.api.effect.sound.music.MusicDisc;
import org.spongepowered.api.entity.EntityCategory;
import org.spongepowered.api.entity.EntityType;
import org.spongepowered.api.entity.ai.goal.GoalExecutorType;
import org.spongepowered.api.entity.ai.goal.GoalType;
import org.spongepowered.api.entity.attribute.AttributeOperation;
import org.spongepowered.api.entity.attribute.type.AttributeType;
import org.spongepowered.api.entity.living.player.chat.ChatVisibility;
import org.spongepowered.api.entity.living.player.gamemode.GameMode;
import org.spongepowered.api.event.cause.entity.DismountType;
import org.spongepowered.api.event.cause.entity.MovementType;
import org.spongepowered.api.event.cause.entity.SpawnType;
import org.spongepowered.api.event.cause.entity.damage.DamageEffect;
import org.spongepowered.api.event.cause.entity.damage.DamageScaling;
import org.spongepowered.api.event.cause.entity.damage.DamageStepType;
import org.spongepowered.api.event.cause.entity.damage.DamageType;
import org.spongepowered.api.fluid.FluidType;
import org.spongepowered.api.item.FireworkShape;
import org.spongepowered.api.item.ItemRarity;
import org.spongepowered.api.item.ItemType;
import org.spongepowered.api.item.enchantment.EnchantmentType;
import org.spongepowered.api.item.inventory.ContainerType;
import org.spongepowered.api.item.inventory.equipment.EquipmentCondition;
import org.spongepowered.api.item.inventory.equipment.EquipmentGroup;
import org.spongepowered.api.item.inventory.equipment.EquipmentType;
import org.spongepowered.api.item.inventory.menu.ClickType;
import org.spongepowered.api.item.inventory.query.QueryType;
import org.spongepowered.api.item.potion.PotionType;
import org.spongepowered.api.item.recipe.Recipe;
import org.spongepowered.api.item.recipe.RecipeType;
import org.spongepowered.api.map.color.MapColorType;
import org.spongepowered.api.map.color.MapShade;
import org.spongepowered.api.map.decoration.MapDecorationType;
import org.spongepowered.api.map.decoration.orientation.MapDecorationOrientation;
import org.spongepowered.api.placeholder.PlaceholderParser;
import org.spongepowered.api.registry.DefaultedRegistryType;
import org.spongepowered.api.registry.RegistryRoots;
import org.spongepowered.api.registry.RegistryScope;
import org.spongepowered.api.registry.RegistryScopes;
import org.spongepowered.api.registry.RegistryType;
import org.spongepowered.api.registry.RegistryTypes;
import org.spongepowered.api.scheduler.TaskPriority;
import org.spongepowered.api.scoreboard.CollisionRule;
import org.spongepowered.api.scoreboard.Visibility;
import org.spongepowered.api.scoreboard.criteria.Criterion;
import org.spongepowered.api.scoreboard.displayslot.DisplaySlot;
import org.spongepowered.api.scoreboard.objective.displaymode.ObjectiveDisplayMode;
import org.spongepowered.api.service.ban.BanType;
import org.spongepowered.api.service.economy.Currency;
import org.spongepowered.api.service.economy.account.AccountDeletionResultType;
import org.spongepowered.api.service.economy.transaction.TransactionType;
import org.spongepowered.api.statistic.Statistic;
import org.spongepowered.api.statistic.StatisticCategory;
import org.spongepowered.api.util.mirror.Mirror;
import org.spongepowered.api.util.orientation.Orientation;
import org.spongepowered.api.util.rotation.Rotation;
import org.spongepowered.api.world.ChunkRegenerateFlag;
import org.spongepowered.api.world.HeightType;
import org.spongepowered.api.world.LightType;
import org.spongepowered.api.world.WorldType;
import org.spongepowered.api.world.biome.Biome;
import org.spongepowered.api.world.biome.climate.GrassColorModifier;
import org.spongepowered.api.world.biome.climate.Precipitation;
import org.spongepowered.api.world.biome.climate.TemperatureModifier;
import org.spongepowered.api.world.chunk.ChunkState;
import org.spongepowered.api.world.difficulty.Difficulty;
import org.spongepowered.api.world.explosion.ExplosionBlockInteraction;
import org.spongepowered.api.world.gamerule.GameRule;
import org.spongepowered.api.world.generation.carver.Carver;
import org.spongepowered.api.world.generation.carver.CarverType;
import org.spongepowered.api.world.generation.config.flat.FlatGeneratorConfig;
import org.spongepowered.api.world.generation.config.noise.DensityFunction;
import org.spongepowered.api.world.generation.config.noise.Noise;
import org.spongepowered.api.world.generation.config.noise.NoiseConfig;
import org.spongepowered.api.world.generation.config.noise.NoiseGeneratorConfig;
import org.spongepowered.api.world.generation.feature.DecorationStep;
import org.spongepowered.api.world.generation.feature.Feature;
import org.spongepowered.api.world.generation.feature.FeatureType;
import org.spongepowered.api.world.generation.feature.PlacedFeature;
import org.spongepowered.api.world.generation.feature.PlacementModifierType;
import org.spongepowered.api.world.generation.structure.Structure;
import org.spongepowered.api.world.generation.structure.StructureSet;
import org.spongepowered.api.world.generation.structure.StructureType;
import org.spongepowered.api.world.generation.structure.jigsaw.JigsawPool;
import org.spongepowered.api.world.generation.structure.jigsaw.ProcessorList;
import org.spongepowered.api.world.schematic.PaletteType;
import org.spongepowered.api.world.server.WorldArchetypeType;
import org.spongepowered.api.world.teleport.TeleportHelperFilter;
import org.spongepowered.api.world.weather.WeatherType;

/**
 * {@link RegistryType}s whose values are Minecraft game content. Framework-level
 * registries live in {@link RegistryTypes}.
 */

public final class MinecraftRegistryTypes {

    public static final DefaultedRegistryType<ArtType> ART_TYPE = MinecraftRegistryTypes.minecraftKeyInServer("painting_variant");

    public static final DefaultedRegistryType<ArmorMaterial> ARMOR_MATERIAL = MinecraftRegistryTypes.spongeKeyInGame("armor_material");

    public static final DefaultedRegistryType<AxolotlVariant> AXOLOTL_VARIANT = MinecraftRegistryTypes.spongeKeyInGame("axolotl_variant");

    public static final DefaultedRegistryType<ItemActionType> ITEM_ACTION_TYPE = MinecraftRegistryTypes.minecraftKeyInGame("consume_effect_type");

    public static final DefaultedRegistryType<ProfessionType> PROFESSION_TYPE = MinecraftRegistryTypes.minecraftKeyInGame("villager_profession");

    public static final DefaultedRegistryType<PushReaction> PUSH_REACTION = MinecraftRegistryTypes.spongeKeyInGame("push_reaction");

    public static final DefaultedRegistryType<TrimMaterial> TRIM_MATERIAL = MinecraftRegistryTypes.minecraftKeyInServer("trim_material");

    public static final DefaultedRegistryType<TrimPattern> TRIM_PATTERN = MinecraftRegistryTypes.minecraftKeyInServer("trim_pattern");

    public static final DefaultedRegistryType<VillagerType> VILLAGER_TYPE = MinecraftRegistryTypes.minecraftKeyInGame("villager_type");


    public static final DefaultedRegistryType<AttachmentSurface> ATTACHMENT_SURFACE = MinecraftRegistryTypes.spongeKeyInGame("attachment_surface");

    public static final DefaultedRegistryType<BambooLeavesType> BAMBOO_LEAVES_TYPE = MinecraftRegistryTypes.spongeKeyInGame("bamboo_leaves_type");

    public static final DefaultedRegistryType<BannerPatternShape> BANNER_PATTERN_SHAPE = MinecraftRegistryTypes.minecraftKeyInServer("banner_pattern");

    public static final DefaultedRegistryType<BellAttachmentType> BELL_ATTACHMENT_TYPE = MinecraftRegistryTypes.spongeKeyInGame("bell_attachment_type");

    public static final DefaultedRegistryType<BillboardType> BILLBOARD_TYPE = MinecraftRegistryTypes.spongeKeyInGame("billboard_type");

    public static final DefaultedRegistryType<CatType> CAT_TYPE = MinecraftRegistryTypes.minecraftKeyInGame("cat_variant");

    public static final DefaultedRegistryType<ChestAttachmentType> CHEST_ATTACHMENT_TYPE = MinecraftRegistryTypes.spongeKeyInGame("chest_attachment_type");

    public static final DefaultedRegistryType<ChickenVariant> CHICKEN_VARIANT = MinecraftRegistryTypes.minecraftKeyInGame("chicken_variant");

    public static final DefaultedRegistryType<ComparatorMode> COMPARATOR_MODE = MinecraftRegistryTypes.spongeKeyInGame("comparator_mode");

    public static final DefaultedRegistryType<CopperGolemPose> COPPER_GOLEM_POSE = MinecraftRegistryTypes.spongeKeyInGame("copper_golem_pose");

    public static final DefaultedRegistryType<CopperOxidation> COPPER_OXIDATION = MinecraftRegistryTypes.spongeKeyInGame("copper_oxidation");

    public static final DefaultedRegistryType<CowVariant> COW_VARIANT = MinecraftRegistryTypes.minecraftKeyInServer("cow_variant");

    public static final DefaultedRegistryType<CreakingHeartState> CREAKING_HEART_STATES = MinecraftRegistryTypes.spongeKeyInGame("creaking_heart_state");

    public static final DefaultedRegistryType<DoorHinge> DOOR_HINGE = MinecraftRegistryTypes.spongeKeyInGame("door_hinge");

    public static final DefaultedRegistryType<DragonPhaseType> DRAGON_PHASE_TYPE = MinecraftRegistryTypes.spongeKeyInGame("dragon_phase_type");

    public static final DefaultedRegistryType<DripstoneSegment> DRIPSTONE_SEGMENT = MinecraftRegistryTypes.spongeKeyInGame("dripstone_segment");

    public static final DefaultedRegistryType<FoxType> FOX_TYPE = MinecraftRegistryTypes.spongeKeyInGame("fox_type");

    public static final DefaultedRegistryType<FrogType> FROG_TYPE = MinecraftRegistryTypes.minecraftKeyInGame("frog_variant");

    public static final DefaultedRegistryType<HorseColor> HORSE_COLOR = MinecraftRegistryTypes.spongeKeyInGame("horse_color");

    public static final DefaultedRegistryType<HorseStyle> HORSE_STYLE = MinecraftRegistryTypes.spongeKeyInGame("horse_style");

    public static final DefaultedRegistryType<ItemTier> ITEM_TIER = MinecraftRegistryTypes.spongeKeyInGame("item_tier");

    public static final DefaultedRegistryType<ItemDisplayType> ITEM_DISPLAY_TYPE = MinecraftRegistryTypes.spongeKeyInGame("item_display_type");

    public static final DefaultedRegistryType<JigsawBlockOrientation> JIGSAW_BLOCK_ORIENTATION = MinecraftRegistryTypes.spongeKeyInGame("jigsaw_block_orientation");

    public static final DefaultedRegistryType<LlamaType> LLAMA_TYPE = MinecraftRegistryTypes.spongeKeyInGame("llama_type");

    public static final DefaultedRegistryType<MatterType> MATTER_TYPE = MinecraftRegistryTypes.spongeKeyInGame("matter_type");

    public static final DefaultedRegistryType<MooshroomType> MOOSHROOM_TYPE = MinecraftRegistryTypes.spongeKeyInGame("mooshroom_type");

    public static final DefaultedRegistryType<PandaGene> PANDA_GENE = MinecraftRegistryTypes.spongeKeyInGame("panda_gene");

    public static final DefaultedRegistryType<ParrotType> PARROT_TYPE = MinecraftRegistryTypes.spongeKeyInGame("parrot_type");

    public static final DefaultedRegistryType<PhantomPhase> PHANTOM_PHASE = MinecraftRegistryTypes.spongeKeyInGame("phantom_phase");

    public static final DefaultedRegistryType<PickupRule> PICKUP_RULE = MinecraftRegistryTypes.spongeKeyInGame("pickup_rule");

    public static final DefaultedRegistryType<PigType> PIG_TYPE = MinecraftRegistryTypes.minecraftKeyInGame("pig_variant");

    public static final DefaultedRegistryType<PistonType> PISTON_TYPE = MinecraftRegistryTypes.spongeKeyInGame("piston_type");

    public static final DefaultedRegistryType<PortionType> PORTION_TYPE = MinecraftRegistryTypes.spongeKeyInGame("portion_type");

    public static final DefaultedRegistryType<PotentSulfurState> POTENT_SULFUR_STATE = MinecraftRegistryTypes.spongeKeyInGame("potent_sulfur_state");

    public static final DefaultedRegistryType<RabbitType> RABBIT_TYPE = MinecraftRegistryTypes.spongeKeyInGame("rabbit_type");

    public static final DefaultedRegistryType<RailDirection> RAIL_DIRECTION = MinecraftRegistryTypes.spongeKeyInGame("rail_direction");

    public static final DefaultedRegistryType<SalmonSize> SALMON_SIZE = MinecraftRegistryTypes.spongeKeyInGame("salmon_size");

    public static final DefaultedRegistryType<SculkSensorState> SCULK_SENSOR_STATE = MinecraftRegistryTypes.spongeKeyInGame("sculk_sensor_state");

    public static final DefaultedRegistryType<SideChain> SIDE_CHAIN = MinecraftRegistryTypes.spongeKeyInGame("side_chain");

    public static final DefaultedRegistryType<SlabPortion> SLAB_PORTION = MinecraftRegistryTypes.spongeKeyInGame("slab_portion");

    public static final DefaultedRegistryType<SpellType> SPELL_TYPE = MinecraftRegistryTypes.spongeKeyInGame("spell_type");

    public static final DefaultedRegistryType<StairShape> STAIR_SHAPE = MinecraftRegistryTypes.spongeKeyInGame("stair_shape");

    public static final DefaultedRegistryType<StructureMode> STRUCTURE_MODE = MinecraftRegistryTypes.spongeKeyInGame("structure_mode");

    public static final DefaultedRegistryType<TestBlockMode> TEST_BLOCK_MODE = MinecraftRegistryTypes.spongeKeyInGame("test_block_mode");

    public static final DefaultedRegistryType<TextAlignment> TEXT_ALIGNMENT = MinecraftRegistryTypes.spongeKeyInGame("text_alignment");

    public static final DefaultedRegistryType<TrialSpawnerState> TRIAL_SPAWNER_STATE = MinecraftRegistryTypes.spongeKeyInGame("trial_spawner_state");

    public static final DefaultedRegistryType<TropicalFishShape> TROPICAL_FISH_SHAPE = MinecraftRegistryTypes.spongeKeyInGame("tropical_fish_shape");

    public static final DefaultedRegistryType<Tilt> TILT = MinecraftRegistryTypes.spongeKeyInGame("tilt");

    public static final DefaultedRegistryType<VaultState> VAULT_STATE = MinecraftRegistryTypes.spongeKeyInGame("vault_state");

    public static final DefaultedRegistryType<WallConnectionState> WALL_CONNECTION_STATE = MinecraftRegistryTypes.spongeKeyInGame("wall_connection_state");

    public static final DefaultedRegistryType<WolfVariant> WOLF_VARIANT = MinecraftRegistryTypes.minecraftKeyInServer("wolf_variant");

    public static final DefaultedRegistryType<WolfSoundVariant> WOLF_SOUND_VARIANT = MinecraftRegistryTypes.spongeKeyInGame("wolf_sound_variant");

    public static final DefaultedRegistryType<WireAttachmentType> WIRE_ATTACHMENT_TYPE = MinecraftRegistryTypes.spongeKeyInGame("wire_attachment_type");


    private static <V> DefaultedRegistryType<V> minecraftKeyInGame(final String key) {
        return RegistryType.of(RegistryRoots.MINECRAFT, ResourceKey.minecraft(Objects.requireNonNull(key, "key"))).asDefaultedType(Sponge::game);
    }

    private static <V> DefaultedRegistryType<V> minecraftKeyInServer(final String key) {
        return RegistryType.of(RegistryRoots.MINECRAFT, ResourceKey.minecraft(Objects.requireNonNull(key, "key"))).asScopedType();
    }

    private static <V> DefaultedRegistryType<V> spongeKeyInGame(final String key) {
        return RegistryType.of(RegistryRoots.SPONGE, ResourceKey.sponge(Objects.requireNonNull(key, "key"))).asDefaultedType(Sponge::game);
    }

    private static <V> DefaultedRegistryType<V> spongeKeyInServer(final String key) {
        return RegistryType.of(RegistryRoots.SPONGE, ResourceKey.sponge(Objects.requireNonNull(key, "key"))).asScopedType();
    }
}
