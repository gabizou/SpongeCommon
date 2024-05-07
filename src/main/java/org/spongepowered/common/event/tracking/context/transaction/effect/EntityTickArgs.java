package org.spongepowered.common.event.tracking.context.transaction.effect;

import net.minecraft.world.entity.Entity;

import java.util.function.Consumer;

public record EntityTickArgs(
    Consumer<net.minecraft.world.entity.Entity> consumer,
    Entity entity
) implements ProcessingSideEffect.Args {
}
