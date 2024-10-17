package org.spongepowered.common.data.builder.meta;

import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.UseCooldown;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.data.meta.CooldownGroup;
import org.spongepowered.api.data.persistence.AbstractDataBuilder;
import org.spongepowered.api.data.persistence.DataBuilder;
import org.spongepowered.api.data.persistence.DataQuery;
import org.spongepowered.api.data.persistence.DataView;
import org.spongepowered.api.data.persistence.InvalidDataException;
import org.spongepowered.api.util.Ticks;

import java.util.Optional;

@SuppressWarnings("deprecation")
public class CooldownGroupBuilder extends AbstractDataBuilder<CooldownGroup> implements CooldownGroup.Builder,
    DataBuilder<CooldownGroup> {

    private @Nullable Ticks cooldown;
    private @Nullable ResourceKey group;

    public CooldownGroupBuilder() {
        super(CooldownGroup.class, SharedConstants.DATA_PACK_FORMAT);
    }

    @Override
    public CooldownGroup.Builder cooldown(Ticks cooldown) {
        this.cooldown = cooldown;
        return this;
    }

    @Override
    public CooldownGroup.Builder group(ResourceKey group) {
        this.group = group;
        return this;
    }

    @Override
    public CooldownGroup.Builder reset() {
        this.cooldown = null;
        this.group = null;
        return this;
    }

    @Override
    public CooldownGroup build() {
        if (this.cooldown == null) {
            throw new IllegalStateException("Cooldown is not set");
        }
        return (CooldownGroup) (Object) new UseCooldown(this.cooldown.minecraftSeconds(Sponge.server()), Optional.of((ResourceLocation) (Object) this.group));
    }

    @Override
    protected Optional<CooldownGroup> buildContent(DataView container) throws InvalidDataException {
        if (!container.contains(DataQuery.of("seconds"))) {
            return Optional.empty();
        }
        final var seconds = container.getFloat(DataQuery.of("seconds")).orElseThrow(() -> new InvalidDataException("Missing seconds"));
        @Nullable ResourceKey group = container.getString(DataQuery.of("cooldown_group"))
            .map(ResourceKey::resolve)
            .orElse(null);
        return Optional.of((CooldownGroup) (Object) new UseCooldown(seconds, Optional.ofNullable((ResourceLocation) (Object) group)));
    }

    @Override
    public CooldownGroup.Builder from(CooldownGroup value) {
        this.cooldown = value.cooldown();
        this.group = value.group().orElse(null);
        return this;
    }
}
