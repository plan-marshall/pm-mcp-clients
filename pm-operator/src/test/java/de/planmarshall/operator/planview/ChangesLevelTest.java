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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import de.planmarshall.api.changes.PlanChangeFile;
import de.planmarshall.api.changes.PlanChangesAnswer;
import de.planmarshall.api.overview.ChangeSize;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiRow;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("ChangesLevel")
class ChangesLevelTest {

    /** The escape, the line separator and a bidi override a worker or the project could plant. */
    private static final String ESCAPE = "\u001b[2J";
    private static final String LINE_SEPARATOR = "\u2028";
    private static final String BIDI_OVERRIDE = "\u202e";

    private static final String LIST = "{\"plan_id\":\"fix-relay\",\"state\":\"captured\","
                        + "\"head\":\"9f3c2ab41d7e\",\"base_ref\":\"main\",\"files\":["
                        + "{\"path\":\"pm-relay/src/main/java/de/planmarshall/relay/Transport.java\","
                        + "\"status\":\"modified\",\"added\":48,\"removed\":12,\"binary\":false,\"unplanned\":false},"
                        + "{\"path\":\"pm-relay/src/test/java/de/planmarshall/relay/TransportTest.java\","
                        + "\"status\":\"added\",\"added\":96,\"removed\":0,\"binary\":false,\"unplanned\":false},"
                        + "{\"path\":\"pm-relay/src/main/java/de/planmarshall/relay/Frame.java\","
                        + "\"renamed_from\":\"pm-relay/src/main/java/de/planmarshall/relay/Packet.java\","
                        + "\"status\":\"renamed\",\"added\":3,\"removed\":3,\"binary\":false,\"unplanned\":false},"
                        + "{\"path\":\"doc/resources/relay.png\",\"status\":\"modified\",\"added\":0,\"removed\":0,"
                        + "\"binary\":true,\"unplanned\":true}]}";

    private static final String PATH = "pm-mcp-clients \u203a Fix Relay Transport";
    private static final int WIDTH = 80;

    private static final String NOT_CAPTURED = "{\"plan_id\":\"fix-relay\",\"state\":\"not_captured\"}";

    private static final String UNAVAILABLE = "{\"plan_id\":\"fix-relay\",\"state\":\"unavailable\","
                        + "\"reason\":\"the captured commit 4c1d7e0 is no longer in the repository\"}";

    private static final String FILE = "{\"path\":\"pm-relay/src/main/java/de/planmarshall/relay/Frame.java\","
                        + "\"hunks\":[{\"old_start\":20,\"old_len\":2,\"new_start\":20,\"new_len\":2,\"lines\":["
                        + "{\"kind\":\"context\",\"text\":\"    private final String name;\"},"
                        + "{\"kind\":\"removed\",\"text\":\"    // the packet \\u2028name\"},"
                        + "{\"kind\":\"added\",\"text\":\"\\u001b[2J    // the frame \\u202ename\"}]}],"
                        + "\"binary\":false,\"truncated\":false}";

    private static final String CUT_FILE = "{\"path\":\"pm-relay/src/main/java/de/planmarshall/relay/Frame.java\","
                        + "\"hunks\":[{\"old_start\":20,\"old_len\":1,\"new_start\":20,\"new_len\":1,\"lines\":["
                        + "{\"kind\":\"context\",\"text\":\"    private final String name;\"}]}],"
                        + "\"binary\":false,\"truncated\":true,\"lines_omitted\":120}";

    private static ChangesLevel level() throws Exception {
        return new ChangesLevel("fix-relay", PATH, PlanChangesAnswer.fromJson(LIST), new ChangeSize(4, 147, 15, 1), false);
    }

    private static String text(ChangesLevel level) {
        return level.rows("en", WIDTH).stream().map(TuiRow::line).collect(Collectors.joining("\n"));
    }

    @Nested
    @DisplayName("The key-driven open")
    class TheKeyDrivenOpen {

