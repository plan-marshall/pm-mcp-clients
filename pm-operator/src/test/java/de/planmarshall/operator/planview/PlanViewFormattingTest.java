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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.Locale;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.process.LeafTask;
import de.planmarshall.api.process.ProcessTokens;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("PlanViewFormatting")
@EnableGeneratorController
class PlanViewFormattingTest {

    @Test
    @DisplayName("clean strips control sequences and line breaks")
    void clean() {
        assertAll(
                            () -> assertEquals("", PlanViewFormatting.clean(null)),
                            () -> assertEquals("plain", PlanViewFormatting.clean("\u001B[31mplain\u001B[0m")),
                            () -> assertEquals("a b", PlanViewFormatting.clean("a\nb")),
                            () -> assertEquals("x", PlanViewFormatting.clean("  x  "))
        );
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
                        other_lane | the planning lane this plan did not take | die Lane, die dieser Plan nicht nahm
                        merge_by_operator | you merge this plan yourself | du mergst diesen Plan selbst
                        no_code_delta | the plan changed no code | der Plan \u00e4nderte keinen Code
                        """)
    @DisplayName("a reason a part is not in the plan reads as the catalogue's words in English and German")
    void pruneReasonWords(String wire, String english, String german) {
        assertAll(
                            () -> assertEquals(english, PlanViewFormatting.pruneReason("en", wire)),
                            () -> assertEquals(german, PlanViewFormatting.pruneReason("de", wire)),
                            () -> assertEquals(english, PlanViewFormatting.pruneReason("en", "\u001B[33m" + wire + "\u001B[0m")));
    }

    @Test
    @DisplayName("a reason this client does not know keeps the runtime's text, and no reason reads as none")
    void pruneReasonUnknown() {
        var first = Generators.letterStrings(4, 9).next().toLowerCase(Locale.ROOT);
        var second = Generators.letterStrings(13, 17).next().toLowerCase(Locale.ROOT);

        assertAll(
                            () -> assertEquals(first + " " + second, PlanViewFormatting.pruneReason("en", first + "_" + second)),
                            () -> assertEquals(first + " " + second, PlanViewFormatting.pruneReason("de", first + "_" + second)),
                            () -> assertEquals("", PlanViewFormatting.pruneReason("en", null)),
                            () -> assertEquals("", PlanViewFormatting.pruneReason("en", "  ")));
    }

    @Test
    @DisplayName("Display.duration covers seconds, minutes, hours, days and zero")
    void duration() {
        assertAll(
                            () -> assertEquals("0 s", Display.duration("en", 0)),
                            () -> assertEquals("45 s", Display.duration("en", 45)),
                            () -> assertEquals("2 min", Display.duration("en", 120)),
                            () -> assertEquals("1 h 5 min", Display.duration("en", 3900)),
                            () -> assertEquals("2 d", Display.duration("en", 172_800)),
                            () -> assertEquals("2 T", Display.duration("de", 172_800))
        );
    }

    @Test
    @DisplayName("phase states map the closed runtime list and keep unknown values")
    void phaseStates() {
        assertAll(
                            () -> assertEquals("done", PlanViewFormatting.phaseState("en", "done")),
                            () -> assertEquals("running", PlanViewFormatting.phaseState("en", "running")),
                            () -> assertEquals("running", PlanViewFormatting.phaseState("en", null)),
                            () -> assertEquals("waiting for you", PlanViewFormatting.phaseState("en", "waiting")),
                            () -> assertEquals("waiting for you", PlanViewFormatting.phaseState("en", "waiting_for_you")),
                            () -> assertEquals("waiting for you",
                                                PlanViewFormatting.phaseState("en", "waiting_for_operator")),
                            () -> assertEquals("failed", PlanViewFormatting.phaseState("en", "failed")),
                            () -> assertEquals("planned", PlanViewFormatting.phaseState("en", "planned")),
                            () -> assertEquals("paused", PlanViewFormatting.phaseState("en", "paused")),
                            () -> assertEquals("held", PlanViewFormatting.phaseState("en", "held")),
                            () -> assertEquals("pausing after the phase", PlanViewFormatting.phaseState("en", "pausing")),
                            () -> assertEquals("custom", PlanViewFormatting.phaseState("en", "custom"))
        );
    }

    @Test
    @DisplayName("tokens show none yet, a floor, or a plain split")
    void tokens() {
        assertAll(
                            () -> assertEquals("none yet", PlanViewFormatting.tokens("en",
                                                new ProcessTokens(0, 0, 0, false, 0, 0, true, false))),
                            () -> assertTrue(PlanViewFormatting.tokens("en",
                                                new ProcessTokens(412000, 380000, 32000, true, 17, 15, false, false))
                                                .startsWith("\u2265")),
                            () -> assertEquals("12 k (11 k in \u00b7 1.0 k out)",
                                                PlanViewFormatting.tokens("en",
                                                                    new ProcessTokens(12000, 11000, 1000, false, 2, 2,
                                                                                        false, false)))
        );
    }

    @Test
    @DisplayName("a task line carries id, role, harness, model and attempt, never its state or duration")
    void taskLine() {
        var task = new LeafTask("TASK-003", "implement", "claude", "sonnet", 2, "running", null, 360, 48000, null, null);
        var line = PlanViewFormatting.taskLine("en", task);
        assertAll(
                            () -> assertTrue(line.contains("TASK-003")),
                            () -> assertTrue(line.contains("implement")),
                            () -> assertTrue(line.contains("claude sonnet")),
                            () -> assertTrue(line.contains("attempt 2")),
                            () -> assertFalse(line.contains("running"), line),
                            () -> assertFalse(line.contains("6 min"), line)
        );
        assertEquals("TASK-1 \u00b7 implement \u00b7 agent default \u00b7 attempt 1",
                            PlanViewFormatting.taskLine("en",
                                                new LeafTask("TASK-1", "implement", null, null, 1, "planned", null, 0,
                                                                    0, null, null)));
    }

    @Test
    @DisplayName("off track names the signal with or without a measured value")
    void offTrack() {
        var measured = PlanViewFormatting.offTrack("en", "repeating", "show", 5, 5);
        var unmeasured = PlanViewFormatting.offTrack("en", "no_progress", "yield", null, null);
        var defaultAction = PlanViewFormatting.offTrack("en", "repeating", null, 1, 2);
        assertAll(
                            () -> assertTrue(measured.contains("repeating"), measured),
                            () -> assertTrue(measured.contains("5 of 5"), measured),
                            () -> assertTrue(measured.contains("shown"), measured),
                            () -> assertTrue(unmeasured.contains("no progress"), unmeasured),
                            () -> assertTrue(unmeasured.contains("yielded"), unmeasured),
                            () -> assertTrue(defaultAction.contains("shown"), defaultAction)
        );
    }

    @Test
    @DisplayName("a signal names its closed-list value and falls back to the raw value")
    void signals() {
        assertAll(
                            () -> assertEquals("repeating", PlanViewFormatting.signal("en", "repeating")),
                            () -> assertEquals("edit churn", PlanViewFormatting.signal("en", "edit_churn")),
                            () -> assertEquals("wiederholte \u00c4nderung", PlanViewFormatting.signal("de", "edit_churn")),
                            () -> assertEquals("failing again", PlanViewFormatting.signal("en", "failing_again")),
                            () -> assertEquals("agent started", PlanViewFormatting.signal("en", "agent_started")),
                            () -> assertEquals("custom", PlanViewFormatting.signal("en", "custom")),
                            () -> assertEquals("", PlanViewFormatting.signal("en", null)),
                            () -> assertEquals("", PlanViewFormatting.action("en", null))
        );
    }

    @Test
    @DisplayName("a plan is labelled by its title, with the id in brackets only where titles are shared")
    void planLabelUsesTitleAndOnlyDisambiguatesSharedTitles() {
        assertAll(
                            () -> assertEquals("Fix Relay Transport",
                                                PlanViewFormatting.planLabel("Fix Relay Transport", "fix-relay", false)),
                            () -> assertEquals("Fix Relay Transport [fix-relay]",
                                                PlanViewFormatting.planLabel("Fix Relay Transport", "fix-relay", true)),
                            () -> assertEquals("fix-relay",
                                                PlanViewFormatting.planLabel(null, "fix-relay", false)),
                            () -> assertEquals("fix-relay",
                                                PlanViewFormatting.planLabel("  ", "fix-relay", true)));
    }

    @Test
    @DisplayName("a task's and a job's status and outcome are catalogue words, never wire tokens")
    void taskAndJobWords() {
        assertAll(
                            () -> assertEquals("done", PlanViewFormatting.taskStatus("en", "done")),
                            () -> assertEquals("fertig", PlanViewFormatting.taskStatus("de", "done")),
                            () -> assertEquals("l\u00e4uft", PlanViewFormatting.taskStatus("de", "running")),
                            () -> assertEquals("Erfolg", PlanViewFormatting.taskOutcome("de", "success")),
                            () -> assertEquals("Fehlschlag", PlanViewFormatting.taskOutcome("de", "failure")),
                            () -> assertEquals("Fehlschlag", PlanViewFormatting.jobOutcome("de", "failure")),
                            () -> assertEquals("unbekannt", PlanViewFormatting.taskStatus("de", "submitted")),
                            () -> assertEquals("keine", PlanViewFormatting.taskOutcome("de", null))
        );
        assertEquals("TASK-1 \u00b7 implement \u00b7 agent default \u00b7 Versuch 1",
                            PlanViewFormatting.taskLine("de",
                                                new LeafTask("TASK-1", "implement", null, null, 1, "done", "success",
                                                                    0, 0, null, null)));
    }
}
