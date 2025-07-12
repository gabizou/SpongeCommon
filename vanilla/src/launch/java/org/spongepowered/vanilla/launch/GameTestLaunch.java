/*
 * This file is part of Sponge, licensed under the MIT License (MIT).
 *
 * Copyright (c) SpongePowered <https://www.spongepowered.org>
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.spongepowered.vanilla.launch;

import com.google.inject.Stage;
import net.minecraft.server.Main;
import org.spongepowered.common.launch.Launch;
import org.spongepowered.vanilla.applaunch.plugin.VanillaPluginPlatform;

public class GameTestLaunch extends VanillaLaunch {
    private final boolean isServer;

    protected GameTestLaunch(final VanillaPluginPlatform pluginPlatform, final boolean isServer) {
        super(pluginPlatform, Stage.DEVELOPMENT);
        this.isServer = isServer;
    }

    public static void launch(final VanillaPluginPlatform pluginPlatform, final Boolean isServer, final String[] args) {
        final GameTestLaunch launcher = new GameTestLaunch(pluginPlatform, isServer);
        Launch.setInstance(launcher);
        launcher.launchPlatform(args);
    }

    @Override
    public boolean dedicatedServer() {
        return this.isServer;
    }

    @Override
    protected void performBootstrap(final String[] args) {
        this.logger().info("Running game tests...");
        VanillaBootstrap.perform("server game tests", () -> this.performGameTests(args));
    }


    private void performGameTests(final String[] args) {
        System.setProperty("sponge.gametest", "true");
        System.setProperty("sponge.gameTestServer", "true");
        Main.main(args);
        System.exit(0);
    }
}
