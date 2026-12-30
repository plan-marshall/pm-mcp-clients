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

import lombok.experimental.UtilityClass;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Terminal;

/**
 * The one place that builds a line reader of the operator client. A typed line is taken as it was
 * typed: the line editor gives neither the backslash nor {@code !} a meaning, so a path such as
 * {@code C:\temp\new} and a message that holds {@code !!} reach the verb, the chat and the runtime
 * unchanged (doc/design/terminal-client/03-dialogues.adoc, The Terminal Itself).
 *
 * <p>No other class calls {@link LineReaderBuilder}; {@code LineReaderFactoryGuardTest} fails when
 * one does.
 */
@UtilityClass
public class LineReaders {

    /**
     * @param terminal the terminal the reader reads from and draws on
     * @return a builder over that terminal, for the caller that adds a completer or variables
     */
    public static LineReaderBuilder builder(Terminal terminal) {
        return LineReaderBuilder.builder().terminal(terminal)
                            .option(LineReader.Option.DISABLE_EVENT_EXPANSION, true);
    }

    /**
     * @param terminal the terminal the reader reads from and draws on
     * @return the reader of a dialogue on that terminal
     */
    public static LineReader on(Terminal terminal) {
        return builder(terminal).build();
    }
}
