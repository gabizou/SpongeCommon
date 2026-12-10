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
package org.spongepowered.common.data;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.content.block.BlockTypes;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.content.data.type.ArtTypes;
import org.spongepowered.api.content.data.type.BodyParts;
import org.spongepowered.api.content.data.type.CatTypes;
import org.spongepowered.api.content.data.type.DyeColors;
import org.spongepowered.api.content.data.type.FoxTypes;
import org.spongepowered.api.content.data.type.HandTypes;
import org.spongepowered.api.content.data.type.HorseColors;
import org.spongepowered.api.content.data.type.HorseStyles;
import org.spongepowered.api.content.data.type.LlamaTypes;
import org.spongepowered.api.content.data.type.MooshroomTypes;
import org.spongepowered.api.content.data.type.PandaGenes;
import org.spongepowered.api.content.data.type.ParrotTypes;
import org.spongepowered.api.content.data.type.PhantomPhases;
import org.spongepowered.api.content.data.type.ProfessionTypes;
import org.spongepowered.api.content.data.type.RabbitTypes;
import org.spongepowered.api.content.data.type.SpellTypes;
import org.spongepowered.api.content.data.type.TropicalFishShapes;
import org.spongepowered.api.content.data.type.VillagerTypes;
import org.spongepowered.api.content.effect.particle.ParticleEffect;
import org.spongepowered.api.content.effect.particle.ParticleTypes;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.entity.EntityArchetype;
import org.spongepowered.api.entity.EntitySnapshot;
import org.spongepowered.api.content.entity.EntityTypes;
import org.spongepowered.api.content.entity.Mannequin;
import org.spongepowered.api.content.entity.living.ArmorStand;
import org.spongepowered.api.entity.living.Living;
import org.spongepowered.api.content.entity.living.animal.Sheep;
import org.spongepowered.api.content.entity.living.monster.raider.illager.Pillager;
import org.spongepowered.api.content.entity.living.player.gamemode.GameModes;
import org.spongepowered.api.content.item.FireworkEffect;
import org.spongepowered.api.content.item.FireworkShapes;
import org.spongepowered.api.content.item.ItemTypes;
import org.spongepowered.api.item.inventory.ItemStack;
import org.spongepowered.api.item.inventory.ItemStackSnapshot;
import org.spongepowered.api.content.item.inventory.equipment.EquipmentTypes;
import org.spongepowered.api.content.item.merchant.TradeOffer;
import org.spongepowered.api.util.Color;
import org.spongepowered.api.util.Direction;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.api.util.orientation.Orientations;
import org.spongepowered.api.world.DefaultWorldKeys;
import org.spongepowered.api.world.server.ServerLocation;
import org.spongepowered.math.vector.Vector3d;
import org.spongepowered.math.vector.Vector3i;

import java.util.*;
import org.spongepowered.api.content.data.ContentKeys;

public final class EntityDataTest {
    private ServerLocation location;

    @BeforeEach
    public void prepare() {
        this.location = Sponge.server().worldManager().world(DefaultWorldKeys.DEFAULT).get().location(Vector3d.ZERO);
    }

    @Test
    public void testSheep() {
        final Entity sheep = this.location.createEntity(EntityTypes.SHEEP.get());
        final UUID playerId = UUID.randomUUID();

        DataTest.checkGetData(sheep, Keys.AGE, 0);
        DataTest.checkOfferData(sheep, Keys.AGE, 10);

        DataTest.checkOfferData(sheep, ContentKeys.BABY_TICKS, Ticks.ofWallClockSeconds(Sponge.server(), 1));
        DataTest.checkOfferData(sheep, ContentKeys.BABY_TICKS, Ticks.zero());

        DataTest.checkGetData(sheep, Keys.BASE_SIZE, (double) 0.9f);

        DataTest.checkGetData(sheep, ContentKeys.BREEDER, null);
        DataTest.checkOfferData(sheep, ContentKeys.BREEDER, playerId);

        DataTest.checkGetData(sheep, ContentKeys.BREEDING_COOLDOWN, Ticks.zero());
        DataTest.checkOfferData(sheep, ContentKeys.BREEDING_COOLDOWN, Ticks.of(100));

        DataTest.checkGetData(sheep, ContentKeys.CAN_BREED, false);
        DataTest.checkOfferData(sheep, ContentKeys.CAN_BREED, true);

        DataTest.checkGetData(sheep, Keys.CUSTOM_NAME, null);
        DataTest.checkOfferData(sheep, Keys.CUSTOM_NAME, Component.text("A sheep"));

        DataTest.checkGetData(sheep, Keys.DISPLAY_NAME, Component.text("A sheep")
            .hoverEvent(HoverEvent.showEntity(ResourceKey.minecraft("sheep"), sheep.uniqueId(), Component.text("A sheep")))
            .insertion(sheep.uniqueId().toString()));

        DataTest.checkGetData(sheep, Keys.EYE_HEIGHT, (double) 1.235f);
        DataTest.checkGetData(sheep, Keys.EYE_POSITION, this.location.position().add(0, (double) 1.235f, 0));

        DataTest.checkOfferData(sheep, Keys.FIRE_DAMAGE_DELAY, Ticks.of(20000));
        DataTest.checkOfferData(sheep, Keys.FIRE_TICKS, Ticks.of(10));

        DataTest.checkOfferData(sheep, Keys.HEAD_ROTATION, Vector3d.from(0, 90, 0));

        DataTest.checkOfferData(sheep, Keys.INVULNERABILITY_TICKS, Ticks.of(20));

        DataTest.checkOfferData(sheep, Keys.INVULNERABLE, true);
        DataTest.checkOfferData(sheep, Keys.INVULNERABLE, false);

        DataTest.checkOfferData(sheep, Keys.IS_ADULT, false);
        DataTest.checkOfferData(sheep, Keys.IS_ADULT, true);

        DataTest.checkOfferData(sheep, Keys.IS_CUSTOM_NAME_VISIBLE, false);

        DataTest.checkOfferData(sheep, Keys.IS_FLYING, true);
        DataTest.checkOfferData(sheep, Keys.IS_GLOWING, true);
        DataTest.checkOfferData(sheep, Keys.IS_GRAVITY_AFFECTED, false);
        DataTest.checkOfferData(sheep, Keys.IS_PERSISTENT, true);
        DataTest.checkOfferData(sheep, ContentKeys.IS_SHEARED, true);
        DataTest.checkOfferData(sheep, Keys.IS_SILENT, true);
        DataTest.checkGetData(sheep, Keys.IS_WET, false);

        DataTest.checkOfferData(sheep, Keys.MAX_HEALTH, 100.0);
        DataTest.checkOfferData(sheep, Keys.NOTIFIER, playerId);
        DataTest.checkGetData(sheep, Keys.ON_GROUND, false);
        DataTest.checkOfferData(sheep, Keys.REMAINING_AIR, 1);
        DataTest.checkGetData(sheep, ContentKeys.SCALE, 1.0);
        DataTest.checkOfferData(sheep, Keys.STUCK_ARROWS, 10);
        DataTest.checkOfferData(sheep, Keys.VELOCITY, Vector3d.UP.mul(0.1));

        DataTest.checkOfferData(sheep, Keys.WALKING_SPEED, 0.2);

        final EntitySnapshot snapshot = sheep.createSnapshot();
        DataTest.checkWithData(snapshot, Keys.CUSTOM_NAME, Component.text("Snapshot"));

        final EntityArchetype archetype = sheep.createArchetype();
        DataTest.checkOfferData(archetype, Keys.CUSTOM_NAME, Component.text("Archetype"));
    }

