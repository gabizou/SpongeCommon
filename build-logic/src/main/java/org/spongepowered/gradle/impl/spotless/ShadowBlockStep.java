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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keeps a mixin's {@code @Shadow} members in a {@code // @formatter:off} block.
 *
 * <p>We write the markers as {@code // @formatter:off} and {@code // @formatter:on}, put a run of shadow members
 * that sits outside a block into one, keep each shadow member on one line with its annotations, and list a block's
 * shadow fields before its shadow methods. A block without a shadow member, such as a data provider chain, is only
 * ever touched by the marker spelling.</p>
 */
public final class ShadowBlockStep {

    private static final Pattern MARKER = Pattern.compile("(?i)^(\\s*)//\\s*@formatter\\s*[:=\\s]\\s*(off|on)\\s*$");
    private static final Pattern SHADOW = Pattern.compile("@Shadow\\b");

    private ShadowBlockStep() {
    }

    public static FormatterStep create() {
        return FormatterStep.create("spongeShadowBlocks", new State(), State::formatter);
    }

    private static final class State implements Serializable {

        private static final long serialVersionUID = 1L;

        // Bump this when the rules change, so Spotless looks again at the files it already saw as clean
        @SuppressWarnings("unused")
        private final int rules = 2;

        FormatterFunc formatter() {
            return text -> ShadowBlockStep.format(text, event -> { });
        }
    }

    /**
     * Formats one file, telling {@code events} the name of each change it makes.
     */
    public static String format(final String text, final Consumer<String> events) {
        if (!text.toLowerCase(java.util.Locale.ROOT).contains("@formatter") && !text.contains("@Shadow")) {
            return text;
        }
        List<String> lines = new ArrayList<>(Arrays.asList(text.split("\n", -1)));
        lines = ShadowBlockStep.markers(lines, events);
        lines = ShadowBlockStep.strays(lines, events);
        lines = ShadowBlockStep.blocks(lines, events);
        return String.join("\n", lines);
    }

    private static List<String> markers(final List<String> lines, final Consumer<String> events) {
        for (int i = 0; i < lines.size(); i++) {
            final Matcher marker = ShadowBlockStep.MARKER.matcher(lines.get(i));
            if (marker.matches()) {
                final String state = marker.group(2).toLowerCase(java.util.Locale.ROOT);
                final String written = marker.group(1) + "// @formatter:" + state;
                if (!written.equals(lines.get(i))) {
                    lines.set(i, written);
                    events.accept("marker");
                }
            }
        }
        return lines;
    }

    // A run of shadow members outside any block goes into a new block, which takes in a block right next to it
    private static List<String> strays(final List<String> lines, final Consumer<String> events) {
        final Source source = new Source(lines);
        final List<List<Member>> runs = new ArrayList<>();
        List<Member> run = null;
        for (final Member member : source.members) {
            // A shadow field with an initializer overwrites the target's, so it keeps its own lines outside a block
            if (!member.shadow || member.initialized || source.blockOf(member.start) != null) {
                run = null;
                continue;
            }
            if (run == null || !source.onlyBlankOrComments(run.get(run.size() - 1).end + 1, member.start)) {
                run = new ArrayList<>();
                runs.add(run);
            }
            run.add(member);
        }
        final List<String> out = new ArrayList<>(lines);
        // From the bottom up, so the line numbers of the runs above stay right
        for (int r = runs.size() - 1; r >= 0; r--) {
            final List<Member> members = runs.get(r);
            int first = source.attachedComments(members.get(0).start);
            int last = members.get(members.size() - 1).end;
            final String indent = ShadowBlockStep.indentOf(lines.get(members.get(0).start));
            final List<String> fields = new ArrayList<>();
            final List<String> methods = new ArrayList<>();
            int previousEnd = first - 1;
            for (final Member member : members) {
                final List<String> unit = (member.method ? methods : fields);
                for (int i = previousEnd + 1; i < member.start; i++) {
                    if (!lines.get(i).isBlank()) {
                        unit.add(lines.get(i));
                    }
                }
                unit.addAll(source.joined(member, events));
                previousEnd = member.end;
            }
            final List<String> block = new ArrayList<>(fields);
            if (!fields.isEmpty() && !methods.isEmpty()) {
                block.add("");
            }
            block.addAll(methods);
            final int[] before = source.blockEndingAt(source.previousNonBlank(first));
            if (before != null) {
                first = before[1];
                events.accept("merge");
            } else {
                block.add(0, indent + "// @formatter:off");
            }
            final int[] after = source.blockStartingAt(source.nextNonBlank(last));
            if (after != null) {
                last = after[0];
                events.accept("merge");
            } else {
                block.add(indent + "// @formatter:on");
            }
            out.subList(first, last + 1).clear();
            out.addAll(first, block);
            events.accept("stray-run");
        }
        return out;
    }

    // Each block holding a shadow member gets its members on one line each, and its fields before its methods
    private static List<String> blocks(final List<String> lines, final Consumer<String> events) {
        final Source source = new Source(lines);
        final List<String> out = new ArrayList<>(lines);
        for (int b = source.blocks.size() - 1; b >= 0; b--) {
            final int[] block = source.blocks.get(b);
            final List<Member> members = new ArrayList<>();
            for (final Member member : source.members) {
                if (member.start > block[0] && member.end < block[1]) {
                    members.add(member);
                }
            }
            if (members.stream().noneMatch(member -> member.shadow)) {
                continue;
            }
            final List<String> content = ShadowBlockStep.ordered(source, block, members, events);
            if (content != null) {
                if (!content.equals(lines.subList(block[0] + 1, block[1]))) {
                    out.subList(block[0] + 1, block[1]).clear();
                    out.addAll(block[0] + 1, content);
                }
                continue;
            }
            for (int m = members.size() - 1; m >= 0; m--) {
                final Member member = members.get(m);
                if (member.shadow) {
                    out.subList(member.start, member.end + 1).clear();
                    out.addAll(member.start, ShadowBlockStep.tidy(source.joined(member, events), member, events));
                }
            }
        }
        return out;
    }

    // The block's content in its fixed order, or null when it can not be reordered
    private static List<String> ordered(
        final Source source,
        final int[] block,
        final List<Member> members,
        final Consumer<String> events
    ) {
        // A field with an initializer could depend on the order, and a member that is not a shadow is someone's choice
        if (members.stream().anyMatch(member -> !member.shadow)) {
            events.accept("reorder-skipped-not-shadow");
            return null;
        }
        if (members.stream().anyMatch(member -> member.initialized)) {
            events.accept("reorder-skipped-initializer");
            return null;
        }
        // A declaration still over several lines, as a comment kept it from being joined, has no line to sort by
        if (members.stream()
            .anyMatch(member -> source.joined(member, event -> { }).size() > member.end - member.declarationEnd + 1)
        ) {
            events.accept("reorder-skipped-multiline");
            return null;
        }
        final List<String> lines = source.lines;
        final List<Unit> units = new ArrayList<>();
        int previousEnd = block[0];
        boolean comments = false;
        for (final Member member : members) {
            // A comment above a member, even one set apart by a blank line, travels with it
            final List<String> unit = new ArrayList<>();
            for (int i = previousEnd + 1; i < member.start; i++) {
                if (!lines.get(i).isBlank()) {
                    unit.add(lines.get(i));
                    comments = true;
                }
            }
            final List<String> tidied = ShadowBlockStep.tidy(source.joined(member, events), member, events);
            unit.addAll(tidied);
            units.add(new Unit(member.method, ShadowBlockStep.key(tidied.get(0)), unit));
            previousEnd = member.end;
        }
        final List<Unit> sorted = new ArrayList<>(units);
        sorted.sort(java.util.Comparator.comparing((Unit unit) -> unit.method).thenComparing(unit -> unit.key));
        if (!sorted.equals(units)) {
            events.accept("reorder");
            if (comments) {
                events.accept("reorder-with-comments");
            }
        }
        final List<String> content = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0 && sorted.get(i).method && !sorted.get(i - 1).method) {
                content.add("");
            }
            content.addAll(sorted.get(i).lines);
        }
        content.addAll(lines.subList(previousEnd + 1, block[1]));
        return content;
    }

    private record Unit(boolean method, String key, List<String> lines) {
    }

    private static final Pattern ANNOTATION = Pattern.compile("@[\\w.]+(\\s*\\([^()]*(\\([^()]*\\)[^()]*)*\\))?");
    private static final Pattern EMPTY_BODY = Pattern.compile("(\\)[^\"{;]*)\\{\\s*}");

    // The member with @Shadow as its first annotation, single spaces up to its name, and an empty body as '{ }'
    private static List<String> tidy(final List<String> member, final Member source, final Consumer<String> events) {
        final List<String> result = new ArrayList<>(member);
        String line = result.get(0);
        // An annotation that runs on to the next line is left as it is written
        if (source.declarationEnd != source.start && result.size() > source.end - source.declarationEnd + 1) {
            return result;
        }
        final String indent = ShadowBlockStep.indentOf(line);
        String rest = line.strip();
        final List<String> annotations = new ArrayList<>();
        Matcher annotation = ShadowBlockStep.ANNOTATION.matcher(rest);
        while (annotation.lookingAt()) {
            annotations.add(annotation.group());
            rest = rest.substring(annotation.end()).stripLeading();
            annotation = ShadowBlockStep.ANNOTATION.matcher(rest);
        }
        final List<String> ordered = new ArrayList<>(annotations);
        ordered.sort(java.util.Comparator.comparing(text -> !ShadowBlockStep.SHADOW.matcher(text).lookingAt()));
        if (!ordered.equals(annotations)) {
            events.accept("annotation-order");
        }
        int head = 0;
        while (head < rest.length() && "(=;{".indexOf(rest.charAt(head)) == -1) {
            head++;
        }
        rest = rest.substring(0, head).replaceAll("\\s+", " ") + rest.substring(head);
        final String tidied = indent + String.join(" ", ordered) + (ordered.isEmpty() ? "" : " ") + rest;
        if (!tidied.equals(line) && ordered.equals(annotations)) {
            events.accept("spacing");
        }
        line = tidied;
        if (source.method && result.size() > 1 && line.stripTrailing().endsWith("{")
            && result.subList(1, result.size() - 1).stream().allMatch(String::isBlank)
            && result.get(result.size() - 1).strip().equals("}")
        ) {
            line = line.stripTrailing() + " }";
            result.subList(1, result.size()).clear();
        }
        if (source.method && result.size() == 1) {
            // Only after the annotations, as an annotation can hold an empty array
            final int body = tidied.length() - rest.length();
            final String empty = line.substring(0, body)
                + ShadowBlockStep.EMPTY_BODY.matcher(line.substring(body)).replaceFirst("$1{ }");
            if (!empty.equals(line) || !line.equals(tidied)) {
                events.accept("empty-body");
            }
            line = empty;
        }
        result.set(0, line);
        return result;
    }

    // Static before instance, then public, protected, package-private and private, then the name without 'shadow$'
    private static String key(final String line) {
        final String rest = Source.withoutAnnotations(line);
        int end = 0;
        while (end < rest.length() && "(=;{".indexOf(rest.charAt(end)) == -1) {
            end++;
        }
        final List<String> words = Arrays.asList(rest.substring(0, end).replaceAll("[^\\w$]+", " ").trim().split(" "));
        final String name = words.get(words.size() - 1)
            .replaceFirst("^shadow\\$", "")
            .toLowerCase(java.util.Locale.ROOT);
        final int visibility = words.contains("public") ? 0 : words.contains("protected") ? 1
            : words.contains("private") ? 3 : 2;
        return (words.contains("static") ? "0" : "1") + visibility + name;
    }

    private static String indentOf(final String line) {
        return line.substring(0, line.length() - line.stripLeading().length());
    }

    /**
     * A member of a top level type: its first line, the line its declaration ends on (its ';' or the '{' of its
     * body), and its last line.
     */
    private record Member(int start, int declarationEnd, int end, boolean shadow, boolean method, boolean initialized) {
    }

    private static final class Source {

        final List<String> lines;
        // Each line with its comments and literals blanked out, so only code is left to look at
        final String[] code;
        final int[] depth;
        final boolean[] lineComment;
        final List<Member> members = new ArrayList<>();
        final List<int[]> blocks = new ArrayList<>();

        Source(final List<String> lines) {
            this.lines = lines;
            final int size = lines.size();
            this.code = new String[size];
            this.depth = new int[size];
            this.lineComment = new boolean[size];
            this.lex();
            this.findMembers();
            int open = -1;
            for (int i = 0; i < size; i++) {
                final Matcher marker = ShadowBlockStep.MARKER.matcher(lines.get(i));
                if (!marker.matches()) {
                    continue;
                }
                if (marker.group(2).equalsIgnoreCase("off") && open == -1) {
                    open = i;
                } else if (marker.group(2).equalsIgnoreCase("on") && open != -1) {
                    this.blocks.add(new int[] {open, i});
                    open = -1;
                }
            }
        }

        private void lex() {
            boolean blockComment = false;
            boolean textBlock = false;
            int braces = 0;
            for (int i = 0; i < this.lines.size(); i++) {
                final String line = this.lines.get(i);
                final StringBuilder code = new StringBuilder(line.length());
                this.depth[i] = braces;
                int j = 0;
                while (j < line.length()) {
                    final char c = line.charAt(j);
                    if (blockComment) {
                        blockComment = !line.startsWith("*/", j);
                        j += blockComment ? 1 : 2;
                    } else if (textBlock) {
                        textBlock = !line.startsWith("\"\"\"", j);
                        j += textBlock ? (c == '\\' ? 2 : 1) : 3;
                    } else if (line.startsWith("//", j)) {
                        this.lineComment[i] = true;
                        break;
                    } else if (line.startsWith("/*", j)) {
                        blockComment = true;
                        j += 2;
                    } else if (line.startsWith("\"\"\"", j)) {
                        textBlock = true;
                        j += 3;
                    } else if (c == '"' || c == '\'') {
                        int k = j + 1;
                        while (k < line.length() && line.charAt(k) != c) {
                            k += line.charAt(k) == '\\' ? 2 : 1;
                        }
                        code.append(c).append(c);
                        j = k + 1;
                    } else {
                        braces += c == '{' ? 1 : c == '}' ? -1 : 0;
                        code.append(c);
                        j++;
                    }
                }
                this.code[i] = code.toString();
            }
        }

        private void findMembers() {
            for (int i = 0; i < this.code.length; i++) {
                if (this.depth[i] != 1 || this.code[i].isBlank()) {
                    continue;
                }
                int parens = 0;
                int braces = 0;
                boolean initializer = false;
                int declarationEnd = -1;
                int end = -1;
                scan:
                for (int j = i; j < this.code.length; j++) {
                    for (final char c : this.code[j].toCharArray()) {
                        if (c == '(') {
                            parens++;
                        } else if (c == ')') {
                            parens--;
                        } else if (c == '=' && parens == 0 && braces == 0) {
                            initializer = true;
                        } else if (c == '{') {
                            if (parens == 0 && braces == 0 && !initializer && declarationEnd == -1) {
                                declarationEnd = j;
                            }
                            braces++;
                        } else if (c == '}') {
                            braces--;
                            if (braces < 0 || braces == 0 && parens == 0 && declarationEnd != -1 && !initializer) {
                                end = braces < 0 ? -2 : j;
                                break scan;
                            }
                        } else if (c == ';' && parens == 0 && braces == 0) {
                            declarationEnd = declarationEnd == -1 ? j : declarationEnd;
                            end = j;
                            break scan;
                        }
                    }
                }
                if (end == -2 || end == -1) {
                    // The type's own closing brace, or something we can not follow
                    continue;
                }
                final StringBuilder declaration = new StringBuilder();
                for (int j = i; j <= declarationEnd; j++) {
                    declaration.append(this.code[j]).append(' ');
                }
                final String rest = Source.withoutAnnotations(declaration.toString());
                int k = 0;
                while (k < rest.length() && "(=;{".indexOf(rest.charAt(k)) == -1) {
                    k++;
                }
                final char stop = k < rest.length() ? rest.charAt(k) : ';';
                final boolean shadow = ShadowBlockStep.SHADOW.matcher(declaration).find();
                this.members.add(new Member(i, declarationEnd, end, shadow, stop == '(', stop == '='));
                i = end;
            }
        }

        private static String withoutAnnotations(final String declaration) {
            int i = 0;
            while (true) {
                while (i < declaration.length() && Character.isWhitespace(declaration.charAt(i))) {
                    i++;
                }
                if (i >= declaration.length()
                    || declaration.charAt(i) != '@'
                    || declaration.startsWith("@interface", i)
                ) {
                    return declaration.substring(i);
                }
                i++;
                while (i < declaration.length()
                    && (Character.isJavaIdentifierPart(declaration.charAt(i)) || declaration.charAt(i) == '.')
                ) {
                    i++;
                }
                int j = i;
                while (j < declaration.length() && Character.isWhitespace(declaration.charAt(j))) {
                    j++;
                }
                if (j < declaration.length() && declaration.charAt(j) == '(') {
                    int parens = 0;
                    do {
                        parens += declaration.charAt(j) == '(' ? 1 : declaration.charAt(j) == ')' ? -1 : 0;
                        j++;
                    } while (parens > 0 && j < declaration.length());
                    i = j;
                }
            }
        }

        // The member's lines with its declaration on one line, its body after the '{' left as it is
        List<String> joined(final Member member, final Consumer<String> events) {
            final List<String> result = new ArrayList<>();
            if (member.declarationEnd == member.start) {
                result.addAll(this.lines.subList(member.start, member.end + 1));
                return result;
            }
            for (int i = member.start; i < member.declarationEnd; i++) {
                if (this.lineComment[i]) {
                    // Joining would comment out the rest of the declaration
                    events.accept("join-skipped");
                    result.addAll(this.lines.subList(member.start, member.end + 1));
                    return result;
                }
            }
            final StringBuilder line = new StringBuilder(this.lines.get(member.start).stripTrailing());
            for (int i = member.start + 1; i <= member.declarationEnd; i++) {
                final String part = this.lines.get(i).strip();
                if (part.isEmpty()) {
                    continue;
                }
                final char last = line.charAt(line.length() - 1);
                if (last != '(' && last != '[' && ")],".indexOf(part.charAt(0)) == -1) {
                    line.append(' ');
                }
                line.append(part);
            }
            result.add(line.toString());
            result.addAll(this.lines.subList(member.declarationEnd + 1, member.end + 1));
            events.accept("join");
            return result;
        }

        int[] blockOf(final int line) {
            for (final int[] block : this.blocks) {
                if (line > block[0] && line < block[1]) {
                    return block;
                }
            }
            return null;
        }

        int[] blockEndingAt(final int line) {
            for (final int[] block : this.blocks) {
                if (block[1] == line && this.holdsShadow(block)) {
                    return block;
                }
            }
            return null;
        }

        int[] blockStartingAt(final int line) {
            for (final int[] block : this.blocks) {
                if (block[0] == line && this.holdsShadow(block)) {
                    return block;
                }
            }
            return null;
        }

        private boolean holdsShadow(final int[] block) {
            return this.members.stream()
                .anyMatch(member -> member.shadow && member.start > block[0] && member.end < block[1]);
        }

        // The first line of the comments right above a member, or the member's own first line
        int attachedComments(final int start) {
            int first = start;
            while (first > 0 && this.isComment(first - 1)) {
                first--;
            }
            return first;
        }

        boolean onlyBlankOrComments(final int from, final int to) {
            for (int i = from; i < to; i++) {
                if (!this.lines.get(i).isBlank() && !this.isComment(i)) {
                    return false;
                }
            }
            return true;
        }

        boolean onlyComments(final int from, final int to) {
            for (int i = from; i < to; i++) {
                if (!this.isComment(i)) {
                    return false;
                }
            }
            return true;
        }

        private boolean isComment(final int line) {
            return !this.lines.get(line).isBlank()
                && this.code[line].isBlank()
                && !ShadowBlockStep.MARKER.matcher(this.lines.get(line)).matches();
        }

        int previousNonBlank(final int line) {
            int i = line - 1;
            while (i >= 0 && this.lines.get(i).isBlank()) {
                i--;
            }
            return i;
        }

        int nextNonBlank(final int line) {
            int i = line + 1;
            while (i < this.lines.size() && this.lines.get(i).isBlank()) {
                i++;
            }
            return i;
        }
    }
}
