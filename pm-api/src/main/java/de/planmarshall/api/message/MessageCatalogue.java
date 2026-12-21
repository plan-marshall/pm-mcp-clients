/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.message;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;

/**
 * Unified internationalisation message catalogue for operator clients (CLI and web app).
 * <p>
 * Loads and caches {@code classpath:/messages/<area>.<locale>.properties} resource files in UTF-8.
 */
public final class MessageCatalogue {

    /**
     * Supported locales, with {@code en} as the complete base.
     */
    public static final Set<String> SUPPORTED_LOCALES = Set.of("en", "de");

    /**
     * Supported functional areas dividing the message catalogue.
     */
    public static final List<String> SUPPORTED_AREAS = List.of(
            "common",
            "pairing",
            "entry",
            "onboarding",
            "settings",
            "designer",
            "workspace",
            "devices",
            "overview",
            "reports",
            "decisions",
            "system",
            "projects",
            "plan_view",
            "epic_view",
            "control",
            "start",
            "lesson_source",
            "git_sources",
            "decomposition",
            "intent",
            "operator",
            "enrolment",
            "error",
            "shortcuts"
    );

    private static final String DEFAULT_LOCALE = "en";
    private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<>();

    private MessageCatalogue() {
        // Utility class
    }

    /**
     * Returns a {@link java.util.ResourceBundle} for the given locale backed by this MessageCatalogue.
     *
     * @param locale the requested locale
     * @return ResourceBundle containing messages for all areas
     */
    public static ResourceBundle resourceBundle(String locale) {
        String effectiveLocale = normalizeLocale(locale);
        Map<String, String> messages = getMessages(effectiveLocale, "all");
        return new ResourceBundle() {
            @Override
            protected Object handleGetObject(String key) {
                return messages.get(key);
            }

            @Override
            public Enumeration<String> getKeys() {
                return Collections.enumeration(messages.keySet());
            }
        };
    }

    /**
     * Normalizes the given locale to a supported locale (defaults to "en").
     *
     * @param locale the locale to check
     * @return supported locale string
     */
    public static String normalizeLocale(@Nullable String locale) {
        if (locale == null || locale.isBlank()) {
            return DEFAULT_LOCALE;
        }
        String clean = locale.trim().toLowerCase();
        if (SUPPORTED_LOCALES.contains(clean)) {
            return clean;
        }
        int dash = clean.indexOf('-');
        if (dash > 0) {
            String lang = clean.substring(0, dash);
            if (SUPPORTED_LOCALES.contains(lang)) {
                return lang;
            }
        }
        int underscore = clean.indexOf('_');
        if (underscore > 0) {
            String lang = clean.substring(0, underscore);
            if (SUPPORTED_LOCALES.contains(lang)) {
                return lang;
            }
        }
        return DEFAULT_LOCALE;
    }

    /**
     * Returns all message key-value pairs for a given locale and area.
     * <p>
     * If {@code area} is {@code "all"} or {@code null}, merges all supported areas.
     *
     * @param locale the requested locale ("en", "de")
     * @param area   the requested area, or "all"
     * @return unmodifiable map of message keys to translated text
     */
    public static Map<String, String> getMessages(@Nullable String locale, @Nullable String area) {
        String effectiveLocale = normalizeLocale(locale);
        String effectiveArea = area == null || area.isBlank() || "all".equalsIgnoreCase(area) ? "all" : area.toLowerCase();
        if (!"all".equals(effectiveArea) && !SUPPORTED_AREAS.contains(effectiveArea)) {
            return Map.of();
        }

        return CACHE.computeIfAbsent(effectiveArea + "." + effectiveLocale, _ -> {
            if ("all".equals(effectiveArea)) {
                var merged = new LinkedHashMap<String, String>();
                for (String a : SUPPORTED_AREAS) {
                    merged.putAll(loadAreaMessages(effectiveLocale, a));
                }
                return Collections.unmodifiableMap(merged);
            }
            return Collections.unmodifiableMap(loadAreaMessages(effectiveLocale, effectiveArea));
        });
    }

    /**
     * Returns a metadata map describing available locales and areas.
     *
     * @return map with "locales" and "areas" lists
     */
    public static Map<String, Object> getAvailableLocalesAndAreas() {
        return Map.of(
                "locales", SUPPORTED_LOCALES.stream().sorted().toList(),
                "areas", SUPPORTED_AREAS
        );
    }

