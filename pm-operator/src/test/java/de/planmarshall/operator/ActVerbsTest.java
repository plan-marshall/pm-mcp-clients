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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The acts on a plan and an epic as one shell command ({@code doc/design/terminal-client/19-actions.adoc},
 * UC-CTL-1, UC-CTL-2, UC-CTL-4): each reads its subject before it asks, an act that ends something
 * names what ends and asks before it is sent, and the answer says what the act changed.
 */
@EnableGeneratorController
@DisplayName("The acts on a plan and an epic as shell commands")
class ActVerbsTest {

    private static final String POST = "POST";
    private static final String KEEP_PR = "--keep-pr";
    private static final String CLOSE_PR = "--close-pr";
    private static final String REASON = "--reason";
    private static final String CANCEL = "cancel";
    private static final String NO_INPUT = "--no-input";

    private final String plan = "plan-" + Generators.letterStrings(4, 9).next().toLowerCase();
    private final String epic = "epic-" + Generators.letterStrings(4, 9).next().toLowerCase();
    private final String reason = Generators.letterStrings(8, 24).next();
    private final int pullNumber = Generators.integers(100, 999).next();
    private final String title = "t-" + Generators.letterStrings(4, 8).next();
    private final String project = "pr-" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);

    private RuntimeFixture fixture;
    private VirtualScreenTerminal virtual;
    private StringWriter out;
    private StringWriter err;
    private FakeRuntimeServer server;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        virtual = VirtualScreenTerminal.create(160, 50);
        out = new StringWriter();
        virtual.alsoWriteTo(out);
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        try {
            virtual.close();
        } finally {
            fixture.close();
        }
    }

    private int execute(String... args) {
        return executeIn("en_US.UTF-8", args);
    }

    private int executeIn(String language, String... args) {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", language);
        var context = new OperatorContext(env, fixture.base().getParent(), true, ClientEnvironment.capture(env),
                            virtual::terminal, null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private List<String> posted() {
        return server.requests().stream()
                            .filter(request -> !"GET".equals(request.method()))
                            .map(request -> request.target() + " " + request.bodyText())
                            .toList();
    }

    private String shown() {
        return TestText.plain(out.toString());
    }

    /** What was shown with every line break and indent of a wrapped sentence as one space. */
    private String unwrapped() {
        return shown().replaceAll("\\s+", " ");
    }

    private static String offer(String... actions) {
        return String.join(",", List.of(actions).stream()
                            .map(action -> "{\"action\":\"" + action + "\",\"available\":true}").toList());
    }

    private String planActions(String state, String hold, String... actions) {
        return """
                            {"subject_id":"%s","subject_kind":"plan","state":"%s","epic_id":"%s"%s,"actions":[%s]}
                            """.formatted(plan, state, epic,
                            hold.isEmpty() ? "" : ",\"hold_kind\":\"" + hold + "\"", offer(actions));
    }

    private String process(boolean pullRequest) {
        return """
                            {"plan_id":"%s","title":"%s","project":{"project_id":"%s","display_name":"%s"},
                             "current_phase":"execute","phase_state":"running","needs_operator":false,
                             "instance_version":3,"nodes":[],"current_position_path":[],"duration_seconds":60%s}
                            """.formatted(plan, title, project, project, pullRequest ? ",\"pull_request_number\":" + pullNumber : "");
    }

    /** A plan the runtime knows, with the acts of its state and its holds. */
    private void servePlan(String actions, boolean pullRequest, String holds) throws IOException {
        var base = "/api/v1/plans/" + plan;
        server = fixture.start((request, response) -> {
            if ((base + "/actions").equals(request.target())) {
                response.json(200, actions);
            } else if ((base + "/process").equals(request.target())) {
                response.json(200, process(pullRequest));
            } else if ((base + "/holds").equals(request.target())) {
                response.json(200, holds);
            } else if (request.target().endsWith("/resolve") && POST.equals(request.method())) {
                response.json(200, "{\"hold_id\":\"H-1\",\"released\":true,\"subject\":\"" + plan + "\"}");
            } else if (request.target().startsWith(base + "/") && POST.equals(request.method())) {
                response.json(200, actions);
            } else {
                response.json(404, "{\"error\":\"scope_not_found\"}");
            }
        });
    }

    private void serveNothing() throws IOException {
        server = fixture.start((request, response) -> {
            if (POST.equals(request.method())) {
                response.json(200, planActions("running", "", CANCEL));
            } else {
                response.json(404, "{\"error\":\"scope_not_found\"}");
            }
        });
    }

    private String row(String id, String status, String waits) {
        return """
                            {"plan_id":"%s","title":"%s","status":"%s"%s}
                            """.formatted(id, id, status, waits);
    }

    private String epicBody(boolean auto, int running, String... rows) {
        return """
                            {"epic_id":"%s","project_id":"%s","display_name":"%s","state":"running","auto_start":%s,
                             "overlap_max_files":0,"scope":3,"running":%d,
                             "workstreams":[{"id":"WS-1","name":"W","open":true,"rows":[%s]}],
                             "sources":[],"landings":0,"findings":{"new":0,"open":0,"kept":0},
                             "watches":{"new":0,"open":0,"kept":0},"events":[]}
                            """.formatted(epic, project, project, auto, running, String.join(",", rows));
    }

    /** An epic whose resource reads differently once an act was posted. */
    private void serveEpic(String before, String after, String archiveCheck) throws IOException {
        var base = "/api/v1/epics/" + epic;
        var resource = new AtomicReference<>(before);
        var actions = """
                            {"subject_id":"%s","subject_kind":"epic","state":"running","actions":[%s]}
                            """.formatted(epic, offer("next", "auto", "common_files", "decompose", "archive", CANCEL, "chat"));
        server = fixture.start((request, response) -> {
            if (!"GET".equals(request.method())) {
                resource.set(after);
                response.json(200, actions);
            } else if (base.equals(request.target())) {
                response.json(200, resource.get());
            } else if ((base + "/actions").equals(request.target())) {
                response.json(200, actions);
            } else if ((base + "/archive-check").equals(request.target())) {
                response.json(200, archiveCheck);
            } else {
                response.json(404, "{\"error\":\"scope_not_found\"}");
            }
        });
    }

    @Nested
    @DisplayName("plan cancel and plan abandon")
    class EndingAPlan {

        @Test
        @DisplayName("name the plan, what ends and what becomes of its branch, and send only on yes")
        void namesWhatEnds() throws Exception {
            servePlan(planActions("running", "", "pause", CANCEL), true, "[]");
            virtual.type("y\n");

            int code = execute("plan", CANCEL, plan, REASON, reason, KEEP_PR);

            var text = shown();
            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(unwrapped().contains("End " + plan + "? It is archived as cancelled; its branch and #"
                                                    + pullNumber + " stay."), text),
                                () -> assertTrue(text.contains("What ends"), text),
                                () -> assertTrue(text.contains("✓ " + plan + " cancelled and archived"), text),
                                () -> assertTrue(text.contains("✓ " + epic + " told"), text),
                                () -> assertEquals(1, posted().size(), posted().toString()),
                                () -> assertTrue(posted().getFirst().contains(reason), posted().toString()),
                                () -> assertTrue(posted().getFirst().contains("\"close_pr\":false"), posted().toString())
            );
        }

        @ParameterizedTest(name = "answer {0}")
        @ValueSource(strings = {"n", "q"})
        @DisplayName("send nothing when the consent is not given, although every option was")
        void optionNeverAnswersTheConsent(String answer) throws Exception {
            servePlan(planActions("running", "", CANCEL), true, "[]");
            virtual.type(answer + "\n");

            int code = execute("plan", CANCEL, plan, REASON, reason, KEEP_PR);

            assertAll(
                                () -> assertEquals("q".equals(answer) ? 3 : 0, code, err.toString()),
                                () -> assertEquals(List.of(), posted()),
                                () -> assertFalse(shown().contains("cancelled and archived"), shown())
            );
        }

        @Test
        @DisplayName("ask what happens to an open pull request when no option says it")
        void asksForThePullRequest() throws Exception {
            servePlan(planActions("running", "", CANCEL), true, "[]");
            virtual.type("1\ny\n");

            int code = execute("plan", CANCEL, plan, REASON, reason);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("#" + pullNumber + " is open"), shown()),
                                () -> assertTrue(posted().getFirst().contains("\"close_pr\":true"), posted().toString()),
                                () -> assertTrue(shown().contains("✓ #" + pullNumber + " closed"), shown())
            );
        }

        @Test
        @DisplayName("ask nothing about a pull request the plan does not have")
        void noPullRequestNoQuestion() throws Exception {
            servePlan(planActions("running", "", CANCEL), false, "[]");
            virtual.type("y\n");

            int code = execute("plan", CANCEL, plan, REASON, reason);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("its branch stays."), shown()),
                                () -> assertFalse(shown().contains("Pull request"), shown()),
                                () -> assertEquals(1, posted().size(), posted().toString())
            );
        }

        @Test
        @DisplayName("stop with 3 under --no-input and name both options for an open pull request")
        void noInputNamesBothOptions() throws Exception {
            servePlan(planActions("running", "", CANCEL), true, "[]");

            int code = execute("plan", CANCEL, plan, REASON, reason, NO_INPUT);

            assertAll(
                                () -> assertEquals(3, code, shown()),
                                () -> assertTrue(unwrapped().contains("Needs a choice: --close-pr|--keep-pr"), shown()),
                                () -> assertEquals(List.of(), posted())
            );
        }

        @Test
        @DisplayName("keep the pull request of an abandoned plan with --keep-pr, and say abandoned")
        void abandonKeepsThePullRequest() throws Exception {
            servePlan(planActions("paused", "", "abandon"), true, "[]");

            int code = execute("plan", "abandon", plan, REASON, reason, KEEP_PR, NO_INPUT);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(posted().getFirst().contains("/actions/abandon "), posted().toString()),
                                () -> assertTrue(posted().getFirst().contains("\"close_pr\":false"), posted().toString()),
                                () -> assertTrue(shown().contains("\u2713 " + plan + " abandoned and archived"), shown())
            );
        }

        @Test
        @DisplayName("say aborted for a plan an integrity hold stops")
        void integrityHoldIsAnAbort() throws Exception {
            servePlan(planActions("held", "integrity_hold", CANCEL), false, "[]");

            int code = execute("plan", CANCEL, plan, REASON, reason, NO_INPUT);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("\u2713 " + plan + " aborted and archived"), shown()),
                                () -> assertFalse(shown().contains("cancelled"), shown())
            );
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"--close-pr, 'its branch stays, and a pull request it has open is closed with the reason.', true",
                            "--keep-pr, 'its branch and a pull request it has open stay.', false"})
        @DisplayName("say what becomes of a pull request that could not be read")
        void unreadPullRequestIsNamed(String option, String afterwards, boolean closed) throws Exception {
            var actions = planActions("running", "", CANCEL);
            server = fixture.start((request, response) -> response.json(
                                request.target().endsWith("/process") ? 500 : 200, actions));
            virtual.type("y\n");

            int code = execute("plan", CANCEL, plan, REASON, reason, option);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().replaceAll("\\s+", " ").contains(afterwards), shown()),
                                () -> assertEquals(closed, shown().contains("a pull request it had open is closed too"), shown()),
                                () -> assertTrue(posted().getFirst().contains("\"close_pr\":" + closed), posted().toString())
            );
        }

        @Test
        @DisplayName("explain the consent with the plan's name, whatever state it is in")
        void consentExplained() throws Exception {
            servePlan(planActions("paused", "", "abandon"), false, "[]");
            virtual.type("?\nn\n");

            int code = execute("plan", "abandon", plan, REASON, reason);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(unwrapped().contains("Yes ends " + plan + " as said above and cannot be taken back; no sends nothing."),
                                                    shown()),
                                () -> assertEquals(List.of(), posted())
            );
        }

        @Test
        @DisplayName("are the only words for an end: abort is no verb")
        void abortIsNoVerb() {
            assertEquals(2, execute("abort", "plan", plan));
        }

        @Test
        @DisplayName("run through under --no-input when every choice is given")
        void noInputWithEveryChoice() throws Exception {
            servePlan(planActions("running", "", CANCEL), true, "[]");

            int code = execute("plan", CANCEL, plan, REASON, reason, CLOSE_PR, NO_INPUT);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(1, posted().size(), posted().toString()),
                                () -> assertTrue(posted().getFirst().contains("\"close_pr\":true"), posted().toString())
            );
        }

        @Test
        @DisplayName("explain the reason on ? and ask again, and take an empty one for none")
        void reasonPromptExplains() throws Exception {
            servePlan(planActions("running", "", CANCEL), false, "[]");
            virtual.type("?\n\n" + reason + "\ny\n");

            int code = execute("plan", CANCEL, plan);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("The reason goes to the plan's archive"), shown()),
                                () -> assertTrue(shown().contains("A reason is required."), shown()),
                                () -> assertTrue(posted().getFirst().contains("\"reason\":\"" + reason + "\""),
                                                    posted().toString())
            );
        }

        @ParameterizedTest(name = "[{0}]")
        @ValueSource(strings = {"fix C:\\temp\\%s", "fix C:\\temp\\E%s", "%s\\E", "%s !!", "%s !$"})
        @DisplayName("send a reason with a backslash, also one before E, or an exclamation mark as it was typed")
        void reasonArrivesAsTyped(String pattern) throws Exception {
            var typed = pattern.formatted(reason);
            servePlan(planActions("running", "", CANCEL), false, "[]");
            // The ? is explained and asked again: it is the line before, which !! and !$ would refer to.
            virtual.type("?\n" + typed + "\ny\n");

            int code = execute("plan", CANCEL, plan);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(1, posted().size(), posted().toString()),
                                () -> assertEquals(typed, JsonTree.parse(server.requests().stream()
                                                                        .filter(request -> POST.equals(request.method())).findFirst().orElseThrow()
                                                                        .bodyText()) instanceof Map<?, ?> body ? body.get("reason") : null,
                                                    posted().toString())
            );
        }

        @Test
        @DisplayName("refuse a plan that does not exist before anything is asked")
        void unknownPlanRefusedFirst() throws Exception {
            serveNothing();

            int code = execute("plan", CANCEL, plan);

            assertAll(
                                () -> assertEquals(1, code, shown()),
                                () -> assertFalse(shown().contains("Reason"), shown()),
                                () -> assertEquals(List.of(), posted())
            );
        }

        @Test
        @DisplayName("name the state and its acts when the runtime refuses an act the read still offered (CR2-117)")
        void actRefusedAfterTheReadNamesTheState() throws Exception {
            var reads = new AtomicInteger();
            server = fixture.start((request, response) -> {
                if (POST.equals(request.method())) {
                    response.json(409, "{\"error\":\"act_not_available\"}");
                } else if (request.target().endsWith("/actions")) {
                    response.json(200, reads.getAndIncrement() == 0 ? planActions("paused", "", "start", "abandon")
                                        : planActions("running", "", "pause", CANCEL, "chat"));
                } else {
                    response.json(404, "{\"error\":\"scope_not_found\"}");
                }
            });

            int code = execute("plan", "start", plan);

            assertAll(
                                () -> assertEquals(1, code, shown()),
                                () -> assertTrue(TestText.plain(err.toString()).contains(
                                                    plan + " is running: pause, cancel, chat"), err.toString()),
                                () -> assertFalse(err.toString().contains("This act is not possible now"), err.toString()),
                                () -> assertFalse(err.toString().contains("Reload the view"), err.toString())
            );
        }

        @Test
        @DisplayName("name the plan that is gone when the read after a refused act finds none")
        void planGoneAfterTheRefusedActIsNamed() throws Exception {
            var reads = new AtomicInteger();
            server = fixture.start((request, response) -> {
                if (POST.equals(request.method())) {
                    response.json(409, "{\"error\":\"act_not_available\"}");
                } else if (request.target().endsWith("/actions") && reads.getAndIncrement() == 0) {
                    response.json(200, planActions("paused", "", "start", "abandon"));
                } else {
                    response.json(404, "{\"error\":\"scope_not_found\"}");
                }
            });

            int code = execute("plan", "start", plan);

            assertAll(
                                () -> assertEquals(1, code, shown()),
                                () -> assertTrue(TestText.plain(err.toString()).contains("No plan called " + plan),
                                                    err.toString()),
                                () -> assertTrue(TestText.unwrapped(TestText.plain(err.toString())).contains(
                                                    "list the plans with pm-operator plans or pm-operator needs."), err.toString()),
                                () -> assertFalse(err.toString().contains("This entry does not exist"), err.toString())
            );
        }

        @Test
        @DisplayName("read the acts once more and no further when that read is refused as the act was")
        void refusedReadAfterTheRefusedActIsNotReadAgain() throws Exception {
            var reads = new AtomicInteger();
            server = fixture.start((request, response) -> {
                if (POST.equals(request.method()) || reads.getAndIncrement() > 0) {
                    response.json(409, "{\"error\":\"act_not_available\"}");
                } else {
                    response.json(200, planActions("paused", "", "start", "abandon"));
                }
            });

            int code = execute("plan", "start", plan);

            assertAll(
                                () -> assertEquals(1, code, shown()),
                                () -> assertEquals(2, reads.get()),
                                () -> assertTrue(err.toString().contains("This act is not possible now"), err.toString())
            );
        }

        @Test
        @DisplayName("pass a refusal of an act inside the chat as it is: the plan's acts are not read again and not listed")
        void refusalInsideTheChatIsNotAnsweredWithThePlansActs() throws Exception {
            var reads = new AtomicInteger();
            var chat = """
                                {"id":"C-1","subject":{"kind":"plan","id":"%s"},"role":{"name":"replan","model":"sonnet"},
                                 "scope":"plan","state":"chat.read-back","context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},
                                 "turns":[],
                                 "proposal":{"turn_id":"T-3","reply_turn_id":"T-2","kind":"revision","summary":"%s",
                                  "applies":{"key":"chat.applies.after_task","args":{"task_id":"TASK-4"}},
                                  "before":"old","after":"new","state":"refused",
                                  "finding":{"key":"chat.finding.check_failed","args":{"reason":"%s"}}}}
                                """.formatted(plan, title, reason);
            server = fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/actions")) {
                    reads.incrementAndGet();
                    response.json(200, planActions("running", "", "chat", CANCEL));
                } else if (path.endsWith("/chat")) {
                    response.json(200, chat);
                } else if (path.endsWith("/proposal/reject")) {
                    response.json(409, "{\"error\":\"act_not_available\"}");
                } else {
                    response.send(404, null, "");
                }
            });
            virtual.typeOnceShown(out::toString, "r) reject   q) leave   ?", "r\n");

            int code = execute("plan", "chat", plan);

            assertAll(
                                () -> assertEquals(1, code, shown() + err),
                                () -> assertEquals(1, reads.get(), "the acts of the plan are read once, before the chat"),
                                () -> assertTrue(err.toString().contains("This act is not possible now"), err.toString()),
                                () -> assertFalse((shown() + TestText.plain(err.toString())).contains(plan + " is running"),
                                                    shown() + err)
            );
        }

        @Test
        @DisplayName("name the plan that does not exist and the commands that list the plans (CR2-117)")
        void unknownPlanIsNamed() throws Exception {
            serveNothing();

            int code = execute("plan", "start", plan);

            assertAll(
                                () -> assertEquals(1, code, shown()),
                                () -> assertTrue(TestText.plain(err.toString()).contains("No plan called " + plan),
                                                    err.toString()),
                                () -> assertTrue(TestText.unwrapped(TestText.plain(err.toString())).contains(
                                                    "list the plans with pm-operator plans or pm-operator needs."), err.toString()),
                                () -> assertFalse(err.toString().contains("This entry does not exist"), err.toString()),
                                () -> assertEquals(List.of(), posted())
            );
        }

        @Test
        @DisplayName("refuse an act the state does not allow with the state and the acts it allows")
        void actNotAllowedRefusedFirst() throws Exception {
            servePlan(planActions("running", "", "pause", CANCEL, "chat"), false, "[]");

            int code = execute("plan", "abandon", plan);

            assertAll(
                                () -> assertEquals(1, code, shown()),
                                () -> assertTrue(err.toString().contains(plan + " is running: pause, cancel, chat"), err.toString()),
                                () -> assertFalse(shown().contains("Reason"), shown()),
                                () -> assertEquals(List.of(), posted())
            );
        }

        @ParameterizedTest(name = "{0} without an id")
        @ValueSource(strings = {"plan cancel", "plan abandon", "epic cancel"})
        @DisplayName("are a usage error without an id, and nothing is asked or sent")
        void withoutAnId(String verb) throws Exception {
            serveNothing();
            virtual.type(reason + "\ny\n");

            int code = execute(verb.split(" "));

            assertAll(
                                () -> assertEquals(2, code, shown()),
                                () -> assertEquals(List.of(), posted())
            );
        }
    }

    @Nested
    @DisplayName("plan pause and plan chat")
    class OtherPlanActs {

        @ParameterizedTest(name = "plan {0} on an unknown plan")
        @ValueSource(strings = {"pause", "chat", "start"})
        @DisplayName("refuse an unknown plan before the first question")
        void unknownPlan(String verb) throws Exception {
            serveNothing();

            int code = execute("plan", verb, plan);

            assertAll(
                                () -> assertEquals(1, code, shown()),
                                () -> assertFalse(shown().contains("Where does"), shown()),
                                () -> assertFalse(shown().contains("Ask replan"), shown()),
                                () -> assertEquals(List.of(), posted())
            );
        }

        @ParameterizedTest(name = "plan pause {0}")
        @ValueSource(strings = {"--now --after-task", "--after-phase --now", "--after-task --after-phase"})
        @DisplayName("refuse two points at once as a usage error, and send nothing")
        void twoPoints(String options) throws Exception {
            servePlan(planActions("running", "", "pause"), false, "[]");
            var arguments = new ArrayList<>(List.of("plan", "pause", plan));
            arguments.addAll(List.of(options.split(" ")));

            int code = execute(arguments.toArray(String[]::new));

            assertAll(
                                () -> assertEquals(2, code, shown()),
                                () -> assertTrue(err.toString().contains("--"), err.toString()),
                                () -> assertEquals(List.of(), posted())
            );
        }

        @Test
        @DisplayName("name the options of the point under --no-input")
        void pauseNamesItsOptions() throws Exception {
            servePlan(planActions("running", "", "pause"), false, "[]");

            int code = execute("plan", "pause", plan, NO_INPUT);

            assertAll(
                                () -> assertEquals(3, code, shown()),
                                () -> assertTrue(unwrapped().contains("Needs a choice: --now|--after-task|--after-phase"), shown()),
                                () -> assertEquals(List.of(), posted())
            );
        }
    }

    @Nested
    @DisplayName("plan resolve")
    class Resolving {

        private final String hold = "H-" + Generators.integers(1000, 9999).next();

        private String holds() {
            return """
                                [{"hold_id":"%s","subject_id":"%s","subject_kind":"plan","kind":"integrity_hold",
                                  "cause":"%s","attempts":0,
                                  "file_path":"references.json","recorded_size":4812,"recorded_digest":"3f9a",
                                  "current_size":5034,"current_digest":"b70d","acts":["retry","accept","abort"]}]
                                """.formatted(hold, plan, "c-" + Generators.letterStrings(4, 8).next());
        }

        private void serveHeld() throws IOException {
            servePlan(planActions("held", "integrity_hold", CANCEL), false, holds());
        }

        @Test
        @DisplayName("--act abort asks as the end of a plan does and says that the plan was aborted")
        void abortSaysAborted() throws Exception {
            serveHeld();
            virtual.type("y\n");

            int code = execute("plan", "resolve", plan, hold, "--act", "abort", REASON, reason);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("Abort " + plan + "?"), shown()),
                                () -> assertTrue(shown().contains("✓ " + plan + " aborted and archived"), shown()),
                                () -> assertFalse(shown().contains("goes on"), shown()),
                                () -> assertEquals(1, posted().size(), posted().toString())
            );
        }

        @ParameterizedTest(name = "--act {0}")
        @ValueSource(strings = {"accept", "abort"})
        @DisplayName("an act that cannot be undone is not sent without a yes")
        void irreversibleActsAsk(String act) throws Exception {
            serveHeld();
            virtual.type("n\n");

            int code = execute("plan", "resolve", plan, hold, "--act", act, REASON, reason);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(List.of(), posted()));
        }

        @Test
        @DisplayName("--act accept names what follows and says that the plan goes on with the change")
        void acceptNamesWhatFollows() throws Exception {
            serveHeld();
            virtual.type("y\n");

            int code = execute("plan", "resolve", plan, hold, "--act", "accept");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("Accept references.json as it is?"), shown()),
                                () -> assertTrue(shown().contains("this cannot be undone"), shown()),
                                () -> assertTrue(shown().contains("✓ " + plan + " goes on with the change"), shown())
            );
        }

        @Test
        @DisplayName("takes the plan's one hold and asks for the act when neither is named")
        void asksWhatIsMissing() throws Exception {
            serveHeld();
            virtual.type("r\n");

            int code = execute("plan", "resolve", plan);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("references.json"), shown()),
                                () -> assertEquals(1, posted().size(), posted().toString()),
                                () -> assertTrue(posted().getFirst().contains("/holds/" + hold + "/resolve"), posted().toString())
            );
        }

        @Test
        @DisplayName("names the option of the act under --no-input")
        void noInputNamesTheAct() throws Exception {
            serveHeld();

            int code = execute("plan", "resolve", plan, hold, NO_INPUT);

            assertAll(
                                () -> assertEquals(3, code, shown()),
                                () -> assertTrue(unwrapped().contains("Needs a choice: --act retry|accept|abort"), shown()),
                                () -> assertEquals(List.of(), posted())
            );
        }

        @Test
        @DisplayName("refuses a hold the plan does not have, and an act the hold does not offer")
        void refusesWhatIsNotThere() throws Exception {
            serveHeld();

            int unknownHold = execute("plan", "resolve", plan, hold + "9", "--act", "retry");
            int unknownAct = execute("plan", "resolve", plan, hold, "--act", "recycle");

            assertAll(
                                () -> assertEquals(1, unknownHold, shown()),
                                () -> assertEquals(1, unknownAct, shown()),
                                () -> assertTrue(err.toString().contains("retry, accept, abort"), err.toString()),
                                () -> assertEquals(List.of(), posted())
            );
        }
    }

    @Nested
    @DisplayName("epic cancel")
    class EndingAnEpic {

        private final String running = "run-" + Generators.letterStrings(4, 8).next();
        private final String paused = "rest-" + Generators.letterStrings(4, 8).next();
        private final String shipped = "done-" + Generators.letterStrings(4, 8).next();

        private void serve() throws IOException {
            var body = epicBody(false, 1, row(running, "running", ""), row(paused, "paused", ""),
                                row(shipped, "shipped", ""));
            serveEpic(body, body, "{}");
        }

        @Test
        @DisplayName("names the epic's plans, asks what becomes of them and the reason, and sends on yes")
        void asksFirst() throws Exception {
            serve();
            virtual.type("2\n" + reason + "\ny\n");

            int code = execute("epic", CANCEL, epic);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("End " + epic + "?"), shown()),
                                () -> assertTrue(shown().contains(running), shown()),
                                () -> assertTrue(shown().contains(paused), shown()),
                                () -> assertFalse(shown().contains(shipped), shown()),
                                () -> assertEquals(1, posted().size(), posted().toString()),
                                () -> assertTrue(posted().getFirst().contains("\"with_plans\":false"), posted().toString()),
                                () -> assertTrue(posted().getFirst().contains(reason), posted().toString())
            );
        }

        @Test
        @DisplayName("sends nothing on n, although both options were given")
        void optionsDoNotConsent() throws Exception {
            serve();
            virtual.type("n\n");

            int code = execute("epic", CANCEL, epic, REASON, reason, "--with-plans");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(List.of(), posted()));
        }

        @Test
        @DisplayName("says which plans were cancelled with it")
        void saysWhatBecameOfThePlans() throws Exception {
            var earlier = row("before-" + shipped, "cancelled", "");
            serveEpic(epicBody(false, 1, row(running, "running", ""), row(paused, "paused", ""), row(shipped, "shipped", ""), earlier),
                                epicBody(false, 0, row(running, "cancelled", ""), row(paused, "cancelled", ""),
                                                    row(shipped, "shipped", ""), earlier), "{}");
            virtual.type("y\n");

            int code = execute("epic", CANCEL, epic, REASON, reason, "--with-plans");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(posted().getFirst().contains("\"with_plans\":true"), posted().toString()),
                                () -> assertTrue(shown().contains("✓ " + epic + " cancelled and archived"), shown()),
                                () -> assertTrue(shown().contains("cancelled with it: " + running + ", " + paused), shown()),
                                () -> assertFalse(shown().contains("before-" + shipped), shown())
            );
        }

        @Test
        @DisplayName("says of each plan what the runtime reports after the act: one that shipped meanwhile was not cancelled")
        void saysWhatTheRuntimeReports() throws Exception {
            serveEpic(epicBody(false, 2, row(running, "running", ""), row(paused, "paused", "")),
                                epicBody(false, 1, row(running, "shipped", ""), row(paused, "running", "")), "{}");
            virtual.type("y\n");

            int code = execute("epic", CANCEL, epic, REASON, reason, "--with-plans");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertFalse(shown().contains("cancelled with it: "), shown()),
                                () -> assertTrue(shown().contains("still ending: " + paused), shown())
            );
        }

        @Test
        @DisplayName("sends --with-plans although no plan was listed: one may be staged meanwhile")
        void optionCountsWithoutPlans() throws Exception {
            serveEpic(epicBody(false, 0), epicBody(false, 0), "{}");
            virtual.type("y\n");

            int code = execute("epic", CANCEL, epic, REASON, reason, "--with-plans");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(posted().getFirst().contains("\"with_plans\":true"), posted().toString())
            );
        }

        @Test
        @DisplayName("names the options under --no-input, first for the plans, then the reason")
        void noInputNamesTheOptions() throws Exception {
            serve();

            int plans = execute("epic", CANCEL, epic, REASON, reason, NO_INPUT);
            int noReason = execute("epic", CANCEL, epic, "--with-plans", NO_INPUT);

            assertAll(
                                () -> assertEquals(3, plans, shown()),
                                () -> assertEquals(3, noReason, shown()),
                                () -> assertTrue(unwrapped().contains("Needs a choice: --with-plans|--without-plans"), shown()),
                                () -> assertTrue(shown().contains("--reason"), shown()),
                                () -> assertEquals(List.of(), posted())
            );
        }
    }

    @Nested
    @DisplayName("epic archive")
    class Archiving {

        private String check(boolean passed) {
            return """
                                {"epic_id":"%s","lines":[{"label":"control.archive.no_plan_active","passed":true},
                                  {"label":"control.archive.open_findings","passed":%s}],
                                 "carried_findings":3,"carried_watches":5,"completion_review_first":false,
                                 "passed":%s}
                                """.formatted(epic, passed, passed);
        }

        @Test
        @DisplayName("prints the check, asks, and archives on yes")
        void asksAfterTheCheck() throws Exception {
            serveEpic(epicBody(false, 0), epicBody(false, 0), check(true));
            virtual.type("y\n");

            int code = execute("epic", "archive", epic);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("no plan running, pausing, or paused"), shown()),
                                () -> assertTrue(shown().contains("n) not yet"), shown()),
                                () -> assertTrue(shown().contains("✓ " + epic + " archived"), shown()),
                                () -> assertEquals(1, posted().size(), posted().toString())
            );
        }

        @Test
        @DisplayName("sends nothing on not yet")
        void notYet() throws Exception {
            serveEpic(epicBody(false, 0), epicBody(false, 0), check(true));
            virtual.type("n\n");

            int code = execute("epic", "archive", epic);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(List.of(), posted()));
        }

        @ParameterizedTest(name = "answer {0}")
        @CsvSource({"y, 1", "n, 0", "q, 0"})
        @DisplayName("asks for the archive that starts the completion review first, and says that it runs")
        void reviewFirst(String answer, int sent) throws Exception {
            serveEpic(epicBody(false, 0), epicBody(false, 0),
                                check(false).replace("\"completion_review_first\":false", "\"completion_review_first\":true"));
            virtual.type(answer + "\n");

            int code = execute("epic", "archive", epic);

            assertAll(
                                () -> assertEquals("q".equals(answer) ? 3 : 0, code, err.toString()),
                                () -> assertTrue(shown().contains("the completion review runs first"), shown()),
                                () -> assertEquals(sent, posted().size(), posted().toString()),
                                () -> assertTrue(posted().stream().allMatch(act -> act.contains("/actions/archive ")), posted().toString()),
                                () -> assertEquals(sent == 1, unwrapped().contains("The completion review of " + epic + " runs first. The epic is archived only if"), shown())
            );
        }

        @Test
        @DisplayName("is refused while the ledger lands, with the way on")
        void whileLanding() throws Exception {
            server = fixture.start((request, response) -> response.json(200, """
                                {"subject_id":"%s","subject_kind":"epic","state":"landing","actions":[
                                  {"action":"archive","available":false,"reason":"landing"}]}
                                """.formatted(epic)));

            int code = execute("epic", "archive", epic);

            assertAll(
                                () -> assertEquals(1, code, shown()),
                                () -> assertTrue(err.toString().contains(epic + " is landing: archive waits until the ledger has landed"),
                                                    err.toString()),
                                () -> assertEquals(List.of(), posted())
            );
        }

        @Test
        @DisplayName("counts what it carries into the archive in the singular too")
        void carriesOne() throws Exception {
            serveEpic(epicBody(false, 0), epicBody(false, 0), check(true).replace("\"carried_findings\":3,\"carried_watches\":5",
                                "\"carried_findings\":1,\"carried_watches\":1"));
            virtual.type("n\n");

            execute("epic", "archive", epic);

            assertTrue(shown().contains("1 kept finding \u00b7 1 watch\n"), shown());
        }

        @Test
        @DisplayName("sends nothing when the check does not pass, and says so")
        void checkFails() throws Exception {
            serveEpic(epicBody(false, 0), epicBody(false, 0), check(false));

            int code = execute("epic", "archive", epic);

            assertAll(
                                () -> assertEquals(1, code, shown()),
                                () -> assertTrue(err.toString().contains("cannot be archived yet"), err.toString()),
                                () -> assertEquals(List.of(), posted())
            );
        }
    }

    @Nested
    @DisplayName("epic auto")
    class Automatic {

        private final String next = "next-" + Generators.letterStrings(4, 8).next();
        private final String other = "wait-" + Generators.letterStrings(4, 8).next();

        private void serve(boolean auto) throws IOException {
            serveEpic(epicBody(auto, 1, row(next, "staged", ""), row(other, "staged", waits())),
                                epicBody(!auto, 2, row(next, "running", ""), row(other, "staged", waits())), "{}");
        }

        private String waits() {
            return ",\"wait_reason\":\"overlap\",\"wait_plan_id\":\"" + next + "\"";
        }

        @Test
        @DisplayName("on says what started and how many run of how many may")
        void onSaysWhatStarted() throws Exception {
            serve(false);

            int code = execute("epic", "auto", epic, "on");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("✓ " + epic + " starts its plans by itself; " + next
                                                    + " started (2 of 3 at once)"), out.toString()),
                                () -> assertEquals(1, posted().size(), posted().toString()),
                                () -> assertTrue(posted().getFirst().endsWith("/actions/auto {\"enabled\":true}"), posted().toString())
            );
        }

        @Test
        @DisplayName("on with nothing launchable says why")
        void onSaysWhyNothingStarts() throws Exception {
            var body = epicBody(false, 1, row(other, "staged", waits()));
            serveEpic(body, body, "{}");

            int code = execute("epic", "auto", epic, "on");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("Nothing can start now: " + other
                                                    + " waits: overlap with " + next), out.toString())
            );
        }

        @Test
        @DisplayName("the value the epic has already is said and not sent")
        void alreadyOn() throws Exception {
            serve(true);

            int code = execute("epic", "auto", epic, "on");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains(epic + " already starts its plans by itself"), out.toString()),
                                () -> assertEquals(List.of(), posted())
            );
        }

        @Test
        @DisplayName("off says that what runs goes on")
        void off() throws Exception {
            serve(true);

            int code = execute("epic", "auto", epic, "off");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("✓ " + epic
                                                    + " starts no plan by itself any more; what runs goes on."), out.toString())
            );
        }

        @Test
        @DisplayName("--common-files says the new value and what it let start")
        void commonFiles() throws Exception {
            serve(true);

            int code = execute("epic", "auto", epic, "--common-files", "2");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("✓ " + epic + " allows 2 common files; " + next + " started"),
                                                    out.toString()),
                                () -> assertTrue(posted().getFirst().endsWith("/actions/common_files {\"count\":2}"), posted().toString())
            );
        }

        @Test
        @DisplayName("--at-once writes how many plans run at once")
        void atOnce() throws Exception {
            serve(true);

            int code = execute("epic", "auto", epic, "--at-once", "4");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(posted().getFirst().endsWith("/settings {\"parallelization_scope\":4}"),
                                                    posted().toString()),
                                () -> assertTrue(shown().contains("✓ " + epic + " runs up to 4 plans at once"), out.toString())
            );
        }

        @ParameterizedTest(name = "epic auto <id> {0}")
        @ValueSource(strings = {"", "true", "ON!", "--common-files -1", "--at-once 0"})
        @DisplayName("a value it does not take is a usage error and nothing is sent")
        void usage(String argument) throws Exception {
            serve(false);
            var arguments = new ArrayList<>(List.of("epic", "auto", epic));
            if (!argument.isEmpty()) {
                arguments.addAll(List.of(argument.split(" ")));
            }

            int code = execute(arguments.toArray(String[]::new));

            assertAll(
                                () -> assertEquals(2, code, shown()),
                                () -> assertFalse(err.toString().isBlank(), "nothing said why"),
                                () -> assertEquals(List.of(), posted())
            );
        }
    }

    @Nested
    @DisplayName("epic next")
    class Next {

        private final String next = "next-" + Generators.letterStrings(4, 8).next();

        private static final String WAITS_FOR_SCOPE = ",\"wait_reason\":\"scope\"";

        @Test
        @DisplayName("over a full scope asks, starts the one plan, and the scope stays")
        void overTheScope() throws Exception {
            serveEpic(epicBody(false, 3, row(next, "staged", WAITS_FOR_SCOPE)),
                                epicBody(false, 4, row(next, "running", "")), "{}");
            virtual.type("s\n");

            int code = execute("epic", "next", epic);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains("s) Start it anyway (4 of 3 at once)"), shown()),
                                () -> assertTrue(posted().getFirst().endsWith("/actions/next {\"over_scope\":true}"), posted().toString()),
                                () -> assertTrue(shown().contains("✓ " + next + " started (4 of 3 at once)"), shown())
            );
        }

        @Test
        @DisplayName("reports what the runtime started, not what the client expected")
        void saysWhatTheRuntimeDid() throws Exception {
            var body = epicBody(false, 2, row(next, "staged", ""));
            serveEpic(body, epicBody(false, 3, row(next, "staged", WAITS_FOR_SCOPE)), "{}");

            int code = execute("epic", "next", epic);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertFalse(shown().contains(next + " started"), shown()),
                                () -> assertTrue(unwrapped().contains("No plan can start: " + next + " waits for the scope"), shown())
            );
        }

        @Test
        @DisplayName("says that the plan it asked for has not started yet, not that none can")
        void notStartedYet() throws Exception {
            var body = epicBody(false, 1, row(next, "staged", ""));
            serveEpic(body, body, "{}");

            int code = execute("epic", "next", epic);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(unwrapped().contains("Asked to start " + next + "; it has not started yet."), shown()),
                                () -> assertFalse(shown().contains("No plan"), shown())
            );
        }

        @Test
        @DisplayName("over a full scope names what the plan still waits for, not that it has not started yet")
        void overTheScopeStillWaits() throws Exception {
            serveEpic(epicBody(false, 3, row(next, "staged", WAITS_FOR_SCOPE)),
                                epicBody(false, 3, row(next, "staged", ",\"wait_reason\":\"overlap\",\"wait_plan_id\":\"" + plan + "\"")), "{}");

            int code = execute("epic", "next", epic, "--over-scope");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(shown().contains(next + " waits: overlap with " + plan), shown()),
                                () -> assertFalse(shown().contains("has not started yet"), shown())
            );
        }

        @Test
        @DisplayName("says that no plan is staged where nothing waits, instead of a reason that is empty")
        void nothingStaged() throws Exception {
            var body = epicBody(false, 1, row(next, "shipped", ""));
            serveEpic(body, body, "{}");

            int code = execute("epic", "next", epic);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(unwrapped().contains("No plan of " + epic + " is staged and can start."), shown()),
                                () -> assertFalse(unwrapped().contains("No plan can start:"), shown())
            );
        }

        @ParameterizedTest(name = "epic {0}")
        @ValueSource(strings = {"next <id>", "auto <id> on", "auto <id> --at-once 2", "auto <id> --common-files 2",
                            "cancel <id> --with-plans --no-input --reason ended"})
        @DisplayName("and every other act on an epic say that it could not be read afterwards")
        void unreadAfterTheAct(String verb) throws Exception {
            serveEpic(epicBody(false, 1, row(next, "staged", "")), "{}", "{}");

            int code = execute(("epic " + verb.replace("<id>", epic)).split(" "));

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(1, posted().size(), posted().toString()),
                                () -> assertTrue(unwrapped().contains("The act was sent, but " + epic + " could not be read afterwards"), shown())
            );
        }

        @Test
        @DisplayName("a full scope under --no-input names both options")
        void noInput() throws Exception {
            var body = epicBody(false, 3, row(next, "staged", WAITS_FOR_SCOPE));
            serveEpic(body, body, "{}");

            int code = execute("epic", "next", epic, NO_INPUT);

            assertAll(
                                () -> assertEquals(3, code, shown()),
                                () -> assertTrue(unwrapped().contains("Needs a choice: --over-scope|--no-over-scope"), shown()),
                                () -> assertEquals(List.of(), posted())
            );
        }
    }

    @Test
    @DisplayName("the consent of an end takes the German key and the German words")
    void germanEnd() throws Exception {
        servePlan(planActions("running", "", CANCEL), false, "[]");
        virtual.type("j\n");

        int code = executeIn("de_DE.UTF-8", "plan", CANCEL, plan, REASON, reason);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(unwrapped().contains("Beende " + plan + "? Er wird als abgebrochen archiviert; sein Branch bleibt."),
                                                shown()),
                            () -> assertTrue(shown().contains("✓ " + plan + " abgebrochen und archiviert"), shown())
        );
    }
}
