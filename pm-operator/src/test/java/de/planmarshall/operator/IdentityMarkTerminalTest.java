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
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.overview.EndedWorkPage;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.epicview.EpicViewLevel;
import de.planmarshall.operator.overview.EndedWorkLevel;
import de.planmarshall.operator.overview.ProjectWorkLevel;
import de.planmarshall.operator.overview.ProjectsOverviewLevel;
import de.planmarshall.operator.projects.ProjectsExplorerLevel;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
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
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
class IdentityMarkTerminalTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-22T12:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();

    private String projectLetters;
    private String epicLetters;
    private String marked;
    private String plain;
    private String epicId;
    private String epicTitle;
    private String plainEpicTitle;
    private String planTitle;

    @BeforeEach
    void setUp() throws IOException {
        projectLetters = Generators.fixedValues("CL", "PM", "QT", "Z2").next();
        epicLetters = Generators.fixedValues("RH", "DK", "WV", "A7").next();
        marked = "alpha-" + word();
        plain = "bravo-" + word();
        epicId = "epic-" + word();
        epicTitle = "Relay " + word();
        plainEpicTitle = "Unmarked " + word();
        planTitle = "Repair " + word();
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
    }

    @AfterEach
    void tearDown() throws Exception {
        fixture.close();
    }

    private static String word() {
        return Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
    }

    private static String mark(String member, String letters, String colour) {
        return "\"" + member + "\":{\"letters\":\"" + letters + "\",\"colour\":\"" + colour + "\"}";
    }

    private String projectMark(String member) {
        return mark(member, projectLetters, "indigo");
    }

    private String epicMark(String member) {
        return mark(member, epicLetters, "tone:1");
    }

    private String projectBracket() {
        return "[" + projectLetters + "] ";
    }

    private String epicBracket() {
        return "[" + epicLetters + "] ";
    }

    private String projectsJson() {
        return """
                            {"projects":[
                              {"project_id":"%1$s","display_name":"%1$s","active_plans_count":1,
                               "active_epics_count":1,"needs_operator_count":0,"setup_needs_operator":false,%3$s},
                              {"project_id":"%2$s","display_name":"%2$s","active_plans_count":0,
                               "active_epics_count":0,"needs_operator_count":0,"setup_needs_operator":false}
                            ]}
                            """.formatted(marked, plain, projectMark("mark"));
    }

    private String detailJson() {
        return """
                            {"project_id":"%1$s","display_name":"%1$s",%2$s,
                             "plans":[{"plan_id":"pln-a","title":"%6$s","current_phase":"execute","phase_state":"running",
                                       "epic_id":"%3$s","epic_title":"%4$s",%8$s}],
                             "epics":[{"epic_id":"%3$s","title":"%4$s",%7$s,
                                       "plans":[{"plan_id":"pln-a","title":"%6$s","current_phase":"execute",
                                                 "phase_state":"running"}]},
                                      {"epic_id":"epc-plain","title":"%5$s","plans":[]}],
                             "alongside_landings":[]}
                            """.formatted(marked, projectMark("mark"), epicId, epicTitle, plainEpicTitle, planTitle,
                            epicMark("mark"), epicMark("epic_mark"));
    }

    private String explorerJson() {
        return """
                            {"favourites":[],"recent":[],"being_added":[],"all_projects":[
                              {"project_id":"%1$s","display_name":"%1$s","readiness":"ready",%3$s},
                              {"project_id":"%2$s","display_name":"%2$s","readiness":"ready"}
                            ]}
                            """.formatted(marked, plain, projectMark("mark"));
    }

    private String epicResourceJson() {
        return """
                            {"epic_id":"%1$s","project_id":"%2$s","display_name":"%2$s","state":"running",
                             "auto_start":true,"overlap_max_files":0,"scope":3,"running":1,
                             "workstreams":[],"sources":[],"landings":0,
                             "findings":{"new":0,"open":0,"kept":0},"watches":{"new":0,"open":0,"kept":0},
                             "events":[],%3$s,%4$s}
                            """.formatted(epicId, marked, epicMark("mark"), projectMark("project_mark"));
    }

    private String endedJson() {
        return """
                            {"project_id":"%1$s","page":1,"total_pages":1,"has_older":false,"has_newer":false,%4$s,
                             "items":[{"id":"%2$s","kind":"epic","title":"%3$s","terminal_reason":"completed",
                                       "ended_at":"2026-12-22T10:00:00Z",%5$s},
                                      {"id":"pln-b","kind":"plan","title":"%6$s","outcome":"merged",
                                       "ended_at":"2026-12-22T09:00:00Z"}]}
                            """.formatted(marked, epicId, epicTitle, projectMark("mark"), epicMark("mark"), planTitle);
    }

    private void serve(Map<String, String> documents) throws IOException {
        fixture.start((request, response) -> {
            var body = documents.get(request.target());
            if (body != null) {
                response.json(200, body);
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\","
                                    + "\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":4}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    private String run(Map<String, String> documents, String... args) throws Exception {
        serve(documents);
        var context = new OperatorContext(fixture.environment(), tempDir, true);
        var exit = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        assertEquals(0, exit, err.toString());
        return out.toString();
    }

    private Map<String, String> overviewDocuments() {
        return Map.of("/api/v1/projects", projectsJson(), "/api/v1/projects/" + marked, detailJson());
    }

    private static String lineWith(String output, String text) {
        return output.lines().filter(line -> line.contains(text)).findFirst()
                            .orElseThrow(() -> new AssertionError("no line with " + text + " in:\n" + output));
    }

    private static boolean anyLine(List<String> lines, String... texts) {
        return lines.stream().anyMatch(line -> List.of(texts).stream().allMatch(line::contains));
    }

    private static boolean unmarkedLine(List<String> lines, String text) {
        return lines.stream().anyMatch(line -> line.contains(text) && !line.contains("["));
    }

    @Nested
    @DisplayName("in the printed views")
    class Printed {

        @Test
        @DisplayName("status prints the letters before a marked project and epic and none before the other")
        void overviewLine() throws Exception {
            // The letters the requirement names, so the printed form is pinned as written there.
            projectLetters = "CL";

            var output = run(overviewDocuments(), "status");

            assertAll(
                                () -> assertTrue(output.contains("[CL] " + marked), output),
                                () -> assertTrue(output.contains("epic " + epicBracket() + epicTitle), output),
                                () -> assertFalse(lineWith(output, plain).contains("["), output));
        }

        @Test
        @DisplayName("status by epic prints the letters before the marked epic and none before the other")
        void epicLine() throws Exception {
            var output = run(overviewDocuments(), "status", "--by", "epic");

            assertAll(
                                () -> assertTrue(lineWith(output, epicTitle).contains(epicBracket()), output),
                                () -> assertFalse(lineWith(output, plainEpicTitle).contains("["), output));
        }

        @Test
        @DisplayName("status by epic puts the mark first in the epic's row and keeps the titles in one column")
        void epicLineLeadsWithTheMark() throws Exception {
            var output = run(overviewDocuments(), "status", "--by", "epic");

            var markedRow = lineWith(output, epicTitle);
            var plainRow = lineWith(output, plainEpicTitle);
            assertAll(
                                () -> assertTrue(markedRow.strip().startsWith(epicBracket()), output),
                                () -> assertEquals(markedRow.indexOf(epicTitle), plainRow.indexOf(plainEpicTitle), output));
        }

        @Test
        @DisplayName("status by epic takes the mark's cells from a cut title, so a mark never widens the row")
        void markedEpicLineIsNoWider() throws Exception {
            // A long phase leaves the title less than its 30 cells, so the row has nothing to spare.
            var phase = Generators.letterStrings(20, 20).next().toLowerCase(Locale.ROOT);
            var longTitle = "Marked " + Generators.letterStrings(40, 40).next();
            var longPlainTitle = "Unmarked " + Generators.letterStrings(40, 40).next();
            var detail = """
                                {"project_id":"%1$s","display_name":"%1$s",
                                 "plans":[{"plan_id":"pln-a","title":"%2$s","current_phase":"%3$s","phase_state":"running"}],
                                 "epics":[{"epic_id":"%4$s","title":"%5$s",%6$s"plans":[]}],
                                 "alongside_landings":[]}
                                """;
            var documents = Map.of("/api/v1/projects", projectsJson(),
                                "/api/v1/projects/" + marked,
                                detail.formatted(marked, planTitle, phase, epicId, longTitle, epicMark("mark") + ","),
                                "/api/v1/projects/" + plain,
                                detail.formatted(plain, planTitle, phase, "epc-plain", longPlainTitle, ""));

            var output = run(documents, "status", "--by", "epic");

            var markedRow = lineWith(output, "Marked ");
            var plainRow = lineWith(output, "Unmarked ");
            assertAll(
                                () -> assertTrue(markedRow.strip().startsWith(epicBracket()), output),
                                () -> assertEquals(plainRow.length(), markedRow.length(), output),
                                () -> assertTrue(markedRow.length() <= 80, output));
        }

        @Test
        @DisplayName("the ended work of a project names the project and its ended epic with their marks")
        void endedWork() throws Exception {
            var output = run(Map.of("/api/v1/projects/" + marked + "/ended?page=1", endedJson()),
                                "status", "--ended", "--project", marked);

            assertAll(
                                () -> assertTrue(output.contains(projectBracket() + marked), output),
                                () -> assertTrue(output.contains(epicBracket() + epicTitle), output),
                                () -> assertFalse(lineWith(output, planTitle).contains("["), output));
        }

        @Test
        @DisplayName("the projects listing leads a marked project's row with its mark")
        void projectsListing() throws Exception {
            var output = run(Map.of("/api/v1/projects", explorerJson()), "projects", "--list");

            assertAll(
                                () -> assertTrue(lineWith(output, marked).strip().startsWith(projectBracket()), output),
                                () -> assertFalse(lineWith(output, plain).contains("["), output));
        }

        @Test
        @DisplayName("the projects listing keeps the names in one column when only some rows carry a mark")
        void projectsListingAligned() throws Exception {
            var output = run(Map.of("/api/v1/projects", explorerJson()), "projects", "--list");

            assertEquals(lineWith(output, marked).indexOf(marked), lineWith(output, plain).indexOf(plain), output);
        }

        @Test
        @DisplayName("the running epics list prints each epic's mark before its title")
        void runningEpics() throws Exception {
            var output = run(Map.of("/api/v1/epics",
                                "{\"epics\":[{\"id\":\"%s\",\"title\":\"%s\",\"running_plans_count\":%d,%s}]}"
                                                    .formatted(epicId, epicTitle, Generators.integers(1, 9).next(), epicMark("mark"))), "epic");

            assertTrue(output.contains(epicBracket() + epicTitle), output);
        }

        @Test
        @DisplayName("a printed epic names the epic and its project with their marks")
        void epicResource() throws Exception {
            var output = run(Map.of("/api/v1/epics/" + epicId, epicResourceJson()), "epic", epicId);

            assertAll(
                                () -> assertTrue(output.contains(epicBracket() + epicId), output),
                                () -> assertTrue(output.contains(projectBracket() + marked), output));
        }

        @Test
        @DisplayName("an epic read as its process names the epic and its project with their marks")
        void epicProcess() throws Exception {
            var process = """
                                {"epic_id":"%1$s","title":"%2$s","project":"%3$s","state":"running","running_plans":[],
                                 "staged_plans":[],"review_ready":false,"alongside_landings":[],%4$s,%5$s}
                                """.formatted(epicId, epicTitle, marked, epicMark("mark"), projectMark("project_mark"));

            var output = run(Map.of("/api/v1/epics/" + epicId + "/process", process), "epic", epicId);

            assertAll(
                                () -> assertTrue(output.contains(epicBracket() + epicTitle), output),
                                () -> assertTrue(output.contains(projectBracket() + marked), output));
        }

        @Test
        @DisplayName("the project selector lists a marked project with its mark")
        void projectSelector() throws Exception {
            serve(Map.of("/api/v1/projects", explorerJson()));
            try (var terminal = VirtualScreenTerminal.create(120, 30)) {
                var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true,
                                    ClientEnvironment.capture(fixture.environment()), () -> {
                                        throw new IllegalStateException("a scoped terminal must be used");
                                    }, null);
                context.useTerminal(terminal.terminal());
                terminal.type("1\n");

                ProjectSelector.rewrite(context, new PrintWriter(out), new PrintWriter(err),
                                    new String[]{"plans", "--project", "?"});

                assertTrue(out.toString().contains(projectBracket() + marked), out.toString());
            }
        }
    }

    @Nested
    @DisplayName("in the full-screen levels")
    class Levels {

        @Test
        @DisplayName("the project level names the project and its epics with their marks")
        void projectWorkLevel() throws Exception {
            var level = new ProjectWorkLevel(ProjectDetailResponse.fromJson(detailJson()), true);

            var title = level.level("en").title();
            var rows = level.rows("en", CLOCK, false).stream().map(TuiRow::line).toList();

            assertAll(
                                () -> assertTrue(title.contains(projectBracket() + marked), title),
                                () -> assertTrue(anyLine(rows, epicBracket(), epicTitle), rows.toString()),
                                () -> assertTrue(unmarkedLine(rows, plainEpicTitle), rows.toString()));
        }

        @Test
        @DisplayName("the ended work names its project in the title and keeps an ended epic's mark")
        void endedWorkLevel() throws Exception {
            var level = new EndedWorkLevel(EndedWorkPage.fromJson(endedJson()));

            var title = level.level("en").title();
            var rows = level.rows("en", CLOCK, false).stream().map(TuiRow::line).toList();

            assertAll(
                                () -> assertTrue(title.contains(projectBracket() + marked), title),
                                () -> assertTrue(anyLine(rows, epicBracket(), epicTitle), rows.toString()),
                                () -> assertTrue(unmarkedLine(rows, planTitle), rows.toString()));
        }

        @Test
        @DisplayName("the overview leads every plan row, where projects mix, with its project's mark")
        void planRowsOfTheOverview() throws Exception {
            var running = "Running " + word();
            var paused = "Paused " + word();
            var other = "Other " + word();
            var detail = """
                                {"project_id":"%1$s","display_name":"%1$s",%4$s,"epics":[],"alongside_landings":[],
                                 "plans":[{"plan_id":"pln-r","title":"%2$s","current_phase":"execute","phase_state":"running"},
                                          {"plan_id":"pln-p","title":"%3$s","current_phase":"execute","phase_state":"paused"}]}
                                """.formatted(marked, running, paused, projectMark("mark"));
            var plainDetail = """
                                {"project_id":"%1$s","display_name":"%1$s","epics":[],"alongside_landings":[],
                                 "plans":[{"plan_id":"pln-o","title":"%2$s","current_phase":"execute","phase_state":"running"}]}
                                """.formatted(plain, other);
            var level = new ProjectsOverviewLevel(List.of(), null,
                                List.of(ProjectDetailResponse.fromJson(detail), ProjectDetailResponse.fromJson(plainDetail)),
                                List.of(EndedWorkPage.fromJson(endedJson())));

            var rows = level.rows("en", CLOCK, 120, 40, Set.of()).stream().map(TuiRow::line).toList();

            assertAll(
                                () -> assertTrue(anyLine(rows, projectBracket() + running), rows.toString()),
                                () -> assertTrue(anyLine(rows, projectBracket() + paused), rows.toString()),
                                () -> assertTrue(anyLine(rows, projectBracket() + planTitle), rows.toString()),
                                () -> assertTrue(unmarkedLine(rows, other), rows.toString()));
        }

        @Test
        @DisplayName("a need that belongs to a marked epic names it with its mark")
        void needOfAnEpic() throws Exception {
            var rows = needRows("\"epic\":{\"id\":\"%s\",\"title\":\"%s\",%s}"
                                .formatted(epicId, epicTitle, epicMark("mark")));

            assertTrue(anyLine(rows, epicBracket() + epicTitle), rows.toString());
        }

        @Test
        @DisplayName("a need of a plan names the marked project it belongs to")
        void needOfAPlan() throws Exception {
            var rows = needRows("\"project\":{\"id\":\"%s\",%s},\"plan\":{\"id\":\"pln-a\",\"title\":\"%s\"}"
                                .formatted(marked, projectMark("mark"), planTitle));

            assertTrue(anyLine(rows, projectBracket() + planTitle), rows.toString());
        }

        private List<String> needRows(String places) throws Exception {
            var needs = NeedsOperatorPage.fromJson("""
                                {"page":1,"total_pages":1,"has_older":false,"has_newer":false,"total":1,
                                 "items":[{"kind":"findings",%s,"since":"2026-12-22T11:00:00Z","blocks":"epic"}]}
                                """.formatted(places));
            var level = new ProjectsOverviewLevel(List.of(), needs, null, null, List.of(), List.of());
            return level.rows("en", CLOCK, 120, 40, Set.of()).stream().map(TuiRow::line).toList();
        }

        @Test
        @DisplayName("the epic view names the epic and its project with their marks")
        void epicViewLevel() throws Exception {
            var view = new EpicViewLevel(CLOCK, EpicResource.fromJson(epicResourceJson()));

            var title = view.level("en").title();
            var summary = view.rows("en").getFirst().line();

            assertAll(
                                () -> assertTrue(title.contains(projectBracket() + marked), title),
                                () -> assertTrue(title.contains(epicBracket() + epicId), title),
                                () -> assertTrue(summary.contains(epicBracket() + epicId), summary));
        }

        @Test
        @DisplayName("the projects explorer leads a marked project's row with its mark")
        void explorerLevel() throws Exception {
            var level = ProjectsExplorerLevel.byName(ProjectExplorer.fromJson(explorerJson()));

            var rows = level.rows("en", CLOCK).stream().map(TuiRow::line).toList();

            assertAll(
                                () -> assertTrue(anyLine(rows, projectBracket() + marked), rows.toString()),
                                () -> assertTrue(unmarkedLine(rows, plain), rows.toString()));
        }
    }
}
