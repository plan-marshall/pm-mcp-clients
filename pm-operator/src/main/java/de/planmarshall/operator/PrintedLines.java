/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import org.jline.utils.WCWidth;

/**
 * Breaks one printed line between its words, so that the terminal never breaks it inside a word, a
 * figure or a command ({@code doc/design/terminal-client/03-dialogues.adoc#terminal}).
 *
 * <ul>
 * <li>A line that fits is returned as it is, with its columns, and so is every line where no width
 *     is known: output that is piped or logged keeps its lines whole.</li>
 * <li>Every further row stands behind the indentation of the line; a line that starts with a mark
 *     ({@code → fix}, {@code ✗ title}, {@code - item}) continues below its text.</li>
 * <li>A command ({@code pm-operator …} up to the end of its sentence, also behind an opening
 *     bracket, or a run between backticks) stays on one row wherever a row can hold it, and so does
 *     a word with the options behind it ({@code system --window today}), as the console names a
 *     command.</li>
 * <li>The indentation is read past the paint a line begins with, and a tab in it reaches to the
 *     next tab stop.</li>
 * <li>A word wider than the terminal stays whole: nothing is cut.</li>
 * <li>Escape sequences (SGR and OSC 8 links) take no cell and are never split.</li>
 * </ul>
 */
@UtilityClass
public class PrintedLines {

    /** The width a caller takes that needs a number where the terminal reports none. */
    static final int DEFAULT_COLUMNS = 80;

    /** The fewest columns a row keeps for its text behind the indentation. */
    private static final int LEAST_TEXT_COLUMNS = 20;

    private static final String COMMAND = "pm-operator";

    /** An SGR or other CSI sequence, or an OSC sequence closed by BEL or ST. */
    private static final Pattern ESCAPE = Pattern.compile(
                        "\u001b\\[[0-9;?]*[ -/]*[@-~]|\u001b\\][^\u0007\u001b]*(?:\u0007|\u001b\\\\)");

    /** A word and the blanks behind it, which stay as they are inside a row. */
    private static final Pattern WORD = Pattern.compile("(\\S+)(\\s*)");

    private static final int TAB_STOP = 8;

    /** A mark of one or two cells that is no letter and no digit, with the blanks behind it. */
    private static final Pattern MARK = Pattern.compile("^([^\\p{L}\\p{N}\\s]{1,2})(\\s+)\\S");

    /**
     * @param text the text, with or without escape sequences
     * @return the cells the text takes on the terminal
     */
    static int cells(String text) {
        Objects.requireNonNull(text, "text");
        var visible = text.indexOf('\u001b') < 0 ? text : ESCAPE.matcher(text).replaceAll("");
        int width = 0;
        int index = 0;
        while (index < visible.length()) {
            int codePoint = visible.codePointAt(index);
            width += Math.max(0, WCWidth.wcwidth(codePoint));
            index += Character.charCount(codePoint);
        }
        return width;
    }

    /**
     * @param line    one line without its line end
     * @param columns the terminal's width in cells; a value below one means that no width is known,
     *                and the line stays whole
     * @return the rows the line is printed as, one or more
     */
    public static List<String> wrap(String line, int columns) {
        return wrap(line, columns, -1);
    }

    /**
     * @param line    one line without its line end
     * @param columns the terminal's width in cells; a value below one means that no width is known,
     *                and the line stays whole
     * @param column  the cells every further row starts at, for a row of two columns that continues
     *                below its second one; a negative value means the line's own indentation, and
     *                behind a mark the start of its text
     * @return the rows the line is printed as, one or more
     */
    static List<String> wrap(String line, int columns, int column) {
        Objects.requireNonNull(line, "line");
        var width = columns;
        if (width < 1 || cells(line) <= width) {
            return List.of(line);
        }
        var lead = lead(line);
        var body = line.substring(lead.length());
        var blanks = " ".repeat(leadCells(lead));
        var indent = column >= 0 ? " ".repeat(column) : blanks + " ".repeat(hang(body));
        if (width - cells(indent) < LEAST_TEXT_COLUMNS) {
            indent = blanks.length() + LEAST_TEXT_COLUMNS <= width ? blanks : "";
        }
        var units = units(body);
        var rows = new ArrayList<String>();
        var row = new StringBuilder(lead);
        var used = blanks.length();
        var empty = true;
        var gap = "";
        for (var unit : units) {
            var parts = unit.fits(width - cells(indent)) ? List.of(unit) : unit.words();
            for (var part : parts) {
                if (!empty && used + cells(gap) + part.cells() > width) {
                    rows.add(row.toString());
                    row.setLength(0);
                    row.append(indent);
                    used = cells(indent);
                    gap = "";
                }
                row.append(gap).append(part.text());
                used += cells(gap) + part.cells();
                empty = false;
                gap = part.gap();
            }
        }
        rows.add(row.toString());
        return rows;
    }

