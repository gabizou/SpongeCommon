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
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.equipment.Equippable;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.content.block.BlockTypes;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.content.data.type.ArmorMaterials;
import org.spongepowered.api.content.data.type.DyeColors;
import org.spongepowered.api.content.data.type.ItemTiers;
import org.spongepowered.api.content.data.type.NotePitches;
import org.spongepowered.api.content.data.type.ShieldDamageReduction;
import org.spongepowered.api.content.data.type.ShieldItemDamageFunction;
import org.spongepowered.api.content.effect.sound.SoundTypes;
import org.spongepowered.api.content.effect.sound.music.MusicDiscs;
import org.spongepowered.api.content.entity.EntityTypes;
import org.spongepowered.api.content.event.cause.entity.damage.DamageTypes;
import org.spongepowered.api.content.item.ItemRarities;
import org.spongepowered.api.content.item.ItemTypes;
import org.spongepowered.api.content.item.enchantment.Enchantment;
import org.spongepowered.api.content.item.enchantment.EnchantmentTypes;
import org.spongepowered.api.item.inventory.ItemStack;
import org.spongepowered.api.content.item.inventory.equipment.EquipmentTypes;
import org.spongepowered.api.content.item.potion.PotionTypes;
import org.spongepowered.api.content.item.recipe.smithing.ArmorTrim;
import org.spongepowered.api.content.item.recipe.smithing.TrimMaterials;
import org.spongepowered.api.content.item.recipe.smithing.TrimPatterns;
import org.spongepowered.api.util.Color;
import org.spongepowered.api.util.Ticks;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.spongepowered.api.content.data.ContentKeys;

public final class ItemStackDataTest {

    @Test
    public void testWeapon() {
        final ItemStack weapon = ItemStack.of(ItemTypes.DIAMOND_SWORD);
        DataTest.checkOfferData(weapon, ContentKeys.WEAPON_DAMAGE_PER_ATTACK, 5);
        DataTest.checkOfferData(weapon, ContentKeys.DISABLE_SHIELD_TICKS, Ticks.of(10));
    }

    @Test
    public void testShield() {
        final ItemStack shield = ItemStack.of(ItemTypes.SHIELD);
        DataTest.checkOfferData(shield, ContentKeys.SHIELD_DEPLOY_TICKS, Ticks.of(15));
        DataTest.checkOfferData(shield, ContentKeys.DISABLE_SHIELD_TICKS_SCALE, 2.5);
        DataTest.checkOfferData(shield, ContentKeys.SHIELD_DAMAGE_REDUCTIONS, List.of(
            ShieldDamageReduction.of(ShieldDamageReduction.MultiplyAdd.builder()
                .horizontalBlockingAngle(45)
                .constantReduction(2)
                .fractionalReduction(0.5)
                .damageTypes(Set.of(DamageTypes.ARROW.get(), DamageTypes.PLAYER_ATTACK.get()))
                .build()
            )
        ));
        DataTest.checkOfferData(shield, ContentKeys.SHIELD_ITEM_DAMAGE_FUNCTION, ShieldItemDamageFunction.of(
            ShieldItemDamageFunction.MultiplyAdd.builder()
                .constantDamage(5)
                .fractionalDamage(2)
                .minAttackDamage(2.5)
                .build()
            )
        );
        DataTest.checkOfferData(shield, ContentKeys.SHIELD_BLOCK_SOUND, SoundTypes.ENTITY_SHULKER_HURT.get());
        DataTest.checkOfferData(shield, ContentKeys.SHIELD_DISABLE_SOUND, SoundTypes.ENTITY_ENDER_DRAGON_DEATH.get());
    }