    @Test
    public void testMinecart() {
        final Entity minecart = this.location.createEntity(EntityTypes.MINECART.get());
        DataTest.checkOfferData(minecart, ContentKeys.AIRBORNE_VELOCITY_MODIFIER, new Vector3d(2, 0.5, 2)); // falls at ~50% flies at -200%
        DataTest.checkOfferData(minecart, Keys.BLOCK_STATE, BlockTypes.COBBLESTONE.get().defaultState());
        DataTest.checkOfferData(minecart, ContentKeys.DERAILED_VELOCITY_MODIFIER, Vector3d.RIGHT);
        DataTest.checkGetData(minecart, ContentKeys.IS_ON_RAIL, false);
        DataTest.checkOfferData(minecart, ContentKeys.MINECART_BLOCK_OFFSET, 1);
        DataTest.checkOfferData(minecart, ContentKeys.POTENTIAL_MAX_SPEED, 20.0);
        DataTest.checkOfferData(minecart, ContentKeys.SLOWS_UNOCCUPIED, false);
        DataTest.checkOfferData(minecart, Keys.VELOCITY, Vector3d.FORWARD);
        DataTest.checkOfferData(minecart, Keys.SWIFTNESS, 2.0);
    }

    @Test
    public void testZombifiedPiglin() {
        final Entity zombifiedPiglin = this.location.createEntity(EntityTypes.ZOMBIFIED_PIGLIN.get());
        final Entity pig = this.location.createEntity(EntityTypes.PIG.get());

        DataTest.checkGetData(zombifiedPiglin, ContentKeys.ANGER_LEVEL, 0l);
        DataTest.checkOfferData(zombifiedPiglin, ContentKeys.ANGER_LEVEL, 10l);
        DataTest.checkOfferData(zombifiedPiglin, Keys.TARGET_ENTITY, pig);
    }

    @Disabled
    @Test
    public void testPainting() {
        final Entity painting = this.location.createEntity(EntityTypes.PAINTING.get());
        DataTest.checkGetData(painting, ContentKeys.ART_TYPE, ArtTypes.KEBAB.get());

        DataTest.checkGetData(painting, Keys.DIRECTION, Direction.SOUTH);
        DataTest.checkOfferData(painting, Keys.DIRECTION, Direction.NORTH);
    }

    @Test
    public void testRavager() {
        final Entity ravager = this.location.createEntity(EntityTypes.RAVAGER.get());

        DataTest.checkGetData(ravager, ContentKeys.ATTACK_TIME, Ticks.zero());
        DataTest.checkOfferData(ravager, ContentKeys.ATTACK_TIME, Ticks.of(200));

        DataTest.checkOfferData(ravager, ContentKeys.CAN_JOIN_RAID, true);
        DataTest.checkOfferData(ravager, ContentKeys.CAN_JOIN_RAID, false);

        DataTest.checkOfferData(ravager, ContentKeys.IS_CELEBRATING, true);
        DataTest.checkGetData(ravager, ContentKeys.IS_IMMOBILIZED, true);
        DataTest.checkGetData(ravager, ContentKeys.IS_ROARING, false);
        DataTest.checkGetData(ravager, ContentKeys.IS_STUNNED, false);

        DataTest.checkOfferData(ravager, ContentKeys.ROARING_TIME, Ticks.of(20));

        DataTest.checkOfferData(ravager, ContentKeys.STUNNED_TIME, Ticks.of(20));
        DataTest.checkOfferData(ravager, ContentKeys.TARGET_POSITION, Vector3i.ONE);
    }

