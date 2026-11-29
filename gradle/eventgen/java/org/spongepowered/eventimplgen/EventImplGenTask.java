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

import org.spongepowered.eventimplgen.shade.spoon.reflect.declaration.CtAnnotation;
import org.spongepowered.eventimplgen.shade.spoon.reflect.declaration.CtElement;
import org.spongepowered.eventimplgen.shade.spoon.reflect.declaration.CtType;
import org.spongepowered.eventimplgen.shade.spoon.support.reflect.declaration.CtAnnotationImpl;

/**
 * Shadows event-impl-gen 5.4.0's Gradle task class (which extends Gradle 4's
 * AbstractCompile) with just the static helpers the generator classes call.
 * Copied from event-impl-gen 5.4.0.
 */
public final class EventImplGenTask {

    private EventImplGenTask() {
    }

    public static <T> T getValue(CtAnnotation<?> anno, String key) {
        if (anno.isShadow()) {
            return ShadowSpoon.getAnnotationValue(anno, key);
        }
        return ((CtAnnotationImpl<?>) anno).getElementValue(key);
    }

    public static CtAnnotation<?> getAnnotation(CtElement type, String name) {
        for (CtAnnotation<?> annotation : type.getAnnotations()) {
            if (annotation.getAnnotationType().getQualifiedName().equals(name)) {
                return annotation;
            }
        }
        return null;
    }

    public static String generateMethodName(CtType<?> event) {
        final StringBuilder name = new StringBuilder();
        do {
            name.insert(0, event.getSimpleName());
            event = event.getDeclaringType();
        } while (event != null);
        name.insert(0, "create");
        return name.toString();
    }
}
