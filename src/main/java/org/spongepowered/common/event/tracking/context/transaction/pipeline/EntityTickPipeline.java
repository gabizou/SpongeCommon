package org.spongepowered.common.event.tracking.context.transaction.pipeline;

import net.minecraft.world.entity.Entity;
import org.spongepowered.common.event.tracking.PhaseContext;
import org.spongepowered.common.event.tracking.context.transaction.EffectTransactor;
import org.spongepowered.common.event.tracking.context.transaction.ResultingTransactionBySideEffect;
import org.spongepowered.common.event.tracking.context.transaction.effect.EntityTickArgs;
import org.spongepowered.common.event.tracking.context.transaction.effect.EntityTickEffect;

import java.util.function.Consumer;

public class EntityTickPipeline {

    private static final class Holder {
        static final EntityTickPipeline INSTANCE = new EntityTickPipeline();
    }

    private EntityTickPipeline() {
    }

    public static void tick(final PhaseContext<?> context, final Consumer<Entity> consumer, final Entity entity) {
        final var effect = new ResultingTransactionBySideEffect<>(EntityTickEffect.getInstance());
        try (final EffectTransactor ignored = context.getTransactor().pushEffect(effect)) {
            effect.effect.processSideEffect(Holder.INSTANCE, null, new EntityTickArgs(consumer, entity));
        }
    }
}
