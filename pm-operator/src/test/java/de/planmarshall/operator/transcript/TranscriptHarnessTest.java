/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.transcript;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The pieces of the transcript harness on their own: the normalizer that keeps the diff readable,
 * the unified diff that shows a drift, and the scripted terminal that JLine reads from.
 */
@EnableGeneratorController
@DisplayName("transcript harness")
class TranscriptHarnessTest {

    @Nested
    @DisplayName("normalizer")
    class Normalizer {

        private final TranscriptNormalizer normalizer = new TranscriptNormalizer()
                            .replacing("/tmp/pm-1234/b", "<machine-root>");

        @Test
        @DisplayName("strips ANSI and OSC escapes")
        void stripsEscapes() {
            var word = Generators.letterStrings(3, 8).next();
            var buffer = "\u001B[1m" + word + "\u001B[0m \u001B]0;title\u0007plain";
            assertEquals(word + " plain", normalizer.normalize(buffer));
        }

        @Test
        @DisplayName("replaces instants, clock times, durations, process ids, and the machine root")
        void replacesTransientParts() {
            var buffer = "started 2026-10-05T10:00:00Z at 14:32 pid 42 from /tmp/pm-1234/b"
                                + " after 53 h 49 min, 12 min, and 3 d ago";
            assertEquals("started <timestamp> at <time> pid <pid> from <machine-root>"
                                + " after <duration>, <duration>, and <ago>",
                                normalizer.normalize(buffer));
        }

        @Test
        @DisplayName("replaces absolute last used date and time with ago placeholder")
        void replacesAbsoluteLastUsed() {
            var buffer = "paired 2 Jun from loopback   last used 8 Sep 14:32";
            assertEquals("paired 2 Jun from loopback   last used <ago>", normalizer.normalize(buffer));
        }

        @Test
        @DisplayName("replaces German absolute zuletzt benutzt date and time with ago placeholder")
        void replacesGermanAbsoluteLastUsed() {
            var buffer = "gekoppelt 2 Jun von loopback   zuletzt benutzt 8 Sep 14:32";
            assertEquals("gekoppelt 2 Jun von loopback   zuletzt benutzt <ago>", normalizer.normalize(buffer));
        }

        @Test
        @DisplayName("takes the last-used label from the catalogue of every locale")
        void lastUsedLabelsComeFromTheCatalogue() {
            assertEquals(Set.of("last used", "zuletzt benutzt"),
                                new HashSet<>(TranscriptNormalizer.lastUsedLabels()));
        }

        @Test
        @DisplayName("normalises line endings and trailing whitespace but keeps the layout")
        void keepsLayout() {
            var buffer = "first  \r\n  second\t\r\n";
            assertEquals("first\n  second\n", normalizer.normalize(buffer));
        }
    }

    @Nested
    @DisplayName("unified diff")
    class Diff {

        @Test
        @DisplayName("is empty for equal lines")
        void equal() {
            var s1 = Generators.letterStrings(2, 6).next();
            var s2 = Generators.letterStrings(2, 6).next();
            assertEquals("", UnifiedDiff.between("expected", List.of(s1, s2), "rendered", List.of(s1, s2)));
        }

        @Test
        @DisplayName("shows the removed and the added line with its place")
        void changed() {
            var diff = UnifiedDiff.between("expected", List.of("one", "two", "three"),
                                "rendered", List.of("one", "changed", "three"));
            assertAll(
                                () -> assertTrue(diff.startsWith("--- expected\n+++ rendered\n@@ -1,3 +1,3 @@\n"), diff),
                                () -> assertFalse(diff.contains("@@ @@"), diff),
                                () -> assertTrue(diff.contains("-two\n"), diff),
                                () -> assertTrue(diff.contains("+changed\n"), diff),
                                () -> assertTrue(diff.contains(" one\n"), diff));
        }
    }

    @Nested
    @DisplayName("recorded transcript")
    class RecordedTranscript {

        @TempDir
        Path recorded;

        @Test
        @DisplayName("a recording run writes the file and fails, because it compared nothing")
        void recordingNeverPasses() throws Exception {
            var fixture = recorded.resolve("new.transcript");
            var line = Generators.letterStrings(5, 12).next();
            var normalizer = new TranscriptNormalizer();

            var error = assertThrows(AssertionError.class,
                                () -> TranscriptAssert.assertMatches(fixture, line, normalizer, true));

            assertTrue(error.getMessage().contains("compared nothing"), error.getMessage());
            assertEquals(line + "\n", Files.readString(fixture));
            TranscriptAssert.assertMatches(fixture, line, normalizer, false);
        }

