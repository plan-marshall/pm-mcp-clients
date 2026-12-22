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

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import de.planmarshall.api.overview.EndedWorkPage;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.overview.EndedWorkLevel;
import de.planmarshall.operator.overview.ProjectWorkLevel;
import de.planmarshall.operator.overview.ProjectsOverviewLevel;
import de.planmarshall.operator.tui.TuiRow;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * The terminal prints the identity mark the runtime sends, in brackets before the project or the
 * epic, and prints no brackets for one the runtime sends without a mark
 * ({@code doc/design/terminal-client/15-overview.adoc}, {@code 17-projects.adoc}).
 */
@DisplayName("The identity mark in the terminal")
@EnabledOnOs({OS.MAC, OS.LINUX})
class IdentityMarkTerminalTest {

    private static final String PROJECT_MARK = "\"mark\":{\"letters\":\"CL\",\"colour\":\"indigo\"}";
    private static final String EPIC_MARK = "\"mark\":{\"letters\":\"RH\",\"colour\":\"tone:1\"}";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-22T12:00:00Z"), ZoneOffset.UTC);

    private static final String PROJECTS_JSON = """
            {"projects":[
              {"project_id":"pm-mcp-clients","display_name":"pm-mcp-clients","active_plans_count":1,
               "active_epics_count":1,"needs_operator_count":0,"setup_needs_operator":false,%s},
              {"project_id":"pm-mcp-core","display_name":"pm-mcp-core","active_plans_count":0,
               "active_epics_count":0,"needs_operator_count":0,"setup_needs_operator":false}
            ]}
            """.formatted(PROJECT_MARK);

    private static final String DETAIL_JSON = """
            {"project_id":"pm-mcp-clients","display_name":"pm-mcp-clients",%s,
             "plans":[{"plan_id":"pln-a","title":"Fix relay","current_phase":"execute","phase_state":"running",
                       "epic_id":"epc-rh","epic_title":"Relay Hardening"}],
             "epics":[{"epic_id":"epc-rh","title":"Relay Hardening",%s,
                       "plans":[{"plan_id":"pln-a","title":"Fix relay","current_phase":"execute",
                                 "phase_state":"running"}]},
                      {"epic_id":"epc-plain","title":"Unmarked work","plans":[]}],
             "alongside_landings":[]}
            """.formatted(PROJECT_MARK, EPIC_MARK);

    private static final String EXPLORER_JSON = """
            {"favourites":[],"recent":[],"being_added":[],"all_projects":[
              {"project_id":"pm-mcp-clients","display_name":"pm-mcp-clients","readiness":"ready",%s},
              {"project_id":"pm-mcp-core","display_name":"pm-mcp-core","readiness":"ready"}
            ]}
            """.formatted(PROJECT_MARK);

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
    }

    @AfterEach
    void tearDown() throws Exception {
        fixture.close();
    }

    private String run(String projects, String... args) throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, projects);
            } else if ("/api/v1/projects/pm-mcp-clients".equals(request.target())) {
                response.json(200, DETAIL_JSON);
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\","
                        + "\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":4}");
            } else {
                response.send(404, null, "");
            }
        });
        var context = new OperatorContext(fixture.environment(), tempDir, true);
        var exit = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        assertEquals(0, exit, err.toString());
        return out.toString();
    }

    private static String lineWith(String output, String text) {
        return output.lines().filter(line -> line.contains(text)).findFirst()
                .orElseThrow(() -> new AssertionError("no line with " + text + " in:\n" + output));
    }

    @Test
    @DisplayName("status prints [CL] on the marked project's overview line and no brackets on the other")
    void overviewLine() throws Exception {
        var output = run(PROJECTS_JSON, "status");

        assertAll(
                () -> assertTrue(lineWith(output, "pm-mcp-clients ").contains("[CL] pm-mcp-clients"), output),
                () -> assertFalse(lineWith(output, "pm-mcp-core").contains("["), output));
    }

    @Test
    @DisplayName("status by epic prints [RH] before the marked epic and no brackets before the other")
    void epicLine() throws Exception {
        var output = run(PROJECTS_JSON, "status", "--by", "epic");

        assertAll(
                () -> assertTrue(lineWith(output, "Relay Hardening").contains("[RH] "), output),
                () -> assertFalse(lineWith(output, "Unmarked work").contains("["), output));
    }

    @Test
    @DisplayName("the projects listing leads a marked project's row with its mark")
    void projectsListing() throws Exception {
        var output = run(EXPLORER_JSON, "projects", "--list");

        assertAll(
                () -> assertTrue(lineWith(output, "pm-mcp-clients").strip().startsWith("[CL] "), output),
                () -> assertFalse(lineWith(output, "pm-mcp-core").contains("["), output));
    }

    @Test
    @DisplayName("the project level names the project and its epics with their marks")
    void projectWorkLevel() throws Exception {
        var level = new ProjectWorkLevel(ProjectDetailResponse.fromJson(DETAIL_JSON), true);

        var title = level.level("en").title();
        var rows = level.rows("en", CLOCK, false).stream().map(TuiRow::line).toList();

        assertAll(
                () -> assertTrue(title.contains("[CL] pm-mcp-clients"), title),
                () -> assertTrue(rows.stream().anyMatch(line -> line.contains("[RH] ")
                        && line.contains("Relay Hardening")), rows.toString()),
                () -> assertTrue(rows.stream().anyMatch(line -> line.contains("Unmarked work")
                        && !line.contains("[")), rows.toString()));
    }

    @Test
    @DisplayName("an ended epic keeps its mark in the ended work")
    void endedWorkLevel() throws Exception {
        var level = new EndedWorkLevel(EndedWorkPage.fromJson("""
                {"project_id":"pm-mcp-clients","page":1,"total_pages":1,"has_older":false,"has_newer":false,
                 "items":[{"id":"epc-rh","kind":"epic","title":"Relay Hardening","terminal_reason":"completed",
                           "ended_at":"2026-12-22T10:00:00Z",%s},
                          {"id":"pln-b","kind":"plan","title":"Ship docs","outcome":"merged",
                           "ended_at":"2026-12-22T09:00:00Z"}]}
                """.formatted(EPIC_MARK)));

        var rows = level.rows("en", CLOCK, false).stream().map(TuiRow::line).toList();

        assertAll(
                () -> assertTrue(rows.stream().anyMatch(line -> line.contains("[RH] ")
                        && line.contains("Relay Hardening")), rows.toString()),
                () -> assertTrue(rows.stream().anyMatch(line -> line.contains("Ship docs")
                        && !line.contains("[")), rows.toString()));
    }

    @Test
    @DisplayName("a need that belongs to a marked epic names it with its mark")
    void needsRow() throws Exception {
        var needs = NeedsOperatorPage.fromJson("""
                {"page":1,"total_pages":1,"has_older":false,"has_newer":false,"total":1,
                 "items":[{"kind":"findings","epic":{"id":"epc-rh","title":"Relay Hardening",%s},
                           "since":"2026-12-22T11:00:00Z","blocks":"epic"}]}
                """.formatted(EPIC_MARK));
        var level = new ProjectsOverviewLevel(List.of(), needs, null, null, List.of(), List.of());

        var rows = level.rows("en", CLOCK, 120, 40, Set.of()).stream().map(TuiRow::line).toList();

        assertTrue(rows.stream().anyMatch(line -> line.contains("[RH] Relay Hardening")), rows.toString());
    }
}
