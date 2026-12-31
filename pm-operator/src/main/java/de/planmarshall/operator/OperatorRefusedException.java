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
import java.io.Serial;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.operator.tui.Glyphs;

/**
 * The runtime answered an operator request with an unexpected status, or a local operator check
 * was refused.
 * <p>
 * A refusal is one of four kinds, and the renderer says what each is: a refusal that carries an API
 * code, a refusal of this client or of the runtime's answer that carries no code at all (a local
 * condition), a 404 that names no code on a route the runtime does not know, and a body that is no
 * refusal this client can read at all. The kind decides the three lines; a runtime's message is a
 * detail of the first two, never the whole screen.
 * <p>
 * The exception keeps its kind, code and server message and formats its text only when asked, in the
 * locale it is asked for: a refusal shown on a screen always goes through {@link #message(String)} or
 * {@link #screenText(IOException, String)} with the operator's locale, while {@link #getMessage()}
 * stays the default-locale text for diagnostics only.
 */
public class OperatorRefusedException extends IOException {

    /** The longest body text a refusal carries; a longer body is no refusal of this API. */
    static final int MAX_MESSAGE_LENGTH = 200;

    /** The catalogue key of the prefix of an unknown refusal whose message the body carries. */
    static final String PREFIX_KEY = "operator.refusal.prefix";

    private static final String KEY_MESSAGE = "message";
    private static final String KEY_ERROR = "error";
    private static final String KEY_CODE = "code";
    private static final String KEY_REASON = "reason";

    /** The catalogue part suffixes of a refusal's three lines. */
    static final String PART_TITLE = ".title";
    static final String PART_CAUSE = ".cause";
    static final String PART_FIX = ".fix";

    private static final Set<String> NON_ARGUMENTS = Set.of(KEY_ERROR, KEY_MESSAGE, KEY_CODE, KEY_REASON);

    /** What kind of refusal the exception carries. */
    enum Kind {
        /** A refusal of the API, with a code this client knows or a message beside an unknown one. */
        RUNTIME(null, List.of()),
        /** A condition found on this machine, or in the runtime's own answer, carrying no code. */
        LOCAL("local", List.of()),
        /** A refusal of the operator checks, which keeps the gate's sentence and its exit code. */
        OPERATOR_CHECKS("local", List.of()),
        /** A 404 that names no code on a route the runtime does not know. */
        ROUTE_MISSING("route_missing", List.of(PART_TITLE, PART_CAUSE, PART_FIX)),
        /** A body that is no refusal this client can read: a page or a trace of another service. */
        UNREADABLE("unreadable", List.of(PART_TITLE, PART_CAUSE, PART_FIX));

        /** The catalogue area every kind's texts live in. */
        static final String AREA_PREFIX = "operator.refusal.";

        private final @Nullable String name;
        private final List<String> parts;

        Kind(@Nullable String name, List<String> parts) {
            this.name = name;
            this.parts = parts;
        }

        /**
         * @return the catalogue area the kind's texts live in, or {@code null} for a code-bearing
         *         refusal, whose area is the code's own
         */
        @Nullable
        String area() {
            return name != null ? AREA_PREFIX + name : null;
        }

        /**
         * @return the keys of this kind's texts: the one definition the renderer reads and the
         *         catalogue test enumerates
         */
        List<String> catalogueKeys() {
            var area = area();
            if (area == null) {
                return List.of();
            }
            var keys = new ArrayList<String>();
            for (var part : parts) {
                keys.add(area + part);
            }
            return List.copyOf(keys);
        }
    }

    @Serial
    private static final long serialVersionUID = 1L;

    private final @Nullable String verb;
    private final int status;
    private final @Nullable ApiErrorCode code;
    private final @Nullable String rawCode;
    private final @Nullable String serverMessage;
    private final @Nullable String reason;
    private final Kind kind;
    private final transient Map<String, String> arguments;
    private final @Nullable String subjectKey;
    private final transient Map<String, String> subjectParams;
    private final int exitCode;

    /**
     * @param verb     the verb
     * @param response the response
     */
    public OperatorRefusedException(String verb, HttpResponse response) {
        this(verb, response, parseRefusal(response));
    }

