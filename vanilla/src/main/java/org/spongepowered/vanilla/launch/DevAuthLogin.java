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


import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Opt-in real-account login for the dev client, done by
 * <a href="https://github.com/DJtheRedstoner/DevAuth">DevAuth</a> when it is on the classpath
 * and {@code -Ddevauth.enabled=true} is set (the build does both with {@code -PdevAuth}).
 *
 * <p>Unless {@code devauth.configDir} is set, DevAuth's token file is kept AES-GCM encrypted in
 * {@code ~/.devauth} and only exists in plaintext in a private temp directory while DevAuth is
 * logging in. The key is held by the operating system's per-user secret store: the login keychain
 * on macOS, the Secret Service ({@code secret-tool}) on Linux, DPAPI on Windows. Without one,
 * DevAuth runs unchanged with its own plaintext {@code ~/.devauth}.</p>
 */
final class DevAuthLogin {

    private static final String SERVICE = "sponge-devauth";
    private static final String TOKENS = "microsoft_accounts.json";
    private static final Path HOME = Path.of(System.getProperty("user.home"), ".devauth");
    private static final String OS = System.getProperty("os.name").toLowerCase(Locale.ROOT);
    private static final String USER = System.getProperty("user.name");
    // Windows has no secret store with a command line, so the key is a DPAPI blob only this user can unwrap
    private static final Path DPAPI_KEY = DevAuthLogin.HOME.resolve("key.dpapi");
    private static final String DPAPI = "Add-Type -AssemblyName System.Security; [Convert]::ToBase64String("
        + "[Security.Cryptography.ProtectedData]::%s([Convert]::FromBase64String([Console]::In.ReadLine()), $null, 'CurrentUser'))";

    static String[] apply(final String[] args) {
        if (!Boolean.getBoolean("devauth.enabled")) {
            return args;
        }
        try {
            if (System.getProperty("devauth.configDir") != null) {
                return DevAuthLogin.login(args);
            }
            final byte[] key = DevAuthLogin.key();
            if (key == null) {
                LogManager.getLogger("DevAuth").warn("No usable OS secret store, DevAuth keeps its tokens unencrypted in {}", DevAuthLogin.HOME);
                return DevAuthLogin.login(args);
            }
            return DevAuthLogin.sealedLogin(args, key);
        } catch (final Exception e) {
            throw new RuntimeException("DevAuth login failed (drop -PdevAuth / -Ddevauth.enabled to start offline)", e);
        }
    }

    private static String[] login(final String[] args) throws ReflectiveOperationException {
        final Class<?> devAuth = Class.forName("me.djtheredstoner.devauth.common.DevAuth");
        return (String[]) devAuth.getMethod("processArguments", String[].class)
            .invoke(devAuth.getConstructor().newInstance(), (Object) args);
    }

    private static String[] sealedLogin(final String[] args, final byte[] key) throws Exception {
        final String account = System.getProperty("devauth.account", "main");
        final Path sealedFile = DevAuthLogin.HOME.resolve(DevAuthLogin.TOKENS + ".enc");
        final Path dir = Files.createTempDirectory("sponge-devauth"); // owner-only on POSIX, inside the user profile on Windows
        final Path tokens = dir.resolve(DevAuthLogin.TOKENS);
        final Path config = dir.resolve("config.toml");
        try {
            Files.writeString(config, "defaultAccount = \"" + account + "\"\n[accounts." + account + "]\ntype = \"microsoft\"\n");
            // DevAuth logs a stack trace for a missing file, so the first login starts from an empty one
            Files.write(tokens, Files.exists(sealedFile)
                ? DevAuthLogin.crypt(Cipher.DECRYPT_MODE, key, Files.readAllBytes(sealedFile))
                : "{\"version\":1}".getBytes(StandardCharsets.UTF_8));
            System.setProperty("devauth.configDir", dir.toString());
            return DevAuthLogin.login(args);
        } finally {
            System.clearProperty("devauth.configDir");
            // DevAuth rewrites the file on every login, also when it fails, so always seal what it left
            if (Files.exists(tokens)) {
                Files.createDirectories(DevAuthLogin.HOME);
                Files.write(sealedFile, DevAuthLogin.crypt(Cipher.ENCRYPT_MODE, key, Files.readAllBytes(tokens)));
            }
            Files.deleteIfExists(tokens);
            Files.deleteIfExists(config);
            Files.deleteIfExists(dir);
        }
    }

