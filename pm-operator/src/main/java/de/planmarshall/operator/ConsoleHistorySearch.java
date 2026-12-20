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

import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import org.jline.reader.LineReader;
import org.jline.reader.Widget;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.tui.Style;

/**
 * The console's reverse history search: it shows the catalogue's own search label in the interface
 * language instead of JLine's hard-coded {@code bck-i-search:}, finds the most recent history entry
 * that contains the typed text, and {@code Ctrl+R} walks older matches.
 */
final class ConsoleHistorySearch implements Widget {

    /** The widget's name in the reader's widget table. */
    static final String NAME = "pm-history-search";

    private final OperatorContext context;
    private final LineReader reader;

    ConsoleHistorySearch(OperatorContext context, LineReader reader) {
        this.context = Objects.requireNonNull(context, "context");
        this.reader = Objects.requireNonNull(reader, "reader");
    }

    @Override
    public boolean apply() {
        var terminal = reader.getTerminal();
        var locale = context.clientEnvironment().locale();
        var prompt = MessageCatalogue.format(locale, "operator.console.history.search", Map.of());
        var query = new StringBuilder();
        var match = new String[]{null};
        try {
            while (true) {
                terminal.writer().print("\r" + Style.eraseLine() + prompt + query);
                terminal.writer().flush();
                int c = terminal.reader().read();
                if (c < 0 || c == 3 || c == 27) {
                    break;
                }
                if (c == '\r' || c == '\n') {
                    if (match[0] != null) {
                        replaceBuffer(match[0]);
                    }
                    break;
                }
                if (c == 127 || c == 8) {
                    if (!query.isEmpty()) {
                        query.deleteCharAt(query.length() - 1);
                    }
                } else if (c == 18) {
                    // Ctrl+R walks to the older match before the current one.
                    var start = match[0] != null ? indexOf(match[0]) - 1 : reader.getHistory().size() - 1;
                    var older = findBefore(query.toString(), start);
                    if (older != null) {
                        match[0] = older;
                    }
                } else if (c >= 32) {
                    query.append((char) c);
                }
                if (!query.isEmpty()) {
                    match[0] = findBefore(query.toString(), reader.getHistory().size() - 1);
                }
            }
        } catch (IOException _) {
            // A reader failure leaves the line as it was.
        } finally {
            terminal.writer().print("\r" + Style.eraseLine());
            terminal.writer().flush();
        }
        reader.callWidget(LineReader.REDRAW_LINE);
        return true;
    }

    private void replaceBuffer(String text) {
        var buffer = reader.getBuffer();
        buffer.clear();
        buffer.write(text);
    }

    private int indexOf(String line) {
        for (int i = reader.getHistory().size() - 1; i >= 0; i--) {
            if (line.equals(reader.getHistory().get(i))) {
                return i;
            }
        }
        return reader.getHistory().size() - 1;
    }

    private String findBefore(String query, int start) {
        if (query.isEmpty()) {
            return null;
        }
        for (int i = Math.min(start, reader.getHistory().size() - 1); i >= 0; i--) {
            var entry = reader.getHistory().get(i);
            if (entry != null && entry.contains(query)) {
                return entry;
            }
        }
        return null;
    }
}
