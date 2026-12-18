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
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

/**
 * The one shared terminal-capability decision of the operator client: whether the terminal is a
 * terminal at all and whether it may receive SGR attributes, colour roles, OSC sequences, desktop
 * notifications or the bell.
 *
 * <p>The dumb rule is one decision: a pipe (no terminal), {@code TERM=dumb} and
 * {@code TERM=dumb-color} receive no SGR of any kind, no OSC title, no OSC 9 notification and no
 * bell. A terminal that allows SGR keeps bold, reverse and the faint rule; colour is switched off
 * on its own by a non-empty {@code NO_COLOR}. The locale never changes the SGR sequences.
 *
 * @param tty               whether a terminal is attached
 * @param dumb              whether the dumb rule applies (no terminal, {@code dumb}, {@code dumb-color})
 * @param colourEnabled     whether role colours may be drawn
 * @param attributesEnabled whether SGR attributes (bold, reverse, faint) may be drawn
 * @param oscEnabled        whether OSC sequences (the window title, clipboard and notifications) may be sent
 * @param bellEnabled       whether the terminal bell may ring
 */
public record TerminalCapability(boolean tty, boolean dumb, boolean colourEnabled, boolean attributesEnabled,
        boolean oscEnabled, boolean bellEnabled) {

    /**
     * @param tty          whether a terminal is attached
     * @param environment  the process environment
     * @param terminalType the terminal type, or {@code null} to read {@code TERM} from the environment
     * @return the capability of that terminal and environment
     */
    public static TerminalCapability forEnvironment(boolean tty, Map<String, String> environment,
                        @Nullable String terminalType) {
        Objects.requireNonNull(environment, "environment");
        var type = terminalType != null ? terminalType : environment.get("TERM");
        var dumbType = Terminal.TYPE_DUMB.equals(type) || "dumb-color".equals(type);
        var dumb = !tty || dumbType;
        var noColor = environment.containsKey("NO_COLOR") && !environment.get("NO_COLOR").isEmpty();
        var sgr = !dumb;
        return new TerminalCapability(tty, dumb, sgr && !noColor, sgr, sgr, sgr);
    }

    /**
     * @param tty         whether a terminal is attached
     * @param environment the process environment, whose {@code TERM} names the terminal type
     * @return the capability of that terminal and environment
     */
    public static TerminalCapability forEnvironment(boolean tty, Map<String, String> environment) {
        Objects.requireNonNull(environment, "environment");
        return forEnvironment(tty, environment, environment.get("TERM"));
    }

    /**
     * @return the capability of the process's own terminal, read from the process environment
     */
    public static TerminalCapability forProcess() {
        var console = System.console();
        return forEnvironment(console != null && console.isTerminal(), System.getenv());
    }
}