    @Disabled
    @Test
    public void testHuman() {
        final Entity human = this.location.createEntity(EntityTypes.HUMAN.get());

        DataTest.checkGetData(human, Keys.BASE_SIZE, (double) 0.6f);
        DataTest.checkGetData(human, Keys.EYE_HEIGHT, (double) 1.62f);

        DataTest.checkOfferData(human, Keys.CAN_FLY, true);
        DataTest.checkOfferData(human, Keys.FIRE_DAMAGE_DELAY, Ticks.of(20000));

        DataTest.checkOfferData(human, Keys.FOOD_LEVEL, 0);
        DataTest.checkOfferData(human, Keys.FOOD_LEVEL, 20);

        DataTest.checkOfferData(human, ContentKeys.GAME_MODE, GameModes.SURVIVAL.get());
        DataTest.checkOfferData(human, ContentKeys.GAME_MODE, GameModes.ADVENTURE.get());
        DataTest.checkOfferData(human, ContentKeys.GAME_MODE, GameModes.CREATIVE.get());

        DataTest.checkGetData(human, Keys.HEIGHT, (double) 1.8f);

        DataTest.checkGetData(human, Keys.TRANSIENT, true);
    }

    @Test
    public void testVehicule() {
        final Entity donkey = this.location.createEntity(EntityTypes.DONKEY.get());
        final Entity wolf = this.location.createEntity(EntityTypes.WOLF.get());
        final Entity cat = this.location.createEntity(EntityTypes.CAT.get());
        final Entity chicken = this.location.createEntity(EntityTypes.CHICKEN.get());

        wolf.offer(Keys.VEHICLE, donkey);
        cat.offer(Keys.VEHICLE, wolf);
        chicken.offer(Keys.VEHICLE, cat);
        DataTest.checkGetData(chicken, Keys.BASE_VEHICLE, donkey);

        DataTest.checkGetData(donkey, Keys.PASSENGERS, List.of(wolf));
    }

    @Disabled
    @Test
    public void testGuardian() {
        final Entity guardian = this.location.createEntity(EntityTypes.GUARDIAN.get());
        final Living fish = this.location.createEntity(EntityTypes.TROPICAL_FISH.get());
        DataTest.checkOfferData(guardian, ContentKeys.BEAM_TARGET_ENTITY, fish);
    }

    @Test
    public void testFallingBlock() {
        final Entity fallingBlock = this.location.createEntity(EntityTypes.FALLING_BLOCK.get());

        DataTest.checkOfferData(fallingBlock, Keys.BLOCK_STATE, BlockTypes.SAND.get().defaultState());

        DataTest.checkGetData(fallingBlock, ContentKeys.CAN_DROP_AS_ITEM, true);
        DataTest.checkOfferData(fallingBlock, ContentKeys.CAN_DROP_AS_ITEM, false);

        DataTest.checkGetData(fallingBlock, ContentKeys.CAN_HURT_ENTITIES, false);
        DataTest.checkOfferData(fallingBlock, ContentKeys.CAN_HURT_ENTITIES, true);

        DataTest.checkGetData(fallingBlock, ContentKeys.CAN_PLACE_AS_BLOCK, true);
        DataTest.checkOfferData(fallingBlock, ContentKeys.CAN_PLACE_AS_BLOCK, false);

        DataTest.checkGetData(fallingBlock, ContentKeys.DAMAGE_PER_BLOCK, 0.0);
        DataTest.checkOfferData(fallingBlock, ContentKeys.DAMAGE_PER_BLOCK, 5.0);

        DataTest.checkGetData(fallingBlock, Keys.FALL_DISTANCE, 0.0);
        DataTest.checkOfferData(fallingBlock, Keys.FALL_DISTANCE, 20.0);

        DataTest.checkGetData(fallingBlock, ContentKeys.FALL_TIME, Ticks.of(0));
        DataTest.checkOfferData(fallingBlock, ContentKeys.FALL_TIME, Ticks.of(20));

        DataTest.checkOfferData(fallingBlock, ContentKeys.MAX_FALL_DAMAGE, 50.0);
    }

