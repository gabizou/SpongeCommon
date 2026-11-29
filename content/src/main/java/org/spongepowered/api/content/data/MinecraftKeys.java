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
package org.spongepowered.api.content.data;

import io.leangen.geantyref.TypeToken;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.block.BlockState;
import org.spongepowered.api.block.BlockType;
import org.spongepowered.api.block.entity.BlockEntity;
import org.spongepowered.api.block.entity.Jukebox;
import org.spongepowered.api.block.entity.carrier.CarrierBlockEntity;
import org.spongepowered.api.content.block.BlockTypes;
import org.spongepowered.api.content.block.entity.Banner;
import org.spongepowered.api.content.block.entity.CommandBlock;
import org.spongepowered.api.content.block.entity.CreakingHeart;
import org.spongepowered.api.content.block.entity.DecoratedPot;
import org.spongepowered.api.content.block.entity.EndGateway;
import org.spongepowered.api.content.block.entity.Lectern;
import org.spongepowered.api.content.block.entity.MobSpawner;
import org.spongepowered.api.content.block.entity.Piston;
import org.spongepowered.api.content.block.entity.Sign;
import org.spongepowered.api.content.block.entity.StructureBlock;
import org.spongepowered.api.content.block.entity.TrialSpawner;
import org.spongepowered.api.content.block.entity.carrier.Beacon;
import org.spongepowered.api.content.block.entity.carrier.BrewingStand;
import org.spongepowered.api.content.block.entity.carrier.Crafter;
import org.spongepowered.api.content.block.entity.carrier.Hopper;
import org.spongepowered.api.content.block.entity.carrier.furnace.FurnaceBlockEntity;
import org.spongepowered.api.content.data.meta.BannerPatternLayer;
import org.spongepowered.api.content.data.type.ArmorMaterial;
import org.spongepowered.api.content.data.type.ArtType;
import org.spongepowered.api.content.data.type.AttachmentSurface;
import org.spongepowered.api.content.data.type.AxolotlVariant;
import org.spongepowered.api.content.data.type.CatType;
import org.spongepowered.api.content.data.type.ChestAttachmentType;
import org.spongepowered.api.content.data.type.ChickenVariant;
import org.spongepowered.api.content.data.type.ComparatorMode;
import org.spongepowered.api.content.data.type.CopperOxidation;
import org.spongepowered.api.content.data.type.CowVariant;
import org.spongepowered.api.content.data.type.DoorHinge;
import org.spongepowered.api.content.data.type.DripstoneSegment;
import org.spongepowered.api.content.data.type.FoxType;
import org.spongepowered.api.content.data.type.FrogType;
import org.spongepowered.api.content.data.type.HorseColor;
import org.spongepowered.api.content.data.type.HorseStyle;
import org.spongepowered.api.content.data.type.ItemAction;
import org.spongepowered.api.content.data.type.ItemTier;
import org.spongepowered.api.content.data.type.LlamaType;
import org.spongepowered.api.content.data.type.MatterType;
import org.spongepowered.api.content.data.type.MooshroomType;
import org.spongepowered.api.content.data.type.PandaGene;
import org.spongepowered.api.content.data.type.PandaGenes;
import org.spongepowered.api.content.data.type.ParrotType;
import org.spongepowered.api.content.data.type.PhantomPhase;
import org.spongepowered.api.content.data.type.PickupRule;
import org.spongepowered.api.content.data.type.PigType;
import org.spongepowered.api.content.data.type.PistonType;
import org.spongepowered.api.content.data.type.PortionType;
import org.spongepowered.api.content.data.type.ProfessionType;
import org.spongepowered.api.content.data.type.PushReaction;
import org.spongepowered.api.content.data.type.RabbitType;
import org.spongepowered.api.content.data.type.RailDirection;
import org.spongepowered.api.content.data.type.SalmonSize;
import org.spongepowered.api.content.data.type.SculkSensorState;
import org.spongepowered.api.content.data.type.ShieldDamageReduction;
import org.spongepowered.api.content.data.type.ShieldItemDamageFunction;
import org.spongepowered.api.content.data.type.SlabPortion;
import org.spongepowered.api.content.data.type.SpellType;
import org.spongepowered.api.content.data.type.SpellTypes;
import org.spongepowered.api.content.data.type.StairShape;
import org.spongepowered.api.content.data.type.StructureMode;
import org.spongepowered.api.content.data.type.Tilt;
import org.spongepowered.api.content.data.type.ToolRule;
import org.spongepowered.api.content.data.type.TropicalFishShape;
import org.spongepowered.api.content.data.type.VillagerType;
import org.spongepowered.api.content.data.type.WallConnectionState;
import org.spongepowered.api.content.data.type.WireAttachmentType;
import org.spongepowered.api.content.data.type.WolfSoundVariant;
import org.spongepowered.api.content.data.type.WolfVariant;
import org.spongepowered.api.content.effect.potion.PotionEffectTypes;
import org.spongepowered.api.content.entity.AreaEffectCloud;
import org.spongepowered.api.content.entity.ExperienceOrb;
import org.spongepowered.api.content.entity.FallingBlock;
import org.spongepowered.api.content.entity.display.BillboardType;
import org.spongepowered.api.content.entity.display.DisplayEntity;
import org.spongepowered.api.content.entity.display.ItemDisplayType;
import org.spongepowered.api.content.entity.display.TextAlignment;
import org.spongepowered.api.content.entity.display.TextDisplay;
import org.spongepowered.api.content.entity.explosive.EndCrystal;
import org.spongepowered.api.content.entity.explosive.fused.PrimedTNT;
import org.spongepowered.api.content.entity.hanging.ItemFrame;
import org.spongepowered.api.content.entity.hanging.LeashKnot;
import org.spongepowered.api.content.entity.hanging.Painting;
import org.spongepowered.api.content.entity.living.ArmorStand;
import org.spongepowered.api.content.entity.living.Bat;
import org.spongepowered.api.content.entity.living.animal.Axolotl;
import org.spongepowered.api.content.entity.living.animal.Cat;
import org.spongepowered.api.content.entity.living.animal.Chicken;
import org.spongepowered.api.content.entity.living.animal.Fox;
import org.spongepowered.api.content.entity.living.animal.Ocelot;
import org.spongepowered.api.content.entity.living.animal.Panda;
import org.spongepowered.api.content.entity.living.animal.Parrot;
import org.spongepowered.api.content.entity.living.animal.Pig;
import org.spongepowered.api.content.entity.living.animal.PolarBear;
import org.spongepowered.api.content.entity.living.animal.Rabbit;
import org.spongepowered.api.content.entity.living.animal.Sheep;
import org.spongepowered.api.content.entity.living.animal.Turtle;
import org.spongepowered.api.content.entity.living.animal.Wolf;
import org.spongepowered.api.content.entity.living.animal.cow.Cow;
import org.spongepowered.api.content.entity.living.animal.cow.Mooshroom;
import org.spongepowered.api.content.entity.living.animal.frog.Frog;
import org.spongepowered.api.content.entity.living.animal.horse.Horse;
import org.spongepowered.api.content.entity.living.animal.horse.PackHorse;
import org.spongepowered.api.content.entity.living.animal.horse.llama.Llama;
import org.spongepowered.api.content.entity.living.animal.horse.llama.TraderLlama;
import org.spongepowered.api.content.entity.living.aquatic.Dolphin;
import org.spongepowered.api.content.entity.living.aquatic.fish.Pufferfish;
import org.spongepowered.api.content.entity.living.aquatic.fish.school.Salmon;
import org.spongepowered.api.content.entity.living.aquatic.fish.school.TropicalFish;
import org.spongepowered.api.content.entity.living.golem.CopperGolem;
import org.spongepowered.api.content.entity.living.golem.IronGolem;
import org.spongepowered.api.content.entity.living.golem.Shulker;
import org.spongepowered.api.content.entity.living.monster.Blaze;
import org.spongepowered.api.content.entity.living.monster.Creaking;
import org.spongepowered.api.content.entity.living.monster.Creeper;
import org.spongepowered.api.content.entity.living.monster.Enderman;
import org.spongepowered.api.content.entity.living.monster.Endermite;
import org.spongepowered.api.content.entity.living.monster.Phantom;
import org.spongepowered.api.content.entity.living.monster.Vex;
import org.spongepowered.api.content.entity.living.monster.boss.Wither;
import org.spongepowered.api.content.entity.living.monster.boss.dragon.EnderDragon;
import org.spongepowered.api.content.entity.living.monster.guardian.Guardian;
import org.spongepowered.api.content.entity.living.monster.piglin.Piglin;
import org.spongepowered.api.content.entity.living.monster.raider.Ravager;
import org.spongepowered.api.content.entity.living.monster.raider.illager.Pillager;
import org.spongepowered.api.content.entity.living.monster.raider.illager.Vindicator;
import org.spongepowered.api.content.entity.living.monster.raider.illager.spellcaster.Evoker;
import org.spongepowered.api.content.entity.living.monster.raider.illager.spellcaster.Spellcaster;
import org.spongepowered.api.content.entity.living.monster.spider.Spider;
import org.spongepowered.api.content.entity.living.monster.zombie.ZombieVillager;
import org.spongepowered.api.content.entity.living.monster.zombie.ZombifiedPiglin;
import org.spongepowered.api.content.entity.living.slime.Slime;
import org.spongepowered.api.content.entity.living.trader.Villager;
import org.spongepowered.api.content.entity.projectile.EyeOfEnder;
import org.spongepowered.api.content.entity.projectile.FishingBobber;
import org.spongepowered.api.content.entity.projectile.Potion;
import org.spongepowered.api.content.entity.projectile.ShulkerBullet;
import org.spongepowered.api.content.entity.projectile.arrow.Arrow;
import org.spongepowered.api.content.entity.projectile.arrow.ArrowLike;
import org.spongepowered.api.content.entity.projectile.explosive.FireworkRocket;
import org.spongepowered.api.content.entity.projectile.explosive.WitherSkull;
import org.spongepowered.api.content.entity.vehicle.Boat;
import org.spongepowered.api.content.entity.vehicle.minecart.BlockOccupiedMinecart;
import org.spongepowered.api.content.entity.vehicle.minecart.CommandBlockMinecart;
import org.spongepowered.api.content.entity.vehicle.minecart.FurnaceMinecart;
import org.spongepowered.api.content.entity.vehicle.minecart.Minecart;
import org.spongepowered.api.content.entity.vehicle.minecart.MinecartLike;
import org.spongepowered.api.content.entity.weather.LightningBolt;
import org.spongepowered.api.content.fluid.FluidTypes;
import org.spongepowered.api.content.item.ItemTypes;
import org.spongepowered.api.content.item.enchantment.EnchantmentTypes;
import org.spongepowered.api.content.item.recipe.smithing.ArmorTrim;
import org.spongepowered.api.content.tag.BlockTypeTags;
import org.spongepowered.api.content.world.WorldTypes;
import org.spongepowered.api.content.world.weather.WeatherTypes;
import org.spongepowered.api.data.Key;
import org.spongepowered.api.data.DataHolder;
import org.spongepowered.api.data.DataManipulator;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.data.type.BodyPart;
import org.spongepowered.api.data.type.BodyParts;
import org.spongepowered.api.data.type.DyeColor;
import org.spongepowered.api.data.type.HandPreference;
import org.spongepowered.api.data.type.InstrumentType;
import org.spongepowered.api.data.type.NotePitch;
import org.spongepowered.api.data.type.SkinPart;
import org.spongepowered.api.data.value.ListValue;
import org.spongepowered.api.data.value.MapValue;
import org.spongepowered.api.data.value.SetValue;
import org.spongepowered.api.data.value.Value;
import org.spongepowered.api.data.value.ValueContainer;
import org.spongepowered.api.data.value.WeightedCollectionValue;
import org.spongepowered.api.effect.VanishState;
import org.spongepowered.api.effect.particle.ParticleEffect;
import org.spongepowered.api.effect.particle.ParticleOption;
import org.spongepowered.api.effect.particle.ParticleType;
import org.spongepowered.api.effect.potion.PotionEffect;
import org.spongepowered.api.effect.potion.PotionEffectType;
import org.spongepowered.api.effect.sound.SoundType;
import org.spongepowered.api.effect.sound.music.MusicDisc;
import org.spongepowered.api.entity.Ageable;
import org.spongepowered.api.content.entity.Angerable;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.entity.EntityArchetype;
import org.spongepowered.api.entity.EntityCategory;
import org.spongepowered.api.entity.EntityType;
import org.spongepowered.api.entity.Item;
import org.spongepowered.api.content.entity.Ownable;
import org.spongepowered.api.entity.ai.goal.GoalExecutorTypes;
import org.spongepowered.api.entity.attribute.ItemAttribute;
import org.spongepowered.api.entity.explosive.Explosive;
import org.spongepowered.api.entity.explosive.fused.FusedExplosive;
import org.spongepowered.api.content.entity.hanging.Hanging;
import org.spongepowered.api.entity.living.Agent;
import org.spongepowered.api.entity.living.Humanoid;
import org.spongepowered.api.entity.living.Living;
import org.spongepowered.api.entity.living.animal.Animal;
import org.spongepowered.api.content.entity.living.animal.TameableAnimal;
import org.spongepowered.api.entity.living.monster.Patroller;
import org.spongepowered.api.content.entity.living.monster.boss.Boss;
import org.spongepowered.api.entity.living.monster.raider.Raider;
import org.spongepowered.api.entity.living.player.CooldownTracker;
import org.spongepowered.api.entity.living.player.Player;
import org.spongepowered.api.entity.living.player.User;
import org.spongepowered.api.entity.living.player.chat.ChatVisibility;
import org.spongepowered.api.entity.living.player.gamemode.GameMode;
import org.spongepowered.api.entity.living.player.server.ServerPlayer;
import org.spongepowered.api.content.entity.projectile.AcceleratingProjectile;
import org.spongepowered.api.content.entity.projectile.IgnitingProjectile;
import org.spongepowered.api.entity.projectile.Projectile;
import org.spongepowered.api.event.cause.entity.damage.DamageType;
import org.spongepowered.api.event.cause.entity.damage.source.DamageSource;
import org.spongepowered.api.event.cause.entity.damage.source.DamageSources;
import org.spongepowered.api.fluid.FluidStackSnapshot;
import org.spongepowered.api.item.FireworkEffect;
import org.spongepowered.api.item.FireworkShape;
import org.spongepowered.api.item.ItemRarity;
import org.spongepowered.api.item.ItemType;
import org.spongepowered.api.item.enchantment.Enchantment;
import org.spongepowered.api.item.inventory.Inventory;
import org.spongepowered.api.item.inventory.ItemStack;
import org.spongepowered.api.item.inventory.ItemStackLike;
import org.spongepowered.api.item.inventory.ItemStackSnapshot;
import org.spongepowered.api.item.inventory.Slot;
import org.spongepowered.api.item.inventory.equipment.EquipmentType;
import org.spongepowered.api.item.inventory.slot.EquipmentSlot;
import org.spongepowered.api.item.inventory.type.GridInventory;
import org.spongepowered.api.item.merchant.Merchant;
import org.spongepowered.api.item.merchant.TradeOffer;
import org.spongepowered.api.item.potion.PotionType;
import org.spongepowered.api.map.MapCanvas;
import org.spongepowered.api.map.MapInfo;
import org.spongepowered.api.map.decoration.MapDecoration;
import org.spongepowered.api.profile.GameProfile;
import org.spongepowered.api.profile.property.ProfileProperty;
import org.spongepowered.api.projectile.source.ProjectileSource;
import org.spongepowered.api.raid.Raid;
import org.spongepowered.api.raid.RaidWave;
import org.spongepowered.api.registry.DefaultedRegistryType;
import org.spongepowered.api.statistic.Statistic;
import org.spongepowered.api.tag.Tag;
import org.spongepowered.api.util.Axis;
import org.spongepowered.api.util.Color;
import org.spongepowered.api.util.Direction;
import org.spongepowered.api.util.MinecraftDayTime;
import org.spongepowered.api.util.Range;
import org.spongepowered.api.util.RespawnLocation;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.api.util.Transform;
import org.spongepowered.api.util.orientation.Orientation;
import org.spongepowered.api.world.DefaultWorldKeys;
import org.spongepowered.api.world.SerializationBehavior;
import org.spongepowered.api.world.World;
import org.spongepowered.api.world.WorldType;
import org.spongepowered.api.world.WorldTypeEffect;
import org.spongepowered.api.world.biome.Biome;
import org.spongepowered.api.world.biome.ambient.ParticleConfig;
import org.spongepowered.api.world.biome.ambient.SoundConfig;
import org.spongepowered.api.world.biome.climate.GrassColorModifier;
import org.spongepowered.api.world.biome.climate.Precipitation;
import org.spongepowered.api.world.biome.climate.TemperatureModifier;
import org.spongepowered.api.world.biome.spawner.NaturalSpawnCost;
import org.spongepowered.api.world.biome.spawner.NaturalSpawner;
import org.spongepowered.api.world.border.WorldBorder;
import org.spongepowered.api.world.difficulty.Difficulty;
import org.spongepowered.api.world.explosion.Explosion;
import org.spongepowered.api.world.generation.ChunkGenerator;
import org.spongepowered.api.world.generation.carver.Carver;
import org.spongepowered.api.world.generation.config.WorldGenerationConfig;
import org.spongepowered.api.world.generation.feature.DecorationStep;
import org.spongepowered.api.world.generation.feature.PlacedFeature;
import org.spongepowered.api.world.portal.Portal;
import org.spongepowered.api.world.portal.PortalLogic;
import org.spongepowered.api.world.server.ServerLocation;
import org.spongepowered.api.world.server.ServerWorld;
import org.spongepowered.api.world.server.WorldArchetype;
import org.spongepowered.api.world.server.WorldArchetypeType;
import org.spongepowered.api.world.server.storage.ServerWorldProperties;
import org.spongepowered.api.world.storage.WorldProperties;
import org.spongepowered.api.world.weather.Weather;
import org.spongepowered.api.world.weather.WeatherType;
import org.spongepowered.math.matrix.Matrix4d;
import org.spongepowered.math.vector.Vector2i;
import org.spongepowered.math.vector.Vector3d;
import org.spongepowered.math.vector.Vector3i;
import org.spongepowered.plugin.PluginContainer;

