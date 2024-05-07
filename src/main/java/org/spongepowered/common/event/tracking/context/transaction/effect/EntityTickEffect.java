package org.spongepowered.common.event.tracking.context.transaction.effect;

import org.spongepowered.common.event.tracking.context.transaction.pipeline.EntityTickPipeline;

public class EntityTickEffect implements ProcessingSideEffect.Simple<EntityTickPipeline, EntityTickArgs, Void> {
    private static final class Holder {
        static final EntityTickEffect INSTANCE = new EntityTickEffect();
    }
    public static EntityTickEffect getInstance() {
        return Holder.INSTANCE;
    }
    private EntityTickEffect() {
    }
    @Override
    public EffectResult<Void> processSideEffect(EntityTickPipeline pipeline, Void oldState, EntityTickArgs args) {
        args.consumer().accept(args.entity());
        return EffectResult.nullReturn();
    }
}