    @Test
    public void testArmorStand() {
        final ArmorStand armorStand = this.location.createEntity(EntityTypes.ARMOR_STAND.get());

        armorStand.equip(EquipmentTypes.CHEST.get(), ItemStack.of(ItemTypes.LEATHER_CHESTPLATE));
        armorStand.equip(EquipmentTypes.FEET.get(), ItemStack.of(ItemTypes.CHAINMAIL_BOOTS));
        armorStand.equip(EquipmentTypes.HEAD.get(), ItemStack.of(ItemTypes.GOLDEN_HELMET));
        armorStand.equip(EquipmentTypes.LEGS.get(), ItemStack.of(ItemTypes.DIAMOND_LEGGINGS));
        armorStand.equip(EquipmentTypes.MAINHAND.get(), ItemStack.of(ItemTypes.DIAMOND));
        armorStand.equip(EquipmentTypes.OFFHAND.get(), ItemStack.of(ItemTypes.DIAMOND));

        DataTest.checkOfferData(armorStand, ContentKeys.HAS_ARMS, false);
        DataTest.checkOfferData(armorStand, ContentKeys.HAS_ARMS, true);

        DataTest.checkOfferData(armorStand, ContentKeys.HAS_BASE_PLATE, false);
        DataTest.checkOfferData(armorStand, ContentKeys.HAS_BASE_PLATE, true);

        DataTest.checkOfferData(armorStand, ContentKeys.HAS_MARKER, true);
        DataTest.checkOfferData(armorStand, ContentKeys.HAS_MARKER, false);

        DataTest.checkOfferData(armorStand, ContentKeys.IS_SMALL, true);
        DataTest.checkOfferData(armorStand, ContentKeys.IS_SMALL, false);

        DataTest.checkOfferData(armorStand, Keys.HEAD_ROTATION, new Vector3d(0, 90, 0));
        DataTest.checkOfferData(armorStand, Keys.CHEST_ROTATION, new Vector3d(0, 90, 0));
        DataTest.checkOfferData(armorStand, ContentKeys.LEFT_ARM_ROTATION, new Vector3d(0, -90, -90));
        DataTest.checkOfferData(armorStand, ContentKeys.RIGHT_ARM_ROTATION, new Vector3d(0, 90, 90));
        DataTest.checkOfferData(armorStand, ContentKeys.LEFT_LEG_ROTATION, new Vector3d(0, -90, -45));
        DataTest.checkOfferData(armorStand, ContentKeys.RIGHT_LEG_ROTATION, new Vector3d(0, 90, 45));

        DataTest.checkOfferData(armorStand, Keys.BODY_ROTATIONS, Map.of(
            BodyParts.HEAD.get(), new Vector3d(0, -90, 0),
            BodyParts.CHEST.get(), new Vector3d(0, -90, 0),
            BodyParts.LEFT_ARM.get(), new Vector3d(0, 90, 90),
            BodyParts.RIGHT_ARM.get(), new Vector3d(0, -90, -90),
            BodyParts.LEFT_LEG.get(), new Vector3d(0, 90, 45),
            BodyParts.RIGHT_LEG.get(), new Vector3d(0, -90, -45)
        ));
    }

    @Test
    public void testMannequin() {
        final Mannequin mannequin = this.location.createEntity(EntityTypes.MANNEQUIN.get());

        mannequin.equip(EquipmentTypes.CHEST.get(), ItemStack.of(ItemTypes.LEATHER_CHESTPLATE));
        mannequin.equip(EquipmentTypes.FEET.get(), ItemStack.of(ItemTypes.CHAINMAIL_BOOTS));
        mannequin.equip(EquipmentTypes.HEAD.get(), ItemStack.of(ItemTypes.GOLDEN_HELMET));
        mannequin.equip(EquipmentTypes.LEGS.get(), ItemStack.of(ItemTypes.DIAMOND_LEGGINGS));
        mannequin.equip(EquipmentTypes.MAINHAND.get(), ItemStack.of(ItemTypes.DIAMOND));
        mannequin.equip(EquipmentTypes.OFFHAND.get(), ItemStack.of(ItemTypes.DIAMOND));
    }

    @Test
    public void testCreeper() {
        final Entity creeper = this.location.createEntity(EntityTypes.CREEPER.get());

        DataTest.checkGetData(creeper, Keys.CAN_GRIEF, true);
        DataTest.checkOfferData(creeper, Keys.CAN_GRIEF, false);

        DataTest.checkOfferData(creeper, ContentKeys.IS_CHARGED, false);
        DataTest.checkOfferData(creeper, ContentKeys.IS_CHARGED, true);
    }

    @Test
    public void testBoat() {
        final Entity boat = this.location.createEntity(EntityTypes.OAK_BOAT.get());

        DataTest.checkOfferData(boat, ContentKeys.CAN_MOVE_ON_LAND, true);
        DataTest.checkOfferData(boat, ContentKeys.CAN_MOVE_ON_LAND, false);

        DataTest.checkGetData(boat, ContentKeys.IS_IN_WATER, false);
        DataTest.checkOfferData(boat, ContentKeys.MAX_SPEED, 1.0);

        DataTest.checkOfferData(boat, ContentKeys.OCCUPIED_DECELERATION, 2.0);
        DataTest.checkOfferData(boat, ContentKeys.UNOCCUPIED_DECELERATION, 2.0);
    }

    @Test
    public void testIllusioner() {
        final Entity illusioner = this.location.createEntity(EntityTypes.ILLUSIONER.get());

        DataTest.checkGetData(illusioner, ContentKeys.CASTING_TIME, 0);

        DataTest.checkGetData(illusioner, ContentKeys.CURRENT_SPELL, SpellTypes.NONE.get());
        DataTest.checkOfferData(illusioner, ContentKeys.CURRENT_SPELL, SpellTypes.BLINDNESS.get());
    }

    @Test
    public void testCat() {
        final Entity cat = this.location.createEntity(EntityTypes.CAT.get());

        DataTest.checkOfferData(cat, ContentKeys.CAT_TYPE, CatTypes.ALL_BLACK.get());
        DataTest.checkOfferData(cat, ContentKeys.CAT_TYPE, CatTypes.JELLIE.get());
        DataTest.checkOfferData(cat, ContentKeys.CAT_TYPE, CatTypes.WHITE.get());

        DataTest.checkOfferData(cat, ContentKeys.DYE_COLOR, DyeColors.LIME.get());

        DataTest.checkOfferData(cat, ContentKeys.IS_LYING_DOWN, true);
        DataTest.checkOfferData(cat, ContentKeys.IS_RELAXED, true);
        DataTest.checkOfferData(cat, ContentKeys.IS_SITTING, true);

        DataTest.checkOfferData(cat, ContentKeys.IS_TAMED, true);
    }

