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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * Renders refusals: the three-line pattern for a printed run (title line with ✗, cause line, and fix
 * line with →), and the machine-readable error document {@code {"error":"<code>","message":"…"}} for
 * a run whose argv asks for JSON.
 * <p>
 * A refusal that carries a code prints the code's three texts. A refusal that carries no code says
 * what it is: a local condition prints its own text as the title, and both the cause and the fix are
 * the local ones; a 404 on a route the runtime does not know and a body that is no refusal at all
 * each print their own three lines. Only an unknown runtime refusal that carries a message is shown
 * with the runtime's message, behind the catalogue's prefix.
 */
public final class RefusalRenderer {

    private static final String GLYPH_REFUSED = Glyphs.CROSS + " ";
    private static final String GLYPH_FIX = Glyphs.ARROW_RIGHT + " ";
    private static final String PREFIX = OperatorRefusedException.PREFIX_KEY;
    private static final String KEY_ERROR = "error";
    private static final String KEY_MESSAGE = "message";

    /** The shape of a wire code: a lowercase token, never a sentence a legacy body carries. */
    private static final Pattern CODE_SHAPED = Pattern.compile("[a-z0-9][a-z0-9_.-]*");

    private RefusalRenderer() {
    }

    /**
     * @return the catalogue keys the renderer needs in every supported locale: the prefix and the
     *         texts of every kind that carries no code, read from the kind's own definition
     */
    public static List<String> requiredKeys() {
        var keys = new ArrayList<String>();
        keys.add(PREFIX);
        for (var kind : OperatorRefusedException.Kind.values()) {
            keys.addAll(kind.catalogueKeys());
        }
        return List.copyOf(keys);
    }

    /**
     * Formats the three refusal lines for a code.
     *
     * @param locale the locale (e.g. {@code "en"} or {@code "de"})
     * @param code   the API error code, or {@code null} for unknown
     * @return the three lines
     */
    public static List<String> renderLines(@Nullable String locale, @Nullable ApiErrorCode code) {
        return renderLines(locale, code, null, Map.of());
    }

    /**
     * Formats the three refusal lines for a code and optional server message.
     *
     * @param locale        the locale (e.g. {@code "en"} or {@code "de"})
     * @param code          the API error code, or {@code null} for unknown
     * @param serverMessage the server message for unknown refusals
     * @return the three lines
     */
    public static List<String> renderLines(@Nullable String locale, @Nullable ApiErrorCode code,
                        @Nullable String serverMessage) {
        return renderLines(locale, code, serverMessage, Map.of());
    }

    /**
     * Formats the three refusal lines for a code, server message, and fix arguments.
     *
     * @param locale        the locale (e.g. {@code "en"} or {@code "de"})
     * @param code          the API error code, or {@code null} for unknown
     * @param serverMessage the server message for unknown refusals
     * @param arguments     arguments for the fix line
     * @return the three lines
     */
    public static List<String> renderLines(@Nullable String locale, @Nullable ApiErrorCode code,
                        @Nullable String serverMessage, Map<String, ?> arguments) {
        var lines = new ArrayList<String>();
        lines.add(titleLine(locale, code, serverMessage));
        lines.add(causeLine(locale, code));
        var detail = detailLine(locale, code, serverMessage);
        if (detail != null) {
            lines.add(detail);
        }
        lines.add(fixLine(locale, code, arguments));
        return List.copyOf(lines);
    }

    /**
     * Formats the three refusal lines of an exception, which knows whether it carries a code, a
     * local text, a missing route or a body this client cannot read.
     *
     * @param locale    the locale (e.g. {@code "en"} or {@code "de"})
     * @param exception the refusal
     * @return the three lines
     */
    public static List<String> linesOf(@Nullable String locale, OperatorRefusedException exception) {
        var kind = exception.kind();
        if (kind == OperatorRefusedException.Kind.RUNTIME) {
            return renderLines(locale, exception.code(), exception.serverMessage(), exception.arguments());
        }
        if (kind == OperatorRefusedException.Kind.LOCAL) {
            var text = exception.serverMessage() != null ? exception.serverMessage() : "";
            return List.of(GLYPH_REFUSED + text,
                                areaText(locale, kind, OperatorRefusedException.PART_CAUSE),
                                GLYPH_FIX + areaText(locale, kind, OperatorRefusedException.PART_FIX));
        }
        return List.of(
                            GLYPH_REFUSED + areaText(locale, kind, OperatorRefusedException.PART_TITLE),
                            areaText(locale, kind, OperatorRefusedException.PART_CAUSE),
                            GLYPH_FIX + areaText(locale, kind, OperatorRefusedException.PART_FIX));
    }

