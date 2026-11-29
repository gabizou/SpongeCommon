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
package org.spongepowered.api.data;

import io.leangen.geantyref.TypeToken;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.block.BlockState;
import org.spongepowered.api.block.BlockType;
import org.spongepowered.api.block.entity.BlockEntity;
import org.spongepowered.api.block.entity.carrier.CarrierBlockEntity;
import org.spongepowered.api.data.type.BodyPart;
import org.spongepowered.api.data.type.BodyParts;
import org.spongepowered.api.data.type.HandPreference;
import org.spongepowered.api.data.type.InstrumentType;
import org.spongepowered.api.data.type.NotePitch;
import org.spongepowered.api.data.type.SkinPart;
import org.spongepowered.api.data.value.ListValue;
import org.spongepowered.api.data.value.MapValue;
import org.spongepowered.api.data.value.SetValue;
import org.spongepowered.api.data.value.Value;
import org.spongepowered.api.data.value.WeightedCollectionValue;
import org.spongepowered.api.effect.VanishState;
import org.spongepowered.api.effect.potion.PotionEffect;
import org.spongepowered.api.effect.sound.SoundType;
import org.spongepowered.api.effect.sound.music.MusicDisc;
import org.spongepowered.api.entity.Ageable;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.entity.EntityArchetype;
import org.spongepowered.api.entity.EntityCategory;
import org.spongepowered.api.entity.EntityType;
import org.spongepowered.api.entity.ai.goal.GoalExecutorTypes;
import org.spongepowered.api.entity.attribute.ItemAttribute;
import org.spongepowered.api.entity.explosive.Explosive;
import org.spongepowered.api.entity.explosive.fused.FusedExplosive;
import org.spongepowered.api.entity.living.Agent;
import org.spongepowered.api.entity.living.Humanoid;
import org.spongepowered.api.entity.living.Living;
import org.spongepowered.api.entity.living.animal.Animal;
import org.spongepowered.api.entity.living.monster.raider.Raider;
import org.spongepowered.api.entity.living.player.CooldownTracker;
import org.spongepowered.api.entity.living.player.Player;
import org.spongepowered.api.entity.living.player.User;
import org.spongepowered.api.entity.living.player.chat.ChatVisibility;
import org.spongepowered.api.entity.living.player.gamemode.GameMode;
import org.spongepowered.api.entity.living.player.server.ServerPlayer;
import org.spongepowered.api.entity.projectile.Projectile;
import org.spongepowered.api.event.cause.entity.damage.DamageType;
import org.spongepowered.api.fluid.FluidStackSnapshot;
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
import org.spongepowered.math.vector.Vector2i;
import org.spongepowered.math.vector.Vector3d;
import org.spongepowered.math.vector.Vector3i;
import org.spongepowered.plugin.PluginContainer;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * An enumeration of known {@link Key}s used throughout the API.
 */
@SuppressWarnings({"unused", "WeakerAccess"})
public final class Keys {

    // @formatter:off

    // SORTFIELDS:ON

    /**
     * The {@code PotionEffectTypes#ABSORPTION} amount of a {@link Living} entity.
     */
    public static final Key<Value<Double>> ABSORPTION = Keys.key(ResourceKey.sponge("absorption"), Double.class);

    /**
     * The acceleration of a {@code AcceleratingProjectile}.
     */
    public static final Key<Value<Double>> ACCELERATION = Keys.key(ResourceKey.sponge("acceleration"), Double.class);

    /**
     * The item a {@link Living} entity is currently using.
     * For example a player eating a food or blocking with a shield.
     *
     * <p>If there is no item, the snapshot will be empty. You can check this
     * with {@link ItemStackSnapshot#isEmpty()}.</p>
     */
    public static final Key<Value<ItemStackSnapshot>> ACTIVE_ITEM = Keys.key(ResourceKey.sponge("active_item"), ItemStackSnapshot.class);

    /**
     * Whether a {@link Player}s affects spawning.
     *
     * <p>A {@link Player} who does not affect spawning will be treated as a
     * spectator in regards to spawning. A {@code MobSpawner} will not be
     * activated by his presence and mobs around him may naturally despawn
     * if there is no other Player around who affects spawning.</p>
     */
    public static final Key<Value<Boolean>> AFFECTS_SPAWNING = Keys.key(ResourceKey.sponge("affects_spawning"), Boolean.class);

    /**
     * The age (in ticks) of an entity.
     * e.g. The age of an {@code AreaEffectCloud}.
     * <p>Note that in vanilla this value is not persisted for most entities.</p>
     */
    public static final Key<Value<Integer>> AGE = Keys.key(ResourceKey.sponge("age"), Integer.class);

    /**
     * The additional ambient sound settings in a {@link Biome}
     * Readonly
     */
    public static final Key<Value<SoundConfig.Additional>> AMBIENT_ADDITIONAL_SOUND = Keys.key(ResourceKey.sponge("ambient_additional_sound"), SoundConfig.Additional.class);

    /**
     * The ambient lightning of a {@link WorldType}.
     * <p>Affects ambient light effects in a {@link ServerWorld} of that type.</p>
     * <p>In Vanilla, the value will be between {@code 0.0} and {@code 1.0}</p>
     * Readonly
     */
    public static final Key<Value<Float>> AMBIENT_LIGHTING = Keys.key(ResourceKey.sponge("ambient_lighting"), Float.class);

    /**
     * The ambient mood settings in a {@link Biome}
     * Readonly
     */
    public static final Key<Value<SoundConfig.Mood>> AMBIENT_MOOD = Keys.key(ResourceKey.sponge("ambient_mood"), SoundConfig.Mood.class);

    /**
     * The ambient particle settings in a {@link Biome}
     * Readonly
     */
    public static final Key<Value<ParticleConfig>> AMBIENT_PARTICLE = Keys.key(ResourceKey.sponge("ambient_particle"), ParticleConfig.class);

    /**
     * The set of {@link EntityType} allowed to equip an {@link ItemStack}.
     */
    public static final Key<SetValue<EntityType<?>>> ALLOWED_ENTITIES = Keys.setKey(ResourceKey.sponge("allowed_entities"), new TypeToken<>() {});

    /**
     * The ambient sound in a {@link Biome}
     * Readonly
     */
    public static final Key<Value<SoundType>> AMBIENT_SOUND = Keys.key(ResourceKey.sponge("ambient_sound"), SoundType.class);

    /**
     * The anger level of a {@code Angerable}.
     *
     * <p>Unlike {@link Keys#IS_ANGRY}, the aggressiveness represented by this key may
     * fade over time and the entity will become peaceful again once its anger
     * reaches its minimum.</p>
     */
    public static final Key<Value<Long>> ANGER_LEVEL = Keys.key(ResourceKey.sponge("anger_level"), Long.class);

    /**
     * The set of {@link PotionEffect}s applied on use of an {@link ItemStack}.
     */
    public static final Key<WeightedCollectionValue<PotionEffect>> APPLICABLE_POTION_EFFECTS = Keys.weightedKey(ResourceKey.sponge("applicable_potion_effects"), PotionEffect.class);

    /**
     * The enchantments applied to an {@link ItemStack}.
     *
     * <p>This data is usually applicable to all types of armor, weapons and
     * tools. Enchantments that are only stored on an item stack in order to
     * be transferred to another item (like on
     * {@code ItemTypes#ENCHANTED_BOOK}s) use the {@link #STORED_ENCHANTMENTS}
     * key instead.)</p>
     */
    public static final Key<ListValue<Enchantment>> APPLIED_ENCHANTMENTS = Keys.listKey(ResourceKey.sponge("applied_enchantments"), Enchantment.class);

    /**
     * The attack damage of the auto spin attack a {@link Living} is doing.
     * @see #IS_AUTO_SPIN_ATTACK
     */
    public static final Key<Value<Double>> AUTO_SPIN_ATTACK_DAMAGE = Keys.key(ResourceKey.sponge("auto_spin_attack_damage"), Double.class);

    /**
     * Remaining ticks of the auto spin attack a {@link Living} is doing.
     * @see #IS_AUTO_SPIN_ATTACK
     */
    public static final Key<Value<Ticks>> AUTO_SPIN_ATTACK_TICKS = Keys.key(ResourceKey.sponge("auto_spin_attack_ticks"), Ticks.class);

    /**
     * The ItemStack of the auto spin attack a {@link Living} is doing.
     * @see #IS_AUTO_SPIN_ATTACK
     */
    public static final Key<Value<ItemStackSnapshot>> AUTO_SPIN_ATTACK_WEAPON = Keys.key(ResourceKey.sponge("auto_spin_attack_weapon"), ItemStackSnapshot.class);

    /**
     * The author of a {@code ItemTypes#WRITTEN_BOOK} {@link ItemStack}.
     */
    public static final Key<Value<Component>> AUTHOR = Keys.key(ResourceKey.sponge("author"), Component.class);

    /**
     * The {@link Axis} direction of a {@link BlockState}.
     */
    public static final Key<Value<Axis>> AXIS = Keys.key(ResourceKey.sponge("axis"), Axis.class);

    /**
     * The ticks until a {@link Ageable} turns into an adult.
     */
    public static final Key<Value<Ticks>> BABY_TICKS = Keys.key(ResourceKey.sponge("baby_ticks"), Ticks.class);

    /**
     * The background music settings in a {@link Biome}
     * Readonly
     */
    public static final Key<Value<SoundConfig.BackgroundMusic>> BACKGROUND_MUSIC = Keys.key(ResourceKey.sponge("background_music"), SoundConfig.BackgroundMusic.class);

    /**
     * The width of the physical form of an {@link Entity}.
     *
     * <p>Together with {@link #HEIGHT} and {@link #SCALE} this defines
     * the size of an {@link Entity}.</p>
     * Readonly
     */
    public static final Key<Value<Double>> BASE_SIZE = Keys.key(ResourceKey.sponge("base_size"), Double.class);

    /**
     * The base vehicle a passenger is riding at the moment.
     * This may be different from {@link Keys#VEHICLE} as the
     * vehicle an {@link Entity} is riding may itself be the passenger of
     * another vehicle.
     * Readonly
     */
    public static final Key<Value<Entity>> BASE_VEHICLE = Keys.key(ResourceKey.sponge("base_vehicle"), Entity.class);

    /**
     * Whether a {@link WorldType} allows using beds.
     * <p>When bed usage is not allowed beds will instead explode in a {@link ServerWorld world} of that type.</p>
     * <p>Also see {@link #RESPAWN_ANCHOR_USABLE}</p>
     * Readonly
     */
    public static final Key<Value<Boolean>> BEDS_USABLE = Keys.key(ResourceKey.sponge("beds_usable"), Boolean.class);

    /**
     * The default temperature of a {@link Biome} or the biome at a specific {@link ServerLocation}.
     * For the exact block temperature see {@link #BLOCK_TEMPERATURE}.
     * Readonly
     */
    public static final Key<Value<Double>> BIOME_TEMPERATURE = Keys.key(ResourceKey.sponge("biome_temperature"), Double.class);

    /**
     * The blast resistance of a {@link BlockState}.
     * Readonly
     */
    public static final Key<Value<Double>> BLAST_RESISTANCE = Keys.key(ResourceKey.sponge("blast_resistance"), Double.class);

    /**
     * The temperature at a specific {@link ServerLocation}.
     * For the default biome temperature see {@link #BIOME_TEMPERATURE}.
     * Readonly
     */
    public static final Key<Value<Double>> BLOCK_TEMPERATURE = Keys.key(ResourceKey.sponge("block_temperature"), Double.class);

    /**
     * The rotation of specific body parts of a {@code ArmorStand} or {@link Living}.
     *
     * <p>This value provides a mapping, effectively combining the data
     * referenced by {@link #HEAD_ROTATION}, {@link #CHEST_ROTATION},
     * {@code MinecraftKeys#RIGHT_ARM_ROTATION}, {@code MinecraftKeys#LEFT_ARM_ROTATION},
     * {@code MinecraftKeys#RIGHT_LEG_ROTATION}, and {@code MinecraftKeys#LEFT_LEG_ROTATION}.</p>
     */
    public static final Key<MapValue<BodyPart, Vector3d>> BODY_ROTATIONS = Keys.mapKey(ResourceKey.sponge("body_rotations"), BodyPart.class, Vector3d.class);

    /**
     * The {@link BossBar} displayed to the client by a {@code Boss}.
     * TODO Readonly but mutable?
     */
    public static final Key<Value<BossBar>> BOSS_BAR = Keys.key(ResourceKey.sponge("boss_bar"), BossBar.class);

    /**
     * The width of the interactable form of an {@link Entity}.
     *
     * <p>Together with {@link #BOUNDING_BOX_HEIGHT} this defines
     * the size of the {@link Entity}'s bounding box.</p>
     * Readonly(Entity.class) expect Interaction
     */
    public static final Key<Value<Double>> BOUNDING_BOX_BASE_SIZE = Keys.key(ResourceKey.sponge("bounding_box_base_size"), Double.class);

    /**
     * The height of the interactable form of an {@link Entity}.
     *
     * <p>Together with {@link #BOUNDING_BOX_BASE_SIZE} this defines
     * the size of the {@link Entity}'s bounding box.</p>
     * Readonly(Entity.class) expect Interaction
     */
    public static final Key<Value<Double>> BOUNDING_BOX_HEIGHT = Keys.key(ResourceKey.sponge("bounding_box_height"), Double.class);

    /**
     * The {@link BlockType}s able to be broken by an {@link ItemStack}.
     */
    public static final Key<SetValue<BlockType>> BREAKABLE_BLOCK_TYPES = Keys.setKey(ResourceKey.sponge("breakable_block_types"), BlockType.class);

    /**
     * The current breeder of an {@link Animal}, usually a {@link Player}s UUID.
     */
    public static final Key<Value<UUID>> BREEDER = Keys.key(ResourceKey.sponge("breeder"), UUID.class);

