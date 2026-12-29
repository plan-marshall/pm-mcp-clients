/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.host;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.json.JsonTree;

/**
 * The optional pointer {@code call_id} of the activity kinds {@code tool_call} and
 * {@code tool_result} in the shipped client profiles, held against a line the harness really wrote
 * ({@code recorded-harness-output}): the pointer finds the id of the call, in the line of the call
 * and in the line of its result, so a client can pair the two.
 * <p>
 * The pointers and the recorded ids are the expectations of the contract and stay literal.
 */
@EnableGeneratorController
@DisplayName("The shipped profiles' pointer to the harness's id of a call")
class ShippedProfileCallIdTest {

    private static final String TOOL_CALL = "tool_call";
    private static final String TOOL_RESULT = "tool_result";
    private static final String CALL_ID = "call_id";

    /**
     * What the harness recorded for each tool kind a shipped profile maps: the line of the capture,
     * the pointer the profile is expected to declare, and the id that line carries.
     */
    private static final List<Recorded> RECORDED = List.of(
            new Recorded("claude", TOOL_CALL, 0, "/message/content/0/id", "toolu_01ScLSGZnbQo8RBjZVS4m4Pe"),
            new Recorded("claude", TOOL_RESULT, 1, "/message/content/0/tool_use_id",
                    "toolu_01ScLSGZnbQo8RBjZVS4m4Pe"),
            new Recorded("opencode", TOOL_CALL, 0, "/part/id", "call_5cca8a54cfb242248ebcb5ff"),
            new Recorded("opencode", TOOL_RESULT, 0, "/part/id", "call_5cca8a54cfb242248ebcb5ff"));

    /** The longest pointer the schema accepts. */
    private static final int MAX_POINTER_LENGTH = 256;

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("recorded")
    @DisplayName("finds the recorded id in the harness's own line")
    void findsTheRecordedId(String clientId, String kind, Recorded expected) throws Exception {
        var pointer = kindsOf(clientId).get(kind) instanceof Map<?, ?> mapping ? mapping.get(CALL_ID) : null;
        var recorded = JsonTree.parse(recordedLines(clientId).get(expected.line()));

        assertEquals(expected.pointer(), pointer, clientId + " " + kind + "." + CALL_ID);
        assertAll(
                () -> assertTrue(isPointerOfTheSchema(pointer), "a pointer of the schema"),
                () -> assertEquals(expected.id(), resolve(recorded, expected.pointer())));
    }

    /**
     * Reads the tool kinds from the shipped profiles themselves, so a profile added to the catalog,
     * or a tool kind added to a profile, fails here until its recorded id is stated.
     */
    @Test
    @DisplayName("is held against a recorded id for every tool kind a shipped profile maps")
    void coversEveryMappedToolKind() throws IOException {
        var mapped = new TreeSet<String>();
        for (var clientId : HostDetection.clientIds()) {
            var kinds = kindsOf(clientId);
            for (var kind : List.of(TOOL_CALL, TOOL_RESULT)) {
                if (kinds.containsKey(kind)) {
                    mapped.add(clientId + " " + kind);
                }
            }
        }

        assertEquals(mapped, new TreeSet<>(RECORDED.stream().map(Recorded::name).toList()));
    }

    /**
     * The rule of the schema, whose validator lives in {@code pm-mcp-core} and is not visible from
     * this module: a text of at most 256 characters. A pointer to a member begins with a slash.
     */
    @Test
    @DisplayName("is a text of at most 256 characters")
    void holdsTheTypeAndTheLengthOfThePointer() {
        var longest = "/" + Generators.letterStrings(MAX_POINTER_LENGTH - 1, MAX_POINTER_LENGTH - 1).next();
        var tooLong = longest + Generators.letterStrings(1, 1).next();
        var withoutASlash = Generators.letterStrings(1, MAX_POINTER_LENGTH).next();
        var number = Generators.integers().next();
        var flag = Generators.booleans().next();

        assertAll(
                () -> assertTrue(isPointerOfTheSchema(longest)),
                () -> assertEquals(List.of(), Stream.of(tooLong, withoutASlash, number, flag, List.of(longest))
                        .filter(ShippedProfileCallIdTest::isPointerOfTheSchema).toList()));
    }

    private static Stream<Arguments> recorded() {
        return RECORDED.stream().map(expected -> Arguments.of(expected.clientId(), expected.kind(), expected));
    }

    /** One tool kind of one profile, with what the capture of its harness holds for it. */
    private record Recorded(String clientId, String kind, int line, String pointer, String id) {

        String name() {
            return clientId + " " + kind;
        }
    }

    private static boolean isPointerOfTheSchema(@Nullable Object value) {
        return value instanceof String pointer && pointer.startsWith("/") && pointer.length() <= MAX_POINTER_LENGTH;
    }

    /** Resolves an RFC 6901 pointer without escapes, which none of the shipped ones has. */
    private static @Nullable Object resolve(@Nullable Object document, String pointer) {
        var value = document;
        for (var token : pointer.substring(1).split("/")) {
            value = switch (value) {
                case Map<?, ?> map -> map.get(token);
                case List<?> list -> list.get(Integer.parseInt(token));
                case null, default -> null;
            };
        }
        return value;
    }

    /** @return the mapping of the activity kinds, empty where the harness's output gives no event stream */
    private static Map<String, Object> kindsOf(String clientId) throws IOException {
        var document = JsonTree.asObject(JsonTree.parse(resource("profiles/" + clientId + ".json")));
        assertNotNull(document, clientId);
        var headless = JsonTree.object(document, "headless");
        assertNotNull(headless, clientId + " headless");
        var events = JsonTree.object(headless, "events");
        var kinds = events != null ? JsonTree.object(events, "kinds") : null;
        return kinds != null ? kinds : Map.of();
    }

    private static List<String> recordedLines(String clientId) throws IOException {
        return resource("recorded-harness-output/" + clientId + ".jsonl").lines().toList();
    }

    private static String resource(String name) throws IOException {
        try (var input = ShippedProfileCallIdTest.class.getClassLoader().getResourceAsStream(name)) {
            assertNotNull(input, name);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
