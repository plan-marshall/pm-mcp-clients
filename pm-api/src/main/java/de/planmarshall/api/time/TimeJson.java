/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.time;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;

/**
 * Reading and writing of the members the records of the time share. A figure in seconds is a JSON number
 * with up to three decimals; it is read to the millisecond and written with the decimals it has.
 */
final class TimeJson {

    static final String STARTED_AT = "started_at";
    static final String ENDED_AT = "ended_at";
    static final String AS_OF = "as_of";
    static final String TOTAL_SECONDS = "total_seconds";
    static final String SPLIT = "split";

    private static final String IN = " in ";
    private static final BigDecimal MILLIS = BigDecimal.valueOf(1000);
    /** The longest duration in seconds: every millisecond a {@code long} counts, so what is written is read. */
    private static final BigDecimal LARGEST = BigDecimal.valueOf(Long.MAX_VALUE, 3);
    private static final BigDecimal HALF_A_MILLISECOND = new BigDecimal("0.0005");
    private static final BigDecimal LARGEST_COUNT = BigDecimal.valueOf(Long.MAX_VALUE);

    private TimeJson() {
    }

    static String text(Map<String, Object> map, String name, String type) throws JsonFormatException {
        var value = JsonTree.string(map, name);
        if (value == null) {
            throw new JsonFormatException("Missing text member " + name + IN + type);
        }
        return value;
    }

    static @Nullable String optionalText(Map<String, Object> map, String name, String type)
            throws JsonFormatException {
        var value = map.get(name);
        if (value == null) {
            return null;
        }
        if (!(value instanceof String text)) {
            throw new JsonFormatException("Member " + name + " must be a text" + IN + type);
        }
        return text;
    }

    static Instant instant(Map<String, Object> map, String name, String type) throws JsonFormatException {
        var value = optionalInstant(map, name, type);
        if (value == null) {
            throw new JsonFormatException("Missing instant member " + name + IN + type);
        }
        return value;
    }

    static @Nullable Instant optionalInstant(Map<String, Object> map, String name, String type)
            throws JsonFormatException {
        var value = map.get(name);
        if (value == null) {
            return null;
        }
        if (!(value instanceof String text)) {
            throw new JsonFormatException("Member " + name + " must be an instant" + IN + type);
        }
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException _) {
            throw new JsonFormatException("Member " + name + " is no instant" + IN + type);
        }
    }

    static Duration seconds(Map<String, Object> map, String name, String type) throws JsonFormatException {
        var value = optionalSeconds(map, name, type);
        if (value == null) {
            throw new JsonFormatException("Missing figure " + name + IN + type);
        }
        return value;
    }

    static @Nullable Duration optionalSeconds(Map<String, Object> map, String name, String type)
            throws JsonFormatException {
        var value = map.get(name);
        if (value == null) {
            return null;
        }
        var figure = figure(value);
        if (figure == null || figure.signum() < 0 || figure.compareTo(LARGEST) > 0) {
            throw new JsonFormatException("Member " + name + " must be a number of seconds" + IN + type);
        }
        if (figure.compareTo(HALF_A_MILLISECOND) < 0) {
            // Rounds to no millisecond. Compared first: an exponent far below zero cannot be rescaled.
            return Duration.ZERO;
        }
        try {
            return Duration.ofMillis(figure.multiply(MILLIS).setScale(0, RoundingMode.HALF_UP).longValueExact());
        } catch (ArithmeticException _) {
            throw new JsonFormatException("Member " + name + " must be a number of seconds" + IN + type);
        }
    }

    private static @Nullable BigDecimal figure(Object value) {
        try {
            return switch (value) {
                case JsonNumber(String text) -> new BigDecimal(text);
                case Long whole -> BigDecimal.valueOf(whole);
                case Integer whole -> BigDecimal.valueOf(whole);
                case Double fraction when Double.isFinite(fraction) -> BigDecimal.valueOf(fraction);
                default -> null;
            };
        } catch (NumberFormatException _) {
            return null;
        }
    }

    static long count(Map<String, Object> map, String name, String type) throws JsonFormatException {
        var value = map.get(name);
        if (value == null) {
            throw new JsonFormatException("Missing count " + name + IN + type);
        }
        var figure = figure(value);
        // The bound comes first: a figure above it may have an exponent no further operation can take.
        if (figure == null || figure.signum() < 0 || figure.compareTo(LARGEST_COUNT) > 0) {
            throw new JsonFormatException("Member " + name + " must be a count" + IN + type);
        }
        try {
            return figure.longValueExact();
        } catch (ArithmeticException _) {
            throw new JsonFormatException("Member " + name + " must be a count" + IN + type);
        }
    }

    static boolean flag(Map<String, Object> map, String name, String type) throws JsonFormatException {
        var value = map.get(name);
        if (value == null) {
            return false;
        }
        if (!(value instanceof Boolean flag)) {
            throw new JsonFormatException("Member " + name + " must be true or false" + IN + type);
        }
        return flag;
    }

    static @Nullable Map<String, Object> optionalObject(Map<String, Object> map, String name, String type)
            throws JsonFormatException {
        var value = map.get(name);
        if (value == null) {
            return null;
        }
        var object = JsonTree.asObject(value);
        if (object == null) {
            throw new JsonFormatException("Member " + name + " must be an object" + IN + type);
        }
        return object;
    }

    static List<Map<String, Object>> objects(Map<String, Object> map, String name, String type)
            throws JsonFormatException {
        var objects = new ArrayList<Map<String, Object>>();
        for (var element : elements(map, name, type)) {
            var object = JsonTree.asObject(element);
            if (object == null) {
                throw new JsonFormatException("Member " + name + " must hold objects" + IN + type);
            }
            objects.add(object);
        }
        return objects;
    }

    static List<String> texts(Map<String, Object> map, String name, String type) throws JsonFormatException {
        var texts = new ArrayList<String>();
        for (var element : elements(map, name, type)) {
            if (!(element instanceof String text)) {
                throw new JsonFormatException("Member " + name + " must hold texts" + IN + type);
            }
            texts.add(text);
        }
        return texts;
    }

    private static List<@Nullable Object> elements(Map<String, Object> map, String name, String type)
            throws JsonFormatException {
        var value = map.get(name);
        if (value == null) {
            return List.of();
        }
        var array = JsonTree.asArray(value);
        if (array == null) {
            throw new JsonFormatException("Member " + name + " must be an array" + IN + type);
        }
        return array;
    }

    /**
     * @param seconds a duration
     * @return the duration as a JSON number of seconds: whole where it has no fraction, else with the
     *         decimals it has, at most three
     */
    static JsonNumber write(Duration seconds) {
        var figure = BigDecimal.valueOf(seconds.toMillis(), 3).stripTrailingZeros();
        return new JsonNumber(figure.scale() < 0 ? figure.setScale(0).toPlainString() : figure.toPlainString());
    }
}
