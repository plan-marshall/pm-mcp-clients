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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.ConsoleNoticeBuffer;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.OverviewStateStore;
import de.planmarshall.operator.planview.ActivityKindsFixture;
import de.planmarshall.operator.reports.ReportsLevel;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiMenu;
import de.planmarshall.operator.tui.TuiMenuEntry;
import de.planmarshall.operator.tui.TuiScreenDriver;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * What {@code a} opens on the levels of ended work, a plan's activity and completion report, and
 * an alongside landing, and what the entry of that menu hands over to
 * ({@code doc/design/terminal-client/19-actions.adoc#full-screen}). The dialogues an entry hands
 * over to read from a terminal whose input has ended, so each leaves at once; what it opened is
 * read from the calls the runtime received.
 */
@DisplayName("OverviewActionsMenuTest")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class OverviewActionsMenuTest {

    @TempDir
    Path tempDir;

    private final Clock clock = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);
    private final List<String> calls = new CopyOnWriteArrayList<>();
    private final Map<String, String> bodyOf = new ConcurrentHashMap<>();

    private RuntimeFixture fixture;
    private OverviewFullScreenApp app;
    private TuiScreenDriver.KeyHandler keys;
    private OperatorContext context;
    private String project;
    private String plan;

    @BeforeEach
    void setUp() throws IOException {
        project = "proj-" + Generators.letterStrings(4, 8).next().toLowerCase();
        plan = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
        bodyOf.put("/api/v1/projects", "{\"projects\":[{\"project_id\":\"" + project + "\",\"display_name\":\""
                            + project + "\",\"active_plans_count\":1,\"active_epics_count\":0,\"needs_operator_count\":0,"
                            + "\"setup_needs_operator\":false}]}");
        bodyOf.put("/api/v1/reports", "{\"unread_count\":0,\"items\":[]}");
        fixture = RuntimeFixture.create();
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        fixture.writeToken("test-token");
        fixture.start(this::handle);
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private void handle(FakeRuntimeServer.Request request, FakeRuntimeServer.Response response) throws IOException {
        var path = request.target();
        calls.add(request.method() + " " + path);
        var body = bodyOf.get(path);
        if (body != null) {
            response.json(200, body);
        } else {
            response.send(404, null, "{\"error\":\"not_found\"}");
        }
    }

    private void open(OverviewFullScreenApp.InitialSelection selection) throws IOException {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream());
        context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), () -> terminal, null);
        app = new OverviewFullScreenApp(context, terminal, selection, clock,
                            new OverviewStateStore(context.stateDirectory()), new ConsoleNoticeBuffer());
        app.loadInitialData(context.runtime(false));
        keys = app.keyHandler();
    }

    private TuiMenu openMenu() {
        calls.clear();
        assertTrue(keys.handle(TuiKeyAction.ACTIONS));
        var menu = app.buildScreen().menu();
        assertNotNull(menu, "a opens a menu");
        return menu;
    }

    private static TuiMenuEntry entryFor(TuiMenu menu, String action) {
        return menu.entries().stream().filter(entry -> action.equals(entry.action())).findFirst()
                            .orElseThrow(() -> new AssertionError("no entry " + action + ": " + menu.entries()));
    }

    private void run(TuiMenuEntry entry) {
        calls.clear();
        assertTrue(keys.menu(entry.trigger()));
    }

    private List<String> callsContaining(String fragment) {
        return calls.stream().filter(call -> call.contains(fragment)).toList();
    }

    private String lastLine() {
        var status = app.buildScreen().status();
        return status == null ? "" : status.trim();
    }

    private static String endedPage(String projectId, String itemId, String kind) {
        return "{\"project_id\":\"" + projectId + "\",\"page\":1,\"total_pages\":1,\"has_newer\":false,"
                            + "\"has_older\":false,\"items\":[{\"id\":\"" + itemId + "\",\"kind\":\"" + kind
                            + "\",\"title\":\"" + itemId + "\",\"outcome\":\"merged\","
                            + "\"ended_at\":\"2026-10-19T10:00:00Z\"}]}";
    }

    private void openEnded(String itemId, String kind) throws IOException {
        bodyOf.put("/api/v1/projects/" + project + "/ended?page=1", endedPage(project, itemId, kind));
        open(OverviewFullScreenApp.InitialSelection.DEFAULT);
        app.openEnded(context.runtime(false), project);
        assertEquals(TuiLevel.Kind.ENDED, app.stack().level().kind());
        app.stack().select(itemId);
    }

    @Nested
    @DisplayName("a on ended work offers the read-only chat alone")
    class EndedWork {

        @Test
        @DisplayName("an ended plan's chat reads the plan's chat and returns to the ended work")
        void endedPlan() throws Exception {
            bodyOf.put("/api/v1/plans/" + plan + "/chat", archiveChat("plan", plan));
            openEnded(plan, "plan");

            var menu = openMenu();

            assertEquals(1, menu.entries().size(), menu.entries().toString());
            assertTrue(menu.entries().getFirst().label().contains(plan), menu.entries().toString());
            assertEquals(List.of(), calls, "opening the menu of ended work asks the runtime nothing");

            run(entryFor(menu, "chat"));

            assertFalse(callsContaining("POST /api/v1/plans/" + plan + "/chat").isEmpty(), calls.toString());
            assertNull(app.buildScreen().menu(), "the entry closes the menu");
            assertEquals(TuiLevel.Kind.ENDED, app.stack().level().kind());
        }

        @Test
        @DisplayName("an ended epic's chat reads the epic's chat, never a plan's")
        void endedEpic() throws Exception {
            var epic = "epic-" + Generators.letterStrings(4, 8).next().toLowerCase();
            bodyOf.put("/api/v1/epics/" + epic + "/chat", archiveChat("epic", epic));
            openEnded(epic, "epic");

            run(entryFor(openMenu(), "chat"));

            assertFalse(callsContaining("POST /api/v1/epics/" + epic + "/chat").isEmpty(), calls.toString());
            assertEquals(List.of(), callsContaining("/api/v1/plans/"));
        }

        @Test
        @DisplayName("the plan view of an ended plan offers the same chat")
        void endedPlanView() throws Exception {
            bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "merged"));
            bodyOf.put("/api/v1/plans/" + plan + "/chat", archiveChat("plan", plan));
            openEnded(plan, "plan");
            keys.handle(TuiKeyAction.OPEN);
            assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind());

            var menu = openMenu();

            assertEquals(1, menu.entries().size(), menu.entries().toString());
            assertEquals(List.of(), callsContaining("/actions"), "an ended plan has no actions to read");
            run(entryFor(menu, "chat"));
            assertFalse(callsContaining("POST /api/v1/plans/" + plan + "/chat").isEmpty(), calls.toString());
        }

        @Test
        @DisplayName("an ended plan opened by its name offers the chat alone, and names the plan that ended (CR2-109)")
        void endedPlanByName() throws Exception {
            bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "ended").replace("\"nodes\":",
                                "\"ended\":{\"outcome\":\"merged\"},\"nodes\":"));
            open(OverviewFullScreenApp.InitialSelection.plan(plan));
            assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind());

            var menu = openMenu();

            assertAll(
                                () -> assertEquals(List.of("chat"), menu.entries().stream().map(TuiMenuEntry::action).toList()),
                                () -> assertTrue(menu.entries().getFirst().label()
                                                                        .contains(plan + " has ended: its view, and a chat about it"),
                                                    menu.entries().toString()),
                                () -> assertEquals(List.of(), callsContaining("/actions"), "an ended plan has no actions to read"));
        }

        @Test
        @DisplayName("a plan that ends while its changes are open offers the chat alone from then on (CR2-109)")
        void endsBelowItsChanges() throws Exception {
            bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "running"));
            bodyOf.put("/api/v1/plans/" + plan + "/changes", changes(plan, "9f3c2ab41d7e", 2, 1));
            open(OverviewFullScreenApp.InitialSelection.plan(plan));
            keys.handle(TuiKeyAction.CHANGES);
            bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "ended").replace("\"nodes\":",
                                "\"ended\":{\"outcome\":\"merged\"},\"nodes\":"));

            keys.handle(TuiKeyAction.RELOAD);

            assertEquals(List.of("chat"), openMenu().entries().stream().map(TuiMenuEntry::action).toList());
        }

        @Test
        @DisplayName("the changes of an ended plan offer the chat alone after another plan was opened above them (CR2-109)")
        void afterAnotherPlan() throws Exception {
            var other = plan + "-2";
            bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "ended").replace("\"nodes\":",
                                "\"ended\":{\"outcome\":\"merged\"},\"nodes\":"));
            bodyOf.put("/api/v1/plans/" + plan + "/changes", changes(plan, "9f3c2ab41d7e", 2, 1));
            bodyOf.put("/api/v1/plans/" + other + "/process", process(other, "merged"));
            bodyOf.put("/api/v1/projects/" + project + "/ended?page=1", endedPage(project, other, "plan"));
            open(OverviewFullScreenApp.InitialSelection.plan(plan));
            keys.handle(TuiKeyAction.CHANGES);
            app.openEnded(context.runtime(false), project);
            app.stack().select(other);
            keys.handle(TuiKeyAction.OPEN);
            assertEquals(other, app.stack().level().id());
            keys.handle(TuiKeyAction.BACK);
            keys.handle(TuiKeyAction.BACK);
            assertEquals(TuiLevel.Kind.PLAN_CHANGES, app.stack().level().kind());

            var menu = openMenu();

            assertAll(
                                () -> assertEquals(List.of("chat"), menu.entries().stream().map(TuiMenuEntry::action).toList()),
                                () -> assertEquals(List.of(), callsContaining("/actions")));
        }

        @ParameterizedTest
        @EnumSource(value = TuiLevel.Kind.class, names = {"PLAN_ACTIVITY", "PLAN_CHANGES"})
        @DisplayName("the levels below an ended plan offer the chat alone too (CR2-109)")
        void belowAnEndedPlan(TuiLevel.Kind kind) throws Exception {
            bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "ended").replace("\"nodes\":",
                                "\"ended\":{\"outcome\":\"merged\"},\"nodes\":"));
            bodyOf.put("/api/v1/plans/" + plan + "/changes", changes(plan, "9f3c2ab41d7e", 2, 1));
            bodyOf.put("/api/v1/plans/" + plan + "/tasks/TASK-1/activity", ActivityKindsFixture.activity("",
                                ActivityKindsFixture.entry(1, "14:02:11", "harness", "text", "\"text\":\"Reading.\"")));
            open(OverviewFullScreenApp.InitialSelection.plan(plan));
            if (kind == TuiLevel.Kind.PLAN_CHANGES) {
                keys.handle(TuiKeyAction.CHANGES);
            } else {
                app.stack().select("node:execute");
                keys.handle(TuiKeyAction.OPEN);
                app.stack().select("task:TASK-1");
                keys.handle(TuiKeyAction.OPEN);
            }
            assertEquals(kind, app.stack().level().kind());

            var menu = openMenu();

            assertAll(
                                () -> assertEquals(List.of("chat"), menu.entries().stream().map(TuiMenuEntry::action).toList()),
                                () -> assertEquals(List.of(), callsContaining("/actions"), "an ended plan has no actions to read"));
        }
    }

    private static String changes(String planId, String head, int added, int removed) {
        return "{\"plan_id\":\"" + planId + "\",\"state\":\"captured\",\"head\":\"" + head + "\","
                            + "\"base_ref\":\"main\",\"files\":[{\"path\":\"a/B.java\",\"status\":\"modified\","
                            + "\"added\":" + added + ",\"removed\":" + removed + ",\"binary\":false,"
                            + "\"unplanned\":false}]}";
    }

    private static String archiveChat(String kind, String subjectId) {
        return "{\"id\":\"C-1\",\"subject\":{\"kind\":\"" + kind + "\",\"id\":\"" + subjectId
                            + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"archive\","
                            + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                            + "\"turns\":[]}";
    }

    private String process(String planId, String phaseState) {
        return "{\"plan_id\":\"" + planId + "\",\"title\":\"" + planId + "\",\"project\":{\"project_id\":\"" + project
                            + "\",\"display_name\":\"" + project + "\"},\"current_phase\":\"finalize\","
                            + "\"phase_state\":\"" + phaseState + "\",\"nodes\":[{\"node_id\":\"execute\","
                            + "\"title\":\"phase execute\",\"kind\":\"phase\",\"state\":\"done\",\"leaf_tasks\":[{"
                            + "\"task_id\":\"TASK-1\",\"role\":\"implement\",\"harness\":\"claude\",\"model\":\"sonnet\","
                            + "\"attempt\":1,\"status\":\"done\",\"duration_seconds\":60,\"tokens_so_far\":100}]}],"
                            + "\"current_position_path\":[\"execute\",\"TASK-1\"]}";
    }

    @Test
    @DisplayName("a on a completion report offers the chat about its ended plan")
    void completionReport() throws Exception {
        bodyOf.put("/api/v1/plans/" + plan + "/chat", archiveChat("plan", plan));
        bodyOf.put("/api/v1/reports", "{\"items\":[{\"id\":\"rep-1\",\"from\":{\"project_id\":\"" + project
                            + "\",\"plan_id\":\"" + plan + "\"},\"kind\":\"plan.ended\",\"subject\":\"ended\","
                            + "\"created_at\":\"2026-10-20T11:00:00Z\",\"sent_at\":\"2026-10-20T11:00:00Z\"}],"
                            + "\"unread_count\":1,\"has_older\":false,\"older_count\":0}");
        bodyOf.put("/api/v1/plans/" + plan + "/completion", "{\"plan_id\":\"" + plan + "\",\"title\":\"" + plan
                            + "\",\"from\":{\"project_id\":\"" + project + "\",\"plan_id\":\"" + plan + "\"},"
                            + "\"outcome\":\"merged\",\"started_at\":\"2026-10-20T08:00:00Z\","
                            + "\"ended_at\":\"2026-10-20T11:50:00Z\",\"deliverables\":[],\"replanning_records\":[],"
                            + "\"decision_records\":[]}");
        open(OverviewFullScreenApp.InitialSelection.DEFAULT);
        keys.handle(TuiKeyAction.REPORTS);
        app.stack().select(ReportsLevel.REPORT_PREFIX + "rep-1");
        keys.handle(TuiKeyAction.OPEN);
        assertEquals(TuiLevel.Kind.PLAN_COMPLETION, app.stack().level().kind());

        var menu = openMenu();

        assertEquals(1, menu.entries().size(), menu.entries().toString());
        assertTrue(menu.entries().getFirst().label().contains(plan), menu.entries().toString());
        run(entryFor(menu, "chat"));
        assertFalse(callsContaining("POST /api/v1/plans/" + plan + "/chat").isEmpty(), calls.toString());
        assertEquals(TuiLevel.Kind.PLAN_COMPLETION, app.stack().level().kind());
    }

    @Test
    @DisplayName("a completion report has the path of its own plan, also when another plan was opened after it")
    void completionHasThePathOfItsPlan() throws Exception {
        var other = plan + "-2";
        bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "running"));
        bodyOf.put("/api/v1/plans/" + other + "/process", process(other, "running"));
        bodyOf.put("/api/v1/reports", "{\"items\":[{\"id\":\"rep-1\",\"from\":{\"project_id\":\"" + project
                            + "\",\"plan_id\":\"" + plan + "\"},\"kind\":\"plan.ended\",\"subject\":\"ended\","
                            + "\"created_at\":\"2026-10-20T11:00:00Z\",\"sent_at\":\"2026-10-20T11:00:00Z\"}],"
                            + "\"unread_count\":1,\"has_older\":false,\"older_count\":0}");
        bodyOf.put("/api/v1/plans/" + plan + "/completion", "{\"plan_id\":\"" + plan + "\",\"title\":\"" + plan
                            + "\",\"from\":{\"project_id\":\"" + project + "\",\"plan_id\":\"" + plan + "\"},"
                            + "\"outcome\":\"merged\",\"deliverables\":[],\"replanning_records\":[],\"decision_records\":[]}");
        open(OverviewFullScreenApp.InitialSelection.plan(plan));
        assertTrue(app.openPlan(context.runtime(false), other, null));
        keys.handle(TuiKeyAction.REPORTS);
        app.stack().select(ReportsLevel.REPORT_PREFIX + "rep-1");

        keys.handle(TuiKeyAction.OPEN);

        assertEquals(TuiLevel.Kind.PLAN_COMPLETION, app.stack().level().kind());
        assertTrue(app.buildScreen().breadcrumb().startsWith(project + " \u203a " + plan + " \u203a "), app.buildScreen().breadcrumb());
    }

    @Test
    @DisplayName("a on a task's activity reads the actions of the task's plan")
    void taskActivity() throws Exception {
        bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "running")
                            .replace("\"state\":\"done\"", "\"state\":\"running\"")
                            .replace("\"status\":\"done\"", "\"status\":\"running\""));
        bodyOf.put("/api/v1/plans/" + plan + "/tasks/TASK-1/activity", "{\"task_id\":\"TASK-1\",\"role\":\"implement\","
                            + "\"harness\":\"claude\",\"model\":\"sonnet\",\"attempt\":1,\"duration_seconds\":60,"
                            + "\"tokens_so_far\":100,\"entries\":[]}");
        bodyOf.put("/api/v1/plans/" + plan + "/actions", "{\"subject_id\":\"" + plan + "\",\"subject_kind\":\"plan\","
                            + "\"state\":\"running\",\"actions\":[{\"action\":\"pause\",\"available\":true}]}");
        open(OverviewFullScreenApp.InitialSelection.plan(plan));
        keys.handle(TuiKeyAction.OPEN);
        assertEquals(TuiLevel.Kind.PLAN_ACTIVITY, app.stack().level().kind());

        var menu = openMenu();

        assertFalse(callsContaining("GET /api/v1/plans/" + plan + "/actions").isEmpty(), calls.toString());
        assertEquals("pause", menu.entries().getFirst().action());
    }

    @Nested
    @DisplayName("the keys of an open menu")
    class MenuKeys {

        private String reason;

        @BeforeEach
        void runningPlan() throws IOException {
            reason = Generators.letterStrings(8, 16).next();
            bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "running")
                                .replace("\"state\":\"done\"", "\"state\":\"running\""));
            bodyOf.put("/api/v1/plans/" + plan + "/actions", "{\"subject_id\":\"" + plan
                                + "\",\"subject_kind\":\"plan\",\"state\":\"running\",\"actions\":["
                                + "{\"action\":\"pause\",\"available\":false,\"reason\":\"" + reason + "\"},"
                                + "{\"action\":\"chat\",\"available\":true}]}");
            open(OverviewFullScreenApp.InitialSelection.plan(plan));
        }

        @Test
        @DisplayName("a disabled entry names its reason, keeps the menu open and sends nothing")
        void disabledEntry() {
            run(entryFor(openMenu(), "pause"));

            assertEquals(reason, lastLine());
            assertNotNull(app.buildScreen().menu());
            assertEquals(List.of(), calls);
        }

        @Test
        @DisplayName("a key no entry carries leaves the menu open and sends nothing")
        void unknownKey() {
            openMenu();
            calls.clear();

            assertTrue(keys.menu("§"));

            assertNotNull(app.buildScreen().menu());
            assertEquals(List.of(), calls);
        }

        @Test
        @DisplayName("closing the menu sends nothing and keeps the plan's row selection")
        void closeMenu() {
            openMenu();
            var row = app.stack().selected().id();
            calls.clear();

            assertTrue(keys.menu(""));

            assertNull(app.buildScreen().menu());
            assertEquals(row, app.stack().selected().id());
            assertEquals(List.of(), calls);
        }
    }

    @Test
    @DisplayName("a on a plan the runtime offers no action for names that, and opens no menu")
    void noActions() throws Exception {
        bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "running")
                            .replace("\"state\":\"done\"", "\"state\":\"running\""));
        bodyOf.put("/api/v1/plans/" + plan + "/actions", "{\"subject_id\":\"" + plan
                            + "\",\"subject_kind\":\"plan\",\"state\":\"running\",\"actions\":[]}");
        open(OverviewFullScreenApp.InitialSelection.plan(plan));

        assertTrue(keys.handle(TuiKeyAction.ACTIONS));

        assertNull(app.buildScreen().menu());
        assertEquals(MessageCatalogue.format("en", "operator.actions.none", Map.of("name", plan)), lastLine());
    }

    @Test
    @DisplayName("a on a plan whose only action this client does not know opens no menu either")
    void onlyUnknownActions() throws Exception {
        var unknown = Generators.letterStrings(9, 14).next().toLowerCase(Locale.ROOT);
        bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "running")
                            .replace("\"state\":\"done\"", "\"state\":\"running\""));
        bodyOf.put("/api/v1/plans/" + plan + "/actions", "{\"subject_id\":\"" + plan
                            + "\",\"subject_kind\":\"plan\",\"state\":\"running\",\"actions\":[{\"action\":\"" + unknown
                            + "\",\"available\":true}]}");
        open(OverviewFullScreenApp.InitialSelection.plan(plan));

        assertTrue(keys.handle(TuiKeyAction.ACTIONS));

        assertNull(app.buildScreen().menu());
        assertEquals(MessageCatalogue.format("en", "operator.actions.none", Map.of("name", plan)), lastLine());
    }

    @Nested
    @DisplayName("a on a plan that waits for a decision")
    class Decide {

        @Test
        @DisplayName("offers the decision first, and its entry opens that decision")
        void decideOpensTheDecision() throws Exception {
            bodyOf.put("/api/v1/plans/" + plan + "/process", process(plan, "waiting")
                                .replace("\"state\":\"done\"", "\"state\":\"running\""));
            bodyOf.put("/api/v1/plans/" + plan + "/actions", "{\"subject_id\":\"" + plan
                                + "\",\"subject_kind\":\"plan\",\"state\":\"waiting\",\"actions\":["
                                + "{\"action\":\"chat\",\"available\":true}]}");
            bodyOf.put("/api/v1/plans/" + plan + "/decisions", "[{\"id\":\"Q-17\"}]");
            bodyOf.put("/api/v1/decisions", "[{\"id\":\"Q-17\",\"scope\":\"plan\",\"address\":\"storage-v2/Q-17\"}]");
            open(OverviewFullScreenApp.InitialSelection.plan(plan));

            var menu = openMenu();

            assertEquals("decide", menu.entries().getFirst().action(), menu.entries().toString());
            run(entryFor(menu, "decide"));
            assertFalse(callsContaining("/api/v1/plans/" + plan + "/decisions/Q-17").isEmpty(), calls.toString());
            assertEquals(List.of(), callsContaining("storage-v2"), "never the one another plan asked with the same id");
        }
    }

    @Nested
    @DisplayName("a on an alongside landing")
    class Landing {

        private static final String UNIT = "remediation.ci-failure";

        @BeforeEach
        void landing() throws IOException {
            bodyOf.put("/api/v1/projects/" + project, "{\"project_id\":\"" + project + "\",\"display_name\":\""
                                + project + "\",\"plans\":[],\"epics\":[],\"alongside_landings\":[{\"kind\":\"landing\","
                                + "\"unit\":\"" + UNIT + "\",\"state\":\"failed\",\"hold_kind\":\"landing_failed\"}]}");
            open(OverviewFullScreenApp.InitialSelection.DEFAULT);
            assertTrue(app.openProject(context.runtime(false), project, false, null));
            app.stack().select("landing:" + UNIT);
        }

        @Test
        @DisplayName("the pull request entry names the pull request and sends nothing")
        void showPullRequest() {
            var entry = entryFor(openMenu(), "show_pr");

            run(entry);

            assertEquals(entry.label(), lastLine());
            assertEquals(List.of(), callsContaining("POST"));
        }

        @Test
        @DisplayName("giving up a removal asks first: with no answer nothing is sent")
        void givingUpAsksFirst() throws Exception {
            bodyOf.put("/api/v1/projects/" + project, "{\"project_id\":\"" + project + "\",\"display_name\":\""
                                + project + "\",\"plans\":[],\"epics\":[],\"alongside_landings\":[{\"kind\":\"removal\","
                                + "\"unit\":\"" + UNIT + "\",\"state\":\"failed\",\"hold_kind\":\"landing_failed\"}]}");
            open(OverviewFullScreenApp.InitialSelection.DEFAULT);
            assertTrue(app.openProject(context.runtime(false), project, false, null));
            app.stack().select("landing:" + UNIT);

            run(entryFor(openMenu(), "give_up_removal"));

            assertEquals(List.of(), callsContaining("POST"));
        }

        @Test
        @DisplayName("retry sends the landing's act to its project")
        void retry() {
            run(entryFor(openMenu(), "retry"));

            assertEquals(List.of("POST /api/v1/projects/" + project + "/landings/" + UNIT + "/actions/retry"),
                                callsContaining("POST"));
        }
    }

    @Nested
    @DisplayName("a on an epic's row of its project names what that epic's own staged plans wait for")
    class EpicWaitReasons {

        private String shown;
        private String asked;
        private String shownStaged;
        private String askedStaged;

        @BeforeEach
        void twoEpics() {
            shown = "epic-" + Generators.letterStrings(4, 8).next().toLowerCase();
            asked = "epic-" + Generators.letterStrings(4, 8).next().toLowerCase();
            shownStaged = "staged-" + Generators.letterStrings(4, 8).next().toLowerCase();
            askedStaged = "staged-" + Generators.letterStrings(4, 8).next().toLowerCase();
            bodyOf.put("/api/v1/projects/" + project, "{\"project_id\":\"" + project + "\",\"display_name\":\""
                                + project + "\",\"plans\":[],\"epics\":[" + epicRow(shown) + "," + epicRow(asked)
                                + "],\"alongside_landings\":[]}");
            bodyOf.put("/api/v1/epics/" + shown, epic(shown, shownStaged));
            bodyOf.put("/api/v1/epics/" + asked, epic(asked, askedStaged));
            bodyOf.put("/api/v1/epics/" + asked + "/actions", "{\"subject_id\":\"" + asked
                                + "\",\"subject_kind\":\"epic\",\"state\":\"running\",\"actions\":["
                                + "{\"action\":\"next\",\"available\":false}]}");
        }

        private static String epicRow(String epicId) {
            return "{\"epic_id\":\"" + epicId + "\",\"title\":\"" + epicId + "\",\"running_plans_count\":1,"
                                + "\"staged_plans_count\":1,\"plans\":[]}";
        }

        private String epic(String epicId, String staged) {
            return "{\"epic_id\":\"" + epicId + "\",\"project_id\":\"" + project + "\",\"display_name\":\"" + project
                                + "\",\"state\":\"running\",\"auto_start\":false,\"overlap_max_files\":0,\"scope\":1,"
                                + "\"running\":1,\"workstreams\":[{\"id\":\"WS-1\",\"name\":\"One\",\"open\":true,"
                                + "\"rows\":[{\"plan_id\":\"" + plan + "\",\"title\":\"" + plan
                                + "\",\"status\":\"running\"},{\"plan_id\":\"" + staged + "\",\"title\":\"" + staged
                                + "\",\"status\":\"staged\",\"wait_reason\":\"dependency\",\"wait_plan_id\":\"" + plan
                                + "\"}]}],\"sources\":[],\"landings\":0,\"events\":[]}";
        }

        private void openProjectByEpic() throws IOException {
            open(OverviewFullScreenApp.InitialSelection.DEFAULT);
            assertTrue(app.openProject(context.runtime(false), project, true, null));
            assertEquals(TuiLevel.Kind.PROJECT_BY_EPIC, app.stack().level().kind());
        }

        private String nextLabel() {
            app.stack().select(asked);
            return entryFor(openMenu(), "next").label();
        }

        @Test
        @DisplayName("without an epic view opened before")
        void noEpicViewOpened() throws Exception {
            openProjectByEpic();

            var label = nextLabel();

            assertTrue(label.contains(askedStaged), label);
        }

        @Test
        @DisplayName("after another epic's view was opened and left")
        void anotherEpicViewShownBefore() throws Exception {
            openProjectByEpic();
            app.stack().select(shown);
            keys.handle(TuiKeyAction.OPEN);
            assertEquals(TuiLevel.Kind.EPIC, app.stack().level().kind());
            keys.handle(TuiKeyAction.BACK);
            assertEquals(TuiLevel.Kind.PROJECT_BY_EPIC, app.stack().level().kind());

            var label = nextLabel();

            assertTrue(label.contains(askedStaged), label);
            assertFalse(label.contains(shownStaged), label);
        }
    }
}