        @Test
        @DisplayName("a capture between the file read and showFile keeps the older hunks out")
        void aCaptureOvertakesTheRead() throws Exception {
            var level = level();
            var answerReadAgainst = level.answer();
            var stale = PlanChangeFile.fromJson(FILE);

            // The capture lands after the file read was started, before the key applies it.
            level.update(PlanChangesAnswer.fromJson(LIST), PlanChangeSizes.Probe.NOT_LANDED);

            var applied = level.showFile(stale, answerReadAgainst);
            var openPath = level.openFilePath();
            var rows = text(level);
            var appliedByTheCurrentList = level.showFile(stale, level.answer());

            assertAll(
                                () -> assertFalse(applied, "the older read is not applied"),
                                () -> assertNull(openPath, "no file is open on a stale read"),
                                () -> assertFalse(rows.contains("@@"), "no hunks of a stale read: " + rows),
                                () -> assertTrue(appliedByTheCurrentList, "the list that is current accepts it"));
        }
    }

    @Nested
    @DisplayName("The list")
    class TheList {

        @Test
        @DisplayName("the path is the plan's own, and the line above the list has the capture and the figures (CR2-110)")
        void pathAndHeadLine() throws Exception {
            var level = level();

            assertAll(
                                () -> assertEquals(PATH + " \u203a changes", level.breadcrumb("en")),
                                () -> assertEquals(PATH + " \u203a \u00c4nderungen", level.breadcrumb("de")),
                                () -> assertEquals("at 9f3c2ab \u00b7 4 files \u00b7 +147 \u221215 \u00b7 1 unplanned",
                                                    level.headLine("en")),
                                () -> assertEquals("bei 9f3c2ab \u00b7 4 Dateien \u00b7 +147 \u221215 \u00b7 1 ungeplant",
                                                    level.headLine("de")));
        }

        @Test
        @DisplayName("without a size of change the line above the list ends at the capture")
        void headLineWithoutSize() throws Exception {
            var level = new ChangesLevel("fix-relay", PATH, PlanChangesAnswer.fromJson(LIST), null, false);

            assertEquals("at 9f3c2ab", level.headLine("en"));
        }

        @Test
        @DisplayName("the figures of every row end at one place and no path is cut where the line has room (CR2-349)")
        void rows() throws Exception {
            var folder = "pm-relay/src/main/java/de/planmarshall/relay/";
            var renamed = folder + "Frame.java \u2190 " + folder + "Packet.java";

            assertEquals(List.of(
                                                    "M  " + padded(folder + "Transport.java", renamed) + "  +48 \u221212",
                                                    "A  " + padded("pm-relay/src/test/java/de/planmarshall/relay/TransportTest.java", renamed) + "  +96    ",
                                                    "R  " + renamed + "   +3  \u22123",
                                                    "B  " + padded("doc/resources/relay.png", renamed) + "   binary  unplanned"),
                                level().rows("en", 160).stream().map(TuiRow::line).toList());
        }

        private static String padded(String path, String widest) {
            return path + " ".repeat(widest.length() - path.length());
        }

        @ParameterizedTest(name = "{0} at {1} columns")
        @CsvSource({"en, 60, unplanned", "en, 80, unplanned", "de, 60, ungeplant", "de, 80, ungeplant"})
        @DisplayName("a narrow line takes the path back in its folders, never the figures or the mark (CR2-106)")
        void narrowRows(String locale, int columns, String unplanned) throws Exception {
            var list = LIST.replace("\"removed\":12,\"binary\":false,\"unplanned\":false", "\"removed\":12,\"binary\":false,\"unplanned\":true");
            var level = new ChangesLevel("fix-relay", PATH, PlanChangesAnswer.fromJson(list), null, false);

            var rows = level.rows(locale, columns).stream().map(TuiRow::line).toList();

            assertAll(
                                () -> assertTrue(rows.stream().allMatch(row -> TuiLayout.displayWidth(row) <= columns - 3),
                                                    rows.toString()),
                                () -> assertTrue(rows.getFirst().startsWith("M  pm-relay/"), rows.getFirst()),
                                () -> assertTrue(rows.getFirst().contains("\u2026/Transport.java  +48 \u221212  " + unplanned),
                                                    rows.getFirst()),
                                () -> assertTrue(rows.get(3).endsWith("  " + unplanned), rows.get(3)));
        }

