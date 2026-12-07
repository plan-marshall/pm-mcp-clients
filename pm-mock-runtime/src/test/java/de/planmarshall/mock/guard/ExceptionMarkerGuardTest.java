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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Pattern;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Guards the exception-marker rule of the mock runtime's main sources: a kept
 * {@code cui-rewrite:disable InvalidExceptionUsageRecipe} marker must be the EXACT plain comment
 * (a prefix or suffix makes the OpenRewrite recipe rewrite the catch), it must carry its reason as a
 * non-marker comment on the nearest preceding non-blank line, and no {@code catch} of
 * {@code Throwable}, {@code Error}, {@code RuntimeException} or {@code Exception} — alone, in a
 * multi-catch, or across a line break — may appear without one.
 * <p>
 * The exact plain form is not a style choice: a {@code -Ppre-commit} run rewrites a marker that
 * carries a reason on the same comment, so the reason travels above it. The scan reads every main
 * Java source root of the module (excluding {@code target/}), which ADR 002 allows, and never
 * {@code doc/}. It masks string, char and text-block literals and both comment forms before it
 * looks for a catch, so a {@code catch} in a
 * literal or a comment never trips the rule and a catch after a block comment is still seen; then it
 * matches every {@code catch (...)} across the source and keeps its line number. A broad type is
 * matched inside the parentheses only, so a subclass such as {@code ScenarioValidationException} is
 * not a broad catch. The number of kept markers is not fixed here; each one must carry its reason.
 */
@DisplayName("exception-marker guard")
class ExceptionMarkerGuardTest {

    /** All main source roots of the module, relative to the module working directory. */
    private static final List<Path> MAIN_SOURCE_ROOTS = List.of(Path.of("src/main/java"));

    /** The positive and negative controls of the rules. */
    private static final Path FIXTURES = Path.of("src/test/resources/guard");

    /** The recipe name that opens a suppression marker. */
    private static final String MARKER = "cui-rewrite:disable InvalidExceptionUsageRecipe";

    /** The one comment that the recipe honours. */
    private static final String PLAIN_MARKER = "// " + MARKER;

    /** The rule an exact plain marker without a reason on the line above trips. */
    private static final String RULE_MARKER_REASON = "marker-without-reason";

    /** The rule a marker with a prefix or suffix trips: the recipe does not honour it. */
    private static final String RULE_MARKER_FORM = "marker-not-the-exact-plain-comment";

    /** The rule a broad catch without a preceding marker trips. */
    private static final String RULE_UNMARKED_BROAD_CATCH = "unmarked-broad-catch";

    /** A catch clause; {@code \s} matches the line break between {@code catch} and its type list. */
    private static final Pattern CATCH_OPEN = Pattern.compile("\\bcatch\\s*\\(");

    /** A catch of a broad type, not a subclass whose name merely ends in {@code Exception} or {@code Error}. */
    private static final Pattern BROAD_TYPE = Pattern.compile(
            "(?<![\\w$])(Throwable|Error|RuntimeException|Exception)(?![\\w$])");

    /** Any Unicode letter or digit: a reason is real text of any script, not punctuation alone. */
    private static final Pattern REASON_TEXT = Pattern.compile("[\\p{L}\\p{N}]");

    @Nested
    @DisplayName("the main sources")
    class MainSources {

        @Test
        @DisplayName("every marker is plain with a reason above, and every broad catch is marked")
        void treeIsClean() throws Exception {
            assertEquals(List.of(), scan(MAIN_SOURCE_ROOTS),
                    "a marker lacks a reason above it, is not the exact plain comment, or a broad catch lacks a marker");
        }

        @Test
        @DisplayName("the scan reaches every main source root and its production sources")
        void scanReachesTheSources() throws Exception {
            var expectedRoots = discoveredMainSourceRoots();
            var names = new ArrayList<String>();
            for (var root : MAIN_SOURCE_ROOTS) {
                var files = filesUnder(root);
                assertFalse(files.isEmpty(), () -> "expected at least one source file under " + root);
                files.stream().map(path -> path.getFileName().toString()).forEach(names::add);
            }

            assertAll(
                    () -> assertEquals(MAIN_SOURCE_ROOTS, expectedRoots,
                            "every main source root of the module is scanned"),
                    () -> assertTrue(names.contains("MockRuntimeEngine.java"), "the scan reaches the engine"),
                    () -> assertTrue(names.contains("MockHttpServer.java"), "the scan reaches the HTTP server"),
                    () -> assertTrue(names.contains("ScenarioLoader.java"), "the scan reaches the loader"));
        }
    }

    @Nested
    @DisplayName("a plain marker without a reason above")
    class MarkerWithoutReason {

