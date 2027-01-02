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

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * What a check of the providers found, in lines: each provider with its result, the time and the result
 * of its last check, and every check with its mark ({@code 08-transcripts-later.adoc#t-providers-verify}).
 */
@UtilityClass
class ProviderChecks {

    /** The state that reports a finished check. */
    static final String STATE = "providers.verified";

    private static final String READY = "ready";
    private static final String CHECKS = "checks";
    private static final String EXPIRES = "expires_in_days";
    private static final String CHECK_PREFIX = "operator.providers.check.";
    /** A token that expires within these days is named in the result. */
    private static final int SOON = 14;

    /**
     * @param locale the interface locale
     * @param facts  the facts of the finished check
     * @param clock  the clock a time is shown against
     * @return the lines; none where the facts name no check
     */
    static List<String> lines(String locale, Map<String, Object> facts, Clock clock) {
        var lines = new ArrayList<String>();
        for (var provider : providers(facts)) {
            var checks = rows(provider, CHECKS);
            if (checks.isEmpty()) {
                continue;
            }
            lines.add("  " + name(provider) + "   " + result(locale, provider));
            var last = JsonTree.object(provider, "verification");
            var at = last == null ? null : StatusCommand.formatMoment(locale, JsonTree.string(last, "at"), clock);
            if (at != null) {
                lines.add("    " + format(locale, "operator.providers.last_check",
                                    Map.of("result", result(locale, last), "time", at)));
            }
            checks.forEach(check -> addCheck(lines, locale, check));
        }
        return lines;
    }

    /**
     * @param locale the interface locale
     * @param facts  the facts of the finished check
     * @param clock  the clock a time is shown against
     * @param style  the style the terminal allows
     * @return the lines as they are printed: a check that passed has its mark painted, and every other line keeps
     *         the mark it has, so that a failure never gets that of a success
     */
    static List<String> printed(String locale, Map<String, Object> facts, Clock clock, Style style) {
        return lines(locale, facts, clock).stream().map(line -> line.stripLeading().startsWith(Glyphs.CHECK)
                            ? OperatorStyle.done(line, style) : line).toList();
    }

    /**
     * @param locale the interface locale
     * @param facts  the facts of the finished check
     * @param style  the style the terminal allows
     * @return the summary with the mark of the result: a success only where every provider is ready
     */
    static String printedSummary(String locale, Map<String, Object> facts, Style style) {
        var summary = summary(locale, facts);
        return anyNotReady(facts) ? OperatorStyle.refused(summary) : OperatorStyle.done(summary, style);
    }

    /**
     * @param locale the interface locale
     * @param facts  the facts of the finished check
     * @return the line that sums the check up, with each token that expires soon
     */
    static String summary(String locale, Map<String, Object> facts) {
        if (providers(facts).isEmpty()) {
            return format(locale, "operator.providers.none_checked", Map.of());
        }
        var results = new ArrayList<String>();
        var expiring = new StringBuilder();
        for (var provider : providers(facts)) {
            results.add(name(provider) + " " + format(locale, ready(provider)
                                ? "onboard.providers.verify.ready" : "onboard.providers.verify.not_ready", Map.of()));
            var days = JsonTree.integer(provider, EXPIRES);
            if (days != null && days <= SOON) {
                expiring.append(' ').append(format(locale, "operator.providers.expires",
                                    Map.of("provider", name(provider), "days", days)));
            }
        }
        return format(locale, "operator.providers.checked", Map.of("results", String.join(", ", results))) + expiring;
    }

    /**
     * @param facts the facts of the finished check
     * @return whether the check says of a provider that it is not ready
     */
    static boolean anyNotReady(Map<String, Object> facts) {
        return providers(facts).stream().anyMatch(provider -> !ready(provider));
    }

    /**
     * @param facts the facts of the finished check
     * @return the cause of the first failed check of a provider that is not ready, or {@code null} where none names one
     */
    static @Nullable String cause(Map<String, Object> facts) {
        return providers(facts).stream().filter(provider -> !ready(provider))
                            .flatMap(provider -> rows(provider, CHECKS).stream()).filter(ProviderChecks::failed)
                            .map(check -> JsonTree.string(check, "cause")).filter(Objects::nonNull)
                            .map(TerminalSanitizer::sanitizeLine).findFirst().orElse(null);
    }

    private static void addCheck(List<String> lines, String locale, Map<String, Object> check) {
        var failed = failed(check);
        var arguments = new HashMap<String, Object>();
        check.forEach((name, value) -> arguments.put(name,
                            value instanceof String text ? TerminalSanitizer.sanitizeLine(text) : value));
        var id = Objects.requireNonNullElse(JsonTree.string(check, "check"), "");
        var cause = failed ? JsonTree.string(check, "cause") : null;
        var text = cause != null ? TerminalSanitizer.sanitizeLine(cause) : words(locale, CHECK_PREFIX + id, arguments);
        if (text.isBlank()) {
            // A check this client has no words for still counts: its id stands, never nothing.
            text = TerminalSanitizer.sanitizeLine(id);
        }
        var days = JsonTree.integer(check, EXPIRES);
        if (days != null && !failed) {
            text += " (" + format(locale, "operator.settings.tokens.expires", Map.of("days", days)) + ")";
        }
        lines.add("    " + (failed ? Glyphs.CROSS : Glyphs.CHECK) + "  " + text);
        var fix = JsonTree.string(check, "fix");
        if (failed && fix != null) {
            lines.add("       " + Glyphs.ARROW_RIGHT + " " + TerminalSanitizer.sanitizeLine(fix));
        }
    }

    private static boolean failed(Map<String, Object> check) {
        return "failed".equals(JsonTree.string(check, "result"));
    }

    private static String words(String locale, String key, Map<String, Object> arguments) {
        return MessageCatalogue.hasKey(locale, key)
                            ? MessageCatalogue.formatIfComplete(locale, key, arguments).orElse("") : "";
    }

    private static String result(String locale, Map<String, Object> row) {
        return ready(row) ? Glyphs.CHECK + " " + format(locale, "onboard.providers.verify.ready", Map.of())
                            : Glyphs.CROSS + " " + format(locale, "onboard.providers.verify.not_ready", Map.of());
    }

    private static boolean ready(Map<String, Object> row) {
        return Boolean.TRUE.equals(row.get(READY));
    }

    private static String name(Map<String, Object> provider) {
        var id = Objects.requireNonNullElse(JsonTree.string(provider, "provider"), "");
        var name = Objects.requireNonNullElse(JsonTree.string(provider, "name"), id);
        var variant = JsonTree.string(provider, "variant");
        return TerminalSanitizer.sanitizeLine(variant == null ? name : name + " (" + variant + ")");
    }

    private static List<Map<String, Object>> providers(Map<String, Object> facts) {
        return rows(facts, "providers");
    }

    private static List<Map<String, Object>> rows(@Nullable Map<String, Object> parent, String field) {
        var rows = new ArrayList<Map<String, Object>>();
        for (var item : Optional.ofNullable(parent == null ? null : JsonTree.asArray(parent.get(field))).orElse(List.of())) {
            var row = JsonTree.asObject(item);
            if (row != null) {
                rows.add(row);
            }
        }
        return rows;
    }

    private static String format(String locale, String key, Map<String, ?> arguments) {
        return MessageCatalogue.format(locale, key, arguments);
    }
}