    @Test
    public void testShulkerBullet() {
        final Entity shulkerBullet = this.location.createEntity(EntityTypes.SHULKER_BULLET.get());
        final Entity pig = this.location.createEntity(EntityTypes.PIG.get());

        DataTest.checkOfferData(shulkerBullet, Keys.CUSTOM_NAME, Component.text("Angry Shulker Bullet"));

        DataTest.checkGetData(shulkerBullet, Keys.DIRECTION, Direction.NONE);
        DataTest.checkOfferData(shulkerBullet, Keys.DIRECTION, Direction.NORTH);
        DataTest.checkOfferData(shulkerBullet, Keys.DIRECTION, Direction.UP);

        DataTest.checkGetData(shulkerBullet, Keys.DISPLAY_NAME, Component.text("Angry Shulker Bullet")
            .hoverEvent(HoverEvent.showEntity(ResourceKey.minecraft("shulker_bullet"), shulkerBullet.uniqueId(), Component.text("Angry Shulker Bullet")))
            .insertion(shulkerBullet.uniqueId().toString()));

        DataTest.checkOfferData(shulkerBullet, Keys.TARGET_ENTITY, pig);
    }

    @Test
    public void testDespawnDelay() {
        DataTest.checkGetData(this.location.createEntity(EntityTypes.ITEM.get()), Keys.DESPAWN_DELAY, Ticks.of(6000));
        DataTest.checkOfferData(this.location.createEntity(EntityTypes.EYE_OF_ENDER.get()), Keys.DESPAWN_DELAY, Ticks.of(500));
    }

    @Test
    public void testTNT() {
        final Entity tnt = this.location.createEntity(EntityTypes.TNT.get());
        final Living evilChicken = this.location.createEntity(EntityTypes.CHICKEN.get());

        DataTest.checkGetData(tnt, ContentKeys.DETONATOR, null);
        DataTest.checkOfferData(tnt, ContentKeys.DETONATOR, evilChicken);
        DataTest.checkOfferData(tnt, ContentKeys.EXPLOSION_RADIUS, 1f);
        DataTest.checkOfferData(tnt, ContentKeys.FUSE_DURATION, Ticks.of(10));
        DataTest.checkGetData(tnt, ContentKeys.IS_PRIMED, true);
    }

    @Test
    public void testShulker() {
        final Entity shulker = this.location.createEntity(EntityTypes.SHULKER.get());
        DataTest.checkGetData(shulker, Keys.DIRECTION, Direction.DOWN);
        DataTest.checkOfferData(shulker, Keys.DIRECTION, Direction.NORTH);
        DataTest.checkOfferData(shulker, Keys.DIRECTION, Direction.UP);
    }

    @Disabled
    @Test
    public void testAreaEffectCloud() {
        final Entity areaEffectCloud = this.location.createEntity(EntityTypes.AREA_EFFECT_CLOUD.get());

        DataTest.checkOfferData(areaEffectCloud, ContentKeys.DURATION, Ticks.of(50));
        DataTest.checkOfferData(areaEffectCloud, ContentKeys.DURATION_ON_USE, Ticks.zero());

        DataTest.checkOfferData(areaEffectCloud, ContentKeys.PARTICLE_EFFECT, ParticleEffect.builder().type(ParticleTypes.BUBBLE.get()).build());

        DataTest.checkOfferData(areaEffectCloud, ContentKeys.RADIUS, 20.0);
        DataTest.checkOfferData(areaEffectCloud, ContentKeys.RADIUS_ON_USE, -1.0);
        DataTest.checkOfferData(areaEffectCloud, ContentKeys.RADIUS_PER_TICK, 0.0);
        DataTest.checkOfferData(areaEffectCloud, ContentKeys.RADIUS_PER_TICK, 0.0);

        DataTest.checkOfferData(areaEffectCloud, ContentKeys.REAPPLICATION_DELAY, Ticks.single());
        DataTest.checkOfferData(areaEffectCloud, ContentKeys.WAIT_TIME, Ticks.single());
    }

    @Test
    public void testTropicalFish() {
        final Entity tropicalFish = this.location.createEntity(EntityTypes.TROPICAL_FISH.get());
        DataTest.checkOfferData(tropicalFish, ContentKeys.DYE_COLOR, DyeColors.CYAN.get());
        DataTest.checkOfferData(tropicalFish, ContentKeys.PATTERN_COLOR, DyeColors.CYAN.get());
        DataTest.checkOfferData(tropicalFish, ContentKeys.TROPICAL_FISH_SHAPE, TropicalFishShapes.BETTY.get());
    }

