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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.ConsoleNoticeBuffer;
import de.planmarshall.operator.LoadRefusal;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.OverviewStateStore;
import de.planmarshall.operator.planview.PlanViewLevel;
import de.planmarshall.operator.tui.TuiHead;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiKeyRegistry;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiScreenDriver;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The keys of the agreed overview: {@code Enter} acts, {@code o} opens the object, digits act or
 * select, {@code Space} is the only fold toggle, {@code Enter}/{@code →} only unfold, {@code Esc}
 * never folds and on the root does nothing, {@code q} leaves, {@code Tab} moves to the next band,
 * and {@code Enter} on an {@code N more} row opens the band as a level
 * ({@code doc/design/terminal-client/15-overview.adoc#full-screen-keys}).
 */
@DisplayName("OverviewKeysTest")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class OverviewKeysTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);
    private static final String PROJECT = "proj-1";
    private static final String PLAN = "plan-1";

    @TempDir
    Path tempDir;

    private final Map<String, String> bodyOf = new ConcurrentHashMap<>();
    private RuntimeFixture fixture;
    private OverviewFullScreenApp app;
    private TuiScreenDriver.KeyHandler keys;
    private VirtualScreenTerminal virtual;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        fixture.writeToken("test-token");
        bodyOf.put("/api/v1/projects", "{\"projects\":[{\"project_id\":\"" + PROJECT
                            + "\",\"display_name\":\"Project One\",\"active_plans_count\":1,\"active_epics_count\":0,"
                            + "\"needs_operator_count\":0,\"setup_needs_operator\":false}]}");
        bodyOf.put("/api/v1/projects/" + PROJECT, detail());
        bodyOf.put("/api/v1/projects/" + PROJECT + "/ended?page=1",
                            "{\"project_id\":\"" + PROJECT + "\",\"page\":1,\"total_pages\":1,"
                                                + "\"has_newer\":false,\"has_older\":false,\"items\":[]}");
        bodyOf.put("/api/v1/machine/needs-operator", needs(decision("Q-1")));
        bodyOf.put("/api/v1/reports", "{\"unread_count\":0,\"items\":[]}");
        bodyOf.put("/api/v1/plans/" + PLAN + "/process", process(PLAN));
        bodyOf.put("/api/v1/epics/epic-1", epic());
        fixture.start(this::handle);
    }

    @AfterEach
    void tearDown() throws IOException {
        if (virtual != null) {
            virtual.close();
        }
        fixture.close();
    }

    private void handle(FakeRuntimeServer.Request request, FakeRuntimeServer.Response response) throws IOException {
        var body = bodyOf.get(request.target());
        if (request.target().equals(failingPath)) {
            response.send(503, null, "");
        } else if (body != null) {
            response.json(200, body);
        } else {
            response.send(404, null, "{\"error\":\"not_found\"}");
        }
    }

    private static String detail() {
        return "{\"project_id\":\"" + PROJECT + "\",\"display_name\":\"Project One\",\"plans\":[{\"plan_id\":\""
                            + PLAN + "\",\"title\":\"Plan One\",\"current_phase\":\"execute\","
                            + "\"phase_state\":\"running\"}],\"epics\":[],\"alongside_landings\":[]}";
    }

    private static String process(String planId) {
        return "{\"plan_id\":\"" + planId + "\",\"title\":\"" + planId + "\",\"project\":{\"project_id\":\""
                            + PROJECT + "\",\"display_name\":\"Project One\"},\"current_phase\":\"execute\","
                            + "\"phase_state\":\"running\",\"nodes\":[],\"current_position_path\":[]}";
    }

    private static String epic() {
        return "{\"epic_id\":\"epic-1\",\"project_id\":\"" + PROJECT + "\",\"display_name\":\"Project One\","
                            + "\"state\":\"running\",\"auto_start\":true,\"overlap_max_files\":0,\"scope\":1,"
                            + "\"running\":0,\"workstreams\":[],\"sources\":[],\"landings\":0,\"events\":[],"
                            + "\"findings\":{\"new\":0,\"open\":0,\"kept\":0},"
                            + "\"watches\":{\"new\":0,\"open\":0,\"kept\":0}}";
    }

    private static String decision(String id) {
        return "{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/" + id
                            + "\",\"project\":{\"id\":\"" + PROJECT + "\",\"title\":\"Project One\"},"
                            + "\"plan\":{\"id\":\"" + PLAN + "\",\"title\":\"Plan One\"},"
                            + "\"since\":\"2026-10-20T11:00:00Z\",\"blocks\":\"plan\"}";
    }

    private static String setupItem() {
        return "{\"kind\":\"setup\",\"project\":{\"id\":\"" + PROJECT + "\",\"title\":\"Project One\"},"
                            + "\"since\":\"2026-10-20T10:00:00Z\",\"blocks\":\"nothing\"}";
    }

    private static String needs(String... items) {
        return "{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,\"total\":" + items.length
                            + ",\"items\":[" + String.join(",", items) + "]}";
    }

    private volatile @Nullable String failingPath;

    private void open(int columns, int rows) throws IOException {
        open(columns, rows, "en_US.UTF-8");
    }

    private void open(int columns, int rows, String lang) throws IOException {
        open(columns, rows, lang, OverviewFullScreenApp.InitialSelection.DEFAULT);
    }

    private void open(int columns, int rows, String lang, OverviewFullScreenApp.InitialSelection selection)
                        throws IOException {
        virtual = VirtualScreenTerminal.create(columns, rows);
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", lang);
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                            virtual::terminal, null);
        app = new OverviewFullScreenApp(context, virtual.terminal(), selection,
                            CLOCK, new OverviewStateStore(context.stateDirectory()), new ConsoleNoticeBuffer());
        app.loadInitialData(context.runtime(false));
        keys = app.keyHandler();
    }

    private List<List<String>> captureVerbs() {
        var ran = new ArrayList<List<String>>();
        app.verbRunner(args -> {
            ran.add(List.of(args));
            return 0;
        });
        return ran;
    }

    private String rowOf(String text) {
        return app.stack().visibleRows().stream().filter(row -> row.line().contains(text)).map(TuiRow::id)
                            .findFirst().orElseThrow(() -> new AssertionError("no row names " + text + ": "
                            + app.stack().visibleRows()));
    }

    private List<String> rowIds() {
        return app.stack().rows().stream().map(TuiRow::id).toList();
    }

    @Test
    @DisplayName("the overview binds o, Space, digits and Tab in the key registry")
    void registryBindsTheOverviewKeys() {
        var bindings = TuiKeyRegistry.bindings(TuiLevel.Kind.OVERVIEW);
        assertAll(
                            () -> assertTrue(bindings.contains(new TuiKeyRegistry.Binding("a", TuiKeyAction.ACTIONS))),
                            () -> assertTrue(bindings.stream().anyMatch(binding -> "o".equals(binding.trigger()))),
                            () -> assertTrue(bindings.stream().anyMatch(binding -> " ".equals(binding.trigger()))),
                            () -> assertTrue(bindings.stream().anyMatch(binding -> "1".equals(binding.trigger()))),
                            () -> assertTrue(bindings.stream().anyMatch(binding -> "9".equals(binding.trigger()))),
                            () -> assertTrue(bindings.stream().anyMatch(binding -> "\t".equals(binding.trigger())))
        );
    }

    @Test
    @DisplayName("reports need 70 columns and stay out of the level below that")
    void reportsNeedSeventyColumns() throws Exception {
        open(65, 30);

        keys.handle(TuiKeyAction.REPORTS);

        assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind());
    }

    @Test
    @DisplayName("Enter on a need runs its printed command and returns to the overview")
    void enterOnANeedRunsItsAct() throws Exception {
        open(120, 30);
        var ran = new ArrayList<List<String>>();
        app.verbRunner(args -> {
            ran.add(List.of(args));
            app.stack().push(TuiLevel.of(TuiLevel.Kind.PLAN, PLAN, "plan"), List.of(TuiRow.leaf("row", "row")), null);
            return 0;
        });
        app.stack().select(rowOf("Plan One"));

        assertTrue(keys.handle(TuiKeyAction.OPEN));

        assertAll(
                            () -> assertEquals(List.of(List.of("answer", "fix-relay/Q-1")), ran, ran.toString()),
                            () -> assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind(),
                                                "the act's level is popped back to the overview"),
                            () -> assertEquals(1, app.stack().depth())
        );
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "en_US.UTF-8 | Needs you › Decide › Q-1 · the answer returns you to the overview",
                        "de_DE.UTF-8 | Braucht dich › Entscheiden › Q-1 · die Antwort führt dich zur Übersicht zurück"})
    @DisplayName("Enter on a Decide row runs the dialogue below the origin line, and the answered row is gone on return")
    void enterOnADecideRowNamesWhereItWasOpenedFrom(String lang, String origin) throws Exception {
        open(120, 30, lang);
        var written = new StringWriter();
        app.dialogueOutput(new PrintWriter(written, true));
        var aboveTheDialogue = new ArrayList<String>();
        app.verbRunner(_ -> {
            aboveTheDialogue.add(written.toString());
            bodyOf.put("/api/v1/machine/needs-operator", needs());
            return 0;
        });
        var decideRow = rowOf("Plan One");
        app.stack().select(decideRow);

        assertTrue(keys.handle(TuiKeyAction.OPEN));

        assertAll(
                            () -> assertEquals(List.of(origin + System.lineSeparator()), aboveTheDialogue),
                            () -> assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind()),
                            () -> assertFalse(rowIds().contains(decideRow), rowIds().toString()));
    }

    @Test
    @DisplayName("a need that is no decision opens with no origin line")
    void anotherNeedHasNoOriginLine() throws Exception {
        bodyOf.put("/api/v1/machine/needs-operator", needs(setupItem()));
        open(120, 30);
        var written = new StringWriter();
        app.dialogueOutput(new PrintWriter(written, true));
        captureVerbs();
        app.stack().select(rowOf("Project One"));

        assertTrue(keys.handle(TuiKeyAction.OPEN));

        assertEquals("", written.toString());
    }

    @Test
    @DisplayName("o opens the row's plan, epic or project")
    void oOpensTheObject() throws Exception {
        open(120, 30);
        app.stack().select(rowOf("Plan One"));
        assertTrue(keys.handle(TuiKeyAction.OPEN_OBJECT));
        assertAll(
                            () -> assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind()),
                            () -> assertEquals(PLAN, app.stack().level().id())
        );
    }

    @Test
    @DisplayName("o opens the epic of a need row and the project of a setup need row")
    void oOpensEpicAndProject() throws Exception {
        bodyOf.put("/api/v1/machine/needs-operator", needs(
                            "{\"kind\":\"findings\",\"epic\":{\"id\":\"epic-1\",\"title\":\"Epic One\"},"
                                                + "\"since\":\"2026-10-20T10:00:00Z\",\"blocks\":\"epic\"}"));
        open(120, 30);
        app.stack().select(rowOf("Epic One"));
        assertTrue(keys.handle(TuiKeyAction.OPEN_OBJECT));
        assertEquals(TuiLevel.Kind.EPIC, app.stack().level().kind());

        keys.handle(TuiKeyAction.BACK);
        bodyOf.put("/api/v1/machine/needs-operator", needs(setupItem()));
        app.applyRefreshedData(TuiLevel.Kind.OVERVIEW, null, null, null);
        app.stack().select(rowOf("Project One"));
        assertTrue(keys.handle(TuiKeyAction.OPEN_OBJECT));
        assertAll(
                            () -> assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind()),
                            () -> assertEquals(PROJECT, app.stack().level().id())
        );
    }

    @Test
    @DisplayName("Space is the only fold toggle, Enter and → only unfold, and Esc never folds")
    void spaceIsTheOnlyFoldToggle() throws Exception {
        open(80, 24);
        app.stack().select(ProjectsOverviewLevel.groupRowId(OverviewGroup.DECIDE));
        var itemRow = ProjectsOverviewLevel.rowIdOf(needsItem());

        assertTrue(keys.handle(TuiKeyAction.OPEN));
        assertTrue(rowIds().contains(itemRow), "Enter unfolds the group: " + rowIds());

        assertTrue(keys.handle(TuiKeyAction.OPEN));
        assertTrue(rowIds().contains(itemRow), "Enter never folds an unfolded group: " + rowIds());

        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertTrue(rowIds().contains(itemRow), "Esc never folds a group: " + rowIds());
        assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind(),
                            "Esc on the overview root does nothing");
        assertEquals(1, app.stack().depth());

        assertTrue(keys.handle(TuiKeyAction.TOGGLE_FOLD));
        assertFalse(rowIds().contains(itemRow), "Space folds the group: " + rowIds());
        assertTrue(keys.handle(TuiKeyAction.TOGGLE_FOLD));
        assertTrue(rowIds().contains(itemRow), "Space unfolds the group: " + rowIds());

        app.stack().select(itemRow);
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertTrue(rowIds().contains(itemRow), "Esc on a need row never folds its group: " + rowIds());
        assertTrue(keys.handle(TuiKeyAction.TOGGLE_FOLD));
        assertFalse(rowIds().contains(itemRow), "Space on a need row folds its group: " + rowIds());

        assertFalse(keys.handle(TuiKeyAction.LEAVE), "q leaves the view");
    }

    @Test
    @DisplayName("below 120 columns a digit selects its group row; from 120 it runs the numbered row's act")
    void digitsSelectOrAct() throws Exception {
        open(80, 24);
        assertTrue(keys.handle(TuiKeyAction.DIGIT_1));
        assertEquals(ProjectsOverviewLevel.groupRowId(OverviewGroup.DECIDE), app.stack().selected().id());

        virtual.close();
        virtual = null;
        open(120, 30);
        var ran = captureVerbs();
        assertTrue(keys.handle(TuiKeyAction.DIGIT_1));
        assertEquals(List.of(List.of("answer", "fix-relay/Q-1")), ran, ran.toString());
        assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind());
    }

    @Test
    @DisplayName("digits 2 through 9 act on their numbered need rows from 120 columns")
    void digitsTwoThroughNineActOnTheirRows() throws Exception {
        bodyOf.put("/api/v1/machine/needs-operator", needs(decision("Q-1"), decision("Q-2"), decision("Q-3"),
                            decision("Q-4"), decision("Q-5"), decision("Q-6"), decision("Q-7"), decision("Q-8"),
                            decision("Q-9")));
        open(120, 30);
        var ran = captureVerbs();
        var expected = new ArrayList<List<String>>();

        for (int digit = 2; digit <= 9; digit++) {
            assertTrue(keys.handle(TuiKeyAction.valueOf("DIGIT_" + digit)));
            expected.add(List.of("answer", "fix-relay/Q-" + digit));
        }
        assertEquals(expected, ran, ran.toString());
    }

    @Test
    @DisplayName("a filter keeps digits bound to the displayed need number, not the filtered row index")
    void filteredDigitsKeepTheDisplayedNumber() throws Exception {
        var second = "{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/Q-2\","
                            + "\"project\":{\"id\":\"" + PROJECT + "\",\"title\":\"Project One\"},"
                            + "\"plan\":{\"id\":\"plan-2\",\"title\":\"Plan Two\"},"
                            + "\"since\":\"2026-10-20T10:00:00Z\",\"blocks\":\"plan\"}";
        bodyOf.put("/api/v1/machine/needs-operator", needs(decision("Q-1"), second));
        open(120, 30);
        keys.filter("Q-2");
        var ran = captureVerbs();

        assertTrue(keys.handle(TuiKeyAction.DIGIT_1));
        assertEquals(List.of(), ran, ran.toString());
        assertTrue(keys.handle(TuiKeyAction.DIGIT_2));
        assertEquals(List.of(List.of("answer", "fix-relay/Q-2")), ran, ran.toString());
    }

    @Test
    @DisplayName("below 120 columns a filter keeps digits bound to the displayed group number")
    void filteredDigitsKeepTheDisplayedGroupNumber() throws Exception {
        // The running plan matches the filter as well, so that the digit has another row to leave.
        bodyOf.put("/api/v1/projects/" + PROJECT, detail().replace("Plan One", "Plan of Project One"));
        bodyOf.put("/api/v1/machine/needs-operator", needs(decision("Q-1"), setupItem()));
        open(80, 24);
        keys.filter("Project One");
        var setupRow = ProjectsOverviewLevel.rowIdOf(new NeedsOperatorItem(NeedsOperatorKind.SETUP, null,
                            new WorkLocation(PROJECT, "Project One", null), null, null,
                            Instant.parse("2026-10-20T10:00:00Z"), "nothing"));
        app.stack().last();
        var last = app.stack().selected().id();

        assertTrue(keys.handle(TuiKeyAction.DIGIT_1));
        assertEquals(last, app.stack().selected().id(), "no need to decide matches");
        assertNotEquals(setupRow, last, "the digit starts on another row");
        assertTrue(keys.handle(TuiKeyAction.DIGIT_2));
        assertEquals(setupRow, app.stack().selected().id());
    }

    @Test
    @DisplayName("a on a row that carries no plan or epic says what it needs in the status row (CR2-081)")
    void actionsOnNonPlanRowSaysSo() throws Exception {
        open(80, 24);
        app.stack().select(ProjectsOverviewLevel.groupRowId(OverviewGroup.DECIDE));

        keys.handle(TuiKeyAction.ACTIONS);

        assertEquals("a opens the actions of a plan or epic row.", app.buildScreen().status());
    }

    private void serveTwoPagesOfNeeds() {
        bodyOf.put("/api/v1/machine/needs-operator", needs(decision("Q-1")).replace("\"total_pages\":1", "\"total_pages\":2")
                            .replace("\"has_older\":false", "\"has_older\":true").replace("\"total\":1", "\"total\":2"));
        bodyOf.put("/api/v1/machine/needs-operator?page=2", needs(decision("Q-2")).replace("\"page\":1", "\"page\":2")
                            .replace("\"total\":1", "\"total\":2"));
    }

    @Test
    @DisplayName("a question is answered by its id alone only while one page of the needs holds them all")
    void shortIdNeedsTheWholeList() throws Exception {
        bodyOf.put("/api/v1/plans/" + PLAN + "/process", process(PLAN).replace("\"phase_state\":\"running\"",
                            "\"phase_state\":\"waiting_for_you\""));
        open(120, 30, "en_US.UTF-8", OverviewFullScreenApp.InitialSelection.plan(PLAN));
        var whole = headCommands();
        failingPath = "/api/v1/machine/needs-operator";
        app.refreshActiveLevels();
        var refused = headCommands();
        failingPath = null;
        serveTwoPagesOfNeeds();
        app.refreshActiveLevels();

        assertAll(
                            () -> assertEquals(List.of("answer Q-1"), whole),
                            () -> assertEquals(List.of("answer fix-relay/Q-1"), refused),
                            () -> assertEquals(List.of("answer fix-relay/Q-1"), headCommands()));
    }

    @Test
    @DisplayName("a plan opened from its project names the question it asks now, not the one the overview read")
    void openedPlanNamesItsPresentQuestion() throws Exception {
        bodyOf.put("/api/v1/plans/" + PLAN + "/process", process(PLAN).replace("\"phase_state\":\"running\"",
                            "\"phase_state\":\"waiting_for_you\""));
        open(120, 30, "en_US.UTF-8", new OverviewFullScreenApp.InitialSelection(PROJECT, null, false, null, false, false, null, null, null));
        bodyOf.put("/api/v1/machine/needs-operator", needs(decision("Q-2")));
        app.stack().select(PLAN);

        keys.handle(TuiKeyAction.OPEN);

        assertAll(
                            () -> assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind()),
                            () -> assertEquals(List.of("answer Q-2"), headCommands()));
    }

    private List<String> headCommands() {
        return Objects.requireNonNull(app.buildScreen().head()).lines().stream().map(TuiHead.Line::right)
                            .filter(right -> right.startsWith("answer")).toList();
    }

    @Test
    @DisplayName("the needs of every page of the runtime's list are reached in the view (CR2-003)")
    void needsOfEveryPage() throws Exception {
        serveTwoPagesOfNeeds();

        open(120, 30);

        assertEquals(2, app.stack().rows().stream().filter(row -> row.id()
                            .startsWith(ProjectsOverviewLevel.NEEDS_ITEM_PREFIX)).count(), rowIds().toString());
    }

    @Test
    @DisplayName("a later page the runtime fails to serve takes no need out of the view, and it says so (CR2-003)")
    void failedLaterPageKeepsTheNeeds() throws Exception {
        needsOfEveryPage();
        failingPath = "/api/v1/machine/needs-operator?page=2";

        app.refreshActiveLevels();

        assertAll(
                            () -> assertEquals(2, app.stack().rows().stream().filter(row -> row.id()
                                                .startsWith(ProjectsOverviewLevel.NEEDS_ITEM_PREFIX)).count(), rowIds().toString()),
                            () -> assertTrue(rowIds().stream().anyMatch(id -> id.startsWith(LoadRefusal.ROW_ID)), rowIds().toString()));
    }

    @Test
    @DisplayName("a need answered on the first page leaves the view while a later page fails (CR2-003)")
    void answeredNeedLeavesWhileALaterPageFails() throws Exception {
        needsOfEveryPage();
        failingPath = "/api/v1/machine/needs-operator?page=2";
        bodyOf.computeIfPresent("/api/v1/machine/needs-operator", (_, body) -> body.replace("Q-1", "Q-3"));

        app.refreshActiveLevels();

        var ids = rowIds().toString();
        assertAll(
                            () -> assertFalse(ids.contains("Q-1"), ids),
                            () -> assertTrue(ids.contains("Q-2"), ids),
                            () -> assertTrue(ids.contains("Q-3"), ids));
    }

    @Test
    @DisplayName("a need a new one pushes to the page that fails stays in the view, each need once (CR2-003)")
    void pushedNeedStaysWhileALaterPageFails() throws Exception {
        needsOfEveryPage();
        failingPath = "/api/v1/machine/needs-operator?page=2";
        bodyOf.computeIfPresent("/api/v1/machine/needs-operator", (_, body) -> body.replace("Q-1", "Q-3")
                            .replace("\"total\":2", "\"total\":3"));

        app.refreshActiveLevels();
        app.refreshActiveLevels();

        var needs = rowIds().stream().filter(id -> id.startsWith(ProjectsOverviewLevel.NEEDS_ITEM_PREFIX)).toList();
        assertAll(
                            () -> assertEquals(3, needs.size(), needs.toString()),
                            () -> assertTrue(Stream.of("Q-1", "Q-2", "Q-3").allMatch(id -> needs.toString().contains(id)),
                                                needs.toString()));
    }

    @Test
    @DisplayName("a on a plan that ended today offers the chat about it, as the ended work does (CR2-081)")
    void actionsOfAPlanEndedToday() throws Exception {
        bodyOf.put("/api/v1/projects/" + PROJECT + "/ended?page=1", "{\"project_id\":\"" + PROJECT
                            + "\",\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,\"items\":[{\"id\":"
                            + "\"pln-ended\",\"kind\":\"plan\",\"title\":\"Ended\",\"outcome\":\"merged\",\"ended_at\":\""
                            + CLOCK.instant() + "\"}]}");
        open(120, 30);
        app.stack().select(ProjectsOverviewLevel.ENDED_PREFIX + "pln-ended");
        assertEquals(ProjectsOverviewLevel.ENDED_PREFIX + "pln-ended", app.stack().selected().id());

        keys.handle(TuiKeyAction.ACTIONS);

        var menu = app.buildScreen().menu();
        assertTrue(menu != null && menu.entries().stream().anyMatch(entry -> "chat".equals(entry.action())),
                            String.valueOf(menu));
    }

    @ParameterizedTest
    @ValueSource(strings = {"r", " r", "r "})
    @DisplayName("blanks around a filter change neither its rows nor the selection")
    void filterIgnoresBlanksAround(String filter) throws Exception {
        bodyOf.put("/api/v1/projects/" + PROJECT, detail().replace("\"plans\":[{", "\"plans\":[{\"plan_id\":\"pln-relay\","
                            + "\"title\":\"Relay\",\"current_phase\":\"execute\",\"phase_state\":\"running\"},"
                            + "{\"plan_id\":\"pln-relay-2\",\"title\":\"Relay Two\",\"current_phase\":\"execute\","
                            + "\"phase_state\":\"running\"},{"));
        open(120, 30);
        app.stack().select("pln-relay-2");

        keys.filter(filter);
        app.buildScreen();

        assertEquals("pln-relay-2", app.stack().selected().id());
    }

    @Test
    @DisplayName("a on a running plan of the overview opens its actions (CR2-081)")
    void actionsOfARunningPlan() throws Exception {
        bodyOf.put("/api/v1/plans/" + PLAN + "/actions", "{\"subject_id\":\"" + PLAN
                            + "\",\"subject_kind\":\"plan\",\"state\":\"running\",\"actions\":[{\"action\":\"pause\","
                            + "\"available\":true}]}");
        open(120, 30);
        app.stack().select(PLAN);

        keys.handle(TuiKeyAction.ACTIONS);

        var menu = app.buildScreen().menu();
        assertTrue(menu != null && menu.entries().stream().anyMatch(entry -> "pause".equals(entry.action())),
                            String.valueOf(menu));
    }

    @Test
    @DisplayName("the explorer's header carries the counts of the overview's bands (CR2-168)")
    void explorerHeaderCarriesCounts() throws Exception {
        open(120, 30);
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), virtual::terminal, null);
        var explorerApp = new OverviewFullScreenApp(context, virtual.terminal(),
                            OverviewFullScreenApp.InitialSelection.explorerRoot(), CLOCK,
                            new OverviewStateStore(context.stateDirectory()), new ConsoleNoticeBuffer());
        explorerApp.loadInitialData(context.runtime(false));

        assertEquals(1, explorerApp.buildScreen().runsCount());
    }

    @Test
    @DisplayName("Enter opens a plan that stands in its epic alone (CR2-073)")
    void enterOpensAPlanOfAnEpic() throws Exception {
        bodyOf.put("/api/v1/projects/" + PROJECT, "{\"project_id\":\"" + PROJECT + "\",\"display_name\":\"Project One\","
                            + "\"plans\":[],\"epics\":[{\"epic_id\":\"epic-1\",\"title\":\"Epic One\",\"running_plans_count\":1,"
                            + "\"staged_plans_count\":0,\"plans_done\":0,\"plans_total\":1,\"plans\":[{\"plan_id\":\"" + PLAN
                            + "\",\"title\":\"Plan One\",\"current_phase\":\"execute\",\"phase_state\":\"running\"}]}],"
                            + "\"alongside_landings\":[]}");
        open(120, 30);
        app.stack().select(PLAN);

        keys.handle(TuiKeyAction.OPEN);

        assertAll(
                            () -> assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind(),
                                                String.valueOf(app.buildScreen().status())),
                            () -> assertEquals(PLAN, app.stack().level().id()));
    }

    @Test
    @DisplayName("! on a folded group opens its oldest item, which the row names (CR2-068)")
    void waitsOnAFoldedGroup() throws Exception {
        bodyOf.put("/api/v1/machine/needs-operator", needs(decision("Q-2").replace("11:00", "11:30"), decision("Q-1")));
        open(80, 24);
        var ran = captureVerbs();
        app.stack().select(ProjectsOverviewLevel.groupRowId(OverviewGroup.DECIDE));

        keys.handle(TuiKeyAction.WAITS);

        assertAll(
                            () -> assertEquals(1, ran.size(), ran.toString()),
                            () -> assertTrue(ran.getFirst().toString().contains("Q-1"), ran.toString()));
    }

    @Test
    @DisplayName("plans --by epic without a project says what the option needs (CR2-049)")
    void byEpicWithoutProjectSaysSo() throws Exception {
        open(120, 30);
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), virtual::terminal, null);
        var epicApp = new OverviewFullScreenApp(context, virtual.terminal(),
                            new OverviewFullScreenApp.InitialSelection(null, "epic", false), CLOCK,
                            new OverviewStateStore(context.stateDirectory()), new ConsoleNoticeBuffer());
        epicApp.loadInitialData(context.runtime(false));

        assertTrue(epicApp.buildScreen().status().contains("--by epic needs --project"),
                            String.valueOf(epicApp.buildScreen().status()));
    }

    @Test
    @DisplayName("a filter finds a need behind N more and keeps the band heading (CR2-003, CR2-059)")
    void filterFindsNeedsBehindMore() throws Exception {
        var items = new ArrayList<String>();
        for (int index = 1; index <= 30; index++) {
            items.add("{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/Q-" + index
                                + "\",\"project\":{\"id\":\"" + PROJECT + "\",\"title\":\"Project One\"},"
                                + "\"plan\":{\"id\":\"" + PLAN + "\",\"title\":\"Need " + index + "\"},"
                                + "\"since\":\"2026-10-20T11:00:00Z\",\"blocks\":\"plan\"}");
        }
        bodyOf.put("/api/v1/machine/needs-operator", needs(items.toArray(String[]::new)));
        open(120, 30);
        assertFalse(app.stack().visibleRows().stream().anyMatch(row -> row.line().contains("Need 30")),
                            "the last need stands behind N more: " + app.stack().visibleRows());

        keys.filter("Need 30");

        var visible = app.stack().visibleRows();
        assertAll(
                            () -> assertTrue(visible.stream().anyMatch(row -> row.line().contains("Need 30")),
                                                visible.toString()),
                            () -> assertTrue(visible.stream().anyMatch(row -> row.id()
                                                                    .equals(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_NEEDS))),
                                                "the band heading of the matching row stays: " + visible));
    }

    @Test
    @DisplayName("Enter on a band folded to its heading opens it, and reload refreshes its rows preserving the filter")
    void foldedBandOpensAndReloads() throws Exception {
        var states = List.of("running", "paused");
        var plans = new ArrayList<String>();
        for (int index = 10; index < 30; index++) {
            plans.add("{\"plan_id\":\"plan-" + index + "\",\"title\":\"Plan " + index
                                + "\",\"current_phase\":\"execute\",\"phase_state\":\"" + states.get(index % 2) + "\"}");
        }
        bodyOf.put("/api/v1/projects/" + PROJECT, detail().replace("\"plans\":[",
                            "\"plans\":[" + String.join(",", plans) + ","));
        open(80, 8);
        app.stack().select(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_RUNS));
        assertTrue(keys.handle(TuiKeyAction.OPEN));
        assertEquals(TuiLevel.Kind.BAND, app.stack().level().kind());
        assertEquals(ProjectsOverviewLevel.BAND_RUNS, app.stack().level().id());
        assertTrue(rowIds().contains(PLAN), rowIds().toString());

        keys.filter("Plan");
        var second = "{\"plan_id\":\"plan-2\",\"title\":\"Plan Two\",\"current_phase\":\"execute\","
                            + "\"phase_state\":\"running\"}";
        bodyOf.put("/api/v1/projects/" + PROJECT, detail().replace("\"plans\":[",
                            "\"plans\":[" + second + ","));
        assertTrue(keys.handle(TuiKeyAction.RELOAD));

        assertAll(
                            () -> assertEquals(TuiLevel.Kind.BAND, app.stack().level().kind()),
                            () -> assertEquals(ProjectsOverviewLevel.BAND_RUNS, app.stack().level().id()),
                            () -> assertEquals("Plan", app.stack().filter()),
                            () -> assertTrue(rowIds().contains(PLAN), rowIds().toString()),
                            () -> assertTrue(rowIds().contains("plan-2"), rowIds().toString())
        );
    }

    @Test
    @DisplayName("Tab moves to the first row of the next band")
    void tabMovesToTheNextBand() throws Exception {
        open(120, 30);
        app.stack().select(ProjectsOverviewLevel.rowIdOf(needsItem()));
        assertTrue(keys.handle(TuiKeyAction.NEXT_BAND));
        assertEquals(PLAN, app.stack().selected().id());
    }

    @Test
    @DisplayName("Enter on an N more row opens the band as a full-screen list level and Esc returns")
    void moreRowOpensBandLevel() throws Exception {
        var plans = new StringBuilder();
        for (int index = 1; index <= 20; index++) {
            if (!plans.isEmpty()) {
                plans.append(',');
            }
            plans.append("{\"plan_id\":\"plan-").append(index).append("\",\"title\":\"Running ")
                                .append(index).append("\",\"current_phase\":\"execute\",\"phase_state\":\"running\"}");
        }
        bodyOf.put("/api/v1/projects/" + PROJECT, "{\"project_id\":\"" + PROJECT
                            + "\",\"display_name\":\"Project One\",\"plans\":[" + plans
                            + "],\"epics\":[],\"alongside_landings\":[]}");
        open(80, 24);
        var moreId = app.stack().visibleRows().stream().map(TuiRow::id)
                            .filter(id -> id.equals(ProjectsOverviewLevel.moreRowId(ProjectsOverviewLevel.BAND_RUNS)))
                            .findFirst().orElseThrow(() -> new AssertionError("no more row: " + app.stack().rows()));
        app.stack().select(moreId);

        assertTrue(keys.handle(TuiKeyAction.OPEN));
        assertAll(
                            () -> assertEquals(TuiLevel.Kind.BAND, app.stack().level().kind()),
                            () -> assertEquals(ProjectsOverviewLevel.BAND_RUNS, app.stack().level().id()),
                            () -> assertEquals(20, app.stack().rows().stream()
                                                .filter(row -> row.id().startsWith("plan-")).count())
        );

        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertAll(
                            () -> assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind()),
                            () -> assertEquals(1, app.stack().depth())
        );
    }

    @Test
    @DisplayName("Enter on the setup row of a project level opens the setup")
    void enterOnSetupRowOpensSetup() throws Exception {
        bodyOf.put("/api/v1/projects", bodyOf.get("/api/v1/projects").replace("\"setup_needs_operator\":false",
                            "\"setup_needs_operator\":true"));
        open(120, 30);
        var context = appContext();
        assertTrue(app.openProject(context.runtime(false), PROJECT, false, null));
        var setupRow = app.stack().visibleRows().stream().filter(row -> row.id().startsWith("setup:"))
                            .findFirst().orElseThrow(() -> new AssertionError("no setup row: " + app.stack().rows()));
        app.stack().select(setupRow.id());
        var ran = captureVerbs();

        assertTrue(keys.handle(TuiKeyAction.OPEN));

        assertEquals(List.of(List.of("project", "setup", PROJECT)), ran, ran.toString());
    }

    private OperatorContext appContext() {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        return new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), virtual::terminal, null);
    }

    private static NeedsOperatorItem needsItem() throws IOException {
        return NeedsOperatorPage.fromJson(needs(decision("Q-1"))).items().getFirst();
    }

    @ParameterizedTest
    @CsvSource({"en_US.UTF-8, Ended work, Nothing has ended yet.", "de_DE.UTF-8, Beendete Arbeit, Noch ist nichts beendet."})
    @DisplayName("ended work asked for without a project answers about ended work, not about what runs (CR2-051)")
    void endedWorkWithoutAProject(String lang, String title, String nothing) throws Exception {
        bodyOf.put("/api/v1/projects", "{\"projects\":[]}");
        open(100, 30, lang, new OverviewFullScreenApp.InitialSelection(null, null, true));

        var screen = app.buildScreen();

        assertAll(
                            () -> assertEquals(TuiLevel.Kind.ENDED, app.stack().level().kind()),
                            () -> assertTrue(screen.breadcrumb().contains(title), screen.breadcrumb()),
                            () -> assertEquals(List.of(nothing), screen.rows().stream().map(TuiRow::line).toList()));
    }

    @Test
    @DisplayName("ended work asked for while the projects cannot be read says so, never that nothing has ended")
    void endedWorkWithoutAnAnswer() throws Exception {
        failingPath = "/api/v1/projects";
        open(100, 30, "en_US.UTF-8", new OverviewFullScreenApp.InitialSelection(null, null, true));

        var shown = app.buildScreen().rows().stream().map(TuiRow::line).toList();

        assertAll(
                            () -> assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind()),
                            () -> assertFalse(shown.toString().contains("Nothing has ended"), shown.toString()),
                            () -> assertTrue(shown.toString().contains("The runtime refused the request"), shown.toString()));
    }

    @Test
    @DisplayName("all steps open without the filter that found their row on the route")
    void allStepsStartWithoutAFilter() throws Exception {
        bodyOf.put("/api/v1/plans/" + PLAN + "/process", process(PLAN).replace("\"nodes\":[]",
                            "\"nodes\":[{\"node_id\":\"execute\",\"title\":\"phase execute\",\"kind\":\"phase\",\"state\":\"running\"}]"));
        open(100, 30, "en_US.UTF-8", OverviewFullScreenApp.InitialSelection.plan(PLAN));
        keys.filter("all");
        app.stack().select(PlanViewLevel.ALL_STEPS_ROW_ID);

        keys.handle(TuiKeyAction.OPEN);

        assertAll(
                            () -> assertEquals("", app.stack().filter()),
                            () -> assertTrue(rowIds().contains("node:execute"), rowIds().toString()),
                            () -> assertEquals("node:execute", app.stack().selected().id()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Esc on all steps closes the help or the filter first, then goes back to the route, and only then leaves the plan")
    void escapeOnAllSteps(boolean help) throws Exception {
        bodyOf.put("/api/v1/plans/" + PLAN + "/process", process(PLAN).replace("\"nodes\":[]",
                            "\"nodes\":[{\"node_id\":\"execute\",\"title\":\"phase execute\",\"kind\":\"phase\",\"state\":\"running\"}]"));
        open(100, 30, "en_US.UTF-8", OverviewFullScreenApp.InitialSelection.plan(PLAN));
        app.stack().select(PlanViewLevel.ALL_STEPS_ROW_ID);
        keys.handle(TuiKeyAction.OPEN);
        if (help) {
            keys.handle(TuiKeyAction.HELP);
        } else {
            keys.filter("exec");
        }

        keys.handle(TuiKeyAction.BACK);
        var helpGone = !app.stack().helpVisible() && app.stack().filter().isEmpty();
        var stillAll = !rowIds().contains(PlanViewLevel.ALL_STEPS_ROW_ID);
        keys.handle(TuiKeyAction.BACK);

        assertAll(
                            () -> assertTrue(helpGone, "the first Esc closes what lies over the steps"),
                            () -> assertTrue(stillAll, "the first Esc leaves all steps open"),
                            () -> assertTrue(rowIds().contains(PlanViewLevel.ALL_STEPS_ROW_ID), rowIds().toString()),
                            () -> assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind()));
    }

    @Test
    @DisplayName("the last row of ended work reads the older entries; a read that fails keeps it for another try (CR2-052)")
    void olderEntriesAreARow() throws Exception {
        var first = "pln-" + Generators.integers(100, 499).next();
        var older = "pln-" + Generators.integers(500, 999).next();
        bodyOf.put("/api/v1/projects/" + PROJECT + "/ended?page=1", endedPage(1, first));
        bodyOf.put("/api/v1/projects/" + PROJECT + "/ended?page=2", endedPage(2, older));
        open(100, 30, "en_US.UTF-8", new OverviewFullScreenApp.InitialSelection(PROJECT, null, true));
        assertEquals(List.of(first, EndedWorkLevel.OLDER_ROW_ID), rowIds());

        failingPath = "/api/v1/projects/" + PROJECT + "/ended?page=2";
        app.stack().select(EndedWorkLevel.OLDER_ROW_ID);
        keys.handle(TuiKeyAction.OPEN);
        var said = app.buildScreen().status();
        assertAll(
                            () -> assertEquals(List.of(first, EndedWorkLevel.OLDER_ROW_ID), rowIds()),
                            () -> assertTrue(said != null && !said.isBlank(), "the status row says that the read failed"));

        failingPath = null;
        keys.handle(TuiKeyAction.OPEN);

        assertAll(
                            () -> assertEquals(List.of(first, older), rowIds()),
                            () -> assertEquals(older, app.stack().selected().id()));
    }

    private static String endedPage(int page, String planId) {
        return "{\"project_id\":\"" + PROJECT + "\",\"page\":" + page + ",\"total_pages\":2,\"has_newer\":" + (page > 1)
                            + ",\"has_older\":" + (page < 2) + ",\"items\":[{\"id\":\"" + planId
                            + "\",\"kind\":\"plan\",\"title\":\"" + planId + "\",\"outcome\":\"merged\",\"ended_at\":\""
                            + CLOCK.instant() + "\"}]}";
    }
}