        @ParameterizedTest(name = "trips on {0} at line {1}")
        @CsvSource({"marker-without-reason.txt, 5", "marker-empty-block-reason.txt, 7",
                "marker-punctuation-reason.txt, 6"})
        @DisplayName("trips the rule at its own line")
        void trips(String fixture, int line) throws Exception {
            var violations = scan(FIXTURES.resolve(fixture));

            assertAll(
                    () -> assertEquals(1, violations.size(), () -> "expected one violation: " + violations),
                    () -> assertEquals(RULE_MARKER_REASON, violations.getFirst().rule()),
                    () -> assertEquals(line, violations.getFirst().line(), "the marker's own line"));
        }
    }

    @Nested
    @DisplayName("a marker that is not the exact plain comment")
    class MarkerForm {

        @ParameterizedTest(name = "trips on {0} at line {1}")
        @CsvSource({"marker-with-suffix.txt, 6", "marker-with-prefix.txt, 6", "marker-trailing.txt, 4"})
        @DisplayName("trips the rule even with a reason above, because the recipe rewrites it")
        void trips(String fixture, int line) throws Exception {
            var violations = scan(FIXTURES.resolve(fixture));

            assertAll(
                    () -> assertEquals(1, violations.size(), () -> "expected one violation: " + violations),
                    () -> assertEquals(RULE_MARKER_FORM, violations.getFirst().rule()),
                    () -> assertEquals(line, violations.getFirst().line(), "the marker's own line"));
        }
    }

    @Nested
    @DisplayName("a broad catch without a marker")
    class BroadCatchWithoutMarker {

        @ParameterizedTest(name = "trips on {0}")
        @ValueSource(strings = {"catch-without-marker.txt", "catch-with-multicatch-exception.txt",
                "catch-runtime-exception.txt", "catch-throwable.txt", "catch-error.txt",
                "catch-multiline.txt", "catch-after-block-comment.txt"})
        @DisplayName("trips the rule for every broad-catch shape")
        void trips(String fixture) throws Exception {
            var violations = scan(FIXTURES.resolve(fixture));

            assertAll(
                    () -> assertEquals(1, violations.size(), () -> "expected one violation: " + violations),
                    () -> assertEquals(RULE_UNMARKED_BROAD_CATCH, violations.getFirst().rule()),
                    () -> assertEquals(5, violations.getFirst().line(), "the catch sits on line 5"));
        }
    }

    @Nested
    @DisplayName("the negative controls")
    class NegativeControl {

        @Test
        @DisplayName("stays silent on a plain marker with a reason above and a specific-type catch")
        void staysSilentOnMarks() throws Exception {
            assertEquals(List.of(), scan(FIXTURES.resolve("clean.txt")),
                    "a plain marker with a reason above and a specific-type catch must pass");
        }

        @Test
        @DisplayName("stays silent on a catch inside a string literal")
        void staysSilentOnLiteral() throws Exception {
            assertEquals(List.of(), scan(FIXTURES.resolve("catch-in-literal.txt")),
                    "a catch inside a string literal is not a catch");
        }

        @Test
        @DisplayName("stays silent on a marker whose reason uses non-ASCII letters only")
        void staysSilentOnNonAsciiReason() throws Exception {
            assertEquals(List.of(), scan(FIXTURES.resolve("marker-non-ascii-reason.txt")),
                    "a non-ASCII reason still carries real text");
        }
    }

    private static List<Violation> scan(List<Path> roots) throws IOException {
        var violations = new ArrayList<Violation>();
        for (var root : roots) {
            violations.addAll(scan(root));
        }
        return violations;
    }

    private static List<Path> discoveredMainSourceRoots() throws IOException {
        var roots = new LinkedHashSet<Path>();
        var mainDir = Path.of("src/main");
        if (Files.isDirectory(mainDir)) {
            try (var children = Files.list(mainDir)) {
                for (var child : children.filter(Files::isDirectory).sorted(Comparator.naturalOrder()).toList()) {
                    if (containsJavaSources(child)) {
                        roots.add(child);
                    }
                }
            }
        }
        return List.copyOf(roots);
    }