    @Test
    public void testPanda() {
        final Entity panda = this.location.createEntity(EntityTypes.PANDA.get());

        DataTest.checkOfferData(panda, ContentKeys.EATING_TIME, Ticks.of(10));
        DataTest.checkOfferData(panda, ContentKeys.HIDDEN_GENE, PandaGenes.WEAK.get());
        DataTest.checkOfferData(panda, ContentKeys.KNOWN_GENE, PandaGenes.AGGRESSIVE.get());

        DataTest.checkOfferData(panda, ContentKeys.IS_EATING, true);
        DataTest.checkGetData(panda, ContentKeys.IS_FRIGHTENED, false);
        DataTest.checkOfferData(panda, ContentKeys.IS_ROLLING_AROUND, true);
        DataTest.checkOfferData(panda, ContentKeys.IS_SNEEZING, true);

        DataTest.checkOfferData(panda, ContentKeys.SNEEZING_TIME, Ticks.of(2));
        DataTest.checkOfferData(panda, ContentKeys.UNHAPPY_TIME, Ticks.of(20));
        DataTest.checkGetData(panda, ContentKeys.IS_UNHAPPY, true);
    }

    @Test
    public void testChicken() {
        final Entity chicken = this.location.createEntity(EntityTypes.CHICKEN.get());
        DataTest.checkOfferData(chicken, ContentKeys.EGG_TIME, Ticks.of(0));
        DataTest.checkOfferData(chicken, ContentKeys.EGG_TIME, Ticks.of(5000));
    }

    @Disabled
    @Test
    public void testFirework() {
        final ItemStack fireworkStar = ItemStack.of(ItemTypes.FIREWORK_STAR);
        final ItemStack fireworkRocket = ItemStack.of(ItemTypes.FIREWORK_ROCKET);
        final Entity rocket = this.location.createEntity(EntityTypes.FIREWORK_ROCKET.get());
        final List<FireworkEffect> fireworkEffects = Collections.singletonList(FireworkEffect.builder().shape(FireworkShapes.CREEPER).color(Color.RED).build());
        DataTest.checkOfferData(fireworkStar, ContentKeys.FIREWORK_EFFECTS, fireworkEffects);
        DataTest.checkOfferData(fireworkRocket, ContentKeys.FIREWORK_EFFECTS, fireworkEffects);
        DataTest.checkOfferData(rocket, ContentKeys.FIREWORK_EFFECTS, fireworkEffects);
        DataTest.checkOfferData(rocket, ContentKeys.FIREWORK_FLIGHT_MODIFIER, Ticks.of(5));
    }

    @Test
    public void testFox() {
        final Entity fox = this.location.createEntity(EntityTypes.FOX.get());
        final UUID playerId = UUID.randomUUID();

        DataTest.checkOfferData(fox, ContentKeys.FIRST_TRUSTED, playerId);
        DataTest.checkOfferData(fox, ContentKeys.SECOND_TRUSTED, playerId);

        DataTest.checkOfferData(fox, ContentKeys.FOX_TYPE, FoxTypes.RED.get());
        DataTest.checkOfferData(fox, ContentKeys.FOX_TYPE, FoxTypes.SNOW.get());

        DataTest.checkOfferData(fox, ContentKeys.IS_CROUCHING, true);
        DataTest.checkOfferData(fox, ContentKeys.IS_DEFENDING, true);

        DataTest.checkOfferData(fox, ContentKeys.IS_FACEPLANTED, false);
        DataTest.checkOfferData(fox, ContentKeys.IS_FACEPLANTED, true);

        DataTest.checkOfferData(fox, ContentKeys.IS_INTERESTED, true);
        DataTest.checkOfferData(fox, ContentKeys.IS_POUNCING, true);
        DataTest.checkOfferData(fox, Keys.IS_SLEEPING, true);
    }

    @Test
    public void testFurnaceMinecart() {
        final Entity furnaceMinecart = this.location.createEntity(EntityTypes.FURNACE_MINECART.get());
        DataTest.checkOfferData(furnaceMinecart, ContentKeys.FUEL, 10);
        DataTest.checkGetData(furnaceMinecart, ContentKeys.IS_ON_RAIL, false);
    }

    @Test
    public void testDonkey() {
        final Entity donkey = this.location.createEntity(EntityTypes.DONKEY.get());
        DataTest.checkGetData(donkey, ContentKeys.HAS_CHEST, false);
        DataTest.checkOfferData(donkey, ContentKeys.HAS_CHEST, true);
    }

    @Test
    public void testTurtle() {
        final Entity turtle = this.location.createEntity(EntityTypes.TURTLE.get());
        DataTest.checkOfferData(turtle, ContentKeys.HAS_EGG, true);
        DataTest.checkOfferData(turtle, ContentKeys.HOME_POSITION, new Vector3i(0, 0, 10));
        DataTest.checkOfferData(turtle, ContentKeys.IS_GOING_HOME, true);
        DataTest.checkOfferData(turtle, ContentKeys.IS_LAYING_EGG, true);
        DataTest.checkOfferData(turtle, ContentKeys.TARGET_POSITION, Vector3i.ONE);
    }

    @Test
    public void testDolphin() {
        final Entity dolphin = this.location.createEntity(EntityTypes.DOLPHIN.get());
        DataTest.checkOfferData(dolphin, ContentKeys.HAS_FISH, true);
        DataTest.checkOfferData(dolphin, ContentKeys.SKIN_MOISTURE, 1);
    }

