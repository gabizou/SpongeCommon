package org.spongepowered.vanilla.mixin.ide.core.client;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(Minecraft.class)
public class MinecraftMixin_Debug {

    /**
     * @reason Disable the self test of the Minecraft client in development environments.
     * @author gabizou - June 5th, 2024
     */
    @Overwrite
    private void selfTest() {
        // Do nothing
    }
}
