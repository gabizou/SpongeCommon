package org.spongepowered.vanilla.mixin.plugin;

import org.spongepowered.common.mixin.plugin.AbstractMixinConfigPlugin;

public class IDEDebugPlugin extends AbstractMixinConfigPlugin {

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return Boolean.parseBoolean(System.getProperty("sponge.enableIDE", "false"));
    }

}
