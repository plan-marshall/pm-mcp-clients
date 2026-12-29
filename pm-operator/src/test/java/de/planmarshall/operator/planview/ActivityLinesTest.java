/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.planview;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.process.ActivityEntry;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Which call a result is drawn at ({@code doc/design/shared/plan-view.adoc}, <em>A Worker at
 * Work</em>): by the harness's own {@code call_id} within the attempt, and by order among the
 * entries that carry none.
 */
@EnableGeneratorController
@DisplayName("ActivityLines draws a result at its own call")
class ActivityLinesTest {

    private static final Clock UTC = Clock.fixed(Instant.parse("2026-12-23T15:00:00Z"), ZoneOffset.UTC);

    /** The name of the tool every call of these tests uses, as the line shows it before the command. */
    private static final String BASH = "bash ";
    private static final String KB = " KB";

    private String first;
    private String second;
    private String test;
    private String lint;
    private String other;
    private int small;
    private int medium;
    private int large;

    @BeforeEach
    void generateTheInput() {
        first = "toolu_1" + Generators.letterStrings(8, 24).next();
        second = "toolu_2" + Generators.letterStrings(8, 24).next();
        // Three commands of different lengths, so no two of them are the same text.
        test = Generators.letterStrings(3, 3).next();
        lint = Generators.letterStrings(4, 4).next();
        other = Generators.letterStrings(5, 5).next();
        small = Generators.integers(1, 9).next();
        medium = Generators.integers(10, 99).next();
        large = Generators.integers(100, 999).next();
    }

    @Test
    @DisplayName("finds each result at its call when two overlapping calls end in the other order")
    void overlappingCallsKeepTheirResults() throws Exception {
        var lines = lines(call(1, first, test), call(1, second, lint),
                            result(1, second, small, false), result(1, first, medium, true));

        assertEquals(List.of(BASH + test + "  failed \u00b7 " + medium + KB, BASH + lint + "  " + small + KB), lines);
    }

    @Test
    @DisplayName("pairs the entries without an id by their order, also between entries with one")
    void entriesWithoutAnIdArePairedByOrder() throws Exception {
        var lines = lines(call(1, null, lint), call(1, first, test), call(1, null, other),
                            result(1, null, small, false), result(1, first, medium, false), result(1, null, large, false));

        assertEquals(List.of(BASH + lint + "  " + small + KB, BASH + test + "  " + medium + KB,
                            BASH + other + "  " + large + KB), lines);
    }

    @Test
    @DisplayName("draws a result whose id no call has at no call, also where a call waits for one")
    void aResultWithAnUnknownIdIsDrawnAtNoCall() throws Exception {
        var lines = lines(call(1, first, test), call(1, null, lint), result(1, second, small, true));

        assertEquals(List.of(BASH + test, BASH + lint), lines);
    }

    @Test
    @DisplayName("draws a result without an id at no call that has one")
    void aResultWithoutAnIdLeavesACallWithOne() throws Exception {
        var lines = lines(call(1, first, test), result(1, null, small, false));

        assertEquals(List.of(BASH + test), lines);
    }

    @Test
    @DisplayName("pairs an id that two attempts share within its attempt only")
    void theSameIdPairsWithinItsAttempt() throws Exception {
        var lines = lines(call(1, first, test), call(2, first, lint), result(2, first, small, false));

        assertEquals(List.of(BASH + test, BASH + lint + "  " + small + KB), lines);
    }

    @Test
    @DisplayName("gives two calls of one attempt that share an id their results in order")
    void aRepeatedIdPairsInOrder() throws Exception {
        var lines = lines(call(1, first, test), result(1, first, small, false),
                            call(1, first, lint), result(1, first, medium, false), result(1, first, large, false));

        assertEquals(List.of(BASH + test + "  " + small + KB, BASH + lint + "  " + medium + KB), lines);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"en", "de"})
    @DisplayName("never prints the id")
    void theIdIsNeverPrinted(String locale) throws Exception {
        var entries = List.of(call(1, first, test), result(1, first, small, false), result(1, second, small, false));

        var text = String.join("\n", ActivityLines.of(locale, UTC, entries).stream().map(ActivityLines.Line::text).toList());

        assertAll(
                            () -> assertFalse(text.contains(first), text),
                            () -> assertFalse(text.contains(second), text));
    }

    /** @return the lines without their time and the word of their kind */
    private static List<String> lines(ActivityEntry... entries) {
        return ActivityLines.of("en", UTC, List.of(entries)).stream()
                            .map(line -> line.text().replaceFirst("^ {2}14:02:14 {2}tool {6}", "")).toList();
    }

    private static ActivityEntry call(int attempt, @Nullable String callId, String command) throws IOException {
        return entry(attempt, "tool_call", callId, "\"tool\":{\"name\":\"bash\",\"target\":\"" + command + "\"}");
    }

    private static ActivityEntry result(int attempt, @Nullable String callId, int kilobytes, boolean failed)
                        throws IOException {
        return entry(attempt, "tool_result", callId,
                            "\"result\":{\"bytes\":" + kilobytes * 1024 + ",\"failed\":" + failed + "}");
    }

    private static ActivityEntry entry(int attempt, String kind, @Nullable String callId, String member)
                        throws IOException {
        return ActivityEntry.fromJson("{\"format_version\":1,\"seq\":1,\"attempt\":" + attempt
                            + ",\"source\":\"harness\",\"kind\":\"" + kind + "\",\"at\":\"2026-12-23T14:02:14Z\","
                            + (callId != null ? "\"call_id\":\"" + callId + "\"," : "") + member + "}");
    }
}
