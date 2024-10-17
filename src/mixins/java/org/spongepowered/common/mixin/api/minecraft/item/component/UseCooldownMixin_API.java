package org.spongepowered.common.mixin.api.minecraft.item.component;

import net.minecraft.SharedConstants;
import net.minecraft.world.item.component.UseCooldown;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.data.meta.CooldownGroup;
import org.spongepowered.api.data.persistence.DataContainer;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.common.data.MemoryDataContainer;

import java.util.Optional;

@Mixin(UseCooldown.class)
public class UseCooldownMixin_API implements CooldownGroup {
    @Override
    public Ticks cooldown() {
        return null;
    }

    @Override
    public Optional<ResourceKey> group() {
        return Optional.empty();
    }

    @Override
    public int contentVersion() {
        return SharedConstants.DATA_PACK_FORMAT;
    }

    @Override
    public DataContainer toContainer() {
        return new MemoryDataContainer();
    }
}