        @ParameterizedTest(name = "{0} at {1} columns")
        @CsvSource({"en, 60, binary  unplanned", "de, 60, bin\u00e4r  ungeplant", "en, 80, binary  unplanned"})
        @DisplayName("in the ASCII table a row is measured as it is written, so its figures stay (CR2-106)")
        void narrowRowsInAscii(String locale, int columns, String last) throws Exception {
            var level = new ChangesLevel("fix-relay", PATH, PlanChangesAnswer.fromJson(LIST), null, true);

            var rows = level.rows(locale, columns).stream().map(row -> Glyphs.ascii(row.line())).toList();

            assertAll(
                                () -> assertTrue(rows.stream().allMatch(row -> TuiLayout.displayWidth(row) <= columns - 3), rows.toString()),
                                () -> assertTrue(rows.getFirst().contains("Transport.java  +48 -12"), rows.getFirst()),
                                () -> assertTrue(rows.get(2).endsWith("  +3  -3"), rows.get(2)),
                                () -> assertTrue(rows.get(3).endsWith(Glyphs.ascii(last)), rows.get(3)));
        }

        @Test
        @DisplayName("the printed rows have the figures first, so the whole path behind them can be copied (CR2-349)")
        void printedRows() throws Exception {
            var folder = "pm-relay/src/main/java/de/planmarshall/relay/";

            assertEquals(List.of(
                                                    "M  +48 \u221212  " + folder + "Transport.java",
                                                    "A  +96      pm-relay/src/test/java/de/planmarshall/relay/TransportTest.java",
                                                    "R   +3  \u22123  " + folder + "Frame.java \u2190 " + folder + "Packet.java",
                                                    "B   binary  doc/resources/relay.png  unplanned"),
                                level().printableRows("en").stream().map(TuiRow::line).toList());
        }

        @Test
        @DisplayName("a binary file's printed row keeps its unplanned mark")
        void printsABinaryUnplannedRow() throws Exception {
            var row = level().printableFileRowOf("doc/resources/relay.png", "en");

            assertAll(
                                () -> assertNotNull(row, "the list holds the binary file"),
                                () -> assertTrue(row.line().contains("binary"), row.line()),
                                () -> assertTrue(row.line().contains("unplanned"), row.line()));
        }

        @Test
        @DisplayName("only a file with hunks opens, never a binary one")
        void opens() throws Exception {
            var level = level();

            assertAll(
                                () -> assertEquals("pm-relay/src/main/java/de/planmarshall/relay/Transport.java",
                                                    level.fileOf(ChangesLevel.FILE_PREFIX
                                                                        + "pm-relay/src/main/java/de/planmarshall/relay/Transport.java")),
                                () -> assertNull(level.fileOf(ChangesLevel.FILE_PREFIX + "doc/resources/relay.png"),
                                                    "a binary file answers no lines"),
                                () -> assertNull(level.fileOf("summary:plan")));
        }
    }

    @Nested
    @DisplayName("A file")
    class AFile {

        @Test
        @DisplayName("its hunks open below its row, with their header and their markers")
        void hunks() throws Exception {
            var level = level();

            assertTrue(level.showFile(PlanChangeFile.fromJson(FILE), level.answer()));
            var text = text(level);

            assertAll(
                                () -> assertTrue(level.hasOpenFile()),
                                () -> assertTrue(text.contains("@@ -20,2 +20,2 @@"), text),
                                () -> assertTrue(text.contains("\u2212    // the packet  name"), text),
                                () -> assertTrue(text.contains("+    // the frame name"), text),
                                () -> assertTrue(text.contains("     private final String name;"), text),
                                () -> assertEquals(4 + 4, level.rows("en", WIDTH).size(), "the list, plus the file's four lines"));
        }

        @Test
        @DisplayName("a cut file says how many lines the runtime left out")
        void truncated() throws Exception {
            var level = level();

            assertTrue(level.showFile(PlanChangeFile.fromJson(CUT_FILE), level.answer()));
            var text = text(level);

            assertAll(
                                () -> assertTrue(text.contains("120 more lines not shown"), text),
                                () -> assertTrue(text.contains("@@ -20,1 +20,1 @@"), text));
        }

        @Test
        @DisplayName("closing the file leaves the list")
        void closes() throws Exception {
            var level = level();
            level.showFile(PlanChangeFile.fromJson(FILE), level.answer());

            assertAll(
                                () -> assertTrue(level.closeFile()),
                                () -> assertFalse(level.closeFile(), "there is nothing left to close"),
                                () -> assertEquals(4, level.rows("en", WIDTH).size()));
        }

