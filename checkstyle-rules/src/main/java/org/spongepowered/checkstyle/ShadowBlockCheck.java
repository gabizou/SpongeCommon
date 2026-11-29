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
package org.spongepowered.checkstyle;

import com.puppycrawl.tools.checkstyle.api.AbstractCheck;
import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;
import com.puppycrawl.tools.checkstyle.utils.AnnotationUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keeps a mixin's {@code @Shadow} members together in a {@code // @formatter:off} block, laid out one way.
 *
 * <p>Each shadow member sits inside a block, on one line with its annotations, at most {@code max} columns long.
 * A block lists its shadow fields, a blank line, then its shadow methods, with no blank lines inside either group.
 * Each group is ordered static before instance, then from the most open visibility to the least, then by name
 * without a {@code shadow$} prefix. {@code @Shadow} comes before {@code @Final} and {@code @Mutable}, and an
 * empty body is written {@code { }}. The markers themselves are written {@code // @formatter:off} and
 * {@code // @formatter:on}.</p>
 *
 * <p>With {@code prefixOnly} set, the check reports only shadow methods that lack the {@code shadow$} prefix, so
 * that rule can run at its own severity.</p>
 */
public final class ShadowBlockCheck extends AbstractCheck {

    private static final Pattern MARKER = Pattern.compile("^\\s*//\\s*@formatter:(off|on)\\s*$");
    private static final Pattern WELL_WRITTEN = Pattern.compile("^\\s*// @formatter:(off|on)$");
    private static final Pattern ANNOTATION_ORDER = Pattern.compile("@(Final|Mutable)\\s+@Shadow\\b");
    private static final Pattern EMPTY_BODY = Pattern.compile("\\{(\\s{0}|\\s{2,})}\\s*$");
    private static final Pattern DOUBLE_SPACE = Pattern.compile("\\S {2,}\\S");

    // Each block is the first and last line between its markers, 1-based and inclusive
    private final List<int[]> blocks = new ArrayList<>();
    // The last shadow seen in each block, so the next one can be compared with it
    private Member[] previous;
    // The shadow furthest along the order so far in each block, which every later one must not come before
    private Member[] furthest;
    private int max = 200;
    private boolean prefixOnly;

    /** The longest a shadow line in a block may be */
    public void setMax(final int max) {
        this.max = max;
    }

    /** Only report shadow methods that lack the shadow$ prefix */
    public void setPrefixOnly(final boolean prefixOnly) {
        this.prefixOnly = prefixOnly;
    }

    @Override
    public int[] getDefaultTokens() {
        return this.getRequiredTokens();
    }

    @Override
    public int[] getAcceptableTokens() {
        return this.getRequiredTokens();
    }

    @Override
    public int[] getRequiredTokens() {
        return new int[] {TokenTypes.VARIABLE_DEF, TokenTypes.METHOD_DEF};
    }

    @Override
    public void beginTree(final DetailAST root) {
        this.blocks.clear();
        final String[] lines = this.getLines();
        int open = -1;
        for (int i = 0; i < lines.length; i++) {
            final Matcher marker = ShadowBlockCheck.MARKER.matcher(lines[i]);
            if (!marker.matches()) {
                continue;
            }
            if (!this.prefixOnly && !ShadowBlockCheck.WELL_WRITTEN.matcher(lines[i]).matches()) {
                this.log(i + 1, "Write the marker as ''// @formatter:{0}''.", marker.group(1));
            }
            if (marker.group(1).equals("off")) {
                open = i + 1;
            } else if (open != -1) {
                this.blocks.add(new int[] {open, i + 1});
                open = -1;
            }
        }
        this.previous = new Member[this.blocks.size()];
        this.furthest = new Member[this.blocks.size()];
    }

    @Override
    public void visitToken(final DetailAST ast) {
        // Only members of a type, so a local variable in a method body is never a shadow
        if (ast.getParent().getType() != TokenTypes.OBJBLOCK || !AnnotationUtil.containsAnnotation(ast, "Shadow")) {
            return;
        }
        final Member member = new Member(ast);
        if (this.prefixOnly) {
            if (member.method && !member.name.startsWith("shadow$")) {
                this.log(member.line, "Name a shadow method with the ''shadow$'' prefix.");
            }
            return;
        }
        final int block = this.blockOf(member.line);
        if (block == -1) {
            this.log(member.line, "Put a @Shadow member inside the // @formatter:off block of its class.");
            return;
        }
        // A shadow that needs a body (a private or static method) may run its body on, so only its declaration counts
        if (ShadowBlockCheck.lastOfDeclaration(ast) != member.line) {
            this.log(member.line, "Keep a @Shadow member on one line with its annotations.");
        }
        final String text = this.getLine(member.line - 1);
        if (text.length() > this.max) {
            this.log(member.line, "A @Shadow line is longer than {0} characters (found {1}).", this.max, text.length());
        }
        if (ShadowBlockCheck.ANNOTATION_ORDER.matcher(text).find()) {
            this.log(member.line, "Write @Shadow before @Final and @Mutable.");
        }
        if (ShadowBlockCheck.DOUBLE_SPACE.matcher(text.strip()).find()) {
            this.log(member.line, "Separate the parts of a @Shadow line with single spaces.");
        }
        if (member.method && ShadowBlockCheck.EMPTY_BODY.matcher(text).find()) {
            this.log(member.line, "Write an empty shadow body with one space between its braces.");
        }
        this.checkPlace(block, member);
        this.previous[block] = member;
    }

    // Compares a shadow with the furthest one so far in its block for order, and with the one above it for blank lines
    private void checkPlace(final int block, final Member member) {
        final Member before = this.previous[block];
        final Member furthest = this.furthest[block];
        if (furthest != null && member.compareTo(furthest) < 0) {
            this.log(
                member.line,
                "Move this shadow above line {0}: fields before methods, static before instance, "
                    + "then public, protected, package-private and private, then by name.",
                furthest.line
            );
            member.misplaced = true;
        } else {
            this.furthest[block] = member;
        }
        // Blank lines only make sense to judge once both shadows are where they belong
        if (before == null || before.misplaced || member.misplaced) {
            return;
        }
        int blanks = 0;
        for (int line = before.end + 1; line < member.line; line++) {
            if (this.getLine(line - 1).isBlank()) {
                blanks++;
            }
        }
        if (before.method == member.method && blanks > 0) {
            this.log(member.line, "Remove the blank line between shadows of the same kind.");
        } else if (before.method != member.method && blanks != 1) {
            this.log(member.line, "Put one blank line between the shadow fields and the shadow methods.");
        }
    }

    private int blockOf(final int line) {
        for (int i = 0; i < this.blocks.size(); i++) {
            if (line > this.blocks.get(i)[0] && line < this.blocks.get(i)[1]) {
                return i;
            }
        }
        return -1;
    }

    // The last line of a member up to its body's '{', or the whole member when it has no body
    private static int lastOfDeclaration(final DetailAST member) {
        int line = member.getLineNo();
        for (DetailAST child = member.getFirstChild(); child != null; child = child.getNextSibling()) {
            line = Math.max(line, child.getType() == TokenTypes.SLIST ? child.getLineNo() : ShadowBlockCheck.last(child));
        }
        return line;
    }

    private static int first(final DetailAST node) {
        int line = node.getLineNo();
        for (DetailAST child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            line = Math.min(line, ShadowBlockCheck.first(child));
        }
        return line;
    }

    private static int last(final DetailAST node) {
        int line = node.getLineNo();
        for (DetailAST child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            line = Math.max(line, ShadowBlockCheck.last(child));
        }
        return line;
    }

    /** A shadow's place in its block: its kind, whether it's static, its visibility, then its name. */
    private static final class Member implements Comparable<Member> {

        final int line;
        final int end;
        final boolean method;
        final String name;
        private final boolean isStatic;
        private final int visibility;
        boolean misplaced;

        Member(final DetailAST ast) {
            this.line = ShadowBlockCheck.first(ast);
            this.end = ShadowBlockCheck.last(ast);
            this.method = ast.getType() == TokenTypes.METHOD_DEF;
            this.name = ast.findFirstToken(TokenTypes.IDENT).getText();
            final DetailAST modifiers = ast.findFirstToken(TokenTypes.MODIFIERS);
            this.isStatic = modifiers.findFirstToken(TokenTypes.LITERAL_STATIC) != null;
            if (modifiers.findFirstToken(TokenTypes.LITERAL_PUBLIC) != null) {
                this.visibility = 0;
            } else if (modifiers.findFirstToken(TokenTypes.LITERAL_PROTECTED) != null) {
                this.visibility = 1;
            } else if (modifiers.findFirstToken(TokenTypes.LITERAL_PRIVATE) != null) {
                this.visibility = 3;
            } else {
                this.visibility = 2;
            }
        }

        @Override
        public int compareTo(final Member other) {
            if (this.method != other.method) {
                return this.method ? 1 : -1;
            }
            if (this.isStatic != other.isStatic) {
                return this.isStatic ? -1 : 1;
            }
            if (this.visibility != other.visibility) {
                return Integer.compare(this.visibility, other.visibility);
            }
            return Member.sortName(this.name).compareTo(Member.sortName(other.name));
        }

        private static String sortName(final String name) {
            return (name.startsWith("shadow$") ? name.substring(7) : name).toLowerCase(Locale.ROOT);
        }
    }
}
