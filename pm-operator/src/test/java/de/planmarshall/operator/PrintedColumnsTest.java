/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectOverviewResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.TuiLayout;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The printed {@code needs} list and the printed {@code status} tree size every column from the
 * widest value of the rows printed in German, so a long kind label never moves a later column.
 */
@EnableGeneratorController
@DisplayName("Printed needs and status columns in German")
class PrintedColumnsTest {

    private static final Instant NOW = Instant.parse("2026-10-20T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private ProjectDetailResponse detail;
    private List<NeedsOperatorItem> items;
    private List<String> titles;
    private String projectId;
    private String decisionId;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        titles = List.of(Generators.letterStrings(6, 8).next(), Generators.letterStrings(6, 8).next(),
                            Generators.letterStrings(6, 8).next());
        projectId = "prj-" + Generators.letterStrings(3, 5).next();
        var projectTitle = Generators.letterStrings(4, 10).next();
        var epicId = "epic-" + Generators.letterStrings(3, 5).next();
        var epicTitle = Generators.letterStrings(4, 10).next();
        var planIds = List.of("plan-" + Generators.letterStrings(3, 5).next(),
                            "plan-" + Generators.letterStrings(3, 5).next(),
                            "plan-" + Generators.letterStrings(3, 5).next());
        decisionId = "Q-" + Generators.letterStrings(3, 3).next();
        var project = new WorkLocation(projectId, projectTitle, null);
        var epic = new WorkLocation(epicId, epicTitle, null);
        var planLocations = List.of(new WorkLocation(planIds.get(0), titles.get(0), null),
                            new WorkLocation(planIds.get(1), titles.get(1), null),
                            new WorkLocation(planIds.get(2), titles.get(2), null));
        var plans = List.of(
                            new ActivePlanSummary(planIds.get(0), titles.get(0), "finalize", "waiting_for_you", null,
                                                null, null, 1, 2, epicId, epicTitle, null, null, null, "landing_failed",
                                                1, null, null, null, null, null),
                            new ActivePlanSummary(planIds.get(1), titles.get(1), "execute", "running", null, null, null,
                                                2, 3, epicId, epicTitle, null, null, null, "condition", 1, null, null,
                                                null, null, null),
                            new ActivePlanSummary(planIds.get(2), titles.get(2), "refine", "held", null, null, null, 0,
                                                1, null, null, null, null, null, "decision", 1, null, null, null, null, null));
        detail = new ProjectDetailResponse(projectId, projectTitle, plans, List.of(), List.of(), null);
        var since = NOW.minusSeconds(900);
        items = List.of(
                            new NeedsOperatorItem(NeedsOperatorKind.LANDING_FAILED, null, project, epic,
                                                planLocations.get(0), since, "plan"),
                            new NeedsOperatorItem(NeedsOperatorKind.CONDITION,
                                                "/api/v1/plans/" + planIds.get(1), project, null,
                                                planLocations.get(1), since.minusSeconds(60), "plan"),
                            new NeedsOperatorItem(NeedsOperatorKind.DECISION,
                                                "/api/v1/plans/fix-relay/decisions/" + decisionId, project,
                                                null, planLocations.get(2), since.minusSeconds(120), "plan"),
                            new NeedsOperatorItem(NeedsOperatorKind.HELD, null, project, epic,
                                                planLocations.get(0), since.minusSeconds(180), "plan"));
        var summary = new ProjectSummary(projectId, projectTitle, 3, 0, 3, "landing_failed", false, NOW, null);
        var overview = new ProjectOverviewResponse(List.of(summary));
        var needs = new NeedsOperatorPage(1, 1, false, false, items.size(), items);
        fixture.start((request, response) -> {
            var path = request.target();
            if ("/api/v1/projects".equals(path)) {
                response.json(200, overview.toJson());
            } else if (("/api/v1/projects/" + projectId).equals(path)) {
                response.json(200, detail.toJson());
            } else if ("/api/v1/machine/needs-operator".equals(path)) {
                response.json(200, needs.toJson());
            } else if ("/api/v1/status".equals(path)) {
                response.json(200, "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\","
                                    + "\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":4}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private OperatorContext context() {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "de_DE.UTF-8");
        env.put("NO_COLOR", "1");
        return new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]),
                                                new ByteArrayOutputStream()),
                            null, CLOCK);
    }

    private int execute(String... args) {
        return PmOperator.execute(context(), new PrintWriter(out), new PrintWriter(err), args);
    }

    @Test
    @DisplayName("needs rows keep every later column at the same cell offset at 80 columns")
    void needsRowsAlignAt80Columns() {
        int exitCode = execute("needs");
        var lines = out.toString().lines().filter(line -> !line.isBlank()).toList();
        var rows = lines.stream()
                            .filter(line -> !line.isBlank() && Character.isDigit(line.strip().charAt(0)))
                            .toList();

        var actWidth = items.stream()
                            .mapToInt(item -> TuiLayout.displayWidth(
                                                MessageCatalogue.format("de",
                                                                    "operator.overview.act." + item.kind().value(),
                                                                    Map.of())))
                            .max().orElseThrow();
        var maxCommand = items.stream()
                            .mapToInt(item -> TuiLayout.displayWidth(OverviewFormatting.formatNeedsItemCommand(item)))
                            .max().orElseThrow();
        int subjectWidth = 80 - (28 + actWidth + maxCommand);
        int actStart = 3;
        int idStart = actStart + actWidth + 1;
        int scopeStart = idStart + 6 + 1;
        int subjectStart = scopeStart + 8 + 1;
        int ageStart = subjectStart + subjectWidth + 1;
        int commandStart = ageStart + 6 + 1;

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertEquals(items.size(), rows.size(), String.join("\n", lines)),
                            () -> assertTrue(subjectWidth > 0, "the subject keeps room"),
                            () -> assertTrue(items.stream().allMatch(item -> rows.stream().anyMatch(line ->
                                                                    line.indexOf(OverviewFormatting.formatNeedsItemCommand(item)) > 0)),
                                                String.join("\n", lines)));
        for (int index = 0; index < items.size(); index++) {
            final int rowIndex = index;
            var item = items.get(index);
            var line = rows.get(index);
            var act = MessageCatalogue.format("de", "operator.overview.act." + item.kind().value(), Map.of());
            var expectedId = item.kind() == NeedsOperatorKind.DECISION ? decisionId : "";
            var scope = MessageCatalogue.format("de", "common.kind.plan", Map.of());
            var age = Display.duration("de", item.since(), CLOCK);
            var command = OverviewFormatting.formatNeedsItemCommand(item);
            assertAll(
                                () -> assertTrue(TuiLayout.displayWidth(line) <= 80, line),
                                () -> assertEquals(String.valueOf(rowIndex + 1),
                                                    line.substring(0, actStart).strip()),
                                () -> assertEquals(act, line.substring(actStart, actStart + actWidth).strip()),
                                () -> assertEquals(expectedId, line.substring(idStart, idStart + 6).strip()),
                                () -> assertEquals(scope, line.substring(scopeStart, scopeStart + 8).strip()),
                                () -> assertFalse(line.substring(subjectStart, ageStart).isBlank(), line),
                                () -> assertEquals(age, line.substring(ageStart, commandStart - 1).strip()),
                                () -> assertEquals(80 - maxCommand,
                                                    TuiLayout.displayWidth(line.substring(0, line.indexOf(command))),
                                                    "the rendered line places the command at the 80-column budget: " + line),
                                () -> assertTrue(line.endsWith(command), line));
        }
    }

    @Test
    @DisplayName("status plan rows keep every later column at the same cell offset at 80 columns")
    void statusRowsAlignAt80Columns() {
        int exitCode = execute("status");
        var lines = out.toString().lines().toList();

        var labels = new ArrayList<String>();
        var phases = new ArrayList<String>();
        var states = new ArrayList<String>();
        for (var plan : detail.plans()) {
            labels.add(ConsolePrompt.kindWord("de", plan.needsOperatorKind()));
            phases.add(plan.currentPhase());
            states.add(OverviewFormatting.formatPhaseState("de", plan.phaseState(), plan.pausingPoint()));
        }
        int labelWidth = Math.max(8, labels.stream().mapToInt(TuiLayout::displayWidth).max().orElseThrow());
        int markerWidth = 2 + labelWidth + 1;
        int phaseWidth = phases.stream().mapToInt(TuiLayout::displayWidth).max().orElseThrow();
        int stateWidth = states.stream().mapToInt(TuiLayout::displayWidth).max().orElseThrow();
        int indentWidth = 5;
        int wordWidth = TuiLayout.displayWidth(MessageCatalogue.format("de", "common.kind.plan", Map.of()));
        int titleWidth = Math.max(1, 80 - (indentWidth + markerWidth + wordWidth + 2 + 3 + phaseWidth + 3
                            + stateWidth));
        int fieldWidth = Math.min(30, titleWidth);
        int wordStart = indentWidth + markerWidth;
        int titleStart = wordStart + wordWidth + 2;
        int phaseStart = titleStart + fieldWidth + 3;
        int stateStart = phaseStart + phaseWidth + 3;

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertTrue(out.toString().contains("braucht eine Korrektur"), out.toString()),
                            () -> assertTrue(out.toString().contains("! Entscheidung"), out.toString()),
                            () -> assertTrue(out.toString().contains(
                                                MessageCatalogue.format("de", "overview.needs.landing_failed",
                                                                    Map.of())), out.toString()));
        for (int index = 0; index < detail.plans().size(); index++) {
            final int rowIndex = index;
            var title = titles.get(rowIndex);
            var line = lines.stream().filter(candidate -> candidate.contains("Plan  " + title))
                                .findFirst().orElseThrow();
            var plan = detail.plans().get(rowIndex);
            var marker = "! " + ConsolePrompt.kindWord("de", plan.needsOperatorKind());
            assertAll(
                                () -> assertTrue(TuiLayout.displayWidth(line) <= 80, line),
                                () -> assertTrue(line.startsWith("     " + marker), line),
                                () -> assertEquals(MessageCatalogue.format("de", "common.kind.plan", Map.of()),
                                                    line.substring(wordStart, wordStart + wordWidth), line),
                                () -> assertEquals(title, line.substring(titleStart, titleStart + title.length()),
                                                    line),
                                () -> assertEquals(plan.currentPhase(),
                                                    line.substring(phaseStart, phaseStart + phaseWidth).strip(),
                                                    line),
                                () -> assertTrue(line.substring(stateStart)
                                                                        .startsWith(OverviewFormatting.formatPhaseState("de",
                                                                                            plan.phaseState(), plan.pausingPoint())),
                                                    line));
        }
    }

    @Test
    @DisplayName("status plan rows keep every later column at the same cell offset at 120 columns")
    void statusRowsAlignAt120Columns() {
        var text = new StatusCommand(context()).renderPlanRows(detail, "de", false, 120);
        var lines = text.lines().toList();

        var labels = new ArrayList<String>();
        var phases = new ArrayList<String>();
        var states = new ArrayList<String>();
        for (var plan : detail.plans()) {
            labels.add(ConsolePrompt.kindWord("de", plan.needsOperatorKind()));
            phases.add(plan.currentPhase());
            states.add(OverviewFormatting.formatPhaseState("de", plan.phaseState(), plan.pausingPoint()));
        }
        int labelWidth = Math.max(8, labels.stream().mapToInt(TuiLayout::displayWidth).max().orElseThrow());
        int markerWidth = 2 + labelWidth + 1;
        int phaseWidth = phases.stream().mapToInt(TuiLayout::displayWidth).max().orElseThrow();
        int stateWidth = states.stream().mapToInt(TuiLayout::displayWidth).max().orElseThrow();
        int indentWidth = 5;
        int wordWidth = TuiLayout.displayWidth(MessageCatalogue.format("de", "common.kind.plan", Map.of()));
        int titleWidth = Math.max(1, 120 - (indentWidth + markerWidth + wordWidth + 2 + 3 + phaseWidth + 3
                            + stateWidth));
        int fieldWidth = Math.min(30, titleWidth);
        int wordStart = indentWidth + markerWidth;
        int titleStart = wordStart + wordWidth + 2;
        int phaseStart = titleStart + fieldWidth + 3;
        int stateStart = phaseStart + phaseWidth + 3;

        assertAll(
                            () -> assertEquals(detail.plans().size(), lines.stream()
                                                .filter(line -> line.contains("Plan  ")).count(), text),
                            () -> assertTrue(text.contains("braucht eine Korrektur"), text),
                            () -> assertTrue(text.contains("! Entscheidung"), text),
                            () -> assertTrue(text.contains(
                                                MessageCatalogue.format("de", "overview.needs.landing_failed",
                                                                    Map.of())), text));
        for (int index = 0; index < detail.plans().size(); index++) {
            final int rowIndex = index;
            var title = titles.get(rowIndex);
            var line = lines.stream().filter(candidate -> candidate.contains("Plan  " + title))
                                .findFirst().orElseThrow();
            var plan = detail.plans().get(rowIndex);
            var marker = "! " + ConsolePrompt.kindWord("de", plan.needsOperatorKind());
            assertAll(
                                () -> assertTrue(TuiLayout.displayWidth(line) <= 120, line),
                                () -> assertTrue(line.startsWith("     " + marker), line),
                                () -> assertEquals(MessageCatalogue.format("de", "common.kind.plan", Map.of()),
                                                    line.substring(wordStart, wordStart + wordWidth), line),
                                () -> assertEquals(title, line.substring(titleStart, titleStart + title.length()),
                                                    line),
                                () -> assertEquals(plan.currentPhase(),
                                                    line.substring(phaseStart, phaseStart + phaseWidth).strip(),
                                                    line),
                                () -> assertTrue(line.substring(stateStart)
                                                                        .startsWith(OverviewFormatting.formatPhaseState("de",
                                                                                            plan.phaseState(), plan.pausingPoint())),
                                                    line));
        }
    }
}