        @ParameterizedTest(name = "{0} instead of {1}")
        @CsvSource({"3 d,4 d", "12 min,13 min", "14:32,14:33", "5 min ago,6 min ago", "Mon 09:00,'12 Oct, 09:00'",
                            "2026-10-05T10:00:00Z,2026-10-05T10:00:01Z"})
        @DisplayName("a wrong time drifts where the clock is fixed, and only there")
        void wrongTimeDrifts(String wrong, String right) throws Exception {
            var fixture = Files.writeString(recorded.resolve("times.transcript"), "since " + right + "\n");
            var exact = new TranscriptNormalizer().keepingTimes();

            TranscriptAssert.assertMatches(fixture, "since " + right, exact, false);
            assertThrows(AssertionError.class,
                                () -> TranscriptAssert.assertMatches(fixture, "since " + wrong, exact, false));
            TranscriptAssert.assertMatches(fixture, "since " + wrong, new TranscriptNormalizer(), false);
        }

        @Test
        @DisplayName("a run on another day matches apart from its times: the age, the width of its column and the row break")
        void anotherDayMatchesApartFromTimes() throws Exception {
            var subject = Generators.letterStrings(5, 12).next();
            var days = Generators.integers(1, 99).next();
            var later = days + Generators.integers(100, 800).next();
            var hours = Generators.integers(1, 9).next();
            var recordedAge = days + " d " + hours + " h";
            var renderedAge = later + " d 1" + hours + " h";
            // The age column is as wide as its longest age, a row without an age is padded to it, and a
            // row that is wider than the terminal breaks at another word.
            var fixture = Files.writeString(recorded.resolve("needs.transcript"),
                                " 1 Review   epic    " + subject + " " + recordedAge + " epic findings\n relay-hardening\n"
                                                    + " 2 Clean up machine " + " ".repeat(subject.length() + 1 + recordedAge.length())
                                                    + " cleanup\n     plan  " + subject + " \u00b7 running \u00b7\n       " + recordedAge + "\n");
            var rendered = " 1 Review   epic    " + subject + " " + renderedAge + " epic\n findings relay-hardening\n"
                                + " 2 Clean up machine " + " ".repeat(subject.length() + 1 + renderedAge.length())
                                + " cleanup\n     plan  " + subject + " \u00b7 running \u00b7 " + renderedAge + "\n";
            var normalizer = new TranscriptNormalizer();

            TranscriptAssert.assertMatchesApartFromTimes(fixture, rendered, normalizer);
            assertThrows(AssertionError.class, () -> TranscriptAssert.assertMatches(fixture, rendered, normalizer, false));
        }

        @Test
        @DisplayName("a run on another day still fails on another word, and says where")
        void anotherWordFailsApartFromTimes() throws Exception {
            var subject = Generators.letterStrings(5, 12).next();
            var other = subject + Generators.letterStrings(1, 3).next();
            var fixture = Files.writeString(recorded.resolve("word.transcript"),
                                " 1 Review epic " + subject + " 64 d 8 h epic findings\n");
            var rendered = " 1 Review epic " + other + " 74 d 14 h epic findings\n";
            var normalizer = new TranscriptNormalizer();

            var error = assertThrows(AssertionError.class,
                                () -> TranscriptAssert.assertMatchesApartFromTimes(fixture, rendered, normalizer));

            assertAll(
                                () -> assertTrue(error.getMessage().contains("word.transcript"), error.getMessage()),
                                () -> assertTrue(error.getMessage().contains("recorded: 1 Review epic " + subject + " <duration>"),
                                                    error.getMessage()),
                                () -> assertTrue(error.getMessage().contains("rendered: 1 Review epic " + other + " <duration>"),
                                                    error.getMessage()));
        }

        @Test
        @DisplayName("fails with a readable diff when the rendered buffer drifts")
        void failsWithDiff() {
            Assumptions.assumeFalse(Boolean.getBoolean(TranscriptAssert.UPDATE_PROPERTY),
                                "recording mode is on");
            var error = assertThrows(AssertionError.class,
                                () -> TranscriptAssert.assertMatches("status", "runtime   not running\n"));
            assertAll(
                                () -> assertTrue(error.getMessage().contains("--- status.transcript"), error.getMessage()),
                                () -> assertTrue(error.getMessage().contains("-Runtime pm-mcpd"), error.getMessage()),
                                () -> assertTrue(error.getMessage().contains("+runtime   not running"), error.getMessage()));
        }
    }

    @Nested
    @DisplayName("scripted terminal")
    class ScriptedTerminal {

        @Test
        @DisplayName("feeds a typed line to a JLine line reader and echoes the prompt")
        void feedsLine() throws Exception {
            try (var driver = TerminalTestDriver.create()) {
                LineReader reader = LineReaderBuilder.builder().terminal(driver.terminal()).build();
                var line = Generators.letterStrings(3, 10).next();
                driver.typeLine(line);

                assertEquals(line, reader.readLine("pm › "));
                assertTrue(driver.render().contains("pm › " + line), driver.render());
            }
        }

        @Test
        @DisplayName("ends the stream when the dialogue reads past the script")
        void endsAfterScript() throws Exception {
            try (var driver = TerminalTestDriver.create()) {
                LineReader reader = LineReaderBuilder.builder().terminal(driver.terminal()).build();
                driver.endOfInput();

                assertThrows(EndOfFileException.class, () -> reader.readLine("pm › "));
            }
        }
    }
}