    @Test
    public void testEquippable() {
        final ItemStack armor = ItemStack.of(ItemTypes.DIAMOND_CHESTPLATE);
        DataTest.checkOfferData(armor, ContentKeys.ALLOWED_ENTITIES, Set.of(EntityTypes.PLAYER.get(), EntityTypes.ZOMBIE.get()));
        DataTest.checkOfferData(armor, ContentKeys.CAMERA_OVERLAY, ResourceKey.minecraft("textures/misc/pumpkinblur.png"));
        DataTest.checkOfferData(armor, ContentKeys.CAN_BE_SHEARED, true);
        DataTest.checkOfferData(armor, ContentKeys.DAMAGE_ON_HURT, false);
        DataTest.checkOfferData(armor, ContentKeys.EQUIP_ON_INTERACT, true);
        DataTest.checkOfferData(armor, ContentKeys.EQUIP_SOUND, SoundTypes.ITEM_ARMOR_EQUIP_DIAMOND.get());
        DataTest.checkOfferData(armor, ContentKeys.EQUIPMENT_TYPE, EquipmentTypes.HEAD.get());
        DataTest.checkOfferData(armor, ContentKeys.IS_DISPENSABLE, false);
        DataTest.checkOfferData(armor, ContentKeys.IS_SWAPPABLE, false);
        DataTest.checkOfferData(armor, ContentKeys.SHEARING_SOUND, SoundTypes.ENTITY_SHEEP_SHEAR.get());
    }

    @Test
    public void testEquippableWithoutSounds() {
        final ItemStack armor = ItemStack.of(ItemTypes.DIAMOND_CHESTPLATE);
        final net.minecraft.world.item.ItemStack mcArmor = (net.minecraft.world.item.ItemStack) (Object) armor;
        mcArmor.set(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST).noEquidSound().noShearingSound().build());
        Assertions.assertTrue(armor.get(ContentKeys.EQUIP_SOUND).isEmpty(), "equip sound of a silent equippable");
        Assertions.assertTrue(armor.get(ContentKeys.SHEARING_SOUND).isEmpty(), "shearing sound of a silent equippable");

        DataTest.checkOfferData(armor, ContentKeys.IS_DISPENSABLE, false);
        Assertions.assertTrue(armor.get(ContentKeys.EQUIP_SOUND).isEmpty(), "equip sound after offering another equippable key");
        Assertions.assertTrue(armor.get(ContentKeys.SHEARING_SOUND).isEmpty(), "shearing sound after offering another equippable key");

