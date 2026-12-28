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
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.json.JsonTree;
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
 * The notices of the decision events in the catalogue's form ({@code 06-event-catalogue.adoc}, States,
 * Process &amp; Decisions): the event names the decision by its address and revision, and what the notice
 * says of the question is read from the decision's own resource.
 */
@EnableGeneratorController
@DisplayName("The console's notice of an announced decision")
class AnnouncedDecisionNoticeTest {

    private static final String NOTIFICATION = "\u001B]9;";

    @TempDir
    Path tempDir;

    /** What the runtime serves: a body per path, everything else is not found. */
    private final Map<String, String> served = new ConcurrentHashMap<>();

    private RuntimeFixture fixture;
    private ByteArrayOutputStream rendered;
    private Terminal terminal;
    private LineReader reader;
    private PmConsole console;

    @BeforeEach
    void setUp() throws Exception {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            var body = served.get(request.target());
            if (body != null) {
                response.json(200, body);
            } else {
                response.send(404, null, "");
            }
        });
        rendered = new ByteArrayOutputStream();
        terminal = new DumbTerminal("xterm", "xterm-256color",
                            new ByteArrayInputStream(new byte[0]), rendered, StandardCharsets.UTF_8);
        reader = LineReaderBuilder.builder().terminal(terminal).build();
        var environment = fixture.environment();
        // A terminal that shows desktop notifications, so that their text can be asserted.
        environment.put("TERM_PROGRAM", "iTerm.app");
        console = new PmConsole(new OperatorContext(environment, tempDir, true,
                            ClientEnvironment.capture(environment), () -> terminal, null));
    }

    @AfterEach
    void tearDown() throws Exception {
        if (terminal != null) {
            terminal.close();
        }
        if (fixture != null) {
            fixture.close();
        }
    }

    @Test
    @DisplayName("decision.opened with an address and a revision raises the full question notice, read from the resource")
    void openedReadsTheDecisionAtItsAddress() {
        var plan = Generators.letterStrings(4, 12).next();
        var id = questionId();
        var title = Generators.letterStrings(8, 20).next();
        var label = Generators.letterStrings(4, 12).next();
        served.put("/api/v1/plans/" + plan + "/decisions/" + id, JsonTree.write(Map.of(
                            "id", id, "revision", 1, "title", title, "scope", "plan", "plan", plan,
                            "subject", "plan " + plan, "blocks", "plan", "reversibility", "reversible",
                            "parts", List.of(Map.of("part_id", "1", "question", "?", "recommendation", "2",
                                                "options", List.of(Map.of("key", "1", "label", "Keep"),
                                                                    Map.of("key", "2", "label", label)))))));

        console.applyConsoleEvent("decision.opened", decision("decision.opened", "plan", plan, id), reader);

        assertEquals("! Decide " + id + "  " + title + " \u00b7 blocks the plan \u00b7 2) " + label
                            + "  \u2192  answer " + id, notice("! Decide"));
    }

    @Test
    @DisplayName("decision.opened of a waiver request raises the waiver notice with the reason the resource names")
    void openedWaiverReadsItsReason() {
        var plan = Generators.letterStrings(4, 12).next();
        var id = "WR-" + Generators.integers(1, 99).next();
        var reason = Generators.letterStrings(8, 20).next();
        served.put("/api/v1/plans/" + plan + "/decisions/" + id, JsonTree.write(Map.of(
                            "id", id, "revision", 1, "title", "", "scope", "plan", "plan", plan,
                            "subject", "plan " + plan, "blocks", "plan", "is_waiver", true,
                            "waiver_gate", "ci_check:integration-tests", "waiver_reason", reason)));

        console.applyConsoleEvent("decision.opened", decision("decision.opened", "plan", plan, id), reader);

        assertAll(
                            () -> assertEquals("! Waive " + id + "  plan " + plan + " \u00b7 " + reason
                                                + "  \u2192  answer " + id, notice("! Waive")),
                            () -> assertEquals("plan " + plan + " asks for a waiver", notification())
        );
    }

    @ParameterizedTest(name = "asked by {0}")
    @CsvSource({
                        "plan, /api/v1/plans/%s/decisions/%s, plan %s asks a question",
                        "epic, /api/v1/epics/%s/decisions/%s, epic %s asks a question",
                        "workspace, /api/v1/projects/%s/workspace/decisions/%s, the setup of %s asks a question",
                        "machine, /api/v1/machine/decisions/%2$s, this machine asks a question"})
    @DisplayName("the address and the scope name the route the decision is read at, and the notification names who asks")
    void everyScopeIsReadAtItsRoute(String kind, String path, String notification) {
        var scopeId = "machine".equals(kind) ? "machine" : Generators.letterStrings(4, 12).next();
        var id = questionId();
        var title = Generators.letterStrings(8, 20).next();
        var scope = "workspace".equals(kind) ? "setup" : kind;
        served.put(path.formatted(scopeId, id), JsonTree.write(Map.of("id", id, "revision", 1, "title", title,
                            "scope", scope, "subject", scopeId, "blocks", "nothing")));

        console.applyConsoleEvent("decision.opened", decision("decision.opened", kind, scopeId, id), reader);

        assertAll(
                            () -> assertTrue(notice("! Decide").startsWith("! Decide " + id + "  " + title + " \u00b7 "),
                                                output()),
                            () -> assertEquals(notification.formatted(scopeId), notification())
        );
    }

    @Test
    @DisplayName("a decision of a start is read at its entry, and the notification names the project of the start")
    void decisionOfAnEntry() {
        var entry = Generators.letterStrings(4, 12).next();
        var project = Generators.letterStrings(4, 12).next();
        var id = questionId();
        var title = Generators.letterStrings(8, 20).next();
        served.put("/api/v1/entries/" + entry + "/decisions/" + id, JsonTree.write(Map.of("id", id, "revision", 1,
                            "title", title, "scope", "entry", "subject", entry, "blocks", "entry")));

        console.applyConsoleEvent("decision.opened", Map.of("event", "decision.opened",
                            "at", "2026-10-16T12:00:00Z",
                            "scope", Map.of("kind", "entry", "id", entry, "project_id", project),
                            "address", entry + "/" + id, "revision", 1), reader);

        assertAll(
                            () -> assertTrue(notice("! Decide").startsWith("! Decide " + id + "  " + title), output()),
                            () -> assertEquals("the start in " + project + " asks a question", notification())
        );
    }

    @ParameterizedTest(name = "the runtime answers {0}")
    @ValueSource(strings = {"nothing", "[]", "{\"id\":\"Q-OTHER\",\"scope\":\"plan\"}", "{\"revision\":1}"})
    @DisplayName("a decision that cannot be read is named by its id and its scope, and nothing is made up about it")
    void unreadableDecisionIsNamedByTheEvent(String answer) {
        var plan = Generators.letterStrings(4, 12).next();
        var id = questionId();
        if (!"nothing".equals(answer)) {
            served.put("/api/v1/plans/" + plan + "/decisions/" + id, answer);
        }

        console.applyConsoleEvent("decision.opened", decision("decision.opened", "plan", plan, id), reader);

        assertEquals("! Decide " + id + "  plan " + plan + "  \u2192  answer " + id, notice("! Decide"));
    }

    @Test
    @DisplayName("decision.answered of another channel raises the answered-elsewhere line with the channel alone")
    void answeredOverAnotherChannel() {
        var plan = Generators.letterStrings(4, 12).next();
        var id = questionId();

        console.applyConsoleEvent("decision.answered", answered(plan, id, "web"), reader);

        assertEquals("\u2013 " + id + " was answered in the web app. Nothing was sent from here.", notice("\u2013 "));
    }

    @Test
    @DisplayName("decision.answered over the console's own channel raises no line: it may be this console's answer")
    void answeredOverTheConsoleChannel() {
        var id = questionId();

        console.applyConsoleEvent("decision.answered", answered(Generators.letterStrings(4, 12).next(), id, "cli"),
                            reader);

        assertFalse(output().contains(id), output());
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"decision.opened", "decision.answered"})
    @DisplayName("an event that names no decision by its address raises no notice")
    void withoutAnAddressNoNotice(String event) {
        console.applyConsoleEvent(event, Map.of("event", event, "scope", Map.of("kind", "plan", "id", "p"),
                            "revision", 1, "channel", "web"), reader);

        assertAll(
                            () -> assertFalse(output().contains("! "), output()),
                            () -> assertFalse(output().contains("was answered"), output())
        );
    }

    private static String questionId() {
        return "Q-" + Generators.integers(100, 999).next();
    }

    private static Map<String, Object> answered(String plan, String id, String channel) {
        return Map.of("event", "decision.answered", "at", "2026-10-16T12:00:00Z",
                            "scope", Map.of("kind", "plan", "id", plan),
                            "address", plan + "/" + id, "revision", 1, "channel", channel);
    }

    /** A decision event as the runtime sends it: the envelope, the address and the revision. */
    private static Map<String, Object> decision(String event, String kind, String scopeId, String id) {
        var scope = switch (kind) {
            case "workspace" -> Map.<String, Object>of("kind", kind, "project_id", scopeId);
            case "machine" -> Map.<String, Object>of("kind", kind);
            default -> Map.<String, Object>of("kind", kind, "id", scopeId);
        };
        return Map.of("event", event, "at", "2026-10-16T12:00:00Z", "scope", scope,
                            "address", scopeId + "/" + id, "revision", 1);
    }

    private String output() {
        terminal.writer().flush();
        return TestText.plain(rendered.toString(StandardCharsets.UTF_8));
    }

    /** The one printed line that starts with the text. */
    private String notice(String start) {
        var lines = output().lines().map(String::strip).filter(line -> line.contains(start))
                            .map(line -> line.substring(line.indexOf(start))).toList();
        assertEquals(1, lines.size(), output());
        return lines.getFirst();
    }

    /** The text of the one desktop notification. */
    private String notification() {
        terminal.writer().flush();
        var text = rendered.toString(StandardCharsets.UTF_8);
        var start = text.indexOf(NOTIFICATION);
        assertTrue(start >= 0, text);
        return text.substring(start + NOTIFICATION.length(), text.indexOf('\u0007', start));
    }
}
