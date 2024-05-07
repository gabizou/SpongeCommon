package org.spongepowered.api.event.entity;

import org.spongepowered.api.entity.Entity;
import org.spongepowered.api.event.Cancellable;
import org.spongepowered.api.event.CompositeEvent;
import org.spongepowered.api.event.Event;
import org.spongepowered.api.util.annotation.eventgen.AbsoluteSortPosition;

public interface TickEntityEvent extends Event {

    @AbsoluteSortPosition(1)
    Entity entity();

    interface Pre extends TickEntityEvent, Cancellable {

    }

    interface Composite extends TickEntityEvent, CompositeEvent<TickEntityEvent> {

    }

}