    /**
     * The ticks until an {@link Animal} can breed again. Also see {@link #CAN_BREED}.
     */
    public static final Key<Value<Ticks>> BREEDING_COOLDOWN = Keys.key(ResourceKey.sponge("breeding_cooldown"), Ticks.class);

    /**
     * Whether a {@link BlockState} can be lit on fire by things like spreading lava,
     * or sometimes a {@link ServerLocation} to be directionally specific.
     */
    public static final Key<Value<Boolean>> BURNABLE = Keys.key(ResourceKey.sponge("burnable"), Boolean.class);

    /**
     * The burntime of an {@link ItemStack} fuel in a furnace.
     * See {@code MinecraftKeys#FUEL} for the time
     * Readonly
     */
    public static final Key<Value<Integer>> BURN_TIME = Keys.key(ResourceKey.sponge("burn_time"), Integer.class);

    /**
     * The {@link DamageType} tag that bypasses a shield-like {@link ItemStack}.
     */
    public static final Key<Value<Tag<DamageType>>> BYPASS_DAMAGE_TAG = Keys.key(ResourceKey.sponge("bypass_damage_tag"), new TypeToken<>() {});

    /**
     * The {@link ResourceKey} overlay rendered when {@link ItemStack} equipped on head.
     */
    public static final Key<Value<ResourceKey>> CAMERA_OVERLAY = Keys.key(ResourceKey.sponge("camera_overlay"), ResourceKey.class);

    /**
     * Whether an equipped {@link ItemStack} can be removed using shears.
     */
    public static final Key<Value<Boolean>> CAN_BE_SHEARED = Keys.key(ResourceKey.sponge("can_be_sheared"), Boolean.class);

    /**
     * Whether an {@link ItemStack} can always be eaten.
     */
    public static final Key<Value<Boolean>> CAN_ALWAYS_EAT = Keys.key(ResourceKey.sponge("can_always_eat"), Boolean.class);

    /**
     * Whether an {@link Animal} can breed.
     * In Vanilla, animals can breed if their {@link Keys#BREEDING_COOLDOWN} is equal to 0.
     */
    public static final Key<Value<Boolean>> CAN_BREED = Keys.key(ResourceKey.sponge("can_breed"), Boolean.class);

    /**
     * Whether a {@link Humanoid} can fly.
     *
     * <p>For a {@link Player} this means they are able to toggle flight mode
     * by double-tapping the jump button.</p>
     */
    public static final Key<Value<Boolean>> CAN_FLY = Keys.key(ResourceKey.sponge("can_fly"), Boolean.class);

    /**
     * Whether a {@link Living} entity may change blocks.
     * This mostly applies to {@code Enderman} or
     * {@code Creeper}s, but also to some projectiles like {@code IgnitingProjectile}s or {@code WitherSkull}.
     */
    public static final Key<Value<Boolean>> CAN_GRIEF = Keys.key(ResourceKey.sponge("can_grief"), Boolean.class);

    /**
     * The set of harvestable {@link BlockType}s with an {@link ItemStack}.
     * See {@code MinecraftKeys#TOOL_RULES} for the rules resulting in this set.
     * Readonly
     */
    public static final Key<SetValue<BlockType>> CAN_HARVEST = Keys.setKey(ResourceKey.sponge("can_harvest"), BlockType.class);

    /**
     * Whether a {@link Raider} can join a raid.
     */
    public static final Key<Value<Boolean>> CAN_JOIN_RAID = Keys.key(ResourceKey.sponge("can_join_raid"), Boolean.class);

    /**
     * Whether a {@link Living} can pick up loot.
     */
    public static final Key<Value<Boolean>> CAN_PICK_UP_LOOT = Keys.key(ResourceKey.sponge("can_pick_up_loot"), Boolean.class);

    /**
     * The number of candles within a candle block.
     */
    public static final Key<Value<Integer>> CANDLES = Keys.key(ResourceKey.sponge("candles"), Integer.class);

    /**
     * The carvers of a {@link Biome} used during world generation.
     * Readonly
     */
    public static final Key<ListValue<Carver>> CARVERS = Keys.listKey(ResourceKey.sponge("carvers"), Carver.class);

    /**
     * The projectiles stored in an {@code ItemTypes#CROSSBOW}.
     */
    public static final Key<ListValue<ItemStackSnapshot>> CHARGED_PROJECTILES = Keys.listKey(ResourceKey.sponge("charged_projectiles"), ItemStackSnapshot.class);

    /**
     * Whether a {@link ServerPlayer} can will see colours sent in messages.
     */
    public static final Key<Value<Boolean>> CHAT_COLORS_ENABLED = Keys.key(ResourceKey.sponge("chat_colors_enabled"), Boolean.class);

    /**
     * The types of chat a {@link ServerPlayer} can see.
     */
    public static final Key<Value<ChatVisibility>> CHAT_VISIBILITY = Keys.key(ResourceKey.sponge("chat_visibility"), ChatVisibility.class);

    /**
     * The rotation of the {@link BodyParts#CHEST}.
     */
    public static final Key<Value<Vector3d>> CHEST_ROTATION = Keys.key(ResourceKey.sponge("chest_rotation"), Vector3d.class);

    /**
     * The chunk generator of a {@link World}
     * Readonly
     */
    public static final Key<Value<ChunkGenerator>> CHUNK_GENERATOR = Keys.key(ResourceKey.sponge("chunk_generator"), ChunkGenerator.class);

    /**
     * Whether commands can be run in a world of a {@link World} or {@link ServerWorldProperties}
     * Readonly
     */
    public static final Key<Value<Boolean>> COMMANDS = Keys.key(ResourceKey.sponge("commands"), Boolean.class);

    /**
     * The connected directions of a {@link BlockState}.
     * <p>
     *     e.g. {@code BlockTypes#GLASS_PANE}, {@code BlockTypes#IRON_BARS}, {@code BlockTypes#CHEST},
     * </p>
     */
    public static final Key<SetValue<Direction>> CONNECTED_DIRECTIONS = Keys.setKey(ResourceKey.sponge("connected_directions"), Direction.class);

    /**
     * The container {@link ItemType} of an {@link ItemStack}.
     * e.g. {@code ItemTypes#BUCKET} for a {@code ItemTypes#WATER_BUCKET} stack.
     * Readonly
     */
    public static final Key<Value<ItemType>> CONTAINER_ITEM = Keys.key(ResourceKey.sponge("container_item"), ItemType.class);

    /**
     * The {@link ItemStack} a food {@link ItemStack} converts to when eaten.
     */
    public static final Key<Value<ItemStack>> FOOD_CONVERTS_TO = Keys.key(ResourceKey.sponge("food_converts_to"), ItemStack.class);

    /**
     * The {@link ResourceKey group} of an {@link ItemStackLike ItemStack} that would apply a
     * cooldown to the item when used. Note that this affects the {@link CooldownTracker} when
     * a {@link Player} uses the item. Can be used in tandem with the {@code MinecraftKeys#COOLDOWN} key
     * to apply a cooldown to said group. A group will differentiate a cooldown from the default
     * {@link ItemStackLike ItemStack} cooldown based on the
     * {@link ItemType#key(DefaultedRegistryType) ResourceKey}.
     */
    public static final Key<Value<ResourceKey>> COOLDOWN_GROUP = Keys.key(ResourceKey.sponge("cooldown_group"), ResourceKey.class);

    /**
     * The coordinate scale of a {@link WorldType} applied to the coordinates of a {@link ServerPlayer player}
     * when traveling in between {@link ServerWorld worlds}.
     * <p>
     * Best seen when transferring that player from one world to another (as the player's
     * coordinates will adjust to the scale of the destination world's).
     * </p>
     * Readonly
     */
    public static final Key<Value<Double>> COORDINATE_MULTIPLIER = Keys.key(ResourceKey.sponge("coordinate_multiplier"), Double.class);

    /**
     * Overrides whether a {@link WorldType} allows the {@code EnderDragon} fight mechanic to spawn.
     * <p>By default, the dragon only spawns in the {@link DefaultWorldKeys#THE_END} world with {@code WorldTypes#THE_END} world type.</p>
     * Readonly
     */
    public static final Key<Value<Boolean>> CREATE_DRAGON_FIGHT = Keys.key(ResourceKey.sponge("create_dragon_fight"), Boolean.class);

    /**
     * The creator, usually of an {@link Entity}. It is up to the implementation to define.
     */
    public static final Key<Value<UUID>> CREATOR = Keys.key(ResourceKey.sponge("creator"), UUID.class);

    /**
     * List of floats used by items model definitions.
     *
     * @see <a href="https://minecraft.wiki/w/Items_model_definition">Items model definition</a>
     */
    public static final Key<ListValue<Float>> CUSTOM_MODEL_DATA_FLOATS = Keys.listKey(ResourceKey.sponge("custom_model_data_floats"), Float.class);

    /**
     * List of booleans used by items model definitions.
     *
     * @see <a href="https://minecraft.wiki/w/Items_model_definition">Items model definition</a>
     */
    public static final Key<ListValue<Boolean>> CUSTOM_MODEL_DATA_FLAGS = Keys.listKey(ResourceKey.sponge("custom_model_data_flags"), Boolean.class);

    /**
     * List of strings used by items model definitions.
     *
     * @see <a href="https://minecraft.wiki/w/Items_model_definition">Items model definition</a>
     */
    public static final Key<ListValue<String>> CUSTOM_MODEL_DATA_STRINGS = Keys.listKey(ResourceKey.sponge("custom_model_data_strings"), String.class);

    /**
     * List of colors used by items model definitions.
     *
     * @see <a href="https://minecraft.wiki/w/Items_model_definition">Items model definition</a>
     */
    public static final Key<ListValue<Color>> CUSTOM_MODEL_DATA_COLORS = Keys.listKey(ResourceKey.sponge("custom_model_data_colors"), Color.class);

    /**
     * The custom name of an {@link Entity}, {@link ItemStack} or {@link BlockEntity}.
     * <p>If no custom name is set the dataholder may still have a {@link Keys#DISPLAY_NAME}</p>
     */
    public static final Key<Value<Component>> CUSTOM_NAME = Keys.key(ResourceKey.sponge("custom_name"), Component.class);

    /**
     * The custom potion effects that are stored on an {@link ItemStack}.
     */
    public static final Key<ListValue<PotionEffect>> CUSTOM_POTION_EFFECTS = Keys.listKey(ResourceKey.sponge("custom_potion_effects"), PotionEffect.class);

    /**
     * The currently trading customer with this {@link Merchant}.
     */
    public static final Key<Value<Player>> CUSTOMER = Keys.key(ResourceKey.sponge("customer"), Player.class);

    /**
     * The damage absorbed by an armor {@link ItemStack}.
     * Readonly
     */
    public static final Key<Value<Double>> DAMAGE_ABSORPTION = Keys.key(ResourceKey.sponge("damage_absorption"), Double.class);

    /**
     * Whether an equipped {@link ItemStack} is damaged when the wearer is hurt.
     */
    public static final Key<Value<Boolean>> DAMAGE_ON_HURT = Keys.key(ResourceKey.sponge("damage_on_hurt"), Boolean.class);

    /**
     * The distance at which a {@link BlockState} will decay.
     * This usually applies to leaves, for example {@code BlockTypes#OAK_LEAVES}.
     */
    public static final Key<Value<Integer>> DECAY_DISTANCE = Keys.key(ResourceKey.sponge("decay_distance"), Integer.class);

    /**
     * The despawn delay (in ticks) of a {@link org.spongepowered.api.entity.Item}, {@code Endermite}, {@link WeatherType} {@code TraderLlama} or {@code EyeOfEnder}.
     */
    public static final Key<Value<Ticks>> DESPAWN_DELAY = Keys.key(ResourceKey.sponge("despawn_delay"), Ticks.class);

    /**
     * The destroy speed of a {@link BlockState}s {@link BlockType}.
     *
     * <p>This value is read-only.</p>
     */
    public static final Key<Value<Double>> DESTROY_SPEED = Keys.key(ResourceKey.sponge("destroy_speed"), Double.class);

    /**
     * The {@link Direction} a {@link BlockState}, {@code Hanging}, or {@code Shulker} is facing or the
     * heading of a {@code ShulkerBullet}.
     */
    public static final Key<Value<Direction>> DIRECTION = Keys.key(ResourceKey.sponge("direction"), Direction.class);

    /**
     * The amount of {@link Ticks} this {@link ItemStack} disables blocking with a shield-like {@link ItemStack} on a successful attack.
     */
    public static final Key<Value<Ticks>> DISABLE_SHIELD_TICKS = Keys.key(ResourceKey.sponge("disable_shield_ticks"), Ticks.class);

    /**
     * The multiplier applied to the cooldown time during which blocking using this shield-like {@link ItemStack} is disabled.
     * If set to 0, this item can never be disabled by attacks.
     */
    public static final Key<Value<Double>> DISABLE_SHIELD_TICKS_SCALE = Keys.key(ResourceKey.sponge("disable_shield_ticks_scale"), Double.class);

    /**
     * The display name of an {@link Entity}, {@link ItemStack} or {@link BlockEntity}.
     *
     * <p>To change a display name set a {@link Keys#CUSTOM_NAME} instead.</p>
     * <p>On an {@link Entity}, this represents a combination of {@link Keys#CUSTOM_NAME} (if set), scoreboard info, and any click data.</p>
     * <p>On an {@link ItemStack}, this represents the {@link Keys#CUSTOM_NAME} or if not set the {@link ItemType}s translation.
     * <p>On a {@link BlockEntity}, this usually represents the name displayed in its {@link org.spongepowered.api.item.inventory.Container}
     * <p>On a {@link World} or {@link ServerWorldProperties}, this represents the display name of the corresponding {@link ServerWorld}</p>
     * <p>On a {@code TextDisplay} this is modifiable.</p>
     */
    public static final Key<Value<Component>> DISPLAY_NAME = Keys.key(ResourceKey.sponge("display_name"), Component.class);

