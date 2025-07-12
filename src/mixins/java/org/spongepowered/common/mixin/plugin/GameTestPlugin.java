package org.spongepowered.common.mixin.plugin;

import org.spongepowered.common.gametest.GameTestMachine;

public class GameTestPlugin extends AbstractMixinConfigPlugin {

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return GameTestMachine.isGameTestEnabled();
    }

}
