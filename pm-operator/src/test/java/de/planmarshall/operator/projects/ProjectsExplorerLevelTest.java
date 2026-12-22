/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.projects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

import de.planmarshall.api.project.BeingAddedProject;
import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.api.project.ProjectReadiness;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("ProjectsExplorerLevel")
@EnableGeneratorController
class ProjectsExplorerLevelTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);

    @Test
    @DisplayName("renders Being added, Favourites, Recent, and All projects by name")
    void rendersTheFourGroups() {
        var explorer = new ProjectExplorer(
                            List.of(project("pm-mcp-clients", true, ProjectReadiness.READY, 2, 3, 1,
                                                "2026-10-20T11:58:00Z")),
                            List.of(project("plan-marshall", false, ProjectReadiness.SETUP_NEEDS, 1, 0, 0,
                                                "2026-10-19T10:00:00Z")),
                            List.of(project("API-Sheriff", false, ProjectReadiness.READY, 0, 0, 0,
                                                "2026-09-12T10:00:00Z"),
                                                project("legacy-portal", false, ProjectReadiness.RELEASED, 0, 0, 0,
                                                                    "2026-08-17T10:00:00Z"),
                                                project("pm-mcp-clients", true, ProjectReadiness.READY, 2, 3, 1,
                                                                    "2026-10-20T11:58:00Z")),
                            List.of(new BeingAddedProject("~/git/cui-parent", "Identity", 2, 10, null, null, null)));

        var rows = new ProjectsExplorerLevel(explorer, false).rows("en", CLOCK);
        var text = String.join("\n", rows.stream().map(TuiRow::line).toList());

        assertTrue(text.contains("Being added"), text);
        assertTrue(text.contains("~/git/cui-parent"), text);
        assertTrue(text.contains("Identity (2 of 10)"), text);
        assertTrue(text.contains("Favourites"), text);
        assertTrue(text.contains("pm-mcp-clients"), text);
        assertTrue(text.contains("needs you: 2"), text);
        assertTrue(text.contains("3 plans \u00b7 1 epic"), text);
        assertTrue(text.contains("2 min ago"), text);
        assertTrue(text.contains("Recent"), text);
        assertTrue(text.contains("plan-marshall"), text);
        assertTrue(text.contains("setup needs: credential sonar"), text);
        assertTrue(text.contains("All projects \u00b7 by name"), text);
        assertTrue(text.contains("legacy-portal"), text);
        assertTrue(text.contains("released"), text);
    }

    @Test
    @DisplayName("All projects orders by name or by most used")
    void ordersAllProjects() {
        var explorer = new ProjectExplorer(List.of(), List.of(),
                            List.of(project("zeta", false, ProjectReadiness.READY, 0, 0, 0, "2026-10-20T10:00:00Z"),
                                                project("alpha", false, ProjectReadiness.READY, 0, 0, 0,
                                                                    "2026-10-18T10:00:00Z")),
                            List.of());

        var byName = new ProjectsExplorerLevel(explorer, false).rows("en", CLOCK);
        var byUsage = new ProjectsExplorerLevel(explorer, true).rows("en", CLOCK);

        assertTrue(indexOf(byName, "alpha") < indexOf(byName, "zeta"));
        assertTrue(indexOf(byUsage, "zeta") < indexOf(byUsage, "alpha"));
        assertTrue(byUsage.stream().anyMatch(row -> row.line().contains("All projects \u00b7 most used")),
                            byUsage.toString());
    }

    @Test
    @DisplayName("an empty machine shows the empty text naming its act")
    void emptyExplorer() {
        var rows = new ProjectsExplorerLevel(new ProjectExplorer(List.of(), List.of(), List.of(), List.of()), false)
                            .rows("en", CLOCK);
        assertEquals(1, rows.size());
        assertEquals(ProjectsExplorerLevel.EMPTY_ROW_ID, rows.getFirst().id());
        assertTrue(rows.getFirst().line().contains("No project is enrolled yet."));
        assertTrue(rows.getFirst().line().contains("+ add"), rows.getFirst().line());
    }

    @Test
    @DisplayName("a project whose setup still needs something never reads ready")
    void readinessAgreesWithOverview() {
        var setupPending = new EnrolledProject("plan-marshall", "plan-marshall", null,
                            ProjectReadiness.READY, "setup needs you", 1, 0, 1, null, false, false, null);
        var explorer = new ProjectExplorer(List.of(), List.of(), List.of(setupPending), List.of());
        var rows = new ProjectsExplorerLevel(explorer, false).rows("en", CLOCK);
        var line = rows.stream().filter(row -> row.line().contains("plan-marshall"))
                            .map(TuiRow::line).findFirst().orElseThrow();
        assertTrue(line.contains("setup needs"), line);
        assertFalse(line.contains(" \u00b7 ready"), line);
    }

    @Test
    @DisplayName("row ids resolve to their project or onboarding run")
    void resolvesRows() {
        var being = new BeingAddedProject("/home/oliver/git/cui-parent", "Identity", 2, 10, null, null, null);
        var project = project("pm-mcp-clients", true, ProjectReadiness.READY, 0, 0, 0, null);
        var level = new ProjectsExplorerLevel(new ProjectExplorer(List.of(project), List.of(), List.of(project),
                            List.of(being)), false);

        var allRowId = ProjectsExplorerLevel.allProjectRowId("pm-mcp-clients");
        var favouriteRowId = ProjectsExplorerLevel.projectRowId(ProjectsExplorerLevel.GROUP_FAVOURITES,
                            "pm-mcp-clients");
        assertEquals(project, level.projectOf(allRowId));
        assertEquals(project, level.projectOf(favouriteRowId));
        assertNotEquals(allRowId, favouriteRowId, "the same project in two groups needs two row ids");
        assertEquals(being, level.beingAddedOf(ProjectsExplorerLevel.BEING_ADDED_PREFIX + being.checkoutPath()));
        assertTrue(ProjectsExplorerLevel.isHeader(ProjectsExplorerLevel.GROUP_ALL_ID));
        assertFalse(ProjectsExplorerLevel.isHeader(allRowId));
        assertTrue(ProjectsExplorerLevel.isSelectable(allRowId));
        assertNotNull(ProjectsExplorerLevel.firstSelectableId(level.rows("en", CLOCK)));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
                        en | needs you: 2 · ready · 3 plans · 1 epic · 2 min ago
                        de | braucht dich: 2 · bereit · 3 Pläne · 1 Epic · vor 2 min
                        """)
    @DisplayName("a project that needs the operator names the need in words, at 120 and 100 columns and below")
    void needInWords(String locale, String expectedFacts) {
        var projectId = "p" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var explorer = new ProjectExplorer(
                            List.of(project(projectId, true, ProjectReadiness.READY, 2, 3, 1,
                                                "2026-10-20T11:58:00Z")),
                            List.of(), List.of(), List.of());
        var row = new ProjectsExplorerLevel(explorer, false).rows(locale, CLOCK).stream()
                            .filter(candidate -> candidate.id().endsWith(projectId))
                            .findFirst().orElseThrow();
        var layout = row.layout();
        assertNotNull(layout, "the explorer row carries the grid");
        var facts = layout.cells().stream().filter(cell -> cell.kind() == RowLayout.Kind.FACTS)
                            .map(RowLayout.Cell::text).findFirst().orElseThrow();

        assertEquals(expectedFacts, facts, "the need is named in words, once");
        for (var columns : new int[]{120, 100}) {
            var drawn = text(layout.compose(columns, true));
            assertTrue(drawn.contains(expectedFacts), "at " + columns + " columns: " + drawn);
        }
        assertEquals("\u2605 " + projectId + " " + expectedFacts, text(layout.compose(80, false)),
                            "below 100 columns the row is the plain one, with no grid applied");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
                        en | needs you: 2
                        de | braucht dich: 2
                        """)
    @DisplayName("a long project id leaves the need words whole at 80 and at 60 columns")
    void longIdKeepsTheNeedWords(String locale, String expectedNeed) {
        var projectId = "p" + Generators.letterStrings(70, 90).next().toLowerCase(Locale.ROOT);
        assertTrue(projectId.length() >= 70, projectId);
        var explorer = new ProjectExplorer(
                            List.of(project(projectId, false, ProjectReadiness.READY, 2, 0, 0,
                                                "2026-10-20T11:58:00Z")),
                            List.of(), List.of(), List.of());
        var row = new ProjectsExplorerLevel(explorer, false).rows(locale, CLOCK).stream()
                            .filter(candidate -> candidate.id().endsWith(projectId))
                            .findFirst().orElseThrow();
        var layout = row.layout();
        assertNotNull(layout, "the explorer row carries the grid");

        for (var columns : new int[]{80, 60}) {
            var drawn = text(layout.compose(columns, false));
            assertTrue(drawn.contains(expectedNeed), "at " + columns + " columns: " + drawn);
        }
    }

    @Test
    @DisplayName("the row stays within its columns whatever the cut suffix needs, and the need words keep their count")
    void theReservedFactsKeepTheRowWithinItsColumns() {
        var locale = "en";
        var expectedNeed = "needs you: 2";
        for (var length : new int[]{62, 63, 64, 65, 66}) {
            var projectId = "p" + Generators.letterStrings(length - 1, length - 1).next()
                                .toLowerCase(Locale.ROOT);
            var explorer = new ProjectExplorer(
                                List.of(project(projectId, true, ProjectReadiness.READY, 2, 3, 1,
                                                    "2026-10-20T11:58:00Z")),
                                List.of(), List.of(), List.of());
            var layout = new ProjectsExplorerLevel(explorer, false).rows(locale, CLOCK).stream()
                                .filter(candidate -> candidate.id().endsWith(projectId))
                                .findFirst().orElseThrow().layout();
            assertNotNull(layout, "the explorer row carries the grid");

            for (var columns : new int[]{80, 60}) {
                for (var ascii : new boolean[]{false, true}) {
                    var drawn = text(layout.compose(columns, false, ascii));
                    assertTrue(TuiLayout.displayWidth(drawn) <= columns,
                                        "an id of " + length + " at " + columns + " columns, ascii=" + ascii
                                                            + ": " + drawn);
                    assertTrue(drawn.contains(expectedNeed),
                                        "an id of " + length + " at " + columns + " columns, ascii=" + ascii
                                                            + " lost the need words: " + drawn);
                }
            }
        }
    }

    private static String text(List<TuiSegment> segments) {
        var text = new StringBuilder();
        for (var segment : segments) {
            text.append(segment.text());
        }
        return text.toString();
    }

    private static int indexOf(List<TuiRow> rows, String projectId) {
        for (int index = 0; index < rows.size(); index++) {
            if (rows.get(index).id().equals(ProjectsExplorerLevel.allProjectRowId(projectId))) {
                return index;
            }
        }
        throw new AssertionError("row not found: " + projectId);
    }

    private static EnrolledProject project(String id, boolean favourite, ProjectReadiness readiness, int needs,
                        int plans, int epics, String lastActive) {
        return new EnrolledProject(id, id, null, readiness,
                            readiness == ProjectReadiness.SETUP_NEEDS ? "credential sonar" : null,
                            needs, plans, epics, lastActive != null ? Instant.parse(lastActive) : null,
                            favourite, readiness == ProjectReadiness.RELEASED, null);
    }
}