        @Test
        @DisplayName("a file the list does not name opens nothing")
        void refusesAnUnknownPath() throws Exception {
            var level = level();
            var elsewhere = FILE.replace("relay/Frame.java", "relay/Nowhere.java");

            assertAll(
                                () -> assertFalse(level.showFile(PlanChangeFile.fromJson(elsewhere), level.answer())),
                                () -> assertEquals(4, level.rows("en", WIDTH).size()));
        }

        @Test
        @DisplayName("the printed section is the file's row and its hunks, never the whole list")
        void openFilePrintableRows() throws Exception {
            var level = level();
            level.showFile(PlanChangeFile.fromJson(FILE), level.answer());

            var rows = level.openFilePrintableRows("en");

            assertAll(
                                () -> assertEquals(5, rows.size()),
                                () -> assertTrue(rows.getFirst().line().startsWith("R  "), rows.getFirst().line()),
                                () -> assertTrue(rows.get(1).line().startsWith("@@"), rows.get(1).line()));
        }
    }

    @Nested
    @DisplayName("When there is nothing to list")
    class NothingToShow {

        @Test
        @DisplayName("not_captured prints its text, never an empty list")
        void notCaptured() throws Exception {
            var level = new ChangesLevel("fix-relay", PATH, PlanChangesAnswer.fromJson(NOT_CAPTURED), null, false);

            assertAll(
                                () -> assertEquals(1, level.rows("en", WIDTH).size()),
                                () -> assertEquals("No changes captured yet", level.rows("en", WIDTH).getFirst().line()),
                                () -> assertEquals("Noch keine \u00c4nderungen erfasst", level.rows("de", WIDTH).getFirst().line()),
                                () -> assertNull(level.headLine("en"), "a refusal has no head to name"));
        }

        @Test
        @DisplayName("unavailable prints its text, never an empty list")
        void unavailable() throws Exception {
            var level = new ChangesLevel("fix-relay", PATH, PlanChangesAnswer.fromJson(UNAVAILABLE), null, false);

            assertAll(
                                () -> assertEquals(1, level.rows("en", WIDTH).size()),
                                () -> assertEquals("The changes are no longer in the repository",
                                                    level.rows("en", WIDTH).getFirst().line()),
                                () -> assertNull(level.headLine("en"), "a refusal has no head to name"));
        }
    }

    @Nested
    @DisplayName("Live")
    class Live {

        @Test
        @DisplayName("a new capture keeps an open file whose row did not change, and names the new head and figures")
        void keepsAnUnchangedRow() throws Exception {
            var level = level();
            level.showFile(PlanChangeFile.fromJson(FILE), level.answer());
            var fresh = LIST.replace("\"head\":\"9f3c2ab41d7e\"", "\"head\":\"a1b2c3d4e5f6\"");
            var figures = new ChangeSize(4, 150, 15, 1);

            assertAll(
                                () -> assertFalse(level.update(PlanChangesAnswer.fromJson(fresh),
                                                                        PlanChangeSizes.Probe.of(figures)),
                                                    "the open file's row did not change"),
                                () -> assertTrue(level.hasOpenFile()),
                                () -> assertTrue(text(level).contains("@@ -20,2 +20,2 @@"), text(level)),
                                () -> assertTrue(level.headLine("en").contains("a1b2c3d"),
                                                    level.headLine("en")),
                                () -> assertTrue(level.headLine("en").contains("+150"),
                                                    "the figures are the capture's: " + level.headLine("en")));
        }

        @Test
        @DisplayName("a new capture whose row changed asks for the file again")
        void asksForAChangedRow() throws Exception {
            var level = level();
            level.showFile(PlanChangeFile.fromJson(FILE), level.answer());
            var fresh = LIST.replace("\"status\":\"renamed\",\"added\":3,\"removed\":3",
                                "\"status\":\"renamed\",\"added\":5,\"removed\":3");

            assertAll(
                                () -> assertTrue(level.update(PlanChangesAnswer.fromJson(fresh),
                                                                        PlanChangeSizes.Probe.NOT_LANDED),
                                                    "the open file's row changed"),
                                () -> assertFalse(level.hasOpenFile(), "the hunks wait for the read"),
                                () -> assertEquals(4, level.rows("en", WIDTH).size(), "the list is shown again"));
        }

