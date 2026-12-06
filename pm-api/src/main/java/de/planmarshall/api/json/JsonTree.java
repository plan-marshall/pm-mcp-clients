/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.json;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.json.JsonWriteFeature;
import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

/**
 * The minimal JSON tree of {@code pm-api} on the {@code jackson-core} streaming API: an object is a
 * {@code Map<String, Object>} in source order, an array a {@code List<Object>}, a string a
 * {@link String}, a number a {@link JsonNumber}, a literal a {@link Boolean} or {@code null}.
 * Writing produces compact JSON on one line.
 */
@UtilityClass
public class JsonTree {

    private static final JsonFactory FACTORY = new JsonFactory();

    /** The source text of an integral JSON number: digits only, no sign, no decimal point, no exponent. */
    private static final Pattern INTEGRAL_LITERAL = Pattern.compile("\\d+");
    private static final JsonFactory ASCII_FACTORY = JsonFactory.builder()
            .enable(JsonWriteFeature.ESCAPE_NON_ASCII).build();

    /**
     * Parses one JSON value that must span the whole input.
     *
     * @param json the JSON text
     * @return the tree
     * @throws IOException on malformed JSON or trailing content
     */
    public static @Nullable Object parse(String json) throws IOException {
        try (var parser = FACTORY.createParser(json)) {
            return parseWhole(parser);
        }
    }

    /**
     * Parses one JSON value that must span the whole input.
     *
     * @param json the UTF-8 JSON bytes
     * @return the tree
     * @throws IOException on malformed JSON or trailing content
     */
    public static @Nullable Object parse(byte[] json) throws IOException {
        try (var parser = FACTORY.createParser(json)) {
            return parseWhole(parser);
        }
    }

    private static @Nullable Object parseWhole(JsonParser parser) throws IOException {
        if (parser.nextToken() == null) {
            throw new JsonFormatException("Empty JSON input");
        }
        var value = read(parser);
        if (parser.nextToken() != null) {
            throw new JsonFormatException("Trailing content after the JSON value");
        }
        return value;
    }

    /**
     * Reads one JSON value from a streaming parser. A parser before its first token is advanced to
     * it; a parser already positioned at a value's first token reads from there. The value is
     * consumed, so a stream of values can be read one after another and the next call moves to the
     * following value.
     *
     * @param parser the parser
     * @return the tree value
     * @throws IOException on malformed JSON
     */
    public static @Nullable Object readValue(JsonParser parser) throws IOException {
        if (parser.currentToken() == null && parser.nextToken() == null) {
            throw new JsonFormatException("Empty JSON input");
        }
        var value = read(parser);
        // the value is consumed: the next call advances to the following value
        parser.clearCurrentToken();
        return value;
    }

    /**
     * Writes a tree value to a streaming generator.
     *
     * @param generator the generator
     * @param value     the tree value
     * @throws IOException on write failure
     */
    public static void writeValue(JsonGenerator generator, @Nullable Object value) throws IOException {
        write(generator, value);
    }

    private static @Nullable Object read(JsonParser parser) throws IOException {
        var token = parser.currentToken();
        return switch (token) {
            case START_OBJECT -> {
                var map = new LinkedHashMap<String, Object>();
                while (parser.nextToken() == JsonToken.FIELD_NAME) {
                    var name = parser.currentName();
                    parser.nextToken();
                    map.put(name, read(parser));
                }
                yield map;
            }
            case START_ARRAY -> {
                var list = new ArrayList<>();
                while (parser.nextToken() != JsonToken.END_ARRAY) {
                    list.add(read(parser));
                }
                yield list;
            }
            case VALUE_STRING -> parser.getText();
            case VALUE_NUMBER_INT, VALUE_NUMBER_FLOAT -> new JsonNumber(parser.getText());
            case VALUE_TRUE -> Boolean.TRUE;
            case VALUE_FALSE -> Boolean.FALSE;
            case VALUE_NULL -> null;
            default -> throw new JsonFormatException("Unexpected JSON token " + token);
        };
    }

    /**
     * Writes a tree as compact JSON.
     *
     * @param value the tree
     * @return the JSON text, without line breaks
     */
    public static String write(@Nullable Object value) {
        return write(FACTORY, value);
    }

    /**
     * Writes a tree as compact JSON with every non-ASCII character escaped, fit for an HTTP header.
     *
     * @param value the tree
     * @return the ASCII JSON text
     */
    public static String writeAscii(@Nullable Object value) {
        return write(ASCII_FACTORY, value);
    }

    /**
     * Writes a tree as compact UTF-8 JSON.
     *
     * @param value the tree
     * @return the JSON bytes
     */
    public static byte[] writeBytes(@Nullable Object value) {
        return write(value).getBytes(StandardCharsets.UTF_8);
    }