    private OperatorRefusedException(String verb, HttpResponse response, ParsedRefusal parsed) {
        this.verb = verb;
        this.status = response.status();
        this.code = parsed.code();
        this.rawCode = parsed.rawCode();
        this.serverMessage = parsed.serverMessage();
        this.reason = parsed.reason();
        this.kind = parsed.kind();
        this.arguments = parsed.arguments();
        this.subjectKey = null;
        this.subjectParams = Map.of();
        this.exitCode = PmOperator.EXIT_FAILURE;
    }

    private OperatorRefusedException(OperatorRefusedException refusal, String subjectKey,
                        Map<String, String> subjectParams) {
        this.verb = refusal.verb;
        this.status = refusal.status;
        this.code = refusal.code;
        this.rawCode = refusal.rawCode;
        this.serverMessage = refusal.serverMessage;
        this.reason = refusal.reason;
        this.kind = refusal.kind;
        this.arguments = refusal.arguments();
        this.subjectKey = subjectKey;
        this.subjectParams = subjectParams;
        this.exitCode = refusal.exitCode;
    }

    /**
     * @param message the refusal text, as the operator gate renders it, already in the operator's
     *                locale
     */
    public OperatorRefusedException(String message) {
        this(message, Kind.LOCAL, PmOperator.EXIT_FAILURE);
    }

    /**
     * A refusal of the operator checks, for a caller whose contract is an {@link IOException}: it
     * keeps the gate's sentence, its exit code and its name in a machine-readable document
     * ({@code 04-console.adoc}, the operator checks).
     *
     * @param refusal the gate's refusal
     */
    public OperatorRefusedException(OperatorSecurityException refusal) {
        this(Objects.toString(refusal.getMessage(), ""), Kind.OPERATOR_CHECKS, refusal.exitCode());
    }

    private OperatorRefusedException(String message, Kind kind, int exitCode) {
        this.verb = null;
        this.status = 0;
        this.code = null;
        this.rawCode = null;
        this.serverMessage = TerminalSanitizer.sanitizeLine(message).strip();
        this.reason = null;
        this.kind = kind;
        this.arguments = Map.of();
        this.subjectKey = null;
        this.subjectParams = Map.of();
        this.exitCode = exitCode;
    }

    /**
     * @param code the error code
     */
    public OperatorRefusedException(ApiErrorCode code) {
        this(null, code, null);
    }

    /**
     * @param verb the verb
     * @param code the error code
     */
    public OperatorRefusedException(@Nullable String verb, ApiErrorCode code) {
        this(verb, code, null);
    }

    /**
     * @param verb          the verb
     * @param code          the error code
     * @param serverMessage the message
     */
    public OperatorRefusedException(@Nullable String verb, ApiErrorCode code, @Nullable String serverMessage) {
        this.verb = verb;
        this.status = code.status();
        this.code = code;
        this.rawCode = code.wire();
        this.serverMessage = serverMessage != null ? TerminalSanitizer.sanitizeLine(serverMessage).strip() : null;
        this.reason = null;
        this.kind = Kind.RUNTIME;
        this.arguments = Map.of();
        this.subjectKey = null;
        this.subjectParams = Map.of();
        this.exitCode = PmOperator.EXIT_FAILURE;
    }

    /**
     * Names what the request was about, so that a refusal which says "there is no such thing" names
     * the thing, its kind and the command that lists its kind
     * ({@code 03-dialogues.adoc#refusals}). Every other refusal keeps the texts of its own code.
     *
     * @param key    the catalogue key prefix of the subject's three texts ({@code .title},
     *               {@code .cause}, {@code .fix})
     * @param params the placeholder values of the three texts
     * @return this refusal when it is no "not found" of the API, otherwise the same refusal with its
     *         subject
     */
    public OperatorRefusedException about(String key, Map<String, String> params) {
        if (code != ApiErrorCode.SCOPE_NOT_FOUND && code != ApiErrorCode.TARGET_NOT_FOUND) {
            return this;
        }
        var clean = new LinkedHashMap<String, String>();
        params.forEach((name, value) -> clean.put(name, TerminalSanitizer.sanitizeLine(value).strip()));
        return new OperatorRefusedException(this, key, Map.copyOf(clean));
    }

