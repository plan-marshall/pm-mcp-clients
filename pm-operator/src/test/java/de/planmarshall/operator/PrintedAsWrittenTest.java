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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.DocumentsMode;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiLayout;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The columns of the printed verbs are padded on the text as it is written
 * ({@code 03-dialogues.adoc#terminal}): the tests print under the plain signs of a locale that is
 * not UTF-8 and in German, where a sign and an umlaut take more cells than the text they replace.
 */
@EnableGeneratorController
@DisplayName("a printed column is measured as it is written: plain signs and German (CR2-264, CR2-334, CR2-044)")
class PrintedAsWrittenTest {

    private static final String UMLAUT = "\u00e4";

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

    private void serve(Map<String, String> documents) throws IOException {
        fixture.start((request, response) -> {
            var body = documents.get(request.target());
            if (body != null && "GET".equals(request.method())) {
                response.json(200, body);
            } else if (body != null) {
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    /** Runs the verb in the language, under a locale that is not UTF-8 and at the given width. */
    private int plainSigns(String locale, int columns, String... args) {
        return run(locale, "C", columns, args);
    }

    private int run(String locale, String lang, int columns, String... args) {
        var environment = new HashMap<>(fixture.environment());
        if (columns > 0) {
            environment.put("COLUMNS", String.valueOf(columns));
        }
        var context = new OperatorContext(environment, tempDir, true,
                            new ClientEnvironment(locale, false, List.of(), Map.of("LANG", lang)), null, null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private static String word() {
        return Generators.letterStrings(5, 9).next().toLowerCase();
    }

    private String lineWith(String text) {
        return TestText.plain(out.toString()).lines().filter(line -> line.contains(text)).findFirst()
                            .orElseThrow(() -> new AssertionError("no line with " + text + " in:\n" + out));
    }

    /** @return the cell the text starts at in its line */
    private int offsetOf(String text) {
        var line = lineWith(text);
        return TuiLayout.displayWidth(line.substring(0, line.indexOf(text)));
    }

    /** @return the cell the text starts at in the last line that holds it */
    private int lastOffsetOf(String text) {
        var line = out.toString().lines().filter(candidate -> candidate.contains(text)).reduce((_, last) -> last)
                            .orElseThrow(() -> new AssertionError("no line with " + text + " in:\n" + out));
        return TuiLayout.displayWidth(line.substring(0, line.indexOf(text)));
    }

    /** @return the cell at which the text behind the given start of a row begins */
    private int offsetBehind(String start) {
        var line = lineWith(start);
        var rest = line.substring(line.indexOf(start) + start.length());
        return line.length() - rest.stripLeading().length();
    }

    @Test
    @DisplayName("plan <id>: the sign cell holds the widest plain sign, the state words are measured as written")
    void planTree() throws Exception {
        var plan = "plan-" + word();
        var done = word();
        var running = word();
        var notTaken = word();
        var notInPlan = word();
        serve(Map.of("/api/v1/plans/" + plan + "/process", """
                            {"plan_id":"%s","current_phase":"execute","phase_state":"running",
                             "nodes":[
                               {"node_id":"n1","title":"%s","kind":"state","state":"done","sub_nodes":[],"leaf_tasks":[]},
                               {"node_id":"n2","title":"%s","kind":"state","state":"running","sub_nodes":[],"leaf_tasks":[]},
                               {"node_id":"n3","title":"%s","kind":"state","state":"not_taken","sub_nodes":[],"leaf_tasks":[]},
                               {"node_id":"n4","title":"%s","kind":"state","state":"not_in_plan","sub_nodes":[],"leaf_tasks":[]}]}
                            """.formatted(plan, done, running, notTaken, notInPlan)));

        int code = plainSigns("de", 0, "plan", plan, "--print", "--all");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(offsetOf(done), lastOffsetOf(running), out.toString()),
                            () -> assertEquals(offsetOf(done), offsetOf(notTaken), out.toString()),
                            () -> assertTrue(out.toString().contains("\n  >> laeuft           " + running), out.toString()),
                            () -> assertTrue(lineWith(done).startsWith("  +  fertig"), out.toString()),
                            () -> assertTrue(lineWith(notTaken).startsWith("  -  "), out.toString()),
                            () -> assertTrue(lineWith(notInPlan).startsWith("    .  "), out.toString()));
    }

    @Test
    @DisplayName("plan report: the label column is as wide as the longest label of the language")
    void planReportLabels() throws Exception {
        var plan = "plan-" + word();
        serve(Map.of("/api/v1/plans/" + plan + "/completion", """
                            {"plan_id":"%s","outcome":"merged","reason":"%s",
                             "deliverables":[{"title":"%s","state":"done"}],
                             "own_calls":[{"kind":"design","description":"%s","judgment":"consistent"}]}
                            """.formatted(plan, word(), word(), word())));

        int code = plainSigns("de", 0, "plan", "report", plan);

        var value = offsetBehind("  Ergebnis ");
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(value, offsetBehind("  Grund "), out.toString()),
                            () -> assertEquals(value, offsetBehind("  Liefergegenstaende "), out.toString()),
                            () -> assertEquals(value, offsetBehind("  Eigene Entscheidungen "), out.toString()));
    }

    private static String report(String id, String plan, String subject) {
        return """
                            {"id":"%s","from":{"project_id":"prj","plan_id":"%s"},"kind":"plan.started","subject":"%s",
                             "created_at":"2026-10-16T11:21:00Z"}""".formatted(id, plan, subject);
    }

    private void serveReports(String... reports) throws IOException {
        serve(Map.of("/api/v1/reports", "{\"items\":[" + String.join(",", reports)
                            + "],\"unread_count\":" + reports.length + ",\"has_older\":false,\"older_count\":0}"));
    }

    @Test
    @DisplayName("reports: a name with an umlaut moves no column behind it")
    void reportsColumns() throws Exception {
        var first = "rep-" + Generators.integers(100, 499).next();
        var second = "rep-" + Generators.integers(500, 999).next();
        var firstSubject = word() + " " + word();
        var secondSubject = word() + " " + word();
        serveReports(report(first, UMLAUT + UMLAUT + word(), firstSubject), report(second, word(), secondSubject));

        int code = plainSigns("de", 0, "reports");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("aeae"), out.toString()),
                            () -> assertEquals(timeOffset(first), timeOffset(second), out.toString()));
    }

    @Test
    @DisplayName("reports: where no line is broken, as in a pipe, a long subject moves no time")
    void reportsWithoutAWidth() throws Exception {
        var longId = "rep-" + Generators.integers(100, 499).next();
        var shortId = "rep-" + Generators.integers(500, 999).next();
        var longSubject = IntStream.range(0, 10).mapToObj(_ -> word()).collect(Collectors.joining(" "));
        serveReports(report(longId, word(), longSubject), report(shortId, word(), word()));

        int code = plainSigns("en", 0, "reports");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(lineWith(longId + " ").contains(longSubject), out.toString()),
                            () -> assertEquals(timeOffset(longId), timeOffset(shortId), out.toString()));
    }

    @ParameterizedTest(name = "{0} at COLUMNS={1}")
    @CsvSource({"status, 0", "status, 160", "needs, 0", "epic, 0"})
    @DisplayName("the needs rows: where a long title has its room, every command starts in one column")
    void needsWithRoom(String verb, int columns) throws Exception {
        var epic = "epic-" + word();
        var longTitle = IntStream.range(0, 10).mapToObj(_ -> word()).collect(Collectors.joining(" "));
        var first = "Q-" + Generators.integers(100, 499).next();
        var second = "Q-" + Generators.integers(500, 999).next();
        serve(Map.of("/api/v1/projects", "{\"projects\":[]}",
                            "/api/v1/status", """
                            {"version":"0.1.0","running_since":"2026-11-14T10:00:00Z","workers_count":1,
                             "build_slots_used":0,"build_slots_total":4}""",
                            "/api/v1/epics/" + epic + "/process", """
                            {"epic_id":"%s","title":"%s","project":"%s","state":"running","running_plans":[],
                             "staged_plans":[],"review_ready":false,"alongside_landings":[]}
                            """.formatted(epic, word(), word()),
                            "/api/v1/machine/needs-operator", """
                            {"page":1,"total_pages":1,"has_newer":false,"has_older":false,"total":2,
                             "items":[%s,%s]}
                            """.formatted(need(first, epic, longTitle), need(second, epic, word()))));

        int code = "epic".equals(verb) ? plainSigns("en", columns, verb, epic) : plainSigns("en", columns, verb);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(lineWith("answer " + first).contains(longTitle), out.toString()),
                            () -> assertEquals(offsetOf("answer " + first), offsetOf("answer " + second), out.toString()));
    }

    private static String need(String decision, String epic, String title) {
        var plan = "plan-" + word();
        return """
                            {"kind":"decision","link":"/api/v1/plans/%s/decisions/%s","epic":{"id":"%s","title":"%s"},
                             "plan":{"id":"%s","title":"%s"},"since":"2026-10-20T11:00:00Z","blocks":"plan"}
                            """.formatted(plan, decision, epic, word(), plan, title);
    }

    /** @return the cell the last cell of a report's row starts at: its time, behind two blanks */
    private int timeOffset(String id) {
        var line = lineWith(id + " ");
        return line.lastIndexOf("  ") + 2;
    }

    @Test
    @DisplayName("reports: one long subject moves its own row only, and no row passes the terminal's width")
    void reportsFitTheWidth() throws Exception {
        var longId = "rep-" + Generators.integers(100, 499).next();
        var shortId = "rep-" + Generators.integers(500, 999).next();
        var longSubject = IntStream.range(0, 10).mapToObj(_ -> word()).collect(Collectors.joining(" "));
        serveReports(report(longId, word(), longSubject), report(shortId, word(), word()));

        int code = plainSigns("en", 80, "reports");

        var lines = out.toString().lines().toList();
        var shortRow = lines.indexOf(lineWith(shortId + " "));
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(0, lines.stream().filter(line -> TuiLayout.displayWidth(line) > 80).count(),
                                                "a line passed 80 columns: " + out),
                            // The row of the short subject is whole on its line: the list's hint follows it.
                            () -> assertTrue(lines.get(shortRow + 1).contains("reports read"), out.toString()),
                            () -> assertTrue(out.toString().replaceAll("\\s+", " ").contains(longSubject), out.toString()),
                            () -> assertFalse(out.toString().contains("..."), out.toString()));
    }

    @Test
    @DisplayName("questions: a plan's name with an umlaut moves no column behind it")
    void questionsColumns() throws Exception {
        var phase = word() + word();
        var otherPhase = word() + word();
        var umlautPlan = UMLAUT + word();
        var plan = word();
        serve(Map.of("/api/v1/decisions", """
                            [{"id":"Q-1","scope":"plan","plan":"%s","subject":"plan %s","title":"%s","asking_phase":"%s"},
                             {"id":"Q-2","scope":"plan","plan":"%s","subject":"plan %s","title":"%s","asking_phase":"%s"}]
                            """.formatted(umlautPlan, umlautPlan, word(), phase, plan, plan, word(), otherPhase)));

        int code = plainSigns("de", 0, "questions");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("ae"), out.toString()),
                            () -> assertEquals(offsetOf(phase), offsetOf(otherPhase), out.toString()));
    }

    @Test
    @DisplayName("questions: a long plan name takes no row but its own past the width")
    void questionsGiveWayToTheWidth() throws Exception {
        var plan = Generators.letterStrings(4, 4).next().toLowerCase();
        var longPlan = Generators.letterStrings(60, 60).next().toLowerCase();
        serve(Map.of("/api/v1/decisions", """
                            [{"id":"Q-1","scope":"plan","plan":"%s","title":"%s","asking_phase":"execute"},
                             {"id":"Q-2","scope":"plan","plan":"%s","title":"%s","asking_phase":"execute"}]
                            """.formatted(longPlan, word(), plan, word())));

        int code = plainSigns("en", 80, "questions");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains(longPlan), out.toString()),
                            () -> assertTrue(lineWith("Q-2").contains("execute"), out.toString()),
                            () -> assertTrue(lineWith("Q-2").endsWith("can be undone"), out.toString()));
    }

    @Test
    @DisplayName("epic <id>: a label with an umlaut moves no value beside it")
    void epicLabels() throws Exception {
        var epic = "epic-" + word();
        var source = word();
        serve(Map.of("/api/v1/epics/" + epic, """
                            {"epic_id":"%s","project_id":"prj","display_name":"prj","state":"running","auto_start":true,
                             "overlap_max_files":0,"scope":3,"running":0,"workstreams":[],"sources":["%s"],"landings":7,
                             "findings":{"new":0,"open":0,"kept":0},"watches":{"new":0,"open":0,"kept":0},"events":[]}
                            """.formatted(epic, source)));

        int code = plainSigns("de", 0, "epic", epic);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(offsetOf(source), offsetBehind("  Abschluesse "), out.toString()),
                            () -> assertEquals(offsetOf(source), offsetBehind("  Findings "), out.toString()),
                            () -> assertEquals(offsetOf(source), offsetBehind("  Tokens "), out.toString()));
    }

    @Test
    @DisplayName("projects: a name of wide characters moves no state beside it")
    void projectNames() throws Exception {
        var name = word();
        var wide = Character.toString(Generators.integers(0x4e00, 0x9fa5).next())
                            + Character.toString(Generators.integers(0x4e00, 0x9fa5).next());
        serve(Map.of("/api/v1/projects", """
                            {"favourites":[],"recent":[],"all_projects":[
                              {"project_id":"%s","display_name":"%s","readiness":"ready"},
                              {"project_id":"%s","display_name":"%s","readiness":"ready"}]}
                            """.formatted("prj-" + word(), name, "prj-" + word(), wide)));

        int code = run("en", "en_US.UTF-8", 0, "projects");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(stateOffset(name), stateOffset(wide), out.toString()));
    }

    /** @return the cell at which the state behind the project's name starts */
    private int stateOffset(String name) {
        var line = lineWith(name);
        return TuiLayout.displayWidth(line.substring(0, line.indexOf("ready")));
    }

    private static final String SETTINGS = """
                        {"revision":4,"aspects":[],"language_interface":"de","language_model":"en","documents_mode":"ask",
                         "cleanup_durations":{"plans_after_days":30,"epics_after_days":30,"logs_after_days":30,
                           "reports_after_days":30,"unenrolled_after_days":30,"remind_after_days":3},
                         "consents":[],"credentials":[]}
                        """;

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"en", "de"})
    @DisplayName("config documents: the mark of the mode in force, written <-, moves no text")
    void documentsRows(String locale) throws Exception {
        serve(Map.of("/api/v1/machine/settings", SETTINGS));

        int code = plainSigns(locale, 0, "config", "documents", "--mode", "copy", "--yes");

        var offsets = new ArrayList<Integer>();
        for (var mode : DocumentsMode.values()) {
            offsets.add(offsetOf(Glyphs.ascii(MessageCatalogue.format(locale,
                                "onboard.settings.documents." + mode.wireValue() + "_text", Map.of()))));
        }
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("<-"), out.toString()),
                            () -> assertEquals(1, offsets.stream().distinct().count(), out.toString()));
    }

    @Test
    @DisplayName("config cleanup: a German label with an umlaut moves no value")
    void cleanupDurations() throws Exception {
        serve(Map.of("/api/v1/machine/settings", SETTINGS));

        int code = plainSigns("de", 0, "config", "cleanup", "--no-input");

        var offsets = new ArrayList<Integer>();
        for (var kind : ConfigCleanupCommand.MACHINE_KINDS) {
            offsets.add(offsetBehind(") " + Glyphs.ascii(MessageCatalogue.format("de",
                                "operator.cleanup.durations.kind." + kind, Map.of()))));
        }
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("Archivierte Plaene"), out.toString()),
                            () -> assertEquals(1, offsets.stream().distinct().count(), out.toString()));
    }

    @Test
    @DisplayName("status --ended: a title with an umlaut moves no outcome")
    void endedWork() throws Exception {
        var project = word();
        var umlautTitle = UMLAUT + word();
        var title = word() + word();
        serve(Map.of("/api/v1/projects/" + project + "/ended?page=1", """
                            {"project_id":"%s","page":1,"total_pages":1,"has_older":false,"has_newer":false,
                             "items":[{"id":"%s","kind":"plan","title":"%s","outcome":"merged",
                                       "ended_at":"2026-12-22T10:00:00Z"},
                                      {"id":"%s","kind":"plan","title":"%s","outcome":"merged",
                                       "ended_at":"2026-12-22T09:00:00Z"}]}
                            """.formatted(project, "pln-" + word(), umlautTitle, "pln-" + word(), title)));

        int code = plainSigns("de", 0, "status", "--ended", "--project", project);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(offsetBehind(Glyphs.ascii(umlautTitle)), offsetBehind(title), out.toString()));
    }
}