    /**
     * The dominant {@link HandPreference} of an {@link Agent} entity.
     *
     * <p><em>NOTE:</em> For {@link Player}s is this key read-only, the
     * {@link HandPreference} of a player can not be changed server-side.</p>
     */
    public static final Key<Value<HandPreference>> DOMINANT_HAND = Keys.key(ResourceKey.sponge("dominant_hand"), HandPreference.class);

    /**
     * Whether exact teleport location should be used with a {@code EndGateway}.
     */
    public static final Key<Value<Boolean>> DO_EXACT_TELEPORT = Keys.key(ResourceKey.sponge("do_exact_teleport"), Boolean.class);

    /**
     * The efficiency of an {@link ItemStack} tool. Affects mining speed of supported materials. {@link #CAN_HARVEST}
     * Removing this from a tool makes it no longer a tool.
     */
    public static final Key<Value<Double>> EFFICIENCY = Keys.key(ResourceKey.sponge("efficiency"), Double.class);

    /**
     * Whether the glint effect on an {@link ItemStack} is shown.
     * This overrides the default behaviour when {@link #APPLIED_ENCHANTMENTS} or {@link #STORED_ENCHANTMENTS} are present.
     */
    public static final Key<Value<Boolean>> ENCHANTMENT_GLINT_OVERRIDE = Keys.key(ResourceKey.sponge("enchantment_glint_override"), Boolean.class);

    /**
     * The age (in ticks) of an {@code EndGateway}
     */
    public static final Key<Value<Ticks>> END_GATEWAY_AGE = Keys.key(ResourceKey.sponge("end_gateway_age"), Ticks.class);

    /**
     * The {@link EntityType entity type} of a spawn egg, which may be one of
     * several based on {@code ItemTypes#ZOMBIE_SPAWN_EGG}, etc. It is not
     * guaranteed that the type of entity is the same as the one that will be
     * spawned when used. It is likely unable to change the type of entity on
     * an {@link ItemStack}, but it is possible to change the
     * {@link EntityArchetype archetype} by using {@link #ENTITY_TO_SPAWN}.
     *
     * @see #ENTITY_TO_SPAWN
     */
    @SuppressWarnings("unchecked")
    public static final Key<Value<EntityType<?>>> ENTITY_TYPE = Keys.key(ResourceKey.sponge("entity_type"), (Class) EntityType.class);

    /**
     * The {@link EntityArchetype} to spawn from any spawn egg, such as a
     * {@code ItemTypes#ZOMBIE_SPAWN_EGG} or {@code ItemTypes#CREEPER_SPAWN_EGG}.
     * <p>The {@link #ENTITY_TYPE} is not guaranteed to be the same as the
     * {@link EntityArchetype#type()} returned, but the spawned entity will be
     * based on the {@link EntityArchetype} returned here.
     */
    public static final Key<Value<EntityArchetype>> ENTITY_TO_SPAWN = Keys.key(ResourceKey.sponge("entity_to_spawn"), EntityArchetype.class);

    /**
     * Whether an item is equipped when interacting with it.
     */
    public static final Key<Value<Boolean>> EQUIP_ON_INTERACT = Keys.key(ResourceKey.sponge("equip_on_interact"), Boolean.class);

    /**
     * The {@link SoundType} played when equipping an item.
     */
    public static final Key<Value<SoundType>> EQUIP_SOUND = Keys.key(ResourceKey.sponge("equip_sound"), SoundType.class);

    /**
     * The {@link EquipmentType} that the target inventory supports. This usually applies to {@link EquipmentSlot}s.
     * or
     * The {@link EquipmentType} of an {@link ItemStack}
     */
    public static final Key<Value<EquipmentType>> EQUIPMENT_TYPE = Keys.key(ResourceKey.sponge("equipment_type"), EquipmentType.class);

    /**
     * The current level of exhaustion of a {@link Humanoid}.
     *
     * <p>When the exhaustion level reaches 0, saturation is usually diminished
     * such that saturation is decreased and then exhaustion is reset to the
     * maximum. This type of effect occurs over time and can be modified by
     * movements and actions performed by the {@link Humanoid}.</p>
     */
    public static final Key<Value<Double>> EXHAUSTION = Keys.key(ResourceKey.sponge("exhaustion"), Double.class);

    /**
     * The amount of experience a {@link Player} has or an {@code ExperienceOrb} contains.
     */
    public static final Key<Value<Integer>> EXPERIENCE = Keys.key(ResourceKey.sponge("experience"), Integer.class);

    /**
     * The total experience a {@link Player} requires to advance from his current level to the next one.
     * Readonly
     */
    public static final Key<Value<Integer>> EXPERIENCE_FROM_START_OF_LEVEL = Keys.key(ResourceKey.sponge("experience_from_start_of_level"), Integer.class);

    /**
     * The current level a {@link Player} has.
     */
    public static final Key<Value<Integer>> EXPERIENCE_LEVEL = Keys.key(ResourceKey.sponge("experience_level"), Integer.class);

    /**
     * The amount of experience a {@link Player} has collected towards the next level.
     */
    public static final Key<Value<Integer>> EXPERIENCE_SINCE_LEVEL = Keys.key(ResourceKey.sponge("experience_since_level"), Integer.class);

    /**
     * The radius of the {@link Explosion} to be created by detonating an {@link Explosive}.
     *
     * <p>May be absent if the explosion radius is unknown because it is either
     * determined randomly at the time of the explosion or computed from the
     * context in which the {@link Explosive} explodes.</p>
     */
    public static final Key<Value<Float>> EXPLOSION_RADIUS = Keys.key(ResourceKey.sponge("explosion_radius"), Float.class);

    /**
     * The eye height of an {@link Entity}.
     * Readonly
     */
    public static final Key<Value<Double>> EYE_HEIGHT = Keys.key(ResourceKey.sponge("eye_height"), Double.class);

    /**
     * The eye position of an {@link Entity}.
     * Readonly
     */
    public static final Key<Value<Vector3d>> EYE_POSITION = Keys.key(ResourceKey.sponge("eye_position"), Vector3d.class);

    /**
     * The distance an {@link Entity} has fallen.
     */
    public static final Key<Value<Double>> FALL_DISTANCE = Keys.key(ResourceKey.sponge("fall_distance"), Double.class);

    /**
     * The features to place during decoration steps during world generation for a {@link Biome}
     * Readonly
     */
    public static final Key<MapValue<DecorationStep, List<PlacedFeature>>> FEATURES = Keys.mapKey(ResourceKey.sponge("features"), TypeToken.get(DecorationStep.class), new TypeToken<List<PlacedFeature>>() {});

    public static final Key<Value<FireworkShape>> FIREWORK_SHAPE = Keys.key(ResourceKey.sponge("firework_shape"), FireworkShape.class);

    /**
     * The delay in ticks until the {@link Entity} will be damaged by the fire.
     */
    public static final Key<Value<Ticks>> FIRE_DAMAGE_DELAY = Keys.key(ResourceKey.sponge("fire_damage_delay"), Ticks.class);

    /**
     * Whether an {@link ItemStack} will burn in fire.
     */
    public static final Key<Value<Boolean>> FIRE_RESISTANT = Keys.key(ResourceKey.sponge("fire_resistant"), Boolean.class);

    /**
     * The amount of ticks an {@link Entity} is still burning.
     */
    public static final Key<Value<Ticks>> FIRE_TICKS = Keys.key(ResourceKey.sponge("fire_ticks"), Ticks.class);

    /**
     * The time a {@link User} first joined on the Server.
     */
    public static final Key<Value<Instant>> FIRST_DATE_JOINED = Keys.key(ResourceKey.sponge("first_date_joined"), Instant.class);

    /**
     * Whether a {@code ItemFrame} is "fixed".
     *
     * <p>Fixed item frames can not have their contents modified.</p>
     */
    public static final Key<Value<Boolean>> FIXED = Keys.key(ResourceKey.sponge("fixed"), Boolean.class);

    /**
     * The fixed time in a {@link ServerWorld world} of a {@link WorldType}.
     * <p>If set the time is fixed at a particular {@link MinecraftDayTime} otherwise time flows freely.</p>
     * Readonly
     */
    public static final Key<Value<MinecraftDayTime>> FIXED_TIME = Keys.key(ResourceKey.sponge("fixed_time"), MinecraftDayTime.class);

    /**
     * The {@link FluidStackSnapshot} contained within an item container.
     * Item containers may include buckets and other mod added items.
     * See {@link #CONTAINER_ITEM}
     */
    public static final Key<Value<FluidStackSnapshot>> FLUID_ITEM_STACK = Keys.key(ResourceKey.sponge("fluid_item_stack"), FluidStackSnapshot.class);

    /**
     * The fluid level of a liquid {@link BlockState}.
     */
    public static final Key<Value<Integer>> FLUID_LEVEL = Keys.key(ResourceKey.sponge("fluid_level"), Integer.class);

    /**
     * The directional tank information.
     * TODO dataholder? cauldron blockstate? modded?
     */
    public static final Key<MapValue<Direction, List<FluidStackSnapshot>>> FLUID_TANK_CONTENTS = Keys.mapKey(ResourceKey.sponge("fluid_tank_contents"), TypeToken.get(Direction.class), new TypeToken<List<FluidStackSnapshot>>() {});

    /**
     * The speed at which an {@link Player} flies.
     */
    public static final Key<Value<Double>> FLYING_SPEED = Keys.key(ResourceKey.sponge("flying_speed"), Double.class);

    /**
     * The color of fog in a {@link Biome}.
     * Readonly
     */
    public static final Key<Value<Color>> FOG_COLOR = Keys.key(ResourceKey.sponge("fog_color"), Color.class);

    /**
     * The color override for foliage in a {@link Biome}.
     * <p>Such as {@code BlockTypes#OAK_LEAVES}, other leaves, {@code BlockTypes#VINE}</p>
     * <p>If not present foliage color is instead determined by {@link #BIOME_TEMPERATURE} and {@link #HUMIDITY}</p>
     * Readonly
     */
    public static final Key<Value<Color>> FOLIAGE_COLOR = Keys.key(ResourceKey.sponge("foliage_color"), Color.class);

    /**
     * The food level of a {@link Humanoid}.
     *
     * <p>For a {@link Humanoid}, food level has health effects, depending on game difficulty and
     * hunger levels. If the food level is high enough, the humanoid may heal. If the food level is at 0,
     * the humanoid may starve.</p>
     */
    public static final Key<Value<Integer>> FOOD_LEVEL = Keys.key(ResourceKey.sponge("food_level"), Integer.class);

    /**
     * The time (in ticks) an {@link Entity} is frozen.
     */
    public static final Key<Value<Ticks>> FROZEN_TIME = Keys.key(ResourceKey.sponge("frozen_time"), Ticks.class);

    /**
     * The time (in ticks) a {@link FusedExplosive}'s fuse will burn before the explosion.
     */
    public static final Key<Value<Ticks>> FUSE_DURATION = Keys.key(ResourceKey.sponge("fuse_duration"), Ticks.class);

    /**
     * The {@link GameMode} a {@link Humanoid} or {@link ServerWorldProperties} or {@link World} has.
     */
    public static final Key<Value<GameMode>> GAME_MODE = Keys.key(ResourceKey.sponge("game_mode"), GameMode.class);

    /**
     * The generation of a {@code ItemTypes#WRITTEN_BOOK} {@link ItemStack}.
     * Depending on the book's generation it may be impossible to copy it.
     */
    public static final Key<Value<Integer>> GENERATION = Keys.key(ResourceKey.sponge("generation"), Integer.class);

    /**
     * The color override for grass in a {@link Biome}.
     * <p>Such as {@code BlockTypes#GRASS_BLOCK}, {@code BlockTypes#SHORT_GRASS}, {@code BlockTypes#TALL_GRASS}, {@code BlockTypes#FERN}, {@code BlockTypes#LARGE_FERN}, {@code BlockTypes#SUGAR_CANE}</p>
     * <p>If not present grass color is instead determined by {@link #BIOME_TEMPERATURE} and {@link #HUMIDITY}</p>
     * Readonly
     */
    public static final Key<Value<Color>> GRASS_COLOR = Keys.key(ResourceKey.sponge("grass_color"), Color.class);

    /**
     * The grass color modifier in a {@link Biome}.
     * Readonly
     */
    public static final Key<Value<GrassColorModifier>> GRASS_COLOR_MODIFIER = Keys.key(ResourceKey.sponge("grass_color_modifier"), GrassColorModifier.class);

    /**
     * The "growth stage" state of a {@link BlockState}.
     * e.g. {@code BlockTypes#CACTUS} or {@code BlockTypes#WHEAT} etc.
     */
    public static final Key<Value<Integer>> GROWTH_STAGE = Keys.key(ResourceKey.sponge("growth_stage"), Integer.class);

    /**
     * Whether world of a {@link World} or {@link WorldProperties} is in hardcore mode.
     * Readonly
     */
    public static final Key<Value<Boolean>> HARDCORE = Keys.key(ResourceKey.sponge("hardcore"), Boolean.class);

    /**
     * Whether a {@code BlockTypes#CAVE_VINES} or
     * {@code BlockTypes#CAVE_VINES_PLANT} has glow berries.
     */
    public static final Key<Value<Boolean>> HAS_BERRIES = Keys.key(ResourceKey.sponge("has_berries"), Boolean.class);

    /**
     * Whether a {@link WorldType} generates a {@link ServerWorld world} with a ceiling at some
     * pre-determined y value composed of {@code BlockTypes#BEDROCK}. Most notable usage of
     * this is for the {@code WorldTypes#THE_NETHER}.
     *
     * <p>In Vanilla, used in weather, map items, and respawning mechanics</p>
     * Readonly
     */
    public static final Key<Value<Boolean>> HAS_CEILING = Keys.key(ResourceKey.sponge("has_ceiling"), Boolean.class);

    /**
     * Whether a giant mushroom {@link BlockState} has pores on the {@link Direction#DOWN} direction. See {@link #PORES}.
     */
    public static final Key<Value<Boolean>> HAS_PORES_DOWN = Keys.key(ResourceKey.sponge("has_pores_down"), Boolean.class);

