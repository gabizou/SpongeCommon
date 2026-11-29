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
package org.spongepowered.gradle.impl.spotless;

import com.diffplug.spotless.FormatterFunc;
import com.diffplug.spotless.FormatterStep;

import java.io.Serializable;
import java.util.regex.Pattern;

/**
 * Indents a wrapped {@code .call()} chain inside a {@code try (} header by 8 from the {@code try}, which Eclipse
 * can not do as it has one continuation indent for everything. It runs after Eclipse and touches nothing else.
 */
public final class TryChainStep {

    private static final Pattern TRY = Pattern.compile("^\\s*try \\(.*");

    private TryChainStep() {
    }

    public static FormatterStep create() {
        return FormatterStep.create("spongeTryChain", new State(), State::formatter);
    }

    private static final class State implements Serializable {

        private static final long serialVersionUID = 1L;

        // Bump this when the rule changes, so Spotless looks again at the files it already saw as clean
        @SuppressWarnings("unused")
        private final int rules = 1;

        FormatterFunc formatter() {
            return TryChainStep::format;
        }
    }

    public static String format(final String text) {
        if (!text.contains("try (")) {
            return text;
        }
        final String[] lines = text.split("\n", -1);
        boolean off = false;
        for (int i = 0; i < lines.length; i++) {
            off = lines[i].contains("@formatter:off") || off && !lines[i].contains("@formatter:on");
            if (off || !TryChainStep.TRY.matcher(lines[i]).matches()) {
                continue;
            }
            final int base = TryChainStep.indent(lines[i]);
            // The header runs until the parentheses opened by 'try (' close again
            int depth = TryChainStep.parens(lines[i], lines[i].indexOf("try (") + 4);
            boolean chain = false;
            for (int j = i + 1; j < lines.length && depth > 0; j++) {
                final String line = lines[j];
                final int indent = TryChainStep.indent(line);
                if (line.stripLeading().startsWith(".") && indent == base + 4) {
                    chain = true;
                }
                // A chain link at +4 and the wrapped arguments below it all move over by 4
                if (chain && indent >= base + 4) {
                    lines[j] = "    " + line;
                }
                chain &= !line.stripTrailing().endsWith(";");
                depth += TryChainStep.parens(line, 0);
            }
        }
        return String.join("\n", lines);
    }

    private static int indent(final String line) {
        return line.length() - line.stripLeading().length();
    }

    // The change in parenthesis depth over a line, from a column on, leaving out strings, chars and comments
    private static int parens(final String line, final int from) {
        int depth = 0;
        for (int i = from; i < line.length(); i++) {
            final char c = line.charAt(i);
            if (c == '"' || c == '\'') {
                i++;
                while (i < line.length() && line.charAt(i) != c) {
                    i += line.charAt(i) == '\\' ? 2 : 1;
                }
            } else if (line.startsWith("//", i)) {
                break;
            } else {
                depth += c == '(' ? 1 : c == ')' ? -1 : 0;
            }
        }
        return depth;
    }
}
