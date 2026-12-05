/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.tui;

import java.util.Map;
import java.util.Objects;

import lombok.experimental.UtilityClass;

/**
 * The single home of the client's glyphs (CLI-VD-P-02): the UTF-8 table and the ASCII fallback it
 * is rendered through when the operator's locale is not UTF-8.
 *
 * <p>{@link #ascii(String)} maps every glyph of {@link #utf8Table()} to its documented ASCII
 * equivalent and replaces any other character above {@code 0x7F}, so a screen rendered under
 * {@code LANG=C} carries no byte above {@code 0x7F}. {@link #asciiMode(Map)} decides from
 * {@code LC_ALL}, {@code LC_CTYPE} and {@code LANG} whether the fallback applies.
 */
@UtilityClass
public class Glyphs {

    /** Separator dot ({@code ·}). */
    public static final String DOT = "\u00b7";
    /** A separator between two facts: a dot between two blanks ({@code " · "}). */
    public static final String SEP = " \u00b7 ";
    /** Truncation ellipsis ({@code …}). */
    public static final String ELLIPSIS = "\u2026";
    /** The prompt symbol ({@code ›}). */
    public static final String CHEVRON = "\u203a";
    /** A collapsed tree node ({@code ▸}). */
    public static final String PLAN = "\u25b8";
    /** An expanded tree node ({@code ▾}). */
    public static final String EXPANDED = "\u25be";
    /** A decision node ({@code ◇}). */
    public static final String EPIC = "\u25c7";
    /** A running state and the selected-row marker ({@code ▶}). */
    public static final String RUNNING = "\u25b6";
    /** A planned or pending state ({@code ○}). */
    public static final String PLANNED = "\u25cb";
    /** A completed check ({@code ✓}). */
    public static final String CHECK = "\u2713";
    /** A failed check ({@code ✗}). */
    public static final String CROSS = "\u2717";
    /** A favourite or star ({@code ★}). */
    public static final String STAR = "\u2605";
    /** A warning ({@code ⚠}). */
    public static final String WARN = "\u26a0";
    /** Greater than or equal ({@code ≥}). */
    public static final String GE = "\u2265";
    /** A child link ({@code ↳}). */
    public static final String CHILD = "\u21b3";
    /** The connection dot ({@code ●}). */
    public static final String CONNECTED = "\u25cf";
    /** Left arrow ({@code ←}). */
    public static final String ARROW_LEFT = "\u2190";
    /** Right arrow ({@code →}). */
    public static final String ARROW_RIGHT = "\u2192";
    /** Up arrow ({@code ↑}). */
    public static final String ARROW_UP = "\u2191";
    /** Down arrow ({@code ↓}). */
    public static final String ARROW_DOWN = "\u2193";
    /** En dash ({@code –}). */
    public static final String DASH = "\u2013";
    /** Em dash ({@code —}). */
    public static final String EM_DASH = "\u2014";
    /** A bullet ({@code •}). */
    public static final String BULLET = "\u2022";
    /** The paused state as double bars ({@code ‖}). */
    public static final String PAUSED = "\u2016";
    /** The paused state as the pause sign ({@code ⏸}). */
    public static final String PAUSED_BARS = "\u23f8";
    /** A reload mark ({@code ↻}). */
    public static final String REFRESH = "\u21bb";
    /** A filled diamond ({@code ◆}). */
    public static final String DIAMOND = "\u25c6";
    /** A small square ({@code ▪}). */
    public static final String SQUARE = "\u25aa";
    /** A minus sign ({@code −}). */
    public static final String MINUS = "\u2212";
    /** The progress spinner ({@code ⠹}). */
    public static final String SPINNER = "\u2839";
    /** The horizontal rule ({@code ─}). */
    public static final String RULE = "\u2500";
    /** The box's top-left corner ({@code ┌}). */
    public static final String BOX_TOP_LEFT = "\u250c";
    /** The box's top-right corner ({@code ┐}). */
    public static final String BOX_TOP_RIGHT = "\u2510";
    /** The box's bottom-left corner ({@code └}). */
    public static final String BOX_BOTTOM_LEFT = "\u2514";
    /** The box's bottom-right corner ({@code ┘}). */
    public static final String BOX_BOTTOM_RIGHT = "\u2518";
    /** The box's vertical edge ({@code │}). */
    public static final String BOX_VERTICAL = "\u2502";
    /** A tree branch ({@code ├─}). */
    public static final String TREE_BRANCH = "\u251c\u2500";
    /** The last tree branch ({@code └─}). */
    public static final String TREE_LAST = "\u2514\u2500";

