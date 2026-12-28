/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.event;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;

/**
 * What every payload record of an event shares: the refusal of a member the catalogue does not give
 * the event (PM-ARCH-11), and the typed reading of a member. A reader fails closed: a required member
 * that is missing or of another type is a {@link JsonFormatException}, never a default.
 */
@UtilityClass
public class EventPayloads {

    private static final String MEMBER = " member ";

    /**
     * @param event   the event the payload belongs to
     * @param payload the payload
     * @return the members of the payload the catalogue does not give the event, in the payload's order
     */
    public static List<String> membersOutsideCatalogue(EventName event, Map<String, ?> payload) {
        var outside = new ArrayList<String>();
        for (var member : payload.keySet()) {
            if (!event.allowsMember(member)) {
                outside.add(member);
            }
        }
        return outside;
    }

    /**
     * @param event   the event the payload belongs to
     * @param payload the payload
     * @param type    the record that reads it, for the message
     * @throws JsonFormatException if the payload carries a member the catalogue does not give the event
     */
    public static void requireMembers(EventName event, Map<String, Object> payload, String type)
            throws JsonFormatException {
        var outside = membersOutsideCatalogue(event, payload);
        if (!outside.isEmpty()) {
            throw new JsonFormatException("%s: the catalogue gives %s no member %s".formatted(type, event.wire(),
                    String.join(", ", outside)));
        }
    }

    /**
     * @param payload the payload
     * @return the payload as JSON
     */
    public static String write(Map<String, Object> payload) {
        return JsonTree.write(payload);
    }

    /**
     * @param json the payload as JSON
     * @param type the record that reads it, for the message
     * @return the payload
     * @throws IOException if the JSON does not parse or is no object
     */
    public static Map<String, Object> read(String json, String type) throws IOException {
        var object = JsonTree.asObject(JsonTree.parse(json));
        if (object == null) {
            throw new JsonFormatException(type + ": the payload is no JSON object");
        }
        return object;
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the required string member
     * @throws JsonFormatException if it is missing or no string
     */
    public static String string(Map<String, Object> payload, String name, String type) throws JsonFormatException {
        if (payload.get(name) instanceof String text) {
            return text;
        }
        throw missing(name, type, "is no string");
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the string member, or {@code null} when the payload has none
     * @throws JsonFormatException if it is present and no string
     */
    public static @Nullable String optionalString(Map<String, Object> payload, String name, String type)
            throws JsonFormatException {
        return payload.get(name) == null ? null : string(payload, name, type);
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the required integral member as a {@code long}
     * @throws JsonFormatException if it is missing or no integral number
     */
    public static long longInteger(Map<String, Object> payload, String name, String type)
            throws JsonFormatException {
        var text = switch (payload.get(name)) {
            case JsonNumber(String literal) -> literal;
            case Long value -> value.toString();
            case Integer value -> value.toString();
            case null, default -> null;
        };
        if (text != null) {
            try {
                return new BigDecimal(text).longValueExact();
            } catch (NumberFormatException | ArithmeticException _) {
                // refused below: a fraction or a value outside a long is no integral number
            }
        }
        throw missing(name, type, "is no integral number");
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the required integral member as an {@code int}
     * @throws JsonFormatException if it is missing, no integral number, or outside the range of an {@code int}
     */
    public static int integer(Map<String, Object> payload, String name, String type) throws JsonFormatException {
        var value = longInteger(payload, name, type);
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            throw missing(name, type, "is outside the range of an integer");
        }
        return (int) value;
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the integral member, or {@code null} when the payload has none
     * @throws JsonFormatException if it is present and no integral number
     */
    public static @Nullable Long optionalLong(Map<String, Object> payload, String name, String type)
            throws JsonFormatException {
        return payload.get(name) == null ? null : Long.valueOf(longInteger(payload, name, type));
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the required boolean member
     * @throws JsonFormatException if it is missing or no boolean
     */
    public static boolean bool(Map<String, Object> payload, String name, String type) throws JsonFormatException {
        if (payload.get(name) instanceof Boolean flag) {
            return flag;
        }
        throw missing(name, type, "is no boolean");
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the boolean member, or {@code null} when the payload has none
     * @throws JsonFormatException if it is present and no boolean
     */
    public static @Nullable Boolean optionalBool(Map<String, Object> payload, String name, String type)
            throws JsonFormatException {
        return payload.get(name) == null ? null : Boolean.valueOf(bool(payload, name, type));
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the required instant member
     * @throws JsonFormatException if it is missing or no ISO-8601 instant
     */
    public static Instant instant(Map<String, Object> payload, String name, String type)
            throws JsonFormatException {
        var text = string(payload, name, type);
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException e) {
            throw new JsonFormatException(type + MEMBER + name + " is no instant", e);
        }
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the instant member, or {@code null} when the payload has none
     * @throws JsonFormatException if it is present and no ISO-8601 instant
     */
    public static @Nullable Instant optionalInstant(Map<String, Object> payload, String name, String type)
            throws JsonFormatException {
        return payload.get(name) == null ? null : instant(payload, name, type);
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the required member as a list of strings
     * @throws JsonFormatException if it is missing, no array, or holds a value that is no string
     */
    public static List<String> strings(Map<String, Object> payload, String name, String type)
            throws JsonFormatException {
        if (!(payload.get(name) instanceof List<?> values)) {
            throw missing(name, type, "is no array");
        }
        var strings = new ArrayList<String>(values.size());
        for (var value : values) {
            if (!(value instanceof String text)) {
                throw missing(name, type, "holds a value that is no string");
            }
            strings.add(text);
        }
        return strings;
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the required member as a map of counts
     * @throws JsonFormatException if it is missing, no object, or holds a value that is no integer
     */
    public static Map<String, Integer> counts(Map<String, Object> payload, String name, String type)
            throws JsonFormatException {
        var object = object(payload, name, type);
        var counts = new LinkedHashMap<String, Integer>();
        for (var key : object.keySet()) {
            counts.put(key, integer(object, key, type + MEMBER + name));
        }
        return counts;
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the required object member
     * @throws JsonFormatException if it is missing or no object
     */
    public static Map<String, Object> object(Map<String, Object> payload, String name, String type)
            throws JsonFormatException {
        var object = JsonTree.asObject(payload.get(name));
        if (object == null) {
            throw missing(name, type, "is no object");
        }
        return object;
    }

    /**
     * @param payload the payload
     * @param name    the wire name of the member
     * @param type    the record that reads it, for the message
     * @return the object member, or {@code null} when the payload has none
     * @throws JsonFormatException if it is present and no object
     */
    public static @Nullable Map<String, Object> optionalObject(Map<String, Object> payload, String name,
                                                               String type) throws JsonFormatException {
        return payload.get(name) == null ? null : object(payload, name, type);
    }

    /**
     * @param object an object of a payload
     * @return a copy that keeps the order of its members and cannot be changed
     */
    public static Map<String, Object> copyOf(Map<String, Object> object) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(object));
    }

    private static JsonFormatException missing(String name, String type, String what) {
        return new JsonFormatException(type + MEMBER + name + " " + what);
    }
}
