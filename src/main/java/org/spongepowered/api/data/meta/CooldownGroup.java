package org.spongepowered.api.data.meta;

import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.ResourceKeyed;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.data.persistence.DataBuilder;
import org.spongepowered.api.data.persistence.DataSerializable;
import org.spongepowered.api.entity.living.player.CooldownTracker;
import org.spongepowered.api.item.ItemType;
import org.spongepowered.api.item.inventory.ItemStackLike;
import org.spongepowered.api.registry.DefaultedRegistryType;
import org.spongepowered.api.util.CopyableBuilder;
import org.spongepowered.api.util.Ticks;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Represents a designated identified group for an {@link ItemStackLike}'s usage cooldown, mainly used
 * by the {@link CooldownTracker} to track cooldowns of item usage. This can be used to differentiate
 * a cooldown from an {@link ItemType#key(DefaultedRegistryType)} if the {@link ItemStackLike} is
 * customized in some additional way. There is no restriction to the {@link ResourceKey} used for
 * the group, nor is it required that the group is unique amongst items.
 */
public interface CooldownGroup extends DataSerializable {

    static CooldownGroup of(ResourceKey group, Ticks cooldown) {
        return Sponge.game().builderProvider().provide(CooldownGroup.Builder.class).group(group).cooldown(cooldown).build();
    }

    static CooldownGroup of(Supplier<ResourceKey> group, Supplier<Ticks> cooldown) {
        return of(group.get(), cooldown.get());
    }

    static CooldownGroup of(ResourceKeyed group, Ticks cooldown) {
        return of(group.key(), cooldown);
    }

    Ticks cooldown();

    Optional<ResourceKey> group();

    interface Builder extends org.spongepowered.api.util.Builder<CooldownGroup, CooldownGroup.Builder>, CopyableBuilder<CooldownGroup, CooldownGroup.Builder>,
        DataBuilder<CooldownGroup> {

        Builder cooldown(Ticks cooldown);

        Builder group(ResourceKey group);

        CooldownGroup build();
    }

}