    @Disabled
    @Test
    public void testHorse() {
        final Entity horse = this.location.createEntity(EntityTypes.HORSE.get());
        final UUID playerId = UUID.randomUUID();

        DataTest.checkOfferData(horse, ContentKeys.HORSE_COLOR, HorseColors.BLACK.get());
        DataTest.checkOfferData(horse, ContentKeys.HORSE_STYLE, HorseStyles.WHITE.get());

        DataTest.checkOfferData(horse, ContentKeys.HORSE_COLOR, HorseColors.DARK_BROWN.get());
        DataTest.checkOfferData(horse, ContentKeys.HORSE_STYLE, HorseStyles.NONE.get());

        DataTest.checkOfferData(horse, ContentKeys.HORSE_COLOR, HorseColors.WHITE.get());
        DataTest.checkOfferData(horse, ContentKeys.HORSE_STYLE, HorseStyles.BLACK_DOTS.get());

        DataTest.checkOfferData(horse, ContentKeys.IS_SADDLED, true);
        DataTest.checkOfferData(horse, ContentKeys.OWNER, playerId);
    }

    @Test
    public void testSnowball() {
        final ItemStack snowball = ItemStack.of(ItemTypes.SNOWBALL, 16);
        DataTest.checkGetData(snowball, ContentKeys.INACCURACY, 1.0);
        DataTest.checkOfferData(snowball, ContentKeys.INACCURACY, 10.0);
    }

    @Test
    public void testBlaze() {
        final Entity blaze = this.location.createEntity(EntityTypes.BLAZE.get());
        DataTest.checkOfferData(blaze, ContentKeys.IS_AFLAME, false);
        DataTest.checkOfferData(blaze, ContentKeys.IS_AFLAME, true);

        DataTest.checkOfferData(blaze, Keys.IS_AI_ENABLED, true);
        DataTest.checkOfferData(blaze, Keys.IS_AI_ENABLED, false);
    }

    @Test
    public void testWolf() {
        final Entity wolf = this.location.createEntity(EntityTypes.WOLF.get());
        final UUID playerId = UUID.randomUUID();

        DataTest.checkOfferData(wolf, ContentKeys.IS_ANGRY, true);
        DataTest.checkOfferData(wolf, ContentKeys.IS_ANGRY, false);
        DataTest.checkOfferData(wolf, ContentKeys.IS_BEGGING_FOR_FOOD, true);
        DataTest.checkOfferData(wolf, ContentKeys.IS_SITTING, true);
        DataTest.checkOfferData(wolf, ContentKeys.IS_TAMED, true);
        DataTest.checkOfferData(wolf, Keys.IS_WET, true);

        DataTest.checkOfferData(wolf, ContentKeys.OWNER, playerId);
    }

    @Test
    public void testPillager() {
        final Pillager pillager = this.location.createEntity(EntityTypes.PILLAGER.get());
        pillager.setItemInHand(HandTypes.MAIN_HAND, ItemStack.of(ItemTypes.CROSSBOW));
        DataTest.checkOfferData(pillager, ContentKeys.IS_CHARGING_CROSSBOW, false);
        DataTest.checkOfferData(pillager, ContentKeys.IS_CHARGING_CROSSBOW, true);
    }

    @Test
    public void testSpider() {
        final Entity spider = this.location.createEntity(EntityTypes.SPIDER.get());
        DataTest.checkOfferData(spider, ContentKeys.IS_CLIMBING, true);
    }

    @Test
    public void testVindicator() {
        final Entity vindicator = this.location.createEntity(EntityTypes.VINDICATOR.get());
        DataTest.checkOfferData(vindicator, ContentKeys.IS_JOHNNY, true);
        DataTest.checkOfferData(vindicator, ContentKeys.IS_LEADER, true);
        DataTest.checkOfferData(vindicator, ContentKeys.IS_PATROLLING, true);
        DataTest.checkOfferData(vindicator, Keys.IS_PERSISTENT, true);
    }

    @Test
    public void testIronGolem() {
        final Entity ironGolem = this.location.createEntity(EntityTypes.IRON_GOLEM.get());
        DataTest.checkOfferData(ironGolem, ContentKeys.IS_PLAYER_CREATED, true);
    }

    @Test
    public void testEnderman() {
        final Entity enderman = this.location.createEntity(EntityTypes.ENDERMAN.get());
        DataTest.checkOfferData(enderman, ContentKeys.IS_SCREAMING, true);
    }

    @Test
    public void testBat() {
        final Entity bat = this.location.createEntity(EntityTypes.BAT.get());
        DataTest.checkOfferData(bat, Keys.IS_SLEEPING, true);
    }

    @Test
    public void testPolarBear() {
        final Entity polarBear = this.location.createEntity(EntityTypes.POLAR_BEAR.get());
        DataTest.checkOfferData(polarBear, ContentKeys.IS_STANDING, true);
    }

    @Test
    public void testVillager() {
        final Entity villager = this.location.createEntity(EntityTypes.VILLAGER.get());
        final Entity zombieVillager = this.location.createEntity(EntityTypes.ZOMBIE_VILLAGER.get());

        DataTest.checkGetData(villager, ContentKeys.CUSTOMER, null);
        DataTest.checkOfferData(villager, ContentKeys.PROFESSION_TYPE, ProfessionTypes.ARMORER.get());
        DataTest.checkOfferData(villager, ContentKeys.PROFESSION_LEVEL, 4);

        DataTest.checkOfferData(zombieVillager, ContentKeys.PROFESSION_TYPE, ProfessionTypes.CLERIC.get());
        DataTest.checkOfferData(zombieVillager, ContentKeys.PROFESSION_LEVEL, 1);

        final TradeOffer tradeOffer = TradeOffer.builder()
            .firstBuyingItem(ItemStack.of(ItemTypes.EMERALD))
            .sellingItem(ItemStack.of(ItemTypes.DIAMOND))
            .build();
        DataTest.checkOfferData(villager, ContentKeys.TRADE_OFFERS, List.of(tradeOffer));

        DataTest.checkOfferData(villager, Keys.TRANSIENT, true);

        DataTest.checkOfferData(villager, ContentKeys.VILLAGER_TYPE, VillagerTypes.SWAMP.get());
        DataTest.checkOfferData(zombieVillager, ContentKeys.VILLAGER_TYPE, VillagerTypes.SWAMP.get());
    }