    private static String write(JsonFactory factory, @Nullable Object value) {
        var out = new StringWriter();
        try (var generator = factory.createGenerator(out)) {
            write(generator, value);
        } catch (IOException e) {
            // a StringWriter does not fail
            throw new UncheckedIOException(e);
        }
        return out.toString();
    }

    private static void write(JsonGenerator generator, @Nullable Object value) throws IOException {
        switch (value) {
            case null -> generator.writeNull();
            case Map<?, ?> map -> {
                generator.writeStartObject();
                for (var entry : map.entrySet()) {
                    generator.writeFieldName(String.valueOf(entry.getKey()));
                    write(generator, entry.getValue());
                }
                generator.writeEndObject();
            }
            case List<?> list -> {
                generator.writeStartArray();
                for (var element : list) {
                    write(generator, element);
                }
                generator.writeEndArray();
            }
            case String text -> generator.writeString(text);
            case JsonNumber(String numberText) -> generator.writeNumber(numberText);
            case Boolean flag -> generator.writeBoolean(flag);
            case Integer number -> generator.writeNumber(number);
            case Long number -> generator.writeNumber(number);
            case Double number -> generator.writeNumber(number);
            default -> throw new IllegalArgumentException("Not a JSON tree value: " + value.getClass().getName());
        }
    }

    /**
     * @param tree a tree
     * @return the tree as object, or {@code null} if it is none
     */
    @SuppressWarnings("unchecked")
    public static @Nullable Map<String, @Nullable Object> asObject(@Nullable Object tree) {
        return tree instanceof Map<?, ?> map ? (Map<String, Object>) map : null;
    }

    /**
     * Deep-copies a JSON tree value into an immutable form: a map into an unmodifiable
     * {@link LinkedHashMap}, a list into an unmodifiable {@link List}, every other value unchanged. A
     * member whose value is {@code null} is kept (unlike {@link Map#copyOf}), so a valid JSON object
     * with a {@code null} member survives a round-trip. A caller can therefore freeze a decoded tree
     * without losing declared nulls or leaking the mutable nested maps and lists.
     *
     * @param value the tree value, may be {@code null}
     * @return the immutable deep copy
     */
    public static @Nullable Object immutableCopy(@Nullable Object value) {
        return switch (value) {
            case null -> null;
            case Map<?, ?> map -> {
                var copy = new LinkedHashMap<String, Object>();
                for (var entry : map.entrySet()) {
                    copy.put(String.valueOf(entry.getKey()), immutableCopy(entry.getValue()));
                }
                yield Collections.unmodifiableMap(copy);
            }
            case List<?> list -> {
                var copy = new ArrayList<Object>(list.size());
                for (var element : list) {
                    copy.add(immutableCopy(element));
                }
                yield Collections.unmodifiableList(copy);
            }
            default -> value;
        };
    }

    /**
     * @param map a tree object, may be {@code null}
     * @return the immutable deep copy, empty if the input is {@code null}
     */
    @SuppressWarnings("unchecked")
    public static Map<String, @Nullable Object> immutableMap(@Nullable Map<String, Object> map) {
        if (map == null) {
            return Map.of();
        }
        return Objects.requireNonNull((Map<String, Object>) immutableCopy(map));
    }

    /**
     * Reads a member that, when present and non-null, must be a JSON object.
     *
     * @param object the object, may be {@code null}
     * @param name   the member name
     * @param type   the type name for the refusal message
     * @return the member as an object map, empty when the object, or the member, is absent or {@code null}
     * @throws IOException if the member is present, non-null, and not a JSON object
     */
    public static Optional<Map<String, Object>> optionalObject(@Nullable Map<String, Object> object, String name,
                                                               String type) throws IOException {
        if (object == null || object.get(name) == null) {
            return Optional.empty();
        }
        var member = asObject(object.get(name));
        if (member == null) {
            throw new JsonFormatException("Member " + name + " must be an object in " + type);
        }
        return Optional.of(member);
    }

    /**
     * @param tree a tree
     * @return the tree as array, or {@code null} if it is none
     */
    @SuppressWarnings("unchecked")
    public static @Nullable List<@Nullable Object> asArray(@Nullable Object tree) {
        return tree instanceof List<?> list ? (List<Object>) list : null;
    }

    /**
     * @param object an object, may be {@code null}
     * @param name   the member name
     * @return the member as object, or {@code null}
     */
    public static @Nullable Map<String, @Nullable Object> object(@Nullable Map<String, Object> object, String name) {
        return object == null ? null : asObject(object.get(name));
    }

