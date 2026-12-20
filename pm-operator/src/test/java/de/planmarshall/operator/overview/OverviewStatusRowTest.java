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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;

import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.OverviewStateStore;
import de.planmarshall.operator.overview.OverviewFullScreenApp.InitialSelection;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * A refusal, disabled reason or dropped-mnemonic note is drawn in a status row that belongs to the
 * frame and stays visible whatever the list length, selection or scroll position
 * ({@code doc/design/terminal-client/15-overview.adoc#full-screen-layout}). The next key clears it.
 */
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
@DisplayName("Overview status row")
class OverviewStatusRowTest {

    private static final String PROJECT_ID = "pm-mcp-clients";
    private static final int PLAN_COUNT = 60;

    private RuntimeFixture fixture;
    private final Clock clock = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        writeLiveRecord();
        fixture.writeToken("test-token");
        var plans = new ArrayList<String>();
        for (int index = 0; index < PLAN_COUNT; index++) {
            var title = Generators.letterStrings(6, 12).next();
            plans.add("""
                                {"plan_id":"pln-%d","title":"%s","current_phase":"execute","phase_state":"running",\
                                "tasks_done":1,"tasks_total":3,"phase_entered_at":"2026-10-20T11:00:00Z",\
                                "running_since":"2026-10-20T10:00:00Z"}""".formatted(index, title));
        }
        var projects = """
                            {"projects":[{"project_id":"%s","display_name":"Project One","active_plans_count":%d,
                              "active_epics_count":0,"needs_operator_count":0,"needs_operator_summary":null,
                              "setup_needs_operator":false,"last_activity_at":"2026-10-20T11:30:00Z"}]}
                            """.formatted(PROJECT_ID, PLAN_COUNT);
        var detail = """
                            {"project_id":"%s","display_name":"Project One","plans":[%s],"epics":[],
                              "alongside_landings":[]}""".formatted(PROJECT_ID, String.join(",", plans));
        fixture.start((request, response) -> {
            var path = request.target();
            if ("/api/v1/projects".equals(path)) {
                response.json(200, projects);
            } else if (("/api/v1/projects/" + PROJECT_ID).equals(path)) {
                response.json(200, detail);
            } else if (("/api/v1/projects/" + PROJECT_ID + "/ended?page=1").equals(path)) {
                response.json(200, "{\"project_id\":\"" + PROJECT_ID + "\",\"page\":1,\"total_pages\":1,"
                                    + "\"has_newer\":false,\"has_older\":false,\"items\":[]}");
            } else if ("/api/v1/reports".equals(path)) {
                response.json(200, "{\"unread_count\":0,\"items\":[]}");
            } else if ("/api/v1/machine/needs-operator".equals(path)) {
                response.json(200, "{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,"
                                    + "\"total\":0,\"items\":[]}");
            } else {
                response.send(404, "application/json", "{\"error\":\"not_found\"}");
            }
        });
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private void writeLiveRecord() throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(),
                            "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                                                + self.info().startInstant().orElseThrow() + "\"}");
    }

    private OperatorContext createContext(VirtualScreenTerminal virtual) {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        return new OperatorContext(env, fixture.base().getParent(), true,
                            ClientEnvironment.capture(env), virtual::terminal, null);
    }

    private OverviewFullScreenApp refusedOverview(VirtualScreenTerminal virtual) throws Exception {
        var context = createContext(virtual);
        var app = new OverviewFullScreenApp(context, virtual.terminal(),
                            new InitialSelection(PROJECT_ID, null, false), clock,
                            new OverviewStateStore(context.stateDirectory()), context.noticeBuffer());
        app.loadInitialData(context.runtime(false));
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind());
        app.stack().select("pln-0");
        assertTrue(app.keyHandler().handle(TuiKeyAction.OPEN), "the key was handled");
        return app;
    }

    @ParameterizedTest(name = "{0}x{1}, selected row {2}")
    @CsvSource({"80, 24, 0", "80, 24, 30", "80, 24, 59",
                        "120, 40, 0", "120, 40, 30", "120, 40, 59",
                        "200, 50, 0", "200, 50, 30", "200, 50, 59"})
    @DisplayName("a refusal row stays in the viewport whatever the selection and scroll position")
    void refusalStaysInTheViewport(int columns, int rows, int selected) throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var app = refusedOverview(virtual);
            app.stack().select("pln-" + selected);

            var lines = new TuiLayout("en").render(app.buildScreen(), columns, rows);
            var text = String.join("\n", lines.stream().map(Object::toString).toList());
            var refusal = ErrorTexts.title("en", "not_found");

            assertAll(
                                () -> assertEquals(rows, lines.size(), "draws exactly the terminal's rows"),
                                () -> assertTrue(text.contains(refusal),
                                                    "the refusal row is in the viewport at " + columns + "x" + rows
                                                                        + " with row " + selected + " selected:\n" + text),
                                () -> assertTrue(lines.subList(2, rows - 2).stream()
                                                                        .anyMatch(line -> line.toString().contains(refusal)),
                                                    "the refusal is drawn in the body frame, above the footer rule:\n"
                                                                        + text));
        }
    }

    @Test
    @DisplayName("the next key clears the refusal note")
    void nextKeyClearsTheNote() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var app = refusedOverview(virtual);
            app.stack().select("pln-" + (PLAN_COUNT - 1));
            var layout = new TuiLayout("en");
            var before = String.join("\n", layout.render(app.buildScreen(), 120, 40).stream()
                                .map(Object::toString).toList());
            assertTrue(before.contains(ErrorTexts.title("en", "not_found")), before);

            assertTrue(app.keyHandler().handle(TuiKeyAction.MOVE_UP));

            var after = String.join("\n", layout.render(app.buildScreen(), 120, 40).stream()
                                .map(Object::toString).toList());
            assertFalse(after.contains(ErrorTexts.title("en", "not_found")), after);
        }
    }
}