    /**
     * Whether a giant mushroom {@link BlockState} has pores on the {@link Direction#EAST} direction. See {@link #PORES}.
     */
    public static final Key<Value<Boolean>> HAS_PORES_EAST = Keys.key(ResourceKey.sponge("has_pores_east"), Boolean.class);

    /**
     * Whether a giant mushroom {@link BlockState} has pores on the {@link Direction#NORTH} direction. See {@link #PORES}.
     */
    public static final Key<Value<Boolean>> HAS_PORES_NORTH = Keys.key(ResourceKey.sponge("has_pores_north"), Boolean.class);

    /**
     * Whether a giant mushroom {@link BlockState} has pores on the {@link Direction#SOUTH} direction. See {@link #PORES}.
     */
    public static final Key<Value<Boolean>> HAS_PORES_SOUTH = Keys.key(ResourceKey.sponge("has_pores_south"), Boolean.class);

    /**
     * Whether a giant mushroom {@link BlockState} has pores on the {@link Direction#UP} direction. See {@link #PORES}.
     */
    public static final Key<Value<Boolean>> HAS_PORES_UP = Keys.key(ResourceKey.sponge("has_pores_up"), Boolean.class);

    /**
     * Whether a giant mushroom {@link BlockState} has pores on the {@link Direction#WEST} direction. See {@link #PORES}.
     */
    public static final Key<Value<Boolean>> HAS_PORES_WEST = Keys.key(ResourceKey.sponge("has_pores_west"), Boolean.class);

    /**
     * Whether a {@link WorldType} allows {@link Raid raids} to spawn.
     * <p>If true {@link ServerPlayer players} who have the {@code PotionEffectTypes#BAD_OMEN} effect
     * can cause a {@link Raid} while in a {@link ServerWorld world} of that type.</p>
     * Readonly
     */
    public static final Key<Value<Boolean>> HAS_RAIDS = Keys.key(ResourceKey.sponge("has_rais"), Boolean.class);

    /**
     * Whether the {@link ServerWorld world} of a {@link WorldType} will have global lighting, used
     * in game mechanics such as {@link Entity} spawning.
     * <p>In Vanilla, used in weather, lighting engine, and respawning mechanics</p>
     * Readonly
     */
    public static final Key<Value<Boolean>> HAS_SKYLIGHT = Keys.key(ResourceKey.sponge("has_skylight"), Boolean.class);

    /**
     * Whether a server player has viewed the credits.
     *
     * <p>The credits are displayed the first time a player returns to the overworld safely using an end portal.</p>
     */
    public static final Key<Value<Boolean>> HAS_VIEWED_CREDITS = Keys.key(ResourceKey.sponge("has_viewed_credits"), Boolean.class);

    /**
     * The rotation of a {@link Living}'s or {@code ArmorStand}'s head.
     *
     * <p>The format of the rotation is represented by:</p>
     *
     * <ul>
     *     <li>{@code x -> pitch}</li>
     * <li> {@code y -> yaw}</li>
     * <li>{@code z -> roll}</li>
     * </ul>
     *
     * <p>Note that the pitch will be the same x value returned by
     * {@link Entity#rotation()} and Minecraft does not currently support
     * head roll so the z value will always be zero.</p>
     */
    public static final Key<Value<Vector3d>> HEAD_ROTATION = Keys.key(ResourceKey.sponge("head_rotation"), Vector3d.class);

    /**
     * A {@link Living}'s or {@code EndCrystal}'s current health.
     *
     * <p>The range of the health depends on the object on which this
     * method is defined. For {@link Player Players} in Minecraft, the nominal range is
     * between 0 and 20, inclusive, but the range can be adjusted.</p>
     *
     * <p>Convention dictates that health does not fall below 0 but this
     * convention may be broken.</p>
     */
    public static final Key<Value<Double>> HEALTH = Keys.key(ResourceKey.sponge("health"), Double.class);

    /**
     * The value a {@link ServerPlayer}s max-health (excluding absorption) in the GUI will scale to.
     * <p>Two health is equal to one heart displayed.</p>
     * <p>With scaling is disabled health automatically scales to {@link #MAX_HEALTH}</p>
     */
    public static final Key<Value<Double>> HEALTH_SCALE = Keys.key(ResourceKey.sponge("health_scale"), Double.class);

    /**
     * The height of the physical form of an {@link Entity}.
     *
     * <p>Together with {@link #BASE_SIZE} and {@link #SCALE} this defines the size of an
     * {@link Entity}.</p>
     * Readonly
     */
    public static final Key<Value<Double>> HEIGHT = Keys.key(ResourceKey.sponge("height"), Double.class);

    /**
     * The {@link ItemType} a {@link BlockState} represents.
     * Readonly
     */
    public static final Key<Value<ItemType>> HELD_ITEM = Keys.key(ResourceKey.sponge("held_item"), ItemType.class);

    /**
     * Whether the {@code MinecraftKeys#ARMOR_TRIM} of an {@link ItemStack} is hidden.
     */
    public static final Key<Value<Boolean>> HIDE_ARMOR_TRIM = Keys.key(ResourceKey.sponge("hide_armor_trim"), Boolean.class);

    /**
     * Whether the attributes of an {@link ItemStack} are hidden.
     */
    public static final Key<Value<Boolean>> HIDE_ATTRIBUTES = Keys.key(ResourceKey.sponge("hide_attributes"), Boolean.class);

    /**
     * Whether the {@code MinecraftKeys#BANNER_PATTERN_LAYERS} of an {@link ItemStack} are hidden in the item description.
     */
    public static final Key<Value<Boolean>> HIDE_BANNER_PATTERNS = Keys.key(ResourceKey.sponge("hide_banner_patterns"), Boolean.class);

    /**
     * Whether the bundle contents of an {@link ItemStack} are hidden.
     */
    public static final Key<Value<Boolean>> HIDE_BUNDLE_CONTENTS = Keys.key(ResourceKey.sponge("hide_bundle_contents"), Boolean.class);

    /**
     * Whether the {@link #BREAKABLE_BLOCK_TYPES} of an {@link ItemStack} are hidden.
     */
    public static final Key<Value<Boolean>> HIDE_CAN_DESTROY = Keys.key(ResourceKey.sponge("hide_can_destroy"), Boolean.class);

    /**
     * Whether the {@link #PLACEABLE_BLOCK_TYPES} of an {@link ItemStack} are hidden.
     */
    public static final Key<Value<Boolean>> HIDE_CAN_PLACE = Keys.key(ResourceKey.sponge("hide_can_place"), Boolean.class);

    /**
     * Whether the {@code MinecraftKeys#COLOR} of an {@link ItemStack} is hidden in the item description.
     */
    public static final Key<Value<Boolean>> HIDE_COLOR = Keys.key(ResourceKey.sponge("hide_color"), Boolean.class);

    /**
     * Whether the {@link #APPLIED_ENCHANTMENTS} of an {@link ItemStack} are hidden.
     */
    public static final Key<Value<Boolean>> HIDE_ENCHANTMENTS = Keys.key(ResourceKey.sponge("hide_enchantments"), Boolean.class);

    /**
     * Whether the instrument of an {@link ItemStack} (e.g. {@code ItemTypes#GOAT_HORN}) is hidden.
     */
    public static final Key<Value<Boolean>> HIDE_INSTRUMENT = Keys.key(ResourceKey.sponge("hide_instrument"), Boolean.class);

    /**
     * Whether miscellaneous values of an {@link ItemStack} are hidden.
     */
    public static final Key<Value<Boolean>> HIDE_MISCELLANEOUS = Keys.key(ResourceKey.sponge("hide_miscellaneous"), Boolean.class);

    /**
     * Whether the {@link #MUSIC_DISC} of and {@link ItemStack} is hidden in the item description.
     */
    public static final Key<Value<Boolean>> HIDE_MUSIC_DISC = Keys.key(ResourceKey.sponge("hide_music_disc"), Boolean.class);

    /**
     * Whether the potion effects (e.g. {@link #CUSTOM_POTION_EFFECTS}) of an {@link ItemStack} are hidden.
     */
    public static final Key<Value<Boolean>> HIDE_POTION_EFFECTS = Keys.key(ResourceKey.sponge("hide_potion_effects"), Boolean.class);

    /**
     * Whether the {@link #STORED_ENCHANTMENTS} of an {@link ItemStack} are hidden.
     */
    public static final Key<Value<Boolean>> HIDE_STORED_ENCHANTMENTS = Keys.key(ResourceKey.sponge("hide_stored_enchantments"), Boolean.class);

    /**
     * Whether the tooltip of an {@link ItemStack} is hidden.
     */
    public static final Key<Value<Boolean>> HIDE_TOOLTIP = Keys.key(ResourceKey.sponge("hide_tooltip"), Boolean.class);

    /**
     * Whether {@link #IS_UNBREAKABLE} state of an {@link ItemStack} is hidden.
     */
    public static final Key<Value<Boolean>> HIDE_UNBREAKABLE = Keys.key(ResourceKey.sponge("hide_unbreakable"), Boolean.class);

    /**
     * The humidity of a {@link Biome}.
     * Readonly
     */
    public static final Key<Value<Double>> HUMIDITY = Keys.key(ResourceKey.sponge("humidity"), Double.class);

    /**
     * The inaccuracy of an {@link ItemStack} that launches {@link Projectile}s.
     *
     * <p>An inaccuracy of 0 means perfect accuracy. Inaccuracy of 1 is the default for most vanilla items.</p>
     */
    public static final Key<Value<Double>> INACCURACY = Keys.key(ResourceKey.sponge("inaccuracy"), Double.class);

    /**
     * The tag to determine which {@link BlockType blocks} burn infinitely in a {@link ServerWorld world} of a {@link WorldType}.
     * Readonly
     */
    public static final Key<Value<Tag<BlockType>>> INFINIBURN = Keys.key(ResourceKey.sponge("infiniburn"), new TypeToken<Tag<BlockType>>() {});

    /**
     * Whether a world of a {@link ServerWorldProperties} was initialized.
     */
    public static final Key<Value<Boolean>> INITIALIZED = Keys.key(ResourceKey.sponge("initialized"), Boolean.class);

    /**
     * The {@code InstrumentType} of a {@code BlockTypes#NOTE_BLOCK} {@link BlockState}.
     */
    public static final Key<Value<InstrumentType>> INSTRUMENT_TYPE = Keys.key(ResourceKey.sponge("instrument_type"), InstrumentType.class);

    /**
     * Whether a projectile {@link ItemStack} would be intangible when fired.
     * Intangible {@link Projectile projectiles} have {@code PickupRules#CREATIVE_ONLY}.
     * See {@code MinecraftKeys#PICKUP_RULE}.
     */
    public static final Key<Value<Boolean>> INTANGIBLE_PROJECTILE = Keys.key(ResourceKey.sponge("intangible_projectile"), Boolean.class);

    /**
     * The {@link Inventory} held in an {@link ItemStack} such as {@code ItemTypes#SHULKER_BOX}.
     */
    public static final Key<Value<Inventory>> INVENTORY = Keys.key(ResourceKey.sponge("inventory"), Inventory.class);

    /**
     * Whether a {@code BlockTypes#DAYLIGHT_DETECTOR} {@link BlockState} is inverted.
     */
    public static final Key<Value<Boolean>> INVERTED = Keys.key(ResourceKey.sponge("inverted"), Boolean.class);

    /**
     * The amount of ticks an {@link Entity} will remain invulnerable for.
     */
    public static final Key<Value<Ticks>> INVULNERABILITY_TICKS = Keys.key(ResourceKey.sponge("invulnerability_ticks"), Ticks.class);

    /**
     * Whether an {@link Entity} is invulnerable.
     *
     * <p>This does not protect from the void, players in creative mode,
     * and manual killing like the /kill command.</p>
     */
    public static final Key<Value<Boolean>> INVULNERABLE = Keys.key(ResourceKey.sponge("invulnerable"), Boolean.class);

    /**
     * Whether a fence gate {@link BlockState} is in a wall.
     */
    public static final Key<Value<Boolean>> IN_WALL = Keys.key(ResourceKey.sponge("in_wall"), Boolean.class);

    /**
     * Whether a {@link Living} is considered an adult.
     */
    public static final Key<Value<Boolean>> IS_ADULT = Keys.key(ResourceKey.sponge("is_adult"), Boolean.class);

    /**
     * Whether an {@link Agent}s AI is enabled.
     */
    public static final Key<Value<Boolean>> IS_AI_ENABLED = Keys.key(ResourceKey.sponge("is_ai_enabled"), Boolean.class);

    /**
     * Whether a {@code Angerable} is currently aggressive.
     */
    public static final Key<Value<Boolean>> IS_ANGRY = Keys.key(ResourceKey.sponge("is_angry"), Boolean.class);

    /**
     * Whether a {@link BlockState} is "attached" to another block.
     */
    public static final Key<Value<Boolean>> IS_ATTACHED = Keys.key(ResourceKey.sponge("is_attached"), Boolean.class);

    /**
     * Whether a {@link Living} is doing an auto spin attack (doable with the {@code EnchantmentTypes#RIPTIDE} enchantment.)
     * @see #AUTO_SPIN_ATTACK_TICKS
     */
    public static final Key<Value<Boolean>> IS_AUTO_SPIN_ATTACK = Keys.key(ResourceKey.sponge("is_auto_spin_attack"), Boolean.class);

    /**
     * Whether {@link Raider}s are currently celebrating.
     */
    public static final Key<Value<Boolean>> IS_CELEBRATING = Keys.key(ResourceKey.sponge("is_celebrating"), Boolean.class);

    /**
     * Whether a {@code Creeper} is charged.
     */
    public static final Key<Value<Boolean>> IS_CHARGED = Keys.key(ResourceKey.sponge("is_charged"), Boolean.class);

