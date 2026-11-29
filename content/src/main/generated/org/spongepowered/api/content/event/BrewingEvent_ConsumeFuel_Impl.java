package org.spongepowered.api.content.event;

import java.lang.Override;
import java.lang.String;
import java.util.List;
import java.util.Objects;
import javax.annotation.processing.Generated;
import org.spongepowered.api.content.block.entity.carrier.BrewingStand;
import org.spongepowered.api.event.Cause;
import org.spongepowered.api.event.impl.AbstractEvent;
import org.spongepowered.api.item.inventory.ItemStackSnapshot;
import org.spongepowered.api.item.inventory.transaction.SlotTransaction;
import org.spongepowered.eventgen.annotations.internal.GeneratedEvent;

@Generated("org.spongepowered.eventimplgen.processor.EventImplGenProcessor")
@GeneratedEvent(
        source = org.spongepowered.api.content.event.block.entity.BrewingEvent.ConsumeFuel.class,
        version = "8.1.0"
)
final class BrewingEvent_ConsumeFuel_Impl extends AbstractEvent implements org.spongepowered.api.content.event.block.entity.BrewingEvent.ConsumeFuel {
    private BrewingStand brewingStand;

    private boolean cancelled;

    private Cause cause;

    private ItemStackSnapshot ingredient;

    private List<SlotTransaction> transactions;

    BrewingEvent_ConsumeFuel_Impl(final Cause cause, final BrewingStand brewingStand,
            final ItemStackSnapshot ingredient, final List<SlotTransaction> transactions) {
        this.cause = Objects.requireNonNull(cause, "The property 'cause' was not provided!");
        this.brewingStand = Objects.requireNonNull(brewingStand, "The property 'brewingStand' was not provided!");
        this.ingredient = Objects.requireNonNull(ingredient, "The property 'ingredient' was not provided!");
        this.transactions = Objects.requireNonNull(transactions, "The property 'transactions' was not provided!");
        super.init();
    }

    @Override
    public BrewingStand brewingStand() {
        return this.brewingStand;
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
    public ItemStackSnapshot ingredient() {
        return this.ingredient;
    }

    @Override
    public List<SlotTransaction> transactions() {
        return this.transactions;
    }

    @Override
    public String toString() {
        return "ConsumeFuel{"
            + "brewingStand=" + this.brewingStand()
            + ", cancelled=" + this.isCancelled()
            + ", cause=" + this.cause()
            + ", ingredient=" + this.ingredient()
            + ", transactions=" + this.transactions()
            + '}';
        }
    }
