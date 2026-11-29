/*
 * This file is part of SpongeAPI, licensed under the MIT License (MIT).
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
package org.spongepowered.eventimplgen;

import org.spongepowered.eventimplgen.eventgencore.Property;
import org.spongepowered.eventimplgen.eventgencore.PropertySorter;
import org.spongepowered.eventimplgen.factory.ClassGenerator;
import org.spongepowered.eventimplgen.factory.ClassGeneratorProvider;
import org.spongepowered.eventimplgen.factory.FactoryInterfaceGenerator;
import org.spongepowered.eventimplgen.factory.NullPolicy;
import org.spongepowered.eventimplgen.shade.spoon.Launcher;
import org.spongepowered.eventimplgen.shade.spoon.SpoonModelBuilder;
import org.spongepowered.eventimplgen.shade.spoon.reflect.code.CtFieldRead;
import org.spongepowered.eventimplgen.shade.spoon.reflect.declaration.CtAnnotation;
import org.spongepowered.eventimplgen.shade.spoon.reflect.declaration.CtMethod;
import org.spongepowered.eventimplgen.shade.spoon.reflect.declaration.CtType;
import org.spongepowered.eventimplgen.shade.spoon.reflect.factory.Factory;
import org.spongepowered.eventimplgen.shade.spoon.reflect.reference.CtTypeReference;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Runs event-impl-gen 5.4.0's generator outside of Gradle; a port of its
 * EventImplGenTask#generateClasses. Arguments:
 * {@code <outputFactory> <destinationDir> <inputsFile>}, where each line of
 * the inputs file is {@code src:<dir>}, {@code inc:<file>} or {@code cpe:<entry>}.
 */
public final class EventGenMain {

    private static Factory factory;

    public static void main(String[] args) throws IOException {
        final String outputFactory = args[0];
        final Path destinationDir = Paths.get(args[1]);
        final List<File> sourceDirs = new ArrayList<>();
        final Set<File> included = new HashSet<>();
        final List<String> classpath = new ArrayList<>();
        for (String line : Files.readAllLines(Paths.get(args[2]), StandardCharsets.UTF_8)) {
            final String value = line.substring(4);
            switch (line.substring(0, 4)) {
                case "src:": sourceDirs.add(new File(value)); break;
                case "inc:": included.add(new File(value).getAbsoluteFile()); break;
                case "cpe:": classpath.add(value); break;
                default: throw new IllegalArgumentException("Bad input line: " + line);
            }
        }

        final Launcher spoon = new Launcher();
        spoon.addProcessor(EventInterfaceProcessor.class.getCanonicalName());
        spoon.getEnvironment().setComplianceLevel(8);
        spoon.getEnvironment().setNoClasspath(true);

        final SpoonModelBuilder compiler = spoon.createCompiler();
        compiler.setSourceClasspath(classpath.toArray(new String[0]));
        sourceDirs.forEach(compiler::addInputSource);
        factory = compiler.getFactory();
        compiler.build();

        final EventInterfaceProcessor processor = new EventInterfaceProcessor(file -> included.contains(file.getAbsoluteFile()));
        compiler.process(Collections.singletonList(processor));
        final Map<CtType<?>, List<Property>> foundProperties = processor.getFoundProperties();
        final List<CtMethod<?>> forwardedMethods = processor.getForwardedMethods();
        final PropertySorter sorter = new PropertySorter("original", Collections.singletonMap("from", "to"));

        final String packageName = outputFactory.substring(0, outputFactory.lastIndexOf('.'));
        final ClassGeneratorProvider provider = new ClassGeneratorProvider(packageName);
        Files.createDirectories(destinationDir.resolve(packageName.replace('.', File.separatorChar)));

        addClass(destinationDir, outputFactory,
                FactoryInterfaceGenerator.createClass(outputFactory, foundProperties, provider, sorter, forwardedMethods));

        final ClassGenerator generator = new ClassGenerator();
        generator.setNullPolicy(NullPolicy.NON_NULL_BY_DEFAULT);
        for (CtType<?> event : foundProperties.keySet()) {
            final String name = ClassGenerator.getEventName(event, provider);
            addClass(destinationDir, name, generator.createClass(event, name, getBaseClass(event),
                    foundProperties.get(event), sorter, FactoryInterfaceGenerator.plugins));
        }
    }

    private static void addClass(Path destinationDir, String name, byte[] clazz) throws IOException {
        Files.write(destinationDir.resolve(name.replace('.', File.separatorChar) + ".class"), clazz, StandardOpenOption.CREATE_NEW);
    }

    private static CtTypeReference<?> getBaseClass(CtType<?> event) {
        CtAnnotation<?> implementedBy = null;
        int max = Integer.MIN_VALUE;

        final Queue<CtType<?>> queue = new ArrayDeque<>();
        queue.add(event);
        CtType<?> scannedType;
        while ((scannedType = queue.poll()) != null) {
            final CtAnnotation<?> anno = EventImplGenTask.getAnnotation(scannedType, "org.spongepowered.api.util.annotation.eventgen.ImplementedBy");
            if (anno != null && EventImplGenTask.<Integer>getValue(anno, "priority") >= max) {
                implementedBy = anno;
                max = EventImplGenTask.getValue(anno, "priority");
            }
            for (CtTypeReference<?> implInterface : scannedType.getSuperInterfaces()) {
                queue.offer(implInterface.getTypeDeclaration());
            }
        }

        if (implementedBy != null) {
            if (implementedBy.isShadow()) {
                return ShadowSpoon.getAnnotationTypeReference(implementedBy, "value");
            }
            return implementedBy.<CtFieldRead<?>>getValue("value").getVariable().getDeclaringType();
        }
        return factory.Type().OBJECT;
    }

    private EventGenMain() {
    }
}