        DataTest.checkOfferData(armor, ContentKeys.EQUIP_SOUND, SoundTypes.ITEM_ARMOR_EQUIP_DIAMOND.get());
        Assertions.assertTrue(armor.get(ContentKeys.SHEARING_SOUND).isEmpty(), "shearing sound after offering the equip sound");
    }

    @Test
    public void testConsumableSound() {
        final ItemStack silent = ItemStack.of(ItemTypes.APPLE);
        final net.minecraft.world.item.ItemStack mcSilent = (net.minecraft.world.item.ItemStack) (Object) silent;
        mcSilent.set(DataComponents.CONSUMABLE, Consumable.builder().noSound().build());
        DataTest.checkOfferData(silent, ContentKeys.EATING_TIME, Ticks.of(40));
        Assertions.assertTrue(mcSilent.get(DataComponents.CONSUMABLE).sound().isEmpty(), "sound of a silent consumable after offering its eating time");

        final ItemStack bricks = ItemStack.of(ItemTypes.BRICKS);
        DataTest.checkOfferData(bricks, ContentKeys.EATING_TIME, Ticks.of(40));
        final Consumable created = ((net.minecraft.world.item.ItemStack) (Object) bricks).get(DataComponents.CONSUMABLE);
        Assertions.assertEquals(Optional.of(SoundEvents.GENERIC_EAT), created.sound(), "sound of a consumable created by offering an eating time");
    }

    @Test
    public void testEnchantments() {
        final ItemStack goldenApple = ItemStack.of(ItemTypes.ENCHANTED_GOLDEN_APPLE);
        DataTest.checkOfferData(goldenApple, ContentKeys.APPLIED_ENCHANTMENTS, List.of(Enchantment.of(EnchantmentTypes.SHARPNESS, 5)));
        DataTest.checkOfferData(goldenApple, ContentKeys.APPLIED_ENCHANTMENTS, List.of(Enchantment.of(EnchantmentTypes.PROTECTION, 4)));
    }

    @Test
    public void testFood() {
        final ItemStack goldenApple = ItemStack.of(ItemTypes.ENCHANTED_GOLDEN_APPLE);
        DataTest.checkGetData(goldenApple, ContentKeys.REPLENISHED_FOOD, 4);
        DataTest.checkGetData(goldenApple, ContentKeys.REPLENISHED_SATURATION, (double) 9.6f);
    }

    @Test
    public void testArmor() {
        DataTest.checkGetData(ItemStack.of(ItemTypes.DIAMOND_LEGGINGS), ContentKeys.ARMOR_MATERIAL, ArmorMaterials.DIAMOND.get());
        DataTest.checkGetData(ItemStack.of(ItemTypes.LEATHER_BOOTS), ContentKeys.ARMOR_MATERIAL, ArmorMaterials.LEATHER.get());
        DataTest.checkGetData(ItemStack.of(ItemTypes.TURTLE_HELMET), ContentKeys.ARMOR_MATERIAL, ArmorMaterials.TURTLE_SCUTE.get());

        DataTest.checkGetData(ItemStack.of(ItemTypes.LEATHER_BOOTS), ContentKeys.DAMAGE_ABSORPTION, 1.0);
        DataTest.checkGetData(ItemStack.of(ItemTypes.DIAMOND_CHESTPLATE), ContentKeys.DAMAGE_ABSORPTION, 8.0);
    }

    @Test
    public void testWrittenBook() {
        final ItemStack writtenBook = ItemStack.of(ItemTypes.WRITTEN_BOOK);
        DataTest.checkOfferData(writtenBook, ContentKeys.AUTHOR, Component.text("You"));
        DataTest.checkGetData(writtenBook, ContentKeys.GENERATION, 0);
        DataTest.checkOfferData(writtenBook, ContentKeys.GENERATION, 2);
        DataTest.checkOfferData(writtenBook, ContentKeys.PAGES, Arrays.asList(Component.text("Page 1"), Component.text("Page 2")));
    }

    @Test
    public void testWritableBook() {
        final ItemStack writableBook = ItemStack.of(ItemTypes.WRITABLE_BOOK);
        DataTest.checkOfferData(writableBook, ContentKeys.PLAIN_PAGES, Arrays.asList("Page 1", "Page 2"));
    }

    @Test
    public void testAxe() {
        final ItemStack axe = ItemStack.of(ItemTypes.WOODEN_AXE);
        DataTest.checkGetData(axe, ContentKeys.BREAKABLE_BLOCK_TYPES, null);
        DataTest.checkOfferData(axe, ContentKeys.BREAKABLE_BLOCK_TYPES, new HashSet<>(Arrays.asList(BlockTypes.COCOA.get(), BlockTypes.JUNGLE_LEAVES.get())));

        DataTest.checkGetData(axe, Keys.CUSTOM_NAME, null);
        DataTest.checkOfferData(axe, Keys.CUSTOM_NAME, Component.text("Jungle Axe"));

        DataTest.checkGetData(axe, Keys.DISPLAY_NAME,
            Component.translatable("chat.square_brackets").args(Component.empty().append(Component.text("Jungle Axe")).decorate(TextDecoration.ITALIC))
                .color(NamedTextColor.WHITE).hoverEvent(axe.asImmutable().asHoverEvent()));

        DataTest.checkOfferData(axe, ContentKeys.HIDE_ATTRIBUTES, true);
        DataTest.checkOfferData(axe, ContentKeys.HIDE_CAN_DESTROY, true);
        DataTest.checkOfferData(axe, ContentKeys.HIDE_ENCHANTMENTS, true);
        DataTest.checkOfferData(axe, ContentKeys.IS_UNBREAKABLE, true);
        DataTest.checkOfferData(axe, ContentKeys.HIDE_UNBREAKABLE, true);

        DataTest.checkOfferData(axe, ContentKeys.IS_UNBREAKABLE, true);
        DataTest.checkOfferData(axe, ContentKeys.ITEM_DURABILITY, 5);

        DataTest.checkOfferData(axe, Keys.LORE, Arrays.asList(Component.text("1"), Component.text("2")));

        DataTest.checkGetData(axe, ContentKeys.MAX_DURABILITY, 59);
    }

    @Test
    public void testBurnTime() {
        DataTest.checkGetData(ItemStack.of(ItemTypes.WOODEN_AXE), ContentKeys.BURN_TIME, 200);
        DataTest.checkGetData(ItemStack.of(ItemTypes.COAL), ContentKeys.BURN_TIME, 1600);
    }

    @Test
    public void testColor() {
        DataTest.checkOfferData(ItemStack.of(ItemTypes.LEATHER_BOOTS), Keys.COLOR, Color.BLACK);
        DataTest.checkOfferData(ItemStack.of(ItemTypes.POTION), Keys.COLOR, Color.WHITE);
        DataTest.checkOfferData(ItemStack.of(ItemTypes.SPLASH_POTION), Keys.COLOR, Color.RED);
    }

    @Test
    public void testWaterBucket() {
        final ItemStack waterBucket = ItemStack.of(ItemTypes.WATER_BUCKET);
        DataTest.checkGetData(waterBucket, ContentKeys.CONTAINER_ITEM, ItemTypes.BUCKET.get());
    }

    @Disabled
    @Test
    public void testDyeColor() {
        DataTest.checkGetData(ItemStack.of(ItemTypes.RED_BANNER), ContentKeys.DYE_COLOR, DyeColors.RED.get());
        DataTest.checkGetData(ItemStack.of(ItemTypes.RED_WOOL), ContentKeys.DYE_COLOR, DyeColors.RED.get());
    }

    @Disabled
    @Test
    public void testEfficiency() {
        DataTest.checkGetData(ItemStack.of(ItemTypes.WOODEN_AXE), ContentKeys.EFFICIENCY, 2.0);
        DataTest.checkGetData(ItemStack.of(ItemTypes.DIAMOND_SHOVEL), ContentKeys.EFFICIENCY, 8.0);
    }

    @Test
    public void testRarity() {
        DataTest.checkGetData(ItemStack.of(ItemTypes.WOODEN_AXE), ContentKeys.ITEM_RARITY, ItemRarities.COMMON.get());
        DataTest.checkGetData(ItemStack.of(ItemTypes.PLAYER_HEAD), ContentKeys.ITEM_RARITY, ItemRarities.UNCOMMON.get());
    }

    @Disabled
    @Test
    public void testMusicDisc() {
        final ItemStack musicDisc = ItemStack.of(ItemTypes.MUSIC_DISC_11);
        DataTest.checkGetData(musicDisc, ContentKeys.MUSIC_DISC, MusicDiscs.ELEVEN.get());
        DataTest.checkOfferData(musicDisc, ContentKeys.NOTE_PITCH, NotePitches.E1.get());
    }

    @Test
    public void testPlaceableBlockTypes() {
        DataTest.checkOfferData(ItemStack.of(ItemTypes.STONE), ContentKeys.PLACEABLE_BLOCK_TYPES, Set.of(BlockTypes.OBSIDIAN.get()));
    }

    @Test
    public void testPotionType() {
        DataTest.checkOfferData(ItemStack.of(ItemTypes.POTION), ContentKeys.POTION_TYPE, PotionTypes.AWKWARD.get());
        DataTest.checkOfferData(ItemStack.of(ItemTypes.SPLASH_POTION), ContentKeys.POTION_TYPE, PotionTypes.MUNDANE.get());
    }

    @Test
    public void testEnchantedBook() {
        final ItemStack enchantedBook = ItemStack.of(ItemTypes.ENCHANTED_BOOK);
        DataTest.checkOfferCollectionIgnoringOrder(enchantedBook, ContentKeys.STORED_ENCHANTMENTS, List.of(Enchantment.of(EnchantmentTypes.SHARPNESS, 5), Enchantment.of(EnchantmentTypes.PROTECTION, 4)));
    }

    @Disabled
    @Test
    public void testToolType() {
        DataTest.checkGetData(ItemStack.of(ItemTypes.WOODEN_AXE), ContentKeys.TOOL_TYPE, ItemTiers.WOOD.get());
        DataTest.checkGetData(ItemStack.of(ItemTypes.DIAMOND_PICKAXE), ContentKeys.TOOL_TYPE, ItemTiers.DIAMOND.get());
    }

    @Test
    public void testArmorTrim() {
        final ItemStack netheriteChestplate = ItemStack.builder()
            .itemType(ItemTypes.NETHERITE_CHESTPLATE)
            .add(ContentKeys.ARMOR_TRIM, ArmorTrim.of(TrimMaterials.DIAMOND.get(), TrimPatterns.SPIRE.get()))
            .build();
        DataTest.checkGetData(netheriteChestplate, ContentKeys.ARMOR_TRIM, ArmorTrim.of(TrimMaterials.DIAMOND.get(), TrimPatterns.SPIRE.get()));
        DataTest.checkOfferData(netheriteChestplate, ContentKeys.ARMOR_TRIM, ArmorTrim.of(TrimMaterials.EMERALD.get(), TrimPatterns.WAYFINDER.get()));
    }
}