    /**
     * Checks if a message key exists in the default locale.
     *
     * @param key the message key
     * @return {@code true} if present
     */
    public static boolean hasKey(String key) {
        return hasKey(DEFAULT_LOCALE, key);
    }

    /**
     * Checks if a message key exists in the specified locale.
     *
     * @param locale the locale
     * @param key    the message key
     * @return {@code true} if present
     */
    public static boolean hasKey(@Nullable String locale, @Nullable String key) {
        if (key == null) return false;
        String effectiveLocale = normalizeLocale(locale);
        return getMessages(effectiveLocale, "all").containsKey(key);
    }

    /**
     * Retrieves a message template in the default locale without parameter substitution.
     *
     * @param key the message key
     * @return the message string
     */
    public static String get(String key) {
        return template(DEFAULT_LOCALE, key);
    }

    /**
     * Retrieves a message template in the specified locale without parameter substitution: the text
     * as the pack holds it, a selector or a plural unevaluated.
     *
     * @param locale the requested locale
     * @param key    the message key
     * @return the message template
     */
    public static String get(String locale, String key) {
        return template(normalizeLocale(locale), key);
    }

    /**
     * @param effectiveLocale the normalized locale
     * @param key             the message key
     * @return the pack's own text, the default locale's, or the key when neither holds it
     */
    private static String template(String effectiveLocale, String key) {
        var text = getMessages(effectiveLocale, "all").get(key);
        return text != null ? text : getMessages(DEFAULT_LOCALE, "all").getOrDefault(key, key);
    }

    /**
     * Formats a message template in the default locale.
     *
     * @param key    the message key
     * @param params parameter map
     * @return formatted message
     */
    public static String format(String key, @Nullable Map<String, ?> params) {
        return format(DEFAULT_LOCALE, key, params);
    }

    /**
     * Formats a message template by substituting named parameters in {@code {param}} format.
     *
     * @param locale the locale
     * @param key    the message key
     * @param params parameter map (optional)
     * @return formatted message or the key if not found
     */
    public static String format(@Nullable String locale, String key, @Nullable Map<String, ?> params) {
        String effectiveLocale = normalizeLocale(locale);
        Map<String, String> all = getMessages(effectiveLocale, "all");
        String template = all.get(key);
        if (template == null) {
            // Fall back to default locale
            template = getMessages(DEFAULT_LOCALE, "all").getOrDefault(key, key);
        }
        if (template.indexOf('{') < 0) {
            return template;
        }

        return evaluateTemplate(template, params != null ? params : Map.of());
    }

    /**
     * Formats a message template only when the template and every value its selected branches
     * need are present. A missing plain argument, plural count or select selector makes the result
     * empty, so a caller can fall back to its own wire text instead of showing a default such as
     * {@code 0} for a count that was never supplied. Parameters of branches the selector did not
     * choose are not needed.
     *
     * @param locale the locale
     * @param key    the message key
     * @param params parameter map (optional)
     * @return the rendered message, or empty when the key is unknown or an input is missing
     */
    public static Optional<String> formatIfComplete(@Nullable String locale, String key,
                                                    @Nullable Map<String, ?> params) {
        String effectiveLocale = normalizeLocale(locale);
        String template = getMessages(effectiveLocale, "all").get(key);
        if (template == null) {
            template = getMessages(DEFAULT_LOCALE, "all").get(key);
        }
        if (template == null) {
            return Optional.empty();
        }
        if (template.indexOf('{') < 0) {
            return Optional.of(template);
        }
        var incomplete = new boolean[1];
        var rendered = evaluateTemplate(template, params != null ? params : Map.of(), incomplete);
        return incomplete[0] ? Optional.empty() : Optional.of(rendered);
    }

    private static String evaluateTemplate(String template, Map<String, ?> params) {
        return evaluateTemplate(template, params, new boolean[1]);
    }

    private static String evaluateTemplate(String template, Map<String, ?> params, boolean[] incomplete) {
        var sb = new StringBuilder();
        int i = 0;
        int len = template.length();
        while (i < len) {
            i = appendNextPart(template, i, params, sb, incomplete);
        }
        return sb.toString();
    }

