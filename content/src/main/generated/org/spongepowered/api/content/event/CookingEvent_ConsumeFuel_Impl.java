package org.spongepowered.api.content.event;

import java.lang.Override;
import java.lang.String;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.annotation.processing.Generated;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.block.entity.BlockEntity;
import org.spongepowered.api.content.item.recipe.cooking.CookingRecipe;
import org.spongepowered.api.event.Cause;
import org.spongepowered.api.event.impl.AbstractEvent;
import org.spongepowered.api.item.inventory.ItemStackSnapshot;
import org.spongepowered.api.item.inventory.transaction.SlotTransaction;
import org.spongepowered.eventgen.annotations.internal.GeneratedEvent;

@Generated("org.spongepowered.eventimplgen.processor.EventImplGenProcessor")
@GeneratedEvent(
        source = org.spongepowered.api.content.event.block.entity.CookingEvent.ConsumeFuel.class,
        version = "8.1.0"
)
final class CookingEvent_ConsumeFuel_Impl extends AbstractEvent implements org.spongepowered.api.content.event.block.entity.CookingEvent.ConsumeFuel {
    private BlockEntity blockEntity;

    private boolean cancelled;

    private Cause cause;

    private Optional<ItemStackSnapshot> fuel;

    private Optional<CookingRecipe> recipe;

    private Optional<ResourceKey> recipeKey;

    private List<SlotTransaction> transactions;

    CookingEvent_ConsumeFuel_Impl(final Cause cause, final BlockEntity blockEntity,
            final Optional<ItemStackSnapshot> fuel, final Optional<CookingRecipe> recipe,
            final Optional<ResourceKey> recipeKey, final List<SlotTransaction> transactions) {
        this.cause = Objects.requireNonNull(cause, "The property 'cause' was not provided!");
        this.blockEntity = Objects.requireNonNull(blockEntity, "The property 'blockEntity' was not provided!");
        this.fuel = Objects.requireNonNull(fuel, "The property 'fuel' was not provided!");
        this.recipe = Objects.requireNonNull(recipe, "The property 'recipe' was not provided!");
        this.recipeKey = Objects.requireNonNull(recipeKey, "The property 'recipeKey' was not provided!");
        this.transactions = Objects.requireNonNull(transactions, "The property 'transactions' was not provided!");
        super.init();
    }

    @Override
    public BlockEntity blockEntity() {
        return this.blockEntity;
    }

    @Override
    public boolean isCancelled() {
        return this.cancelled;
    }

    @Override
    public void setCancelled(final boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public Cause cause() {
        return this.cause;
    }

    @Override
    public Optional<ItemStackSnapshot> fuel() {
        return this.fuel;
    }

    @Override
    public Optional<CookingRecipe> recipe() {
        return this.recipe;
    }

    @Override
    public Optional<ResourceKey> recipeKey() {
        return this.recipeKey;
    }

    @Override
    public List<SlotTransaction> transactions() {
        return this.transactions;
    }

    @Override
    public String toString() {
        return "ConsumeFuel{"
            + "blockEntity=" + this.blockEntity()
            + ", cancelled=" + this.isCancelled()
            + ", cause=" + this.cause()
            + ", fuel=" + this.fuel()
            + ", recipe=" + this.recipe()
            + ", recipeKey=" + this.recipeKey()
            + ", transactions=" + this.transactions()
            + '}';
        }
    }