    /**
     * @return the catalogue key prefix of the subject's three texts, or {@code null} when the
     *         refusal names no subject
     */
    @Nullable
    String subjectKey() {
        return subjectKey;
    }

    /**
     * @return the placeholder values of the subject's texts, never {@code null}
     */
    Map<String, String> subjectParams() {
        return subjectParams != null ? subjectParams : Map.of();
    }

    /**
     * Formats the refusal's one-line text in a locale: the title of its code, the title of a missing
     * route or of an unreadable body, the runtime's message behind the catalogue's prefix, or a local
     * refusal's own text.
     *
     * @param locale the operator's locale (e.g. {@code "en"} or {@code "de"}); {@code null} takes the
     *               default locale
     * @return the text a screen shows for this refusal, one line
     */
    public String message(@Nullable String locale) {
        if (kind == Kind.LOCAL || kind == Kind.OPERATOR_CHECKS) {
            return serverMessage != null ? serverMessage : "";
        }
        if (subjectKey != null) {
            return MessageCatalogue.format(locale, subjectKey + PART_TITLE, subjectParams());
        }
        if (code != null) {
            return ErrorTexts.title(locale, code);
        }
        var area = kind.area();
        if (area != null) {
            return MessageCatalogue.format(locale, area + PART_TITLE, Map.of());
        }
        if (serverMessage != null && !serverMessage.isBlank()) {
            return MessageCatalogue.format(locale, PREFIX_KEY, Map.of()) + serverMessage;
        }
        return ErrorTexts.title(locale, (ApiErrorCode) null);
    }

    /**
     * The default-locale text of the refusal, for diagnostics only; a screen shows
     * {@link #message(String)} in the operator's locale instead.
     *
     * @return the refusal's text in the default locale
     */
    @Override
    public String getMessage() {
        return message(null);
    }

    /**
     * The text a screen shows for a failed request: the localised text of a refusal, or the message
     * of any other I/O failure.
     *
     * @param failure the failure the request ended with
     * @param locale  the operator's locale; {@code null} takes the default locale
     * @return the text to show, never {@code null}
     */
    public static String screenText(IOException failure, @Nullable String locale) {
        if (failure instanceof OperatorRefusedException refusal) {
            return refusal.message(locale);
        }
        var text = failure.getMessage();
        return text != null ? text : "";
    }

    private record ParsedRefusal(@Nullable ApiErrorCode code, @Nullable String rawCode,
    @Nullable String serverMessage, @Nullable String reason, Map<String, String> arguments, Kind kind) {
    }

    private record ExtractedFields(@Nullable String code, @Nullable String message, @Nullable String reason,
    Map<String, String> arguments, boolean parsedObject) {
    }

    /** How a body that is no JSON object reads, which decides whether it may be the message. */
    private enum BodyShape {
        /** No text at all. */
        BLANK,
        /** A page of a service between the client and the runtime: never the message. */
        MARKUP,
        /** A stack trace or a diagnostic dump: never the message. */
        TRACE,
        /** A plain sentence: the message, capped. */
        TEXT
    }

    private static ParsedRefusal parseRefusal(HttpResponse response) {
        var body = response.bodyText();
        var extracted = extractFromJson(body);
        var parsedCode = extracted.code();
        var parsedMessage = extracted.message();
        var shape = shapeOf(body);

        if (!extracted.parsedObject() && (shape == BodyShape.MARKUP || shape == BodyShape.TRACE)) {
            // The markup test only guards a body this client could not parse: a JSON refusal whose
            // message happens to contain a tag is still a refusal.
            return unreadable();
        }
        if (parsedMessage != null && containsStackTrace(parsedMessage)) {
            return withoutTraceMessage(parsedCode, extracted.arguments());
        }
        if (parsedCode == null && response.status() == 404 && !extracted.parsedObject()) {
            // A route the runtime does not own answers with no name at all; it is never "this entry
            // does not exist".
            return new ParsedRefusal(null, null, null, null, Map.of(), Kind.ROUTE_MISSING);
        }
        var message = parsedMessage != null ? parsedMessage : bodyAsMessage(body, extracted, shape);
        // Every text the body carries is capped like a plain body, a parsed message and each
        // argument alike.
        var cappedMessage = message != null ? cap(message) : null;
        var rawReason = extracted.reason();
        var cappedReason = rawReason != null ? cap(rawReason) : null;
        return new ParsedRefusal(knownCode(parsedCode), parsedCode, cappedMessage, cappedReason,
                            extracted.arguments(), Kind.RUNTIME);
    }

