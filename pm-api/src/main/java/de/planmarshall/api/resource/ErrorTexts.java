/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.resource;

import java.util.Map;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;

/**
 * The one set of texts of the local API's error codes: a title that says what happened, a cause that
 * says why, and a fix that names what to do next. The texts live in the catalogue area {@code error}
 * ({@code error.<code>.title}, {@code error.<code>.cause} and {@code error.<code>.fix}).
 * <p>
 * The lookup is renderer-independent, so both clients can say the same thing: the terminal's refusal
 * renderer prints the three lines through it (PLAN-30), and the web app reads the same keys through
 * its display layer (PLAN-09, PLAN-45). A code the lookup does not know — an unknown wire value or
 * no code at all — falls back to the area's {@code error.unknown.*} texts, never to the bare key and
 * never to an empty line.
 */
@UtilityClass
public class ErrorTexts {

    /** The key prefix of the catalogue area that holds the texts. */
    private static final String AREA = "error.";

    /** The part of a key that names the fallback for a code the client does not know. */
    private static final String UNKNOWN = "unknown";

    private static final String TITLE = ".title";
    private static final String CAUSE = ".cause";
    private static final String FIX = ".fix";

    /**
     * Reads the title of a code in the default language.
     *
     * @param code the code, or {@code null} for the unknown fallback
     * @return the title, one line
     */
    public static String title(@Nullable ApiErrorCode code) {
        return title(null, code);
    }

    /**
     * Reads the title of a code.
     *
     * @param locale the language ({@code en} or {@code de}); {@code null} takes the default language
     * @param code   the code, or {@code null} for the unknown fallback
     * @return the title, one line
     */
    public static String title(@Nullable String locale, @Nullable ApiErrorCode code) {
        return text(locale, code, TITLE);
    }

    /**
     * Reads the title of a wire value.
     *
     * @param locale the language ({@code en} or {@code de}); {@code null} takes the default language
     * @param wire   the wire value of the code, or {@code null} for the unknown fallback
     * @return the title, one line; the unknown fallback when no code carries the wire value
     */
    public static String title(String locale, String wire) {
        return text(locale, ApiErrorCode.fromWireOrNull(wire), TITLE);
    }

    /**
     * Reads the cause of a code in the default language.
     *
     * @param code the code, or {@code null} for the unknown fallback
     * @return the cause, why it happened
     */
    public static String cause(@Nullable ApiErrorCode code) {
        return cause(null, code);
    }

    /**
     * Reads the cause of a code.
     *
     * @param locale the language ({@code en} or {@code de}); {@code null} takes the default language
     * @param code   the code, or {@code null} for the unknown fallback
     * @return the cause, why it happened
     */
    public static String cause(@Nullable String locale, @Nullable ApiErrorCode code) {
        return text(locale, code, CAUSE);
    }

    /**
     * Reads the cause of a wire value.
     *
     * @param locale the language ({@code en} or {@code de}); {@code null} takes the default language
     * @param wire   the wire value of the code, or {@code null} for the unknown fallback
     * @return the cause, why it happened; the unknown fallback when no code carries the wire value
     */
    public static String cause(String locale, String wire) {
        return text(locale, ApiErrorCode.fromWireOrNull(wire), CAUSE);
    }

    /**
     * Reads the fix of a code in the default language.
     *
     * @param code the code, or {@code null} for the unknown fallback
     * @return the fix, what to do next
     */
    public static String fix(@Nullable ApiErrorCode code) {
        return fix(null, code);
    }

    /**
     * Reads the fix of a code.
     *
     * @param locale the language ({@code en} or {@code de}); {@code null} takes the default language
     * @param code   the code, or {@code null} for the unknown fallback
     * @return the fix, what to do next
     */
    public static String fix(@Nullable String locale, @Nullable ApiErrorCode code) {
        return text(locale, code, FIX);
    }

    /**
     * Reads the fix of a wire value.
     *
     * @param locale the language ({@code en} or {@code de}); {@code null} takes the default language
     * @param wire   the wire value of the code, or {@code null} for the unknown fallback
     * @return the fix, what to do next; the unknown fallback when no code carries the wire value
     */
    public static String fix(String locale, String wire) {
        return text(locale, ApiErrorCode.fromWireOrNull(wire), FIX);
    }

    /**
     * Reads the fix of a code, with the arguments its text names.
     *
     * @param code      the code, or {@code null} for the unknown fallback
     * @param arguments the named arguments of the text, such as the project id of
     *                  {@code enrolment_tampered}
     * @return the fix, what to do next
     */
    public static String fix(@Nullable ApiErrorCode code, Map<String, ?> arguments) {
        return fix(null, code, arguments);
    }

    /**
     * Reads the fix of a code, with the arguments its text names.
     *
     * @param locale    the language ({@code en} or {@code de}); {@code null} takes the default language
     * @param code      the code, or {@code null} for the unknown fallback
     * @param arguments the named arguments of the text
     * @return the fix, what to do next
     */
    public static String fix(@Nullable String locale, @Nullable ApiErrorCode code, Map<String, ?> arguments) {
        return text(locale, code, FIX, arguments);
    }

    /**
     * Reads the fix of a wire value, with the arguments its text names.
     *
     * @param locale    the language ({@code en} or {@code de}); {@code null} takes the default language
     * @param wire      the wire value of the code, or {@code null} for the unknown fallback
     * @param arguments the named arguments of the text
     * @return the fix, what to do next; the unknown fallback when no code carries the wire value
     */
    public static String fix(String locale, String wire, Map<String, ?> arguments) {
        return text(locale, ApiErrorCode.fromWireOrNull(wire), FIX, arguments);
    }

    private static String text(@Nullable String locale, @Nullable ApiErrorCode code, String part) {
        return text(locale, code, part, Map.of());
    }

    private static String text(@Nullable String locale, @Nullable ApiErrorCode code, String part,
                               Map<String, ?> arguments) {
        String name = code == null ? UNKNOWN : code.wire();
        return MessageCatalogue.format(locale, AREA + name + part, arguments);
    }
}