    /**
     * Whether a {@link BlockState} is connected to the {@link Direction#EAST}.
     * Also see {@link #CONNECTED_DIRECTIONS}.
     */
    public static final Key<Value<Boolean>> IS_CONNECTED_EAST = Keys.key(ResourceKey.sponge("is_connected_east"), Boolean.class);

    /**
     * Whether a {@link BlockState} is connected to the {@link Direction#NORTH}.
     * Also see {@link #CONNECTED_DIRECTIONS}.
     */
    public static final Key<Value<Boolean>> IS_CONNECTED_NORTH = Keys.key(ResourceKey.sponge("is_connected_north"), Boolean.class);

    /**
     * Whether a {@link BlockState} is connected to the {@link Direction#SOUTH}.
     * Also see {@link #CONNECTED_DIRECTIONS}.
     */
    public static final Key<Value<Boolean>> IS_CONNECTED_SOUTH = Keys.key(ResourceKey.sponge("is_connected_south"), Boolean.class);

    /**
     * Whether a {@link BlockState} is connected to the {@link Direction#UP}.
     * Also see {@link #CONNECTED_DIRECTIONS}.
     */
    public static final Key<Value<Boolean>> IS_CONNECTED_UP = Keys.key(ResourceKey.sponge("is_connected_up"), Boolean.class);

    /**
     * Whether a {@link BlockState} is connected to the {@link Direction#WEST}.
     * Also see {@link #CONNECTED_DIRECTIONS}.
     */
    public static final Key<Value<Boolean>> IS_CONNECTED_WEST = Keys.key(ResourceKey.sponge("is_connected_west"), Boolean.class);

    /**
     * Whether a custom name is visible on an {@link Entity}.
     */
    public static final Key<Value<Boolean>> IS_CUSTOM_NAME_VISIBLE = Keys.key(ResourceKey.sponge("is_custom_name_visible"), Boolean.class);

    /**
     * Whether a {@link BlockState} is disarmed.
     * e.g. {@code BlockTypes#TRIPWIRE}s and {@code BlockTypes#TRIPWIRE_HOOK}s.
     */
    public static final Key<Value<Boolean>> IS_DISARMED = Keys.key(ResourceKey.sponge("is_disarmed"), Boolean.class);

    /**
     * Whether an item can be equipped using a dispenser.
     */
    public static final Key<Value<Boolean>> IS_DISPENSABLE = Keys.key(ResourceKey.sponge("is_dispensable"), Boolean.class);

    /**
     * Whether a {@link Player} is flying with an {@code ItemTypes#ELYTRA}.
     */
    public static final Key<Value<Boolean>> IS_ELYTRA_FLYING = Keys.key(ResourceKey.sponge("is_elytra_flying"), Boolean.class);

    /**
     * Whether a {@link BlockState} is filled.
     * <p>e.g. {@code BlockTypes#END_PORTAL_FRAME}s.</p>
     */
    public static final Key<Value<Boolean>> IS_FILLED = Keys.key(ResourceKey.sponge("is_filled"), Boolean.class);

    /**
     * Whether a {@link BlockState} is flammable.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_FLAMMABLE = Keys.key(ResourceKey.sponge("is_flammable"), Boolean.class);

    /**
     * Whether an {@link Entity} is flying. TODO only player?
     *
     * <p>This key only tells whether an entity is flying at the moment. On a
     * {@link Player} it does not necessarily mean that the player may toggle
     * freely between flying and walking. To check whether a player may switch
     * his flying state, check {@link #CAN_FLY}.</p>
     */
    public static final Key<Value<Boolean>> IS_FLYING = Keys.key(ResourceKey.sponge("is_flying"), Boolean.class);

    /**
     * Whether the block at the {@link ServerLocation} is a full block.
     */
    public static final Key<Value<Boolean>> IS_FULL_BLOCK = Keys.key(ResourceKey.sponge("is_full_block"), Boolean.class);

    /**
     * Whether an {@link Entity} has a glowing outline.
     */
    public static final Key<Value<Boolean>> IS_GLOWING = Keys.key(ResourceKey.sponge("is_glowing"), Boolean.class);

    /**
     * Whether something is affected by gravity.
     * e.g. {@link Entity}s and {@link BlockState}s
     * Readonly(BlockState.class)
     */
    public static final Key<Value<Boolean>> IS_GRAVITY_AFFECTED = Keys.key(ResourceKey.sponge("is_gravity_affected"), Boolean.class);

    /**
     * Whether a lantern block is hanging.
     */
    public static final Key<Value<Boolean>> IS_HANGING = Keys.key(ResourceKey.sponge("is_hanging"), Boolean.class);

    /**
     * Whether a {@link ServerLocation} is indirectly powered.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_INDIRECTLY_POWERED = Keys.key(ResourceKey.sponge("is_indirectly_powered"), Boolean.class);

    /**
     * Whether an {@link Entity} is currently invisible.
     * This will only simply render the entity as vanished,
     * but not prevent any entity updates being sent to clients.
     * To fully "vanish" an {@link Entity}, use {@link #VANISH_STATE}.
     */
    public static final Key<Value<Boolean>> IS_INVISIBLE = Keys.key(ResourceKey.sponge("is_invisible"), Boolean.class);

    /**
     * Whether a {@code Patroller} is the leader.
     */
    public static final Key<Value<Boolean>> IS_LEADER = Keys.key(ResourceKey.sponge("is_leader"), Boolean.class);

    /**
     * Whether a {@link BlockState} is lit.
     * e.g. {@code BlockTypes#FURNACE}, {@code BlockTypes#CAMPFIRE}
     * or {@code BlockTypes#REDSTONE_TORCH}.
     */
    public static final Key<Value<Boolean>> IS_LIT = Keys.key(ResourceKey.sponge("is_lit"), Boolean.class);

    /**
     * Whether a world of a {@link World} or {@link ServerWorldProperties} is supposed to be loaded at startup.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_LOAD_ON_STARTUP = Keys.key(ResourceKey.sponge("is_load_on_startup"), Boolean.class);

    /**
     * Whether a bed {@link BlockState} is occupied.
     * e.g. {@code BlockTypes#WHITE_BED}.
     */
    public static final Key<Value<Boolean>> IS_OCCUPIED = Keys.key(ResourceKey.sponge("is_occupied"), Boolean.class);

    /**
     * Whether a door/fencegate/trapdoor {@link BlockState} is open.
     */
    public static final Key<Value<Boolean>> IS_OPEN = Keys.key(ResourceKey.sponge("is_open"), Boolean.class);

    /**
     * Whether a {@link BlockState} is passable (can be walked through).
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_PASSABLE = Keys.key(ResourceKey.sponge("is_passable"), Boolean.class);

    /**
     * Whether a {@code Patroller} is currently patrolling.
     */
    public static final Key<Value<Boolean>> IS_PATROLLING = Keys.key(ResourceKey.sponge("is_patrolling"), Boolean.class);

    /**
     * Whether an {@link Entity} or leaves {@link BlockState} will
     * be prevented from despawning/decaying.
     *
     * <p>In Vanilla, entities may despawn if the player moves too far from
     * them. A persisting entity will not be removed due to no players being
     * near it.</p>
     */
    public static final Key<Value<Boolean>> IS_PERSISTENT = Keys.key(ResourceKey.sponge("is_persistent"), Boolean.class);

    /**
     * Whether a {@link BlockState} is powered.
     *
     * <p>Applies to blocks that may be powered in order to emit a
     * Redstone signal of consistently maximum strength, such as
     * {@code BlockTypes#LEVER}, {@code BlockTypes#OAK_BUTTON},
     * {@code BlockTypes#OAK_PRESSURE_PLATE}, and their stone
     * counterparts.</p>
     */
    public static final Key<Value<Boolean>> IS_POWERED = Keys.key(ResourceKey.sponge("is_powered"), Boolean.class);

    /**
     * Whether a {@link FusedExplosive} is currently primed.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_PRIMED = Keys.key(ResourceKey.sponge("is_primed"), Boolean.class);

    /**
     * Whether a {@link BlockState} can be replaced by a player without breaking it first.
     * e.g. {@code BlockTypes#WATER}
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_REPLACEABLE = Keys.key(ResourceKey.sponge("is_replaceable"), Boolean.class);

    /**
     * Whether an entity is saddled.
     * e.g. {@code Horse}s and {@code Pig}s
     */
    public static final Key<Value<Boolean>> IS_SADDLED = Keys.key(ResourceKey.sponge("is_saddled"), Boolean.class);

    /**
     * Whether an {@link Entity} is silent.
     *
     * <p>A silent entity will not emit sounds or make noises.</p>
     */
    public static final Key<Value<Boolean>> IS_SILENT = Keys.key(ResourceKey.sponge("is_silent"), Boolean.class);

    /**
     * Whether a {@code Wolf}, {@code Cat}, {@code Panda}, or {@code Fox} is sitting.
     */
    public static final Key<Value<Boolean>> IS_SITTING = Keys.key(ResourceKey.sponge("is_sitting"), Boolean.class);

    /**
     * Whether a {@code Bat}, {@code Fox} or {@link Player} is sleeping.
     *
     * <p>If a player is considered sleeping as per this data value, the player does
     * not need to be in bed in order for the other players to be able to
     * advance through the night by going to bed.</p>
     * Readonly(Player.class)
     */
    public static final Key<Value<Boolean>> IS_SLEEPING = Keys.key(ResourceKey.sponge("is_sleeping"), Boolean.class);

    /**
     * Whether a {@link Player Player's} sleeping status is ignored when checking whether to
     * skip the night due to players sleeping. The time in a world will be
     * advanced to day if all players in it either are sleeping or are set to ignore.
     */
    public static final Key<Value<Boolean>> IS_SLEEPING_IGNORED = Keys.key(ResourceKey.sponge("is_sleeping_ignored"), Boolean.class);

    /**
     * Whether an {@link Entity} is sneaking.
     *
     * <p>Sneaking entities generally move slower and do not make walking
     * sounds.</p>
     */
    public static final Key<Value<Boolean>> IS_SNEAKING = Keys.key(ResourceKey.sponge("is_sneaking"), Boolean.class);

    /**
     * Whether a {@code BlockTypes#DIRT} {@link BlockState} is snowy.
     */
    public static final Key<Value<Boolean>> IS_SNOWY = Keys.key(ResourceKey.sponge("is_snowy"), Boolean.class);

    /**
     * Whether a {@link BlockState} is solid.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_SOLID = Keys.key(ResourceKey.sponge("is_solid"), Boolean.class);

    /**
     * Whether an {@link Entity} is sprinting.
     */
    public static final Key<Value<Boolean>> IS_SPRINTING = Keys.key(ResourceKey.sponge("is_sprinting"), Boolean.class);

    /**
     * Whether a {@link BlockState} is a surrogate block for a block that was provided in an environment
     * (almost always modded), that the block type provider no longer exists.
     * If true this may indicate that the surrogate block functions differently than the original block.
     * Readonly
     */
    public static final Key<Value<Boolean>> IS_SURROGATE_BLOCK = Keys.key(ResourceKey.sponge("is_surrogate_block"), Boolean.class);

    /**
     * Whether an equipped item can be swapped by interacting with it.
     */
    public static final Key<Value<Boolean>> IS_SWAPPABLE = Keys.key(ResourceKey.sponge("is_swappable"), Boolean.class);

    /**
     * Whether a {@code TameableAnimal} is currently tamed
     */
    public static final Key<Value<Boolean>> IS_TAMED = Keys.key(ResourceKey.sponge("is_tamed"), Boolean.class);

    /**
     * Whether an {@link ItemStack} or {@link BlockState} is unbreakable.
     *
     * <p>Setting this to {@code true} will prevent the item stack's
     * {@link #ITEM_DURABILITY} from changing.</p>
     * Readonly(BlockState.class)
     */
    public static final Key<Value<Boolean>> IS_UNBREAKABLE = Keys.key(ResourceKey.sponge("is_unbreakable"), Boolean.class);

    /**
     * Whehter a {@link BlockState} is waterlogged.
     */
    public static final Key<Value<Boolean>> IS_WATERLOGGED = Keys.key(ResourceKey.sponge("is_waterlogged"), Boolean.class);

    /**
     * Whether an {@link Entity} like {@code Wolf} is wet.
     * Readonly(Entity.class) except Wolf
     */
    public static final Key<Value<Boolean>> IS_WET = Keys.key(ResourceKey.sponge("is_wet"), Boolean.class);

    /**
     * The {@link ItemAttribute}s an {@link ItemStackLike} can apply.
     */
    public static final Key<ListValue<ItemAttribute>> ITEM_ATTRIBUTES = Keys.listKey(ResourceKey.sponge("item_attributes"), ItemAttribute.class);

    /**
     * The durability of an {@link ItemStack}. {@link #MAX_DURABILITY}
     */
    public static final Key<Value<Integer>> ITEM_DURABILITY = Keys.key(ResourceKey.sponge("item_durability"), Integer.class);

    /**
     * The default item name of an {@link ItemStack}.
     * <p>May be overridden by {@link #CUSTOM_NAME}</p>
     */
    public static final Key<Value<Component>> ITEM_NAME = Keys.key(ResourceKey.sponge("item_name"), Component.class);

    /**
     * The rarity of an item.
     */
    public static final Key<Value<ItemRarity>> ITEM_RARITY = Keys.key(ResourceKey.sponge("item_rarity"), ItemRarity.class);

    /**
     * The {@link ItemStackSnapshot item} in an
     * {@link org.spongepowered.api.entity.Item}, {@code ItemFrame}, {@code Jukebox}, {@code Lectern} or
     * {@code Potion}.
     */
    public static final Key<Value<ItemStackSnapshot>> ITEM_STACK_SNAPSHOT = Keys.key(ResourceKey.sponge("item_stack_snapshot"), ItemStackSnapshot.class);

    /**
     * The last attacking {@link Entity} of a {@link Living}.
     */
    public static final Key<Value<Entity>> LAST_ATTACKER = Keys.key(ResourceKey.sponge("last_attacker"), Entity.class);

