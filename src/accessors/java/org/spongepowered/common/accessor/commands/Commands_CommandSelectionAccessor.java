package org.spongepowered.common.accessor.commands;

import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Commands.CommandSelection.class)
public interface Commands_CommandSelectionAccessor {

    @Accessor("includeDedicated") boolean accessor$includeDedicated();

}