    /**
     * Appends the literal text from {@code start} and the placeholder that follows it.
     *
     * @return the index after the appended part, the template's length when nothing follows
     */
    private static int appendNextPart(String template, int start, Map<String, ?> params,
                                      StringBuilder sb, boolean[] incomplete) {
        int openIdx = template.indexOf('{', start);
        if (openIdx < 0) {
            sb.append(template.substring(start));
            return template.length();
        }
        sb.append(template, start, openIdx);
        int closeIdx = findMatchingBrace(template, openIdx);
        if (closeIdx < 0) {
            incomplete[0] = true;
            sb.append(template.substring(openIdx));
            return template.length();
        }
        sb.append(evaluateExpression(template.substring(openIdx + 1, closeIdx).trim(), params, incomplete));
        return closeIdx + 1;
    }

    /** Evaluates one placeholder expression: {@code name}, {@code name, type} or {@code name, type, body}. */
    private static String evaluateExpression(String expr, Map<String, ?> params, boolean[] incomplete) {
        int firstComma = expr.indexOf(',');
        if (firstComma < 0) {
            return valueOrPlaceholder(params.get(expr), expr, incomplete);
        }
        String varName = expr.substring(0, firstComma).trim();
        int secondComma = expr.indexOf(',', firstComma + 1);
        if (secondComma < 0) {
            return valueOrPlaceholder(params.get(varName), expr, incomplete);
        }
        String type = expr.substring(firstComma + 1, secondComma).trim().toLowerCase();
        String body = expr.substring(secondComma + 1).trim();
        Object rawVal = params.get(varName);
        if ("select".equals(type)) {
            if (rawVal == null) {
                incomplete[0] = true;
            }
            String selector = rawVal != null ? rawVal.toString() : "";
            return evaluateTemplate(evaluateSelect(body, selector), params, incomplete);
        }
        if ("plural".equals(type)) {
            if (rawVal == null) {
                incomplete[0] = true;
            }
            long count = parseCount(rawVal);
            String selected = evaluatePlural(body, count).replace("#", String.valueOf(count));
            return evaluateTemplate(selected, params, incomplete);
        }
        return valueOrPlaceholder(rawVal, expr, incomplete);
    }

    private static String valueOrPlaceholder(@Nullable Object val, String expr, boolean[] incomplete) {
        if (val == null) {
            incomplete[0] = true;
            return "{" + expr + "}";
        }
        return String.valueOf(val);
    }

    private static int findMatchingBrace(String text, int start) {
        int depth = 0;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static String evaluateSelect(String body, String selector) {
        Map<String, String> cases = parseIcuCases(body);
        if (cases.containsKey(selector)) {
            return cases.get(selector);
        }
        return cases.getOrDefault("other", "");
    }

    private static String evaluatePlural(String body, long count) {
        Map<String, String> cases = parseIcuCases(body);
        String exactKey = "=" + count;
        if (cases.containsKey(exactKey)) {
            return cases.get(exactKey);
        }
        if (count == 1 && cases.containsKey("one")) {
            return cases.get("one");
        }
        return cases.getOrDefault("other", "");
    }

    private static Map<String, String> parseIcuCases(String body) {
        var result = new LinkedHashMap<String, String>();
        int i = 0;
        int len = body.length();
        while (i < len) {
            while (i < len && Character.isWhitespace(body.charAt(i))) {
                i++;
            }
            // past the end, indexOf finds no brace either, so no separate end check is needed
            int braceOpen = body.indexOf('{', i);
            if (braceOpen < 0) {
                break;
            }
            String caseName = body.substring(i, braceOpen).trim();
            // the body sits inside an expression whose braces evaluateTemplate already matched, so
            // every case brace opened here is closed
            int braceClose = findMatchingBrace(body, braceOpen);
            String caseBody = body.substring(braceOpen + 1, braceClose);
            result.put(caseName, caseBody);
            i = braceClose + 1;
        }
        return result;
    }

    private static long parseCount(@Nullable Object val) {
        if (val instanceof Number n) {
            return n.longValue();
        }
        if (val != null) {
            try {
                return Long.parseLong(val.toString().trim());
            } catch (NumberFormatException _) {
                // fallback to zero
            }
        }
        return 0L;
    }

    private static Map<String, String> loadAreaMessages(String locale, String area) {
        String resourcePath = "/messages/" + area + "." + locale + ".properties";
        var is = MessageCatalogue.class.getResourceAsStream(resourcePath);
        if (is == null) {
            return Collections.emptyMap();
        }

        var props = new Properties();
        try (var reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load message resource: " + resourcePath, e);
        }

        var map = new LinkedHashMap<String, String>();
        for (String key : props.stringPropertyNames()) {
            map.put(key, props.getProperty(key));
        }
        return map;
    }
}