    /**
     * The glyph values of the state table the client absorbed from {@code NodeState}: done,
     * running, waiting for the operator, failed, planned, not taken and not in plan.
     */
    private static final String STATE_TABLE = CHECK + RUNNING + "!" + CROSS + PLANNED + DASH + DOT;

    /**
     * @param environment the process environment
     * @return {@code true} when the locale is not UTF-8, so the client renders the ASCII table
     */
    public static boolean asciiMode(Map<String, String> environment) {
        Objects.requireNonNull(environment, "environment");
        var raw = firstNonBlank(environment.get("LC_ALL"), environment.get("LC_CTYPE"), environment.get("LANG"));
        if (raw == null) {
            return false;
        }
        var upper = raw.toUpperCase(java.util.Locale.ROOT);
        return !upper.contains("UTF-8") && !upper.contains("UTF8");
    }

    /**
     * @return every glyph of the UTF-8 table, joined in one string
     */
    public static String utf8Table() {
        return String.join("", DOT, ELLIPSIS, CHEVRON, PLAN, EXPANDED, EPIC, RUNNING, PLANNED, CHECK, CROSS,
                            STAR, WARN, GE, CHILD, CONNECTED, ARROW_LEFT, ARROW_RIGHT, ARROW_UP, ARROW_DOWN,
                            DASH, EM_DASH, BULLET, PAUSED, PAUSED_BARS, REFRESH, DIAMOND, SQUARE, MINUS, SPINNER,
                            RULE, BOX_TOP_LEFT, BOX_TOP_RIGHT, BOX_BOTTOM_LEFT, BOX_BOTTOM_RIGHT, BOX_VERTICAL,
                            TREE_BRANCH, TREE_LAST, STATE_TABLE);
    }

    /**
     * Renders a text through the ASCII table: every glyph of the UTF-8 table becomes its documented
     * fallback and every other character above {@code 0x7F} becomes {@code ?}, so the result carries
     * no byte above {@code 0x7F}.
     *
     * @param text the text to render
     * @return the text with its glyphs replaced by their ASCII fallbacks
     */
    public static String ascii(String text) {
        Objects.requireNonNull(text, "text");
        var rendered = new StringBuilder(text.length());
        text.codePoints().forEach(codePoint -> rendered.append(fallback(codePoint)));
        return rendered.toString();
    }

    private static String fallback(int codePoint) {
        return switch (codePoint) {
            case '\u00b7' -> "-";
            case '\u203a' -> ">";
            case '\u2026' -> "...";
            case '\u2713' -> "+";
            case '\u2717' -> "x";
            case '\u25b8' -> ">";
            case '\u25be' -> "v";
            case '\u25c7' -> "<>";
            case '\u25b6' -> ">";
            case '\u25cb' -> "o";
            case '\u2605' -> "*";
            case '\u26a0' -> "!";
            case '\u2265' -> ">=";
            case '\u21b3' -> "\\->";
            case '\u25cf' -> "*";
            case '\u2191' -> "^";
            case '\u2193' -> "v";
            case '\u2192' -> "->";
            case '\u2190' -> "<-";
            case '\u2013' -> "-";
            case '\u2014' -> "-";
            case '\u2022' -> "*";
            case '\u2016' -> "||";
            case '\u23f8' -> "||";
            case '\u21bb' -> "~";
            case '\u25c6' -> "<>";
            case '\u25aa' -> "*";
            case '\u2212' -> "-";
            case '\u2839' -> "|";
            case '\u2500' -> "-";
            case '\u2502' -> "|";
            case '\u250c', '\u2510', '\u2514', '\u2518', '\u251c', '\u2524', '\u252c', '\u2534', '\u253c' -> "+";
            default -> codePoint <= 0x7F ? new String(Character.toChars(codePoint)) : "?";
        };
    }

    private static String firstNonBlank(String... values) {
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
