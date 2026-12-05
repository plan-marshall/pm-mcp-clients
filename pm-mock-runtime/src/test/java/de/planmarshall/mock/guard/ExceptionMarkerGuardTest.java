/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.guard;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Guards the exception-marker rule of the mock runtime's main sources: a kept
 * {@code cui-rewrite:disable InvalidExceptionUsageRecipe} marker must be the EXACT plain comment
 * (a suffix after the recipe name makes the OpenRewrite recipe rewrite the catch), it must carry its
 * reason as a non-marker comment on the nearest preceding non-blank line, and no {@code catch} of
 * {@code RuntimeException} or {@code Exception} — alone or in a multi-catch — may appear without one.
 * <p>
 * The exact plain form is not a style choice: a {@code -Ppre-commit} run rewrites a marker that
 * carries a reason on the same comment, so the reason travels above it. The scan reads
 * {@code src/main/java} text, which ADR 002 allows, and never {@code doc/}. A broad type is matched
 * inside the {@code catch (...)} parentheses only, so a subclass such as
 * {@code ScenarioValidationException} is not a broad catch. The number of kept markers is not fixed
 * here; each one must simply carry its reason.
 */
@DisplayName("exception-marker guard")
class ExceptionMarkerGuardTest {

    /** The module's production sources, relative to the module working directory. */
    private static final Path MAIN_SOURCES = Path.of("src/main/java");

    /** The positive and negative controls of the rules. */
    private static final Path FIXTURES = Path.of("src/test/resources/guard");

    /** The recipe name that opens a suppression marker. */
    private static final String MARKER = "cui-rewrite:disable InvalidExceptionUsageRecipe";

    /** The rule a plain marker without a reason on the line above trips. */
    private static final String RULE_MARKER_REASON = "marker-without-reason";

    /** The rule a marker with text after the recipe name trips: the recipe rewrites it. */
    private static final String RULE_MARKER_SUFFIX = "marker-suffix-breaks-suppression";

    /** The rule a broad catch without a preceding marker trips. */
    private static final String RULE_UNMARKED_BROAD_CATCH = "unmarked-broad-catch";

    /** A catch clause, on one line, whose type list continues after it when needed. */
    private static final Pattern CATCH_OPEN = Pattern.compile("\\bcatch\\s*\\(");

    /** A catch of the generic type, not a subclass whose name merely ends in {@code Exception}. */
    private static final Pattern BROAD_TYPE = Pattern.compile("(?<![\\w$])(RuntimeException|Exception)(?![\\w$])");

    @Nested
    @DisplayName("the main sources")
    class MainSources {

        @Test
        @DisplayName("every marker is plain with a reason above, and every broad catch is marked")
        void treeIsClean() throws IOException {
            assertEquals(List.of(), scan(MAIN_SOURCES),
                    "a marker lacks a reason above it, carries a suffix, or a broad catch lacks a marker");
        }

        @Test
        @DisplayName("the scan reaches the production sources")
        void scanReachesTheSources() throws IOException {
            var names = filesUnder(MAIN_SOURCES).stream().map(path -> path.getFileName().toString()).toList();

            assertAll(
                    () -> assertTrue(names.contains("MockRuntimeEngine.java"), "the scan reaches the engine"),
                    () -> assertTrue(names.contains("MockHttpServer.java"), "the scan reaches the HTTP server"),
                    () -> assertTrue(names.contains("ScenarioLoader.java"), "the scan reaches the loader"));
        }
    }

    @Nested
    @DisplayName("a plain marker without a reason above")
    class MarkerWithoutReason {

        @Test
        @DisplayName("trips the rule at its own line")
        void trips() throws IOException {
            var violations = scan(FIXTURES.resolve("marker-without-reason.txt"));

            assertAll(
                    () -> assertEquals(1, violations.size(), () -> "expected one violation: " + violations),
                    () -> assertEquals(RULE_MARKER_REASON, violations.getFirst().rule()),
                    () -> assertEquals(5, violations.getFirst().line(), "the marker sits on line 5"));
        }
    }

    @Nested
    @DisplayName("a marker with a suffix")
    class MarkerWithSuffix {

        @Test
        @DisplayName("trips the rule even with a reason above, because the recipe rewrites it")
        void trips() throws IOException {
            var violations = scan(FIXTURES.resolve("marker-with-suffix.txt"));

            assertAll(
                    () -> assertEquals(1, violations.size(), () -> "expected one violation: " + violations),
                    () -> assertEquals(RULE_MARKER_SUFFIX, violations.getFirst().rule()),
                    () -> assertEquals(6, violations.getFirst().line(), "the marker sits on line 6"));
        }
    }

    @Nested
    @DisplayName("a broad catch without a marker")
    class BroadCatchWithoutMarker {

        @Test
        @DisplayName("trips the rule")
        void trips() throws IOException {
            var violations = scan(FIXTURES.resolve("catch-without-marker.txt"));

            assertAll(
                    () -> assertEquals(1, violations.size(), () -> "expected one violation: " + violations),
                    () -> assertEquals(RULE_UNMARKED_BROAD_CATCH, violations.getFirst().rule()),
                    () -> assertEquals(5, violations.getFirst().line(), "the catch sits on line 5"));
        }

