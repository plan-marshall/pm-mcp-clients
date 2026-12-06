/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.control;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;

/**
 * Shared JSON tree helpers for the control records' codecs.
 */
@UtilityClass
final class ControlJson {

    /**
     * Reads the named field of a record as a list of strings. An absent field yields an empty list;
     * a present {@code null}, a non-array value, or a structured element fails closed.
     *
     * @param fields the record's map
     * @param key    the field key
     * @return the strings, never {@code null}
     * @throws IOException if a present value is not a scalar array
     */
    static List<String> readStrings(Map<String, Object> fields, String key) throws IOException {
        if (!fields.containsKey(key)) {
            return List.of();
        }
        return strings(fields.get(key), key);
    }

    /**
     * Reads the named field of a record as a list of objects. An absent field yields an empty list;
     * a present {@code null}, a non-array value, or an element that is not an object fails closed
     * instead of being dropped silently.
     *
     * @param fields the record's map
     * @param key    the field key
     * @return the object maps, never {@code null}
     * @throws IOException if a present value is not an object array
     */
    static List<Map<String, Object>> readObjects(Map<String, Object> fields, String key) throws IOException {
        if (!fields.containsKey(key)) {
            return List.of();
        }
        return objects(fields.get(key), key);
    }

    private static List<String> strings(Object raw, String key) throws IOException {
        var array = array(raw, key);
        for (var item : array) {
            if (item instanceof Map<?, ?> || item instanceof List<?>) {
                throw new JsonFormatException("Expected scalars for " + key);
            }
        }
        return array.stream().filter(Objects::nonNull).map(String::valueOf).toList();
    }

    private static List<Map<String, Object>> objects(Object raw, String key) throws IOException {
        var array = array(raw, key);
        var objects = new ArrayList<Map<String, Object>>();
        for (var item : array) {
            var object = JsonTree.asObject(item);
            if (object == null) {
                throw new JsonFormatException("Expected an object in " + key);
            }
            objects.add(object);
        }
        return objects;
    }

    private static List<Object> array(@Nullable Object raw, String key) throws IOException {
        var array = raw != null ? JsonTree.asArray(raw) : null;
        if (array == null) {
            throw new JsonFormatException("Expected an array for " + key);
        }
        return array;
    }

    /**
     * @param map the object
     * @param key the field key
     * @return the integer value, or {@code null}
     */
    static @Nullable Integer optInteger(Map<String, Object> map, String key) {
        var value = JsonTree.number(map, key);
        return value != null ? value.intValue() : null;
    }

    /**
     * @param map the object
     * @param key the field key
     * @return the long value, or {@code null}
     */
    static @Nullable Long optLong(Map<String, Object> map, String key) {
        var value = JsonTree.number(map, key);
        return value != null ? value.longValue() : null;
    }

    /**
     * Reads the named field of a record as a count: a missing field, a present {@code null}, a
     * negative value, a fractional value and a value outside the integer range are all unknown and
     * yield {@code null}, never an assumed zero. The number is read at its own precision, so a
     * value such as {@code 2.0000000000000001} stays fractional instead of rounding to {@code 2}.
     *
     * @param map the object
     * @param key the field key
     * @return the count, or {@code null} when the value is not a non-negative integer
     */
    static @Nullable Integer optCount(@Nullable Map<String, Object> map, String key) {
        BigDecimal value;
        try {
            value = switch (map != null ? map.get(key) : null) {
                case JsonNumber(String text) -> new BigDecimal(text);
                case Number number -> new BigDecimal(number.toString());
                case String text -> new BigDecimal(text.trim());
                case null, default -> null;
            };
        } catch (NumberFormatException _) {
            return null;
        }
        if (value == null || value.signum() < 0) {
            return null;
        }
        try {
            return value.intValueExact();
        } catch (ArithmeticException _) {
            return null;
        }
    }

    /**
     * @param map the object
     * @param key the field key
     * @return the boolean value, or {@code false}
     */
    static boolean bool(Map<String, Object> map, String key) {
        return Boolean.TRUE.equals(JsonTree.bool(map, key));
    }
}