    /** @return the refusal of a body this client cannot read */
    private static ParsedRefusal unreadable() {
        return new ParsedRefusal(null, null, null, null, Map.of(), Kind.UNREADABLE);
    }

    /**
     * A trace is recognised by its frames wherever it sits: wrapped in a JSON message it is still no
     * text for the operator. A code this client knows keeps its own texts; without one the body is no
     * refusal this client can read.
     *
     * @param parsedCode the code the body named, or {@code null}
     * @param arguments  the arguments the body named
     * @return the refusal without the message that held the trace
     */
    private static ParsedRefusal withoutTraceMessage(@Nullable String parsedCode, Map<String, String> arguments) {
        var knownCode = knownCode(parsedCode);
        if (knownCode == null) {
            return unreadable();
        }
        return new ParsedRefusal(knownCode, parsedCode, null, null, arguments, Kind.RUNTIME);
    }

    /**
     * @param parsedCode the code the body named, or {@code null}
     * @return the code when this client knows it, otherwise {@code null}
     */
    private static @Nullable ApiErrorCode knownCode(@Nullable String parsedCode) {
        return parsedCode != null ? ApiErrorCode.fromWireOrNull(parsedCode) : null;
    }

    /**
     * A body that is no JSON object is never the message in full: a plain sentence is capped, and a
     * JSON object that names no message carries only its code. A code this client knows keeps its
     * own texts and takes no message from the body.
     *
     * @param body      the body the runtime answered with
     * @param extracted the fields read from the body
     * @param shape     the body's shape
     * @return the message the body stands for, or {@code null} for none
     */
    private static @Nullable String bodyAsMessage(@Nullable String body, ExtractedFields extracted,
                        BodyShape shape) {
        if (knownCode(extracted.code()) != null) {
            return null;
        }
        if (shape == BodyShape.BLANK) {
            return "";
        }
        if (body != null && !extracted.parsedObject() && !body.trim().startsWith("{")) {
            return body;
        }
        return null;
    }

    /**
     * @param body the body the runtime answered with
     * @return the body's shape, which decides whether it may be the message at all
     */
    private static BodyShape shapeOf(@Nullable String body) {
        if (body == null || body.isBlank()) {
            return BodyShape.BLANK;
        }
        var trimmed = body.strip();
        if (trimmed.startsWith("<") || trimmed.contains("</")) {
            return BodyShape.MARKUP;
        }
        if (containsStackTrace(body)) {
            return BodyShape.TRACE;
        }
        return BodyShape.TEXT;
    }

    /**
     * Recognises a stack trace by its frames, never by a word: a line that holds a tab followed by
     * {@code at }, or a line that starts with four spaces followed by {@code at }. A plain sentence
     * such as "Error: select a configured provider." carries no frame and stays a sentence.
     *
     * <p>Each line is read without its terminal sequences, keeping its line boundary and its
     * indentation: a frame wrapped in a colour sequence is still a frame, and the cap that later
     * strips the sequences would otherwise keep its text.
     *
     * @param text the text to read
     * @return whether the text carries a stack frame
     */
    private static boolean containsStackTrace(String text) {
        for (var rawLine : text.split("\\R")) {
            var line = TerminalSanitizer.sanitize(rawLine);
            if (line.contains("\tat ") || line.startsWith("    at ")) {
                return true;
            }
        }
        return false;
    }