/**
 * {@link Key}s whose values are Minecraft game content, or that only apply to
 * Minecraft-provided types. Framework-level keys live in {@link Keys}.
 */
@SuppressWarnings({"unused", "WeakerAccess"})
public final class MinecraftKeys {

    /**
     * The modifier to {@link Keys#VELOCITY} of a {@link org.spongepowered.api.content.entity.vehicle.minecart.Minecart} while airborne.
     */
    public static final Key<Value<Vector3d>> AIRBORNE_VELOCITY_MODIFIER = MinecraftKeys.key(ResourceKey.sponge("airborne_velocity_modifier"), Vector3d.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.ArmorMaterial} of an armor {@link ItemStack}.
     * Readonly
     */
    public static final Key<Value<ArmorMaterial>> ARMOR_MATERIAL = MinecraftKeys.key(ResourceKey.sponge("armor_material"), ArmorMaterial.class);

    /**
     * The {@link org.spongepowered.api.content.item.recipe.smithing.ArmorTrim} of an armor {@link ItemStackLike ItemStack}. Can be modified.
     */
    public static final Key<Value<ArmorTrim>> ARMOR_TRIM = MinecraftKeys.key(ResourceKey.sponge("armor_trim"), ArmorTrim.class);

    /**
     * The type of {@link org.spongepowered.api.content.data.type.ArtType} shown by {@link org.spongepowered.api.content.entity.hanging.Painting}s.
     */
    public static final Key<Value<ArtType>> ART_TYPE = MinecraftKeys.key(ResourceKey.sponge("art_type"), ArtType.class);

    /**
     * The attachment {@link org.spongepowered.api.content.data.type.AttachmentSurface} of a button or lever {@link BlockState}
     */
    public static final Key<Value<AttachmentSurface>> ATTACHMENT_SURFACE = MinecraftKeys.key(ResourceKey.sponge("attachment_surface"), AttachmentSurface.class);

    /**
     * The damage dealt by an {@link org.spongepowered.api.content.entity.projectile.arrow.ArrowLike} on impact.
     */
    public static final Key<Value<Double>> ATTACK_DAMAGE = MinecraftKeys.key(ResourceKey.sponge("attack_damage"), Double.class);

    /**
     * The time of a {@link org.spongepowered.api.content.entity.living.monster.raider.Ravager} is considered attacking.
     */
    public static final Key<Value<Ticks>> ATTACK_TIME = MinecraftKeys.key(ResourceKey.sponge("attack_time"), Ticks.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.AxolotlVariant} of an {@link org.spongepowered.api.content.entity.living.animal.Axolotl}.
     */
    public static final Key<Value<AxolotlVariant>> AXOLOTL_VARIANT = MinecraftKeys.key(ResourceKey.sponge("axolotl_variant"), AxolotlVariant.class);

    /**
     * The {@link org.spongepowered.api.content.data.meta.BannerPatternLayer}s of a {@link org.spongepowered.api.content.block.entity.Banner}.
     */
    public static final Key<ListValue<BannerPatternLayer>> BANNER_PATTERN_LAYERS = MinecraftKeys.listKey(ResourceKey.sponge("banner_pattern_layers"), BannerPatternLayer.class);

    /**
     * The target entity of a {@link org.spongepowered.api.content.entity.living.monster.guardian.Guardian} beam.
     */
    public static final Key<Value<Living>> BEAM_TARGET_ENTITY = MinecraftKeys.key(ResourceKey.sponge("beam_target_entity"), Living.class);

    /**
     * The {@link org.spongepowered.api.content.entity.display.BillboardType} of a {@link org.spongepowered.api.content.entity.display.DisplayEntity}.
     */
    public static final Key<Value<BillboardType>> BILLBOARD_TYPE = MinecraftKeys.key(ResourceKey.sponge("billboard_type"), BillboardType.class);

    /**
     * The amount of light that is emitted by the surrounding blocks at a block {@link ServerLocation}.
     * The value scales normally from 0 to 1.
     * <p>In vanilla minecraft is this value in steps of 1/15 from 0 to 1.</p>
     * <p>For the skylight see {@link #SKY_LIGHT}.</p>
     * Readonly
     * <p>
     * Or the blocklight override for a {@link org.spongepowered.api.content.entity.display.DisplayEntity}.
     * </p>
     */
    public static final Key<Value<Integer>> BLOCK_LIGHT = MinecraftKeys.key(ResourceKey.sponge("block_light"), Integer.class);

