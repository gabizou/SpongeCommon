package org.spongepowered.api.content.event;

import java.lang.Override;
import java.lang.String;
import java.util.Objects;
import javax.annotation.processing.Generated;
import net.kyori.adventure.text.Component;
import org.spongepowered.api.content.block.entity.Sign;
import org.spongepowered.api.content.event.block.entity.ChangeSignEvent;
import org.spongepowered.api.data.value.ListValue;
import org.spongepowered.api.event.Cause;
import org.spongepowered.api.event.impl.AbstractEvent;
import org.spongepowered.eventgen.annotations.internal.GeneratedEvent;

@Generated("org.spongepowered.eventimplgen.processor.EventImplGenProcessor")
@GeneratedEvent(
        source = ChangeSignEvent.class,
        version = "8.1.0"
)
final class ChangeSignEvent_Impl extends AbstractEvent implements ChangeSignEvent {
    private boolean cancelled;

    private Cause cause;

    private boolean frontSide;

    private ListValue.Immutable<Component> originalText;

    private Sign sign;

    private ListValue.Mutable<Component> text;

    ChangeSignEvent_Impl(final Cause cause, final ListValue.Immutable<Component> originalText,
            final ListValue.Mutable<Component> text, final Sign sign, final boolean frontSide) {
        this.cause = Objects.requireNonNull(cause, "The property 'cause' was not provided!");
        this.originalText = Objects.requireNonNull(originalText, "The property 'originalText' was not provided!");
        this.text = Objects.requireNonNull(text, "The property 'text' was not provided!");
        this.sign = Objects.requireNonNull(sign, "The property 'sign' was not provided!");
        this.frontSide = frontSide;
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
    public boolean isFrontSide() {
        return this.frontSide;
    }

    @Override
    public ListValue.Immutable<Component> originalText() {
        return this.originalText;
    }

    @Override
    public Sign sign() {
        return this.sign;
    }

    @Override
    public ListValue.Mutable<Component> text() {
        return this.text;
    }

    @Override
    public String toString() {
        return "ChangeSignEvent{"
            + "cancelled=" + this.isCancelled()
            + ", cause=" + this.cause()
            + ", frontSide=" + this.isFrontSide()
            + ", originalText=" + this.originalText()
            + ", sign=" + this.sign()
            + ", text=" + this.text()
            + '}';
        }
    }
