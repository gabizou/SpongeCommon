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

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.authlib.yggdrasil.ProfileResult;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.login.ClientboundHelloPacket;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.network.protocol.login.ServerboundKeyPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import net.minecraft.util.Crypt;
import net.minecraft.util.CryptException;
import org.spongepowered.common.mixin.gametest.MinecraftServerAccessor_GameTest;

import java.lang.reflect.Proxy;
import java.util.UUID;

/**
 * Logs a client in to an online-mode server without a network or Mojang's
 * session servers: the connection sits on an embedded channel and the session
 * service accepts everyone.
 *
 * <p>The server is put in online mode with a key pair and that session
 * service until {@link #close()}.</p>
 */
public final class AuthenticatedLogin implements AutoCloseable {

    private final MinecraftServer server;
    private final boolean usedAuthentication;
    private final Services services;
    private final EmbeddedChannel channel;
    private final ServerLoginPacketListenerImpl listener;

    public AuthenticatedLogin(final MinecraftServer server) throws CryptException {
        this.server = server;
        this.usedAuthentication = server.usesAuthentication();
        this.services = server.services();

        final MinecraftSessionService acceptEveryone = (MinecraftSessionService) Proxy.newProxyInstance(
            MinecraftSessionService.class.getClassLoader(), new Class<?>[] {MinecraftSessionService.class},
            (proxy, method, args) -> method.getName().equals("hasJoinedServer")
                ? new ProfileResult(new GameProfile(UUID.randomUUID(), (String) args[0]))
                : null);
        server.setUsesAuthentication(true);
        ((MinecraftServerAccessor_GameTest) server).accessor$keyPair(Crypt.generateKeyPair());
        ((MinecraftServerAccessor_GameTest) server).accessor$services(new Services(acceptEveryone, this.services.servicesKeySet(),
            this.services.profileRepository(), this.services.nameToIdCache(), this.services.profileResolver()));

        final Connection connection = new Connection(PacketFlow.SERVERBOUND);
        // The handlers encryption is inserted next to
        this.channel = new EmbeddedChannel(
            new ChannelInboundHandlerAdapter(), new ChannelOutboundHandlerAdapter(), connection);
        this.channel.pipeline().replace(this.channel.pipeline().first(), "splitter", new ChannelInboundHandlerAdapter());
        this.channel.pipeline().replace(ChannelOutboundHandlerAdapter.class, "prepender", new ChannelOutboundHandlerAdapter());
        this.listener = new ServerLoginPacketListenerImpl(server, connection, false);
    }

    /**
     * Sends the hello and key packets a client would. The server then asks
     * the session service off-thread and carries on with the login from there.
     */
    public void authenticate(final String name) throws CryptException {
        this.listener.handleHello(new ServerboundHelloPacket(name, UUID.randomUUID()));
        this.channel.runPendingTasks();
        final ClientboundHelloPacket hello = this.channel.readOutbound();
        this.listener.handleKey(new ServerboundKeyPacket(Crypt.generateSecretKey(), hello.getPublicKey(), hello.getChallenge()));
    }

    @Override
    public void close() {
        this.server.setUsesAuthentication(this.usedAuthentication);
        ((MinecraftServerAccessor_GameTest) this.server).accessor$keyPair(null); // the game test server never has one
        ((MinecraftServerAccessor_GameTest) this.server).accessor$services(this.services);
        this.channel.close();
    }
}