    /**
     * The last damage a {@link Living} received.
     */
    public static final Key<Value<Double>> LAST_DAMAGE_RECEIVED = Keys.key(ResourceKey.sponge("last_damage_received"), Double.class);

    /**
     * The last time a {@link User} joined on the server.
     */
    public static final Key<Value<Instant>> LAST_DATE_JOINED = Keys.key(ResourceKey.sponge("last_date_joined"), Instant.class);

    /**
     * The last time a {@link User} has been playing on the server.
     */
    public static final Key<Value<Instant>> LAST_DATE_PLAYED = Keys.key(ResourceKey.sponge("last_date_played"), Instant.class);

    /**
     * The amount of layers a {@link BlockState} has.
     * e.g. {@code BlockTypes#SNOW}, {@code BlockTypes#CAKE}
     */
    public static final Key<Value<Integer>> LAYER = Keys.key(ResourceKey.sponge("layer"), Integer.class);

    /**
     * The holder of a leashed {@link Entity}
     * e.g. a {@link Player} or {@code LeashKnot}.
     * <p>Usually, a {@code LeashKnot} will always exist so long as there is
     * a leashed {@link Entity} attached. If the leash is broken, the leash
     * hitch is removed.</p>
     */
    public static final Key<Value<Entity>> LEASH_HOLDER = Keys.key(ResourceKey.sponge("leash_holder"), Entity.class);

    /**
     * The amount of light that emitted by a {@link BlockState}.
     * Readonly
     */
    public static final Key<Value<Integer>> LIGHT_EMISSION = Keys.key(ResourceKey.sponge("light_emission"), Integer.class);

    /**
     * A {@link ServerPlayer}'s client language.
     */
    public static final Key<Value<Locale>> LOCALE = Keys.key(ResourceKey.sponge("locale"), Locale.class);

    /**
     * The token used to lock a {@link CarrierBlockEntity}. Or the token on an {@link ItemStack} to unlock it.
     */
    public static final Key<Value<String>> LOCK_TOKEN = Keys.key(ResourceKey.sponge("lock_token"), String.class);

    /**
     * A lodestone location, used with {@code ItemTypes#COMPASS}.
     */
    public static final Key<Value<ServerLocation>> LODESTONE = Keys.key(ResourceKey.sponge("lodestone"), ServerLocation.class);

    /**
     * Whether to remove the {@link #LODESTONE target location} when the {@code BlockTypes#LODESTONE} at that location is removed.
     */
    public static final Key<Value<Boolean>> LODESTONE_TRACKED = Keys.key(ResourceKey.sponge("lodestone_tracked"), Boolean.class);

    /**
     * The displayed description ("lore") text of an {@link ItemStack}.
     *
     * <p>The lore text is usually displayed when the player hovers his cursor
     * over the stack. For the contents of a book see {@link #PAGES}
     * instead.</p>
     */
    public static final Key<ListValue<Component>> LORE = Keys.listKey(ResourceKey.sponge("lore"), Component.class);

    /**
     * Represents the {@link Key} for the {@link MapCanvas} of a map
     * for a {@link MapInfo}.
     * This contains the colors displayed on a map.
     *
     */
    public static final Key<Value<MapCanvas>> MAP_CANVAS = Keys.key(ResourceKey.sponge("map_canvas"), MapCanvas.class);

    /**
     * Represents the {@link Key} for the Set of {@link MapDecoration}s
     * for a {@link MapInfo}.
     *
     */
    public static final Key<SetValue<MapDecoration>> MAP_DECORATIONS = Keys.setKey(ResourceKey.sponge("map_decorations"), MapDecoration.class);

    /**
     * Represents the {@link Key} for the {@link MapInfo}
     * of an {@link ItemStack} of type {@code ItemTypes#FILLED_MAP}.
     * <p>
     * <b>Can be null if the ItemStack was made by a plugin and hasn't been offered a MapInfo yet.</b>
     */
    public static final Key<Value<MapInfo>> MAP_INFO = Keys.key(ResourceKey.sponge("map_info"), MapInfo.class);

    /**
     * Represents the {@link Key} for the centre x and z of where a
     * {@link MapInfo} represents.
     * This will be automatically centralised correctly.
     */
    public static final Key<Value<Vector2i>> MAP_LOCATION = Keys.key(ResourceKey.sponge("map_location"), Vector2i.class);

    /**
     * Represents the {@link Key} for whether a map updates from players
     * for a {@link MapInfo}.
     * By default this is false.
     * Can be used in combination with {@link Keys#MAP_CANVAS} to create
     * custom static map.
     * See <a href="https://minecraft.wiki/w/Map#Locking">Minecraft Wiki - Map Locking</a>
     */
    public static final Key<Value<Boolean>> MAP_LOCKED = Keys.key(ResourceKey.sponge("map_locked"), Boolean.class);

    /**
     * Represents the {@link Key} for the scale of a map
     * for a {@link MapInfo}.
     * @see <a href="https://minecraft.wiki/w/Map#Zoom_details">Minecraft Wiki - Zoom Details</a>
     */
    public static final Key<Value<Integer>> MAP_SCALE = Keys.key(ResourceKey.sponge("map_scale"), Integer.class);

    /**
     * Represents the {@link Key} for whether a {@link MapInfo}
     * tracks player positions.
     */
    public static final Key<Value<Boolean>> MAP_TRACKS_PLAYERS = Keys.key(ResourceKey.sponge("map_tracks_players"), Boolean.class);

    /**
     * Represents the {@link Key} for whether a {@link MapInfo} can track
     * a player from anywhere in the world.
     */
    public static final Key<Value<Boolean>> MAP_UNLIMITED_TRACKING = Keys.key(ResourceKey.sponge("map_unlimited_tracking"), Boolean.class);

    /**
     * Represents the {@link Key} for the {@link ResourceKey} of a {@link ServerWorld}.
     * {@link MapInfo}
     */
    public static final Key<Value<ResourceKey>> MAP_WORLD = Keys.key(ResourceKey.sponge("map_world"), ResourceKey.class);

    /**
     * The maximum air supply a {@link Living} may have.
     *
     * <p>For the current amount of air, check {@link #REMAINING_AIR}.</p>
     */
    public static final Key<Value<Integer>> MAX_AIR = Keys.key(ResourceKey.sponge("max_air"), Integer.class);

    /**
     * The maximum durability of an {@link ItemStack}. {@link #ITEM_DURABILITY}
     */
    public static final Key<Value<Integer>> MAX_DURABILITY = Keys.key(ResourceKey.sponge("max_durability"), Integer.class);

    /**
     * The maximum exhuastion of a {@link Humanoid}. Readonly.
     *
     * @see Keys#EXHAUSTION
     */
    public static final Key<Value<Double>> MAX_EXHAUSTION = Keys.key(ResourceKey.sponge("max_exhaustion"), Double.class);

    /**
     * The maximum food level of a {@link Humanoid}. Readonly.
     *
     * @see Keys#FOOD_LEVEL
     */
    public static final Key<Value<Integer>> MAX_FOOD_LEVEL = Keys.key(ResourceKey.sponge("max_food_level"), Integer.class);

    /**
     * The frozen time after which an {@link Entity} is completely frozen. Readonly.
     *
     * @see Keys#FROZEN_TIME
     */
    public static final Key<Value<Ticks>> MAX_FROZEN_TIME = Keys.key(ResourceKey.sponge("max_frozen_time"), Ticks.class);

    /**
     * The max growth stage of a {@link BlockState}.
     * e.g. {@code BlockTypes#CACTUS} or {@code BlockTypes#WHEAT} etc.
     * Readonly
     */
    public static final Key<Value<Integer>> MAX_GROWTH_STAGE = Keys.key(ResourceKey.sponge("max_growth_stage"), Integer.class);

    /**
     * The maximum health of a {@link Living}.
     *
     * <p>The maximum health set here may affect the attribute increasing
     * health points. The base health should be minded that it may be lower
     * than the total maximum health of the entity.</p>
     */
    public static final Key<Value<Double>> MAX_HEALTH = Keys.key(ResourceKey.sponge("max_health"), Double.class);

    /**
     * The maximum number of entities tracked by a {@code MobSpawner} or {@code TrialSpawner}
     * <p>A spawner will not spawn entities if there are more
     * entities tracked than this value permits.</p>
     */
    public static final Key<Value<Integer>> MAX_NEARBY_ENTITIES = Keys.key(ResourceKey.sponge("max_nearby_entities"), Integer.class);

    /**
     * The maximum saturation of a {@link Humanoid}. Readonly.
     *
     * @see Keys#SATURATION
     */
    public static final Key<Value<Double>> MAX_SATURATION = Keys.key(ResourceKey.sponge("max_saturation"), Double.class);

    /**
     * The maximum amount of ticks between two
     * batches of entities spawned by a {@code MobSpawner} or {@code TrialSpawner}
     */
    public static final Key<Value<Ticks>> MAX_SPAWN_DELAY = Keys.key(ResourceKey.sponge("max_spawn_delay"), Ticks.class);

    /**
     * The maximum stack size of slots in an inventory. For most vanilla inventories this is 64.
     * Readonly
     */
    public static final Key<Value<Integer>> MAX_STACK_SIZE = Keys.key(ResourceKey.sponge("max_stack_size"), Integer.class);

    /**
     * The minimum amount of ticks between two
     * batches of entities spawned by a {@code MobSpawner} or {@code TrialSpawner}
     */
    public static final Key<Value<Ticks>> MIN_SPAWN_DELAY = Keys.key(ResourceKey.sponge("min_spawn_delay"), Ticks.class);

    /**
     * Location of the resource pack model for an {@link ItemStack}.
     *
     * @see <a href="https://minecraft.wiki/w/Model">Model</a>
     */
    public static final Key<Value<ResourceKey>> MODEL = Keys.key(ResourceKey.sponge("model"), ResourceKey.class);

    /**
     * The moisture value of a {@code BlockTypes#FARMLAND} {@link BlockState}.
     */
    public static final Key<Value<Integer>> MOISTURE = Keys.key(ResourceKey.sponge("moisture"), Integer.class);

    /**
     * The type of {@link MusicDisc} an {@link ItemStack} holds.
     */
    public static final Key<Value<MusicDisc>> MUSIC_DISC = Keys.key(ResourceKey.sponge("music_disc"), MusicDisc.class);

    /**
     * The settings for entities that can naturally spawn in a {@link Biome}.
     * <p>See {@link #SPAWN_CHANCE} for the spawn chance during world generation</p>
     * Readonly
     */
    public static final Key<MapValue<EntityCategory, List<NaturalSpawner>>> NATURAL_SPAWNERS = Keys.mapKey(ResourceKey.sponge("natural_spawners"), TypeToken.get(EntityCategory.class), new TypeToken<List<NaturalSpawner>>() {});

    /**
     * The cost settings for {@link #NATURAL_SPAWNERS} in a {@link Biome}.
     * <p>This is an alternative to mob-cap</p>
     * Readonly
     */
    public static final Key<MapValue<EntityType<?>, NaturalSpawnCost>> NATURAL_SPAWNER_COST = Keys.mapKey(ResourceKey.sponge("natural_spawner_cost"), new TypeToken<EntityType<?>>() {}, TypeToken.get(NaturalSpawnCost.class));

    /**
     * Whether a {@link WorldType} is considered natural.
     * <p>Natural worlds allow
     * sleeping in beds and setting the respawn point,
     * {@code BlockTypes#NETHER_PORTAL} portals to spawn {@code ZombifiedPiglin} and
     * {@code ItemTypes#COMPASS} to work</p>
     * Readonly
     */
    public static final Key<Value<Boolean>> NATURAL_WORLD_TYPE = Keys.key(ResourceKey.sponge("natural_world_type"), Boolean.class);

    /**
     * The next entity that will be spawned by a {@code MobSpawner} or {@code TrialSpawner}
     *
     * <p>Normally the entities to be spawned are determined by a random value
     * applied to the {@link #SPAWNABLE_ENTITIES} weighted collection. If this
     * value exists, it will override the random spawn with a definite one.</p>
     */
    public static final Key<Value<EntityArchetype>> NEXT_ENTITY_TO_SPAWN = Keys.key(ResourceKey.sponge("next_entity_to_spawn"), EntityArchetype.class);

    /**
     * The pitch of a {@code BlockTypes#NOTE_BLOCK} {@link BlockState}.
     */
    public static final Key<Value<NotePitch>> NOTE_PITCH = Keys.key(ResourceKey.sponge("note_pitch"), NotePitch.class);

    /**
     * The sound played by a {@code ItemTypes#PLAYER_HEAD} {@link ItemStack} on a {@code BlockTypes#NOTE_BLOCK}.
     * Value is the key of a {@link SoundType}.
     */
    public static final Key<Value<ResourceKey>> NOTE_BLOCK_SOUND = Keys.key(ResourceKey.sponge("note_block_sound"), ResourceKey.class);

    /**
     * The notifier, usually of an {@link Entity}. It is up to the implementation to define.
     */
    public static final Key<Value<UUID>> NOTIFIER = Keys.key(ResourceKey.sponge("notifier"), UUID.class);

    /**
     * Whether an {@link Entity} is currently considered to be on the ground.
     * Readonly
     */
    public static final Key<Value<Boolean>> ON_GROUND = Keys.key(ResourceKey.sponge("on_ground"), Boolean.class);

    /**
     * The owner of a {@code Ownable}.
     */
    public static final Key<Value<UUID>> OWNER = Keys.key(ResourceKey.sponge("owner"), UUID.class);

    /**
     * The content of a {@code ItemTypes#WRITTEN_BOOK} {@link ItemStack}.
     *
     * <p>Use {@link Keys#PLAIN_PAGES} if you wish to inspect the contents
     * of a {@code ItemTypes#WRITABLE_BOOK}.</p>
     */
    public static final Key<ListValue<Component>> PAGES = Keys.listKey(ResourceKey.sponge("pages"), Component.class);

