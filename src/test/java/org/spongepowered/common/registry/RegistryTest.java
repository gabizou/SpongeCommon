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
package org.spongepowered.common.registry;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import com.google.common.reflect.ClassPath;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.content.data.type.CopperGolemPoses;
import org.spongepowered.api.content.data.type.CopperOxidations;
import org.spongepowered.api.content.data.type.SideChains;
import org.spongepowered.api.content.data.type.WolfSoundVariants;
import org.spongepowered.api.content.scoreboard.CollisionRules;
import org.spongepowered.api.content.scoreboard.Visibilities;
import org.spongepowered.api.registry.DefaultedRegistryReference;
import org.spongepowered.api.registry.Registry;
import org.spongepowered.api.registry.RegistryEntry;
import org.spongepowered.api.registry.RegistryRoots;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public class RegistryTest {

    private static Stream<Registry<?>> streamRegistries(final ResourceKey root) {
        return Stream.concat(Sponge.game().streamRegistries(root), Sponge.server().streamRegistries(root)).distinct();
    }

    private static Stream<Registry<?>> streamRegistries() {
        return Stream.concat(RegistryTest.streamRegistries(RegistryRoots.MINECRAFT), RegistryTest.streamRegistries(RegistryRoots.SPONGE));
    }

    @TestFactory
    public Stream<DynamicTest> generateRegistryFindTests() {
        return RegistryTest.streamRegistries().flatMap((Registry<?> registry) -> registry.streamEntries().map((RegistryEntry<?> entry) -> {
            final String name = "Find key " + entry.key() + " in registry " + registry.type().location() + " in " + registry.type().root();
            return dynamicTest(name, () -> {
                final Optional<? extends RegistryEntry<?>> entryByKey = registry.findEntry(entry.key());
                assertTrue(entryByKey.isPresent());
                assertEquals(entryByKey.get().value(), registry.value(entry.key())); // same key -> same value
            });
        }));
    }

    private static boolean isPublicStatic(Field field) {
        return Modifier.isPublic(field.getModifiers()) && Modifier.isStatic(field.getModifiers());
    }

    // Every catalog class (core framework and Minecraft content) is found by scanning the API packages
    // for public static DefaultedRegistryReference fields, so neither module needs @CatalogedBy to be covered.
    private static Stream<Field> streamDefaultedReferenceFields(final String packagePrefix) {
        final ClassPath classPath;
        try {
            classPath = ClassPath.from(RegistryTest.class.getClassLoader());
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
        return classPath.getTopLevelClassesRecursive(packagePrefix).stream()
                .map(ClassPath.ClassInfo::load)
                .flatMap(container -> Arrays.stream(container.getDeclaredFields()))
                .filter(field -> isPublicStatic(field) && DefaultedRegistryReference.class.isAssignableFrom(field.getType()));
    }

    private static Stream<DynamicTest> defaultedReferenceTests(final String group, final Stream<Field> fields) {
        final Set<Class<?>> ignored = Set.of(
            CollisionRules.class, CopperGolemPoses.class, CopperOxidations.class,
            SideChains.class, Visibilities.class, WolfSoundVariants.class); // TODO fix
        return fields.map(field -> {
            final String name = group + " field " + field.getDeclaringClass().getSimpleName() + "#" + field.getName();
            return dynamicTest(name, () -> {
                Assumptions.assumeFalse(ignored.contains(field.getDeclaringClass()));
                final DefaultedRegistryReference<?> ref = (DefaultedRegistryReference<?>) field.get(null);
                assertNotNull(ref.get());
            });
        });
    }

    /**
     * Framework catalogs: these must resolve regardless of the Minecraft version.
     */
    @TestFactory
    public Stream<DynamicTest> generateCoreDefaultedReferenceTests() {
        return RegistryTest.defaultedReferenceTests("Core",
            RegistryTest.streamDefaultedReferenceFields("org.spongepowered.api")
                .filter(field -> !field.getDeclaringClass().getName().startsWith("org.spongepowered.api.content.")));
    }

    /**
     * Minecraft content catalogs: these track the Minecraft version the content module was built for.
     */
    @TestFactory
    public Stream<DynamicTest> generateContentDefaultedReferenceTests() {
        return RegistryTest.defaultedReferenceTests("Content",
            RegistryTest.streamDefaultedReferenceFields("org.spongepowered.api.content"));
    }
    private static Stream<Class<?>> streamApiInterfaces(final Object instance) {
        final Collection<Class<?>> interfaces = new LinkedHashSet<>();
        Class<?> current = instance.getClass();
        while (current != null) {
            interfaces.addAll(Arrays.asList(current.getInterfaces()));
            current = current.getSuperclass();
        }
        return interfaces.stream()
                .filter(clazz -> clazz.getName().startsWith("org.spongepowered.api."));
    }

    @TestFactory
    public Stream<DynamicTest> generateMethodTests() {
        return RegistryTest.streamRegistries().flatMap(Registry::streamEntries)
                .flatMap((RegistryEntry<?> entry) -> {
                    final Object value = entry.value();
                    return streamApiInterfaces(value).flatMap(c -> Arrays.stream(c.getDeclaredMethods()))
                            .filter(m -> !Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 0)
                            .map(m -> {
                                final String name = "Invoke " + m.getDeclaringClass().getSimpleName() + "#" + m.getName() + " on " + entry.key();
                                return dynamicTest(name, () -> {
                                    final Object result = m.invoke(value);
                                    assertNotNull(result);
                                });
                            });
                });
    }
}
