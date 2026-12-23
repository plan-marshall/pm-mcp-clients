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
import java.util.Set;
import org.jline.terminal.Terminal;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.operator.tui.TerminalCapability;

import lombok.experimental.UtilityClass;

/**
 * The console's desktop notification: one OSC 9 sequence, sent only where the terminal is known to
 * show it and the operator has not switched it off.
 *
 * <p>A terminal shows it when the shared terminal-capability decision allows OSC sequences (never a
 * pipe, {@code TERM=dumb} or {@code TERM=dumb-color}) and {@code TERM_PROGRAM} names iTerm2,
 * WezTerm or Ghostty. Every other terminal receives neither a notification nor a bell: a sequence
 * nobody shows and a bell the operator did not ask for are both worse than the notice line the
 * console prints anyway. The machine configuration key {@code console.notify} switches the
 * notification off; a configuration that is missing, cannot be read or does not set the key to a
 * boolean keeps the default {@code true}.
 */
@UtilityClass
class TerminalNotifier {

    /** The {@code TERM_PROGRAM} values of the terminals that show an OSC 9 desktop notification. */
    static final Set<String> NOTIFYING_TERMINALS = Set.of("iTerm.app", "WezTerm", "ghostty");

    private static final String TERM_PROGRAM = "TERM_PROGRAM";
    private static final String OSC_NOTIFY = "\u001B]9;";
    private static final String BEL = "\u0007";

    /**
     * Sends one desktop notification where the terminal shows one and the configuration allows it,
     * and nothing at all everywhere else.
     *
     * @param context  the operator context, which names the environment and the machine configuration
     * @param terminal the terminal the console runs on
     * @param payload  the notification text; it is neutralised here before it is written
     * @return whether the notification was written
     */
    static boolean send(OperatorContext context, Terminal terminal, String payload) {
        if (!shows(context, terminal) || !configured(context)) {
            return false;
        }
        terminal.writer().write(OSC_NOTIFY
                            + AsciiOutput.text(context, TerminalSanitizer.sanitizeNotification(payload)) + BEL);
        terminal.writer().flush();
        return true;
    }

    /**
     * @param context  the operator context
     * @param terminal the terminal the console runs on
     * @return whether that terminal is known to show an OSC 9 notification
     */
    static boolean shows(OperatorContext context, Terminal terminal) {
        var program = context.environment().get(TERM_PROGRAM);
        return program != null && NOTIFYING_TERMINALS.contains(program)
                            && TerminalCapability.forEnvironment(context.isInteractiveTerminal(), context.environment(),
                                                terminal.getType()).oscEnabled();
    }

    /**
     * Reads {@code console.notify} of the machine configuration.
     *
     * @param context the operator context
     * @return the configured value, or the default {@code true} where the file is missing, cannot be
     *         read as one JSON object or does not set the key to a boolean
     */
    static boolean configured(OperatorContext context) {
        try {
            var raw = context.directFiles().readMachineConfig();
            if (raw.isPresent()) {
                var config = JsonTree.asObject(JsonTree.parse(raw.get()));
                if (config != null && config.get("console") instanceof Map<?, ?> console
                                    && console.get("notify") instanceof Boolean notify) {
                    return notify;
                }
            }
            // A configuration that cannot be read keeps the default: the notification is a comfort,
            // and its switch must not stop the console over a file the daemon owns.
        } catch (IOException _) {
            return true;
        }
        return true;
    }
}
