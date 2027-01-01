/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.overview;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.chat.ChatSubject;
import de.planmarshall.api.chat.ChatSubjectKind;
import de.planmarshall.api.chat.MessageText;
import de.planmarshall.api.chat.QueuedRevision;
import de.planmarshall.api.overview.ActiveEpicSummary;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.AlongsideLanding;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiRow;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@EnableGeneratorController
@DisplayName("ProjectWorkLevel")
class ProjectWorkLevelTest {

    private final Instant baseInstant = Instant.parse("2026-10-20T12:00:00Z");
    private final Clock clock = Clock.fixed(baseInstant, ZoneOffset.UTC);

    @Test
    @DisplayName("the pull request stands in the details before the times, so a long German line keeps it (CR2-338)")
    void pullRequestBeforeTheTimes() {
        int number = Generators.integers(100, 999).next();
        var plan = new ActivePlanSummary("pln-1", "Plan One", "execute", "running", null,
                            baseInstant.minusSeconds(6_200_000), baseInstant.minusSeconds(6_300_000), 2, 3, "epic-1",
                            "Relay Hardening", number, null, "repeating", null, null, null, null, null, null, null, false);
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(plan), List.of(), List.of(), null);

        var details = new ProjectWorkLevel(detail, false).rows("de", clock, false).getFirst().details();

