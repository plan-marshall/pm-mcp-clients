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

import java.util.List;
import java.util.Locale;
import lombok.experimental.UtilityClass;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TerminalCapability;

/**
 * Resolves the colour roles and weights the operator's terminal allows for the printed paths and
 * the dialogues: no colour or SGR without a TTY, on a pipe, with {@code TERM=dumb} or
 * {@code TERM=dumb-color}; {@code NO_COLOR} drops colour only and keeps bold, reverse and the faint
 * rule.
 */
@UtilityClass
public class OperatorStyle {

    /** The character every escape sequence begins with: a line that holds one is painted already. */
    private static final int ESCAPE = 0x1B;

    /** The mark a line of success begins with. */
    private static final String DONE_MARK = Glyphs.CHECK + " ";
    private static final String REFUSED_MARK = Glyphs.CROSS + " ";

    /**
     * @param context the operator context
     * @return the style the terminal and its environment allow
     */
    public static Style of(OperatorContext context) {
        return of(context, null);
    }

    /**
     * @param context  the operator context
     * @param terminal the active terminal, or {@code null} to read a terminal scoped on the
     *                 context
     * @return the style the active terminal and its environment allow
     */
    public static Style of(OperatorContext context, @Nullable Terminal terminal) {
        return Style.forEnvironment(context.isInteractiveTerminal(),
                            context.clientEnvironment().buildEnvironment(),
                            terminal != null ? terminal.getType() : context.activeTerminalType());
    }

    /**
     * Makes a label of a printed line a terminal hyperlink (OSC 8) where the terminal takes escape
     * sequences, as a plan's pull request number is one ({@code 19-actions.adoc}): the capability
     * that sends the clipboard's sequence decides. A pipe, a dumb terminal and a locale without
     * UTF-8 get the plain label, and so does a label without an address or with one that is no web
     * address ({@link WebAddress}): the address is another program's text, and a terminal opens
     * what a link names. The writer of printed lines counts the sequence as no cell.
     *
     * @param context the operator context
     * @param url     the address, or {@code null}
     * @param label   the visible text
     * @return the link, or the label with its control sequences removed
     */
    public static String link(OperatorContext context, @Nullable String url, String label) {
        var environment = context.clientEnvironment().buildEnvironment();
        var linked = !Glyphs.asciiMode(environment) && TerminalCapability.forEnvironment(
                            context.isInteractiveTerminal(), environment, context.activeTerminalType()).oscEnabled();
        return OverviewFormatting.osc8Link(linked && WebAddress.of(url).isPresent() ? url : null, label);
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

    /**
     * Paints the warning glyph a value carries, as an expired token's, in the attention colour.
     *
     * @param value the composed value
     * @param style the style the terminal allows
     * @return the value with its glyph painted, or {@code value} unchanged without one
     */
    public static String paintWarning(String value, Style style) {
        int warning = value.indexOf(Glyphs.WARN);
        return warning < 0 ? value
                            : value.substring(0, warning)
                            + style.paint(Style.Role.ATTENTION, value.substring(warning));
    }

    /**
     * Maps a normalized wire status or state token to its design colour role.
     *
     * @param stateKey the raw state or outcome word, or {@code null}
     * @return the role, or {@code null} for neutral states
     */
    public static Style.@Nullable Role stateRole(@Nullable String stateKey) {
        if (stateKey == null || stateKey.isBlank()) {
            return null;
        }
        return switch (stateKey.trim().toLowerCase(Locale.ROOT).replace(' ', '_')) {
            case "running", "checking", "fetching", "screening", "busy", "starting", "restarting", "draining",
                "upgrading", "working" -> Style.Role.RUNNING;
            case "waiting", "waiting_for_you", "waiting_for_operator", "pausing", "paused", "held", "flagged",
                "unscreened", "waits", "open", "operator_wait" -> Style.Role.ATTENTION;
            case "failed", "landing_failed", "cancelled", "abandoned", "aborted", "returned", "stopping", "stopped",
                "dropped" -> Style.Role.DANGER;
            case "done", "completed", "shipped", "merged", "ready", "stored", "copied", "moved", "kept" ->
                Style.Role.DONE;
            default -> null;
        };
    }

    /**
     * A line of success as every verb prints it: the leading {@code ✓} in the done role
     * ({@code 03-dialogues.adoc}, colour roles). The mark is added where the text carries none, the
     * indentation stays before it, and a line that is painted already is left as it is.
     *
     * @param line  the composed line, with or without its mark
     * @param style the style the terminal allows
     * @return the line with its mark painted
     */
    public static String done(String line, Style style) {
        if (line.indexOf(ESCAPE) >= 0) {
            return line;
        }
        var text = line.stripLeading();
        var indentation = line.substring(0, line.length() - text.length());
        var marked = text.startsWith(DONE_MARK) ? text : DONE_MARK + text;
        return indentation + style.paint(Style.Role.DONE, marked);
    }

    /**
     * A line of refusal as every verb prints it: the leading {@code ✗}
     * ({@code 03-dialogues.adoc#refusals}). The mark is added where the text carries none, the
     * indentation stays before it, and a line that is painted already is left as it is.
     *
     * @param line the composed line, with or without its mark
     * @return the line with its mark
     */
    public static String refused(String line) {
        if (line.indexOf(ESCAPE) >= 0) {
            return line;
        }
        var text = line.stripLeading();
        if (text.startsWith(REFUSED_MARK)) {
            return line;
        }
        return line.substring(0, line.length() - text.length()) + REFUSED_MARK + text;
    }

    /**
     * @param line a line of refusal without its colours
     * @return the sentence without the leading mark, for a place that has a sign of its own
     */
    public static String withoutRefusedMark(String line) {
        for (var mark : List.of(REFUSED_MARK, Glyphs.ascii(REFUSED_MARK))) {
            if (line.startsWith(mark)) {
                return line.substring(mark.length()).strip();
            }
        }
        return line;
    }

    /**
     * Paints a plain line according to its leading design glyph ({@code ✓}, {@code ✗}, {@code !},
     * {@code ▶}) if it carries no escape sequence yet.
     *
     * @param text  the composed line
     * @param style the style the terminal allows
     * @return the painted line, or {@code text} unchanged
     */
    public static String paintByLeadingGlyph(String text, Style style) {
        if (text.indexOf(ESCAPE) >= 0) {
            return text;
        }
        if (text.startsWith(DONE_MARK)) {
            return style.paint(Style.Role.DONE, text);
        }
        if (text.startsWith(Glyphs.CROSS + " ")) {
            return style.paint(Style.Role.DANGER, text);
        }
        if (text.startsWith("! ")) {
            return style.paint(Style.Role.ATTENTION, text);
        }
        if (text.startsWith(Glyphs.RUNNING + " ")) {
            return style.paint(Style.Role.RUNNING, text);
        }
        return text;
    }
}