    /**
     * The {@link BlockState} of a {@link org.spongepowered.api.content.entity.vehicle.minecart.BlockOccupiedMinecart}, {@link org.spongepowered.api.content.entity.FallingBlock} or {@link org.spongepowered.api.content.block.entity.Piston moving Piston}.
     */
    public static final Key<Value<BlockState>> BLOCK_STATE = MinecraftKeys.key(ResourceKey.sponge("block_state"), BlockState.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.FallingBlock} can drop as an item.
     */
    public static final Key<Value<Boolean>> CAN_DROP_AS_ITEM = MinecraftKeys.key(ResourceKey.sponge("can_drop_as_item"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.FallingBlock} will damage an {@link Entity} it lands on.
     */
    public static final Key<Value<Boolean>> CAN_HURT_ENTITIES = MinecraftKeys.key(ResourceKey.sponge("can_hurt_entities"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.vehicle.Boat} can move on land.
     */
    public static final Key<Value<Boolean>> CAN_MOVE_ON_LAND = MinecraftKeys.key(ResourceKey.sponge("can_move_on_land"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.FallingBlock} will place itself upon landing.
     */
    public static final Key<Value<Boolean>> CAN_PLACE_AS_BLOCK = MinecraftKeys.key(ResourceKey.sponge("can_place_as_block"), Boolean.class);

    /**
     * The current casting time of a {@link org.spongepowered.api.content.entity.living.monster.raider.illager.spellcaster.Spellcaster}.
     */
    public static final Key<Value<Integer>> CASTING_TIME = MinecraftKeys.key(ResourceKey.sponge("casting_time"), Integer.class);

    /**
     * The type of a {@link org.spongepowered.api.content.entity.living.animal.Cat}.
     */
    public static final Key<Value<CatType>> CAT_TYPE = MinecraftKeys.key(ResourceKey.sponge("cat_type"), CatType.class);

    /**
     * The attachment of a {@link org.spongepowered.api.content.block.BlockTypes#CHEST} or {@link org.spongepowered.api.content.block.BlockTypes#TRAPPED_CHEST} {@link BlockState}.
     */
    public static final Key<Value<ChestAttachmentType>> CHEST_ATTACHMENT_TYPE = MinecraftKeys.key(ResourceKey.sponge("chest_attachment_type"), ChestAttachmentType.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.ChickenVariant} of a {@link org.spongepowered.api.content.entity.living.animal.Chicken}.
     */
    public static final Key<Value<ChickenVariant>> CHICKEN_VARIANT = MinecraftKeys.key(ResourceKey.sponge("chicken_variant"), ChickenVariant.class);

    /**
     * The {@link Color} of an {@link ItemStack}
     * <p>
     *     e.g. {@link org.spongepowered.api.content.item.ItemTypes#LEATHER_CHESTPLATE} or {@link org.spongepowered.api.content.item.ItemTypes#POTION} custom color
     * </p>
     * or an {@link org.spongepowered.api.content.entity.AreaEffectCloud}.
     */
    public static final Key<Value<Color>> COLOR = MinecraftKeys.key(ResourceKey.sponge("color"), Color.class);

    /**
     * A command stored in a {@link org.spongepowered.api.content.block.entity.CommandBlock} or {@link org.spongepowered.api.content.entity.vehicle.minecart.CommandBlockMinecart}.
     */
    public static final Key<Value<String>> COMMAND = MinecraftKeys.key(ResourceKey.sponge("command"), String.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.ComparatorMode} of a {@link org.spongepowered.api.content.block.BlockTypes#COMPARATOR} {@link BlockState}.
     */
    public static final Key<Value<ComparatorMode>> COMPARATOR_MODE = MinecraftKeys.key(ResourceKey.sponge("comparator_mode"), ComparatorMode.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.ItemAction}s an {@link ItemStack} will apply when consumed.
     */
    public static final Key<ListValue<ItemAction>> CONSUME_ACTIONS = MinecraftKeys.listKey(ResourceKey.sponge("consume_effects"), ItemAction.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.CopperOxidation} state of a {@link BlockState block}
     * (given that it applies to the {@link org.spongepowered.api.content.tag.BlockTypeTags#COPPER} tag) or
     * a {@link org.spongepowered.api.content.entity.living.golem.CopperGolem}
     */
    public static final Key<Value<CopperOxidation>> COPPER_OXIDATION = MinecraftKeys.key(ResourceKey.sponge("copper_oxidation"), CopperOxidation.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.CowVariant} of a {@link org.spongepowered.api.content.entity.living.animal.cow.Cow}.
     */
    public static final Key<Value<CowVariant>> COW_VARIANT = MinecraftKeys.key(ResourceKey.sponge("cow_variant"), CowVariant.class);

    /**
     * The amount of ticks a {@link org.spongepowered.api.content.block.entity.carrier.Hopper} has to wait before transferring the next item. (in Vanilla this is 8 ticks)
     * or
     * The amount of ticks a {@link org.spongepowered.api.content.block.entity.EndGateway} has to wait for the next teleportation.
     * or
     * The amount of ticks a {@link org.spongepowered.api.content.block.entity.carrier.Crafter} has to wait for the next craft.
     * or
     * The amount of ticks an {@link ItemStack} has to wait before being used again, primarily in conjunction
     * with {@link Keys#COOLDOWN_GROUP} in a joined {@link ValueContainer} to be offered as a custom cooldown. Using
     * a {@link DataManipulator#mutableOf( Iterable)} to set this value using {@link Value#mutableOf( Key, Object)}
     * to join together a group is ideal.
     */
    public static final Key<Value<Ticks>> COOLDOWN = MinecraftKeys.key(ResourceKey.sponge("cooldown"), Ticks.class);

    /**
     * The coordinates of where a {@link org.spongepowered.api.content.entity.living.monster.Creaking} has
     * it's bonded {@link org.spongepowered.api.content.block.entity.CreakingHeart home} set to. Can be
     * overridden.
     *
     * When a {@link org.spongepowered.api.content.entity.living.monster.Creaking} is spawned, it can
     * be considered linked to a heart or not.
     */
    public static final Key<Value<Vector3i>> CREAKING_HOME_POSITION = MinecraftKeys.key(ResourceKey.sponge("creaking_home_position"), Vector3i.class);

    /**
     * Marks whether a {@link org.spongepowered.api.content.entity.living.monster.Creaking} is considered transient. When transient, it may be
     * invulnerable to most all {@link DamageSource}s. Note that this is not mutable.
     */
    public static final Key<Value<Boolean>> CREAKING_IS_LINKED = MinecraftKeys.key(ResourceKey.sponge("creaking_transient"), Boolean.class);

    /**
     * The current {@link org.spongepowered.api.content.data.type.SpellType} a {@link org.spongepowered.api.content.entity.living.monster.raider.illager.spellcaster.Spellcaster} is casting.
     */
    public static final Key<Value<SpellType>> CURRENT_SPELL = MinecraftKeys.key(ResourceKey.sponge("current_spell"), SpellType.class);

    /**
     * The damage dealt towards entities of a specific {@link EntityType} by a {@link org.spongepowered.api.content.entity.projectile.arrow.ArrowLike}.
     *
     * <p>Note that in events, the damage defined for the provided
     * {@link EntityType} will take priority over the "default" damage as
     * defined from {@link org.spongepowered.api.content.entity.projectile.arrow.ArrowLike#attackDamage()}.</p>
     *
     * <p>Types not present in this mapping will be
     * dealt damage to according to {@link #ATTACK_DAMAGE}.</p>
     */
    public static final Key<MapValue<EntityType<?>, Double>> CUSTOM_ATTACK_DAMAGE = MinecraftKeys.mapKey(ResourceKey.sponge("custom_attack_damage"), new TypeToken<EntityType<?>>() {}, TypeToken.get(Double.class));

    /**
     * How much damage a {@link org.spongepowered.api.content.entity.FallingBlock} deals to {@link Living} entities
     * it hits per block fallen.
     *
     * <p>This damage is capped by {@link #MAX_FALL_DAMAGE}.</p>
     */
    public static final Key<Value<Double>> DAMAGE_PER_BLOCK = MinecraftKeys.key(ResourceKey.sponge("damage_per_block"), Double.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.ItemAction}s an {@link ItemStack} will apply on death.
     */
    public static final Key<ListValue<ItemAction>> DEATH_PROTECTION_ACTIONS = MinecraftKeys.listKey(ResourceKey.sponge("death_protection_effects"), ItemAction.class);

    /**
     * The modifier to {@link Keys#VELOCITY} of a {@link org.spongepowered.api.content.entity.vehicle.minecart.Minecart} while derailed.
     */
    public static final Key<Value<Vector3d>> DERAILED_VELOCITY_MODIFIER = MinecraftKeys.key(ResourceKey.sponge("derailed_velocity_modifier"), Vector3d.class);

    /**
     * The detonator of a {@link org.spongepowered.api.content.entity.explosive.fused.PrimedTNT}.
     */
    public static final Key<Value<Living>> DETONATOR = MinecraftKeys.key(ResourceKey.sponge("detonator"), Living.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.DoorHinge} of a door {@link BlockState}.
     */
    public static final Key<Value<DoorHinge>> DOOR_HINGE = MinecraftKeys.key(ResourceKey.sponge("door_hinge"), DoorHinge.class);

    /**
     * The type of dripstone a certain {@link org.spongepowered.api.content.block.BlockTypes#DRIPSTONE_BLOCK} represents.
     */
    public static final Key<Value<DripstoneSegment>> DRIPSTONE_SEGMENT = MinecraftKeys.key(ResourceKey.sponge("dripstone_segment"), DripstoneSegment.class);

    /**
     * The remaining duration (in ticks) of an {@link org.spongepowered.api.content.entity.AreaEffectCloud}.
     */
    public static final Key<Value<Ticks>> DURATION = MinecraftKeys.key(ResourceKey.sponge("duration"), Ticks.class);

    /**
     * The amount of ticks the duration of an {@link org.spongepowered.api.content.entity.AreaEffectCloud}
     * is increased or reduced when it applies its effect.
     */
    public static final Key<Value<Ticks>> DURATION_ON_USE = MinecraftKeys.key(ResourceKey.sponge("duration_on_use"), Ticks.class);

    /**
     * The color of a dyeable {@link BlockState}, {@link ItemStack} or entity like {@link org.spongepowered.api.content.entity.living.animal.Cat}s.
     * or
     * The base {@link DyeColor} of a {@link org.spongepowered.api.content.block.entity.Banner} or {@link org.spongepowered.api.content.entity.living.aquatic.fish.school.TropicalFish}.
     */
    public static final Key<Value<DyeColor>> DYE_COLOR = MinecraftKeys.key(ResourceKey.sponge("dye_color"), DyeColor.class);

    /**
     * The time a {@link org.spongepowered.api.content.entity.living.animal.Panda} has been eating (in ticks) or
     * the time an {@link ItemStack} takes to eat.
     */
    public static final Key<Value<Ticks>> EATING_TIME = MinecraftKeys.key(ResourceKey.sponge("eating_time"), Ticks.class);

    /**
     * The time (in ticks) until a {@link org.spongepowered.api.content.entity.living.animal.Chicken} lays an {@link org.spongepowered.api.content.item.ItemTypes#EGG}.
     *
     * <p>
     *     Vanilla will calculate the egg timer by taking a random value between
     *     0 (inclusive) and 6000 (exclusive) and then add that by another 6000.
     *     This unit ends up being in ticks. Once the chicken lays the egg, this
     *     calculation is ran again.
     * </p>
     */
    public static final Key<Value<Ticks>> EGG_TIME = MinecraftKeys.key(ResourceKey.sponge("egg_time"), Ticks.class);

    /**
     * The remaining ticks until a {@link org.spongepowered.api.content.block.entity.PotentSulfur}
     * block entity toggles between its dormant and erupting states.
     *
     * <p>The value is absent when the block entity has not yet evaluated
     * its surroundings or when no suitable noxious source is present.</p>
     */
    public static final Key<Value<Ticks>> ERUPTION_COUNTDOWN = MinecraftKeys.key(ResourceKey.sponge("eruption_countdown"), Ticks.class);

    /**
     * The amount of ticks a {@link org.spongepowered.api.content.entity.FallingBlock} has been falling for.
     */
    public static final Key<Value<Ticks>> FALL_TIME = MinecraftKeys.key(ResourceKey.sponge("fall_time"), Ticks.class);

    /**
     * The {@link FireworkEffect}s of a
     * {@link org.spongepowered.api.content.item.ItemTypes#FIREWORK_STAR}, {@link org.spongepowered.api.content.item.ItemTypes#FIREWORK_ROCKET} {@link ItemStack} or a
     * {@link org.spongepowered.api.content.entity.projectile.explosive.FireworkRocket}.
     */
    public static final Key<ListValue<FireworkEffect>> FIREWORK_EFFECTS = MinecraftKeys.listKey(ResourceKey.sponge("firework_effects"), FireworkEffect.class);

    /**
     * The flight duration of a {@link org.spongepowered.api.content.entity.projectile.explosive.FireworkRocket}
     *
     * <p>The duration is tiered and will stay partially random. A rocket will
     * fly for roughly {@code modifier * 10 + (random number from 0 to 13)}
     * ticks in Vanilla Minecraft.</p>
     */
    public static final Key<Value<Ticks>> FIREWORK_FLIGHT_MODIFIER = MinecraftKeys.key(ResourceKey.sponge("firework_flight_modifier"), Ticks.class);

    /**
     * A {@link org.spongepowered.api.content.entity.living.animal.Fox fox's} first trusted {@link UUID}, usually a {@link Player}.
     */
    public static final Key<Value<UUID>> FIRST_TRUSTED = MinecraftKeys.key(ResourceKey.sponge("first_trusted"), UUID.class);

    /**
     * The type of a {@link org.spongepowered.api.content.entity.living.animal.Fox}.
     */
    public static final Key<Value<FoxType>> FOX_TYPE = MinecraftKeys.key(ResourceKey.sponge("fox_type"), FoxType.class);

    /**
     * The type of a {@link org.spongepowered.api.content.entity.living.animal.frog.Frog}.
     */
    public static final Key<Value<FrogType>> FROG_TYPE = MinecraftKeys.key(ResourceKey.sponge("frog_type"), FrogType.class);

    /**
     * Represents the {@link Key} for the amount of fuel left in a {@link org.spongepowered.api.content.block.entity.carrier.BrewingStand} or {@link org.spongepowered.api.content.block.entity.carrier.furnace.FurnaceBlockEntity} or {@link org.spongepowered.api.content.entity.vehicle.minecart.FurnaceMinecart}
     *
     * <p>One {@link org.spongepowered.api.content.item.ItemTypes#BLAZE_POWDER} adds 20 fuel to the brewing stand.</p>
     * <p>The fuel value corresponds with the number of batches of potions that can be brewed.</p>
     *
     * <p>See {@link Keys#BURN_TIME} for the burn time added by a fuel {@link ItemStack} to a furnace</p>
     */
    public static final Key<Value<Integer>> FUEL = MinecraftKeys.key(ResourceKey.sponge("fuel"), Integer.class);

    /**
     * The player represented by a {@link org.spongepowered.api.content.block.BlockTypes#PLAYER_HEAD} (and {@link org.spongepowered.api.content.block.BlockTypes#PLAYER_WALL_HEAD})
     * {@link BlockState} or a {@link org.spongepowered.api.content.item.ItemTypes#PLAYER_HEAD} {@link ItemStack}.
     *
     * <p>The offered game profile will be set exactly, unlike in vanilla where the game profile will
     * be resolved automatically for properties (including textures). You can obtain a game profile with
     * properties using {@link org.spongepowered.api.profile.GameProfileManager#profile}.</p>
     */
    public static final Key<Value<GameProfile>> GAME_PROFILE = MinecraftKeys.key(ResourceKey.sponge("game_profile"), GameProfile.class);

    /**
     * Whether a {@link org.spongepowered.api.content.block.entity.Sign.SignText} has glowing text (from dying
     * with {@link org.spongepowered.api.content.item.ItemTypes#GLOW_INK_SAC}). When using it on {@link org.spongepowered.api.content.block.entity.Sign} this refers to the {@link #SIGN_FRONT_TEXT} only.
     */
    public static final Key<Value<Boolean>> GLOWING_TEXT = MinecraftKeys.key(ResourceKey.sponge("glowing_text"), Boolean.class);

    /**
     * Whether an {@link org.spongepowered.api.content.entity.living.ArmorStand}'s arms are visible.
     */
    public static final Key<Value<Boolean>> HAS_ARMS = MinecraftKeys.key(ResourceKey.sponge("has_arms"), Boolean.class);

    /**
     * Whether an {@link org.spongepowered.api.content.entity.living.ArmorStand} has a visible base plate.
     */
    public static final Key<Value<Boolean>> HAS_BASE_PLATE = MinecraftKeys.key(ResourceKey.sponge("has_base_plate"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.horse.PackHorse} has a chest.
     */
    public static final Key<Value<Boolean>> HAS_CHEST = MinecraftKeys.key(ResourceKey.sponge("has_chest"), Boolean.class);

    /**
     * Whether the {@link org.spongepowered.api.content.entity.display.TextDisplay} has a default background.
     */
    public static final Key<Value<Boolean>> HAS_DEFAULT_BACKGROUND = MinecraftKeys.key(ResourceKey.sponge("has_default_background"), Boolean.class);

    /**
     *Whether a {@link org.spongepowered.api.content.entity.living.animal.Turtle} currently has an egg.
     */
    public static final Key<Value<Boolean>> HAS_EGG = MinecraftKeys.key(ResourceKey.sponge("has_egg"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.aquatic.Dolphin} has a fish.
     * <p>
     *     Dolphins will navigate to a treasure (if a structure that provides one is nearby)
     *     if they have been given a fish.
     * </p>
     */
    public static final Key<Value<Boolean>> HAS_FISH = MinecraftKeys.key(ResourceKey.sponge("has_fish"), Boolean.class);

    /**
     * Whether an {@link org.spongepowered.api.content.entity.living.ArmorStand} is a "marker" stand.
     *
     * <p>If {@code true}, the armor stand's bounding box is near
     * impossible to see, and the armor stand can no longer be
     * interacted with.</p>
     */
    public static final Key<Value<Boolean>> HAS_MARKER = MinecraftKeys.key(ResourceKey.sponge("has_marker"), Boolean.class);

    /**
     * Whether the {@link org.spongepowered.api.content.entity.display.TextDisplay} has a shadow.
     */
    public static final Key<Value<Boolean>> HAS_TEXT_SHADOW = MinecraftKeys.key(ResourceKey.sponge("has_text_shadow"), Boolean.class);

    /**
     * The {@link org.spongepowered.api.content.entity.explosive.EndCrystal} currently healing an {@link org.spongepowered.api.content.entity.living.monster.boss.dragon.EnderDragon}.
     */
    public static final Key<Value<EndCrystal>> HEALING_CRYSTAL = MinecraftKeys.key(ResourceKey.sponge("healing_crystal"), EndCrystal.class);

    /**
     * The hidden {@link org.spongepowered.api.content.data.type.PandaGene gene} of a {@link org.spongepowered.api.content.entity.living.animal.Panda}.
     */
    public static final Key<Value<PandaGene>> HIDDEN_GENE = MinecraftKeys.key(ResourceKey.sponge("hidden_gene"), PandaGene.class);

    /**
     * The {@link Vector3i position} where a {@link org.spongepowered.api.content.entity.living.animal.Turtle} lays {@link org.spongepowered.api.content.block.BlockTypes#TURTLE_EGG eggs}.
     */
    public static final Key<Value<Vector3i>> HOME_POSITION = MinecraftKeys.key(ResourceKey.sponge("home_position"), Vector3i.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.HorseColor} of a {@link org.spongepowered.api.content.entity.living.animal.horse.Horse}.
     */
    public static final Key<Value<HorseColor>> HORSE_COLOR = MinecraftKeys.key(ResourceKey.sponge("horse_color"), HorseColor.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.HorseStyle} of a {@link org.spongepowered.api.content.entity.living.animal.horse.Horse}.
     */
    public static final Key<Value<HorseStyle>> HORSE_STYLE = MinecraftKeys.key(ResourceKey.sponge("horse_style"), HorseStyle.class);

    /**
     * The interpolation delay of a {@link org.spongepowered.api.content.entity.display.DisplayEntity}
     */
    public static final Key<Value<Ticks>> INTERPOLATION_DELAY = MinecraftKeys.key(ResourceKey.sponge("interpolation_delay"), Ticks.class);

    /**
     * The interpolation duration of a {@link org.spongepowered.api.content.entity.display.DisplayEntity}
     */
    public static final Key<Value<Ticks>> INTERPOLATION_DURATION = MinecraftKeys.key(ResourceKey.sponge("interpolation_duration"), Ticks.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.monster.Blaze} is currently burning.
     *
     * <p>Unlike {@link Keys#FIRE_TICKS}, the burning effect will not damage
     * the burning entity.</p>
     */
    public static final Key<Value<Boolean>> IS_AFLAME = MinecraftKeys.key(ResourceKey.sponge("is_aflame"), Boolean.class);

    /**
     * Whether an entity is begging for food.
     * e.g. {@link org.spongepowered.api.content.entity.living.animal.Cat cats} or tamed {@link org.spongepowered.api.content.entity.living.animal.Wolf wolves}
     */
    public static final Key<Value<Boolean>> IS_BEGGING_FOR_FOOD = MinecraftKeys.key(ResourceKey.sponge("is_begging_for_food"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.monster.raider.illager.Pillager} is charging it's crossbow.
     */
    public static final Key<Value<Boolean>> IS_CHARGING_CROSSBOW = MinecraftKeys.key(ResourceKey.sponge("is_charging_crossbow"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.monster.spider.Spider} is currently climbing.
     */
    public static final Key<Value<Boolean>> IS_CLIMBING = MinecraftKeys.key(ResourceKey.sponge("is_climbing"), Boolean.class);

    /**
     * Whether an {@link org.spongepowered.api.content.entity.projectile.arrow.Arrow} will cause a critical hit.
     */
    public static final Key<Value<Boolean>> IS_CRITICAL_HIT = MinecraftKeys.key(ResourceKey.sponge("is_critical_hit"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Fox} is currently crouching.
     */
    public static final Key<Value<Boolean>> IS_CROUCHING = MinecraftKeys.key(ResourceKey.sponge("is_crouching"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Fox} is currently defending.
     */
    public static final Key<Value<Boolean>> IS_DEFENDING = MinecraftKeys.key(ResourceKey.sponge("is_defending"), Boolean.class);

    /**
     * Whether an entity is eating.
     * e.g. {@link org.spongepowered.api.content.entity.living.animal.Panda}
     */
    public static final Key<Value<Boolean>> IS_EATING = MinecraftKeys.key(ResourceKey.sponge("is_eating"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.weather.LightningBolt} is harmful to other {@link Entity entities}.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_EFFECT_ONLY = MinecraftKeys.key(ResourceKey.sponge("is_effect_only"), Boolean.class);

    /**
     * Whether a piston {@link BlockState} is currently extended or
     * {@link org.spongepowered.api.content.block.entity.Piston moving Piston} is extending.
     */
    public static final Key<Value<Boolean>> IS_EXTENDED = MinecraftKeys.key(ResourceKey.sponge("is_extended"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Fox} is currently faceplanted.
     */
    public static final Key<Value<Boolean>> IS_FACEPLANTED = MinecraftKeys.key(ResourceKey.sponge("is_faceplanted"), Boolean.class);

    /**
     * Whether an entity is frightened.
     *
     * <p>In vanilla, {@link org.spongepowered.api.content.entity.living.animal.Panda}s that have a {@link org.spongepowered.api.content.entity.living.animal.Panda#knownGene()}
     * of {@link org.spongepowered.api.content.data.type.PandaGenes#WORRIED} and are in a {@link ServerWorld world} whose {@link WeatherType} is currently a
     * {@link org.spongepowered.api.content.world.weather.WeatherTypes#THUNDER} are considered "frightened".</p>
     */
    public static final Key<Value<Boolean>> IS_FRIGHTENED = MinecraftKeys.key(ResourceKey.sponge("is_frightened"), Boolean.class);

    /**
     * Whether {@link org.spongepowered.api.content.entity.living.animal.Turtle} is proceeding to it's {@link Vector3i home position}.
     */
    public static final Key<Value<Boolean>> IS_GOING_HOME = MinecraftKeys.key(ResourceKey.sponge("is_going_home"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Cat} is hissing.
     */
    public static final Key<Value<Boolean>> IS_HISSING = MinecraftKeys.key(ResourceKey.sponge("is_hissing"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.monster.raider.Ravager} is immobilized.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_IMMOBILIZED = MinecraftKeys.key(ResourceKey.sponge("is_immobilized"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Fox} is currently interested in something.
     */
    public static final Key<Value<Boolean>> IS_INTERESTED = MinecraftKeys.key(ResourceKey.sponge("is_interested"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.vehicle.Boat} is currently in {@link org.spongepowered.api.content.block.BlockTypes#WATER}.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_IN_WATER = MinecraftKeys.key(ResourceKey.sponge("is_in_water"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.monster.raider.illager.Vindicator} is exhibiting "johnny" behavior.
     *
     * @see <a href="https://minecraft.wiki/w/Vindicator#Behavior">
     * The Minecraft Wiki for more information about "johnny" behavior</a>
     */
    public static final Key<Value<Boolean>> IS_JOHNNY = MinecraftKeys.key(ResourceKey.sponge("is_johnny"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Turtle} is currently digging to lay an egg.
     */
    public static final Key<Value<Boolean>> IS_LAYING_EGG = MinecraftKeys.key(ResourceKey.sponge("is_laying_egg"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Cat} is lying down.
     *
     * <p>In vanilla, a cat lies down near its owner when the owner goes to
     * sleep.</p>
     */
    public static final Key<Value<Boolean>> IS_LYING_DOWN = MinecraftKeys.key(ResourceKey.sponge("is_lying_down"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Panda} is lying on it's back.
     */
    public static final Key<Value<Boolean>> IS_LYING_ON_BACK = MinecraftKeys.key(ResourceKey.sponge("is_lying_on_back"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.vehicle.minecart.Minecart} is on it's rail
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_ON_RAIL = MinecraftKeys.key(ResourceKey.sponge("is_on_rail"), Boolean.class);

    /**
     * Whether players are prevented from placing
     * items from an equipment slot on an {@link org.spongepowered.api.content.entity.living.ArmorStand}
     */
    public static final Key<MapValue<EquipmentType, Boolean>> IS_PLACING_DISABLED = MinecraftKeys.mapKey(ResourceKey.sponge("is_placing_disabled"), EquipmentType.class, Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.golem.IronGolem} has been created by a {@link Player}.
     */
    public static final Key<Value<Boolean>> IS_PLAYER_CREATED = MinecraftKeys.key(ResourceKey.sponge("is_player_created"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Fox} is currently pouncing.
     */
    public static final Key<Value<Boolean>> IS_POUNCING = MinecraftKeys.key(ResourceKey.sponge("is_pouncing"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Cat} is purring.
     */
    public static final Key<Value<Boolean>> IS_PURRING = MinecraftKeys.key(ResourceKey.sponge("is_purring"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Cat} is relaxed.
     *
     * <p>In vanilla, a cat relaxes before lying down.</p>
     */
    public static final Key<Value<Boolean>> IS_RELAXED = MinecraftKeys.key(ResourceKey.sponge("is_relaxed"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.monster.raider.Ravager} is roaring.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_ROARING = MinecraftKeys.key(ResourceKey.sponge("is_roaring"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Panda} is rolling around.
     */
    public static final Key<Value<Boolean>> IS_ROLLING_AROUND = MinecraftKeys.key(ResourceKey.sponge("is_rolling_around"), Boolean.class);

    /**
     * Whether an {@link org.spongepowered.api.content.entity.living.monster.Enderman} is screaming.
     */
    public static final Key<Value<Boolean>> IS_SCREAMING = MinecraftKeys.key(ResourceKey.sponge("is_screaming"), Boolean.class);

    /**
     * Whether a {@link Sheep} is sheared.
     */
    public static final Key<Value<Boolean>> IS_SHEARED = MinecraftKeys.key(ResourceKey.sponge("is_sheared"), Boolean.class);

    /**
     * Whether an {@link org.spongepowered.api.content.entity.living.ArmorStand} is small.
     */
    public static final Key<Value<Boolean>> IS_SMALL = MinecraftKeys.key(ResourceKey.sponge("is_small"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Panda} is sneezing.
     */
    public static final Key<Value<Boolean>> IS_SNEEZING = MinecraftKeys.key(ResourceKey.sponge("is_sneezing"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.PolarBear} is currently standing.
     */
    public static final Key<Value<Boolean>> IS_STANDING = MinecraftKeys.key(ResourceKey.sponge("is_standing"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.monster.raider.Ravager} is stunned.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_STUNNED = MinecraftKeys.key(ResourceKey.sponge("is_stunned"), Boolean.class);

    /**
     * Whether players are prevented from taking
     * items from an equipment slot on an {@link org.spongepowered.api.content.entity.living.ArmorStand}
     */
    public static final Key<MapValue<EquipmentType, Boolean>> IS_TAKING_DISABLED = MinecraftKeys.mapKey(ResourceKey.sponge("is_taking_disabled"), EquipmentType.class, Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Turtle} is currently traveling.
     */
    public static final Key<Value<Boolean>> IS_TRAVELING = MinecraftKeys.key(ResourceKey.sponge("is_traveling"), Boolean.class);

    /**
     * Whether an {@link org.spongepowered.api.content.entity.living.animal.Ocelot} is currently trusting of {@link Player}s.
     */
    public static final Key<Value<Boolean>> IS_TRUSTING = MinecraftKeys.key(ResourceKey.sponge("is_trusting"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.living.animal.Panda} is unhappy.
     */
    public static final Key<Value<Boolean>> IS_UNHAPPY = MinecraftKeys.key(ResourceKey.sponge("is_unhappy"), Boolean.class);

    /**
     * The {@link org.spongepowered.api.content.entity.display.ItemDisplayType display type} of a {@link org.spongepowered.api.content.entity.display.ItemDisplay}.
     */
    public static final Key<Value<ItemDisplayType>> ITEM_DISPLAY_TYPE = MinecraftKeys.key(ResourceKey.sponge("item_display_type"), ItemDisplayType.class);

    /**
     * The custom knockback strength applied by an {@link org.spongepowered.api.content.entity.projectile.arrow.ArrowLike}.
     *
     * <p>For the knockback provided by hits with a weapon according to the
     * enchantment of the same name, see {@link Keys#APPLIED_ENCHANTMENTS}.</p>
     */
    public static final Key<Value<Double>> KNOCKBACK_STRENGTH = MinecraftKeys.key(ResourceKey.sponge("knockback_strength"), Double.class);

    /**
     * The known {@link org.spongepowered.api.content.data.type.PandaGene gene} of a {@link org.spongepowered.api.content.entity.living.animal.Panda}.
     */
    public static final Key<Value<PandaGene>> KNOWN_GENE = MinecraftKeys.key(ResourceKey.sponge("known_gene"), PandaGene.class);

    /**
     * The output yielded by the last command of a {@link org.spongepowered.api.content.block.entity.CommandBlock} or {@link org.spongepowered.api.content.entity.vehicle.minecart.CommandBlockMinecart}.
     */
    public static final Key<Value<Component>> LAST_COMMAND_OUTPUT = MinecraftKeys.key(ResourceKey.sponge("last_command_output"), Component.class);

    /**
     * The rotation of an {@link org.spongepowered.api.content.entity.living.ArmorStand}'s left arm.
     */
    public static final Key<Value<Vector3d>> LEFT_ARM_ROTATION = MinecraftKeys.key(ResourceKey.sponge("left_arm_rotation"), Vector3d.class);

    /**
     * The rotation of an {@link org.spongepowered.api.content.entity.living.ArmorStand}'s left leg.
     */
    public static final Key<Value<Vector3d>> LEFT_LEG_ROTATION = MinecraftKeys.key(ResourceKey.sponge("left_leg_rotation"), Vector3d.class);

    /**
     * The amount of ticks till a {@link org.spongepowered.api.content.entity.living.monster.Vex} starts
     * taking damage due to living too long.
     *
     * <p>When this value hits 0 or lower, the Vex will receive damage and
     * then the value will set back to 20 until the Vex dies.</p>
     *
     * <p>If the Vex was summoned by a player, this value will be {@link Ticks#infinite()}</p>
     */
    public static final Key<Value<Ticks>> LIFE_TICKS = MinecraftKeys.key(ResourceKey.sponge("life_ticks"), Ticks.class);

    /**
     * The maximum line width of a {@link org.spongepowered.api.content.entity.display.TextDisplay}.
     */
    public static final Key<Value<Integer>> LINE_WIDTH = MinecraftKeys.key(ResourceKey.sponge("line_width"), Integer.class);

    /**
     * A {@link org.spongepowered.api.content.entity.living.animal.horse.llama.Llama}'s {@link org.spongepowered.api.content.data.type.LlamaType}.
     */
    public static final Key<Value<LlamaType>> LLAMA_TYPE = MinecraftKeys.key(ResourceKey.sponge("llama_type"), LlamaType.class);

    /**
     * The {@link Matrix4d} of a {@link org.spongepowered.api.content.entity.display.DisplayEntity}
     */
    public static final Key<Value<Matrix4d>> MATRIX = MinecraftKeys.key(ResourceKey.sponge("matrix"), Matrix4d.class);

    /**
     * The matter state of a {@link BlockState}
     * Readonly
     */
    public static final Key<Value<MatterType>> MATTER_TYPE = MinecraftKeys.key(ResourceKey.sponge("matter_type"), MatterType.class);

    /**
     * The maximum amount of ticks a {@link org.spongepowered.api.content.block.entity.carrier.furnace.FurnaceBlockEntity}
     * can burn with the currently used fuel item.
     */
    public static final Key<Value<Ticks>> MAX_BURN_TIME = MinecraftKeys.key(ResourceKey.sponge("max_burn_time"), Ticks.class);

    /**
     * The total time the current {@link ItemStack} in a
     * {@link org.spongepowered.api.content.block.entity.carrier.furnace.FurnaceBlockEntity} has to be cooked.
     */
    public static final Key<Value<Ticks>> MAX_COOK_TIME = MinecraftKeys.key(ResourceKey.sponge("max_cook_time"), Ticks.class);

    /**
     * The maximum damage a {@link org.spongepowered.api.content.entity.FallingBlock} can deal.
     */
    public static final Key<Value<Double>> MAX_FALL_DAMAGE = MinecraftKeys.key(ResourceKey.sponge("max_fall_damage"), Double.class);

    /**
     * The max speed of a {@link org.spongepowered.api.content.entity.vehicle.Boat}. In vanilla, this is 0.4
     */
    public static final Key<Value<Double>> MAX_SPEED = MinecraftKeys.key(ResourceKey.sponge("max_speed"), Double.class);

    /**
     * The represented block's offset of a {@link org.spongepowered.api.content.entity.vehicle.minecart.MinecartLike}.
     */
    public static final Key<Value<Integer>> MINECART_BLOCK_OFFSET = MinecraftKeys.key(ResourceKey.sponge("minecart_block_offset"), Integer.class);

    /**
     * The type of a {@link org.spongepowered.api.content.entity.living.animal.cow.Mooshroom}.
     */
    public static final Key<Value<MooshroomType>> MOOSHROOM_TYPE = MinecraftKeys.key(ResourceKey.sponge("mooshroom_type"), MooshroomType.class);

    /**
     * The deceleration a {@link org.spongepowered.api.content.entity.vehicle.Boat} while it has {@link Keys#PASSENGERS}.
     */
    public static final Key<Value<Double>> OCCUPIED_DECELERATION = MinecraftKeys.key(ResourceKey.sponge("occupied_deceleration"), Double.class);

    /**
     * The text opacity of a {@link org.spongepowered.api.content.entity.display.TextDisplay}. 0 to 255
     */
    public static final Key<Value<Byte>> OPACITY = MinecraftKeys.key(ResourceKey.sponge("opacity"), Byte.class);

    /**
     * The {@link Orientation} of an {@link org.spongepowered.api.content.entity.hanging.ItemFrame}.
     */
    public static final Key<Value<Orientation>> ORIENTATION = MinecraftKeys.key(ResourceKey.sponge("orientation"), Orientation.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.ParrotType type} of a {@link org.spongepowered.api.content.entity.living.animal.Parrot}.
     */
    public static final Key<Value<ParrotType>> PARROT_TYPE = MinecraftKeys.key(ResourceKey.sponge("parrot_type"), ParrotType.class);

    /**
     * The particle type of an {@link org.spongepowered.api.content.entity.AreaEffectCloud}.
     *
     * <p>Only a few {@link ParticleOption}s will be usable for this
     * effect for specific {@link ParticleType}s and not every
     * {@link ParticleType} will be applicable.</p>
     */
    public static final Key<Value<ParticleEffect>> PARTICLE_EFFECT = MinecraftKeys.key(ResourceKey.sponge("particle_effect"), ParticleEffect.class);

    /**
     * The amount of ticks a {@link org.spongepowered.api.content.block.entity.carrier.furnace.FurnaceBlockEntity} has
     * been cooking the current item for.
     *
     * <p>Once this value reaches the {@link #MAX_COOK_TIME}, the
     * item will be finished cooking.</p>
     */
    public static final Key<Value<Ticks>> PASSED_COOK_TIME = MinecraftKeys.key(ResourceKey.sponge("passed_cook_time"), Ticks.class);

    /**
     * A {@link org.spongepowered.api.content.entity.living.aquatic.fish.school.TropicalFish}'s pattern color.
     */
    public static final Key<Value<DyeColor>> PATTERN_COLOR = MinecraftKeys.key(ResourceKey.sponge("pattern_color"), DyeColor.class);

    /**
     * The {@link PhantomPhase phase} of a {@link org.spongepowered.api.content.entity.living.monster.Phantom}.
     */
    public static final Key<Value<PhantomPhase>> PHANTOM_PHASE = MinecraftKeys.key(ResourceKey.sponge("phantom_phase"), PhantomPhase.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.PickupRule} of an {@link org.spongepowered.api.content.entity.projectile.arrow.ArrowLike}.
     */
    public static final Key<Value<PickupRule>> PICKUP_RULE = MinecraftKeys.key(ResourceKey.sponge("pickup_rule"), PickupRule.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.PigType} for a {@link org.spongepowered.api.content.entity.living.animal.Pig}, which can vary based on
     * {@link Biome}.
     *
     * @see <a href="https://minecraft.wiki/w/Java_Edition_25w02a#Mobs">Pig Variant Changes</a>
     */
    public static final Key<Value<PigType>> PIG_TYPE = MinecraftKeys.key(ResourceKey.sponge("pig_variant"), PigType.class);

    /**
     * The piston type of a piston {@link BlockState} TODO dataholder {@link org.spongepowered.api.content.block.entity.Piston}.
     */
    public static final Key<Value<PistonType>> PISTON_TYPE = MinecraftKeys.key(ResourceKey.sponge("piston_type"), PistonType.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.PortionType} of a {@link BlockState}.
     * e.g. {@link org.spongepowered.api.content.block.BlockTypes#OAK_DOOR}, {@link org.spongepowered.api.content.block.BlockTypes#ROSE_BUSH} or {@link org.spongepowered.api.content.block.BlockTypes#WHITE_BED}
     * For slabs use {@link #SLAB_PORTION} instead
     */
    public static final Key<Value<PortionType>> PORTION_TYPE = MinecraftKeys.key(ResourceKey.sponge("portion_type"), PortionType.class);

    /**
     * The {@link ItemType decoration} for a {@link org.spongepowered.api.content.block.entity.DecoratedPot}.
     *
     * @see <a href="https://minecraft.wiki/w/Pottery_Sherd">Pottery Sherd</a>
     */
    public static final Key<Value<ItemType>> POT_FRONT_DECORATION = MinecraftKeys.key(ResourceKey.sponge("pot_front_decoration"), ItemType.class);

    /**
     * The {@link ItemType decoration} for a {@link org.spongepowered.api.content.block.entity.DecoratedPot}.
     *
     * @see <a href="https://minecraft.wiki/w/Pottery_Sherd">Pottery Sherd</a>
     */
    public static final Key<Value<ItemType>> POT_LEFT_DECORATION = MinecraftKeys.key(ResourceKey.sponge("pot_left_decoration"), ItemType.class);

    /**
     * The {@link ItemType decoration} for a {@link org.spongepowered.api.content.block.entity.DecoratedPot}.
     *
     * @see <a href="https://minecraft.wiki/w/Pottery_Sherd">Pottery Sherd</a>
     */
    public static final Key<Value<ItemType>> POT_RIGHT_DECORATION = MinecraftKeys.key(ResourceKey.sponge("pot_right_decoration"), ItemType.class);

    /**
     * The {@link ItemType decoration} for a {@link org.spongepowered.api.content.block.entity.DecoratedPot}.
     *
     * @see <a href="https://minecraft.wiki/w/Pottery_Sherd">Pottery Sherd</a>
     */
    public static final Key<Value<ItemType>> POT_BACK_DECORATION = MinecraftKeys.key(ResourceKey.sponge("pot_back_decoration"), ItemType.class);

    /**
     * The potential max speed of a {@link org.spongepowered.api.content.entity.vehicle.minecart.Minecart}.
     */
    public static final Key<Value<Double>> POTENTIAL_MAX_SPEED = MinecraftKeys.key(ResourceKey.sponge("potential_max_speed"), Double.class);

    /**
     * A {@link org.spongepowered.api.content.block.entity.carrier.Beacon}'s primary effect.
     */
    public static final Key<Value<PotionEffectType>> PRIMARY_POTION_EFFECT_TYPE = MinecraftKeys.key(ResourceKey.sponge("primary_potion_effect_type"), PotionEffectType.class);

    /**
     * The {@link org.spongepowered.api.content.entity.living.trader.Villager} or {@link org.spongepowered.api.content.entity.living.monster.zombie.ZombieVillager}'s {@link org.spongepowered.api.content.data.type.ProfessionType}.
     */
    public static final Key<Value<ProfessionType>> PROFESSION_TYPE = MinecraftKeys.key(ResourceKey.sponge("profession_type"), ProfessionType.class);

    /**
     * The {@link org.spongepowered.api.content.entity.living.trader.Villager} or {@link org.spongepowered.api.content.entity.living.monster.zombie.ZombieVillager}'s {@link org.spongepowered.api.content.data.type.ProfessionType} level.
     */
    public static final Key<Value<Integer>> PROFESSION_LEVEL = MinecraftKeys.key(ResourceKey.sponge("profession_level"), Integer.class);

    /**
     * The {@link Entity} or {@link BlockState} push reaction when a {@link org.spongepowered.api.content.block.entity.Piston} pushes it.
     * Readonly
     */
    public static final Key<Value<PushReaction>> PUSH_REACTION = MinecraftKeys.key(ResourceKey.sponge("push_reaction"), PushReaction.class);

    /**
     * The type of a {@link org.spongepowered.api.content.entity.living.animal.Rabbit}.
     */
    public static final Key<Value<RabbitType>> RABBIT_TYPE = MinecraftKeys.key(ResourceKey.sponge("rabbit_type"), RabbitType.class);

    /**
     * The radius of an {@link org.spongepowered.api.content.entity.AreaEffectCloud}.
     */
    public static final Key<Value<Double>> RADIUS = MinecraftKeys.key(ResourceKey.sponge("radius"), Double.class);

    /**
     * The amount the radius of an
     * {@link org.spongepowered.api.content.entity.AreaEffectCloud} grows or shrinks each time it applies its
     * effect.
     */
    public static final Key<Value<Double>> RADIUS_ON_USE = MinecraftKeys.key(ResourceKey.sponge("radius_on_use"), Double.class);

    /**
     * The amount the radius of an
     * {@link org.spongepowered.api.content.entity.AreaEffectCloud} grows or shrinks per tick.
     */
    public static final Key<Value<Double>> RADIUS_PER_TICK = MinecraftKeys.key(ResourceKey.sponge("radius_per_tick"), Double.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.RailDirection} of a {@link BlockState}.
     */
    public static final Key<Value<RailDirection>> RAIL_DIRECTION = MinecraftKeys.key(ResourceKey.sponge("rail_direction"), RailDirection.class);

    /**
     * The delay (in ticks) after which an
     * {@link org.spongepowered.api.content.entity.AreaEffectCloud} will reapply its effect on a previously
     * affected {@link Entity}.
     */
    public static final Key<Value<Ticks>> REAPPLICATION_DELAY = MinecraftKeys.key(ResourceKey.sponge("reapplication_delay"), Ticks.class);

    /**
     * The remaining amount of ticks the current brewing
     * process of a {@link org.spongepowered.api.content.block.entity.carrier.BrewingStand} will take.
     *
     * <p>If nothing is being brewed, the remaining brew time will be 0.</p>
     */
    public static final Key<Value<Ticks>> REMAINING_BREW_TIME = MinecraftKeys.key(ResourceKey.sponge("remaining_brew_time"), Ticks.class);

    /**
     * The rotation of an {@link org.spongepowered.api.content.entity.living.ArmorStand}'s right arm.
     */
    public static final Key<Value<Vector3d>> RIGHT_ARM_ROTATION = MinecraftKeys.key(ResourceKey.sponge("right_arm_rotation"), Vector3d.class);

    /**
     * The rotation of an {@link org.spongepowered.api.content.entity.living.ArmorStand}'s right leg.
     */
    public static final Key<Value<Vector3d>> RIGHT_LEG_ROTATION = MinecraftKeys.key(ResourceKey.sponge("right_leg_rotation"), Vector3d.class);

    /**
     * The time a {@link org.spongepowered.api.content.entity.living.monster.raider.Ravager} is roaring.
     */
    public static final Key<Value<Ticks>> ROARING_TIME = MinecraftKeys.key(ResourceKey.sponge("roaring_time"), Ticks.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.SalmonSize} of a {@link org.spongepowered.api.content.entity.living.aquatic.fish.school.Salmon} entity.
     */
    public static final Key<Value<SalmonSize>> SALMON_SIZE = MinecraftKeys.key(ResourceKey.sponge("salmon_size"), SalmonSize.class);

    /**
     * The triggering state of a {@link org.spongepowered.api.content.block.BlockTypes#SCULK_SENSOR}.
     */
    public static final Key<Value<SculkSensorState>> SCULK_SENSOR_STATE = MinecraftKeys.key(ResourceKey.sponge("sculk_sensor_state"), SculkSensorState.class);

    /**
     * A {@link org.spongepowered.api.content.block.entity.carrier.Beacon}'s secondary effect.
     */
    public static final Key<Value<PotionEffectType>> SECONDARY_POTION_EFFECT_TYPE = MinecraftKeys.key(ResourceKey.sponge("secondary_potion_effect_type"), PotionEffectType.class);

    /**
     * A {@link org.spongepowered.api.content.entity.living.animal.Fox fox's} second trusted {@link UUID}, usually a {@link Player}.
     */
    public static final Key<Value<UUID>> SECOND_TRUSTED = MinecraftKeys.key(ResourceKey.sponge("second_trusted"), UUID.class);

    /**
     * Whether {@link org.spongepowered.api.content.entity.display.TextDisplay} are visible through blocks.
     */
    public static final Key<Value<Boolean>> SEE_THROUGH_BLOCKS = MinecraftKeys.key(ResourceKey.sponge("see_through_blocks"), Boolean.class);

    /**
     * The shadow radius of a {@link org.spongepowered.api.content.entity.display.DisplayEntity}
     */
    public static final Key<Value<Double>> SHADOW_RADIUS = MinecraftKeys.key(ResourceKey.sponge("shadow_radius"), Double.class);

    /**
     * The shadow strength duration of a {@link org.spongepowered.api.content.entity.display.DisplayEntity}
     */
    public static final Key<Value<Double>> SHADOW_STRENGTH = MinecraftKeys.key(ResourceKey.sponge("shadow_strength"), Double.class);

    /**
     * The amount of attack damage a shield-like {@link ItemStack} reduces for certain {@link DamageType}s
     */
    public static final Key<ListValue<ShieldDamageReduction<?>>> SHIELD_DAMAGE_REDUCTIONS = MinecraftKeys.listKey(ResourceKey.sponge("shield_damage_reductions"), new TypeToken<>() {});

    /**
     * Function for the amount of {@link Keys#ITEM_DURABILITY} damage a shield-like {@link ItemStack} takes when blocking an attack.
     */
    public static final Key<Value<ShieldItemDamageFunction<?>>> SHIELD_ITEM_DAMAGE_FUNCTION = MinecraftKeys.key(ResourceKey.sponge("shield_item_damage_function"), new TypeToken<>() {});

    /**
     * Whether a {@link org.spongepowered.api.content.entity.explosive.EndCrystal} should show its bottom bedrock platform.
     */
    public static final Key<Value<Boolean>> SHOW_BOTTOM = MinecraftKeys.key(ResourceKey.sponge("show_bottom"), Boolean.class);

    /**
     * The lines of a {@link org.spongepowered.api.content.block.entity.Sign.SignText}.
     * When using it on {@link org.spongepowered.api.content.block.entity.Sign} this refers to the {@link #SIGN_FRONT_TEXT} only.
     */
    public static final Key<ListValue<Component>> SIGN_LINES = MinecraftKeys.listKey(ResourceKey.sponge("sign_lines"), Component.class);

    public static final Key<Value<Sign.SignText>> SIGN_BACK_TEXT = MinecraftKeys.key(ResourceKey.sponge("sign_back_text"), Sign.SignText.class);
    public static final Key<Value<Sign.SignText>> SIGN_FRONT_TEXT = MinecraftKeys.key(ResourceKey.sponge("sign_front_text"), Sign.SignText.class);

    public static final Key<Value<Boolean>> SIGN_WAXED = MinecraftKeys.key(ResourceKey.sponge("sign_waxed"), Boolean.class);

    /**
     * The size of a {@link org.spongepowered.api.content.entity.living.slime.Slime}.
     * or
     * The size of a {@link org.spongepowered.api.content.entity.living.monster.Phantom}. In vanilla, this ranges between 0 and 64.
     */
    public static final Key<Value<Integer>> SIZE = MinecraftKeys.key(ResourceKey.sponge("size"), Integer.class);

    /**
     * The "moisture" state of a {@link org.spongepowered.api.content.entity.living.aquatic.Dolphin}.
     *
     * <p>
     *     Vanilla sets the dolphin's skin moisture to 2400 so long as the entity
     *     is in water, being rained on, or in a bubble column. If not, the dolphin
     *     will loose 1 moisture per tick. Once this value is 0 or below, the dolphin
     *     will be damaged via {@link DamageSources#DRYOUT} with a value of 1 per tick
     *     until death.
     * </p>
     */
    public static final Key<Value<Integer>> SKIN_MOISTURE = MinecraftKeys.key(ResourceKey.sponge("skin_moisture"), Integer.class);

    /**
     * The skylight value at a {@link ServerLocation}.
     * For the blocklight see {@link #BLOCK_LIGHT}.
     * Readonly
     * <p>
     * Or the skylight override for a {@link org.spongepowered.api.content.entity.display.DisplayEntity}.
     * </p>
     */
    public static final Key<Value<Integer>> SKY_LIGHT = MinecraftKeys.key(ResourceKey.sponge("sky_light"), Integer.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.SlabPortion} of a {@link BlockState}.
     */
    public static final Key<Value<SlabPortion>> SLAB_PORTION = MinecraftKeys.key(ResourceKey.sponge("slab_portion"), SlabPortion.class);

    /**
     * Whether a {@link org.spongepowered.api.content.entity.vehicle.minecart.Minecart} slows down when it has no {@link Keys#PASSENGERS}.
     */
    public static final Key<Value<Boolean>> SLOWS_UNOCCUPIED = MinecraftKeys.key(ResourceKey.sponge("slows_unoccupied"), Boolean.class);

    /**
     * The time a {@link org.spongepowered.api.content.entity.living.animal.Panda} has been sneezing (in ticks)
     */
    public static final Key<Value<Ticks>> SNEEZING_TIME = MinecraftKeys.key(ResourceKey.sponge("sneezing_time"), Ticks.class);

    /**
     * The {@link org.spongepowered.api.content.data.type.StairShape} of a {@link BlockState}.
     */
    public static final Key<Value<StairShape>> STAIR_SHAPE = MinecraftKeys.key(ResourceKey.sponge("stair_shape"), StairShape.class);

    /**
     * A {@link org.spongepowered.api.content.entity.living.animal.horse.llama.Llama}s carrying strength. The higher the strength,
     * the more items it can carry (effectively the size of inventory).
     */
    public static final Key<Value<Integer>> STRENGTH = MinecraftKeys.key(ResourceKey.sponge("strength"), Integer.class);

    /**
     * The author of a structure from a {@link org.spongepowered.api.content.block.entity.StructureBlock}.
     */
    public static final Key<Value<String>> STRUCTURE_AUTHOR = MinecraftKeys.key(ResourceKey.sponge("structure_author"), String.class);

    /**
     * Whether a {@link org.spongepowered.api.content.block.entity.StructureBlock} should
     * ignore entities when saving a structure.
     */
    public static final Key<Value<Boolean>> STRUCTURE_IGNORE_ENTITIES = MinecraftKeys.key(ResourceKey.sponge("structure_ignore_entities"), Boolean.class);

    /**
     * The integrity of a {@link org.spongepowered.api.content.block.entity.StructureBlock}.
     */
    public static final Key<Value<Double>> STRUCTURE_INTEGRITY = MinecraftKeys.key(ResourceKey.sponge("structure_integrity"), Double.class);

    /**
     * The mode of a {@link org.spongepowered.api.content.block.entity.StructureBlock}.
     */
    public static final Key<Value<StructureMode>> STRUCTURE_MODE = MinecraftKeys.key(ResourceKey.sponge("structure_mode"), StructureMode.class);

    /**
     * The position of a {@link org.spongepowered.api.content.block.entity.StructureBlock}.
     */
    public static final Key<Value<Vector3i>> STRUCTURE_POSITION = MinecraftKeys.key(ResourceKey.sponge("structure_position"), Vector3i.class);

    /**
     * Whether a {@link org.spongepowered.api.content.block.entity.StructureBlock} is powered.
     */
    public static final Key<Value<Boolean>> STRUCTURE_POWERED = MinecraftKeys.key(ResourceKey.sponge("structure_powered"), Boolean.class);

    /**
     * The seed of a {@link org.spongepowered.api.content.block.entity.StructureBlock}
     */
    public static final Key<Value<Long>> STRUCTURE_SEED = MinecraftKeys.key(ResourceKey.sponge("structure_seed"), Long.class);

    /**
     * Whether a
     * {@link org.spongepowered.api.content.block.entity.StructureBlock} should make all {@link org.spongepowered.api.content.block.BlockTypes#AIR},
     * {@link org.spongepowered.api.content.block.BlockTypes#CAVE_AIR}, {@link org.spongepowered.api.content.block.BlockTypes#STRUCTURE_VOID} visible.
     */
    public static final Key<Value<Boolean>> STRUCTURE_SHOW_AIR = MinecraftKeys.key(ResourceKey.sponge("structure_show_air"), Boolean.class);

    /**
     * Whether a {@link org.spongepowered.api.content.block.entity.StructureBlock} shows the bounding box.
     */
    public static final Key<Value<Boolean>> STRUCTURE_SHOW_BOUNDING_BOX = MinecraftKeys.key(ResourceKey.sponge("structure_show_bounding_box"), Boolean.class);

    /**
     * The size of a {@link org.spongepowered.api.content.block.entity.StructureBlock}s structure.
     */
    public static final Key<Value<Vector3i>> STRUCTURE_SIZE = MinecraftKeys.key(ResourceKey.sponge("structure_size"), Vector3i.class);

    /**
     * The time (in ticks) a {@link org.spongepowered.api.content.entity.living.monster.raider.Ravager} is stunned.
     */
    public static final Key<Value<Ticks>> STUNNED_TIME = MinecraftKeys.key(ResourceKey.sponge("stunned_time"), Ticks.class);

    /**
     * The amount of successful executions of a command
     * stored in a {@link org.spongepowered.api.content.block.entity.CommandBlock} or {@link org.spongepowered.api.content.entity.vehicle.minecart.CommandBlockMinecart}.
     */
    public static final Key<Value<Integer>> SUCCESS_COUNT = MinecraftKeys.key(ResourceKey.sponge("success_count"), Integer.class);

    /**
     * A target location.
     * e.g. An {@link org.spongepowered.api.content.entity.projectile.EyeOfEnder} target or a {@link Player}'s compass.
     */
    public static final Key<Value<Vector3d>> TARGET_LOCATION = MinecraftKeys.key(ResourceKey.sponge("target_location"), Vector3d.class);

    /**
     * The teleport duration of a {@link org.spongepowered.api.content.entity.display.DisplayEntity}
     */
    public static final Key<Value<Ticks>> TELEPORT_DURATION = MinecraftKeys.key(ResourceKey.sponge("teleport_duration"), Ticks.class);

    /**
     * The {@link TextAlignment} of a {@link org.spongepowered.api.content.entity.display.TextDisplay}.
     */
    public static final Key<Value<TextAlignment>> TEXT_ALIGNMENT = MinecraftKeys.key(ResourceKey.sponge("text_alignment"), TextAlignment.class);

    /**
     * The background {@link Color} of a {@link org.spongepowered.api.content.entity.display.TextDisplay}.
     */
    public static final Key<Value<Color>> TEXT_BACKGROUND_COLOR = MinecraftKeys.key(ResourceKey.sponge("text_background_color"), Color.class);

    /**
     * The tilt of a {@link org.spongepowered.api.content.block.BlockTypes#BIG_DRIPLEAF} block, as triggered by
     * player motion.
     */
    public static final Key<Value<Tilt>> TILT = MinecraftKeys.key(ResourceKey.sponge("tilt"), Tilt.class);

    /**
     * The {@link ToolRule rules} of an {@link ItemStack} tool.
     * See {@link Keys#CAN_HARVEST} for a list of {@link BlockType block types}.
     */
    public static final Key<ListValue<ToolRule>> TOOL_RULES = MinecraftKeys.listKey(ResourceKey.sponge("tool_rules"), ToolRule.class);

    /**
     * The {@link ItemTier} of an {@link ItemStack} tool.
     * Readonly
     */
    public static final Key<Value<ItemTier>> TOOL_TYPE = MinecraftKeys.key(ResourceKey.sponge("tool_type"), ItemTier.class);

    /**
     * Whether a {@link org.spongepowered.api.content.block.entity.CommandBlock} does track its output.
     *
     * <p>If this is set, the output of the most recent execution can be
     * retrieved using {@link #LAST_COMMAND_OUTPUT}.</p>
     */
    public static final Key<Value<Boolean>> TRACKS_OUTPUT = MinecraftKeys.key(ResourceKey.sponge("tracks_output"), Boolean.class);

    /**
     * The {@link Transform} of a {@link org.spongepowered.api.content.entity.display.DisplayEntity}
     */
    public static final Key<Value<Transform>> TRANSFORM = MinecraftKeys.key(ResourceKey.sponge("transform"), Transform.class);

    /**
     * A {@link org.spongepowered.api.content.entity.living.aquatic.fish.school.TropicalFish}'s shape.
     */
    public static final Key<Value<TropicalFishShape>> TROPICAL_FISH_SHAPE = MinecraftKeys.key(ResourceKey.sponge("tropical_fish_shape"), TropicalFishShape.class);

    /**
     * The time a {@link org.spongepowered.api.content.entity.living.animal.Panda} has been unhappy (in ticks)
     */
    public static final Key<Value<Ticks>> UNHAPPY_TIME = MinecraftKeys.key(ResourceKey.sponge("unhappy_time"), Ticks.class);

    /**
     * The deceleration a {@link org.spongepowered.api.content.entity.vehicle.Boat} while it does not have {@link Keys#PASSENGERS}.
     */
    public static final Key<Value<Double>> UNOCCUPIED_DECELERATION = MinecraftKeys.key(ResourceKey.sponge("unoccupied_deceleration"), Double.class);

    /**
     * The view range of a {@link org.spongepowered.api.content.entity.display.DisplayEntity}
     */
    public static final Key<Value<Double>> VIEW_RANGE = MinecraftKeys.key(ResourceKey.sponge("view_range"), Double.class);

    /**
     * The type of a {@link org.spongepowered.api.content.entity.living.trader.Villager} or {@link org.spongepowered.api.content.entity.living.monster.zombie.ZombieVillager}.
     */
    public static final Key<Value<VillagerType>> VILLAGER_TYPE = MinecraftKeys.key(ResourceKey.sponge("villager_type"), VillagerType.class);

    /**
     * The duration in ticks after which an
     * {@link org.spongepowered.api.content.entity.AreaEffectCloud} will begin to apply its effect to entities.
     */
    public static final Key<Value<Ticks>> WAIT_TIME = MinecraftKeys.key(ResourceKey.sponge("wait_time"), Ticks.class);

    /**
     * The connection state of a wall in all four cardinal directions (north, west, east, and south).
     * <p>See {@link BlockStateKeys#NORTH_WALL}, {@link BlockStateKeys#EAST_WALL},
     * {@link BlockStateKeys#SOUTH_WALL} or {@link BlockStateKeys#WEST_WALL} for the individual connections.
     * </p>
     */
    public static final Key<MapValue<Direction, WallConnectionState>> WALL_CONNECTION_STATES = MinecraftKeys.mapKey(ResourceKey.sponge("wall_connection_states"), Direction.class, WallConnectionState.class);

    /**
     * The state of whether a {@link BlockState} that is a copper block is waxed, or if a {@link org.spongepowered.api.content.entity.living.golem.CopperGolem}
     * is waxed.
     */
    public static final Key<Value<Boolean>> WAXED = MinecraftKeys.key(ResourceKey.sponge("waxed"), Boolean.class);

    /**
     * Whether a thrown {@link org.spongepowered.api.content.entity.projectile.EyeOfEnder} will shatter.
     */
    public static final Key<Value<Boolean>> WILL_SHATTER = MinecraftKeys.key(ResourceKey.sponge("will_shatter"), Boolean.class);

    /**
     * The {@link WireAttachmentType}s of a {@link org.spongepowered.api.content.block.BlockTypes#REDSTONE_WIRE} {@link BlockState} for its neighboring blocks.
     */
    public static final Key<MapValue<Direction, WireAttachmentType>> WIRE_ATTACHMENTS = MinecraftKeys.mapKey(ResourceKey.sponge("wire_attachments"), Direction.class, WireAttachmentType.class);

    /**
     * The {@link WireAttachmentType} of a {@link org.spongepowered.api.content.block.BlockTypes#REDSTONE_WIRE} {@link BlockState}
     * for its neighboring block to the {@link Direction#EAST}.
     */
    public static final Key<Value<WireAttachmentType>> WIRE_ATTACHMENT_EAST = MinecraftKeys.key(ResourceKey.sponge("wire_attachment_east"), WireAttachmentType.class);

    /**
     * The {@link WireAttachmentType} of a {@link org.spongepowered.api.content.block.BlockTypes#REDSTONE_WIRE} {@link BlockState}
     * for its neighboring block to the {@link Direction#NORTH}.
     */
    public static final Key<Value<WireAttachmentType>> WIRE_ATTACHMENT_NORTH = MinecraftKeys.key(ResourceKey.sponge("wire_attachment_north"), WireAttachmentType.class);

    /**
     * The {@link WireAttachmentType} of a {@link org.spongepowered.api.content.block.BlockTypes#REDSTONE_WIRE} {@link BlockState}
     * for its neighboring block to the {@link Direction#SOUTH}.
     */
    public static final Key<Value<WireAttachmentType>> WIRE_ATTACHMENT_SOUTH = MinecraftKeys.key(ResourceKey.sponge("wire_attachment_south"), WireAttachmentType.class);

    /**
     * The {@link WireAttachmentType} of a {@link org.spongepowered.api.content.block.BlockTypes#REDSTONE_WIRE} {@link BlockState}
     * for its neighboring block to the {@link Direction#WEST}.
     */
    public static final Key<Value<WireAttachmentType>> WIRE_ATTACHMENT_WEST = MinecraftKeys.key(ResourceKey.sponge("wire_attachment_west"), WireAttachmentType.class);

    /**
     * The entities targeted by the three {@link org.spongepowered.api.content.entity.living.monster.boss.Wither} heads. In vanilla the wither only targets {@link Living}. {@code null} for no target entity.
     */
    public static final Key<ListValue<Entity>> WITHER_TARGETS = MinecraftKeys.listKey(ResourceKey.sponge("wither_targets"), Entity.class);

    /**
     * The {@link WolfVariant} of a {@link org.spongepowered.api.content.entity.living.animal.Wolf}.
     */
    public static final Key<Value<WolfVariant>> WOLF_VARIANT = MinecraftKeys.key(ResourceKey.sponge("wolf_variant"), WolfVariant.class);

    /**
     * The {@link WolfSoundVariant} of a {@link org.spongepowered.api.content.entity.living.animal.Wolf}.
     *
     * @see <a href="https://minecraft.wiki/w/Wolf#Sound_variants_2">Wolves wiki</a>
     */
    public static final Key<Value<WolfSoundVariant>> WOLF_SOUND_VARIANT = MinecraftKeys.key(ResourceKey.sponge("wolf_sound_variant"), WolfSoundVariant.class);

    /**
     * The {@link Sheep} who is being targeted by the {@link org.spongepowered.api.content.data.type.SpellTypes#WOLOLO}
     * spell being casted by an {@link org.spongepowered.api.content.entity.living.monster.raider.illager.spellcaster.Evoker}
     */
    public static final Key<Value<Sheep>> WOLOLO_TARGET = MinecraftKeys.key(ResourceKey.sponge("wololo_target"), Sheep.class);

    private static <T> Key<Value<T>> key(final ResourceKey resourceKey, final TypeToken<T> token) {
        return Key.builder().key(resourceKey).elementType(token).build();
    }

    private static <T> Key<Value<T>> key(final ResourceKey resourceKey, final Class<T> type) {
        return Key.builder().key(resourceKey).elementType(type).build();
    }

    private static <T> Key<ListValue<T>> listKey(final ResourceKey resourceKey, final Class<T> elementType) {
        return Key.builder().key(resourceKey).listElementType(elementType).build();
    }

    private static <T> Key<ListValue<T>> listKey(final ResourceKey resourceKey, final TypeToken<T> elementType) {
        return Key.builder().key(resourceKey).listElementType(elementType).build();
    }

    private static <T> Key<SetValue<T>> setKey(final ResourceKey resourceKey, final Class<T> elementType) {
        return Key.builder().key(resourceKey).setElementType(elementType).build();
    }

    private static <T> Key<SetValue<T>> setKey(final ResourceKey resourceKey, final TypeToken<T> elementType) {
        return Key.builder().key(resourceKey).setElementType(elementType).build();
    }

    private static <K, V> Key<MapValue<K, V>> mapKey(final ResourceKey resourceKey, final Class<K> keyType, final Class<V> valueType) {
        return Key.builder().key(resourceKey).mapElementType(keyType, valueType).build();
    }

    private static <K, V> Key<MapValue<K, V>> mapKey(final ResourceKey resourceKey, final TypeToken<K> keyType, final TypeToken<V> valueType) {
        return Key.builder().key(resourceKey).mapElementType(keyType, valueType).build();
    }

    private static <T> Key<WeightedCollectionValue<T>> weightedKey(final ResourceKey resourceKey, final Class<T> elementType) {
        return Key.builder().key(resourceKey).weightedCollectionElementType(elementType).build();
    }

    private static <T> Key<WeightedCollectionValue<T>> weightedKey(final ResourceKey resourceKey, final TypeToken<T> elementType) {
        return Key.builder().key(resourceKey).weightedCollectionElementType(elementType).build();
    }

    private MinecraftKeys() {
    }
}
