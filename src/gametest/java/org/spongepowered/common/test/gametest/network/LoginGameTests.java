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
package org.spongepowered.common.test.gametest.network;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.notifications.EmptyNotificationService;
import net.minecraft.util.CryptException;
import org.spongepowered.common.test.gametest.GameTest;
import org.spongepowered.common.test.gametest.GameTestGroup;

import java.util.concurrent.atomic.AtomicBoolean;

@GameTestGroup("login")
public final class LoginGameTests {

    // Vanilla reports the activity from handleKey, which Sponge overwrites to authenticate on its own thread pool.
    // The monitor reports at most once every 30 seconds, so only one test in a run can wait for it.
    @GameTest(maxTicks = 100)
    void authenticatedLoginReportsActivity(final GameTestHelper helper) throws CryptException {
        final MinecraftServer server = helper.getLevel().getServer();
        final AtomicBoolean reported = new AtomicBoolean();
        server.notificationManager().registerService(new EmptyNotificationService() {
            @Override
            public void serverActivityOccured() {
                reported.set(true);
            }
        });

        final AuthenticatedLogin login = new AuthenticatedLogin(server);
        login.authenticate("LoginActivity");
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(reported.get(), "The authenticated login reported no server activity"))
            .thenExecute(login::close)
            .thenSucceed();
    }
}