        @Test
        @DisplayName("trips the rule inside a multi-catch that names Exception")
        void tripsInsideMultiCatch() throws IOException {
            var violations = scan(FIXTURES.resolve("catch-with-multicatch-exception.txt"));

            assertAll(
                    () -> assertEquals(1, violations.size(), () -> "expected one violation: " + violations),
                    () -> assertEquals(RULE_UNMARKED_BROAD_CATCH, violations.getFirst().rule()),
                    () -> assertEquals(5, violations.getFirst().line(), "the catch sits on line 5"));
        }

        @Test
        @DisplayName("trips the rule for a single RuntimeException catch")
        void tripsOnSingleType() throws IOException {
            var violations = scan(FIXTURES.resolve("catch-runtime-exception.txt"));

            assertAll(
                    () -> assertEquals(1, violations.size(), () -> "expected one violation: " + violations),
                    () -> assertEquals(RULE_UNMARKED_BROAD_CATCH, violations.getFirst().rule()),
                    () -> assertEquals(5, violations.getFirst().line(), "the catch sits on line 5"));
        }
    }

    @Nested
    @DisplayName("the negative control")
    class NegativeControl {

        @Test
        @DisplayName("stays silent on a plain marker with a reason above and a specific-type catch")
        void staysSilent() throws IOException {
            assertEquals(List.of(), scan(FIXTURES.resolve("clean.txt")),
                    "a plain marker with a reason above and a specific-type catch must pass");
        }
    }

    private static List<Violation> scan(Path root) throws IOException {
        var violations = new ArrayList<Violation>();
        for (var file : filesUnder(root)) {
            violations.addAll(scanFile(file));
        }
        return violations;
    }

    private static List<Path> filesUnder(Path root) throws IOException {
        if (Files.isRegularFile(root)) {
            return List.of(root);
        }
        try (var walk = Files.walk(root)) {
            return walk
                    .filter(Files::isRegularFile)
                    .filter(ExceptionMarkerGuardTest::isScannable)
                    .sorted()
                    .toList();
        }
    }

    private static boolean isScannable(Path path) {
        var name = path.getFileName().toString();
        return name.endsWith(".java") || name.endsWith(".txt");
    }

    private static List<Violation> scanFile(Path file) throws IOException {
        var lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        var violations = new ArrayList<Violation>();
        for (var index = 0; index < lines.size(); index++) {
            var line = lines.get(index);
            if (line.contains(MARKER)) {
                if (!suffixAfterMarker(line).isEmpty()) {
                    violations.add(new Violation(file, index + 1, RULE_MARKER_SUFFIX));
                } else if (!hasReasonAbove(lines, index)) {
                    violations.add(new Violation(file, index + 1, RULE_MARKER_REASON));
                }
            }
            if (isCommentLine(line)) {
                continue;
            }
            var matcher = CATCH_OPEN.matcher(line);
            if (matcher.find()) {
                var types = catchTypes(lines, index, matcher.end() - 1);
                if (BROAD_TYPE.matcher(types).find() && !hasMarkerAbove(lines, index)) {
                    violations.add(new Violation(file, index + 1, RULE_UNMARKED_BROAD_CATCH));
                }
            }
        }
        return violations;
    }

    /** The text after the recipe name; only blank means the plain form the recipe honours. */
    private static String suffixAfterMarker(String line) {
        var end = line.indexOf(MARKER) + MARKER.length();
        return line.substring(end).strip();
    }

    /** The marker carries its reason in the non-marker comment on the nearest preceding line. */
    private static boolean hasReasonAbove(List<String> lines, int markerLine) {
        for (var index = markerLine - 1; index >= 0; index--) {
            var candidate = lines.get(index).strip();
            if (candidate.isEmpty()) {
                continue;
            }
            return isCommentLine(candidate) && !candidate.contains(MARKER) && hasCommentText(candidate);
        }
        return false;
    }

    /** The text a comment line carries once its delimiter is stripped. */
    private static boolean hasCommentText(String comment) {
        var text = comment
                .replaceFirst("^//", "")
                .replaceFirst("^/\\*", "")
                .replaceFirst("^\\*", "")
                .replaceFirst("\\*/$", "")
                .strip();
        return !text.isEmpty();
    }

    /** A comment line carries no catch, so a mention of one in prose never trips the rule. */
    private static boolean isCommentLine(String line) {
        var stripped = line.strip();
        return stripped.startsWith("//") || stripped.startsWith("*") || stripped.startsWith("/*");
    }

    /** Reads from the opening parenthesis to its matching one, across lines. */
    private static String catchTypes(List<String> lines, int startLine, int openColumn) {
        var text = new StringBuilder();
        var depth = 0;
        for (var lineIndex = startLine; lineIndex < lines.size(); lineIndex++) {
            var line = lines.get(lineIndex);
            var from = lineIndex == startLine ? openColumn : 0;
            for (var column = from; column < line.length(); column++) {
                var character = line.charAt(column);
                if (character == '(') {
                    depth++;
                } else if (character == ')') {
                    depth--;
                }
                text.append(character);
                if (depth == 0) {
                    return text.toString();
                }
            }
            text.append('\n');
        }
        return text.toString();
    }

    /** The marker is the nearest preceding non-blank line, so a blank line between still counts. */
    private static boolean hasMarkerAbove(List<String> lines, int catchLine) {
        for (var index = catchLine - 1; index >= 0; index--) {
            var candidate = lines.get(index).strip();
            if (candidate.isEmpty()) {
                continue;
            }
            return candidate.contains(MARKER);
        }
        return false;
    }

    /** One rule break, named by file, line and rule. */
    private record Violation(Path file, int line, String rule) {
        @Override
        public String toString() {
            return file + ":" + line + ": " + rule;
        }
    }
}
