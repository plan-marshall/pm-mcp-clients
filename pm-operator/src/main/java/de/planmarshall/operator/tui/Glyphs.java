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

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import org.jline.utils.WCWidth;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.process.NodeState;

/**
 * The single home of the client's glyphs (CLI-VD-P-02): the UTF-8 table and the ASCII fallback it
 * is rendered through when the operator's locale is not UTF-8.
 *
 * <p>{@link #ascii(String)} maps every glyph of {@link #utf8Table()} to its documented ASCII
 * equivalent and replaces any other character above {@code 0x7F}, so a screen rendered under
 * {@code LANG=C} carries no byte above {@code 0x7F}. {@link #asciiMode(Map)} decides from
 * {@code LC_ALL}, {@code LC_CTYPE} and {@code LANG} whether the fallback applies.
 *
 * <p>A process node's state has a table of its own — {@link #stateGlyph(NodeState)} and its ASCII
 * form {@link #stateGlyph(NodeState, boolean)} — because two states and a separator share a code
 * point ({@code ·}) while each state keeps a distinct ASCII glyph of its own.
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
    /**
     * The selected-row marker ({@code ›}, ASCII {@code >}): it shares the prompt symbol's glyph and
     * is distinct from every state glyph, so a selected running row reads two characters
     * ({@code › ▶ running}).
     */
    public static final String SELECTION = CHEVRON;
    /** The needs-you glyph ({@code !}). */
    public static final String NEEDS = "!";
    /** A collapsed tree node ({@code ▸}, ASCII {@code >}): a branch that {@code Space} opens, and nothing else. */
    public static final String COLLAPSED = "\u25b8";
    /**
     * A plan in a list that shows only its name ({@code ▫}, ASCII {@code []}), beside the epic's
     * {@code ◇}; where the word {@code plan} stands beside the name, the plan carries no sign.
     */
    public static final String PLAN = "\u25ab";
    /** An expanded tree node ({@code ▾}). */
    public static final String EXPANDED = "\u25be";
    /** A decision node ({@code ◇}). */
    public static final String EPIC = "\u25c7";
    /** A running state ({@code ▶}). */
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
    /** The two arrow keys as the name of a key ({@code ↑↓}, ASCII {@code Up/Down}). */
    public static final String ARROW_KEYS = ARROW_UP + ARROW_DOWN;
    /** En dash ({@code –}). */
    public static final String DASH = "\u2013";
    /** Em dash ({@code —}). */
    public static final String EM_DASH = "\u2014";
    /** A bullet ({@code •}). */
    public static final String BULLET = "\u2022";
    /** The paused state as double bars ({@code ‖}). */
    public static final String PAUSED = "\u2016";
    /** A reload mark ({@code ↻}). */
    public static final String REFRESH = "\u21bb";
    /** A filled diamond ({@code ◆}). */
    public static final String DIAMOND = "\u25c6";
    /** A small square ({@code ▪}). */
    public static final String SQUARE = "\u25aa";
    /** A progress mark, half a circle ({@code ◐}). */
    public static final String PROGRESS = "\u25d0";
    /** The mark of a value the operator can still change ({@code ✎}). */
    public static final String EDITABLE = "\u270e";
    /** A minus sign ({@code −}). */
    public static final String MINUS = "\u2212";
    /** The cursor at the end of a field that takes text ({@code ▏}). */
    public static final String TEXT_CURSOR = "\u258f";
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
    /** The times sign before a count of runs ({@code ×}, ASCII {@code x}). */
    public static final String TIMES = "\u00d7";
    /** A full block, the dark module pair of a drawn code ({@code █}, ASCII {@code #}). */
    public static final char FULL_BLOCK = '\u2588';

    /**
     * @param codePoint a code point
     * @return whether the code point is one of the design's glyphs, which alone carry a colour role
     */
    public static boolean isGlyph(int codePoint) {
        return codePoint == '!' || FALLBACK.containsKey(codePoint);
    }

    /**
     * @param text the visible text
     * @return the end index of the one leading glyph of the design's one- or two-cell table, or
     *         {@code -1} when the text does not start with such a glyph
     */
    public static int leadingGlyphEnd(String text) {
        Objects.requireNonNull(text, "text");
        if (text.isEmpty()) {
            return -1;
        }
        int codePoint = text.codePointAt(0);
        if (!isGlyph(codePoint)) {
            return -1;
        }
        int width = WCWidth.wcwidth(codePoint);
        if (width != 1 && width != 2) {
            return -1;
        }
        return Character.charCount(codePoint);
    }

    /**
     * @param state the state of a process node
     * @return the state's glyph in the UTF-8 table
     */
    public static String stateGlyph(NodeState state) {
        Objects.requireNonNull(state, "state");
        return switch (state) {
            case DONE -> CHECK;
            case RUNNING -> RUNNING;
            case WAITING_FOR_OPERATOR -> "!";
            case FAILED -> CROSS;
            case PLANNED -> PLANNED;
            case NOT_TAKEN -> DASH;
            case NOT_IN_PLAN -> DOT;
        };
    }

    /**
     * @param state the state of a process node
     * @param ascii whether the locale is not UTF-8, so the state is rendered through the ASCII table
     * @return the state's glyph in the active table: distinct for every state, the separator's
     *         {@code ·} and the state's {@code ·} kept apart by their different ASCII fallbacks
     */
    public static String stateGlyph(NodeState state, boolean ascii) {
        Objects.requireNonNull(state, "state");
        if (!ascii) {
            return stateGlyph(state);
        }
        return switch (state) {
            case DONE -> "+";
            case RUNNING -> ">>";
            case WAITING_FOR_OPERATOR -> "!";
            case FAILED -> "x";
            case PLANNED -> "o";
            case NOT_TAKEN -> "-";
            case NOT_IN_PLAN -> ".";
        };
    }

    /**
     * @param text the visible text of a state cell
     * @return {@code true} when the text starts with the ASCII state glyph of any state, alone or
     *         before a space
     */
    static boolean startsWithAsciiStateGlyph(String text) {
        Objects.requireNonNull(text, "text");
        for (var state : NodeState.values()) {
            var glyph = stateGlyph(state, true);
            if (text.equals(glyph) || text.startsWith(glyph + " ")) {
                return true;
            }
        }
        return false;
    }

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
        var upper = raw.toUpperCase(Locale.ROOT);
        return !upper.contains("UTF-8") && !upper.contains("UTF8");
    }

    /**
     * @return every glyph of the fallback catalog, joined in one string
     */
    public static String utf8Table() {
        var table = new StringBuilder();
        FALLBACK.keySet().stream().sorted().forEach(table::appendCodePoint);
        return table.toString();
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
        // The pair names two keys; a single arrow is the mark of rows above or below.
        text.replace(ARROW_KEYS, ARROW_KEYS_ASCII).codePoints().forEach(codePoint -> rendered.append(fallback(codePoint)));
        return rendered.toString();
    }

    /** The arrow keys by their names: {@code ^v} reads as {@code Ctrl+V}. */
    private static final String ARROW_KEYS_ASCII = "Up/Down";

    /** The ASCII fallback of every glyph of the UTF-8 table. */
    private static final Map<Integer, String> FALLBACK = Map.ofEntries(
                        Map.entry((int) '\u00b7', "-"),
                        Map.entry((int) '\u23f3', "~"),
                        Map.entry((int) '\u203a', ">"),
                        Map.entry((int) '\u2026', "..."),
                        Map.entry((int) '\u2713', "+"),
                        Map.entry((int) '\u2717', "x"),
                        Map.entry((int) '\u25b8', ">"),
                        Map.entry((int) '\u25ab', "[]"),
                        Map.entry((int) '\u25be', "v"),
                        Map.entry((int) '\u25c7', "<>"),
                        Map.entry((int) '\u270e', "*"),
                        Map.entry((int) '\u25b6', ">>"),
                        Map.entry((int) '\u25cb', "o"),
                        Map.entry((int) '\u2605', "*"),
                        Map.entry((int) '\u26a0', "!"),
                        Map.entry((int) '\u2265', ">="),
                        Map.entry((int) '\u21b3', "->"),
                        Map.entry((int) '\u25cf', "*"),
                        Map.entry((int) '\u2191', "^"),
                        Map.entry((int) '\u2193', "v"),
                        Map.entry((int) '\u2192', "->"),
                        Map.entry((int) '\u2190', "<-"),
                        Map.entry((int) '\u2013', "-"),
                        Map.entry((int) '\u2014', "-"),
                        Map.entry((int) '\u2022', "*"),
                        Map.entry((int) '\u2016', "||"),
                        Map.entry((int) '\u21bb', "~"),
                        Map.entry((int) '\u25c6', "<>"),
                        Map.entry((int) '\u25aa', "*"),
                        Map.entry((int) '\u25d0', "~"),
                        Map.entry((int) '\u2212', "-"),
                        Map.entry((int) '\u2839', "|"),
                        Map.entry((int) '\u2500', "-"),
                        Map.entry((int) '\u2502', "|"),
                        Map.entry((int) '\u250c', "+"),
                        Map.entry((int) '\u2510', "+"),
                        Map.entry((int) '\u2514', "+"),
                        Map.entry((int) '\u2518', "+"),
                        Map.entry((int) '\u251c', "+"),
                        Map.entry((int) '\u2524', "+"),
                        Map.entry((int) '\u252c', "+"),
                        Map.entry((int) '\u2534', "+"),
                        Map.entry((int) '\u253c', "+"),
                        Map.entry((int) '\u00d7', "x"),
                        Map.entry((int) '\u201c', "\""),
                        Map.entry((int) '\u201d', "\""),
                        Map.entry((int) '\u201e', "\""),
                        Map.entry((int) '\u2018', "'"),
                        Map.entry((int) '\u2019', "'"),
                        Map.entry((int) '\u201a', "'"),
                        Map.entry((int) '\u2261', "="),
                        Map.entry((int) '\u2197', "@"),
                        Map.entry((int) '\u00bb', "&"),
                        Map.entry((int) '\u2588', "#"),
                        Map.entry((int) '\u258f', "_"),
                        Map.entry((int) '\u2591', "."));

    private static final Map<Integer, String> TRANSLITERATION = Map.ofEntries(
                        Map.entry((int) '\u00e4', "ae"),
                        Map.entry((int) '\u00f6', "oe"),
                        Map.entry((int) '\u00fc', "ue"),
                        Map.entry((int) '\u00c4', "Ae"),
                        Map.entry((int) '\u00d6', "Oe"),
                        Map.entry((int) '\u00dc', "Ue"),
                        Map.entry((int) '\u00df', "ss"));

    private static String fallback(int codePoint) {
        var mapped = FALLBACK.get(codePoint);
        if (mapped != null) {
            return mapped;
        }
        var transliterated = TRANSLITERATION.get(codePoint);
        if (transliterated != null) {
            return transliterated;
        }
        return codePoint <= 0x7F ? new String(Character.toChars(codePoint)) : "?";
    }

    private static @Nullable String firstNonBlank(String... values) {
        for (var value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