    /**
     * Builds the title line (line 1), prefixed with {@code ✗ }.
     */
    public static String titleLine(@Nullable String locale, @Nullable ApiErrorCode code,
                        @Nullable String serverMessage) {
        if (code != null) {
            return GLYPH_REFUSED + ErrorTexts.title(locale, code);
        }
        var sanitized = serverMessage != null ? TerminalSanitizer.sanitizeLine(serverMessage).strip() : null;
        if (sanitized != null && !sanitized.isBlank()) {
            return GLYPH_REFUSED + MessageCatalogue.format(locale, OperatorRefusedException.PREFIX_KEY, Map.of())
                                + sanitized;
        }
        return GLYPH_REFUSED + ErrorTexts.title(locale, (ApiErrorCode) null);
    }

    /**
     * The detail the runtime sent with a code this client knows: the catalogue's title and cause are
     * fixed sentences, and only the runtime says which value it refused
     * ({@code 03-dialogues.adoc#refusals}). An unknown code already carries the message in its title.
     *
     * @param locale        the locale
     * @param code          the API error code, or {@code null} for unknown
     * @param serverMessage the message the body carried, or {@code null}
     * @return the line between the cause and the fix, or {@code null} when the body carried none or
     *         only repeated the title
     */
    static @Nullable String detailLine(@Nullable String locale, @Nullable ApiErrorCode code,
                        @Nullable String serverMessage) {
        if (code == null || serverMessage == null) {
            return null;
        }
        var sanitized = TerminalSanitizer.sanitizeLine(serverMessage).strip();
        // A body that only repeats the code or the title says nothing the two lines above do not.
        var repeats = sanitized.equals(code.wire()) || sanitized.equals(ErrorTexts.title(locale, code));
        return sanitized.isBlank() || repeats ? null : sanitized;
    }

    /**
     * Builds the cause line (line 2).
     */
    public static String causeLine(@Nullable String locale, @Nullable ApiErrorCode code) {
        return ErrorTexts.cause(locale, code);
    }

    /**
     * Builds the fix line (line 3), prefixed with {@code → }.
     */
    public static String fixLine(@Nullable String locale, @Nullable ApiErrorCode code, Map<String, ?> arguments) {
        return GLYPH_FIX + ErrorTexts.fix(locale, code, sanitized(arguments));
    }

    /**
     * @param arguments the arguments the fix line substitutes
     * @return the arguments with every text's control sequences removed, so a body value can never
     *         inject a terminal sequence into the fix line
     */
    private static Map<String, ?> sanitized(Map<String, ?> arguments) {
        var clean = new LinkedHashMap<String, Object>();
        arguments.forEach((key, value) -> clean.put(key,
                            value instanceof String text ? TerminalSanitizer.sanitizeLine(text) : value));
        return clean;
    }

    /**
     * Prints a refusal written to the three-text rule from its own catalogue keys
     * {@code <key>.title}, {@code <key>.cause} and {@code <key>.fix}.
     *
     * @param out     the writer of the refusal
     * @param locale  the interface locale
     * @param style   the colour roles and weights the terminal allows
     * @param key     the catalogue key prefix of the three texts
     * @param params  the placeholder arguments of the texts
     */
    public static void renderParts(PrintWriter out, @Nullable String locale, Style style, String key,
                        Map<String, ?> params) {
        out.println(style.paint(Style.Role.DANGER,
                            GLYPH_REFUSED + MessageCatalogue.format(locale, key + OperatorRefusedException.PART_TITLE,
                                                sanitized(params))));
        out.println(MessageCatalogue.format(locale, key + OperatorRefusedException.PART_CAUSE, sanitized(params)));
        out.println(style.paint(Style.Role.RUNNING,
                            GLYPH_FIX + MessageCatalogue.format(locale, key + OperatorRefusedException.PART_FIX,
                                                sanitized(params))));
        out.flush();
    }

    /**
     * Renders the refusal to a writer.
     */
    public static void render(PrintWriter out, @Nullable String locale, @Nullable ApiErrorCode code) {
        render(out, locale, code, null, Map.of());
    }

    /**
     * Renders the refusal with arguments to a writer.
     */
    public static void render(PrintWriter out, @Nullable String locale, @Nullable ApiErrorCode code,
                        @Nullable String serverMessage, Map<String, ?> arguments) {
        render(out, locale, code, serverMessage, arguments, Style.forProcess());
    }

