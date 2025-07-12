package org.spongepowered.common.gametest;

import net.minecraft.SharedConstants;
import org.spongepowered.common.launch.Launch;

public class GameTestMachine {

    public static boolean isGameTestEnabled() {
        return Launch.instance().developerEnvironment() && (SharedConstants.IS_RUNNING_IN_IDE || Boolean.getBoolean("sponge.gametest"));
    }

    public static boolean isGameTestServer() {
        return Launch.instance().developerEnvironment() && Boolean.getBoolean("sponge.gameTestServer");
    }

}
