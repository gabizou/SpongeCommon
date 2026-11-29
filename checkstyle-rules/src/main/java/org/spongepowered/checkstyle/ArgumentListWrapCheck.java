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
import com.puppycrawl.tools.checkstyle.utils.CommonUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * A parenthesised list that does not fit on one line is either hugged or written one item per line.
 *
 * <p>Hugged means each item starts on the line the one before it ends on, the first on the line of
 * '(', ')' closes on the line the last item ends on, and only lambdas, anonymous classes and text
 * blocks (or a lone item) span lines. One item per line means a line break after '(', each item
 * starting on a line of its own and ')' leading its line.</p>
 */
public final class ArgumentListWrapCheck extends AbstractCheck {

    private static final int[] TOKENS = {
        TokenTypes.METHOD_CALL,
        TokenTypes.LITERAL_NEW,
        TokenTypes.SUPER_CTOR_CALL,
        TokenTypes.CTOR_CALL,
        TokenTypes.METHOD_DEF,
        TokenTypes.CTOR_DEF,
        TokenTypes.RECORD_DEF,
        TokenTypes.ANNOTATION,
        TokenTypes.RESOURCE_SPECIFICATION,
        TokenTypes.LITERAL_FOR,
        TokenTypes.ENUM_CONSTANT_DEF,
        TokenTypes.ARRAY_INIT,
        TokenTypes.ANNOTATION_ARRAY_INIT,
    };

    @Override
    public int[] getDefaultTokens() {
        return ArgumentListWrapCheck.TOKENS;
    }

    @Override
    public int[] getAcceptableTokens() {
        return ArgumentListWrapCheck.TOKENS;
    }

    @Override
    public int[] getRequiredTokens() {
        return CommonUtil.EMPTY_INT_ARRAY;
    }

    private int fits;

    /** When above 0, only report a one item per line list that would fit in this many columns joined */
    public void setFits(final int fits) {
        this.fits = fits;
    }

    @Override
    public void visitToken(final DetailAST ast) {
        if (this.fits == 0 && ast.getType() == TokenTypes.METHOD_CALL) {
            this.checkChain(ast);
        }
        // METHOD_CALL is the '(' itself and holds its arguments in an ELIST, an array initializer is the '{'
        final boolean call = ast.getType() == TokenTypes.METHOD_CALL;
        final boolean array = ast.getType() == TokenTypes.ARRAY_INIT
            || ast.getType() == TokenTypes.ANNOTATION_ARRAY_INIT;
        final DetailAST lparen = call || array ? ast : ast.findFirstToken(TokenTypes.LPAREN);
        final DetailAST rparen = ast.findFirstToken(array ? TokenTypes.RCURLY : TokenTypes.RPAREN);
        if (lparen == null || rparen == null || lparen.getLineNo() == rparen.getLineNo()) {
            return;
        }
        final List<DetailAST> items = new ArrayList<>();
        DetailAST child = call
            ? ast.findFirstToken(TokenTypes.ELIST)
            : array ? ast.getFirstChild() : lparen.getNextSibling();
        for (; child != rparen; child = child.getNextSibling()) {
            ArgumentListWrapCheck.collect(child, items);
        }
        if (this.fits > 0) {
            this.checkFits(lparen, items, rparen);
            return;
        }
        if (items.isEmpty() || ArgumentListWrapCheck.isHugged(lparen, items, rparen)) {
            return;
        }
        if (ArgumentListWrapCheck.first(items.get(0)) == lparen.getLineNo()) {
            this.log(
                ArgumentListWrapCheck.leftmost(items.get(0)),
                "Break the line after ''('' of a list that does not fit on one line."
            );
        }
        for (int i = 1; i < items.size(); i++) {
            if (ArgumentListWrapCheck.first(items.get(i)) == ArgumentListWrapCheck.end(items.get(i - 1))) {
                this.log(
                    ArgumentListWrapCheck.leftmost(items.get(i)),
                    "Put each item of a wrapped list on its own line."
                );
            }
        }
        if (!CommonUtil.hasWhitespaceBefore(rparen.getColumnNo(), this.getLine(rparen.getLineNo() - 1))) {
            this.log(rparen, "Put '')'' of a wrapped list at the start of its own line.");
        }
    }

    // A list written one item per line, each item on a single line, that fits once joined
    private void checkFits(final DetailAST lparen, final List<DetailAST> items, final DetailAST rparen) {
        if (items.isEmpty() || ArgumentListWrapCheck.first(items.get(0)) == lparen.getLineNo()) {
            return;
        }
        for (final DetailAST item : items) {
            if (ArgumentListWrapCheck.first(item) != ArgumentListWrapCheck.end(item)) {
                return;
            }
        }
        final StringBuilder joined = new StringBuilder(this.getLine(lparen.getLineNo() - 1).stripTrailing());
        for (int line = lparen.getLineNo(); line < rparen.getLineNo(); line++) {
            final String text = this.getLine(line).strip();
            if (text.contains("//") || text.contains("/*")) {
                return;
            }
            final char last = joined.charAt(joined.length() - 1);
            if (last != '(' && last != '{' && !text.startsWith(")") && !text.startsWith("}")) {
                joined.append(' ');
            }
            joined.append(text);
        }
        if (joined.toString().contains("//") || joined.toString().contains("/*")) {
            return;
        }
        if (CommonUtil.lengthExpandedTabs(joined.toString(), joined.length(), this.getTabWidth()) <= this.fits) {
            this.log(lparen, "This list fits on one line ({0} columns), so join it.", joined.length());
        }
    }

