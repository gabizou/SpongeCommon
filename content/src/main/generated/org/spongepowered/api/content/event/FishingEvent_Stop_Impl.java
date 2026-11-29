package org.spongepowered.api.content.event;

import java.lang.Override;
import java.lang.String;
import java.util.List;
import java.util.Objects;
import javax.annotation.processing.Generated;
import org.spongepowered.api.content.entity.projectile.FishingBobber;
import org.spongepowered.api.data.Transaction;
import org.spongepowered.api.event.Cause;
import org.spongepowered.api.event.impl.AbstractEvent;
import org.spongepowered.api.item.inventory.ItemStackSnapshot;
import org.spongepowered.eventgen.annotations.internal.GeneratedEvent;

@Generated("org.spongepowered.eventimplgen.processor.EventImplGenProcessor")
@GeneratedEvent(
        source = org.spongepowered.api.content.event.action.FishingEvent.Stop.class,
        version = "8.1.0"
)
final class FishingEvent_Stop_Impl extends AbstractEvent implements org.spongepowered.api.content.event.action.FishingEvent.Stop {
    private boolean cancelled;

    private Cause cause;

    private FishingBobber fishHook;

    private List<Transaction<ItemStackSnapshot>> transactions;

    FishingEvent_Stop_Impl(final Cause cause, final FishingBobber fishHook,
            final List<Transaction<ItemStackSnapshot>> transactions) {
        this.cause = Objects.requireNonNull(cause, "The property 'cause' was not provided!");
        this.fishHook = Objects.requireNonNull(fishHook, "The property 'fishHook' was not provided!");
        this.transactions = Objects.requireNonNull(transactions, "The property 'transactions' was not provided!");
        super.init();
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
    public FishingBobber fishHook() {
        return this.fishHook;
    }

    @Override
    public List<Transaction<ItemStackSnapshot>> transactions() {
        return this.transactions;
    }

    @Override
    public String toString() {
        return "Stop{"
            + "cancelled=" + this.isCancelled()
            + ", cause=" + this.cause()
            + ", fishHook=" + this.fishHook()
            + ", transactions=" + this.transactions()
            + '}';
        }
    }
