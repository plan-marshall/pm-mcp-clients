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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import de.planmarshall.api.control.PlanSettingsUpdateResult;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.resource.StoreDigestComparison;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/**
 * What a verb asks, sends and says where the runtime answers something out of the ordinary: a second conflict,
 * several holds, a draft that is gone, a text with a control sequence in it. The states stand in
 * {@code doc/design/terminal-client/03-dialogues.adoc}, {@code 14-transcripts-decisions.adoc} and
 * {@code 19-actions.adoc}.
 */
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
@DisplayName("a verb answers what the runtime answers")
@Timeout(30)
class DialogueRepairTest {

    private RuntimeFixture fixture;
    private VirtualScreenTerminal screen;
    private StringWriter out;
    private StringWriter err;
    private String plan;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        fixture.writeToken(Generators.letterStrings(12, 20).next());
        screen = VirtualScreenTerminal.create(160, 40);
        out = new StringWriter();
        err = new StringWriter();
        screen.alsoWriteTo(out);
        plan = lower();
    }

    @AfterEach
    void tearDown() throws Exception {
        try {
            screen.close();
        } finally {
            fixture.close();
        }
    }

    private static String lower() {
        return Generators.letterStrings(8, 12).next().toLowerCase(Locale.ROOT);
    }

    /** Types the keys at once: for a dialogue that reads what was typed ahead. */
    private int run(String keys, String... args) {
        screen.type(keys);
        screen.endOfInput();
        return execute(args);
    }

    /** Types each line once its prompt stands on the screen: what was typed before it is dropped. */
    private int runAsked(String keys, String... args) {
        screen.typeEachOncePrompted(out::toString, StartPrompt.SUFFIX, keys);
        return execute(args);
    }

    private int execute(String... args) {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var context = new OperatorContext(env, fixture.base().getParent(), true, ClientEnvironment.capture(env),
                            screen::terminal, null);
        return PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    private String text() {
        return TestText.plain(out.toString());
    }

    private static List<String> bodies(FakeRuntimeServer server, String method, String end) {
        return server.requests().stream().filter(request -> method.equals(request.method()) && request.target().endsWith(end))
                            .map(FakeRuntimeServer.Request::bodyText).toList();
    }

    @Nested
    @DisplayName("a plan's settings")
    class Settings {

        private String settings;

        @BeforeEach
        void describe() {
            settings = """
                                {"plan_id":"%s","revision":7,"values":[
                                  {"aspect":"landing","value":"landing.pull-request","origin":"project",
                                   "choices":["landing.pull-request","landing.main"]}]}
                                """.formatted(plan);
        }

        private FakeRuntimeServer serve(PlanSettingsUpdateResult... answers) throws IOException {
            var next = new AtomicInteger();
            return fixture.start((request, response) -> {
                if (!request.target().endsWith("/settings")) {
                    response.send(404, null, "");
                } else if ("GET".equals(request.method())) {
                    response.json(200, settings);
                } else {
                    var answer = answers[next.getAndIncrement()];
                    response.json(answer.applied() ? 200 : 409, answer.toJson());
                }
            });
        }

        @Test
        @DisplayName("CC-117: a second conflict is asked about again, with the revision of the first")
        void secondConflictAsksAgain() throws Exception {
            var server = serve(PlanSettingsUpdateResult.conflict(8, "landing.main"),
                                PlanSettingsUpdateResult.conflict(9, "landing.pull-request"),
                                PlanSettingsUpdateResult.applied(10));

            var code = run("1\n2\n\n\n", "config", "plan-defaults", "--plan", plan);

            var sent = bodies(server, "PUT", "/settings");
            assertAll(
                                () -> assertEquals(0, code, text()),
                                () -> assertEquals(3, sent.size(), sent + "\n" + text()),
                                () -> assertTrue(sent.get(1).contains("\"revision\":8"), sent.toString()),
                                () -> assertTrue(sent.get(2).contains("\"revision\":9"), sent.toString()),
                                () -> assertFalse(text().contains("is refused"), text()));
        }

        @Test
        @DisplayName("CC-117: a change repeated after a conflict that comes too late says so")
        void repeatedTooLate() throws Exception {
            serve(PlanSettingsUpdateResult.conflict(8, "landing.main"), PlanSettingsUpdateResult.tooLate("landing"));

            var code = run("1\n2\n\n", "config", "plan-defaults", "--plan", plan);

            assertAll(
                                () -> assertEquals(1, code, text()),
                                () -> assertTrue(err.toString().contains("Too late: " + plan + " landing;"), text() + err),
                                () -> assertFalse(out.toString().contains("Too late"), out.toString()),
                                () -> assertFalse(text().contains("is refused"), text()));
        }

        @Test
        @DisplayName("CC-108: a group the plan has no settings in is refused on the error stream")
        void emptyGroupOnTheErrorStream() throws Exception {
            serve();

            var code = run("", "config", "roles", "--plan", plan);

            assertAll(
                                () -> assertEquals(1, code, err.toString()),
                                () -> assertTrue(err.toString().contains(plan + " has no settings in "), err.toString()),
                                () -> assertFalse(out.toString().contains("has no settings in"), out.toString()));
        }
    }

    @Nested
    @DisplayName("a drafted decomposition")
    class Decomposition {

        private static final String CUT = """
                            {"epic_id":"%s","status":"review","revision":4,
                             "workstreams":[{"id":"WS-1","name":"Reconnect","order":1,
                               "staged_plans":[{"plan_id":"%s","title":"t","expected_surface":["pm-relay/src/cursor"],
                                 "dependencies":[],"status":"staged"}]}],
                             "findings":[]}
                            """;

        /** The epic, whose name the plan's field holds here. */
        private FakeRuntimeServer serve(boolean checked) throws IOException {
            var cut = CUT.formatted(plan, lower());
            return fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/epics/" + plan + "/actions")) {
                    response.json(200, """
                                        {"subject_id":"%s","subject_kind":"epic","state":"running",
                                         "actions":[{"action":"decompose","available":true}]}
                                        """.formatted(plan));
                } else if (path.endsWith("/epics/" + plan)) {
                    response.json(200, """
                                        {"epic_id":"%s","project_id":"pr","display_name":"pr","state":"running",
                                         "auto_start":false,"overlap_max_files":0,"scope":3,"running":0,"workstreams":[],
                                         "sources":[],"landings":0,"findings":{"new":0,"open":0,"kept":0},
                                         "watches":{"new":0,"open":0,"kept":0},"events":[]}
                                        """.formatted(plan));
                } else if (path.endsWith("/decomposition") || checked && path.endsWith("/decomposition/check")) {
                    response.json(200, cut);
                } else if (path.endsWith("/decomposition/commit")) {
                    response.json(409, "{\"error\":\"conflict\",\"message\":\"" + Generators.letterStrings(4, 12).next() + "\"}");
                } else {
                    response.send(404, null, "");
                }
            });
        }

        @Test
        @DisplayName("CC-116: a draft that is gone at Enter is said, with exit code 1")
        void goneAtTheCheck() throws Exception {
            serve(false);

            var code = runAsked("\n", "epic", "decompose", plan, "--project", "pr");

            assertAll(
                                () -> assertEquals(1, code, text() + err),
                                () -> assertTrue(err.toString().contains("No decomposition is drafted for " + plan + " yet."),
                                                    text() + err));
        }

        @Test
        @DisplayName("CC-116: a commit that did not happen is said, and the draft is shown and asked again")
        void notCommitted() throws Exception {
            serve(true);

            var code = runAsked("\nq\n", "epic", "decompose", plan, "--project", "pr");

            assertAll(
                                () -> assertTrue(text().contains("The draft was not committed: "), code + text() + err),
                                () -> assertEquals(3, code, text() + err));
        }

        @Test
        @DisplayName("CC-115: outside the start of an epic the draft names no step of three")
        void noStepOutsideTheStart() throws Exception {
            serve(true);

            var code = run("q\n", "epic", "decompose", plan, "--project", "pr");

            assertAll(
                                () -> assertEquals(3, code, text() + err),
                                () -> assertTrue(text().contains("Decomposition \u00b7 " + plan), text() + err),
                                () -> assertFalse(text().contains("[3/3]"), text()));
        }
    }

    @Test
    @DisplayName("CC-121: a terminal that cannot be opened is said in the operator's language")
    void terminalNotOpened() {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "de_DE.UTF-8");
        var reason = lower();
        var context = new OperatorContext(env, fixture.base().getParent(), true, ClientEnvironment.capture(env),
                            () -> {
                                throw new IOException(reason);
                            }, null);
        var prompt = new StartPrompt(context, new PrintWriter(out), "de", false);

        var failure = assertThrows(IllegalStateException.class, prompt::reader);

        assertEquals("Das Terminal ließ sich nicht öffnen: " + reason, failure.getMessage());
    }

    @Test
    @DisplayName("CC-019: accept-edit entry reads and accepts the pending entry's own file")
    void entryIsAcceptedAtItsPath() throws Exception {
        var entry = lower();
        var bytes = Generators.integers(1, 99_999);
        var stored = new StoreDigestComparison("pending/" + entry + "/entry.json", bytes.next(), "a" + lower(), bytes.next(),
                            "b" + lower(), null);
        var server = fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, JsonTree.write(stored.toMap()));
            } else if (request.target().endsWith("/projects/pr/stores/accept-edit")) {
                response.json(200, "{\"status\":\"accepted\",\"new_sha256\":\"" + stored.currentSha256() + "\"}");
            } else {
                response.send(404, null, "");
            }
        });

        var code = run("y\n", "accept-edit", "entry", entry, "--project", "pr");

        assertAll(
                            () -> assertEquals(0, code, text() + err),
                            () -> assertTrue(server.requests().getFirst().target().replace("%2F", "/")
                                                                    .endsWith("/projects/pr/stores/digest?path=pending/" + entry + "/entry.json"),
                                                server.requests().getFirst().target()),
                            () -> assertEquals(1, bodies(server, "POST", "/projects/pr/stores/accept-edit").size(),
                                                server.requests().toString()),
                            () -> assertTrue(bodies(server, "POST", "/projects/pr/stores/accept-edit").getFirst()
                                                                    .contains("pending/" + entry + "/entry.json"),
                                                server.requests().toString()),
                            () -> assertTrue(bodies(server, "POST", "/projects/pr/stores/accept-edit").getFirst()
                                                                    .contains(stored.currentSha256()),
                                                server.requests().toString()));
    }
}
