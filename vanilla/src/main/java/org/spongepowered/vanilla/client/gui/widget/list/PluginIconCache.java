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
package org.spongepowered.vanilla.client.gui.widget.list;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.spongepowered.plugin.PluginContainer;
import org.spongepowered.plugin.metadata.model.PluginBranding;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class PluginIconCache {

    private static final String NAMESPACE = "sponge";
    private static final String PATH_PREFIX = "plugin_icon/";
    private static final String DEFAULT_ICON_CLASSPATH = "/spongie_icon.png";
    private static final String DEFAULT_ICON_KEY = "default";
    private static final String MINECRAFT_PLUGIN_ID = "minecraft";
    private static final String MINECRAFT_ICON_CLASSPATH = "/pack.png";
    private static final String MINECRAFT_ICON_KEY = "minecraft";

    public record Icon(ResourceLocation location, int width, int height) {
    }

    private final Map<String, Optional<Icon>> cache = new HashMap<>();
    private @Nullable Optional<Icon> defaultIcon;

    public Optional<Icon> get(final PluginContainer container) {
        final String id = container.metadata().id();
        final Optional<Icon> cached = this.cache.get(id);
        if (cached != null) {
            return cached.isPresent() ? cached : this.defaultIcon();
        }

        final Optional<Icon> resolved = this.resolve(container, id);
        this.cache.put(id, resolved);
        return resolved.isPresent() ? resolved : this.defaultIcon();
    }

    private Optional<Icon> resolve(final PluginContainer container, final String id) {
        if (PluginIconCache.MINECRAFT_PLUGIN_ID.equals(id)) {
            final Optional<Icon> viaPack = this.loadVanillaPackIcon();
            if (viaPack.isPresent()) {
                return viaPack;
            }
            return this.loadFromMinecraftClassloader(PluginIconCache.MINECRAFT_ICON_CLASSPATH, PluginIconCache.MINECRAFT_ICON_KEY);
        }
        return this.load(container);
    }

    private Optional<Icon> loadVanillaPackIcon() {
        final Minecraft minecraft = Minecraft.getInstance();
        final var vanillaPack = minecraft.getResourcePackRepository().getPack("vanilla");
        if (vanillaPack == null) {
            return Optional.empty();
        }
        try (final var pack = vanillaPack.open()) {
            final var supplier = pack.getRootResource("pack.png");
            if (supplier == null) {
                return Optional.empty();
            }
            try (final InputStream stream = supplier.get()) {
                return this.registerIcon(stream, PluginIconCache.MINECRAFT_ICON_KEY);
            }
        } catch (final Exception ignored) {
            return Optional.empty();
        }
    }

    private Optional<Icon> loadFromMinecraftClassloader(final String classpathResource, final String key) {
        try (final InputStream stream = Minecraft.class.getResourceAsStream(classpathResource)) {
            if (stream == null) {
                return Optional.empty();
            }
            return this.registerIcon(stream, key);
        } catch (final IOException ignored) {
            return Optional.empty();
        }
    }

    private Optional<Icon> registerIcon(final InputStream stream, final String key) throws IOException {
        final NativeImage image = NativeImage.read(stream);
        final ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
            PluginIconCache.NAMESPACE,
            PluginIconCache.PATH_PREFIX + key);
        Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(location::toString, image));
        return Optional.of(new Icon(location, image.getWidth(), image.getHeight()));
    }

    private Optional<Icon> defaultIcon() {
        if (this.defaultIcon != null) {
            return this.defaultIcon;
        }
        this.defaultIcon = this.loadClasspath(PluginIconCache.DEFAULT_ICON_CLASSPATH, PluginIconCache.DEFAULT_ICON_KEY);
        return this.defaultIcon;
    }

    private Optional<Icon> loadClasspath(final String classpathResource, final String key) {
        try (final InputStream stream = PluginIconCache.class.getResourceAsStream(classpathResource)) {
            if (stream == null) {
                return Optional.empty();
            }
            return this.registerIcon(stream, key);
        } catch (final IOException ignored) {
            return Optional.empty();
        }
    }

    private Optional<Icon> load(final PluginContainer container) {
        final PluginBranding branding = container.metadata().branding();
        final Optional<String> iconPath = branding.icon();
        if (iconPath.isEmpty()) {
            return Optional.empty();
        }

        final String path = iconPath.get();
        try (final InputStream stream = container.openResource(path).orElse(null)) {
            if (stream == null) {
                return Optional.empty();
            }
            return this.registerIcon(stream, this.sanitize(container.metadata().id()));
        } catch (final IOException ignored) {
            return Optional.empty();
        }
    }

    private String sanitize(final String id) {
        final StringBuilder sb = new StringBuilder(id.length());
        for (int i = 0; i < id.length(); i++) {
            final char c = id.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.' || c == '/') {
                sb.append(c);
            } else if (c >= 'A' && c <= 'Z') {
                sb.append((char) (c + 32));
            } else {
                sb.append('_');
            }
        }
        return sb.toString();
    }
}