    /**
     * The entities that act as passengers for an {@link Entity}.
     *
     * <p>For example, a {@link Player} riding on a {@code Horse} or a
     * {@code Pig} would be considered its passenger.</p>
     */
    public static final Key<ListValue<Entity>> PASSENGERS = Keys.listKey(ResourceKey.sponge("passengers"), Entity.class);

    /**
     * Whether spawn logic is performed on a world of a {@link World} or {@link ServerWorldProperties}
     * See {@link ServerWorldProperties#performsSpawnLogic()}.
     * Readonly
     */
    public static final Key<Value<Boolean>> PERFORM_SPAWN_LOGIC = Keys.key(ResourceKey.sponge("perform_spawn_logic"), Boolean.class);

    /**
     * The pickup delay (in ticks) of an {@link org.spongepowered.api.entity.Item}.
     */
    public static final Key<Value<Ticks>> PICKUP_DELAY = Keys.key(ResourceKey.sponge("pickup_delay"), Ticks.class);

    /**
     * Whether a {@link WorldType} is safe for {@code Piglin} to not transform
     * into {@code ZombifiedPiglin} over time in a {@link ServerWorld world} of that type
     * Readonly
     */
    public static final Key<Value<Boolean>> PIGLIN_SAFE = Keys.key(ResourceKey.sponge("piglin_safe"), Boolean.class);

    /**
     * The block types an {@link ItemStack} may be placed on.
     */
    public static final Key<SetValue<BlockType>> PLACEABLE_BLOCK_TYPES = Keys.setKey(ResourceKey.sponge("placeable_block_types"), BlockType.class);

    /**
     * The content of a {@code ItemTypes#WRITABLE_BOOK} {@link ItemStack}.
     *
     * <p>Use {@link Keys#PAGES} if you wish to get the contents of a
     * {@code ItemTypes#WRITTEN_BOOK}</p>
     */
    public static final Key<ListValue<String>> PLAIN_PAGES = Keys.listKey(ResourceKey.sponge("plain_pages"), String.class);

    /**
     * The plugin that created an {@link Inventory}
     */
    public static final Key<Value<PluginContainer>> PLUGIN_CONTAINER = Keys.key(ResourceKey.sponge("plugin_container"), PluginContainer.class);

    /**
     * The pore sides of a {@code BlockTypes#BROWN_MUSHROOM_BLOCK} or
     * {@code BlockTypes#RED_MUSHROOM_BLOCK} {@link BlockState}.
     * See {@link #HAS_PORES_UP}, {@link #HAS_PORES_DOWN}, {@link #HAS_PORES_NORTH}, {@link #HAS_PORES_EAST}, {@link #HAS_PORES_SOUTH}, {@link #HAS_PORES_WEST}.
     */
    public static final Key<SetValue<Direction>> PORES = Keys.setKey(ResourceKey.sponge("pores"), Direction.class);

    /**
     * The {@link PortalLogic} an {@link Entity} is currently in.
     */
    public static final Key<Value<PortalLogic>> PORTAL_LOGIC = Keys.key(ResourceKey.sponge("portal"), PortalLogic.class);

    /**
     * The {@link Portal} an {@link Entity} is currently in.
     * <p>To modify this set the {@link #PORTAL_LOGIC} to use instead</p>
     * Readonly
     */
    public static final Key<Value<Portal>> PORTAL = Keys.key(ResourceKey.sponge("portal"), Portal.class);

    /**
     * The potion effects that are present on an {@link Entity}
     * <p>or applied by an {@code AreaEffectCloud} or {@code ArrowLike}</p>
     * <p>or stored on an {@link ItemStack}.</p>
     */
    public static final Key<ListValue<PotionEffect>> POTION_EFFECTS = Keys.listKey(ResourceKey.sponge("potion_effects"), PotionEffect.class);

    /**
     * The potion type of an {@link ItemStack}.
     */
    public static final Key<Value<PotionType>> POTION_TYPE = Keys.key(ResourceKey.sponge("potion_type"), PotionType.class);

    /**
     * The signal power of a {@link BlockState}.
     *
     * <p>Applies to blocks that may emit a Redstone signal of variable
     * strength, such as {@code BlockTypes#REDSTONE_WIRE},
     * {@code BlockTypes#DAYLIGHT_DETECTOR},
     * {@code BlockTypes#LIGHT_WEIGHTED_PRESSURE_PLATE} etc.</p>
     */
    public static final Key<Value<Integer>> POWER = Keys.key(ResourceKey.sponge("power"), Integer.class);

    /**
     * The default {@link Precipitation} type of a {@link Biome}. Readonly.
     */
    public static final Key<Value<Precipitation>> PRECIPITATION = Keys.key(ResourceKey.sponge("precipitation"), Precipitation.class);

    /**
     * Whether a {@link Biome} has {@link Precipitation}. Readonly.
     */
    public static final Key<Value<Boolean>> HAS_PRECIPITATION = Keys.key(ResourceKey.sponge("has_precipitation"), Boolean.class);

    /**
     * The previous {@link GameMode} of a {@link ServerPlayer}. Readonly.
     */
    public static final Key<Value<GameMode>> PREVIOUS_GAME_MODE = Keys.key(ResourceKey.sponge("previous_game_mode"), GameMode.class);

    /**
     * The "puffiness" state of a {@code Pufferfish}, ranges from 0 to 2 per
     * the <a href="https://minecraft.wiki/w/Pufferfish#Entity_data">Minecraft Wiki</a>.
     */
    public static final Key<Value<Integer>> PUFFER_FISH_PUFFINESS_STATE = Keys.key(ResourceKey.sponge("puffer_fish_size"), Integer.class);

    /**
     * Whether pvp combat is enabled in a world of a {@link World} or {@link ServerWorldProperties}
     * Readonly
     */
    public static final Key<Value<Boolean>> PVP = Keys.key(ResourceKey.sponge("pvp"), Boolean.class);

    /**
     * The wave number of a raid a {@link Raider} is in.
     * Readonly but mutable
     */
    public static final Key<Value<RaidWave>> RAID_WAVE = Keys.key(ResourceKey.sponge("raid_wave"), RaidWave.class);

    /**
     * The redstone delay on a {@code BlockTypes#REPEATER} {@link BlockState}.
     */
    public static final Key<Value<Integer>> REDSTONE_DELAY = Keys.key(ResourceKey.sponge("redstone_delay"), Integer.class);

    /**
     * The amount of air a {@link Living} has left.
     */
    public static final Key<Value<Integer>> REMAINING_AIR = Keys.key(ResourceKey.sponge("remaining_air"), Integer.class);

    /**
     * Represents the {@link Key} for the remaining number of ticks to pass
     * before another attempt to spawn entities is made by a {@code MobSpawner}
     * or {@code TrialSpawner}
     */
    public static final Key<Value<Ticks>> REMAINING_SPAWN_DELAY = Keys.key(ResourceKey.sponge("remaining_spawn_delay"), Ticks.class);

    /**
     * The additional experience cost required to modify an {@link ItemStack} in an {@code BlockTypes#ANVIL}.
     */
    public static final Key<Value<Integer>> REPAIR_COST = Keys.key(ResourceKey.sponge("repair_cost"), Integer.class);

    /**
     * The amount of food a food {@link ItemStack} restores when eaten.
     */
    public static final Key<Value<Integer>> REPLENISHED_FOOD = Keys.key(ResourceKey.sponge("replenished_food"), Integer.class);

    /**
     * The amount of saturation a food {@link ItemStack} provides when eaten.
     */
    public static final Key<Value<Double>> REPLENISHED_SATURATION = Keys.key(ResourceKey.sponge("replenished_saturation"), Double.class);

    /**
     * The {@code InstrumentType} of a {@link BlockState} when placed under a {@code BlockTypes#NOTE_BLOCK}.
     * Readonly
     */
    public static final Key<Value<InstrumentType>> REPRESENTED_INSTRUMENT = Keys.key(ResourceKey.sponge("represented_instrument"), InstrumentType.class);

    /**
     * How close a {@link Player} has to be around the {@code MobSpawner}
     * in order for it to attempt to spawn entities.
     */
    public static final Key<Value<Double>> REQUIRED_PLAYER_RANGE = Keys.key(ResourceKey.sponge("required_player_range"), Double.class);

    /**
     * Whether a {@link WorldType} allows using {@code BlockTypes#RESPAWN_ANCHOR}s.
     * TODO check if true
     * <p>When respawn anchor usage is not allowed they will instead explode in a {@link ServerWorld world} of that type.</p>
     * <p>Also see {@link #BEDS_USABLE}</p>
     * Readonly
     */
    public static final Key<Value<Boolean>> RESPAWN_ANCHOR_USABLE = Keys.key(ResourceKey.sponge("respawn_anchor_usable"), Boolean.class);

    /**
     * The spawn locations a {@link Player}
     * may have for various worlds based on {@link UUID} of the world.
     */
    public static final Key<MapValue<ResourceKey, RespawnLocation>> RESPAWN_LOCATIONS = Keys.mapKey(ResourceKey.sponge("respawn_locations"), ResourceKey.class, RespawnLocation.class);

    /**
     * The current saturation of a {@link Player}.
     *
     * <p>When the saturation level reaches 0, the food level is usually
     * diminished such that the food level is decreased by 1, then
     * saturation is reset to the maximum value. This type of effect occurs
     * over time and can be modified by movements and actions performed by the
     * {@link Player}.</p>
     */
    public static final Key<Value<Double>> SATURATION = Keys.key(ResourceKey.sponge("saturation"), Double.class);

    /**
     * The "scale" for the size of an {@link Entity}.
     *
     * <p>Together with {@link #BASE_SIZE} and {@link #HEIGHT} this defines the size of an {@link Entity}.</p>
     */
    public static final Key<Value<Double>> SCALE = Keys.key(ResourceKey.sponge("scale"), Double.class);

    /**
     * The scoreboard tags applied to an {@link Entity}.
     *
     * @see <a href="https://minecraft.wiki/w/Scoreboard#Tags">
     * https://minecraft.wiki/w/Scoreboard#Tags</a>
     */
    public static final Key<SetValue<String>> SCOREBOARD_TAGS = Keys.setKey(ResourceKey.sponge("scoreboard_tags"), String.class);

    /**
     * Whether a {@link WorldType} is considered scorching hot.
     * <p>Affects {@code BlockTypes#WATER}, {@code BlockTypes#WET_SPONGE} and flow of {@code FluidTypes#FLOWING_LAVA}</p>
     * Readonly
     */
    public static final Key<Value<Boolean>> SCORCHING = Keys.key(ResourceKey.sponge("scorching"), Boolean.class);

    /**
     * The seed of a {@link World}
     */
    public static final Key<Value<Long>> SEED = Keys.key(ResourceKey.sponge("structure_seed"), Long.class);

    /**
     * The {@link SerializationBehavior} of a {@link World} or {@link ServerWorldProperties}
     * Readonly
     */
    public static final Key<Value<SerializationBehavior>> SERIALIZATION_BEHAVIOR = Keys.key(ResourceKey.sponge("serialization_behavior"), SerializationBehavior.class);

    /**
     * The {@link SoundType} played when removing an equipped {@link ItemStack} using shears.
     */
    public static final Key<Value<SoundType>> SHEARING_SOUND = Keys.key(ResourceKey.sponge("shearing_sound"), SoundType.class);

    /**
     * The sound played when blocking an attack with a shield-like {@link ItemStack}.
     */
    public static final Key<Value<SoundType>> SHIELD_BLOCK_SOUND = Keys.key(ResourceKey.sponge("shield_block_sound"), SoundType.class);

    /**
     * The amount of {@link Ticks} player must use this shield-like {@link ItemStack} for to block attacks successfully.
     */
    public static final Key<Value<Ticks>> SHIELD_DEPLOY_TICKS = Keys.key(ResourceKey.sponge("shield_deploy_ticks"), Ticks.class);

    /**
     * The sound played when a shield-like {@link ItemStack} is disabled.
     */
    public static final Key<Value<SoundType>> SHIELD_DISABLE_SOUND = Keys.key(ResourceKey.sponge("shield_disable_sound"), SoundType.class);

    /**
     * The shooter of a {@link Projectile}.
     */
    public static final Key<Value<ProjectileSource>> SHOOTER = Keys.key(ResourceKey.sponge("shooter"), ProjectileSource.class);

    /**
     * The parts of a {@link ServerPlayer} skin that should be displayed.
     *
     * <p>This is a read-only value, set by the client.</p>
     */
    public static final Key<SetValue<SkinPart>> SKIN_PARTS = Keys.setKey(ResourceKey.sponge("skin_parts"), SkinPart.class);

    /**
     * The skin of a {@link Humanoid} or {@link ServerPlayer}.
     *
     * <p>Usable with {@link ProfileProperty#TEXTURES}</p>
     */
    public static final Key<Value<ProfileProperty>> SKIN_PROFILE_PROPERTY = Keys.key(ResourceKey.sponge("skin_profile_property"), ProfileProperty.class);

    /**
     * The color of the sky in a {@link Biome}.
     * Readonly
     */
    public static final Key<Value<Color>> SKY_COLOR = Keys.key(ResourceKey.sponge("sky_color"), Color.class);

    /**
     * The sleep timer of a {@link Player}.
     */
    public static final Key<Value<Integer>> SLEEP_TIMER = Keys.key(ResourceKey.sponge("sleep_timer"), Integer.class);

    /**
     * The index of a {@link Slot} in an {@link Inventory}
     * Readonly
     */
    public static final Key<Value<Integer>> SLOT_INDEX = Keys.key(ResourceKey.sponge("slot_index"), Integer.class);

    /**
     * The position of a {@link Slot} within a {@link GridInventory}.
     * Readonly
     */
    public static final Key<Value<Vector2i>> SLOT_POSITION = Keys.key(ResourceKey.sponge("slot_position"), Vector2i.class);

    /**
     * The side of a particular {@link Slot}, for use in querying "sided inventories".
     * Readonly
     */
    public static final Key<Value<Direction>> SLOT_SIDE = Keys.key(ResourceKey.sponge("slot_side"), Direction.class);