        @Test
        @DisplayName("a read that did not land is asked for again on the next capture")
        void retriesAFailedRead() throws Exception {
            var level = level();
            level.showFile(PlanChangeFile.fromJson(FILE), level.answer());
            var changed = LIST.replace("\"status\":\"renamed\",\"added\":3,\"removed\":3",
                                "\"status\":\"renamed\",\"added\":5,\"removed\":3");
            assertTrue(level.update(PlanChangesAnswer.fromJson(changed), PlanChangeSizes.Probe.NOT_LANDED));
            // The read did not land: the hunks are still open, the row did not move.
            assertFalse(level.hasOpenFile());

            assertAll(
                                () -> assertTrue(level.update(PlanChangesAnswer.fromJson(changed),
                                                                        PlanChangeSizes.Probe.NOT_LANDED),
                                                    "a missing read is asked for again"),
                                () -> assertEquals("pm-relay/src/main/java/de/planmarshall/relay/Frame.java",
                                                    level.openFilePath()));
        }

        @Test
        @DisplayName("a figures read that did not land keeps the plan's last figures")
        void keepsTheFigures() throws Exception {
            var level = level();
            var fresh = LIST.replace("\"head\":\"9f3c2ab41d7e\"", "\"head\":\"a1b2c3d4e5f6\"");

            level.update(PlanChangesAnswer.fromJson(fresh), PlanChangeSizes.Probe.NOT_LANDED);

            assertAll(
                                () -> assertTrue(level.headLine("en").contains("4 files"),
                                                    level.headLine("en")),
                                () -> assertTrue(level.headLine("en").contains("+147"),
                                                    level.headLine("en")));
        }

        @Test
        @DisplayName("a figures read that landed without figures clears them")
        void clearsTheFigures() throws Exception {
            var level = level();
            var fresh = LIST.replace("\"head\":\"9f3c2ab41d7e\"", "\"head\":\"a1b2c3d4e5f6\"");

            level.update(PlanChangesAnswer.fromJson(fresh), PlanChangeSizes.Probe.of(null));

            assertAll(
                                () -> assertTrue(level.headLine("en").contains("a1b2c3d"),
                                                    level.headLine("en")),
                                () -> assertFalse(level.headLine("en").contains("+147"),
                                                    "a plan without figures shows the head alone: "
                                                                        + level.headLine("en")));
        }

        @Test
        @DisplayName("a capture that lapses shows the refusal's text, never the stale list")
        void refusalAfterACapture() throws Exception {
            var level = level();

            level.update(PlanChangesAnswer.fromJson(UNAVAILABLE), PlanChangeSizes.Probe.of(null));

            assertAll(
                                () -> assertEquals(1, level.rows("en", WIDTH).size()),
                                () -> assertEquals("The changes are no longer in the repository",
                                                    level.rows("en", WIDTH).getFirst().line()),
                                () -> assertNull(level.headLine("en")));
        }
    }

    @Nested
    @DisplayName("Untrusted text")
    class UntrustedText {

        @Test
        @DisplayName("a control sequence in a path is stripped")
        void inAPath() throws Exception {
            var planted = LIST.replace("relay/Transport.java",
                                "relay/\\u001B[2JTransport\\u2028.java");
            var level = new ChangesLevel("fix-relay", PATH, PlanChangesAnswer.fromJson(planted),
                                new ChangeSize(4, 147, 15, 1), false);

            var text = level.rows("en", 160).stream().map(TuiRow::line).collect(Collectors.joining("\n"));

            assertAll(
                                () -> assertFalse(text.contains(ESCAPE), text),
                                () -> assertFalse(text.contains(LINE_SEPARATOR), text),
                                () -> assertTrue(text.contains("relay/Transport .java"), text));
        }

        @Test
        @DisplayName("a control sequence and a bidi override in a line are stripped, and its indent stays")
        void inALine() throws Exception {
            var level = level();
            level.showFile(PlanChangeFile.fromJson(FILE), level.answer());

            var text = text(level);

            assertAll(
                                () -> assertFalse(text.contains(ESCAPE), text),
                                () -> assertFalse(text.contains(LINE_SEPARATOR), text),
                                () -> assertFalse(text.contains(BIDI_OVERRIDE), text),
                                () -> assertTrue(text.contains("+    // the frame name"), text));
        }
    }
}
