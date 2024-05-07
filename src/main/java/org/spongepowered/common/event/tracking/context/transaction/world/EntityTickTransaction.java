package org.spongepowered.common.event.tracking.context.transaction.world;

import com.google.common.collect.ImmutableList;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.event.Cause;
import org.spongepowered.api.event.CauseStackManager;
import org.spongepowered.api.event.entity.TickEntityEvent;
import org.spongepowered.common.event.tracking.PhaseContext;
import org.spongepowered.common.event.tracking.context.transaction.GameTransaction;
import org.spongepowered.common.event.tracking.context.transaction.type.TransactionTypes;
import org.spongepowered.common.util.PrettyPrinter;

import java.util.Optional;
import java.util.function.BiConsumer;

public class EntityTickTransaction extends GameTransaction<TickEntityEvent.Composite> {

    protected EntityTickTransaction() {
        super(TransactionTypes.ENTITY_TICK.get());
    }

    @Override
    public Optional<BiConsumer<PhaseContext<@NonNull ?>, CauseStackManager.StackFrame>> getFrameMutator(@Nullable GameTransaction<@NonNull ?> parent) {
        return Optional.empty();
    }

    @Override
    public void addToPrinter(PrettyPrinter printer) {

    }

    @Override
    public Optional<TickEntityEvent.Composite> generateEvent(PhaseContext<@NonNull ?> context, @Nullable GameTransaction<@NonNull ?> parent, ImmutableList<GameTransaction<TickEntityEvent.Composite>> gameTransactions, Cause currentCause) {
        return Optional.empty();
    }

    @Override
    public void restore(PhaseContext<@NonNull ?> context, TickEntityEvent.Composite event) {

    }

    @Override
    public boolean markCancelledTransactions(TickEntityEvent.Composite event, ImmutableList<? extends GameTransaction<TickEntityEvent.Composite>> gameTransactions) {
        return false;
    }
}