    private static boolean containsJavaSources(Path root) throws IOException {
        try (var walk = Files.walk(root)) {
            return walk.filter(Files::isRegularFile)
                    .anyMatch(path -> path.getFileName().toString().endsWith(".java"));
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
        var text = Files.readString(file, StandardCharsets.UTF_8);
        var lines = text.lines().toList();
        var violations = new ArrayList<Violation>(markerViolations(file, lines));
        var masked = maskNonCode(text);
        var matcher = CATCH_OPEN.matcher(masked);
        while (matcher.find()) {
            var open = matcher.end() - 1;
            var types = masked.substring(open, matchingParen(masked, open) + 1);
            var catchLine = lineNumber(text, matcher.start());
            if (BROAD_TYPE.matcher(types).find() && !hasMarkerAbove(lines, catchLine - 1)) {
                violations.add(new Violation(file, catchLine, RULE_UNMARKED_BROAD_CATCH));
            }
        }
        return violations;
    }

    private static List<Violation> markerViolations(Path file, List<String> lines) {
        var violations = new ArrayList<Violation>();
        for (var index = 0; index < lines.size(); index++) {
            if (!lines.get(index).contains(MARKER)) {
                continue;
            }
            if (!PLAIN_MARKER.equals(lines.get(index).strip())) {
                violations.add(new Violation(file, index + 1, RULE_MARKER_FORM));
            } else if (!hasReasonAbove(lines, index)) {
                violations.add(new Violation(file, index + 1, RULE_MARKER_REASON));
            }
        }
        return violations;
    }

    /** The marker carries its reason in a non-marker comment with real text on the preceding line. */
    private static boolean hasReasonAbove(List<String> lines, int markerLine) {
        for (var index = markerLine - 1; index >= 0; index--) {
            var candidate = lines.get(index).strip();
            if (candidate.isEmpty()) {
                continue;
            }
            var comment = commentText(candidate);
            return comment != null && !comment.contains(MARKER) && REASON_TEXT.matcher(comment).find();
        }
        return false;
    }

    /** The text a comment line carries, or {@code null} when the line is no comment. */
    private static String commentText(String stripped) {
        if (stripped.startsWith("//")) {
            return stripped.substring(2).strip();
        }
        if (stripped.startsWith("/*")) {
            return stripped.replaceFirst("^/\\*", "").replaceFirst("\\*/$", "").strip();
        }
        if (stripped.startsWith("*")) {
            return stripped.replaceFirst("^\\*", "").strip();
        }
        return null;
    }

    /** The marker is the nearest preceding non-blank line, and it is the exact plain comment. */
    private static boolean hasMarkerAbove(List<String> lines, int catchLine) {
        for (var index = catchLine - 1; index >= 0; index--) {
            var candidate = lines.get(index).strip();
            if (candidate.isEmpty()) {
                continue;
            }
            return PLAIN_MARKER.equals(candidate);
        }
        return false;
    }

    /** Masks comments, string/char literals and text blocks, keeping offsets and newlines. */
    private static String maskNonCode(String text) {
        var masked = new StringBuilder(text.length());
        var index = 0;
        while (index < text.length()) {
            var character = text.charAt(index);
            if (character == '/' && index + 1 < text.length() && text.charAt(index + 1) == '/') {
                index = maskUntilNewline(text, index, masked);
            } else if (character == '/' && index + 1 < text.length() && text.charAt(index + 1) == '*') {
                index = maskBlockComment(text, index, masked);
            } else if (character == '"' && index + 2 < text.length() && text.charAt(index + 1) == '"'
                    && text.charAt(index + 2) == '"') {
                index = maskTextBlock(text, index, masked);
            } else if (character == '"' || character == '\'') {
                index = maskLiteral(text, index, character, masked);
            } else {
                masked.append(character);
                index++;
            }
        }
        return masked.toString();
    }

    private static int maskUntilNewline(String text, int index, StringBuilder masked) {
        while (index < text.length() && text.charAt(index) != '\n') {
            masked.append(' ');
            index++;
        }
        return index;
    }

    private static int maskBlockComment(String text, int index, StringBuilder masked) {
        masked.append(' ').append(' ');
        index += 2;
        while (index < text.length()
                && !(text.charAt(index) == '*' && index + 1 < text.length() && text.charAt(index + 1) == '/')) {
            masked.append(text.charAt(index) == '\n' ? '\n' : ' ');
            index++;
        }
        if (index < text.length()) {
            masked.append(' ').append(' ');
            index += 2;
        }
        return index;
    }

    private static int maskTextBlock(String text, int index, StringBuilder masked) {
        masked.append("   ");
        index += 3;
        while (index < text.length()) {
            if (text.charAt(index) == '"' && index + 2 < text.length() && text.charAt(index + 1) == '"'
                    && text.charAt(index + 2) == '"') {
                masked.append("   ");
                return index + 3;
            }
            masked.append(text.charAt(index) == '\n' ? '\n' : ' ');
            index++;
        }
        return index;
    }

    private static int maskLiteral(String text, int index, char delimiter, StringBuilder masked) {
        masked.append(' ');
        index++;
        while (index < text.length()) {
            var character = text.charAt(index);
            if (character == '\\' && index + 1 < text.length()) {
                masked.append(' ').append(' ');
                index += 2;
                continue;
            }
            if (character == delimiter) {
                masked.append(' ');
                return index + 1;
            }
            masked.append(character == '\n' ? '\n' : ' ');
            index++;
        }
        return index;
    }

    private static int matchingParen(String masked, int open) {
        var depth = 0;
        for (var index = open; index < masked.length(); index++) {
            var character = masked.charAt(index);
            if (character == '(') {
                depth++;
            } else if (character == ')') {
                depth--;
                if (depth == 0) {
                    return index;
                }
            }
        }
        return masked.length() - 1;
    }

    private static int lineNumber(String text, int offset) {
        var line = 1;
        for (var index = 0; index < offset && index < text.length(); index++) {
            if (text.charAt(index) == '\n') {
                line++;
            }
        }
        return line;
    }

    /** One rule break, named by file, line and rule. */
    private record Violation(Path file, int line, String rule) {
        @Override
        public String toString() {
            return file + ":" + line + ":" + rule;
        }
    }
}
