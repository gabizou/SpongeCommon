package org.spongepowered.api.content.event;

import java.util.List;
import java.util.Optional;
import javax.annotation.processing.Generated;
import net.kyori.adventure.text.Component;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.block.entity.BlockEntity;
import org.spongepowered.api.content.block.entity.Sign;
import org.spongepowered.api.content.block.entity.carrier.BrewingStand;
import org.spongepowered.api.content.entity.projectile.FishingBobber;
import org.spongepowered.api.content.event.action.FishingEvent;
import org.spongepowered.api.content.event.block.entity.BrewingEvent;
import org.spongepowered.api.content.event.block.entity.ChangeSignEvent;
import org.spongepowered.api.content.event.block.entity.CookingEvent;
import org.spongepowered.api.content.item.recipe.cooking.CookingRecipe;
import org.spongepowered.api.data.Transaction;
import org.spongepowered.api.data.value.ListValue;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.event.Cause;
import org.spongepowered.api.item.inventory.Container;
import org.spongepowered.api.item.inventory.ItemStackSnapshot;
import org.spongepowered.api.item.inventory.Slot;
import org.spongepowered.api.item.inventory.transaction.SlotTransaction;
import org.spongepowered.eventgen.annotations.internal.GeneratedFactory;

@GeneratedFactory(
        version = "8.1.0"
)
@Generated("org.spongepowered.eventimplgen.processor.EventImplGenProcessor")
public final class SpongeContentEventFactory {
    private SpongeContentEventFactory() {
    }

    public static FishingEvent.HookEntity createFishingEventHookEntity(final Cause cause,
            final Entity entity, final FishingBobber fishHook) {
        return new FishingEvent_HookEntity_Impl(cause, entity, fishHook);
    }

    public static FishingEvent.Start createFishingEventStart(final Cause cause,
            final FishingBobber fishHook) {
        return new FishingEvent_Start_Impl(cause, fishHook);
    }

    public static FishingEvent.Stop createFishingEventStop(final Cause cause,
            final FishingBobber fishHook, final List<Transaction<ItemStackSnapshot>> transactions) {
        return new FishingEvent_Stop_Impl(cause, fishHook, transactions);
    }

    public static BrewingEvent.ConsumeFuel createBrewingEventConsumeFuel(final Cause cause,
            final BrewingStand brewingStand, final ItemStackSnapshot ingredient,
            final List<SlotTransaction> transactions) {
        return new BrewingEvent_ConsumeFuel_Impl(cause, brewingStand, ingredient, transactions);
    }

    public static BrewingEvent.Finish createBrewingEventFinish(final Cause cause,
            final BrewingStand brewingStand, final ItemStackSnapshot ingredient,
            final List<SlotTransaction> transactions) {
        return new BrewingEvent_Finish_Impl(cause, brewingStand, ingredient, transactions);
    }

    public static BrewingEvent.Interrupt createBrewingEventInterrupt(final Cause cause,
            final BrewingStand brewingStand, final ItemStackSnapshot ingredient) {
        return new BrewingEvent_Interrupt_Impl(cause, brewingStand, ingredient);
    }

    public static BrewingEvent.Start createBrewingEventStart(final Cause cause,
            final BrewingStand brewingStand, final ItemStackSnapshot ingredient) {
        return new BrewingEvent_Start_Impl(cause, brewingStand, ingredient);
    }

    public static BrewingEvent.Tick createBrewingEventTick(final Cause cause,
            final BrewingStand brewingStand, final ItemStackSnapshot ingredient) {
        return new BrewingEvent_Tick_Impl(cause, brewingStand, ingredient);
    }

    public static ChangeSignEvent createChangeSignEvent(final Cause cause,
            final ListValue.Immutable<Component> originalText,
            final ListValue.Mutable<Component> text, final Sign sign, final boolean frontSide) {
        return new ChangeSignEvent_Impl(cause, originalText, text, sign, frontSide);
    }

    public static CookingEvent.ConsumeFuel createCookingEventConsumeFuel(final Cause cause,
            final BlockEntity blockEntity, final Optional<ItemStackSnapshot> fuel,
            final Optional<CookingRecipe> recipe, final Optional<ResourceKey> recipeKey,
            final List<SlotTransaction> transactions) {
        return new CookingEvent_ConsumeFuel_Impl(cause, blockEntity, fuel, recipe, recipeKey, transactions);
    }

    public static CookingEvent.Finish createCookingEventFinish(final Cause cause,
            final BlockEntity blockEntity, final Optional<ItemStackSnapshot> fuel,
            final Optional<CookingRecipe> recipe, final Optional<ResourceKey> recipeKey,
            final List<SlotTransaction> transactions) {
        return new CookingEvent_Finish_Impl(cause, blockEntity, fuel, recipe, recipeKey, transactions);
    }

    public static CookingEvent.Interrupt createCookingEventInterrupt(final Cause cause,
            final BlockEntity blockEntity, final Optional<ItemStackSnapshot> fuel,
            final Optional<CookingRecipe> recipe, final Optional<ResourceKey> recipeKey) {
        return new CookingEvent_Interrupt_Impl(cause, blockEntity, fuel, recipe, recipeKey);
    }

    public static CookingEvent.Recipe.All createCookingEventRecipeAll(final Cause cause,
            final BlockEntity blockEntity, final Container container,
            final Transaction<ItemStackSnapshot> cursorTransaction,
            final Optional<ItemStackSnapshot> fuel, final Optional<CookingRecipe> recipe,
            final Optional<ResourceKey> recipeKey, final Optional<Slot> slot,
            final List<SlotTransaction> transactions) {
        return new CookingEvent_Recipe_All_Impl(cause, blockEntity, container, cursorTransaction, fuel, recipe, recipeKey, slot, transactions);
    }

    public static CookingEvent.Recipe.Single createCookingEventRecipeSingle(final Cause cause,
            final BlockEntity blockEntity, final Container container,
            final Transaction<ItemStackSnapshot> cursorTransaction,
            final Optional<ItemStackSnapshot> fuel, final Optional<CookingRecipe> recipe,
            final Optional<ResourceKey> recipeKey, final Optional<Slot> slot,
            final List<SlotTransaction> transactions) {
        return new CookingEvent_Recipe_Single_Impl(cause, blockEntity, container, cursorTransaction, fuel, recipe, recipeKey, slot, transactions);
    }

    public static CookingEvent.Start createCookingEventStart(final Cause cause,
            final BlockEntity blockEntity, final Optional<ItemStackSnapshot> fuel,
            final Optional<CookingRecipe> recipe, final Optional<ResourceKey> recipeKey) {
        return new CookingEvent_Start_Impl(cause, blockEntity, fuel, recipe, recipeKey);
    }

    public static CookingEvent.Tick createCookingEventTick(final Cause cause,
            final BlockEntity blockEntity, final ItemStackSnapshot cookingItem,
            final Optional<ItemStackSnapshot> fuel, final Optional<CookingRecipe> recipe,
            final Optional<ResourceKey> recipeKey) {
        return new CookingEvent_Tick_Impl(cause, blockEntity, cookingItem, fuel, recipe, recipeKey);
    }
}