    /**
     * Renders the refusal with arguments to a writer, its title line in the design's danger role.
     *
     * @param out           the writer
     * @param locale        the interface locale, or {@code null}
     * @param code          the refusal's code, or {@code null}
     * @param serverMessage the server's message, or {@code null}
     * @param arguments     the arguments the texts substitute
     * @param style         the colour roles and weights the terminal allows
     */
    public static void render(PrintWriter out, @Nullable String locale, @Nullable ApiErrorCode code,
                        @Nullable String serverMessage, Map<String, ?> arguments, Style style) {
        for (var line : renderLines(locale, code, serverMessage, arguments)) {
            out.println(line.startsWith(GLYPH_REFUSED) ? style.paint(Style.Role.DANGER, line) : line);
        }
        out.flush();
    }

    /**
     * Renders an {@link OperatorRefusedException} to a writer, with the arguments its texts name.
     */
    public static void render(PrintWriter out, @Nullable String locale, OperatorRefusedException exception) {
        render(out, locale, exception, Style.forProcess());
    }

    /**
     * Renders an {@link OperatorRefusedException} to a writer, its title line in the design's
     * danger role.
     *
     * @param out       the writer
     * @param locale    the interface locale, or {@code null}
     * @param exception the refusal
     * @param style     the colour roles and weights the terminal allows
     */
    public static void render(PrintWriter out, @Nullable String locale, OperatorRefusedException exception,
                        Style style) {
        for (var line : linesOf(locale, exception)) {
            out.println(line.startsWith(GLYPH_REFUSED) ? style.paint(Style.Role.DANGER, line) : line);
        }
        out.flush();
    }

    /**
     * Renders a refusal as the machine-readable error document on the error stream,
     * {@code {"error":"<code>","message":"<one line>"}}, for a run whose argv asks for JSON
     * ({@code doc/design/terminal-client/01-commands.adoc}, machine-readable output). A refusal that
     * carries a wire code names it; a local, route-missing or unreadable refusal names its kind.
     *
     * @param out       the error stream
     * @param locale    the operator's locale
     * @param exception the refusal
     */
    public static void renderJson(PrintWriter out, @Nullable String locale, OperatorRefusedException exception) {
        var document = new LinkedHashMap<String, Object>();
        document.put(KEY_ERROR, errorCode(exception));
        document.put(KEY_MESSAGE, exception.message(locale));
        out.println(JsonTree.write(document));
        out.flush();
    }

    /**
     * @param exception the refusal
     * @return the code the machine-readable error document names: the runtime's wire code when the
     *         refusal resolves one (a known code in any spelling), the body's own code-shaped token
     *         for a code this client does not know, otherwise the kind's own name
     *         ({@code route_missing}, {@code unreadable}, or {@code refused} for a local condition
     *         and for a legacy body that put a sentence where a code belongs)
     */
    static String errorCode(OperatorRefusedException exception) {
        if (exception.code() != null) {
            return exception.code().wire();
        }
        var rawCode = exception.rawCode();
        if (rawCode != null && CODE_SHAPED.matcher(rawCode).matches()) {
            return rawCode;
        }
        return switch (exception.kind()) {
            case ROUTE_MISSING -> "route_missing";
            case UNREADABLE -> "unreadable";
            default -> "refused";
        };
    }

    /**
     * Renders the error document of a failed request that is no refusal of this client: the code is
     * {@code internal_fault}, the same wire word the API uses for a fault of the runtime.
     *
     * @param out     the error stream
     * @param message the failure's text, one line
     */
    public static void renderJsonFault(PrintWriter out, String message) {
        var document = new LinkedHashMap<String, Object>();
        document.put(KEY_ERROR, "internal_fault");
        document.put(KEY_MESSAGE, message);
        out.println(JsonTree.write(document));
        out.flush();
    }

    /**
     * Renders the error document of a refused operator act: the code is {@code operator_checks},
     * the gate that refused it.
     *
     * @param out     the error stream
     * @param message the refusal's text, one line
     */
    public static void renderJsonOperatorChecks(PrintWriter out, String message) {
        var document = new LinkedHashMap<String, Object>();
        document.put(KEY_ERROR, "operator_checks");
        document.put(KEY_MESSAGE, message);
        out.println(JsonTree.write(document));
        out.flush();
    }

    private static String areaText(@Nullable String locale, OperatorRefusedException.Kind kind, String part) {
        var area = kind.area();
        return area != null ? MessageCatalogue.format(locale, area + part, Map.of()) : "";
    }
}