    /** @return the blanks and the escape sequences the line begins with: its indentation, painted or not */
    private static String lead(String line) {
        var escape = ESCAPE.matcher(line);
        int end = 0;
        boolean leading = true;
        while (leading && end < line.length()) {
            if (Character.isWhitespace(line.charAt(end))) {
                end++;
            } else if (escape.region(end, line.length()).lookingAt()) {
                end = escape.end();
            } else {
                leading = false;
            }
        }
        return line.substring(0, end);
    }

    /** @return the cells the indentation takes: an escape sequence none, a tab up to the next tab stop */
    private static int leadCells(String lead) {
        var visible = ESCAPE.matcher(lead).replaceAll("");
        int cells = 0;
        for (int index = 0; index < visible.length(); index++) {
            char blank = visible.charAt(index);
            cells = blank == '\t' ? (cells / TAB_STOP + 1) * TAB_STOP : cells + Math.max(0, WCWidth.wcwidth(blank));
        }
        return cells;
    }

    /** The cells a continuation stands in from the start of the body: below the text behind a mark. */
    private static int hang(String body) {
        var visible = ESCAPE.matcher(body).replaceAll("");
        var mark = MARK.matcher(visible);
        return mark.find() ? cells(mark.group(1)) + mark.group(2).length() : 0;
    }

    /**
     * Splits the body into words and commands. A command is one unit: it moves to the next row as a
     * whole and is broken between its own words only where no row can hold it.
     */
    private static List<Unit> units(String body) {
        var words = new ArrayList<Unit>();
        for (var matcher = WORD.matcher(body); matcher.find(); ) {
            words.add(new Unit(matcher.group(1), matcher.group(2), List.of()));
        }
        var units = new ArrayList<Unit>();
        int index = 0;
        while (index < words.size()) {
            int end = commandEnd(words, index);
            if (end > index) {
                units.add(joined(words.subList(index, end + 1)));
                index = end + 1;
            } else {
                units.add(words.get(index));
                index++;
            }
        }
        return units;
    }

    /** @return the index of the last word of the command that starts at {@code start}, or {@code start} */
    private static int commandEnd(List<Unit> words, int start) {
        var first = ESCAPE.matcher(words.get(start).text()).replaceAll("");
        // A word that opens a quoted run holds one backtick; `status`, with both is a whole word.
        var quoted = first.startsWith("`") && first.indexOf('`', 1) < 0;
        if (!quoted && !namesTheProgram(first)) {
            return optionsEnd(words, start);
        }
        for (int index = start + 1; index < words.size(); index++) {
            var word = ESCAPE.matcher(words.get(index).text()).replaceAll("");
            if (quoted ? word.contains("`") : endsSentence(word)) {
                return index;
            }
        }
        return quoted ? start : words.size() - 1;
    }

    /** @return whether the word is the program's name, alone or behind an opening bracket or quote */
    private static boolean namesTheProgram(String word) {
        if (!word.endsWith(COMMAND)) {
            return false;
        }
        for (int index = 0; index < word.length() - COMMAND.length(); index++) {
            if (Character.isLetterOrDigit(word.charAt(index))) {
                return false;
            }
        }
        return true;
    }

    /**
     * A command as the console names it has no program name: the word before an option belongs to
     * it, and so do the options and the value behind each.
     *
     * @return the index of the last word of the options behind {@code start}, or {@code start}
     */
    private static int optionsEnd(List<Unit> words, int start) {
        int end = start;
        while (end + 1 < words.size() && plain(words, end + 1).startsWith("--") && !endsSentence(plain(words, end))) {
            end++;
            if (end + 1 < words.size() && !endsSentence(plain(words, end))
                                && Character.isLetterOrDigit(plain(words, end + 1).charAt(0))) {
                end++;
            }
        }
        return end;
    }

    private static String plain(List<Unit> words, int index) {
        var plain = ESCAPE.matcher(words.get(index).text()).replaceAll("");
        return plain.isEmpty() ? " " : plain;
    }

    private static boolean endsSentence(String word) {
        return word.endsWith(".") || word.endsWith(",") || word.endsWith(";") || word.endsWith(":")
                            || word.endsWith(")") || word.endsWith("`");
    }

    private static Unit joined(List<Unit> words) {
        var text = new StringBuilder();
        for (int index = 0; index < words.size(); index++) {
            text.append(words.get(index).text());
            if (index < words.size() - 1) {
                text.append(words.get(index).gap());
            }
        }
        return new Unit(text.toString(), words.getLast().gap(), List.copyOf(words));
    }

    /**
     * @param text  the word, or the command with the blanks between its words
     * @param gap   the blanks behind it
     * @param words the words of a command, empty for a single word
     */
    private record Unit(String text, String gap, List<Unit> words) {

        int cells() {
            return PrintedLines.cells(text);
        }

        boolean fits(int available) {
            return words.isEmpty() || cells() <= available;
        }
    }
}