    /** AES-256-GCM; the sealed form is a 12 byte nonce followed by the ciphertext. */
    private static byte[] crypt(final int mode, final byte[] rawKey, final byte[] in) throws Exception {
        final SecretKeySpec key = new SecretKeySpec(rawKey, "AES");
        final Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        if (mode == Cipher.ENCRYPT_MODE) {
            final byte[] nonce = new byte[12];
            new SecureRandom().nextBytes(nonce);
            cipher.init(mode, key, new GCMParameterSpec(128, nonce));
            return ByteBuffer.allocate(12 + cipher.getOutputSize(in.length)).put(nonce).put(cipher.doFinal(in)).array();
        }
        cipher.init(mode, key, new GCMParameterSpec(128, in, 0, 12));
        return cipher.doFinal(in, 12, in.length - 12);
    }

    /** The key from the OS secret store, created on first use; null when the store does not hold it afterwards. */
    private static byte[] key() throws IOException {
        String key = DevAuthLogin.loadKey();
        if (key == null) {
            final byte[] fresh = new byte[32];
            new SecureRandom().nextBytes(fresh);
            DevAuthLogin.storeKey(Base64.getEncoder().encodeToString(fresh));
            key = DevAuthLogin.loadKey();
        }
        return key == null ? null : Base64.getDecoder().decode(key);
    }

    private static String loadKey() throws IOException {
        if (DevAuthLogin.OS.contains("mac")) {
            return DevAuthLogin.run(null, "/usr/bin/security", "find-generic-password", "-s", DevAuthLogin.SERVICE, "-a", DevAuthLogin.USER, "-w");
        } else if (DevAuthLogin.OS.contains("win")) {
            return Files.exists(DevAuthLogin.DPAPI_KEY)
                ? DevAuthLogin.run(Files.readString(DevAuthLogin.DPAPI_KEY), "powershell", "-NoProfile", "-NonInteractive", "-Command", String.format(DevAuthLogin.DPAPI, "Unprotect"))
                : null;
        }
        return DevAuthLogin.run(null, "secret-tool", "lookup", "service", DevAuthLogin.SERVICE, "account", DevAuthLogin.USER);
    }

    // The key always travels over stdin: argv is visible to other users in ps
    private static void storeKey(final String key) throws IOException {
        if (DevAuthLogin.OS.contains("mac")) {
            DevAuthLogin.run("add-generic-password -s " + DevAuthLogin.SERVICE + " -a " + DevAuthLogin.USER + " -w " + key, "/usr/bin/security", "-i");
        } else if (DevAuthLogin.OS.contains("win")) {
            final String blob = DevAuthLogin.run(key, "powershell", "-NoProfile", "-NonInteractive", "-Command", String.format(DevAuthLogin.DPAPI, "Protect"));
            if (blob != null) {
                Files.createDirectories(DevAuthLogin.HOME);
                Files.writeString(DevAuthLogin.DPAPI_KEY, blob);
            }
        } else {
            DevAuthLogin.run(key, "secret-tool", "store", "--label=Sponge DevAuth", "service", DevAuthLogin.SERVICE, "account", DevAuthLogin.USER);
        }
    }

    /** Runs a command with one line on stdin; its trimmed output, or null when it is missing, fails or prints nothing. */
    private static String run(final String stdin, final String... command) {
        try {
            final Process process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            if (stdin != null) {
                process.getOutputStream().write((stdin + "\n").getBytes(StandardCharsets.UTF_8));
            }
            process.getOutputStream().close();
            final String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            return process.waitFor() == 0 && !out.isEmpty() ? out : null;
        } catch (final IOException | InterruptedException e) {
            return null;
        }
    }

    private DevAuthLogin() {
    }
}
