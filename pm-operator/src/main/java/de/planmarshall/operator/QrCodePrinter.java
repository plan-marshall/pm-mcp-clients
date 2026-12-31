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

import java.io.PrintWriter;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.tui.Glyphs;

/**
 * Prints a QR code with the lines that belong to it
 * ({@code doc/design/terminal-client/05-transcripts-entry.adoc}, <em>Another Device</em>).
 *
 * <ul>
 * <li>The code is drawn whole or not at all. It is drawn where it fits the terminal: its rows are
 *     no wider than the terminal, and its rows, the rows of the screen the lines below it take
 *     ({@link #screenRows}: a line the writer or the terminal breaks counts every row it takes)
 *     and the line of the prompt are no more than the terminal's rows, so that its upper edge is
 *     still on the screen when the verb
 *     is done. Where it does not fit, one line says which window it needs, and the lines follow:
 *     the address and the code to type remain.</li>
 * <li>Its rows are black on white whatever the theme and go through
 *     {@link AsciiOutput#verbatim(PrintWriter)}, so the writer never breaks them.</li>
 * <li>The address and the code to type stand beside a half-block code where the terminal is wide
 *     enough for the wider of them, and below it, at the left edge of its dark modules, where it is
 *     not; below an ASCII code always. The note on a loopback address stands below the code always.
 *     What stands below goes through the writer of printed lines as every text does.</li>
 * <li>Where no size is known — the output is piped — the code is drawn: a pipe has no screen.</li>
 * </ul>
 */
@UtilityClass
class QrCodePrinter {

    /** The blanks before a code. */
    private static final String INDENT = "  ";

    /** The blanks between a code and a line beside it. */
    private static final String BESIDE = "      ";

    private static final Set<String> LOOPBACK_HOSTS = Set.of("127.0.0.1", "localhost", "[::1]");

    /**
     * Prints the QR code of a pairing code with its address, its validity and, for a loopback
     * address, the line that says which machine reaches it.
     *
     * @param context   the operator context
     * @param out       the verb's writer
     * @param pairing   the code
     * @param following the lines the verb prints below this block, as it prints them, which the
     *                  screen must hold too
     */
    static void print(OperatorContext context, PrintWriter out, EntryFlow.PairingCode pairing, List<String> following) {
        var locale = context.clientEnvironment().locale();
        var lines = new ArrayList<String>();
        lines.add(pairing.url());
        lines.add(MessageCatalogue.format(locale, "operator.web.code_valid_until",
                            Map.of("code", pairing.code(), "time", pairing.validUntil(context.clock()))));
        print(context, out, pairing.url(), lines, following);
    }

    /**
     * Prints the QR code of an address with the lines that belong to it.
     *
     * @param context   the operator context
     * @param out       the verb's writer
     * @param address   the address the code carries
     * @param lines     the lines beside or below the code, the address first
     * @param following the lines the verb prints below this block, as it prints them, which the
     *                  screen must hold too
     */
    static void print(OperatorContext context, PrintWriter out, String address, List<String> lines,
                        List<String> following) {
        var locale = context.clientEnvironment().locale();
        // The note on a loopback address is a sentence, not a part of the code's caption: it stands
        // below the code always, so that it never decides whether the address stands beside it.
        var shown = new ArrayList<>(lines);
        if (loopback(address)) {
            shown.add(MessageCatalogue.format(locale, "operator.web.loopback_only",
                                Map.of("program", context.program())));
        }
        var ascii = Glyphs.asciiMode(context.clientEnvironment().buildEnvironment());
        var drawing = QrCodeRenderer.draw(address, ascii);
        var columns = context.printedColumns();
        var rows = drawing.rows();
        var firstBeside = Math.max(1, (rows.size() - shown.size()) / 2);
        var beside = besideCount(drawing, lines, ascii, columns, firstBeside);
        var neededColumns = INDENT.length() + drawing.columns();
        var below = INDENT + " ".repeat(QrCodeRenderer.QUIET_ZONE * (ascii ? 2 : 1));
        // A line below the code that is longer than the terminal is wide takes more than one row,
        // and so does a line the verb prints below this block: each is a row the screen must hold.
        var rowsBelow = shown.subList(beside, shown.size()).stream()
                            .mapToInt(line -> screenRows(out, below + line, columns)).sum();
        var rowsFollowing = following.stream().mapToInt(line -> screenRows(out, line, columns)).sum();
        var neededRows = rows.size() + rowsBelow + rowsFollowing + 1;
        var screenRows = context.printedRows();
        if ((columns > 0 && neededColumns > columns) || (screenRows > 0 && neededRows > screenRows)) {
            out.println(MessageCatalogue.format(locale, "operator.web.qr_left_out",
                                Map.of("columns", neededColumns, "rows", neededRows)));
            shown.forEach(line -> out.println(INDENT + line));
            return;
        }
        var style = OperatorStyle.of(context);
        var code = AsciiOutput.verbatim(out);
        for (int row = 0; row < rows.size(); row++) {
            var side = row - firstBeside;
            code.println(INDENT + style.blackOnWhite(rows.get(row))
                                + (side >= 0 && side < beside ? BESIDE + shown.get(side) : ""));
        }
        shown.subList(beside, shown.size()).forEach(line -> out.println(below + line));
    }

    /**
     * @param out     the verb's writer
     * @param line    a line as the verb prints it, with its indentation
     * @param columns the terminal's width in cells, or {@code 0} where none is known
     * @return the rows of the screen the line takes: the rows the writer breaks it into, measured on
     *         the text as the writer writes it (the ASCII table can make it longer), and for each of
     *         them the rows the terminal breaks it into where it is wider than the terminal
     */
    static int screenRows(PrintWriter out, String line, int columns) {
        var taken = 0;
        for (var row : PrintedLines.wrap(AsciiOutput.written(out, line), AsciiOutput.wrapColumns(out))) {
            taken += columns > 0 ? Math.max(1, (PrintedLines.cells(row) + columns - 1) / columns) : 1;
        }
        return taken;
    }

    /**
     * @return how many of the lines stand beside the code: all that its rows hold where the widest
     *         fits the terminal beside a half-block code, none otherwise
     */
    private static int besideCount(QrCodeRenderer.Drawing drawing, List<String> lines, boolean ascii, int columns,
                        int firstBeside) {
        if (ascii) {
            return 0;
        }
        var widest = lines.stream().mapToInt(PrintedLines::cells).max().orElse(0);
        if (columns > 0 && INDENT.length() + drawing.columns() + BESIDE.length() + widest > columns) {
            return 0;
        }
        return Math.min(lines.size(), drawing.rows().size() - firstBeside);
    }

    /**
     * @param address an address
     * @return whether it names the loopback interface, which no other device reaches
     */
    static boolean loopback(String address) {
        try {
            var host = URI.create(address).getHost();
            return host != null && LOOPBACK_HOSTS.contains(host);
        } catch (IllegalArgumentException _) {
            return false;
        }
    }
}
