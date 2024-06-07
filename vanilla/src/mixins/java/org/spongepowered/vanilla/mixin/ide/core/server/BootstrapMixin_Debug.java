package org.spongepowered.vanilla.mixin.ide.core.server;

import net.minecraft.server.Bootstrap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(Bootstrap.class)
public class BootstrapMixin_Debug {

    /**
     * @reason Disable the validation of the Minecraft server in development environments.
     * @author gabizou - June 5th, 2024
     */
    @Overwrite
    public static void validate() {
        // Do nothing
    }

}
