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
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.overview.ActiveEpicSummary;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectOverviewResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
        var project = new ProjectSummary("prj-1", "Project One", 1, 0, 1, null, false, Instant.now(), null, false);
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
                            null, null, null, false);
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
        var project = new ProjectSummary("prj-1", "Project One", 1, 0, 1, null, false, Instant.now(), null, false);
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
                            null, null, null, false);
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
        var first = new ProjectSummary("prj-1", "Project One", 1, 0, 2, "decision", false, Instant.now(), null, false);
        var second = new ProjectSummary("prj-2", "Project Two", 1, 0, 1, "decision", false, Instant.now(), null, false);
        var url = "https://github.com/plan-marshall/pm-mcp-clients/pull/214";
        var plan = new ActivePlanSummary("plan-1",
                            "A plan title long enough to leave no room for the state when it is not cut",
                            "execute", "waiting_for_you", null, Instant.now(), Instant.now(), 1, 2,
                            null, null, 214, url, null, "decision", 1, null, null, null, null, null, false);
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
        var output = TestText.unlinked(out.toString());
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
        var project = new ProjectSummary("prj-1", "Project One", 1, 0, 1, "decision", false, Instant.now(), null, false);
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
    @DisplayName("status names every need with its command, keeps a long title whole and keeps the needs list on TERM=dumb")
    void statusNamesEveryNeedWithItsCommand() throws Exception {
        var project = new ProjectSummary("prj-1", "Project One", 1, 0, 2, "decision", false, Instant.now(), null, false);
        var overview = new ProjectOverviewResponse(List.of(project));
        var plan = new ActivePlanSummary("plan-1", "A plan with a very long title that would overflow a wide row",
                            "execute", "waiting_for_you", null, Instant.now(), Instant.now(), 1, 2,
                            null, null, null, null, null, "decision", 1, null, null, null, null, null, false);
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
                            () -> assertTrue(output.indexOf("plan plan-1") < output.indexOf("cleanup"),
                                                "the order of the groups, as in needs (CR2-064): " + output),
                            () -> assertTrue(output.contains("plan plan-1"), output),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains(
                                                                    "plan  A plan with a very long title that would overflow a wide row")),
                                                output)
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
                            null, null, null, null, null, null, null, null, null, null, false);
        var pausing = new ActivePlanSummary("pln-2", "Pausing Plan", "execute", "pausing",
                            "task", Instant.now(), Instant.now(), 1, 2, epicId, epicTitle,
                            null, null, null, null, null, null, null, null, null, null, false);
        var waiting = new ActivePlanSummary("pln-3", "Waiting Plan", "refine", "waiting_for_you",
                            null, Instant.now(), Instant.now(), 0, 2, epicId, epicTitle,
                            null, null, null, "decision", 1, null, null, null, null, null, false);
        var epic = new ActiveEpicSummary(epicId, epicTitle, Instant.now(), 3, 2,
                            0, 5, null, null, List.of(running, pausing, waiting), null);
        var summary = new ProjectSummary(projectId, "Project Alpha", 3, 1, 0, null, false, Instant.now(), null, false);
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

    private static final String STATUS_BODY = "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\","
                        + "\"workers_count\":12,\"build_slots_used\":1,\"build_slots_total\":2}";

    private void serve(ProjectSummary project, ProjectDetailResponse detail) throws IOException {
        var overview = new ProjectOverviewResponse(List.of(project));
        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, overview.toJson());
            } else if (("/api/v1/projects/" + project.projectId()).equals(request.target())) {
                response.json(200, detail.toJson());
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, STATUS_BODY);
            } else {
                response.send(404, null, "");
            }
        });
    }

    private int executeAt(Instant now, String... args) {
        var env = fixture.environment();
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), null, null,
                            Clock.fixed(now, ZoneOffset.UTC));
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    @Test
    @DisplayName("a plan's row carries the time in its phase and its whole title, and the warning keeps its reason (CR2-046)")
    void planRowCarriesItsTimeAndIsNotCut() throws Exception {
        var now = Instant.parse("2026-11-14T12:00:00Z");
        var projectId = "prj-" + Generators.letterStrings(4, 8).next();
        var title = Generators.letterStrings(44, 48).next();
        var epicTitle = Generators.letterStrings(30, 34).next();
        var plan = new ActivePlanSummary("pln-" + Generators.letterStrings(4, 8).next(), title, "execute",
                            "waiting_for_you", null, now.minus(Duration.ofMinutes(88)), now.minus(Duration.ofHours(3)),
                            2, 3, "epc-1", epicTitle, null, null, "token_budget", "decision", 1, null, null, null, null, null, false);
        var project = new ProjectSummary(projectId, "Project " + Generators.letterStrings(4, 8).next(), 1, 0, 0,
                            null, false, now, null, false);
        serve(project, new ProjectDetailResponse(projectId, project.displayName(), List.of(plan), List.of(),
                            List.of(), null));

        int exitCode = executeAt(now, "status");
        var lines = out.toString().lines().map(TestText::plain).toList();
        var row = lines.stream().filter(line -> line.contains(title)).findFirst().orElse("");
        var details = lines.stream().filter(line -> line.contains(epicTitle)).findFirst().orElse("");

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertTrue(row.contains("waiting for you \u00b7 1 h 28 min"), out.toString()),
                            () -> assertTrue(details.matches(".*off track: token.budget"), out.toString()),
                            () -> assertFalse(out.toString().contains("\u2026"), out.toString()));
    }

    @Test
    @DisplayName("the runtime's line is whole, with the build slots on a line of their own (CR2-335)")
    void runtimeLineIsWhole() throws Exception {
        var projectId = "prj-" + Generators.letterStrings(4, 8).next();
        var project = new ProjectSummary(projectId, "Project " + Generators.letterStrings(4, 8).next(), 0, 0, 0,
                            null, false, Instant.now(), null, false);
        serve(project, new ProjectDetailResponse(projectId, project.displayName(), List.of(), List.of(),
                            List.of(), null));

        int exitCode = execute("status");
        var lines = out.toString().lines().toList();

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertTrue(lines.getFirst().endsWith("12 workers"), out.toString()),
                            () -> assertEquals("  1 of 2 build slots in use", lines.get(1), out.toString()));
    }

    @Test
    @DisplayName("a project's row says what its count counts (CR2-336)")
    void projectRowWordsItsCount() throws Exception {
        var projectId = "prj-" + Generators.letterStrings(4, 8).next();
        var name = "Project " + Generators.letterStrings(4, 8).next();
        var project = new ProjectSummary(projectId, name, 3, 1, 2, "decision", false, Instant.now(), null, false);
        serve(project, new ProjectDetailResponse(projectId, name, List.of(), List.of(), List.of(), null));

        int exitCode = execute("status");

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertTrue(out.toString().contains("!    " + name
                                                + " \u00b7 needs you: 2 \u00b7 3 plans \u00b7 1 epic"), out.toString()));
    }

    @Test
    @DisplayName("a project without plans and epics ends with its name, never with a separator (CR2-368)")
    void projectRowWithoutFactsHasNoSeparator() throws Exception {
        var projectId = "prj-" + Generators.letterStrings(4, 8).next();
        var name = "Project " + Generators.letterStrings(4, 8).next();
        var project = new ProjectSummary(projectId, name, 0, 0, 0, null, false, Instant.now(), null, false);
        serve(project, new ProjectDetailResponse(projectId, name, List.of(), List.of(), List.of(), null));

        int exitCode = execute("status");
        var row = out.toString().lines().filter(line -> line.contains(name)).findFirst().orElse("");

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertEquals("     " + name, row, out.toString()));
    }

    @Test
    @DisplayName("the short status names a draining runtime as draining and leaves out what is not served (CR2-282)")
    void shortStatusNamesTheLifecycle() throws Exception {
        var left = Generators.integers(2, 9).next();
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.9.1\",\"listener\":\"unix\",\"lifecycle_state\":\"draining\","
                                    + "\"drain_remaining_count\":" + left + "}");
            } else {
                response.send(503, null, "");
            }
        });

        int exitCode = execute("status");
        var text = out.toString();

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertTrue(text.contains("runtime   draining \u00b7 " + left + " left"), text),
                            () -> assertFalse(text.contains("running"), text),
                            () -> assertFalse(text.contains("pid"), text),
                            () -> assertFalse(text.contains("started"), text));
    }

    @Test
    @DisplayName("plans --project names a project nobody enrolled instead of an idle machine (CR2-084)")
    void unknownProjectIsNamed() throws Exception {
        var project = Generators.letterStrings(4, 8).next();
        fixture.start((_, response) -> response.json(200, "{\"projects\":[]}"));
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var context = new OperatorContext(env, tempDir, false, ClientEnvironment.capture(env),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()), null);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "plans", "--project", project);

        assertTrue(out.toString().contains("No project is enrolled as " + project + "."), out + err.toString());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {"en|Nothing has ended yet.", "de|Noch ist nichts beendet."})
    @DisplayName("status --ended without a project and without ended work names no project (CR2-339)")
    void nothingEndedNamesNoProject(String locale, String expected) throws Exception {
        fixture.start((_, response) -> response.json(200, "{\"projects\":[]}"));
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", locale + "_" + locale.toUpperCase(Locale.ROOT) + ".UTF-8");
        var context = new OperatorContext(env, tempDir, false, ClientEnvironment.capture(env),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()), null);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "status", "--ended");

        assertTrue(out.toString().contains(expected), out + err.toString());
    }

    @Test
    @DisplayName("plans --json --ended prints the document without opening a terminal (CC-063)")
    void plansJsonEndedOpensNoTerminal() throws Exception {
        var opened = new AtomicInteger();
        var document = "{\"items\":[],\"page\":1,\"total_pages\":1,\"total\":0}";
        fixture.start((request, response) -> {
            if ("/api/v1/status?ended=true".equals(request.target())) {
                response.json(200, document);
            } else {
                response.send(404, null, "");
            }
        });
        var env = fixture.environment();
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), () -> {
            opened.incrementAndGet();
            return new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream());
        }, _ -> {
        });

        int exitCode = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "plans", "--json",
                            "--ended");

        assertAll(
                            () -> assertEquals(0, exitCode, err.toString()),
                            () -> assertEquals(document, out.toString().strip()),
                            () -> assertEquals("", err.toString()),
                            () -> assertEquals(0, opened.get(), "a machine-readable run opens no terminal: " + out + err));
    }
}