    private static String cap(String body) {
        var stripped = TerminalSanitizer.sanitizeLine(body).strip();
        if (stripped.length() <= MAX_MESSAGE_LENGTH) {
            return stripped;
        }
        return stripped.substring(0, MAX_MESSAGE_LENGTH).strip() + Glyphs.ELLIPSIS;
    }

    private static ExtractedFields extractFromJson(@Nullable String body) {
        if (body == null || body.isBlank() || !body.trim().startsWith("{")) {
            return new ExtractedFields(null, null, null, Map.of(), false);
        }
        try {
            var parsed = JsonTree.parse(body);
            if (parsed instanceof Map<?, ?> map) {
                return extractFromMap(map);
            }
        } catch (IOException _) {
            // Not valid JSON
        }
        return new ExtractedFields(null, null, null, Map.of(), false);
    }

    private static ExtractedFields extractFromMap(Map<?, ?> map) {
        var errorObj = map.get(KEY_ERROR);
        String parsedCode = null;
        if (errorObj instanceof Map<?, ?> errMap && errMap.get(KEY_CODE) instanceof String nestedCode) {
            parsedCode = nestedCode;
        } else if (errorObj instanceof String errStr) {
            parsedCode = errStr;
        }
        if (parsedCode == null && map.get(KEY_CODE) instanceof String flatCode) {
            parsedCode = flatCode;
        }
        // A message the body names is what the operator reads; a code never is.
        String parsedMessage = null;
        if (errorObj instanceof Map<?, ?> errMap && errMap.get(KEY_MESSAGE) instanceof String nestedMessage) {
            parsedMessage = nestedMessage;
        }
        if (parsedMessage == null && map.get(KEY_MESSAGE) instanceof String flatMessage) {
            parsedMessage = flatMessage;
        }
        if (parsedMessage == null && errorObj instanceof String errStr) {
            // The legacy form's string is its own text, which may be readable.
            parsedMessage = errStr;
        }
        var parsedReason = map.get(KEY_REASON) instanceof String reasonStr ? reasonStr : null;
        return new ExtractedFields(parsedCode, parsedMessage, parsedReason, argumentsOf(map), true);
    }

    /**
     * Collects the body's own scalar values as the arguments of its texts: the fix line of
     * {@code enrolment_tampered} names the project id the body carries, so the renderer needs it.
     *
     * @param map the body
     * @return the arguments, never {@code null}
     */
    private static Map<String, String> argumentsOf(Map<?, ?> map) {
        var arguments = new LinkedHashMap<String, String>();
        for (var entry : map.entrySet()) {
            if (!(entry.getKey() instanceof String key) || NON_ARGUMENTS.contains(key)) {
                continue;
            }
            var value = entry.getValue();
            if (value instanceof JsonNumber(String text)) {
                arguments.put(key, cap(text));
            } else if (value instanceof String || value instanceof Number || value instanceof Boolean) {
                arguments.put(key, cap(String.valueOf(value)));
            }
        }
        return Map.copyOf(arguments);
    }

    /**
     * @return the resolved error code, or {@code null}
     */
    public @Nullable ApiErrorCode code() {
        return code;
    }

    /**
     * @return the raw error code string, or {@code null}
     */
    public @Nullable String rawCode() {
        return rawCode;
    }

    /**
     * @return the sanitized server message, or {@code null}
     */
    public @Nullable String serverMessage() {
        return serverMessage;
    }

    /**
     * @return the sanitized reason carried by the refusal body, or {@code null}
     */
    public @Nullable String reason() {
        return reason;
    }

    /**
     * @return the HTTP status, or 0 for local refusals
     */
    public int status() {
        return status;
    }

    /**
     * @return the verb that was attempted, or {@code null}
     */
    public @Nullable String verb() {
        return verb;
    }

    /**
     * @return the process exit code of the refusal: the gate's for a refusal of the operator checks,
     *         the code of a refusal for every other
     */
    public int exitCode() {
        return exitCode;
    }

    /**
     * @return the kind of refusal, which decides the three lines the renderer prints
     */
    Kind kind() {
        return kind;
    }

    /**
     * @return the arguments the texts of the refusal name, never {@code null}
     */
    public Map<String, String> arguments() {
        return arguments != null ? arguments : Map.of();
    }
}
