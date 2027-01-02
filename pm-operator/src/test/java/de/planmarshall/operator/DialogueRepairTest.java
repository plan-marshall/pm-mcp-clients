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
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import de.planmarshall.api.control.HoldResolutionResult;
import de.planmarshall.api.control.PlanSettingsUpdateResult;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.resource.StoreDigestComparison;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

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
    /** How many terminals the verb asked for. */
    private AtomicInteger terminals;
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
        terminals = new AtomicInteger();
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
                            () -> {
                                terminals.incrementAndGet();
                                return screen.terminal();
                            }, null);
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
        @DisplayName("CC-108, CR2-303: a group the plan has no settings in is refused on the error stream, with the mark")
        void emptyGroupOnTheErrorStream() throws Exception {
            serve();

            var code = run("", "config", "roles", "--plan", plan);

            assertAll(
                                () -> assertEquals(1, code, err.toString()),
                                () -> assertTrue(TestText.plain(err.toString()).contains("\u2717 " + plan + " has no settings in "),
                                                    err.toString()),
                                () -> assertFalse(out.toString().contains("has no settings in"), out.toString()));
        }
    }

    @Nested
    @DisplayName("what holds a plan")
    class Holds {

        private String first;
        private String second;

        private FakeRuntimeServer serve(String holds) throws IOException {
            return fixture.start((request, response) -> {
                if (request.target().endsWith("/holds")) {
                    response.json(200, holds);
                } else {
                    response.send(404, null, "");
                }
            });
        }

        private String hold(String id, String cause, String act) {
            return """
                                {"hold_id":"%s","subject_id":"%s","subject_kind":"plan","kind":"stalled",
                                 "cause":"%s","attempts":0,"acts":["%s"]}""".formatted(id, plan, cause, act);
        }

        @BeforeEach
        void causes() {
            first = lower();
            second = lower();
        }

        @Test
        @DisplayName("CR2-107: where several things hold the plan, the verb without an id asks which one")
        void severalHoldsAreAsked() throws Exception {
            // The runtime serves cause codes: the kind names the cause when the code is unknown, and
            // the chosen hold's own cause is printed.
            var overdue = hold("H-2", "no_change", "recycle")
                                .replace("\"kind\":\"stalled\"", "\"kind\":\"overdue\"");
            serve("[" + hold("H-1", first, "retry") + "," + overdue + "]");

            var code = run("2\nq\n", "plan", "resolve", plan);

            var shown = text();
            assertAll(
                                () -> assertEquals(3, code, shown + err),
                                () -> assertTrue(shown.contains("Several things hold " + plan + ". Which one?"), shown),
                                () -> assertTrue(shown.contains(
                                                    "cause   The awaited object showed no change within its bound."), shown),
                                () -> assertFalse(shown.contains("cause   The plan is making no progress."), shown));
        }

        @Test
        @DisplayName("CC-114: an act this version does not know asks its consent, and no sends nothing")
        void unknownActAsks() throws Exception {
            var act = lower();
            var server = serve("[" + hold("H-1", first, act) + "]");

            var code = run("n\n", "plan", "resolve", plan, "H-1", "--act", act);

            assertAll(
                                () -> assertEquals(0, code, text() + err),
                                () -> assertTrue(text().contains("Send " + act + "? This version does not know what it does."), text()),
                                () -> assertTrue(text().contains("y) yes   n) no   q) leave   ?"), text()),
                                () -> assertEquals(List.of(), bodies(server, "POST", "/resolve")));
        }

        @Test
        @DisplayName("CR2-259: leaving after an act was sent says that the hold is still there, not that nothing was sent")
        void leftAfterAnAct() throws Exception {
            var held = "[" + hold("H-1", first, "retry") + "]";
            var server = fixture.start((request, response) -> {
                if (request.target().endsWith("/holds")) {
                    response.json(200, held);
                } else if (request.target().endsWith("/resolve")) {
                    response.json(200, new HoldResolutionResult("H-1", false, second, plan).toJson());
                } else {
                    response.send(404, null, "");
                }
            });

            var code = run("r\nq\n", "plan", "resolve", plan);

            assertAll(
                                () -> assertEquals(3, code, text() + err),
                                () -> assertEquals(1, bodies(server, "POST", "/resolve").size()),
                                () -> assertTrue(text().contains("Left what holds " + plan + ". It is still held."), text()),
                                () -> assertFalse(text().contains("Nothing was sent."), text()));
        }

        @Test
        @DisplayName("CR2-259: leaving the plan's end after another act was sent does not say that nothing was sent")
        void endLeftAfterAnAct() throws Exception {
            var held = "[" + hold("H-1", first, "retry").replace("[\"retry\"]", "[\"retry\",\"end_plan\"]") + "]";
            fixture.start((request, response) -> {
                if (request.target().endsWith("/holds")) {
                    response.json(200, held);
                } else if (request.target().endsWith("/resolve")) {
                    response.json(200, new HoldResolutionResult("H-1", false, second, plan).toJson());
                } else if (request.target().endsWith("/actions")) {
                    response.json(200, """
                                        {"subject_id":"%s","subject_kind":"plan","state":"held","actions":[{"action":"cancel","available":true}]}
                                        """.formatted(plan));
                } else {
                    response.send(404, null, "");
                }
            });

            var code = run("r\nx\nq\n", "plan", "resolve", plan);

            assertAll(
                                () -> assertEquals(3, code, text() + err),
                                () -> assertTrue(text().contains("Reason"), text()),
                                () -> assertTrue(text().contains("Left what holds " + plan + ". It is still held."), text()),
                                () -> assertFalse(text().contains("Nothing was sent."), text()));
        }

        @Test
        @DisplayName("CR2-122: ? at the consent explains what yes and no do, and asks again")
        void consentIsExplained() throws Exception {
            var server = serve("""
                                [{"hold_id":"H-1","subject_id":"%s","subject_kind":"plan","kind":"integrity_hold",
                                  "cause":"%s","attempts":0,"file_path":"%s.json","recorded_size":4812,
                                  "recorded_digest":"3f9a","current_size":5034,"current_digest":"b70d",
                                  "acts":["retry","accept","abort"]}]
                                """.formatted(plan, first, second));

            var code = run("?\nq\n", "plan", "resolve", plan, "H-1", "--act", "accept");

            assertAll(
                                () -> assertEquals(3, code, text() + err),
                                () -> assertTrue(text().replaceAll("\\s+", " ").contains(
                                                                        "Yes sends the act, and it cannot be taken back; no sends nothing, and the plan stays held."),
                                                    text()),
                                () -> assertEquals(2, text().split("n\\) no   q\\) leave   \\?", -1).length - 1, text()),
                                () -> assertEquals(List.of(), bodies(server, "POST", "/resolve")));
        }
    }

    @Nested
    @DisplayName("a decision")
    class Decisions {

        private String own;
        private String evidence = "";

        private FakeRuntimeServer serve(String part) throws IOException {
            var path = "/api/v1/plans/" + plan + "/decisions/Q-1";
            return fixture.start(OpenDecisions.listing((request, response) -> {
                if (path.equals(request.target()) && "GET".equals(request.method())) {
                    response.json(200, """
                                        {"id":"Q-1","title":"%s","subject":"plan %s","scope":"plan","asking_role":"implement",
                                         "blocks":"plan","reversibility":"reversible","plan":"%s","parts":[%s]%s}
                                        """.formatted(own, plan, plan, part, evidence));
                } else if (request.target().startsWith(path + "/")) {
                    response.json(200, "{\"ok\":true}");
                } else {
                    response.send(404, null, "");
                }
            }, path));
        }

        private Map<String, Object> answer(FakeRuntimeServer server) throws IOException {
            var sent = bodies(server, "POST", "/answer");
            assertEquals(1, sent.size(), sent + "\n" + text() + err);
            return JsonTree.asObject(JsonTree.parse(sent.getFirst()));
        }

        @BeforeEach
        void words() {
            own = lower();
        }

        @ParameterizedTest(name = "answer Q-1{0}")
        @ValueSource(strings = {"", " --words", " --words --no-input"})
        @DisplayName("CC-074: a value is asked for as one, and sent as it was typed")
        void valueIsSentAsTyped(String form) throws Exception {
            var server = serve("""
                                {"part_id":"1","question":"%s","answer_type":"value","allow_own_words":false,"options":[]}
                                """.formatted(lower()));
            var value = lower();

            var code = switch (form) {
                case "" -> runAsked("w\n" + value + "\n", "answer", "Q-1");
                case " --words" -> run("", "answer", "Q-1", "--words", value);
                default -> run("", "answer", "Q-1", "--words", value, "--no-input");
            };

            assertEquals(0, code, text() + err);
            assertEquals(Map.of("1", value), answer(server).get("part_answers"));
        }

        @ParameterizedTest(name = "answer Q-1 {0}")
        @ValueSource(strings = {"", "1"})
        @DisplayName("CC-074: a part that takes several options is said to be beyond this version, and nothing is sent")
        void severalOptionsAreNotAnswered(String option) throws Exception {
            var server = serve("""
                                {"part_id":"1","question":"%s","answer_type":"several_options",
                                 "options":[{"key":"1","label":"%s"},{"key":"2","label":"%s"}]}
                                """.formatted(lower(), lower(), lower()));

            var code = option.isEmpty() ? run("1\n", "answer", "Q-1") : run("", "answer", "Q-1", option);

            assertAll(
                                () -> assertEquals(1, code, text() + err),
                                () -> assertTrue((text() + err).contains("This part takes several options, and this version can send one only."),
                                                    text() + err),
                                () -> assertEquals(List.of(), bodies(server, "POST", "/answer")));
        }

        @ParameterizedTest(name = "an option keyed {0}")
        @CsvSource({"l, l) later", "w, w) in my own words", "h, h) chat", "x, x) none fits"})
        @DisplayName("CC-078: an option keyed like a dialogue key is the option, and the dialogue does not offer the key")
        void optionKeyWins(String key, String offered) throws Exception {
            var server = serve("""
                                {"part_id":"1","question":"%s","allow_own_words":true,
                                 "options":[{"key":"%s","label":"%s"},{"key":"2","label":"%s"}]}
                                """.formatted(lower(), key, lower(), lower()));

            var code = runAsked(key + "\n", "answer", "Q-1");

            assertAll(
                                () -> assertEquals(0, code, text() + err),
                                () -> assertFalse(text().contains(offered), text()),
                                () -> assertEquals(key, answer(server).get("option")));
        }

        private String oneOf(String evidence, String... keys) {
            var options = new StringBuilder();
            for (var key : keys) {
                options.append(options.isEmpty() ? "" : ",").append("{\"key\":\"" + key + "\",\"label\":\"" + lower() + "\"}");
            }
            return """
                                {"part_id":"1","question":"%s","allow_own_words":true%s,"options":[%s]}
                                """.formatted(lower(), evidence, options);
        }

        @Test
        @DisplayName("CR2-127: ? names each field of the evidence that the hint left out, and a path a shell takes as one word")
        void evidenceInFull() throws Exception {
            var folder = lower();
            var summary = lower();
            evidence = """
                                ,"evidence":{"file":"%s/a file.java","lines":"12\\nignored\\n$(printf injected)","summary":"%s","digest":"%s"}
                                """.formatted(folder, summary, plan);
            serve(oneOf("", "1", "2"));

            var code = runAsked("?\nq\n", "answer", "Q-1");

            var shown = text().replaceAll("\\s+", " ");
            assertAll(
                                () -> assertEquals(3, code, shown + err),
                                () -> assertTrue(shown.contains("less +12 '" + folder + "/a file.java'"), shown),
                                () -> assertFalse(shown.contains("less +12 $(printf"), "only the digits of the line reach the command: " + shown),
                                () -> assertTrue(shown.contains("digest " + plan), shown),
                                () -> assertFalse(shown.contains("summary " + summary), shown));
        }

        @Test
        @DisplayName("CR2-125: a printed command names the scope the call named")
        void printedCommandKeepsTheScope() throws Exception {
            serve(oneOf("", "1", "2"));

            var code = run("", "answer", plan + "/Q-1", "--no-input");

            assertAll(
                                () -> assertEquals(3, code, text() + err),
                                () -> assertTrue(text().contains("Needs a choice: answer " + plan + "/Q-1 1|2|later"), text()));
        }

        @Test
        @DisplayName("CC-074: a part that takes several options is said before the first question and under --no-input")
        void severalOptionsAreSaidFirst() throws Exception {
            var first = lower();
            var server = serve(oneOf("", "1", "2").replaceFirst("\"question\":\"[a-z]+\"", "\"question\":\"" + first + "\"") + ","
                                + oneOf(",\"answer_type\":\"several_options\"", "1", "2").replace("\"part_id\":\"1\"", "\"part_id\":\"2\""));

            var asked = run("1\n", "answer", "Q-1");
            var shown = text();
            var quiet = run("", "answer", "Q-1", "--no-input");

            assertAll(
                                () -> assertEquals(1, asked, text() + err),
                                () -> assertEquals(1, quiet, text() + err),
                                () -> assertFalse(shown.contains("Choose: 1-2"), shown),
                                () -> assertFalse(shown.contains("[part 1 of 2]"), shown),
                                () -> assertEquals(List.of(), bodies(server, "POST", "/answer")));
        }

        @Test
        @DisplayName("CC-078: the option's own spelling of its key is sent, whatever case was typed")
        void ownSpellingIsSent() throws Exception {
            var server = serve(oneOf("", "Alpha", "Beta"));

            var code = run("", "answer", "Q-1", "alpha", "--no-input");

            assertAll(
                                () -> assertEquals(0, code, text() + err),
                                () -> assertEquals("Alpha", answer(server).get("option")));
        }

        @Test
        @DisplayName("CR2-014: a withdrawal carries no option, so a part that takes several options does not refuse it")
        void severalOptionsCanBeWithdrawn() throws Exception {
            var server = serve(oneOf(",\"answer_type\":\"several_options\"", "1", "2"));

            var code = runAsked("\n", "answer", "Q-1", "withdraw");

            assertAll(
                                () -> assertFalse((text() + err).contains("This part takes several options"), text() + err),
                                () -> assertEquals(0, code, text() + err),
                                () -> assertEquals(1, bodies(server, "POST", "/withdraw").size(), server.requests().toString()));
        }

        @Test
        @DisplayName("CR2-359: the line of a withdrawal carries its mark in the done role, past the writer that removes sequences")
        void withdrawalPaintsItsMark() throws Exception {
            serve(oneOf("", "1", "2"));

            var code = runAsked("\n", "answer", "Q-1", "withdraw");

            assertAll(
                                () -> assertEquals(0, code, text() + err),
                                () -> assertTrue(out.toString().contains(
                                                                        "\u001b[32m\u2713\u001b[0m Q-1: you asked the plan to think again."),
                                                    out.toString()));
        }

        @ParameterizedTest(name = "answer Q-1 {0} is sent as {0}")
        @ValueSource(strings = {"a", "A"})
        @DisplayName("CC-078: of two options whose keys differ in case only, the one typed is sent")
        void exactKeyWins(String key) throws Exception {
            var server = serve(oneOf("", "a", "A"));

            var code = run("", "answer", "Q-1", key, "--no-input");

            assertAll(
                                () -> assertEquals(0, code, text() + err),
                                () -> assertEquals(key, answer(server).get("option")));
        }

        @ParameterizedTest(name = "answer Q-1 {0} --action later")
        @ValueSource(strings = {"1", "--words"})
        @DisplayName("CR2-014: an answer beside another --action is refused, and nothing is sent")
        void optionOrAction(String given) throws Exception {
            var server = serve(oneOf("", "1", "2"));
            var answer = "--words".equals(given) ? given + " " + lower() : given;

            var code = run("", ("answer Q-1 " + answer + " --action later").split(" "));

            assertAll(
                                () -> assertEquals(2, code, text() + err),
                                () -> assertTrue(err.toString().contains("Give an answer or --action later, not both. Nothing was sent."), err.toString()),
                                () -> assertEquals(List.of(), bodies(server, "POST", "/answer")));
        }

        @Test
        @DisplayName("CR2-125: back at the confirmation of a single part asks the part again")
        void backAtTheConfirmation() throws Exception {
            var server = serveCostly("""
                                {"part_id":"1","question":"%s","answer_type":"value","allow_own_words":false,"options":[]}
                                """.formatted(lower()));
            var first = lower();
            var second = lower();

            var code = runAsked("w\n" + first + "\nb\nw\n" + second + "\n\n", "answer", "Q-1");

            assertAll(
                                () -> assertEquals(0, code, text() + err),
                                () -> assertTrue(text().contains("Decide? [Enter]   b) back   q) leave   ?"), text()),
                                () -> assertEquals(Map.of("1", second), answer(server).get("part_answers")));
        }

        @Test
        @DisplayName("CR2-128: the note of the command line stands in the answer the dialogue sends")
        void noteIsKept() throws Exception {
            var server = serveCostly(oneOf(",\"allow_note\":true", "1", "2"));
            var note = lower();

            var code = runAsked("1\n\n", "answer", "Q-1", "--note", note);

            assertAll(
                                () -> assertEquals(0, code, text() + err),
                                () -> assertEquals(note, answer(server).get("note")));
        }

        /** The same decision, costly to take back: its answer is confirmed. */
        private FakeRuntimeServer serveCostly(String part) throws IOException {
            var path = "/api/v1/plans/" + plan + "/decisions/Q-1";
            return fixture.start(OpenDecisions.listing((request, response) -> {
                if (path.equals(request.target()) && "GET".equals(request.method())) {
                    response.json(200, """
                                        {"id":"Q-1","title":"%s","subject":"plan %s","scope":"plan","asking_role":"implement",
                                         "blocks":"plan","reversibility":"irreversible","plan":"%s","parts":[%s]}
                                        """.formatted(own, plan, plan, part));
                } else if (request.target().startsWith(path + "/")) {
                    response.json(200, "{\"ok\":true}");
                } else {
                    response.send(404, null, "");
                }
            }, path));
        }
    }

    @Test
    @DisplayName("CC-020: a decision that a chat opens is asked on the chat's own terminal")
    void openedOnTheSameTerminal() throws Exception {
        var path = "/api/v1/plans/" + plan + "/decisions/Q-1";
        var question = lower();
        var title = lower();
        var first = lower();
        var second = lower();
        var message = lower();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if (path.equals(request.target())) {
                response.json(200, """
                                    {"id":"Q-1","title":"%s","subject":"plan %s","scope":"plan","asking_role":"implement",
                                     "blocks":"plan","reversibility":"reversible","plan":"%s","parts":[{"part_id":"1",
                                     "question":"%s","options":[{"key":"1","label":"%s"},{"key":"2","label":"%s"}]}]}
                                    """.formatted(title, plan, plan, question, first, second));
            } else if (request.target().endsWith("/actions")) {
                response.json(200, """
                                    {"subject_id":"%s","subject_kind":"plan","state":"running",
                                     "actions":[{"action":"chat","available":true}]}
                                    """.formatted(plan));
            } else if (request.target().endsWith("/chat")) {
                response.json(200, """
                                    {"id":"C-1","subject":{"kind":"plan","id":"%s"},"role":{"name":"replan","model":"sonnet"},
                                     "scope":"plan","state":"chat.turn","context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},
                                     "turns":[{"turn_id":"T-1","kind":"message","author":"replan","status":"complete",
                                       "format":"plain","untrusted":false,"text":"%s","steps":[],
                                       "refs":[{"kind":"decision","id":"Q-1"}],"at":"2026-10-16T10:00:00Z"}]}
                                    """.formatted(plan, message));
            } else {
                response.send(404, null, "");
            }
        }, path));
        screen.typeOnceShown(out::toString, question, "q\n");

        run("o Q-1\n\n", "plan", "chat", plan);

        assertAll(
                            () -> assertTrue(text().contains(question), text() + err),
                            () -> assertEquals(1, terminals.get(), text()));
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
    @DisplayName("CC-132: an epic whose answer cannot be read is said to be unreadable, not refused")
    void unreadableEpic() throws Exception {
        fixture.start((_, response) -> response.json(200, "{\"epic_id\":7}"));
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var client = new WorkActionsClient(new OperatorContext(env, fixture.base().getParent(), true,
                            ClientEnvironment.capture(env), screen::terminal, null));

        var failure = assertThrows(IOException.class, () -> client.epic(plan));

        assertEquals("The answer of the runtime about " + plan + " cannot be read. Nothing was changed.", failure.getMessage());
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