    /**
     * @param object an object, may be {@code null}
     * @param name   the member name
     * @return the member as string, or {@code null}
     */
    public static @Nullable String string(@Nullable Map<String, Object> object, String name) {
        return object != null && object.get(name) instanceof String text ? text : null;
    }

    /**
     * @param object an object, may be {@code null}
     * @param name   the member name
     * @return the member as number, or {@code null}
     */
    public static @Nullable Number number(@Nullable Map<String, Object> object, String name) {
        if (object == null) {
            return null;
        }
        var val = object.get(name);
        return switch (val) {
            case null -> null;
            case Number n -> n;
            case JsonNumber(String text) -> {
                try {
                    yield Long.parseLong(text);
                } catch (NumberFormatException _) {
                    try {
                        yield Double.parseDouble(text);
                    } catch (NumberFormatException _) {
                        yield null;
                    }
                }
            }
            case String s -> {
                try {
                    yield Long.parseLong(s);
                } catch (NumberFormatException _) {
                    try {
                        yield Double.parseDouble(s);
                    } catch (NumberFormatException _) {
                        yield null;
                    }
                }
            }
            default -> null;
        };
    }

    /**
     * @param object an object, may be {@code null}
     * @param name   the member name
     * @return the member as integer, or {@code null}
     */
    public static @Nullable Integer integer(@Nullable Map<String, Object> object, String name) {
        var num = number(object, name);
        return num != null ? num.intValue() : null;
    }

    /**
     * Reads a member that must be an exact integral number within the given bounds.
     * <p>
     * A missing member, a value that is no number, a number with a fractional part, a number that is
     * not finite, or a value outside the bounds is refused with a {@link JsonFormatException}: the
     * wire boundary never truncates a fraction, wraps a range, or hands an out-of-range value to a
     * constructor.
     *
     * @param object  an object, may be {@code null}
     * @param name    the member name
     * @param minimum the inclusive lower bound
     * @param maximum the inclusive upper bound
     * @return the value as a {@code long}
     * @throws IOException if the member is missing or not an exact in-range integral number
     */
    public static long integralNumber(@Nullable Map<String, Object> object, String name, long minimum, long maximum)
            throws IOException {
        var raw = object == null ? null : object.get(name);
        if (raw == null) {
            throw new JsonFormatException("Missing " + name);
        }
        var text = switch (raw) {
            case JsonNumber(String value) -> value;
            case Number value -> value.toString();
            case String value -> value;
            default -> null;
        };
        if (text == null) {
            throw new JsonFormatException("Not a number for " + name);
        }
        final long value;
        try {
            value = new BigDecimal(text).longValueExact();
        } catch (NumberFormatException | ArithmeticException _) {
            throw new JsonFormatException("Not an exact integral number for " + name + ": " + text);
        }
        if (value < minimum || value > maximum) {
            throw new JsonFormatException("Out-of-range number for " + name + ": " + text);
        }
        return value;
    }

    /**
     * Reads a member that must be an exact integral positive number within {@code int} range.
     * <p>
     * Only a JSON number whose source text is an integer literal, or an integral Java number, is a
     * number here: a JSON string is a string, not a number, and a decimal or exponent form
     * ({@code 3.0}, {@code 1e1}) is not integral. A missing member, a value that is no number, a
     * number with a fractional part, or a value outside {@code 1..Integer.MAX_VALUE} returns
     * {@code null}.
     *
     * @param object an object, may be {@code null}
     * @param name   the member name
     * @return the value as a positive {@code Integer}, or {@code null} if missing or not usable
     */
    public static @Nullable Integer positiveInteger(@Nullable Map<String, Object> object, String name) {
        if (object == null) {
            return null;
        }
        var raw = object.get(name);
        final Long value = switch (raw) {
            case JsonNumber(String text) -> integralText(text);
            case Integer integer -> integer.longValue();
            case Long longValue -> longValue;
            case Short shortValue -> shortValue.longValue();
            case Byte byteValue -> byteValue.longValue();
            case null, default -> null;
        };
        return value != null && value >= 1 && value <= Integer.MAX_VALUE ? value.intValue() : null;
    }

    /**
     * @param text the source text of a JSON number
     * @return the value, or {@code null} when the text is no integer literal or does not fit a {@code long}
     */
    private static @Nullable Long integralText(String text) {
        if (!INTEGRAL_LITERAL.matcher(text).matches()) {
            return null;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException _) {
            return null;
        }
    }

    /**
     * @param object an object, may be {@code null}
     * @param name   the member name
     * @return the member as Boolean, or {@code null}
     */
    public static @Nullable Boolean bool(@Nullable Map<String, Object> object, String name) {
        return switch (object != null ? object.get(name) : null) {
            case Boolean b -> b;
            case String s -> Boolean.parseBoolean(s);
            case null, default -> null;
        };
    }
}