    // Once a call chain wraps, each call after the first wrapped one leads its own line
    private void checkChain(final DetailAST call) {
        final DetailAST parent = call.getParent();
        if (parent.getType() == TokenTypes.DOT && parent.getParent().getType() == TokenTypes.METHOD_CALL
            && parent.getParent().getFirstChild() == parent) {
            return;
        }
        final List<DetailAST> dots = new ArrayList<>();
        DetailAST node = call;
        while (node.getType() == TokenTypes.METHOD_CALL && node.getFirstChild().getType() == TokenTypes.DOT) {
            dots.add(0, node.getFirstChild());
            node = node.getFirstChild().getFirstChild();
        }
        // A chain in a try header sits at +8 so it doesn't line up with the body of the try
        final DetailAST tryAst = ArgumentListWrapCheck.enclosingTry(call);
        final int tryIndent = tryAst == null ? -1 : ArgumentListWrapCheck.indent(this.getLine(tryAst.getLineNo() - 1));
        boolean wrapped = false;
        for (final DetailAST dot : dots) {
            final boolean leads = CommonUtil.hasWhitespaceBefore(dot.getColumnNo(), this.getLine(dot.getLineNo() - 1));
            if (wrapped && !leads) {
                this.log(dot, "Put each call of a wrapped chain on its own line.");
            }
            if (leads && tryAst != null && dot.getColumnNo() != tryIndent + 8) {
                this.log(dot, "Indent a wrapped chain in a try header by 8, to column {0}.", tryIndent + 9);
            }
            wrapped |= leads;
        }
    }

    // The try whose resources hold this node, without looking past a lambda or anonymous class body
    private static DetailAST enclosingTry(final DetailAST node) {
        for (DetailAST parent = node.getParent(); parent != null; parent = parent.getParent()) {
            switch (parent.getType()) {
                case TokenTypes.RESOURCE_SPECIFICATION:
                    return parent.getParent();
                case TokenTypes.SLIST:
                case TokenTypes.LAMBDA:
                case TokenTypes.OBJBLOCK:
                    return null;
                default:
                    break;
            }
        }
        return null;
    }

    private static int indent(final String line) {
        int i = 0;
        while (i < line.length() && line.charAt(i) == ' ') {
            i++;
        }
        return i;
    }

    private static boolean isHugged(final DetailAST lparen, final List<DetailAST> items, final DetailAST rparen) {
        int line = lparen.getLineNo();
        for (final DetailAST item : items) {
            if (ArgumentListWrapCheck.first(item) != line) {
                return false;
            }
            final int end = ArgumentListWrapCheck.end(item);
            // A lone item may run on when it is a call that opens there, but not when it is wrapped at an operator
            if (end != line && !ArgumentListWrapCheck.mayRunOn(item)
                && (items.size() > 1 || ArgumentListWrapCheck.isOperator(item))) {
                return false;
            }
            line = end;
        }
        return rparen.getLineNo() == line;
    }

    // Flattens the list wrappers down to their items, dropping the separators
    private static void collect(final DetailAST node, final List<DetailAST> items) {
        switch (node.getType()) {
            case TokenTypes.ELIST, TokenTypes.PARAMETERS, TokenTypes.RECORD_COMPONENTS, TokenTypes.RESOURCES -> {
                for (DetailAST child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
                    ArgumentListWrapCheck.collect(child, items);
                }
            }
            case TokenTypes.COMMA, TokenTypes.SEMI -> { }
            default -> {
                if (node.hasChildren()) {
                    items.add(node);
                }
            }
        }
    }

    private static boolean mayRunOn(final DetailAST item) {
        final DetailAST node = item.getType() == TokenTypes.EXPR ? item.getFirstChild() : item;
        return switch (node.getType()) {
            case TokenTypes.LAMBDA, TokenTypes.TEXT_BLOCK_LITERAL_BEGIN, TokenTypes.LITERAL_SWITCH -> true;
            case TokenTypes.LITERAL_NEW -> node.findFirstToken(TokenTypes.OBJBLOCK) != null
                || node.findFirstToken(TokenTypes.ARRAY_INIT) != null;
            default -> false;
        };
    }

    private static boolean isOperator(final DetailAST item) {
        final DetailAST node = item.getType() == TokenTypes.EXPR ? item.getFirstChild() : item;
        return switch (node.getType()) {
            case TokenTypes.PLUS, TokenTypes.MINUS, TokenTypes.STAR, TokenTypes.DIV, TokenTypes.MOD, TokenTypes.LAND,
                TokenTypes.LOR, TokenTypes.BAND, TokenTypes.BOR, TokenTypes.BXOR, TokenTypes.QUESTION, TokenTypes.EQUAL,
                TokenTypes.NOT_EQUAL, TokenTypes.LT, TokenTypes.GT, TokenTypes.LE, TokenTypes.GE,
                TokenTypes.LITERAL_INSTANCEOF -> true;
            default -> false;
        };
    }

    // The token an item starts with, since an operator or a call heads its subtree from further right or down
    private static DetailAST leftmost(final DetailAST node) {
        DetailAST best = node;
        for (DetailAST child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            final DetailAST left = ArgumentListWrapCheck.leftmost(child);
            if (left.getLineNo() < best.getLineNo()
                || left.getLineNo() == best.getLineNo() && left.getColumnNo() < best.getColumnNo()) {
                best = left;
            }
        }
        return best;
    }

    private static int first(final DetailAST node) {
        int line = node.getLineNo();
        for (DetailAST child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            line = Math.min(line, ArgumentListWrapCheck.first(child));
        }
        return line;
    }

    private static int end(final DetailAST node) {
        int line = node.getLineNo();
        for (DetailAST child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            line = Math.max(line, ArgumentListWrapCheck.end(child));
        }
        return line;
    }
}
