package org.spongepowered.vanilla.applaunch.handler.gametest;

import org.spongepowered.common.applaunch.AppLaunch;
import org.spongepowered.vanilla.applaunch.AppLaunchTarget;
import org.spongepowered.vanilla.applaunch.handler.AbstractVanillaLaunchHandler;
import org.spongepowered.vanilla.applaunch.plugin.VanillaPluginPlatform;

public class ServerTestLaunchHandler extends AbstractVanillaLaunchHandler {
    @Override
    public AppLaunchTarget target() {
        return AppLaunchTarget.SERVER_GAME_TEST;
    }

    @Override
    protected void launchSponge(Module module, String[] arguments) throws Exception {
        Class.forName(module, "org.spongepowered.vanilla.launch.IntegrationTestLaunch")
            .getMethod("launch", VanillaPluginPlatform.class, Boolean.class, String[].class)
            .invoke(null, AppLaunch.pluginPlatform(), /* isServer = */ Boolean.TRUE, arguments);
    }
}
