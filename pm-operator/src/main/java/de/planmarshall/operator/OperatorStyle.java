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

import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.operator.tui.Style;

/**
 * Resolves the colour roles and weights the operator's terminal allows for the printed paths and
 * the dialogues: no colour without a TTY, with {@code NO_COLOR} set to a non-empty value, or with
 * {@code TERM=dumb}; bold, dim and reverse stay unless {@code TERM=dumb}.
 */
@UtilityClass
public class OperatorStyle {

    /**
     * @param context the operator context
     * @return the style the terminal and its environment allow
     */
    public static Style of(OperatorContext context) {
        return Style.forEnvironment(context.isInteractiveTerminal(),
                            context.clientEnvironment().buildEnvironment());
    }

    /**
     * @param line      the composed line
     * @param text      the part of the line to paint
     * @param role      the role, or {@code null} to keep the line as it is
     * @param style     the style the terminal allows
     * @param fromIndex the index the part is searched from, so a word the line already carries
     *                  before the part is not the one painted
     * @return the line with its first occurrence at or after {@code fromIndex} painted
     */
    public static String highlight(String line, String text, Style.@Nullable Role role, Style style,
                        int fromIndex) {
        if (text.isEmpty() || role == null) {
            return line;
        }
        int index = line.indexOf(text, Math.max(0, fromIndex));
        if (index < 0) {
            return line;
        }
        return line.substring(0, index) + style.paint(role, text) + line.substring(index + text.length());
    }
}
