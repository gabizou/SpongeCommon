package org.spongepowered.api.content.event;

import java.lang.Override;
import java.lang.String;
import java.util.Objects;
import javax.annotation.processing.Generated;
import org.spongepowered.api.content.entity.projectile.FishingBobber;
import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.event.Cause;
import org.spongepowered.api.event.impl.AbstractEvent;
import org.spongepowered.eventgen.annotations.internal.GeneratedEvent;

@Generated("org.spongepowered.eventimplgen.processor.EventImplGenProcessor")
@GeneratedEvent(
        source = org.spongepowered.api.content.event.action.FishingEvent.HookEntity.class,
        version = "8.1.0"
)
final class FishingEvent_HookEntity_Impl extends AbstractEvent implements org.spongepowered.api.content.event.action.FishingEvent.HookEntity {
    private boolean cancelled;

    private Cause cause;

    private Entity entity;

    private FishingBobber fishHook;

    FishingEvent_HookEntity_Impl(final Cause cause, final Entity entity,
            final FishingBobber fishHook) {
        this.cause = Objects.requireNonNull(cause, "The property 'cause' was not provided!");
        this.entity = Objects.requireNonNull(entity, "The property 'entity' was not provided!");
        this.fishHook = Objects.requireNonNull(fishHook, "The property 'fishHook' was not provided!");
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
    public Entity entity() {
        return this.entity;
    }

    @Override
    public FishingBobber fishHook() {
        return this.fishHook;
    }

    @Override
    public String toString() {
        return "HookEntity{"
            + "cancelled=" + this.isCancelled()
            + ", cause=" + this.cause()
            + ", entity=" + this.entity()
            + ", fishHook=" + this.fishHook()
            + '}';
        }
    }
