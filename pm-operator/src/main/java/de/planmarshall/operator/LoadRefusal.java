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
        var code = codeOf(response);
        if (ApiErrorCode.fromWireOrNull(code) == null) {
            // A code this client does not know, a missing route, a body that is no refusal: the
            // printed refusal's own three texts, so both forms say the same.
            var lines = RefusalRenderer.linesOf(locale, new OperatorRefusedException(level, response));
            return new LoadRefusal(clean(lines.get(0).substring(2)), clean(lines.get(1)),
                                clean(lines.get(2).substring(2)), level);
        }
        return new LoadRefusal(
                            clean(titleOf(locale, code)),
                            clean(causeOf(locale, code)),
                            clean(fixOf(locale, code)),
                            level);
    }

    /**
     * Reads the refusal out of a failed read.
     *
     * @param locale  the interface locale
     * @param reason  the reason the read failed, or {@code null}
     * @param level   the level the refusal belongs to
     * @return the refusal's three lines
     */
    public static LoadRefusal of(String locale, @Nullable String reason, String level) {
        return new LoadRefusal(
                            clean(titleOf(locale, null)),
                            clean(reason != null && !reason.isBlank() ? reason
                                                : causeOf(locale, null)),
                            clean(fixOf(locale, null)),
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

    /**
     * The title of a wire code, the unknown fallback for no code and for one the catalogue does not
     * know. The wire value is resolved to its code here, so the catalogue reads it through the
     * overload that declares the absent code.
     *
     * @param locale the interface locale
     * @param code   the wire value of the refusal's code, or {@code null} for the unknown fallback
     * @return the title, one line
     */
    private static String titleOf(String locale, @Nullable String code) {
        return ErrorTexts.title(locale, ApiErrorCode.fromWireOrNull(code));
    }

    /**
     * @param locale the interface locale
     * @param code   the wire value of the refusal's code, or {@code null} for the unknown fallback
     * @return the cause, one line
     */
    private static String causeOf(String locale, @Nullable String code) {
        return ErrorTexts.cause(locale, ApiErrorCode.fromWireOrNull(code));
    }

    /**
     * @param locale the interface locale
     * @param code   the wire value of the refusal's code, or {@code null} for the unknown fallback
     * @return the fix, one line
     */
    private static String fixOf(String locale, @Nullable String code) {
        return ErrorTexts.fix(locale, ApiErrorCode.fromWireOrNull(code));
    }

    /**
     * @param response the refused response
     * @return the error code the body carries, or {@code null} when it carries none
     */
    private static @Nullable String codeOf(HttpResponse response) {
        try {
            var body = JsonTree.asObject(JsonTree.parse(response.bodyText()));
            return body != null ? JsonTree.string(body, "error") : null;
        } catch (IOException _) {
            return null;
        }
    }

    private static String clean(String text) {
        return OutputSafety.stripControlSequences(text).replace('\n', ' ').trim();
    }
}