    @Test
    public void testOcelot() {
        final Entity ocelot = this.location.createEntity(EntityTypes.OCELOT.get());
        DataTest.checkOfferData(ocelot, ContentKeys.IS_TRUSTING, true);
    }

    @Disabled
    @Test
    public void testItemStackSnapshot() {
        final ItemStackSnapshot itemStack = ItemStack.of(ItemTypes.GOLDEN_APPLE).asImmutable();
        final Entity itemFrame = this.location.createEntity(EntityTypes.ITEM_FRAME.get());
        final Entity item = this.location.createEntity(EntityTypes.ITEM.get());
        final Entity potion = this.location.createEntity(EntityTypes.SPLASH_POTION.get());

        DataTest.checkOfferData(item, Keys.ITEM_STACK_SNAPSHOT, itemStack);
        DataTest.checkOfferData(itemFrame, Keys.ITEM_STACK_SNAPSHOT, itemStack);
        DataTest.checkOfferData(potion, Keys.ITEM_STACK_SNAPSHOT, itemStack);

        DataTest.checkOfferData(item, Keys.PICKUP_DELAY, Ticks.of(5));
    }

    @Disabled
    @Test
    public void testItemFrame() {
        final Entity itemFrame = this.location.createEntity(EntityTypes.ITEM_FRAME.get());
        DataTest.checkOfferData(itemFrame, Keys.ORIENTATION, Orientations.LEFT.get());
    }

    @Test
    public void testVex() {
        final Entity vex = this.location.createEntity(EntityTypes.VEX.get());
        DataTest.checkOfferData(vex, ContentKeys.LIFE_TICKS, Ticks.of(10));
    }

    @Test
    public void testLlama() {
        final Entity llama = this.location.createEntity(EntityTypes.LLAMA.get());
        DataTest.checkOfferData(llama, ContentKeys.LLAMA_TYPE, LlamaTypes.BROWN.get());
        DataTest.checkOfferData(llama, ContentKeys.STRENGTH, 3);
    }

    @Test
    public void testMooshroom() {
        final Entity mooshroom = this.location.createEntity(EntityTypes.MOOSHROOM.get());
        DataTest.checkOfferData(mooshroom, ContentKeys.MOOSHROOM_TYPE, MooshroomTypes.BROWN.get());
        DataTest.checkOfferData(mooshroom, ContentKeys.MOOSHROOM_TYPE, MooshroomTypes.RED.get());
    }

    @Disabled
    @Test
    public void testParrot() {
        final Entity parrot = this.location.createEntity(EntityTypes.PARROT.get());
        final UUID playerId = UUID.randomUUID();

        DataTest.checkOfferData(parrot, ContentKeys.PARROT_TYPE, ParrotTypes.RED_BLUE.get());

        DataTest.checkOfferData(parrot, ContentKeys.OWNER, playerId);
        DataTest.checkOfferData(parrot, ContentKeys.OWNER, null);
    }

    @Test
    public void testPhantom() {
        final Entity phantom = this.location.createEntity(EntityTypes.PHANTOM.get());
        DataTest.checkOfferData(phantom, ContentKeys.PHANTOM_PHASE, PhantomPhases.CIRCLE.get());
        DataTest.checkOfferData(phantom, ContentKeys.PHANTOM_PHASE, PhantomPhases.SWOOP.get());
    }

    @Test
    public void testRabbit() {
        final Entity rabbit = this.location.createEntity(EntityTypes.RABBIT.get());
        DataTest.checkOfferData(rabbit, ContentKeys.RABBIT_TYPE, RabbitTypes.GOLD.get());
    }

    @Test
    public void testEndCrystal() {
        final Entity endCrystal = this.location.createEntity(EntityTypes.END_CRYSTAL.get());
        DataTest.checkOfferData(endCrystal, ContentKeys.SHOW_BOTTOM, true);
        DataTest.checkOfferData(endCrystal, ContentKeys.TARGET_POSITION, Vector3i.ONE);
    }

    @Test
    public void testSlime() {
        final Entity slime = this.location.createEntity(EntityTypes.SLIME.get());
        DataTest.checkOfferData(slime, ContentKeys.SIZE, 10);
    }

    @Test
    public void testWillShatter() {
        DataTest.checkOfferData(this.location.createEntity(EntityTypes.EYE_OF_ENDER.get()), ContentKeys.WILL_SHATTER, true);
    }

    @Disabled
    @Test
    public void testWither() {
        final Entity wither = this.location.createEntity(EntityTypes.WITHER.get());
        final Entity pig = this.location.createEntity(EntityTypes.PIG.get());
        DataTest.checkOfferData(wither, ContentKeys.WITHER_TARGETS, List.of(pig));
    }

    @Test
    public void testEvoker() {
        final Entity evoker = this.location.createEntity(EntityTypes.EVOKER.get());
        final Sheep sheep = this.location.createEntity(EntityTypes.SHEEP.get());
        DataTest.checkOfferData(evoker, ContentKeys.WOLOLO_TARGET, sheep);
    }
}