    /**
     * The list of {@link EntityArchetype}s able to be spawned by a {@code MobSpawner} or {@code TrialSpawner}
     */
    public static final Key<WeightedCollectionValue<EntityArchetype>> SPAWNABLE_ENTITIES = Keys.weightedKey(ResourceKey.sponge("spawnable_entities"), EntityArchetype.class);

    /**
     * The chance for an entity to spawn in a {@link Biome} during world generation.
     * <p>Must be between 0 and 1</p>
     * <p>Also see {@link #NATURAL_SPAWNERS}</p>
     * Readonly
     */
    public static final Key<Value<Double>> SPAWN_CHANCE = Keys.key(ResourceKey.sponge("spawn_chance"), Double.class);

    /**
     * How many entities a {@code MobSpawner} spawns at once.
     */
    public static final Key<Value<Integer>> SPAWN_COUNT = Keys.key(ResourceKey.sponge("spawn_count"), Integer.class);

    /**
     * The light level needed to block monster spawning in a {@link WorldType}.
     */
    public static final Key<Value<Integer>> SPAWN_LIGHT_LIMIT = Keys.key(ResourceKey.sponge("spawn_light_limit"), Integer.class);

    /**
     * The light level range needed to block monster spawning in a {@link WorldType}
     */
    public static final Key<Value<Range<Integer>>> SPAWN_LIGHT_RANGE = Keys.key(ResourceKey.sponge("spawn_light_range"), new TypeToken<Range<Integer>>() {});

    /**
     * The spawn position in a world of a {@link World} or {@link WorldProperties}
     * Readonly
     */
    public static final Key<Value<Vector3i>> SPAWN_POSITION = Keys.key(ResourceKey.sponge("spawn_position"), Vector3i.class);

    /**
     * How far away from the {@code MobSpawner} or {@code TrialSpawner}
     * the entities spawned by it may appear.
     */
    public static final Key<Value<Double>> SPAWN_RANGE = Keys.key(ResourceKey.sponge("spawn_range"), Double.class);

    /**
     * The {@link Entity target} of the spectator camera of a {@link Player}.
     */
    public static final Key<Value<Entity>> SPECTATOR_TARGET = Keys.key(ResourceKey.sponge("spectator_target"), Entity.class);

    /**
     * The {@link Statistic}s of a {@link Player}.
     */
    public static final Key<MapValue<Statistic, Long>> STATISTICS = Keys.mapKey(ResourceKey.sponge("statistics"), Statistic.class, Long.class);

    /**
     * The enchantments stored on an {@link ItemStack}.
     *
     * <p>Stored enchantments are meant to be transferred. Usually this key
     * applies to {@code ItemTypes#ENCHANTED_BOOK} {@link ItemStack}s. Enchantments
     * affecting the item stack are retrieved via {@link #APPLIED_ENCHANTMENTS}
     * instead.</p>
     */
    public static final Key<ListValue<Enchantment>> STORED_ENCHANTMENTS = Keys.listKey(ResourceKey.sponge("stored_enchantments"), Enchantment.class);

    /**
     * The amount of "stuck arrows" in a {@link Living}.
     */
    public static final Key<Value<Integer>> STUCK_ARROWS = Keys.key(ResourceKey.sponge("stuck_arrows"), Integer.class);

    /**
     * Whether a {@link BlockState} is suspended.
     */
    public static final Key<Value<Boolean>> SUSPENDED = Keys.key(ResourceKey.sponge("suspended"), Boolean.class);

    /**
     * The swiftness of an {@link Entity} e.g. {@code Minecart}s.
     * <p>This is equivalent to the magnitude of the {@link #VELOCITY} vector</p>
     */
    public static final Key<Value<Double>> SWIFTNESS = Keys.key(ResourceKey.sponge("swiftness"), Double.class);

    /**
     * The targeted entity either by an {@link Agent} and it's
     * {@link GoalExecutorTypes#TARGET} selector or by a {@code FishingBobber} or {@code ShulkerBullet}.
     */
    public static final Key<Value<Entity>> TARGET_ENTITY = Keys.key(ResourceKey.sponge("target_entity"), Entity.class);

    /**
     * A target block position.
     * e.g. A {@code Patroller}'s patrol target,
     * the travel position of a {@code Turtle},
     * the exit portal position of a {@code EndGateway} or
     * an {@code EndCrystal}'s beam target.
     */
    public static final Key<Value<Vector3i>> TARGET_POSITION = Keys.key(ResourceKey.sponge("target_position"), Vector3i.class);

    /**
     * The {@link TemperatureModifier} of a {@link Biome}.
     * Readonly
     */
    public static final Key<Value<TemperatureModifier>> TEMPERATURE_MODIFIER = Keys.key(ResourceKey.sponge("temperature_modifier"), TemperatureModifier.class);

    /**
     * The background opacity of a {@code TextDisplay}. 0 to 255
     */
    public static final Key<Value<Byte>> TEXT_BACKGROUND_OPACITY = Keys.key(ResourceKey.sponge("text_background_opacity"), Byte.class);

    /**
     * The remaining fuse time in ticks of a {@link FusedExplosive}.
     * This value may be set to an arbitrary value
     * if the explosive is not primed.
     */
    public static final Key<Value<Ticks>> TICKS_REMAINING = Keys.key(ResourceKey.sponge("ticks_remaining"), Ticks.class);

    /**
     * The {@link #ITEM_DURABILITY} damage an {@link ItemStack} tool takes per block.
     */
    public static final Key<Value<Integer>> TOOL_DAMAGE_PER_BLOCK = Keys.key(ResourceKey.sponge("tool_damage_per_block"), Integer.class);

    /**
     * For a given {@link ResourceKey}, the textures for the tooltip of an {@link ItemStack} will be looked up from the following locations in the
     * active resource packs:
     *
     * <p>Background: {@literal /assets/<namespace>/textures/gui/sprites/tooltip/<id>_background}
     * <p>Frame: {@literal /assets/<namespace>/textures/gui/sprites/tooltip/<id>_frame}
     */
    public static final Key<Value<ResourceKey>> TOOLTIP_STYLE = Keys.key(ResourceKey.sponge("tooltip_style"), ResourceKey.class);

    /**
     * The {@link TradeOffer}s offered by a {@link Merchant} or a {@link org.spongepowered.api.item.inventory.type.ViewableInventory.Custom}
     */
    public static final Key<ListValue<TradeOffer>> TRADE_OFFERS = Keys.listKey(ResourceKey.sponge("trade_offers"), TradeOffer.class);

    /**
     * Whether an {@link Entity} is transient.
     * This prevents the entity from being saved to disk.
     * The rules for this are as follows...
     *   If the entity type says that it isn't transient then this key is readonly.
     *   If the entity type says that it is transient, then this key dictates the current state.
     */
    public static final Key<Value<Boolean>> TRANSIENT = Keys.key(ResourceKey.sponge("transient"), Boolean.class);

    /**
     * The {@link UUID} of a custom inventory.
     */
    public static final Key<Value<UUID>> UNIQUE_ID = Keys.key(ResourceKey.sponge("unique_id"), UUID.class);

    /**
     * Whether a {@code BlockTypes#TNT} {@link BlockState} is unstable.
     */
    public static final Key<Value<Boolean>> UNSTABLE = Keys.key(ResourceKey.sponge("unstable"), Boolean.class);

    /**
     * Whether a {@code BlockTypes#POINTED_DRIPSTONE} is facing up or down.
     *
     * <p>Only supports {@link Direction#UP} or {@link Direction#DOWN}</p>
     */
    public static final Key<Value<Direction>> UP_OR_DOWN = Keys.key(ResourceKey.sponge("up_or_down"), Direction.class);

    /**
     * Whether changes to {@link Keys#SKIN_PROFILE_PROPERTY} should
     * be reflected in an entity's {@link GameProfile}.
     */
    public static final Key<Value<Boolean>> UPDATE_GAME_PROFILE = Keys.key(ResourceKey.sponge("update_game_profile"), Boolean.class);

    /**
     * The {@link VanishState} of an {@link Entity}.
     *
     * <p>The presence of a vanished entity will not be made known to a client;
     * no packets pertaining to this entity are sent. Client-side, this entity
     * will cease to exist. Server-side it may still be targeted by hostile
     * entities or collide with other entities.</p>
     *
     * <p>Vanishing an {@link Entity} ridden by other entities (see
     * {@link #PASSENGERS} will cause problems.</p>
     */
    public static final Key<Value<VanishState>> VANISH_STATE = Keys.key(ResourceKey.sponge("vanish"), VanishState.class);

    /**
     * The vehicle an {@link Entity} is riding.
     *
     * <p>Vehicles may be nested as a vehicle might itself ride another entity.
     * To get the vehicle on bottom, use {@link Keys#BASE_VEHICLE}.</p>
     */
    public static final Key<Value<Entity>> VEHICLE = Keys.key(ResourceKey.sponge("vehicle"), Entity.class);

    /**
     * The velocity of an {@link Entity}.
     */
    public static final Key<Value<Vector3d>> VELOCITY = Keys.key(ResourceKey.sponge("velocity"), Vector3d.class);

    /**
     * The client view distance of a {@link ServerPlayer}
     * <p>or the view distance in a world of a {@link World} or {@link ServerWorldProperties}</p>
     *
     * <p>This value represents the radius (around the player) in
     * unit chunks.</p>
     * Readonly
     */
    public static final Key<Value<Integer>> VIEW_DISTANCE = Keys.key(ResourceKey.sponge("view_distance"), Integer.class);

    /**
     * The base speed at which a {@link Player} or {@link Living} walks.
     */
    public static final Key<Value<Double>> WALKING_SPEED = Keys.key(ResourceKey.sponge("walking_speed"), Double.class);

    /**
     * The color of water in a {@link Biome}.
     * Readonly
     */
    public static final Key<Value<Color>> WATER_COLOR = Keys.key(ResourceKey.sponge("water_color"), Color.class);

    /**
     * The color of water fog in a {@link Biome}.
     * Readonly
     */
    public static final Key<Value<Color>> WATER_FOG_COLOR = Keys.key(ResourceKey.sponge("water_fog_color"), Color.class);

    /**
     * The {@link #ITEM_DURABILITY} damage an {@link ItemStack} takes per attack.
     */
    public static final Key<Value<Integer>> WEAPON_DAMAGE_PER_ATTACK = Keys.key(ResourceKey.sponge("weapon_damage_per_attack"), Integer.class);

    /**
     * The weather of a {@link ServerWorldProperties}.
     */
    public static final Key<Value<Weather>> WEATHER = Keys.key(ResourceKey.sponge("weather"), Weather.class);

    /**
     * The {@link WorldArchetype} of a {@link World} or {@link ServerWorldProperties}
     * Readonly
     */
    public static final Key<Value<WorldArchetype>> WORLD_ARCHETYPE = Keys.key(ResourceKey.sponge("world_archetype"), WorldArchetype.class);

    /**
     * The {@link WorldArchetypeType} of a {@link World} or {@link ServerWorldProperties}
     * Readonly
     */
    public static final Key<Value<WorldArchetypeType>> WORLD_ARCHETYPE_TYPE = Keys.key(ResourceKey.sponge("world_archetype_type"), WorldArchetypeType.class);

    /**
     * The world border of {@link WorldProperties}
     * Readonly
     */
    public static final Key<Value<WorldBorder>> WORLD_BORDER = Keys.key(ResourceKey.sponge("world_border"), WorldBorder.class);

    /**
     * The difficulty of a {@link World} or {@link WorldProperties}
     * Readonly
     */
    public static final Key<Value<Difficulty>> WORLD_DIFFICULTY = Keys.key(ResourceKey.sponge("world_difficulty"), Difficulty.class);

    /**
     * The minimum {@code Y} coordinate of a {@link WorldType}
     * <p>Blocks cannot exist at a lower {@code Y} value in a {@link ServerWorld} of that type</p>
     * <p>In vanilla this is a multiple of 16 between -2032 and 2016</p>
     * <p>Also see {@link #WORLD_HEIGHT}</p>
     * Readonly
     */
    public static final Key<Value<Integer>> WORLD_FLOOR = Keys.key(ResourceKey.sponge("world_floor"), Integer.class);

    /**
     * The world generation config of a {@link ServerWorldProperties}
     * Readonly
     */
    public static final Key<Value<WorldGenerationConfig>> WORLD_GEN_CONFIG = Keys.key(ResourceKey.sponge("world_gen_config"), WorldGenerationConfig.class);

    /**
     * The height of a {@link WorldType}
     * <p>In vanilla this is a multiple of 16 between 16 and 4064. {@code floor+height} may not be more than 2032</p>
     * <p>Also see {@link #WORLD_FLOOR}</p>
     * Readonly
     */
    public static final Key<Value<Integer>> WORLD_HEIGHT = Keys.key(ResourceKey.sponge("world_floor"), Integer.class);

    /**
     * The logical height of a {@link WorldType}
     * <p>Restricts teleportation via {@code ItemTypes#CHORUS_FRUIT} or {@link PortalLogic portal types}
     * or portal generation
     * to below the logical height.</p>
     * Readonly
     */
    public static final Key<Value<Integer>> WORLD_LOGICAL_HEIGHT = Keys.key(ResourceKey.sponge("world_logical_height"), Integer.class);

    /**
     * The {@link WorldType} of a {@link World} or {@link ServerWorldProperties}
     * Readonly
     */
    public static final Key<Value<WorldType>> WORLD_TYPE = Keys.key(ResourceKey.sponge("world_type"), WorldType.class);

    /**
     * The {@link WorldTypeEffect effect} of a {@link WorldType} that will play for a {@link ServerPlayer player}
     * in a {@link ServerWorld world} of this type.
     * Readonly
     */
    public static final Key<Value<WorldTypeEffect>> WORLD_TYPE_EFFECT = Keys.key(ResourceKey.sponge("world_type_effect"), WorldTypeEffect.class);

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

    private Keys() {
    }
}