        assertTrue(details.startsWith("2 von 3 Aufgaben \u00b7 #" + number), details);
    }

    @Test
    @DisplayName("a landing row names its kind only once at 80 columns (CR2-076)")
    void landingRowNamesKindOnce() {
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(), List.of(),
                            List.of(new AlongsideLanding("remediation.ci-failure", "failed", null, "unit",
                                                "landing_failed")),
                            null);

        var rows = new ProjectWorkLevel(detail, false).rows("en", clock, false);
        var landing = rows.stream().filter(row -> row.id().startsWith("landing:")).findFirst().orElseThrow();

        assertAll(
                            () -> assertFalse(landing.line().toLowerCase().contains("landing landing"), landing.line()),
                            () -> assertTrue(landing.line().contains("CI failure"), landing.line()));
    }

    @Test
    @DisplayName("a project view by plan without plans says so and names the next step (CR2-085)")
    void projectWithoutPlansSaysSo() {
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(), List.of(), List.of(), null);

        var rows = new ProjectWorkLevel(detail, false).rows("en", clock, false);

        assertAll(
                            () -> assertEquals(List.of("No plan runs in Project Alpha.",
                                                                    "\u2192 plan add starts one; E opens its ended work."),
                                                rows.stream().map(TuiRow::line).toList()),
                            () -> assertTrue(rows.stream().noneMatch(TuiRow::selectable), rows.toString()));
    }

    @Test
    @DisplayName("a plan's row carries a queued revision in en and de and none without")
    void queuedRevisionDetail() {
        var revision = new QueuedRevision("chat-1", "turn-3",
                            new ChatSubject(ChatSubjectKind.PLAN, "pln-1"), true,
                            new MessageText("chat.applies.after_task", Map.of("task_id", "TASK-4")));
        var withRevision = new ActivePlanSummary("pln-1", "Plan One", "execute", "running",
                            null, baseInstant.minusSeconds(300), baseInstant.minusSeconds(1200),
                            2, 5, null, null, null, null, null, null, null, null, revision, null, null, null, false);
        var without = new ActivePlanSummary("pln-1", "Plan One", "execute", "running",
                            null, baseInstant.minusSeconds(300), baseInstant.minusSeconds(1200),
                            2, 5, null, null, null, null, null, null, null, null, null, null, null, null, false);
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(withRevision), List.of(), List.of(),
                            null);
        var plain = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(without), List.of(), List.of(), null);
        var en = new ProjectWorkLevel(detail, false).rows("en", clock, false).getFirst().details();
        var de = new ProjectWorkLevel(detail, false).rows("de", clock, false).getFirst().details();
        var none = new ProjectWorkLevel(plain, false).rows("en", clock, false).getFirst().details();
        assertAll(
                            () -> assertTrue(en.contains(
                                                "Revision from the chat queued \u00b7 applies after TASK-4"), en),
                            () -> assertTrue(en.contains("a actions"), en),
                            () -> assertTrue(de.contains(
                                                "Revision aus dem Chat vorgemerkt \u00b7 gilt nach TASK-4"), de),
                            () -> assertTrue(none == null || !none.contains("Revision from the chat"), String.valueOf(none)));
    }

    @Test
    @DisplayName("the row names where a queued revision came from once its chat has ended")
    void queuedRevisionOrigin() {
        var planId = "pln-" + Generators.letterStrings(4, 8).next();
        var questionId = "Q-" + Generators.integers(100, 999).next();
        var details = details(planId, new QueuedRevision("chat-1", "turn-3",
                            new ChatSubject(ChatSubjectKind.DECISION, planId + "/" + questionId), false,
                            new MessageText("chat.applies.after_task", Map.of("task_id", "TASK-4"))));
        assertAll(
                            () -> assertTrue(details.contains("from the chat of " + questionId), details),
                            () -> assertFalse(details.contains("a actions"), details));
    }

    @Test
    @DisplayName("a queued revision of a plan that starts again says when it applies")
    void queuedRevisionWhenThePlanStartsAgain() {
        var planId = "pln-" + Generators.letterStrings(4, 8).next();
        var details = details(planId, new QueuedRevision("chat-1", "turn-3",
                            new ChatSubject(ChatSubjectKind.PLAN, planId), true,
                            new MessageText("chat.applies.on_start", Map.of())));
        assertAll(
                            () -> assertTrue(details.contains(
                                                "Revision from the chat queued \u00b7 applies when " + planId
                                                                    + " starts again"), details),
                            () -> assertTrue(details.contains("a actions"), details));
    }

    @Test
    @DisplayName("a queued revision with no task bound is called just queued, never after null")
    void queuedRevisionUnscheduled() {
        var planId = "pln-" + Generators.letterStrings(4, 8).next();
        var details = details(planId, new QueuedRevision("chat-1", "turn-3",
                            new ChatSubject(ChatSubjectKind.PLAN, planId), true,
                            new MessageText("chat.applies.after_task", Map.of())));
        assertAll(
                            () -> assertTrue(details.contains("Revision from the chat queued"), details),
                            () -> assertFalse(details.contains("null"), details));
    }

    @Test
    @DisplayName("a paused plan's queued revision prints the point the runtime names")
    void queuedRevisionOfAPausedPlan() {
        var planId = "pln-" + Generators.letterStrings(4, 8).next();
        var chatId = "chat-" + Generators.letterStrings(4, 8).next();
        var turnId = "T-" + Generators.letterStrings(4, 8).next();
        var summary = new ActivePlanSummary(planId, "Plan One", "execute", "paused",
                            null, baseInstant.minusSeconds(300), baseInstant.minusSeconds(1200),
                            2, 5, null, null, null, null, null, null, null, null,
                            new QueuedRevision(chatId, turnId,
                                                new ChatSubject(ChatSubjectKind.PLAN, planId), true,
                                                new MessageText("chat.applies.on_start", Map.of())), null, null, null, false);
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(summary), List.of(), List.of(), null);
        var details = new ProjectWorkLevel(detail, false).rows("en", clock, false).getFirst().details();

        assertAll(
                            () -> assertTrue(details.contains("applies when " + planId + " starts again"), details),
                            () -> assertFalse(details.contains("after TASK-4"), details));
    }

    @Test
    @DisplayName("a paused plan's revision that names a task boundary keeps it")
    void queuedRevisionOfAPausedPlanKeepsItsTaskBoundary() {
        var planId = "pln-" + Generators.letterStrings(4, 8).next();
        var chatId = "chat-" + Generators.letterStrings(4, 8).next();
        var turnId = "T-" + Generators.letterStrings(4, 8).next();
        var summary = new ActivePlanSummary(planId, "Plan One", "execute", "paused",
                            null, baseInstant.minusSeconds(300), baseInstant.minusSeconds(1200),
                            2, 5, null, null, null, null, null, null, null, null,
                            new QueuedRevision(chatId, turnId,
                                                new ChatSubject(ChatSubjectKind.PLAN, planId), true,
                                                new MessageText("chat.applies.after_task", Map.of("task_id", "TASK-4"))),
                            null, null, null, false);
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(summary), List.of(), List.of(), null);
        var details = new ProjectWorkLevel(detail, false).rows("en", clock, false).getFirst().details();

        // The plan's state is not the client's rule: the runtime's point decides, so a paused plan
        // whose revision names the task boundary prints it (the old override would print on_start).
        assertAll(
                            () -> assertTrue(details.contains("applies after TASK-4"), details),
                            () -> assertFalse(details.contains("starts again"), details));
    }

    @Test
    @DisplayName("a queued revision refused or lapsed at the runtime leaves no line")
    void queuedRevisionRemoved() {
        var planId = "pln-" + Generators.letterStrings(4, 8).next();
        var withRevision = new ActivePlanSummary(planId, "Plan One", "execute", "running",
                            null, baseInstant.minusSeconds(300), baseInstant.minusSeconds(1200),
                            2, 5, null, null, null, null, null, null, null, null,
                            new QueuedRevision("chat-" + Generators.integers(1, 99).next(),
                                                "T-" + Generators.integers(1, 99).next(),
                                                new ChatSubject(ChatSubjectKind.PLAN, planId),
                                                true, new MessageText("chat.applies.after_task",
                                                                    Map.of("task_id", "TASK-"
                                                                                        + Generators.integers(1, 99).next()))),
                            null, null, null, false);
        var without = new ActivePlanSummary(planId, "Plan One", "execute", "running",
                            null, baseInstant.minusSeconds(300), baseInstant.minusSeconds(1200),
                            2, 5, null, null, null, null, null, null, null, null, null, null, null, null, false);
        var before = new ProjectWorkLevel(new ProjectDetailResponse("proj-a", "Project Alpha",
                            List.of(withRevision), List.of(), List.of(), null), false)
                            .rows("en", clock, false).getFirst().details();

        // The reload the overview performs: the runtime answered a detail whose revision was refused
        // or lapsed, so the level of that read shows a row with nothing to detail.
        var after = new ProjectWorkLevel(new ProjectDetailResponse("proj-a", "Project Alpha",
                            List.of(without), List.of(), List.of(), null), false)
                            .rows("en", clock, false).getFirst().details();

        assertAll(
                            () -> assertTrue(before != null && before.contains("Revision from the chat"),
                                                String.valueOf(before)),
                            () -> assertNotNull(after, "the row still carries its own details"),
                            () -> assertFalse(after.contains("Revision from the chat"), after),
                            () -> assertFalse(after.startsWith(Glyphs.SEP),
                                                "the omitted revision leaves no empty part: " + after));
    }

    private String details(String planId, QueuedRevision revision) {
        var summary = new ActivePlanSummary(planId, "Plan One", "execute", "running",
                            null, baseInstant.minusSeconds(300), baseInstant.minusSeconds(1200),
                            2, 5, null, null, null, null, null, null, null, null, revision, null, null, null, false);
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(summary), List.of(), List.of(), null);
        return new ProjectWorkLevel(detail, false).rows("en", clock, false).getFirst().details();
    }

    @Test
    @DisplayName("empty project work returns non-selectable empty row")
    void emptyWork() {
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(), List.of(), List.of(), null);
        var level = new ProjectWorkLevel(detail, false);
        var rows = level.rows("en", clock, false);

        assertEquals(2, rows.size());
        assertEquals(ProjectWorkLevel.EMPTY_PROJECT_ROW_ID, rows.getFirst().id());
        assertFalse(rows.getFirst().openable());
    }

    @Test
    @DisplayName("level title reflects by-plan and by-epic views")
    void levelTitles() {
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(), List.of(), List.of(), null);

        var planLevel = new ProjectWorkLevel(detail, false).level("en");
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, planLevel.kind());
        assertTrue(planLevel.title().contains("Project Alpha"));
        assertTrue(planLevel.title().contains("by plan"));

        var epicLevel = new ProjectWorkLevel(detail, true).level("en");
        assertEquals(TuiLevel.Kind.PROJECT_BY_EPIC, epicLevel.kind());
        assertTrue(epicLevel.title().contains("Project Alpha"));
        assertTrue(epicLevel.title().contains("by epic"));
    }

    @Test
    @DisplayName("by-plan rows format plan markers, details, PR and belongs-to epic")
    void byPlanRows() {
        var plan1 = new ActivePlanSummary("pln-1", "Plan One", "execute", "running",
                            null, baseInstant.minusSeconds(300), baseInstant.minusSeconds(1200),
                            2, 5, "epc-1", "Epic Alpha", 42, "https://github.com/org/repo/pull/42", null, null, null, null,
                            null, null, null, null, false);
        var plan2 = new ActivePlanSummary("pln-2", "Plan Two", "refine", "waiting_for_you",
                            null, baseInstant.minusSeconds(100), baseInstant.minusSeconds(600),
                            0, 0, null, null, null, null, null, "decision", 1, null, null, null, null, null, false);

        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(plan1, plan2), List.of(), List.of(),
                            null);
        var level = new ProjectWorkLevel(detail, false);
        var rows = level.rows("en", clock, false);

        assertEquals(2, rows.size());

        // The runtime serves the order; the client keeps it (activity moves no row).
        var first = rows.get(0);
        assertEquals("pln-1", first.id());
        assertFalse(first.needsOperator());
        assertTrue(first.line().contains("Plan One"));
        assertTrue(first.line().contains("execute"));
        assertNotNull(first.details());
        assertTrue(first.details().contains("Epic Alpha"));
        assertTrue(first.details().contains("2 of 5 tasks"));
        assertTrue(first.details().contains("#42"));
        assertFalse(first.details().contains("https://"), "PR URL should be hidden unless help visible");

        var second = rows.get(1);
        assertEquals("pln-2", second.id());
        assertTrue(second.needsOperator());
        assertTrue(second.line().contains("Plan Two"));
        assertTrue(second.line().contains("refine"));
        assertTrue(second.line().contains("waiting for you"));

        // When help is visible, URL appears in details
        var helpRows = level.rows("en", clock, true);
        assertTrue(helpRows.get(0).details().contains("https://github.com/org/repo/pull/42"));
    }

    @Test
    @DisplayName("a plan the runtime serves inside its epic alone is a row of the plans as well, and only once (CR2-085)")
    void planOfAnEpicAloneIsListed() {
        var childPlan = new ActivePlanSummary("pln-1", Generators.letterStrings(5, 9).next(), "execute", "running",
                            null, baseInstant.minusSeconds(60), baseInstant.minusSeconds(600),
                            1, 3, "epc-1", "Epic Alpha", null, null, null, null, null, null, null, null, null, null, false);
        var epic = new ActiveEpicSummary("epc-1", "Epic Alpha", baseInstant.minusSeconds(1800), 1, 0,
                            0, 1, null, null, List.of(childPlan), null);

        var inEpicAlone = new ProjectWorkLevel(new ProjectDetailResponse("proj-a", "Project Alpha", List.of(),
                            List.of(epic), List.of(), null), false).rows("en", clock, false);
        var inBoth = new ProjectWorkLevel(new ProjectDetailResponse("proj-a", "Project Alpha", List.of(childPlan),
                            List.of(epic), List.of(), null), false).rows("en", clock, false);

        assertAll(
                            () -> assertEquals(List.of("pln-1"), inEpicAlone.stream().map(TuiRow::id).toList()),
                            () -> assertEquals(List.of("pln-1"), inBoth.stream().map(TuiRow::id).toList()));
    }

    @Test
    @DisplayName("by-epic rows group child plans and un-epic plans")
    void byEpicRows() {
        var childPlan = new ActivePlanSummary("pln-1", "Child Plan", "execute", "running",
                            null, baseInstant.minusSeconds(60), baseInstant.minusSeconds(600),
                            1, 3, "epc-1", "Epic Alpha", null, null, null, null, null, null, null, null, null, null, false);
        var orphanedPlan = new ActivePlanSummary("pln-2", "Solo Plan", "refine", "running",
                            null, baseInstant.minusSeconds(50), baseInstant.minusSeconds(300),
                            0, 0, null, null, null, null, null, null, null, null, null, null, null, null, false);

        var epic = new ActiveEpicSummary("epc-1", "Epic Alpha", baseInstant.minusSeconds(1800), 1, 0,
                            0, 1, null, null, List.of(childPlan), null);

        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(childPlan, orphanedPlan),
                            List.of(epic), List.of(), null);
        var level = new ProjectWorkLevel(detail, true);
        var rows = level.rows("en", clock, false);

        // Expect: 1. Epic row, 2. Child plan row, 3. Header "without epic", 4. Solo plan row
        assertEquals(4, rows.size());

        var epicRow = rows.get(0);
        assertEquals("epc-1", epicRow.id());
        assertTrue(epicRow.line().contains("Epic Alpha"));
        assertTrue(epicRow.line().contains("1 running · 0 staged"));

        var childRow = rows.get(1);
        assertEquals("pln-1", childRow.id());
        assertTrue(childRow.line().contains("└─"));
        assertTrue(childRow.line().contains("Child Plan"));

        var headerRow = rows.get(2);
        assertEquals(ProjectWorkLevel.GROUP_WITHOUT_EPIC_ID, headerRow.id());
        assertFalse(headerRow.openable());

        var soloRow = rows.get(3);
        assertEquals("pln-2", soloRow.id());
        assertTrue(soloRow.line().contains("Solo Plan"));
    }

    @Test
    @DisplayName("by-epic rows include plans with unreferenced or closed epicId in without epic group")
    void byEpicRowsWithUnreferencedEpicId() {
        var orphanWithClosedEpic = new ActivePlanSummary("pln-3", "Plan of Closed Epic", "refine", "running",
                            null, baseInstant.minusSeconds(50), baseInstant.minusSeconds(300),
                            0, 0, "epc-closed", null, null, null, null, null, null, null, null, null, null, null, false);

        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(orphanWithClosedEpic), List.of(),
                            List.of(), null);
        var level = new ProjectWorkLevel(detail, true);
        var rows = level.rows("en", clock, false);

        assertEquals(2, rows.size());
        assertEquals(ProjectWorkLevel.GROUP_WITHOUT_EPIC_ID, rows.get(0).id());
        assertEquals("pln-3", rows.get(1).id());
    }

    @Test
    @DisplayName("alongside landings and setup rows are rendered under alongside header")
    void alongsideAndSetupRows() {
        var landing1 = new AlongsideLanding("landing.main", "running", null, "unit", null);
        var landing2 = new AlongsideLanding(null, "failed", 2, "removal", "landing_failed");

        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(), List.of(), List.of(landing1, landing2), null);
        var level = new ProjectWorkLevel(detail, false, true);
        var rows = level.rows("en", clock, false);

        // Header, landing1, landing2, setup
        assertEquals(4, rows.size());

        assertEquals(ProjectWorkLevel.GROUP_ALONGSIDE_ID, rows.get(0).id());

        var authLanding = rows.get(1);
        assertEquals("landing:landing.main", authLanding.id());
        assertFalse(authLanding.needsOperator());
        assertTrue(authLanding.line().contains("landing Main branch · running"));

        var failedRemoval = rows.get(2);
        assertEquals("landing:removal", failedRemoval.id());
        assertTrue(failedRemoval.needsOperator());
        assertTrue(failedRemoval.line().contains("! landing"), failedRemoval.line());
        assertTrue(failedRemoval.line().contains("2 moved documents"));

        var setupRow = rows.get(3);
        assertEquals("setup:proj-a", setupRow.id());
        assertTrue(setupRow.needsOperator());
        assertTrue(setupRow.line().contains("setup needs you"));
    }

    @Test
    @DisplayName("a landing without a known unit shows the placeholder, never an empty slot or the raw id")
    void landingWithoutUnitShowsPlaceholder() {
        var missing = new AlongsideLanding(null, "running", null, "unit", null);
        var unknown = new AlongsideLanding("no.such.unit", "running", null, "unit", null);
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(), List.of(),
                            List.of(missing, unknown), null);
        var level = new ProjectWorkLevel(detail, false, false);

        var english = level.rows("en", clock, false);
        var german = level.rows("de", clock, false);

        assertTrue(english.get(1).line().contains("landing unknown · running"), english.get(1).line());
        assertTrue(english.get(2).line().contains("landing unknown · running"), english.get(2).line());
        assertTrue(german.get(1).line().contains("Abschluss unbekannt · läuft"), german.get(1).line());
        assertFalse(english.get(2).line().contains("no.such.unit"), english.get(2).line());
    }

    @Test
    @DisplayName("two days renders as 2 d in English and 2 T in German")
    void twoDaysRendersInBothLanguages() {
        var plan = new ActivePlanSummary("plan-2d", "Two day plan", "execute", "running", null,
                            clock.instant().minusSeconds(2 * 86_400L), null, 2, 4, null, null, null,
                            null, null, null, null, null, null, null, null, null, false);
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha", List.of(plan), List.of(), List.of(), null);
        var level = new ProjectWorkLevel(detail, false, false);

        var enDetails = level.rows("en", clock, false).get(0).details();
        var deDetails = level.rows("de", clock, false).get(0).details();

        assertTrue(enDetails != null && enDetails.contains("2 d"), enDetails);
        assertTrue(deDetails != null && deDetails.contains("2 T"), deDetails);
    }

    @Test
    @DisplayName("epic head derives running count from its own rows as strictly running, ignoring served count")
    void epicHeadDerivesStrictRunningCount() {
        var epicId = "epc-" + Generators.letterStrings(4, 8).next();
        var epicTitle = "Epic " + Generators.letterStrings(4, 8).next();
        var running = new ActivePlanSummary("pln-1", "Running Plan", "execute", "running",
                            null, baseInstant.minusSeconds(60), baseInstant.minusSeconds(600),
                            1, 3, epicId, epicTitle, null, null, null, null, null, null, null, null, null, null, false);
        var pausing = new ActivePlanSummary("pln-2", "Pausing Plan", "execute", "pausing",
                            "task", baseInstant.minusSeconds(60), baseInstant.minusSeconds(600),
                            1, 3, epicId, epicTitle, null, null, null, null, null, null, null, null, null, null, false);
        var waiting = new ActivePlanSummary("pln-3", "Waiting Plan", "refine", "waiting_for_you",
                            null, baseInstant.minusSeconds(60), baseInstant.minusSeconds(600),
                            0, 2, epicId, epicTitle, null, null, null, "decision", 1, null, null, null, null, null, false);
        var epic = new ActiveEpicSummary(epicId, epicTitle, baseInstant.minusSeconds(1800), 3, 2,
                            0, 5, null, null, List.of(running, pausing, waiting), null);
        var detail = new ProjectDetailResponse("proj-a", "Project Alpha",
                            List.of(running, pausing, waiting), List.of(epic), List.of(), null);

        var epicRow = new ProjectWorkLevel(detail, true).rows("en", clock, false).getFirst();

        assertAll(
                            () -> assertTrue(epicRow.line().contains("1 running \u00b7 2 staged"), epicRow.line()),
                            () -> assertFalse(epicRow.line().contains("3 running"), epicRow.line()));
    }
}
