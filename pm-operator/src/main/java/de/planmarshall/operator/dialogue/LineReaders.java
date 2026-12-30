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

import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Terminal;
import org.jline.utils.InfoCmp.Capability;

/**
 * The one place that builds a line reader of the operator client. A typed line is taken as it was
 * typed: the line editor gives neither the backslash nor {@code !} a meaning, so a path such as
 * {@code C:\temp\new} and a message that holds {@code !!} reach the verb, the chat and the runtime
 * unchanged (doc/design/terminal-client/03-dialogues.adoc, The Terminal Itself).
 *
 * <p>Two things of JLine stand against that, and both are switched off here. Its event expansion
 * drops every backslash and expands {@code !!}. And it binds its mouse widget to the mouse key as
 * the description of the terminal writes it, which for xterm is the four characters backslash,
 * {@code E}, {@code [} and {@code M}, beside the sequence the terminal sends: with that binding a
 * typed backslash before {@code E} is the start of a key, and the editor drops it when no
 * {@code [M} follows.
 *
 * <p>No other class calls {@link LineReaderBuilder}; {@code LineReaderFactoryGuardTest} fails when
 * one does.
 */
@UtilityClass
public class LineReaders {

    /**
     * @param terminal the terminal the reader reads from and draws on
     * @return the reader of a dialogue on that terminal
     */
    public static LineReader on(Terminal terminal) {
        return asTyped(builder(terminal).build(), terminal);
    }

    /**
     * @param terminal the terminal the reader reads from and draws on
     * @param settings what the caller adds to the builder: a completer, options, variables
     * @return the reader on that terminal with the caller's settings
     */
    public static LineReader on(Terminal terminal, Consumer<LineReaderBuilder> settings) {
        var builder = builder(terminal);
        settings.accept(builder);
        return asTyped(builder.build(), terminal);
    }

    private static LineReaderBuilder builder(Terminal terminal) {
        return LineReaderBuilder.builder().terminal(terminal)
                            .option(LineReader.Option.DISABLE_EVENT_EXPANSION, true);
    }

    /**
     * Takes the mouse key out of every key map in the form the description of the terminal writes
     * it, where that form begins with a backslash: the notation of a description, which no key
     * sends. The sequence the terminal sends stays bound. A key map keeps a started key until all of its beginnings are gone, so each beginning
     * that is bound to nothing is taken out after the key, and the single backslash stays the
     * character it is.
     *
     * @param reader   the reader as JLine built it
     * @param terminal the terminal of the reader
     * @return the reader
     */
    private static LineReader asTyped(LineReader reader, Terminal terminal) {
        var written = terminal.getStringCapability(Capability.key_mouse);
        if (written == null || !written.startsWith("\\")) {
            return reader;
        }
        for (var keyMap : reader.getKeyMaps().values()) {
            keyMap.unbind(written);
            for (int length = written.length() - 1; length > 1; length--) {
                var beginning = written.substring(0, length);
                if (keyMap.getBound(beginning) == null) {
                    keyMap.unbind(beginning);
                }
            }
        }
        return reader;
    }
}
