/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;

import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

/**
 * Wraps the prompt line of a dialogue between its keys
 * ({@code doc/design/terminal-client/03-dialogues.adoc#frame}): a prompt names its links as
 * segments three spaces apart ({@code Decide? [Enter]   b) back   ?   ›}), and a row that is too long
 * for the terminal is broken between two segments, never inside a key or a word. The mark the
 * operator types behind never stands alone on a row: it takes the segment before it along.
 */
@UtilityClass
public class PromptWrap {

    /** What separates two segments of a prompt. */
    public static final String SEPARATOR = "   ";

    /** The width a prompt is wrapped to where the terminal reports none. */
    public static final int DEFAULT_WIDTH = 80;

    /** What marks the act that Enter takes. */
    private static final String ENTER = "[Enter]";

    /** The separator as the pattern a prompt is split at. */
    private static final Pattern BETWEEN = Pattern.compile(SEPARATOR, Pattern.LITERAL);

    /** A word and the blanks behind it, which stay as they are inside a row. */
    private static final Pattern WORD = Pattern.compile("(\\S+)(\\s*)");

    /** The cells kept free behind the mark, so that a short answer stays on the mark's row. */
    private static final int INPUT_CELLS = 4;

    /**
     * Wraps a prompt between its segments.
     *
     * @param prompt the prompt in one row, its segments {@link #SEPARATOR} apart
     * @param width  the terminal's width in cells; a value below one means {@link #DEFAULT_WIDTH}
     * @return the prompt, with a line break in place of a separator wherever the row would pass the
     *         width; a prompt that fits, and a segment that alone is wider, are returned unchanged
     */
    public static String betweenKeys(String prompt, int width) {
        var columns = width < 1 ? DEFAULT_WIDTH : width;
        if (cells(prompt) + INPUT_CELLS <= columns) {
            return prompt;
        }
        var rows = rows(List.of(BETWEEN.split(prompt, -1)), columns);
        return String.join(System.lineSeparator(), rows);
    }

    /**
     * Gives the act that Enter takes its weight, its {@code [Enter]} included, and nothing else of the prompt.
     *
     * @param prompt the prompt, already wrapped: the weight takes no cells
     * @param style  the weights the terminal allows
     * @return the prompt as it is drawn
     */
    public static String weighted(String prompt, Style style) {
        var enter = prompt.indexOf(ENTER);
        if (enter < 0) {
            return prompt;
        }
        var gap = prompt.lastIndexOf(SEPARATOR, enter);
        var row = prompt.lastIndexOf('\n', enter);
        var start = Math.max(gap < 0 ? 0 : gap + SEPARATOR.length(), row + 1);
        var end = enter + ENTER.length();
        return prompt.substring(0, start) + style.paint(Style.Role.PLACE, prompt.substring(start, end))
                            + prompt.substring(end);
    }

    /**
     * Wraps a prompt between its segments, every row behind the same indent.
     *
     * @param prompt the prompt in one row, its segments {@link #SEPARATOR} apart
     * @param width  the terminal's width in cells; a value below one means {@link #DEFAULT_WIDTH}
     * @param indent what stands before every row
     * @return the indented prompt, wrapped so that a row with its indent stays within the width
     */
    public static String indented(String prompt, int width, String indent) {
        var columns = width < 1 ? DEFAULT_WIDTH : width;
        var rows = betweenKeys(prompt, Math.max(1, columns - cells(indent)));
        return indent + rows.replace(System.lineSeparator(), System.lineSeparator() + indent);
    }

    /**
     * Breaks printed text between its words, so that the terminal never breaks it inside one. Every
     * further row stands behind the indent of its line; a line that fits keeps its columns, and a word
     * wider than the terminal stays whole.
     *
     * @param text  the text, of one or more lines
     * @param width the terminal's width in cells; a value below one means {@link #DEFAULT_WIDTH}
     * @return the text with a line break in place of a blank wherever a row would pass the width
     */
    public static String betweenWords(String text, int width) {
        var columns = width < 1 ? DEFAULT_WIDTH : width;
        return text.lines().map(line -> wordRows(line, columns))
                            .collect(Collectors.joining(System.lineSeparator()));
    }

    private static String wordRows(String line, int columns) {
        if (cells(line) <= columns) {
            return line;
        }
        var body = line.stripLeading();
        var indent = line.substring(0, line.length() - body.length());
        var rows = new ArrayList<String>();
        var row = new StringBuilder(indent);
        var gap = "";
        for (var matcher = WORD.matcher(body); matcher.find(); ) {
            var word = matcher.group(1);
            if (row.length() > indent.length() && cells(row + gap + word) > columns) {
                rows.add(row.toString());
                row.setLength(indent.length());
                gap = "";
            }
            row.append(gap).append(word);
            gap = matcher.group(2);
        }
        rows.add(row.toString());
        return String.join(System.lineSeparator(), rows);
    }

    private static List<String> rows(List<String> segments, int columns) {
        var rows = new ArrayList<List<String>>();
        var row = new ArrayList<String>();
        var used = 0;
        for (var segment : segments) {
            var needed = cells(segment) + (row.isEmpty() ? 0 : SEPARATOR.length());
            if (!row.isEmpty() && used + needed > columns) {
                rows.add(row);
                row = new ArrayList<>();
                needed = cells(segment);
                used = 0;
            }
            row.add(segment);
            used += needed;
        }
        rows.add(row);
        keepTheMarkCompany(rows, columns);
        return rows.stream().map(parts -> String.join(SEPARATOR, parts)).toList();
    }

    /**
     * The last segment is the mark the operator types behind. A mark alone on the last row, or one
     * with no room left to type, takes the last segment of the row above along; behind a segment that
     * alone is wider than the terminal it stays where it was.
     */
    private static void keepTheMarkCompany(List<List<String>> rows, int columns) {
        var last = rows.getLast();
        var lastCells = cells(String.join(SEPARATOR, last));
        var crowded = lastCells + INPUT_CELLS > columns && last.size() > 2;
        if (crowded) {
            var mark = last.removeLast();
            var company = last.removeLast();
            rows.add(new ArrayList<>(List.of(company, mark)));
            return;
        }
        if (last.size() == 1 && rows.size() > 1) {
            var above = rows.get(rows.size() - 2);
            if (above.size() > 1) {
                last.addFirst(above.removeLast());
            } else {
                // A segment wider than the terminal breaks wherever the terminal breaks it: the mark stays on it.
                above.add(rows.removeLast().getFirst());
            }
        }
    }

    private static int cells(String text) {
        return TuiLayout.displayWidth(text);
    }
}
