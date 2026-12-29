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
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.operator.tui.TuiRow;

/**
 * What a full-screen level says when its own read was refused: the refusal's own text, never the
 * level's empty-state text ({@code doc/design/terminal-client/15-overview.adoc}).
 *
 * @param title what happened
 * @param cause why the runtime refused
 * @param fix     what to do next
 * @param level   the level the refusal belongs to, so two refusals in one level never share a row id
 */
public record LoadRefusal(String title, String cause, String fix, String level) {

    /** Row id of a level's refusal. */
    public static final String ROW_ID = "__refusal__";

    private static final String UNREACHABLE = "operator.refusal.unreachable";

    /**
     * Reads the refusal out of the runtime's answer.
     *
     * @param locale   the interface locale
     * @param response the refused response
     * @param level    the level the refusal belongs to
     * @return the refusal's three lines
     */
    public static LoadRefusal of(String locale, HttpResponse response, String level) {
        // One reading of a refusal body: the model the printed refusal uses, so a level names the
        // same code and fills the same fix as the verb run as one shell command.
        var refusal = new OperatorRefusedException(level, response);
        var code = refusal.code();
        if (code == null) {
            // A code this client does not know, a missing route, a body that is no refusal: the
            // printed refusal's own three texts, so both forms say the same.
            var lines = RefusalRenderer.linesOf(locale, refusal);
            return new LoadRefusal(clean(lines.get(0).substring(2)), clean(lines.get(1)),
                                clean(lines.get(2).substring(2)), level);
        }
        return new LoadRefusal(
                            clean(ErrorTexts.title(locale, code)),
                            clean(ErrorTexts.cause(locale, code)),
                            clean(ErrorTexts.fix(locale, code, refusal.arguments())),
                            level);
    }

    /**
     * The refusal of a read that failed before the runtime answered: nothing refused anything, the
     * runtime is not there. The texts say so and name the command that starts it; they are never the
     * message of the failure, which is raw, unlocalised and may name what the operator cannot act
     * on, and never the texts of a refusal with an unknown code.
     *
     * @param locale the interface locale
     * @param level  the level the refusal belongs to
     * @return the refusal's three lines
     */
    public static LoadRefusal unreachable(String locale, String level) {
        return new LoadRefusal(
                            clean(MessageCatalogue.format(locale, UNREACHABLE + ".title", Map.of())),
                            clean(MessageCatalogue.format(locale, UNREACHABLE + ".cause", Map.of())),
                            clean(MessageCatalogue.format(locale, UNREACHABLE + ".fix", Map.of())),
                            level);
    }

    /**
     * The refusal of a read whose answer this client cannot read: a local condition with its own
     * texts, never the message of the parser's failure, which is raw and unlocalised
     * ({@code 03-dialogues.adoc#refusals}).
     *
     * @param locale the interface locale
     * @param level  the level the refusal belongs to
     * @return the refusal's three lines
     */
    public static LoadRefusal unreadable(String locale, String level) {
        return new LoadRefusal(
                            clean(MessageCatalogue.format(locale, "operator.refusal.answer.title", Map.of())),
                            clean(MessageCatalogue.format(locale, "operator.refusal.answer.cause", Map.of())),
                            clean(MessageCatalogue.format(locale, "operator.refusal.answer.fix", Map.of())),
                            level);
    }

    /**
     * @return the refusal as one line of the status line: what happened and why
     */
    public String line() {
        return title + " " + cause;
    }

    /**
     * @return the rows the level shows for the refusal
     */
    public List<TuiRow> rows() {
        var id = ROW_ID + "." + level;
        return List.of(
                            TuiRow.leaf(id, "  " + title),
                            TuiRow.leaf(id + ".cause", "  " + cause),
                            TuiRow.leaf(id + ".fix", "  " + fix));
    }

    private static String clean(String text) {
        return OutputSafety.stripControlSequences(text).replace('\n', ' ').trim();
    }
}
