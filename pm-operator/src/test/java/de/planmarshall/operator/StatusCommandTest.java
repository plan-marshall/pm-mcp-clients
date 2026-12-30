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
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.overview.ActiveEpicSummary;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectOverviewResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.TuiLayout;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * {@code pm-operator status}: the requests it sends for a project the operator names.
 */
@DisplayName("StatusCommand")
@EnableGeneratorController
class StatusCommandTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private int execute(String... args) {
        var context = new OperatorContext(fixture.environment(), tempDir, true);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private int executeWithEnv(Map<String, String> extraEnv, String... args) {
        var env = new HashMap<>(fixture.environment());
        env.putAll(extraEnv);
        var context = new OperatorContext(
                            env,
                            tempDir,
                            true,
                            ClientEnvironment.capture(env),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                            _ -> {
                            }
        );
        return PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    @Test
    @DisplayName("a project whose detail read is refused is shown as the project row alone")
    void projectWithoutDetailIsShownAsTheRowAlone() throws Exception {
        var project = new ProjectSummary("prj-1", "Project One", 1, 0, 1, null, false, Instant.now(), null);
        var overview = new ProjectOverviewResponse(List.of(project));
        var plan = new ActivePlanSummary(
                            "plan-1",
                            "Plan One",
                            "execute",
                            "running",
                            null,
                            Instant.now(),
                            Instant.now(),
                            1,
                            2,
                            null,
                            null,
                            null,
                            null,
                            null,
                            null,
                            1,
                            null,
                            null,
                            null, null, null);
        var detail = new ProjectDetailResponse("prj-1", "Project One", List.of(plan), List.of(), List.of(), null);

        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, overview.toJson());
            } else if ("/api/v1/projects/prj-1".equals(request.target())) {
                response.send(404, null, "");
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\",\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":4}");
            } else {
                response.send(404, null, "");
            }
        });

        int exitCode = execute("status");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertTrue(output.contains("Project One"), output),
                            () -> assertFalse(output.contains(detail.plans().getFirst().title()), output));
    }

    @Test
    @DisplayName("in German, status output contains no English attention literal when needs kind is null")
    void noEnglishLiteralInGerman() throws Exception {
        var project = new ProjectSummary("prj-1", "Project One", 1, 0, 1, null, false, Instant.now(), null);
        var overview = new ProjectOverviewResponse(List.of(project));
        var plan = new ActivePlanSummary(
                            "plan-1",
                            "Plan One",
                            "execute",
                            "running",
                            null,
                            Instant.now(),
                            Instant.now(),
                            1,
                            2,
                            null,
                            null,
                            null,
                            null,
                            null,
                            null,
                            1,
                            null,
                            null,
                            null, null, null);
        var detail = new ProjectDetailResponse("prj-1", "Project One", List.of(plan), List.of(), List.of(), null);

        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, overview.toJson());
            } else if ("/api/v1/projects/prj-1".equals(request.target())) {
                response.json(200, detail.toJson());
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\",\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":4}");
            } else {
                response.send(404, null, "");
            }
        });

        int exitCode = executeWithEnv(Map.of("LANG", "de_DE.UTF-8"), "status");
        assertEquals(0, exitCode, err.toString());
        var output = out.toString();
        assertFalse(output.contains("attention"), output);
        assertTrue(output.contains("unbekannt"), output);
    }

    @Test
    @DisplayName("a project id is one encoded query value in the preliminary status read too")
    void projectIdIsOneEncodedQueryValue() throws Exception {
        var project = Generators.letterStrings(3, 8).next() + "&" + Generators.letterStrings(3, 8).next() + "+"
                            + Generators.letterStrings(3, 8).next();
        var targets = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            targets.add(request.target());
            response.json(200, "{\"project_id\":\"p\"}");
        });

        int code = execute("status", "--json", "--project", project);

        var status = targets.stream().filter(target -> target.startsWith("/api/v1/status")).toList();
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(List.of("/api/v1/status?project=" + OperatorUrlUtil.encodeQueryValue(project)),
                                                status, targets.toString()));
    }

    @ParameterizedTest(name = "status {0} names the project as one path segment")
    @ValueSource(strings = {"--ended --json", "--ended", "--json"})
    @DisplayName("a project id is one encoded path segment, never read as path or query syntax")
    void projectIdIsOneEncodedSegment(String options) throws Exception {
        var project = Generators.letterStrings(3, 8).next() + "/" + Generators.letterStrings(3, 8).next();
        var targets = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            targets.add(request.target());
            if (request.target().contains("/ended")) {
                response.json(200, "{\"items\":[],\"has_older\":false}");
            } else {
                response.json(200, "{\"project_id\":\"p\"}");
            }
        });
        var args = new ArrayList<String>();
        args.add("status");
        args.addAll(List.of(options.split(" ")));
        args.add("--project");
        args.add(project);

        int code = execute(args.toArray(String[]::new));

        var encoded = "/api/v1/projects/" + OperatorUrlUtil.encodePathSegment(project);
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(targets.stream().anyMatch(target -> target.startsWith(encoded)), targets.toString()),
                            () -> assertTrue(targets.stream().noneMatch(target -> target.startsWith("/api/v1/projects/" + project)),
                                                targets.toString())
        );
    }

    @Test
    @DisplayName("status walks every needs page, filters them to the selection, and keeps a complete pull-request URL")
    void statusProjectFilterDrivesNeedsPagesAndKeepsPullRequestUrlsWhole() throws Exception {
        var first = new ProjectSummary("prj-1", "Project One", 1, 0, 2, "decision", false, Instant.now(), null);
        var second = new ProjectSummary("prj-2", "Project Two", 1, 0, 1, "decision", false, Instant.now(), null);
        var url = "https://github.com/plan-marshall/pm-mcp-clients/pull/214";
        var plan = new ActivePlanSummary("plan-1",
                            "A plan title long enough to leave no room for the state when it is not cut",
                            "execute", "waiting_for_you", null, Instant.now(), Instant.now(), 1, 2,
                            null, null, 214, url, null, "decision", 1, null, null, null, null, null);
        var detail = new ProjectDetailResponse("prj-1", "Project One", List.of(plan), List.of(), List.of(), null);
        var pageOne = "{\"page\":1,\"total_pages\":2,\"has_newer\":false,\"has_older\":true,\"total\":3,\"items\":["
                            + "{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/Q-1\","
                            + "\"project\":{\"id\":\"prj-1\",\"title\":\"Project One\"},"
                            + "\"plan\":{\"id\":\"plan-1\",\"title\":\"Plan One\"},"
                            + "\"since\":\"2026-10-20T11:00:00Z\",\"blocks\":\"plan\"},"
                            + "{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/Q-2\","
                            + "\"project\":{\"id\":\"prj-2\",\"title\":\"Project Two\"},"
                            + "\"since\":\"2026-10-20T10:00:00Z\",\"blocks\":\"nothing\"}]}";
        var pageTwo = "{\"page\":2,\"total_pages\":2,\"has_newer\":true,\"has_older\":false,\"total\":3,\"items\":["
                            + "{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/Q-3\","
                            + "\"project\":{\"id\":\"prj-1\",\"title\":\"Project One\"},"
                            + "\"since\":\"2026-10-20T09:00:00Z\",\"blocks\":\"plan\"}]}";
        fixture.start((request, response) -> {
            var path = request.target();
            if ("/api/v1/projects".equals(path)) {
                response.json(200, new ProjectOverviewResponse(List.of(first, second)).toJson());
            } else if ("/api/v1/projects/prj-1".equals(path)) {
                response.json(200, detail.toJson());
            } else if ("/api/v1/machine/needs-operator".equals(path)) {
                response.json(200, pageOne);
            } else if ("/api/v1/machine/needs-operator?page=2".equals(path)) {
                response.json(200, pageTwo);
            } else if ("/api/v1/status".equals(path) || path.startsWith("/api/v1/status?")) {
                response.json(200, "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\",\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":4}");
            } else {
                response.send(404, null, "");
            }
        });

        int exitCode = execute("status", "--project", "prj-1");
        var output = out.toString();
        var lines = output.lines().toList();

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertTrue(output.contains("Needs you \u00b7 2"), output),
                            () -> assertTrue(output.contains("answer Q-1"), output),
                            () -> assertTrue(output.contains("answer Q-3"), output),
                            () -> assertFalse(output.contains("Q-2"), output),
                            () -> assertFalse(output.contains("Project Two"), output),
                            () -> assertTrue(output.contains("waiting for you"), output),
                            () -> assertTrue(output.contains("pull request #214"), output),
                            () -> assertTrue(output.contains(url), output),
                            () -> assertTrue(lines.stream().noneMatch(line -> line.contains("pull request #214 " + url)),
                                                output)
        );
    }

    @Test
    @DisplayName("a later needs page failure keeps the loaded rows and names the incomplete page")
    void statusKeepsNeedsFromLoadedPagesAndReportsFailure() throws Exception {
        var project = new ProjectSummary("prj-1", "Project One", 1, 0, 1, "decision", false, Instant.now(), null);
        var detail = new ProjectDetailResponse("prj-1", "Project One", List.of(), List.of(), List.of(), null);
        var pageOne = "{\"page\":1,\"total_pages\":2,\"has_newer\":false,\"has_older\":true,\"total\":2,\"items\":["
                            + "{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/Q-1\","
                            + "\"project\":{\"id\":\"prj-1\",\"title\":\"Project One\"},"
                            + "\"since\":\"2026-10-20T11:00:00Z\",\"blocks\":\"plan\"}]}";
        fixture.start((request, response) -> {
            var path = request.target();
            if ("/api/v1/projects".equals(path)) {
                response.json(200, new ProjectOverviewResponse(List.of(project)).toJson());
            } else if ("/api/v1/projects/prj-1".equals(path)) {
                response.json(200, detail.toJson());
            } else if ("/api/v1/machine/needs-operator".equals(path)) {
                response.json(200, pageOne);
            } else if ("/api/v1/machine/needs-operator?page=2".equals(path)) {
                response.json(200, "[]");
            } else if ("/api/v1/status".equals(path) || path.startsWith("/api/v1/status?")) {
                response.json(200, "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\",\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":4}");
            } else {
                response.send(404, null, "");
            }
        });

        int exitCode = execute("status");
        var output = out.toString();

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertTrue(output.contains("answer Q-1"), output),
                            () -> assertTrue(output.contains("Showing the 1 needs read so far; page 2 could not be read."), output)
        );
    }

    @Test
    @DisplayName("status names every need with its command, fits 80 columns and keeps the needs list on TERM=dumb")
    void statusNamesEveryNeedWithItsCommand() throws Exception {
        var project = new ProjectSummary("prj-1", "Project One", 1, 0, 2, "decision", false, Instant.now(), null);
        var overview = new ProjectOverviewResponse(List.of(project));
        var plan = new ActivePlanSummary("plan-1", "A plan with a very long title that would overflow a wide row",
                            "execute", "waiting_for_you", null, Instant.now(), Instant.now(), 1, 2,
                            null, null, null, null, null, "decision", 1, null, null, null, null, null);
        var detail = new ProjectDetailResponse("prj-1", "Project One", List.of(plan), List.of(), List.of(), null);
        var needs = "{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,\"total\":4,\"items\":["
                            + "{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/Q-7\","
                            + "\"project\":{\"id\":\"prj-1\",\"title\":\"Project One\"},"
                            + "\"plan\":{\"id\":\"plan-1\",\"title\":\"A plan with a very long title that would overflow a wide row\"},"
                            + "\"since\":\"2026-10-20T11:00:00Z\",\"blocks\":\"plan\"},"
                            + "{\"kind\":\"cleanup_due\",\"since\":\"2026-10-20T10:00:00Z\",\"blocks\":\"nothing\"},"
                            + "{\"kind\":\"credential\",\"since\":\"2026-10-20T09:00:00Z\",\"blocks\":\"nothing\"},"
                            + "{\"kind\":\"held\",\"plan\":{\"id\":\"plan-1\",\"title\":\"A plan with a very long title that would overflow a wide row\"},"
                            + "\"since\":\"2026-10-20T08:00:00Z\",\"blocks\":\"plan\"}]}";
        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, overview.toJson());
            } else if ("/api/v1/projects/prj-1".equals(request.target())) {
                response.json(200, detail.toJson());
            } else if ("/api/v1/machine/needs-operator".equals(request.target())) {
                response.json(200, needs);
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\",\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":4}");
            } else {
                response.send(404, null, "");
            }
        });

        int exitCode = executeWithEnv(Map.of("TERM", "dumb"), "status");
        var output = out.toString();
        var lines = output.lines().toList();

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertTrue(output.contains("answer Q-7"), output),
                            () -> assertTrue(output.contains("cleanup"), output),
                            () -> assertTrue(output.contains("credentials"), output),
                            () -> assertTrue(output.contains("plan plan-1"), output),
                            () -> assertEquals(0, lines.stream().filter(line -> TuiLayout
                                                                    .displayWidth(line) > 80).count(),
                                                "a status line passed 80 columns:\n" + output)
        );
    }

    @Test
    @DisplayName("status --by-epic derives epic running count strictly from its own rows, ignoring served count")
    void statusByEpicDerivesStrictRunningCount() throws Exception {
        var projectId = "prj-" + Generators.letterStrings(4, 8).next();
        var epicId = "epc-" + Generators.letterStrings(4, 8).next();
        var epicTitle = "Epic " + Generators.letterStrings(4, 8).next();
        var running = new ActivePlanSummary("pln-1", "Running Plan", "execute", "running",
                            null, Instant.now(), Instant.now(), 1, 2, epicId, epicTitle,
                            null, null, null, null, null, null, null, null, null, null);
        var pausing = new ActivePlanSummary("pln-2", "Pausing Plan", "execute", "pausing",
                            "task", Instant.now(), Instant.now(), 1, 2, epicId, epicTitle,
                            null, null, null, null, null, null, null, null, null, null);
        var waiting = new ActivePlanSummary("pln-3", "Waiting Plan", "refine", "waiting_for_you",
                            null, Instant.now(), Instant.now(), 0, 2, epicId, epicTitle,
                            null, null, null, "decision", 1, null, null, null, null, null);
        var epic = new ActiveEpicSummary(epicId, epicTitle, Instant.now(), 3, 2,
                            0, 5, null, null, List.of(running, pausing, waiting), null);
        var summary = new ProjectSummary(projectId, "Project Alpha", 3, 1, 0, null, false, Instant.now(), null);
        var overview = new ProjectOverviewResponse(List.of(summary));
        var detail = new ProjectDetailResponse(projectId, "Project Alpha",
                            List.of(running, pausing, waiting), List.of(epic), List.of(), null);

        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, overview.toJson());
            } else if (("/api/v1/projects/" + projectId).equals(request.target())) {
                response.json(200, detail.toJson());
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\",\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":4}");
            } else {
                response.send(404, null, "");
            }
        });

        int exitCode = execute("status", "--by-epic");
        var output = out.toString();

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertTrue(output.contains("1 running \u00b7 2 staged"), output),
                            () -> assertFalse(output.contains("3 running"), output));
    }
}
