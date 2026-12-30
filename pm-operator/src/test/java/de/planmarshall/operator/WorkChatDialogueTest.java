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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jline.reader.LineReader;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.chat.ChatEndedEvent;
import de.planmarshall.api.chat.ChatResource;
import de.planmarshall.api.chat.ChatSubject;
import de.planmarshall.api.chat.ChatSubjectKind;
import de.planmarshall.api.chat.ChatTurnCompletedEvent;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.StandardScenarios;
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
 * The chat's proposal prompt answers an input it does not offer instead of leaving the chat: only
 * {@code Enter}, the reject key and the leave key act (design <em>Dialogues</em>, links as keys).
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@DisplayName("WorkChatDialogue")
class WorkChatDialogueTest {

    /** The keys below a read-back: what is typed before they are printed never answers the proposal. */
    private static final String READ_BACK_KEYS = "r) reject   q) leave   ?";

    private static final String CHAT_PROPOSAL = """
                        {"id":"C-1","subject":{"kind":"plan","id":"p"},
                         "role":{"name":"replan","model":"sonnet"},"scope":"archive",
                         "state":"chat.read-back","context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},
                         "turns":[],
                         "proposal":{"turn_id":"T-3","reply_turn_id":"T-2","kind":"follow_up",
                           "summary":"a test per transport","before":"one transport",
                           "after":"websocket and SSE","state":"open"}}
                        """;

    private RuntimeFixture fixture;
    private VirtualScreenTerminal virtual;
    private OperatorContext context;

    private static ChatStreamFollower.Listener noopListener() {
        return new ChatStreamFollower.Listener() {

            @Override
            public void notice(ChatStreamFollower.NoticeTurn notice) {
                // a follower opened without a dialogue prints nothing
            }

            @Override
            public boolean ended(ChatEndedEvent ended) {
                // a follower opened without a dialogue prints nothing
                return false;
            }
        };
    }

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        fixture.writeToken("test-token");
        virtual = VirtualScreenTerminal.create(160, 40);
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        context = new OperatorContext(env, fixture.base().getParent(), true,
                            ClientEnvironment.capture(env), virtual::terminal, null);
    }

    @AfterEach
    void tearDown() throws Exception {
        virtual.close();
        fixture.close();
    }

    /** @return whether the dialogue wrote the text in time */
    private static boolean awaitWritten(StringWriter out, String text) throws InterruptedException {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!TestText.plain(out.toString()).contains(text)) {
            if (System.nanoTime() > deadline) {
                return false;
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
        }
        return true;
    }

    /**
     * Waits for the end of the thread a dialogue runs on. A dialogue that lives on after its test
     * reads the runtime again once the fake is closed, and that read starts the runtime on demand:
     * it creates directories below the machine root while the root is being deleted.
     *
     * @param runner the dialogue's thread
     * @throws InterruptedException when the test is interrupted while waiting
     */
    private static void awaitEnd(Thread runner) throws InterruptedException {
        runner.join(5000);
        assertFalse(runner.isAlive(), "the dialogue ended before its test does");
    }

    @Test
    @DisplayName("an input the proposal does not offer is answered, and q leaves with nothing sent")
    void unofferedInputAtTheProposal() throws Exception {
        FakeRuntimeServer server = fixture.start((request, response) -> {
            if (("GET".equals(request.method()) || "POST".equals(request.method()))
                                && request.target().endsWith("/chat")) {
                response.json(200, CHAT_PROPOSAL);
            } else {
                response.send(500, null, "");
            }
        });
        var input = Generators.letterStrings(8, 12).next();
        var out = new StringWriter();
        virtual.alsoWriteTo(out);
        virtual.typeOnceShown(out::toString, READ_BACK_KEYS, input + "\n?\nq\n");

        var exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", "p", false, false);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, exitCode),
                            () -> assertTrue(text.contains("Answer the proposal first: Enter accepts, r rejects, q leaves the chat."), text),
                            () -> assertTrue(text.contains("Nothing changes before you accept. Rejecting drops the proposal, and the chat goes on."),
                                                text),
                            () -> assertFalse(text.contains("is kept with"), text),
                            () -> assertEquals(0, server.requests().stream()
                                                                    .filter(recorded -> !("/api/v1/plans/p/chat".equals(recorded.target())
                                                                                        && "POST".equals(recorded.method()))
                                                                                        && !("/api/v1/plans/p/events".equals(recorded.target())
                                                                                        && "GET".equals(recorded.method())))
                                                                    .count(),
                                                "nothing other than chat open and event subscribe is sent: "
                                                                    + server.requests()));
    }

    @Test
    @DisplayName("turns without a proposal print the no-proposal notice once")
    void noProposalNoticePrintedOnceAcrossTurns() throws Exception {
        var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
        var msg1 = Generators.letterStrings(6, 10).next();
        var msg2 = Generators.letterStrings(6, 10).next();
        var reply1 = Generators.letterStrings(6, 10).next();
        var reply2 = Generators.letterStrings(6, 10).next();
        var posts = new AtomicInteger();
        var base = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                            + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                            + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},";
        var t1 = chatTurnJson("T-1", "operator", msg1, "2026-10-16T10:01:00Z");
        var t2 = chatTurnJson("T-2", "replan", reply1, "2026-10-16T10:01:05Z");
        var t3 = chatTurnJson("T-3", "operator", msg2, "2026-10-16T10:02:00Z");
        var t4 = chatTurnJson("T-4", "replan", reply2, "2026-10-16T10:02:05Z");
        var initial = base + "\"turns\":[]}";
        var afterFirst = base + "\"turns\":[" + t1 + "," + t2 + "]}";
        var afterSecond = base + "\"turns\":[" + t1 + "," + t2 + "," + t3 + "," + t4 + "]}";
        fixture.start((request, response) -> {
            var path = request.target();
            if (path.endsWith("/chat") && ("GET".equals(request.method()) || "POST".equals(request.method()))) {
                int post = posts.get();
                response.json(200, post == 0 ? initial : (post == 1 ? afterFirst : afterSecond));
            } else if (path.endsWith("/chat/turns")) {
                int post = posts.incrementAndGet();
                response.json(202, "{\"turn_id\":\"" + (post == 1 ? "T-1" : "T-3") + "\"}");
            } else {
                response.send(404, null, "");
            }
        });
        virtual.type(msg1 + "\n\n" + msg2 + "\n\nq\n");
        virtual.endOfInput();
        var out = new StringWriter();
        virtual.alsoWriteTo(out);

        var exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

        var text = out.toString();
        var notice = subject + " proposes no change yet";
        var firstIdx = text.indexOf(notice);
        assertAll(
                            () -> assertEquals(0, exitCode),
                            () -> assertTrue(text.contains(reply1), text),
                            () -> assertTrue(text.contains(reply2), text),
                            () -> assertTrue(firstIdx >= 0, text),
                            () -> assertEquals(-1, text.indexOf(notice, firstIdx + notice.length()), text),
                            () -> assertTrue(text.contains("Left the chat; it stays with " + subject + "."), text));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', value = {
                        "pause|plan pause P-1",
                        "start|plan start P-1",
                        "cancel|plan cancel P-1",
                        "abandon|plan abandon P-1",
                        "settings|config <aspect> --plan P-1",
                        "next_plan|epic next P-1",
                        "auto|'epic auto P-1 on|off'",
                        "decompose|epic decompose P-1",
                        "archive|epic archive P-1",
                        "cancel_epic|epic cancel P-1"})
    @DisplayName("the act the role names becomes the command that carries it out")
    void actCommandFollowsTheAct(String act, String expected) {
        var subject = new ChatSubject(ChatSubjectKind.PLAN, "P-1");
        assertEquals(expected, WorkChatDialogue.actCommand(act, subject));
    }

    @Test
    @DisplayName("an act without a command prints none")
    void unknownActHasNoCommand() {
        var subject = new ChatSubject(ChatSubjectKind.PLAN, "P-1");
        assertNull(WorkChatDialogue.actCommand("teleport", subject));
    }

    private static String chatTurnJson(String id, String author, String text, String at) {
        return "{\"turn_id\":\"" + id + "\",\"kind\":\"message\",\"author\":\"" + author
                            + "\",\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,\"text\":\""
                            + text + "\",\"steps\":[],\"refs\":[],\"at\":\"" + at + "\"}";
    }

    @Nested
    @DisplayName("leaving, multi-line composition, and new (D2)")
    class LeavingCompositionAndNew {

        @ParameterizedTest(name = "leave via {0}")
        @ValueSource(strings = {"empty", "q", "eof"})
        @DisplayName("empty first line, q, and Ctrl+D leave without ending and print chat.left")
        void messagePromptLeaveVariants(String variant) throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var chatJson = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var server = fixture.start((request, response) -> {
                if (request.target().endsWith("/chat") && "POST".equals(request.method())) {
                    response.json(200, chatJson);
                } else {
                    response.send(404, null, "");
                }
            });
            if ("empty".equals(variant)) {
                virtual.type("\n");
            } else if ("q".equals(variant)) {
                virtual.type("q\n");
            }
            virtual.endOfInput();
            var out = new StringWriter();
            virtual.alsoWriteTo(out);

            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            var text = out.toString();
            assertAll(
                                () -> assertEquals(0, exitCode),
                                () -> assertTrue(text.contains("Left the chat; it stays with " + subject + "."), text),
                                () -> assertFalse(text.contains("is kept with"), text),
                                () -> assertTrue(server.requests().stream().noneMatch(
                                                                        req -> req.target().endsWith("/end") || req.target().endsWith("/turns")),
                                                    "must not end chat or send turn: " + server.requests()));
        }

        @ParameterizedTest(name = "leave proposal via {0}")
        @ValueSource(strings = {"q", "eof"})
        @DisplayName("q and Ctrl+D at Accept? leave printing chat.left without ending, and returning reprints proposal")
        void proposalLeaveAndReturn(String variant) throws Exception {
            var server = fixture.start((request, response) -> {
                if (request.target().endsWith("/chat") && ("POST".equals(request.method()) || "GET".equals(request.method()))) {
                    response.json(200, CHAT_PROPOSAL);
                } else {
                    response.send(404, null, "");
                }
            });
            var firstOut = new StringWriter();
            virtual.alsoWriteTo(firstOut);
            if ("q".equals(variant)) {
                virtual.typeOnceShown(firstOut::toString, READ_BACK_KEYS, "q\n");
            } else {
                virtual.endOfInput();
            }

            int firstExit = WorkChatDialogue.run(context, new PrintWriter(firstOut), "plan", "p", false, false);

            var secondOut = new StringWriter();
            try (var secondTerminal = VirtualScreenTerminal.create(120, 30)) {
                secondTerminal.alsoWriteTo(secondOut);
                var env = new HashMap<>(fixture.environment());
                env.put("LANG", "en_US.UTF-8");
                var secondContext = new OperatorContext(env, Files.createTempDirectory("pm-wd2"), true,
                                    ClientEnvironment.capture(env), secondTerminal::terminal, null);
                secondTerminal.typeOnceShown(secondOut::toString, READ_BACK_KEYS, "q\n");
                WorkChatDialogue.run(secondContext, new PrintWriter(secondOut), "plan", "p", false, false);
            }

            assertAll(
                                () -> assertEquals(0, firstExit),
                                () -> assertTrue(firstOut.toString().contains("Left the chat; it stays with p."),
                                                    firstOut.toString()),
                                () -> assertTrue(secondOut.toString().contains("Start a plan with it?"),
                                                    secondOut.toString()),
                                () -> assertTrue(server.requests().stream().noneMatch(
                                                                        req -> req.target().endsWith("/end")),
                                                    "must not end chat: " + server.requests()));
        }

        @Test
        @DisplayName("multi-line composition joins non-empty lines and sends on blank line")
        void multiLineComposition() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var line1 = Generators.letterStrings(5, 9).next();
            var line2 = Generators.letterStrings(5, 9).next();
            var turnTexts = new ArrayList<String>();
            var posts = new AtomicInteger();
            var base = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},";
            var initial = base + "\"turns\":[]}";
            var replied = base + "\"turns\":["
                                + chatTurnJson("T-1", "operator", line1 + "\\n" + line2, "2026-10-16T10:01:00Z") + ","
                                + chatTurnJson("T-2", "replan", "received", "2026-10-16T10:01:01Z") + "]}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat")) {
                    response.json(200, posts.get() == 0 ? initial : replied);
                } else if (path.endsWith("/chat/turns")) {
                    posts.incrementAndGet();
                    var parsed = JsonTree.parse(request.bodyText());
                    if (parsed instanceof Map<?, ?> map && map.get("text") instanceof String txt) {
                        turnTexts.add(txt);
                    }
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                } else {
                    response.send(404, null, "");
                }
            });
            virtual.type(line1 + "\n" + line2 + "\n\nq\n");
            virtual.endOfInput();
            var out = new StringWriter();
            virtual.alsoWriteTo(out);

            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode),
                                () -> assertEquals(List.of(line1 + "\n" + line2), turnTexts, turnTexts.toString()));
        }

        @ParameterizedTest(name = "[{0}]")
        @ValueSource(strings = {"fix C:\\temp\\%s", "fix C:\\temp\\E%s", "%s\\E", "%s !!", "%s !$"})
        @DisplayName("a message with a backslash, also one before E, or an exclamation mark is sent as it was typed")
        void messageArrivesAsTyped(String pattern) throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            // Both lines of the message hold the pattern: the first is the line before, which !! and
            // !$ in the second would refer to, and each is read by a prompt of its own.
            var message = pattern.formatted(Generators.letterStrings(5, 9).next()) + "\n"
                                + pattern.formatted(Generators.letterStrings(5, 9).next());
            var turnTexts = new CopyOnWriteArrayList<String>();
            var base = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},";
            var initial = base + "\"turns\":[]}";
            var replied = base + "\"turns\":["
                                + chatTurnJson("T-1", "operator", "sent", "2026-10-16T10:01:00Z") + ","
                                + chatTurnJson("T-2", "replan", "received", "2026-10-16T10:01:01Z") + "]}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat")) {
                    response.json(200, turnTexts.isEmpty() ? initial : replied);
                } else if (path.endsWith("/chat/turns")) {
                    if (JsonTree.parse(request.bodyText()) instanceof Map<?, ?> map && map.get("text") instanceof String txt) {
                        turnTexts.add(txt);
                    }
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                } else {
                    response.send(404, null, "");
                }
            });
            virtual.type(message + "\n\nq\n");
            virtual.endOfInput();
            var out = new StringWriter();
            virtual.alsoWriteTo(out);

            WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertEquals(List.of(message), turnTexts, out.toString());
        }

        @Test
        @DisplayName("new followed by y ends the current chat, opens a fresh one, and prints control.chat.ended")
        void newConfirmed() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var emptyChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var calls = new ArrayList<String>();
            fixture.start((request, response) -> {
                calls.add(request.method() + " " + request.target());
                if (request.target().endsWith("/chat/end") && "POST".equals(request.method())) {
                    response.json(200, emptyChat);
                } else if (request.target().endsWith("/chat") && "POST".equals(request.method())) {
                    response.json(200, emptyChat);
                } else {
                    response.send(404, null, "");
                }
            });
            virtual.type("new\ny\nq\n");
            virtual.endOfInput();
            var out = new StringWriter();
            virtual.alsoWriteTo(out);

            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            var text = out.toString();
            assertAll(
                                () -> assertEquals(0, exitCode),
                                () -> assertTrue(text.contains("Start a new chat?"), text),
                                () -> assertTrue(text.contains("y) yes   n) no [Enter]   q) leave   ?"), text),
                                () -> assertTrue(text.contains("The earlier chat is kept with " + subject + "."), text),
                                () -> assertTrue(calls.contains("POST /api/v1/plans/" + subject + "/chat/end"),
                                                    calls.toString()),
                                () -> assertEquals(2, calls.stream()
                                                    .filter(c -> c.equals("POST /api/v1/plans/" + subject + "/chat"))
                                                    .count(), calls.toString()),
                                () -> assertTrue(calls.stream().noneMatch(c -> c.endsWith("/chat/turns")),
                                                    calls.toString()));
        }

        @ParameterizedTest(name = "new decline via {0}")
        @ValueSource(strings = {"n", "enter"})
        @DisplayName("new followed by n or Enter calls neither end nor open")
        void newDeclined(String reply) throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var emptyChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var calls = new ArrayList<String>();
            fixture.start((request, response) -> {
                calls.add(request.method() + " " + request.target());
                if (request.target().endsWith("/chat") && "POST".equals(request.method())) {
                    response.json(200, emptyChat);
                } else {
                    response.send(404, null, "");
                }
            });
            virtual.type("new\n" + ("enter".equals(reply) ? "\n" : "n\n") + "q\n");
            virtual.endOfInput();
            var out = new StringWriter();
            virtual.alsoWriteTo(out);

            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode),
                                () -> assertTrue(out.toString().contains("Start a new chat?"), out.toString()),
                                () -> assertFalse(out.toString().contains("earlier chat is kept"), out.toString()),
                                () -> assertEquals(List.of("POST /api/v1/plans/" + subject + "/chat"),
                                                    calls.stream().filter(c -> !c.endsWith("/events")).toList()));
        }

        @Test
        @DisplayName("neu while a proposal is open in German prints the drop body naming kind and subject")
        void germanNeuWithOpenProposalShowsBody() throws Exception {
            var endedCalls = new AtomicBoolean();
            var openProposal = """
                                {"id":"C-1","subject":{"kind":"plan","id":"p"},
                                 "role":{"name":"replan","model":"sonnet"},"scope":"plan",
                                 "state":"chat.read-back","context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},
                                 "turns":[],
                                 "proposal":{"turn_id":"T-3","reply_turn_id":"T-2","kind":"revision",
                                   "summary":"revise","state":"open"}}
                                """;
            var fresh = """
                                {"id":"C-2","subject":{"kind":"plan","id":"p"},
                                 "role":{"name":"replan","model":"sonnet"},"scope":"plan",
                                 "state":"chat.turn","context":{"knows":[],"as_of":"2026-10-16T10:00:01Z"},
                                 "turns":[]}
                                """;
            fixture.start((request, response) -> {
                if (request.target().endsWith("/chat/end") && "POST".equals(request.method())) {
                    endedCalls.set(true);
                    response.json(200, fresh);
                } else if (request.target().endsWith("/chat") && "POST".equals(request.method())) {
                    response.json(200, endedCalls.get() ? fresh : openProposal);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var germanTerminal = VirtualScreenTerminal.create(120, 30)) {
                germanTerminal.alsoWriteTo(out);
                var env = new HashMap<>(fixture.environment());
                env.put("LANG", "de_DE.UTF-8");
                var deContext = new OperatorContext(env, Files.createTempDirectory("pm-wd2-de"), true,
                                    ClientEnvironment.capture(env), germanTerminal::terminal, null);
                germanTerminal.typeOnceShown(out::toString, "l) lehne ab   v) verlassen   ?", "neu\nj\nv\n");

                int exitCode = WorkChatDialogue.run(deContext, new PrintWriter(out), "plan", "p", false, false);
                var text = out.toString();
                assertAll(
                                    () -> assertEquals(0, exitCode),
                                    () -> assertTrue(endedCalls.get()),
                                    () -> assertTrue(text.contains("Einen neuen Chat beginnen?"), text),
                                    () -> assertTrue(text.contains("Der offene Vorschlag (Änderung des Plans) wird verworfen"),
                                                        text),
                                    () -> assertTrue(text.contains("Chat verlassen; er bleibt bei p."), text));
            }
        }
    }

    @Nested
    @DisplayName("streaming reply, s stop, and O9 line input (D3)")
    class StreamingReplyAndStop {

        @Test
        @DisplayName("opens SSE stream before reading chat and streams steps and lines above writing prompt")
        void streamOpenedBeforeChatAndSanitizesUntrusted() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var requestTargets = new CopyOnWriteArrayList<String>();
            var eventsReady = new CountDownLatch(1);
            var turnPosted = new CountDownLatch(1);
            var done = new CountDownLatch(1);
            var streamHolder = new AtomicReference<FakeRuntimeServer.EventStream>();
            var emptyChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var repliedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":["
                                + chatTurnJson("T-1", "operator", "hello", "2026-10-16T10:00:00Z") + ","
                                + chatTurnJson("T-2", "replan", "Line one\\nPart two", "2026-10-16T10:00:02Z")
                                + "]}";
            fixture.start((request, response) -> {
                requestTargets.add(request.method() + " " + request.target());
                var path = request.target();
                if (path.equals("/api/v1/plans/" + subject + "/events")) {
                    try (var stream = response.events(200)) {
                        streamHolder.set(stream);
                        eventsReady.countDown();
                        assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", startedData(subject, "T-2", true));
                        stream.send("chat.turn.progress",
                                            eventData("chat.turn.progress", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-2",
                                                                                    "step", Map.of("key", "chat.step.read",
                                                                                                        "args", Map.of("target", "the outline")))));
                        stream.send("chat.turn.delta",
                                            eventData("chat.turn.delta", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-2",
                                                                                    "text", "Line one\nPart")));
                        awaitScreenContains(virtual, "s) stop the reply", "Line one");
                        assertFalse(screenText(virtual).contains("Part"),
                                            "partial line must not render before newline: " + screenText(virtual));
                        stream.send("chat.turn.delta",
                                            eventData("chat.turn.delta", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-2",
                                                                                    "text", " two \u001b[31mred\u001b[0m\u001b]0;pwned-delta\u0007\n")));
                        stream.send("chat.turn.completed",
                                            eventData("chat.turn.completed", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-2",
                                                                                    "kind", "message", "status", "complete",
                                                                                    "untrusted", true, "text", "Line one\nPart two red",
                                                                                    "refs", List.of(), "lines", List.of())));
                        done.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.equals("/api/v1/plans/" + subject + "/chat")) {
                    response.json(200, turnPosted.getCount() == 0 ? repliedChat : emptyChat);
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    turnPosted.countDown();
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            var exitRef = new AtomicInteger(-1);
            var runner = Thread.ofPlatform().start(() -> {
                try (var writer = new PrintWriter(out)) {
                    exitRef.set(WorkChatDialogue.run(context, writer, "plan", subject, false, false));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                } finally {
                    done.countDown();
                }
            });
            virtual.type("hello\n\n");
            assertTrue(eventsReady.await(5, TimeUnit.SECONDS));
            // The mark of the untrusted reply comes with its completion: q before that leaves the reply.
            awaitScreenContains(virtual, "Line one", "Part two red", "untrusted");
            virtual.type("q\n");
            virtual.endOfInput();
            awaitEnd(runner);

            var screen = screenText(virtual);
            var combined = out + "\n" + screen;
            int eventsIdx = requestTargets.indexOf("GET /api/v1/plans/" + subject + "/events");
            int openIdx = requestTargets.indexOf("POST /api/v1/plans/" + subject + "/chat");
            assertAll(
                                () -> assertEquals(0, exitRef.get(), combined),
                                () -> assertTrue(eventsIdx >= 0 && openIdx > eventsIdx,
                                                    "SSE must open before chat: " + requestTargets),
                                () -> assertTrue(combined.contains("replan answers"), combined),
                                () -> assertTrue(combined.contains("reads the outline"), combined),
                                () -> assertTrue(screen.contains("Part two red"), screen),
                                () -> assertFalse(screen.contains("\u001b["), screen),
                                () -> assertFalse(virtual.rawOutput().contains("pwned-delta"),
                                                    virtual.rawOutput()),
                                () -> assertFalse(virtual.rawOutput().contains("\u001b[31m"),
                                                    virtual.rawOutput()),
                                () -> assertTrue(screen.contains("\""), "untrusted turn must be quoted: " + screen),
                                () -> assertTrue(combined.contains("Left the chat; it stays with " + subject + "."),
                                                    combined));
        }

        @Test
        @DisplayName("s + Enter stops the reply and prints control.chat.stopped")
        void sKeyStopsReply() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var stopped = new AtomicBoolean();
            var stopCalled = new CountDownLatch(1);
            var turnPosted = new CountDownLatch(1);
            var done = new CountDownLatch(1);
            var emptyChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var stoppedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":["
                                + chatTurnJson("T-1", "operator", "hi", "2026-10-16T10:00:00Z") + ","
                                + "{\"turn_id\":\"T-2\",\"kind\":\"message\",\"author\":\"replan\",\"status\":\"stopped\","
                                + "\"format\":\"markdown\",\"untrusted\":false,\"text\":\"Partial answer\",\"steps\":[],\"refs\":[],"
                                + "\"at\":\"2026-10-16T10:00:01Z\"}]}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.equals("/api/v1/plans/" + subject + "/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", startedData(subject, "T-2", false));
                        stream.send("chat.turn.delta",
                                            eventData("chat.turn.delta", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-2",
                                                                                    "text", "Partial answer\n")));
                        assertTrue(stopCalled.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.completed",
                                            eventData("chat.turn.completed", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-2",
                                                                                    "kind", "message", "status", "stopped",
                                                                                    "untrusted", false, "text", "Partial answer",
                                                                                    "refs", List.of(), "lines", List.of())));
                        done.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns/T-2/stop")
                                    && "POST".equals(request.method())) {
                    stopped.set(true);
                    response.json(200, stoppedChat);
                    stopCalled.countDown();
                } else if (path.equals("/api/v1/plans/" + subject + "/chat")) {
                    response.json(200, stopped.get() ? stoppedChat : emptyChat);
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    turnPosted.countDown();
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            var exitRef = new AtomicInteger(-1);
            var runner = Thread.ofPlatform().start(() -> {
                try (var writer = new PrintWriter(out)) {
                    exitRef.set(WorkChatDialogue.run(context, writer, "plan", subject, false, false));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                } finally {
                    done.countDown();
                }
            });
            virtual.type("hi\n\n");
            awaitScreenContains(virtual, "s) stop the reply", "Partial answer");
            virtual.type("s\n");
            awaitScreenContains(virtual, "Stopped; the reply so far is kept.");
            virtual.type("q\n");
            virtual.endOfInput();
            awaitEnd(runner);

            var combined = out + "\n" + screenText(virtual);
            assertAll(
                                () -> assertEquals(0, exitRef.get(), combined),
                                () -> assertTrue(stopped.get(), "stop route should be called"),
                                () -> assertTrue(combined.contains("Stopped; the reply so far is kept."), combined));
        }

        @Test
        @DisplayName("q + Enter while writing leaves without ending or stopping")
        void qWhileWritingLeavesImmediately() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var turnPosted = new CountDownLatch(1);
            var left = new CountDownLatch(1);
            var emptyChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var server = fixture.start((request, response) -> {
                var path = request.target();
                if (path.equals("/api/v1/plans/" + subject + "/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", startedData(subject, "T-2", false));
                        left.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.equals("/api/v1/plans/" + subject + "/chat")) {
                    response.json(200, emptyChat);
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    turnPosted.countDown();
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            var exitRef = new AtomicInteger(-1);
            var runner = Thread.ofPlatform().start(() -> {
                try (var writer = new PrintWriter(out)) {
                    exitRef.set(WorkChatDialogue.run(context, writer, "plan", subject, false, false));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
            virtual.type("hi\n\n");
            awaitScreenContains(virtual, "s) stop the reply");
            virtual.type("q\n");
            virtual.endOfInput();
            awaitEnd(runner);
            left.countDown();

            assertAll(
                                () -> assertEquals(0, exitRef.get(), out.toString()),
                                () -> assertTrue(out.toString().contains("Left the chat; it stays with " + subject + "."),
                                                    out.toString()),
                                () -> assertTrue(server.requests().stream().noneMatch(
                                                                        req -> req.target().endsWith("/end") || req.target().endsWith("/stop")),
                                                    server.requests().toString()));
        }

        @Test
        @DisplayName("another line entered while writing is held and offered as the next first line")
        void heldLineOfferedAsNextFirstLine() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var heldMessage = "held-" + Generators.letterStrings(5, 9).next();
            var turnTexts = new CopyOnWriteArrayList<String>();
            var firstPosted = new CountDownLatch(1);
            var heldTyped = new CountDownLatch(1);
            var secondPosted = new CountDownLatch(1);
            var done = new CountDownLatch(1);
            var emptyChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var secondChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":["
                                + chatTurnJson("T-1", "operator", "first", "2026-10-16T10:00:00Z") + ","
                                + chatTurnJson("T-2", "replan", "done1", "2026-10-16T10:00:01Z") + "]}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.equals("/api/v1/plans/" + subject + "/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(firstPosted.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", startedData(subject, "T-2", false));
                        assertTrue(heldTyped.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.completed",
                                            eventData("chat.turn.completed", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-2",
                                                                                    "kind", "message", "status", "complete",
                                                                                    "untrusted", false, "text", "done1",
                                                                                    "refs", List.of(), "lines", List.of())));
                        assertTrue(secondPosted.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", startedData(subject, "T-4", false));
                        stream.send("chat.turn.completed",
                                            eventData("chat.turn.completed", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-4",
                                                                                    "kind", "message", "status", "complete",
                                                                                    "untrusted", false, "text", "done2",
                                                                                    "refs", List.of(), "lines", List.of())));
                        done.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.equals("/api/v1/plans/" + subject + "/chat")) {
                    response.json(200, turnTexts.isEmpty() ? emptyChat : secondChat);
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns")) {
                    var parsed = JsonTree.parse(request.bodyText());
                    if (parsed instanceof Map<?, ?> map && map.get("text") instanceof String txt) {
                        turnTexts.add(txt);
                    }
                    if (turnTexts.size() == 1) {
                        response.json(202, "{\"turn_id\":\"T-1\"}");
                        firstPosted.countDown();
                    } else {
                        response.json(202, "{\"turn_id\":\"T-3\"}");
                        secondPosted.countDown();
                    }
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            var exitRef = new AtomicInteger(-1);
            var runner = Thread.ofPlatform().start(() -> {
                try (var writer = new PrintWriter(out)) {
                    exitRef.set(WorkChatDialogue.run(context, writer, "plan", subject, false, false));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                } finally {
                    done.countDown();
                }
            });
            virtual.type("first\n\n");
            // The header prints above the writing prompt, so it must be there before the line is typed.
            awaitScreenContains(virtual, "s) stop the reply", "replan answers");
            virtual.type(heldMessage + "\n");
            // The reply completes only once the dialogue holds the line: a new writing prompt follows it.
            awaitScreenContains(virtual, heldMessage + "\ns) stop the reply");
            heldTyped.countDown();
            // The reply is printed while its writing reader still reads, and that reader swallows
            // what is typed: only the next message prompt takes the two empty lines.
            awaitScreenContains(virtual, "done1", "you   › " + heldMessage);
            virtual.type("\n\n");
            awaitScreenContains(virtual, "done2");
            virtual.type("q\n");
            virtual.endOfInput();
            awaitEnd(runner);

            assertAll(
                                () -> assertEquals(0, exitRef.get(), out.toString()),
                                () -> assertEquals(List.of("first", heldMessage), turnTexts, turnTexts.toString()));
        }

        @Test
        @DisplayName("worker replacement prints restarted notice, and no-delta harness prints full reply on completion")
        void workerReplacementAndNoDeltas() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var turnPosted = new CountDownLatch(1);
            var done = new CountDownLatch(1);
            var emptyChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var repliedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":["
                                + chatTurnJson("T-1", "operator", "go", "2026-10-16T10:00:00Z") + ","
                                + chatTurnJson("T-2", "replan", "Fresh full reply", "2026-10-16T10:00:02Z") + "]}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.equals("/api/v1/plans/" + subject + "/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", startedData(subject, "T-2", false));
                        stream.send("chat.turn.delta",
                                            eventData("chat.turn.delta", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-2",
                                                                                    "text", "Old draft\n")));
                        stream.send("chat.turn.started", startedData(subject, "T-2", false));
                        stream.send("chat.turn.completed",
                                            eventData("chat.turn.completed", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-2",
                                                                                    "kind", "message", "status", "complete",
                                                                                    "untrusted", false, "text", "Fresh full reply",
                                                                                    "refs", List.of(), "lines", List.of())));
                        done.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.equals("/api/v1/plans/" + subject + "/chat")) {
                    response.json(200, turnPosted.getCount() == 0 ? repliedChat : emptyChat);
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    turnPosted.countDown();
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            var exitRef = new AtomicInteger(-1);
            var runner = Thread.ofPlatform().start(() -> {
                try (var writer = new PrintWriter(out)) {
                    exitRef.set(WorkChatDialogue.run(context, writer, "plan", subject, false, false));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                } finally {
                    done.countDown();
                }
            });
            virtual.type("go\n\n");
            awaitScreenContains(virtual, "The reply starts again.", "Fresh full reply");
            virtual.type("q\n");
            virtual.endOfInput();
            awaitEnd(runner);

            var combined = out + "\n" + screenText(virtual);
            assertAll(
                                () -> assertEquals(0, exitRef.get(), combined),
                                () -> assertTrue(combined.contains("The reply starts again."), combined),
                                () -> assertTrue(combined.contains("Fresh full reply"), combined));
        }

        @ParameterizedTest(name = "failed reply {0} prints {1}")
        @CsvSource({
                            "chat.reason.infeasible, cannot change that",
                            "chat.reason.lost, The reply was lost",
                            "chat.reason.too_long, too long"
        })
        @DisplayName("failed reply prints infeasible, lost, or too_long notice")
        void failedReplyPrintsNotice(String reasonKey, String expectedText) throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var turnPosted = new CountDownLatch(1);
            var done = new CountDownLatch(1);
            var emptyChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.equals("/api/v1/plans/" + subject + "/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", startedData(subject, "T-2", false));
                        stream.send("chat.turn.completed",
                                            eventData("chat.turn.completed", subject,
                                                                Map.of("chat_id", "C-1", "turn_id", "T-2",
                                                                                    "kind", "message", "status", "failed",
                                                                                    "untrusted", false, "text", "",
                                                                                    "reason", Map.of("key", reasonKey,
                                                                                                        "args", Map.of("role", "replan", "reason", "busy")),
                                                                                    "refs", List.of(), "lines", List.of())));
                        done.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.equals("/api/v1/plans/" + subject + "/chat")) {
                    response.json(200, emptyChat);
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    turnPosted.countDown();
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            var exitRef = new AtomicInteger(-1);
            var runner = Thread.ofPlatform().start(() -> {
                try (var writer = new PrintWriter(out)) {
                    exitRef.set(WorkChatDialogue.run(context, writer, "plan", subject, false, false));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                } finally {
                    done.countDown();
                }
            });
            virtual.type("try\n\n");
            awaitScreenContains(virtual, expectedText);
            virtual.type("q\n");
            virtual.endOfInput();
            awaitEnd(runner);

            var combined = out + "\n" + screenText(virtual);
            assertAll(
                                () -> assertEquals(0, exitRef.get(), combined),
                                () -> assertTrue(combined.contains(expectedText), combined));
        }

        @Test
        @DisplayName("failing readChat after turn was recorded keeps the last snapshot instead of throwing")
        void failingReadChatAfterTurnKeepsLastSnapshot() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var gets = new AtomicInteger();
            var initial = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var snapshot = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":["
                                + chatTurnJson("T-1", "operator", "hi", "2026-10-16T10:00:00Z") + ","
                                + "{\"turn_id\":\"T-2\",\"kind\":\"message\",\"author\":\"replan\",\"status\":\"streaming\","
                                + "\"format\":\"markdown\",\"untrusted\":false,\"text\":\"still writing\",\"steps\":[],\"refs\":[],"
                                + "\"at\":\"2026-10-16T10:00:01Z\"}]}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                } else if (path.endsWith("/chat")) {
                    if ("POST".equals(request.method())) {
                        response.json(200, initial);
                    } else if (gets.incrementAndGet() == 1) {
                        response.json(200, snapshot);
                    } else {
                        response.json(503, "{\"error\":\"unavailable\"}");
                    }
                } else {
                    response.send(404, null, "");
                }
            });
            virtual.type("hi\n\nq\n");
            virtual.endOfInput();
            var out = new StringWriter();
            virtual.alsoWriteTo(out);

            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode, out.toString()),
                                () -> assertTrue(gets.get() >= 2, "expected failing follow-up read: " + gets.get()),
                                () -> assertTrue(out.toString().contains("still writing"), out.toString()),
                                () -> assertTrue(out.toString().contains("Left the chat; it stays with " + subject + "."),
                                                    out.toString()));
        }

        @Test
        @DisplayName("running-work mock runtime streams ordered reply over SSE")
        void mockRuntimeOrderedStreamsReply() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var env = new HashMap<>(runtime.environment());
                env.put("LANG", "en_US.UTF-8");
                var self = ProcessHandle.current();
                Files.writeString(runtime.paths().runtimeRecord(),
                                    "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                                                        + self.info().startInstant().orElseThrow() + "\"}");
                var mockContext = new OperatorContext(env, Files.createTempDirectory("pm-wd3-mock"), true,
                                    ClientEnvironment.capture(env), virtual::terminal, null);
                var out = new StringWriter();
                virtual.alsoWriteTo(out);
                var exitRef = new AtomicInteger(-1);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        exitRef.set(WorkChatDialogue.run(mockContext, writer,
                                            "plan", "relay-auth-v2", false, false));
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                virtual.type("Please check\n\n");
                awaitScreenContains(virtual, "answers");
                virtual.type("q\n");
                virtual.endOfInput();
                awaitEnd(runner);

                var combined = out + "\n" + screenText(virtual);
                assertAll(
                                    () -> assertEquals(0, exitRef.get(), combined),
                                    () -> assertTrue(combined.contains("Left the chat; it stays with relay-auth-v2."),
                                                        combined));
            }
        }

        @Test
        @DisplayName("chat.ended SSE event ends followReply cleanly and pre-start s stops on turn.started")
        void chatEndedAndEarlyStopBeforeStarted() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var eventsReady = new CountDownLatch(1);
            var turnPosted = new CountDownLatch(1);
            var allowStarted = new CountDownLatch(1);
            var stopCalled = new CountDownLatch(1);
            var emptyChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.equals("/api/v1/plans/" + subject + "/events")) {
                    try (var stream = response.events(200)) {
                        eventsReady.countDown();
                        assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                        assertTrue(allowStarted.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", startedData(subject, "T-2", false));
                        assertTrue(stopCalled.await(5, TimeUnit.SECONDS));
                        stream.send("chat.ended", eventData("chat.ended", subject,
                                            Map.of("chat_id", "C-1", "ended_by", "operator")));
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.equals("/api/v1/plans/" + subject + "/chat")) {
                    response.json(200, emptyChat);
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    turnPosted.countDown();
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns/T-2/stop")) {
                    response.json(200, emptyChat);
                    stopCalled.countDown();
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            var exitRef = new AtomicInteger(-1);
            var runner = Thread.ofPlatform().start(() -> {
                try (var writer = new PrintWriter(out)) {
                    exitRef.set(WorkChatDialogue.run(context, writer, "plan", subject, false, false));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
            assertTrue(eventsReady.await(5, TimeUnit.SECONDS));
            virtual.type("go\n\n");
            NoticesAndEndedCauses.awaitWritingPrompt(virtual, 1);
            virtual.type("s\n");
            // The prompt is drawn again once the line was read, which is before the reply has started.
            NoticesAndEndedCauses.awaitWritingPrompt(virtual, 2);
            allowStarted.countDown();
            assertTrue(stopCalled.await(5, TimeUnit.SECONDS));
            runner.join(5000);
            boolean exitedBeforeEof = !runner.isAlive();
            virtual.endOfInput();
            awaitEnd(runner);

            assertAll(
                                () -> assertTrue(exitedBeforeEof, "chat.ended must end followReply before EOF"),
                                () -> assertEquals(0, exitRef.get(), out.toString()),
                                () -> assertEquals(0L, stopCalled.getCount(), "stop should fire once started arrives"));
        }

        @Test
        @DisplayName("stream end marks follower inactive so turn 1 polls to completion and turn 2 uses polling")
        void streamEndFallsBackToPollingWithoutBlocking() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var turns = new AtomicInteger();
            var emptyChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var turn1Replied = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:01Z\"},"
                                + "\"turns\":[{\"turn_id\":\"T-1\",\"kind\":\"message\",\"author\":\"operator\","
                                + "\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,\"text\":\"one\","
                                + "\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:00Z\"},"
                                + "{\"turn_id\":\"T-2\",\"kind\":\"message\",\"author\":\"replan\","
                                + "\"status\":\"complete\",\"format\":\"markdown\",\"untrusted\":false,"
                                + "\"text\":\"polled one\",\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:01Z\"}]}";
            var turn2Replied = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:02Z\"},"
                                + "\"turns\":[{\"turn_id\":\"T-1\",\"kind\":\"message\",\"author\":\"operator\","
                                + "\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,\"text\":\"one\","
                                + "\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:00Z\"},"
                                + "{\"turn_id\":\"T-2\",\"kind\":\"message\",\"author\":\"replan\","
                                + "\"status\":\"complete\",\"format\":\"markdown\",\"untrusted\":false,"
                                + "\"text\":\"polled one\",\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:01Z\"},"
                                + "{\"turn_id\":\"T-3\",\"kind\":\"message\",\"author\":\"operator\","
                                + "\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,\"text\":\"two\","
                                + "\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:02Z\"},"
                                + "{\"turn_id\":\"T-4\",\"kind\":\"message\",\"author\":\"replan\","
                                + "\"status\":\"complete\",\"format\":\"markdown\",\"untrusted\":false,"
                                + "\"text\":\"polled two\",\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:03Z\"}]}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.equals("/api/v1/plans/" + subject + "/events")) {
                    try (var stream = response.events(200)) {
                        stream.send("chat.turn.progress", eventData("chat.turn.progress", subject,
                                            Map.of("chat_id", "C-1", "turn_id", "T-0",
                                                                "step", Map.of("key", "chat.step.read"))));
                    }
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns")) {
                    int n = turns.incrementAndGet();
                    response.json(202, "{\"turn_id\":\"T-" + (n == 1 ? 1 : 3) + "\"}");
                } else if (path.equals("/api/v1/plans/" + subject + "/chat")) {
                    int n = turns.get();
                    response.json(200, switch (n) {
                        case 0 -> emptyChat;
                        case 1 -> turn1Replied;
                        default -> turn2Replied;
                    });
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            var exitRef = new AtomicInteger(-1);
            var runner = Thread.ofPlatform().start(() -> {
                try (var writer = new PrintWriter(out)) {
                    exitRef.set(WorkChatDialogue.run(context, writer, "plan", subject, false, false));
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
            assertTrue(virtual.awaitOutput("you", 1, 5_000L), "expected prompt 1: " + virtual.rawOutput());
            virtual.type("one\n\n");
            assertTrue(virtual.awaitOutput("you", 2, 5_000L), "expected prompt 2: " + virtual.rawOutput());
            virtual.type("two\n\n");
            assertTrue(virtual.awaitOutput("you", 3, 5_000L), "expected prompt 3: " + virtual.rawOutput());
            virtual.type("q\n");
            runner.join(5000);
            boolean finishedBeforeEof = !runner.isAlive();
            virtual.endOfInput();
            awaitEnd(runner);

            assertAll(
                                () -> assertTrue(finishedBeforeEof, "dialogue must finish on q before EOF"),
                                () -> assertEquals(0, exitRef.get(), out.toString()),
                                () -> assertEquals(2, turns.get(), out.toString()),
                                () -> assertTrue(out.toString().contains("polled one"), out.toString()),
                                () -> assertTrue(out.toString().contains("polled two"), out.toString()));
        }

        private static String startedData(String subjectId, String turnId, boolean untrusted) {
            return eventData("chat.turn.started", subjectId, Map.of(
                                "chat_id", "C-1",
                                "turn_id", turnId,
                                "kind", "message",
                                "author", "replan",
                                "format", "markdown",
                                "untrusted", untrusted,
                                "model", "sonnet",
                                "context", Map.of("knows", List.of(), "as_of", "2026-10-16T10:00:00Z")));
        }

        private static String eventData(String eventName, String subjectId, Map<String, Object> payload) {
            var map = new LinkedHashMap<String, Object>();
            map.put("event", eventName);
            map.put("at", "2026-10-16T10:00:01Z");
            map.put("scope", Map.of("kind", "plan", "id", subjectId));
            map.putAll(payload);
            return JsonTree.write(map);
        }

        private static String screenText(VirtualScreenTerminal term) {
            return String.join("\n", term.screen().lines());
        }

        private static void awaitScreenContains(VirtualScreenTerminal term, String... expected)
                            throws InterruptedException {
            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (System.nanoTime() < deadline) {
                var screen = screenText(term);
                if (Arrays.stream(expected).allMatch(screen::contains)) {
                    return;
                }
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
            }
            assertTrue(Arrays.stream(expected).allMatch(screenText(term)::contains),
                                () -> "Timed out waiting for " + Arrays.toString(expected) + "\nScreen:\n"
                                                    + screenText(term));
        }
    }

    @Nested
    @DisplayName("D4 proposal refusals, overtaken proposals, applied notice, and ended work")
    @EnableGeneratorController
    class ProposalRefusalsAndEndedWork {

        @Test
        @DisplayName("refused proposal prints its finding and offers r) reject only")
        void refusedProposalOffersRejectOnlyAndPrintsFinding() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var acceptCalled = new AtomicBoolean();
            var rejectCalled = new AtomicBoolean();
            var refusedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"applies\":{\"key\":\"chat.applies.after_task\",\"args\":{\"task_id\":\"TASK-4\"}},"
                                + "\"before\":\"old\",\"after\":\"new\",\"state\":\"refused\","
                                + "\"finding\":{\"key\":\"chat.finding.check_failed\",\"args\":{\"reason\":\"boundary check failed\"}}}}";
            var rejectedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:01Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"state\":\"rejected\"}}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat")) {
                    response.json(200, rejectCalled.get() ? rejectedChat : refusedChat);
                } else if (path.endsWith("/proposal/accept")) {
                    acceptCalled.set(true);
                    response.json(200, refusedChat);
                } else if (path.endsWith("/proposal/reject")) {
                    rejectCalled.set(true);
                    response.json(200, rejectedChat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\nr\nq\n");
            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode, out.toString()),
                                () -> assertFalse(acceptCalled.get(), "REFUSED proposal must not allow Enter accept"),
                                () -> assertTrue(rejectCalled.get(), "REFUSED proposal must allow r) reject"),
                                () -> assertTrue(out.toString().contains("not applied: boundary check failed"), out.toString()),
                                () -> assertTrue(out.toString().contains("r) reject"), out.toString()),
                                () -> assertFalse(out.toString().contains("[Enter] accept"), out.toString()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | q | Accept? [Enter]   r) reject   q) leave   ?",
                            "de | v | Annehmen? [Enter]   l) lehne ab   v) verlassen   ?"})
        @DisplayName("the proposal shows its change once, and its prompt names every key (TE-197, TE-203)")
        void openProposalNamesItsKeys(String locale, String leave, String row)
                            throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var summary = Generators.letterStrings(9, 9).next();
            var before = Generators.letterStrings(10, 10).next();
            var after = Generators.letterStrings(11, 11).next();
            fixture.start((request, response) -> {
                if (request.target().endsWith("/chat")) {
                    response.json(200, "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                        + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                        + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                        + "\"turns\":[],\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\","
                                        + "\"kind\":\"revision\",\"summary\":\"" + summary + "\",\"before\":\"" + before
                                        + "\",\"after\":\"" + after + "\",\"state\":\"open\"}}");
                } else {
                    response.send(404, null, "");
                }
            });
            var environment = new HashMap<>(context.environment());
            environment.put("LANG", "de".equals(locale) ? "de_DE.UTF-8" : "en_US.UTF-8");
            var localized = new OperatorContext(environment, context.workingDirectory(), true,
                                ClientEnvironment.capture(environment), virtual::terminal, null);
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, row, leave + "\n");
            WorkChatDialogue.run(localized, new PrintWriter(out), "plan", subject, false, false);

            var text = out.toString().replaceAll("\u001b\\[[0-9;]*m", "");
            assertAll(
                                () -> assertTrue(text.contains(row), text),
                                () -> assertFalse(text.contains("+ " + summary), text),
                                () -> assertTrue(text.contains("  - " + before), text),
                                () -> assertTrue(text.contains("  + " + after), text));
        }

        @Test
        @DisplayName("lapsed proposal prints control.chat.lapsed in place of Accept? and continues to turn prompt")
        void lapsedProposalPrintsLapsedReplacingAccept() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var lapsedCalled = new AtomicBoolean();
            var openChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"applies\":{\"key\":\"chat.applies.after_task\",\"args\":{\"task_id\":\"TASK-4\"}},"
                                + "\"before\":\"old\",\"after\":\"new\",\"state\":\"open\"}}";
            var lapsedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:01Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"state\":\"lapsed\"}}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat")) {
                    response.json(200, lapsedCalled.get() ? lapsedChat : openChat);
                } else if (path.endsWith("/proposal/accept")) {
                    lapsedCalled.set(true);
                    response.json(200, lapsedChat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\nq\n");
            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode, out.toString()),
                                () -> assertTrue(lapsedCalled.get()),
                                () -> assertTrue(out.toString().contains(
                                                                        subject + " left the time for a revision; the proposal no longer applies."),
                                                    out.toString()));
        }

        @Test
        @DisplayName("changed_since conflict prints versioned finding and drops to r) reject only")
        void changedSinceConflictPrintsFindingAndOffersRejectOnly() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var version = Generators.integers(2, 9).next();
            var acceptCount = new AtomicInteger();
            var rejected = new AtomicBoolean();
            var openChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":["
                                + "{\"key\":\"chat.knows.version\",\"args\":{\"version\":" + version + "}}],"
                                + "\"as_of\":\"2026-10-16T10:00:00Z\"},\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"applies\":{\"key\":\"chat.applies.after_task\",\"args\":{\"task_id\":\"TASK-4\"}},"
                                + "\"before\":\"old\",\"after\":\"new\",\"state\":\"open\"}}";
            var rejectedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:01Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"state\":\"rejected\"}}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat")) {
                    response.json(200, rejected.get() ? rejectedChat : openChat);
                } else if (path.equals("/api/v1/plans/" + subject + "/process")) {
                    response.json(200, "{\"plan_id\":\"" + subject + "\",\"instance_version\":" + version
                                        + ",\"root_groups\":[],\"phases\":[]}");
                } else if (path.endsWith("/proposal/accept")) {
                    acceptCount.incrementAndGet();
                    response.json(409, "{\"error\":\"conflict\",\"message\":\"chat.finding.changed_since\"}");
                } else if (path.endsWith("/proposal/reject")) {
                    rejected.set(true);
                    response.json(200, rejectedChat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\n\nr\nq\n");
            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode, out.toString()),
                                () -> assertEquals(1, acceptCount.get(),
                                                    "Enter after changed_since must not retry accept"),
                                () -> assertTrue(rejected.get()),
                                () -> assertTrue(out.toString().contains(
                                                                        "not applied: " + subject + " changed since (version " + version + ")"),
                                                    out.toString()),
                                () -> assertTrue(out.toString().contains("r) reject"), out.toString()));
        }

        @Test
        @DisplayName("already_queued prints finding, re-offers Accept?, and succeeds when queued revision clears unapplied")
        void alreadyQueuedClearedUnappliedReoffersAcceptAndSucceeds() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var acceptAttempts = new AtomicInteger();
            var openChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"applies\":{\"key\":\"chat.applies.after_task\",\"args\":{\"task_id\":\"TASK-4\"}},"
                                + "\"before\":\"old\",\"after\":\"new\",\"state\":\"open\"}}";
            var acceptedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:01Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"applies\":{\"key\":\"chat.applies.after_task\",\"args\":{\"task_id\":\"TASK-4\"}},"
                                + "\"state\":\"accepted\"}}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat")) {
                    response.json(200, acceptAttempts.get() > 1 ? acceptedChat : openChat);
                } else if (path.endsWith("/proposal/accept")) {
                    if (acceptAttempts.incrementAndGet() == 1) {
                        response.json(409, "{\"error\":\"conflict\",\"message\":\"chat.finding.already_queued\"}");
                    } else {
                        response.json(200, acceptedChat);
                    }
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\n\nq\n");
            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode, out.toString()),
                                () -> assertEquals(2, acceptAttempts.get()),
                                () -> assertTrue(out.toString().contains(
                                                                        "not applied: a revision of " + subject + " is already queued"),
                                                    out.toString()),
                                () -> assertTrue(out.toString().contains("accepted: applies after the current task"),
                                                    out.toString()));
        }

        @Test
        @DisplayName("already_queued followed by queued revision applying transitions to changed_since and reject only")
        void alreadyQueuedAppliedTransitionsToChangedSince() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var version = Generators.integers(3, 8).next();
            var acceptAttempts = new AtomicInteger();
            var rejected = new AtomicBoolean();
            var openChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"applies\":{\"key\":\"chat.applies.on_start\",\"args\":{\"plan\":\"" + subject + "\"}},"
                                + "\"before\":\"old\",\"after\":\"new\",\"state\":\"open\"}}";
            var rejectedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:01Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"state\":\"rejected\"}}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat")) {
                    response.json(200, rejected.get() ? rejectedChat : openChat);
                } else if (path.equals("/api/v1/plans/" + subject + "/process")) {
                    response.json(200, "{\"plan_id\":\"" + subject + "\",\"instance_version\":" + version
                                        + ",\"root_groups\":[],\"phases\":[]}");
                } else if (path.endsWith("/proposal/accept")) {
                    if (acceptAttempts.incrementAndGet() == 1) {
                        response.json(409, "{\"error\":\"conflict\",\"message\":\"chat.finding.already_queued\"}");
                    } else {
                        response.json(409, "{\"error\":\"conflict\",\"message\":\"chat.finding.changed_since\"}");
                    }
                } else if (path.endsWith("/proposal/reject")) {
                    rejected.set(true);
                    response.json(200, rejectedChat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\n\nr\nq\n");
            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode, out.toString()),
                                () -> assertEquals(2, acceptAttempts.get()),
                                () -> assertTrue(rejected.get()),
                                () -> assertTrue(out.toString().contains("is already queued"), out.toString()),
                                () -> assertTrue(out.toString().contains(
                                                                        "not applied: " + subject + " changed since (version " + version + ")"),
                                                    out.toString()));
        }

        @Test
        @DisplayName("accepted revision applied later prints applied notice with new plan version")
        void acceptedProposalAppliedPrintsAppliedMessage() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var version = Generators.integers(2, 9).next();
            var turnPosted = new AtomicBoolean();
            var openChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"applies\":{\"key\":\"chat.applies.on_start\",\"args\":{\"plan\":\"" + subject + "\"}},"
                                + "\"before\":\"old\",\"after\":\"new\",\"state\":\"open\"}}";
            var acceptedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:01Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"applies\":{\"key\":\"chat.applies.on_start\",\"args\":{\"plan\":\"" + subject + "\"}},"
                                + "\"state\":\"accepted\"}}";
            var appliedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[{\"key\":\"chat.knows.version\",\"args\":{\"version\":" + version + "}}],"
                                + "\"as_of\":\"2026-10-16T10:00:02Z\"},"
                                + "\"turns\":[{\"turn_id\":\"T-4\",\"kind\":\"message\",\"author\":\"operator\","
                                + "\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,\"text\":\"ok\",\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:02Z\"},"
                                + "{\"turn_id\":\"T-5\",\"kind\":\"message\",\"author\":\"replan\","
                                + "\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,\"text\":\"noted\",\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:03Z\"}],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add fallback\",\"state\":\"applied\"}}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat")) {
                    response.json(200, turnPosted.get() ? appliedChat : openChat);
                } else if (path.endsWith("/proposal/accept")) {
                    response.json(200, acceptedChat);
                } else if (path.endsWith("/chat/turns")) {
                    turnPosted.set(true);
                    response.json(202, "{\"turn_id\":\"T-4\"}");
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\nok\n\nq\n");
            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode, out.toString()),
                                () -> assertTrue(out.toString().contains("applies when the plan starts again"),
                                                    out.toString()),
                                () -> assertTrue(out.toString().contains(
                                                                        subject + " changed; the plan's version becomes " + version),
                                                    out.toString()));
        }

        @Test
        @DisplayName("ended work accept prints control.chat.follow_up.opened with resolved project and leaves without ending chat")
        void endedWorkAcceptPrintsFollowUpOpenedAndLeavesWithoutEnding() throws Exception {
            var project = "proj-" + Generators.letterStrings(4, 7).next().toLowerCase();
            var subject = "ended-" + Generators.letterStrings(4, 7).next().toLowerCase();

            var accepted = acceptEndedFollowUp(project, subject, null);

            assertAll(
                                () -> assertEquals(0, accepted.exitCode(), accepted.rendered()),
                                () -> assertTrue(accepted.rendered().contains(
                                                                        "A new plan is being started in " + project + " with this description; go on with its sources."),
                                                    accepted.rendered()),
                                () -> assertTrue(accepted.rendered().contains("Left the chat; it stays with " + subject + "."),
                                                    accepted.rendered()),
                                () -> assertTrue(accepted.requests().stream().noneMatch(
                                                                        req -> req.target().endsWith("/chat/end")),
                                                    accepted.requests().toString()));
        }

        @Test
        @DisplayName("an applied follow-up that names its entry prints the entry's id beside the opened line (PLAN-24 D8)")
        void appliedFollowUpNamesItsEntry() throws Exception {
            var project = "proj-" + Generators.letterStrings(4, 7).next().toLowerCase();
            var subject = "ended-" + Generators.letterStrings(4, 7).next().toLowerCase();
            var entry = "ent-" + Generators.letterStrings(6, 8).next().toLowerCase();

            var accepted = acceptEndedFollowUp(project, subject, entry);

            assertAll(
                                () -> assertEquals(0, accepted.exitCode(), accepted.rendered()),
                                () -> assertTrue(accepted.rendered().contains("A new plan is being started in " + project
                                                    + " with this description, as entry " + entry
                                                    + "; go on with its sources."), accepted.rendered()));
        }

        @Test
        @DisplayName("an applied follow-up names its entry also where the project of the ended work is not found")
        void appliedFollowUpNamesItsEntryWithoutAProject() throws Exception {
            var subject = "ended-" + Generators.letterStrings(4, 7).next().toLowerCase();
            var entry = "ent-" + Generators.letterStrings(6, 8).next().toLowerCase();

            var accepted = acceptEndedFollowUp(null, subject, entry);

            assertAll(
                                () -> assertEquals(0, accepted.exitCode(), accepted.rendered()),
                                () -> assertTrue(accepted.rendered().contains("A new plan is being started with this "
                                                                        + "description, as entry " + entry + "; go on with its sources."),
                                                    accepted.rendered()));
        }

        private record AcceptedFollowUp(int exitCode, String rendered, List<FakeRuntimeServer.Request> requests) {
        }

        private AcceptedFollowUp acceptEndedFollowUp(@Nullable String project, String subject, @Nullable String entry)
                            throws Exception {
            var endedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"archive\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"follow_up\","
                                + "\"summary\":\"Follow-up plan\",\"after\":\"Next try\",\"state\":\"open\"}}";
            var appliedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"archive\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:01Z\"},"
                                + "\"turns\":[],"
                                + "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"follow_up\","
                                + "\"summary\":\"Follow-up plan\",\"after\":\"Next try\",\"state\":\"applied\""
                                + (entry == null ? "" : ",\"entry_id\":\"" + entry + "\"") + "}}";
            var server = fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat")) {
                    response.json(200, endedChat);
                } else if (path.endsWith("/proposal/accept")) {
                    response.json(200, appliedChat);
                } else if ("/api/v1/projects".equals(path) && project == null) {
                    response.json(200, "{\"projects\":[],\"favourites\":[]}");
                } else if ("/api/v1/projects".equals(path)) {
                    response.json(200, "{\"projects\":[{\"project_id\":\"" + project + "\","
                                        + "\"state\":\"ready\",\"favourite\":false}],\"favourites\":[]}");
                } else if (path.equals("/api/v1/projects/" + project + "/ended?page=1")) {
                    response.json(200, "{\"project_id\":\"" + project + "\",\"items\":[{\"id\":\"" + subject
                                        + "\",\"kind\":\"plan\",\"title\":\"" + subject
                                        + "\",\"outcome\":\"cancelled\",\"ended_at\":\"2026-10-16T09:00:00Z\"}],"
                                        + "\"has_older\":false}");
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\n");
            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, true, false);

            return new AcceptedFollowUp(exitCode, out.toString(), server.requests());
        }

        @Test
        @DisplayName("plan in sanity-check on MockRuntime is outside revision window and lapses on accept")
        void sanityCheckOutsideRevisionWindowLapsesOnMockRuntime() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var env = new HashMap<>(runtime.environment());
                env.put("LANG", "en_US.UTF-8");
                var self = ProcessHandle.current();
                Files.writeString(runtime.paths().runtimeRecord(),
                                    "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                                                        + self.info().startInstant().orElseThrow() + "\"}");
                var mockContext = new OperatorContext(env, Files.createTempDirectory("pm-wd4-mock"), true,
                                    ClientEnvironment.capture(env), virtual::terminal, null);
                var broadcast = mockContext.runtime(true).send(HttpRequest.json(
                                    "POST", "/mock/broadcast",
                                    "{\"event\":\"phase.changed\",\"data\":{\"plan_id\":\"fix-relay\",\"phase\":\"sanity-check\"}}"));
                assertEquals(200, broadcast.status(), broadcast.bodyText());
                var out = new StringWriter();
                virtual.alsoWriteTo(out);
                virtual.type("q\n");
                int exitCode = WorkChatDialogue.run(mockContext, new PrintWriter(out),
                                    "plan", "fix-relay", false, false);

                assertAll(
                                    () -> assertEquals(0, exitCode, out.toString()),
                                    () -> assertFalse(out.toString().contains("[Enter] accept"), out.toString()),
                                    () -> assertTrue(out.toString().contains(
                                                                            "fix-relay left the time for a revision; the proposal no longer applies."),
                                                        out.toString()));
            }
        }

        @Test
        @DisplayName("ended epic accept resolves project via epic endpoint and handles reject-only help and new")
        void endedEpicAndRejectOnlyBranches() throws Exception {
            var epic = "epic-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var project = "proj-" + Generators.letterStrings(4, 6).next().toLowerCase();
            var refusedChat = archiveProposalChat(epic, "refused", true);
            var openArchiveChat = archiveProposalChat(epic, "open", false);
            var acceptedArchiveChat = archiveProposalChat(epic, "accepted", false);
            var plan = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.equals("/api/v1/epics/" + epic + "/chat")) {
                    response.json(200, "POST".equals(request.method()) ? openArchiveChat : refusedChat);
                } else if (path.equals("/api/v1/epics/" + epic + "/chat/proposal/accept")) {
                    response.json(200, acceptedArchiveChat);
                } else if (path.equals("/api/v1/epics/" + epic)) {
                    response.json(200, "{\"epic_id\":\"" + epic + "\",\"project_id\":\"" + project
                                        + "\",\"display_name\":\"" + project + "\",\"state\":\"running\","
                                        + "\"auto_start\":true,\"overlap_max_files\":0,\"scope\":2,"
                                        + "\"running\":0,\"workstreams\":[]}");
                } else if ("/api/v1/projects".equals(path)) {
                    response.json(200, "{\"projects\":[{\"project_id\":\"" + project
                                        + "\",\"state\":\"ready\",\"favourite\":false}],\"favourites\":[]}");
                } else if (path.equals("/api/v1/projects/" + project + "/ended?page=1")) {
                    response.json(200, "{\"project_id\":\"" + project + "\",\"items\":[{\"id\":\"other\","
                                        + "\"kind\":\"plan\",\"title\":\"other\",\"outcome\":\"done\","
                                        + "\"ended_at\":\"2026-10-16T08:00:00Z\"}],\"has_older\":true}");
                } else if (path.equals("/api/v1/projects/" + project + "/ended?page=2")) {
                    response.json(200, "{\"project_id\":\"" + project + "\",\"items\":[{\"id\":\"" + plan
                                        + "\",\"kind\":\"plan\",\"title\":\"" + plan + "\",\"outcome\":\"cancelled\","
                                        + "\"ended_at\":\"2026-10-16T09:00:00Z\"}],\"has_older\":false}");
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\n");
            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "epic", epic, true, false);
            var client = new WorkActionsClient(context);
            var pagedProject = client.endedProject("plan", plan);
            var rendered = new StringWriter();
            WorkChatDialogue.render(context, new PrintWriter(rendered),
                                ChatResource.fromJson(openArchiveChat));

            assertAll(
                                () -> assertEquals(0, exitCode, out.toString()),
                                () -> assertTrue(out.toString().contains(
                                                                        "A new plan is being started in " + project + " with this description"),
                                                    out.toString()),
                                () -> assertEquals(project, pagedProject),
                                () -> assertTrue(rendered.toString().contains("Proposed follow-up plan"),
                                                    rendered.toString()));
        }

        @Test
        @DisplayName("reject-only answers ?, unoffered keys, and new before rejecting; confirm new handles invalid input")
        void rejectOnlyAndConfirmNewInvalidInputs() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var rejected = new AtomicBoolean();
            var refusedChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[],\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\","
                                + "\"kind\":\"revision\",\"summary\":\"Next\",\"state\":\"refused\","
                                + "\"finding\":{\"key\":\"chat.finding.check_failed\",\"args\":{\"reason\":\"no\"}}}}";
            var openChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:01Z\"},"
                                + "\"turns\":[]}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/proposal/reject")) {
                    rejected.set(true);
                    response.json(200, openChat);
                } else if (path.endsWith("/chat")) {
                    response.json(200, refusedChat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "?\nbogus\nnew\nbad\nn\nr\nq\n");
            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode, out.toString()),
                                () -> assertTrue(rejected.get(), out.toString()),
                                () -> assertTrue(out.toString().contains("Start a new chat?"), out.toString()));
        }

        @Test
        @DisplayName("overtaken changed_since stays reject-only after declined new, and omits version 1 placeholder")
        void overtakenStaysRejectOnlyAfterDeclinedNew() throws Exception {
            var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
            var acceptCalls = new AtomicInteger();
            var rejectCalled = new AtomicBoolean();
            var openChat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[{\"key\":\"chat.knows.version\","
                                + "\"args\":{\"version\":7}}],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[],\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\","
                                + "\"kind\":\"revision\",\"summary\":\"Edit\",\"state\":\"open\"}}";
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/proposal/accept")) {
                    acceptCalls.incrementAndGet();
                    response.json(409, "{\"error\":\"conflict\",\"message\":\"chat.finding.changed_since\"}");
                } else if (path.endsWith("/proposal/reject")) {
                    rejectCalled.set(true);
                    response.json(200, openChat.replace(",\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\","
                                        + "\"kind\":\"revision\",\"summary\":\"Edit\",\"state\":\"open\"}", ""));
                } else if (path.endsWith("/process")) {
                    response.json(200, "{\"plan_id\":\"" + subject + "\",\"project_id\":\"proj-real\"}");
                } else if (path.endsWith("/chat")) {
                    response.json(200, openChat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\nnew\nn\nr\nq\n");
            int exitCode = WorkChatDialogue.run(context, new PrintWriter(out), "plan", subject, false, false);

            assertAll(
                                () -> assertEquals(0, exitCode, out.toString()),
                                () -> assertEquals(1, acceptCalls.get(), "declining new must stay reject-only"),
                                () -> assertTrue(rejectCalled.get(), out.toString()),
                                () -> assertTrue(out.toString().contains("version 7"), out.toString()));
        }

        private static String archiveProposalChat(String epic, String state, boolean withFinding) {

            var finding = withFinding
                                ? ",\"finding\":{\"key\":\"chat.finding.check_failed\",\"args\":{\"reason\":\"no\"}}"
                                : "";
            return "{\"id\":\"C-1\",\"subject\":{\"kind\":\"epic\",\"id\":\"" + epic
                                + "\"},\"role\":{\"name\":\"plan-orchestrator\",\"model\":\"sonnet\"},\"scope\":\"archive\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[],\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\","
                                + "\"kind\":\"follow_up\",\"summary\":\"Next\",\"applies\":{\"key\":\"chat.applies.on_start\","
                                + "\"args\":{\"kind\":\"plan\",\"subject\":\"next\"}},\"before\":\"a\",\"after\":\"b\","
                                + "\"state\":\"" + state + "\"" + finding + "}}";
        }
    }

    @Nested
    @DisplayName("what the role knows, the starters, older turns, reserved lines (D1)")
    class KnowsStartersOlderAndReservedLines {

        private static final String KNOWS = "[{\"key\":\"chat.knows.description\",\"args\":{}},"
                            + "{\"key\":\"chat.knows.tasks\",\"args\":{\"count\":17}},"
                            + "{\"key\":\"chat.knows.phase\",\"args\":{\"phase\":\"execute\"}},"
                            + "{\"key\":\"chat.knows.version\",\"args\":{\"version\":7}}]";

        @Test
        @DisplayName("prints the knows line under the head at open")
        void knowsLineAtOpen() throws Exception {
            var subject = "fix-relay";
            var chat = chatJson(subject, "plan", KNOWS, "2026-10-16T10:42:00Z", "");
            fixture.start((request, response) -> {
                if (request.target().endsWith("/chat")) {
                    response.json(200, chat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                term.type("q\n");
                term.endOfInput();
                int exitCode = WorkChatDialogue.run(fixed, new PrintWriter(out), "plan", subject, false, false);
                assertEquals(0, exitCode, out.toString());
            }
            assertTrue(out.toString().contains(
                                                    "replan knows: the description, 17 tasks, phase execute, version 7 \u00b7 as of 10:42"),
                                out.toString());
        }

        @Test
        @DisplayName("reprints the knows line above a reply when what it names changed")
        void knowsLineReprintedWhenChanged() throws Exception {
            var subject = "fix-relay";
            var turnPosted = new CountDownLatch(1);
            var done = new CountDownLatch(1);
            var chat = chatJson(subject, "plan", KNOWS, "2026-10-16T10:42:00Z", "");
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.equals("/api/v1/plans/" + subject + "/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", eventData("chat.turn.started", subject, Map.of(
                                            "chat_id", "C-1", "turn_id", "T-2", "kind", "message",
                                            "author", "replan", "format", "markdown", "untrusted", false,
                                            "model", "sonnet",
                                            "context", Map.of("knows", List.of(
                                                                                    Map.of("key", "chat.knows.version", "args", Map.of("version", 8)),
                                                                                    Map.of("key", "chat.knows.phase", "args", Map.of("phase", "finalize"))),
                                                                "as_of", "2026-10-16T10:50:00Z"))));
                        stream.send("chat.turn.delta", eventData("chat.turn.delta", subject, Map.of(
                                            "chat_id", "C-1", "turn_id", "T-2", "text", "All recorded.\n")));
                        stream.send("chat.turn.completed", eventData("chat.turn.completed", subject, Map.of(
                                            "chat_id", "C-1", "turn_id", "T-2", "kind", "message",
                                            "status", "complete", "untrusted", false, "text", "All recorded.",
                                            "refs", List.of(), "lines", List.of())));
                        done.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.equals("/api/v1/plans/" + subject + "/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    turnPosted.countDown();
                } else if (path.equals("/api/v1/plans/" + subject + "/chat")) {
                    response.json(200, chat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            var exitRef = new AtomicInteger(-1);
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        exitRef.set(WorkChatDialogue.run(fixed, writer, "plan", subject, false, false));
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    } finally {
                        done.countDown();
                    }
                });
                term.type("hello\n\n");
                assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                awaitScreenContains(term, "finalize", "All recorded.");
                var screen = screenText(term);
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
                var text = out.toString();
                assertAll(
                                    () -> assertEquals(0, exitRef.get(), text),
                                    () -> assertTrue(screen.contains(
                                                                            "replan knows: version 8, phase finalize \u00b7 as of 10:50"),
                                                        screen),
                                    () -> assertTrue(screen.indexOf("replan knows: version 8, phase finalize")
                                                        < screen.indexOf("All recorded."), screen));
            }
        }

        @Test
        @DisplayName("a starter's number prefills the line editor and sends nothing until Enter")
        void starterNumberPrefillsWithoutSending() throws Exception {
            var subject = "fix-relay";
            var sent = new CopyOnWriteArrayList<String>();
            var posted = new AtomicBoolean();
            var emptyChat = chatJson(subject, "plan", KNOWS, "2026-10-16T10:42:00Z", "");
            var repliedChat = chatJson(subject, "plan", KNOWS, "2026-10-16T10:42:00Z",
                                chatTurnJson("T-1", "operator", "asked", "2026-10-16T10:41:00Z") + ","
                                                    + chatTurnJson("T-2", "replan", "answered", "2026-10-16T10:41:01Z"));
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat/turns")) {
                    var parsed = JsonTree.parse(request.bodyText());
                    if (parsed instanceof Map<?, ?> map && map.get("text") instanceof String text) {
                        sent.add(text);
                    }
                    posted.set(true);
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                } else if (path.endsWith("/chat")) {
                    response.json(200, posted.get() ? repliedChat : emptyChat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                term.type("1\n\n\n");
                term.endOfInput();
                int exitCode = WorkChatDialogue.run(fixed, new PrintWriter(out), "plan", subject, false, false);
                assertEquals(0, exitCode, out.toString());
            }
            assertAll(
                                () -> assertEquals(List.of("What is the riskiest open task?"), sent, out.toString()),
                                () -> assertTrue(out.toString().contains("Ask replan about the whole plan."),
                                                    out.toString()),
                                () -> assertTrue(out.toString().contains("1) What is the riskiest open task?"),
                                                    out.toString()));
        }

        @Test
        @DisplayName("older prints the page before until the beginning of the chat")
        void olderPagesToTheBeginning() throws Exception {
            var subject = "fix-relay";
            var olderRequests = new AtomicInteger();
            var newest = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":" + KNOWS
                                + ",\"as_of\":\"2026-10-16T10:42:00Z\"},\"turns\":["
                                + chatTurnJson("T-3", "operator", "newest", "2026-10-16T10:40:00Z")
                                + "],\"before\":\"T-3\"}";
            var olderPage = chatJson(subject, "plan", KNOWS, "2026-10-16T10:42:00Z",
                                chatTurnJson("T-1", "operator", "oldest", "2026-10-16T09:00:00Z"));
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.contains("/chat?before=T-3")) {
                    olderRequests.incrementAndGet();
                    response.json(200, olderPage);
                } else if (path.endsWith("/chat")) {
                    response.json(200, newest);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                term.type("older\nolder\nq\n");
                term.endOfInput();
                int exitCode = WorkChatDialogue.run(fixed, new PrintWriter(out), "plan", subject, false, false);
                assertEquals(0, exitCode, out.toString());
            }
            assertAll(
                                () -> assertEquals(1, olderRequests.get(), out.toString()),
                                () -> assertTrue(out.toString().contains("oldest"), out.toString()),
                                () -> assertTrue(out.toString().contains("This is the beginning of the chat."),
                                                    out.toString()));
        }

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"older now", " changes"})
        @DisplayName("older now and a space-led reserved word are messages")
        void reservedWordsAsMessages(String typed) throws Exception {
            var subject = "fix-relay";
            var sent = new CopyOnWriteArrayList<String>();
            var chat = chatJson(subject, "plan", KNOWS, "2026-10-16T10:42:00Z",
                                chatTurnJson("T-1", "operator", "earlier", "2026-10-16T10:41:00Z") + ","
                                                    + chatTurnJson("T-2", "replan", "answered", "2026-10-16T10:41:01Z"));
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat/turns")) {
                    var parsed = JsonTree.parse(request.bodyText());
                    if (parsed instanceof Map<?, ?> map && map.get("text") instanceof String text) {
                        sent.add(text);
                    }
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                } else if (path.endsWith("/chat")) {
                    response.json(200, chat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                term.type(typed + "\n\nq\n");
                term.endOfInput();
                int exitCode = WorkChatDialogue.run(fixed, new PrintWriter(out), "plan", subject, false, false);
                assertEquals(0, exitCode, out.toString());
            }
            var expected = typed.startsWith(" ") ? typed.substring(1) : typed;
            assertEquals(List.of(expected), sent, out.toString());
        }

        private OperatorContext fixedContext(VirtualScreenTerminal term) {
            var env = new HashMap<>(fixture.environment());
            env.put("LANG", "en_US.UTF-8");
            return new OperatorContext(env, fixture.base().getParent(), true,
                                ClientEnvironment.capture(env), term::terminal, null,
                                Clock.fixed(Instant.parse("2026-10-16T10:43:00Z"),
                                                    ZoneOffset.UTC));
        }

        private static String chatJson(String subject, String kind, String knows, String asOf, String turns) {
            return "{\"id\":\"C-1\",\"subject\":{\"kind\":\"" + kind + "\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":" + knows + ",\"as_of\":\"" + asOf + "\"},"
                                + "\"turns\":[" + turns + "]}";
        }

        private static String eventData(String eventName, String subjectId, Map<String, Object> payload) {
            var map = new LinkedHashMap<String, Object>();
            map.put("event", eventName);
            map.put("at", "2026-10-16T10:50:01Z");
            map.put("scope", Map.of("kind", "plan", "id", subjectId));
            map.putAll(payload);
            return JsonTree.write(map);
        }

        private static String screenText(VirtualScreenTerminal term) {
            return String.join("\n", term.screen().lines());
        }

        private static void awaitScreenContains(VirtualScreenTerminal term, String... expected)
                            throws InterruptedException {
            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (System.nanoTime() < deadline) {
                var screen = screenText(term);
                if (Arrays.stream(expected).allMatch(screen::contains)) {
                    return;
                }
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
            }
            assertTrue(Arrays.stream(expected).allMatch(screenText(term)::contains), screenText(term));
        }
    }

    @Nested
    @DisplayName("status lines and o (D2)")
    @Timeout(30)
    class StatusLinesAndOpen {

        /** The open decisions of other scopes, by the path they are read at. */
        private final Map<String, String> sideBodies = new LinkedHashMap<>();

        /** How many scope ids the test has taken. */
        private int scopes;

        private static final String ENVELOPE = "{\"id\":\"Q-007\",\"revision\":1,\"title\":\"Keep the API?\","
                            + "\"subject\":\"plan fix-relay\",\"scope\":\"PLAN\",\"askingPhase\":\"execute\","
                            + "\"askingRole\":\"replan\",\"blocks\":\"plan\",\"reversibility\":\"reversible\","
                            + "\"parts\":[]}";

        @Test
        @DisplayName("a decision named by a reply gets its status line, no act, and o opens it")
        void decisionStatusLineAndOpen() throws Exception {
            var outcome = runWithReply("{\"kind\":\"decision\",\"id\":\"Q-007\"}", ENVELOPE,
                                "/api/v1/plans/fix-relay/decisions/Q-007", "o\n");
            assertAll(
                                () -> assertTrue(outcome.text().contains(
                                                    "\u25c6 Q-007 \u00b7 open \u00b7 blocks the plan"), outcome.text()),
                                () -> assertTrue(outcome.text().contains("o) open it"), outcome.text()),
                                () -> assertEquals(new WorkChatDialogue.OpenTarget("decision", "fix-relay/Q-007", null),
                                                    outcome.target()),
                                () -> assertTrue(outcome.text().contains("Left the chat; it stays with fix-relay."),
                                                    outcome.text()));
        }

        @ParameterizedTest(name = "of the chat''s plan: {0}")
        @ValueSource(booleans = {true, false})
        @DisplayName("an id alone is the one of the chat's plan, an address names its own scope")
        void decisionOfTheNamedScope(boolean ofTheChat) throws Exception {
            var id = questionId();
            var own = openDecision("plans", scopeId(), id, "plan");
            var other = openDecision("plans", scopeId(), id, "nothing");
            var ref = ofTheChat ? id : other;

            var outcome = runNaming("plan", scopeOf(own), ref, "o\n");

            var line = "\u25c6 " + ref + " \u00b7 open \u00b7 " + (ofTheChat ? "blocks the plan" : "blocks nothing");
            assertAll(
                                () -> assertTrue(outcome.text().contains(line), outcome.text()),
                                () -> assertEquals(new WorkChatDialogue.OpenTarget("decision", ofTheChat ? own : other, null),
                                                    outcome.target()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"epic, epics", "entry, entries", "plan-decision, plans"})
        @DisplayName("an id alone in the chat of an epic, an entry or a decision is one of that scope")
        void decisionOfTheChatsScope(String kind, String route) throws Exception {
            var id = questionId();
            var asked = openDecision(route, scopeId(), id, "nothing");
            var subject = "plan-decision".equals(kind) ? scopeOf(asked) + "/" + questionId() : scopeOf(asked);

            var outcome = runNaming(kind, subject, id, "o\n");

            assertAll(
                                () -> assertTrue(outcome.text().contains("\u25c6 " + id + " \u00b7 open \u00b7 blocks nothing"),
                                                    outcome.text()),
                                () -> assertEquals(new WorkChatDialogue.OpenTarget("decision", asked, null), outcome.target()));
        }

        @ParameterizedTest(name = "named by its address: {0}")
        @ValueSource(booleans = {true, false})
        @DisplayName("o takes the id alone and the address, however the line named the decision")
        void openByEitherForm(boolean namedByAddress) throws Exception {
            var id = questionId();
            var asked = openDecision("plans", scopeId(), id, "plan");

            var outcome = runNaming("plan", scopeOf(asked), namedByAddress ? asked : id,
                                "o " + (namedByAddress ? id : asked) + "\n");

            assertEquals(new WorkChatDialogue.OpenTarget("decision", asked, null), outcome.target(), outcome.text());
        }

        @Test
        @DisplayName("an id alone that only another scope has open is never shown as that one")
        void decisionOfAnotherScopeOnly() throws Exception {
            var id = questionId();
            var plan = scopeId();
            openDecision("plans", scopeId(), id, "plan");

            var outcome = runNaming("plan", plan, id, "o\n");

            assertAll(
                                () -> assertTrue(outcome.text().contains("\u25c6 " + id + " \u00b7 open"), outcome.text()),
                                () -> assertFalse(outcome.text().contains("blocks the plan"), outcome.text()),
                                () -> assertEquals(new WorkChatDialogue.OpenTarget("decision", plan + "/" + id, null),
                                                    outcome.target()));
        }

        private static String questionId() {
            return "Q-" + Generators.integers(100, 999).next();
        }

        /** A scope id of its own: each is longer than the one before it. */
        private String scopeId() {
            scopes++;
            return Generators.letterStrings(4, 8).next() + "-x".repeat(scopes);
        }

        /** Has a scope ask a decision, and answers its address. */
        private String openDecision(String route, String scope, String id, String blocks) {
            sideBodies.put("/api/v1/" + route + "/" + scope + "/decisions/" + id, ENVELOPE.replace("Q-007", id)
                                .replace("\"blocks\":\"plan\"", "\"blocks\":\"" + blocks + "\""));
            return scope + "/" + id;
        }

        private static String scopeOf(String address) {
            return address.substring(0, address.indexOf('/'));
        }

        private Run runNaming(String kind, String subject, String ref, String after) throws Exception {
            return runWithReply(kind, subject, "{\"kind\":\"decision\",\"id\":\"" + ref + "\"}", ENVELOPE,
                                "/api/v1/plans/fix-relay/decisions/Q-007", after);
        }

        @Test
        @DisplayName("a hold named by a reply gets its status line and o opens its dialogue")
        void holdStatusLineAndOpen() throws Exception {
            var outcome = runWithReply("{\"kind\":\"hold\",\"id\":\"H-1\"}", "",
                                "/api/v1/plans/fix-relay/holds",
                                "o\n");
            assertAll(
                                () -> assertTrue(outcome.text().contains("\u2016 H-1"), outcome.text()),
                                () -> assertTrue(outcome.text().contains("o) open it"), outcome.text()),
                                () -> assertEquals(new WorkChatDialogue.OpenTarget("hold", "fix-relay", "H-1"),
                                                    outcome.target()));
        }

        @Test
        @DisplayName("an act the role names prints its command and never runs it")
        void actStatusLinePrintsCommandOnly() throws Exception {
            var outcome = runWithReply(
                                "{\"kind\":\"act\",\"act\":\"pause\",\"subject\":{\"kind\":\"plan\",\"id\":\"fix-relay\"}}",
                                "", "/api/v1/plans/fix-relay/holds", "o\n");
            assertAll(
                                () -> assertTrue(outcome.text().contains(
                                                    "\u2016 Pause fix-relay \u2014 in the acts of fix-relay"), outcome.text()),
                                () -> assertTrue(outcome.text().contains("plan pause fix-relay"), outcome.text()),
                                () -> assertEquals(new WorkChatDialogue.OpenTarget("plan", "fix-relay", null),
                                                    outcome.target()));
        }

        @Test
        @DisplayName("o with no status line printed says so and the chat stays open")
        void openWithoutStatusLine() throws Exception {
            var subject = "fix-relay";
            var chat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            fixture.start((request, response) -> {
                if (request.target().endsWith("/chat")) {
                    response.json(200, chat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            WorkChatDialogue.Outcome outcome;
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                term.type("o\nq\n");
                term.endOfInput();
                outcome = WorkChatDialogue.runDetailed(fixed, new PrintWriter(out), "plan", subject, false, false);
            }
            var text = out.toString();
            assertAll(
                                () -> assertEquals(0, outcome.exitCode(), text),
                                () -> assertNull(outcome.openTarget()),
                                () -> assertTrue(text.contains("No status line to open."), text),
                                () -> assertEquals(1, occurrences(text, "Left the chat"), text));
        }

        @Test
        @DisplayName("a message that only begins with o is a message, never o <id>")
        void openIdDoesNotSwallowAMessage() throws Exception {
            var outcome = runWithReply("{\"kind\":\"decision\",\"id\":\"Q-007\"}", ENVELOPE,
                                "/api/v1/plans/fix-relay/decisions/Q-007", "o well, what about it\n\nq\n");
            assertAll(
                                () -> assertNull(outcome.target(), outcome.text()),
                                () -> assertFalse(outcome.text().contains("No status line to open."),
                                                    outcome.text()));
        }

        @Test
        @DisplayName("o hands the plan view to the operator's command factory, not a bare dialogue")
        void planViewHandsOffThroughTheCommandFactory() throws Exception {
            var process = """
                                {"plan_id": "fix-relay", "title": "Fix Relay Transport",
                                 "project": {"project_id": "pm-mcp-clients", "display_name": "pm-mcp-clients"},
                                 "current_phase": "execute", "phase_state": "running", "duration_seconds": 60,
                                 "needs_operator": false,
                                 "tokens_so_far": {"total": 0, "input": 0, "output": 0, "floor": true,
                                   "tasks_total": 0, "tasks_measured": 0, "none_yet": true, "not_measured": false},
                                 "nodes": [], "current_position_path": []}
                                """;
            fixture.start((request, response) -> {
                if (request.target().endsWith("/process")) {
                    response.json(200, process);
                } else {
                    response.send(404, null, "");
                }
            });
            // A non-interactive context prints the plan instead of opening the full-screen view, which
            // would wait for a key that no one types; the hand-off itself is what this test proves.
            var env = new HashMap<>(fixture.environment());
            env.put("LANG", "en_US.UTF-8");
            var printing = new OperatorContext(env, fixture.base().getParent(), false,
                                ClientEnvironment.capture(env), virtual::terminal, null);
            var out = new StringWriter();
            virtual.alsoWriteTo(out);
            ActionSupport.open(printing, new PrintWriter(out), virtual.terminal(),
                                new WorkChatDialogue.OpenTarget("plan", "fix-relay", null));
            assertTrue(out.toString().contains("fix-relay"), out.toString());
        }

        @Test
        @DisplayName("a streamed reply's references get their status line from the completion")
        void streamedReplyGetsItsStatusLine() throws Exception {
            var subject = "fix-relay";
            var turnPosted = new CountDownLatch(1);
            var done = new CountDownLatch(1);
            var chat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            fixture.start(OpenDecisions.listing((request, response) -> {
                var path = request.target();
                if (path.equals("/api/v1/plans/" + subject + "/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", eventData("chat.turn.started", subject, Map.of(
                                            "chat_id", "C-1", "turn_id", "T-2", "kind", "message", "author", "replan",
                                            "format", "plain", "untrusted", false, "model", "sonnet",
                                            "context", Map.of("knows", List.of(), "as_of", "2026-10-16T10:00:00Z"))));
                        stream.send("chat.turn.delta", eventData("chat.turn.delta", subject,
                                            Map.of("chat_id", "C-1", "turn_id", "T-2", "text", "Answer\n")));
                        stream.send("chat.turn.completed", eventData("chat.turn.completed", subject, Map.of(
                                            "chat_id", "C-1", "turn_id", "T-2", "kind", "message", "status", "complete",
                                            "untrusted", false, "text", "Answer",
                                            "refs", List.of(Map.of("kind", "decision", "id", "Q-007")),
                                            "lines", List.of())));
                        done.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.endsWith("/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    turnPosted.countDown();
                } else if (path.endsWith("/chat")) {
                    response.json(200, chat);
                } else if ("/api/v1/plans/fix-relay/decisions/Q-007".equals(path)) {
                    response.json(200, ENVELOPE);
                } else {
                    response.send(404, null, "");
                }
            }, "/api/v1/plans/fix-relay/decisions/Q-007"));
            var out = new StringWriter();
            var exitRef = new AtomicInteger(-1);
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        exitRef.set(WorkChatDialogue.run(fixed, writer, "plan", subject, false, false));
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    } finally {
                        done.countDown();
                    }
                });
                term.type("hi\n\n");
                assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                // The answer's text comes before its completion, and q before that leaves the reply.
                assertTrue(awaitWritten(out, "\u25c6 Q-007"), out.toString());
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
            }
            assertEquals(0, exitRef.get(), out.toString());
            var text = TestText.plain(out.toString());
            assertTrue(text.contains("\u25c6 Q-007"), out.toString());
        }

        private static int occurrences(String text, String needle) {
            var count = 0;
            var index = text.indexOf(needle);
            while (index >= 0) {
                count++;
                index = text.indexOf(needle, index + needle.length());
            }
            return count;
        }

        private static String eventData(String eventName, String subjectId, Map<String, Object> payload) {
            var map = new LinkedHashMap<String, Object>();
            map.put("event", eventName);
            map.put("at", "2026-10-16T10:00:20Z");
            map.put("scope", Map.of("kind", "plan", "id", subjectId));
            map.putAll(payload);
            return JsonTree.write(map);
        }

        @Test
        @DisplayName("an accepted plan revision shows the queued revision and o opens the plan view")
        void queuedRevisionStatusLineAndOpen() throws Exception {
            var subject = "fix-relay";
            var accepted = new AtomicBoolean();
            var proposal = "\"proposal\":{\"turn_id\":\"T-3\",\"reply_turn_id\":\"T-2\",\"kind\":\"revision\","
                                + "\"summary\":\"Add a test.\",\"applies\":{\"key\":\"chat.applies.after_task\","
                                + "\"args\":{\"task_id\":\"TASK-4\"}},\"before\":\"4 tasks\",\"after\":\"5 tasks\","
                                + "\"state\":\"" + "open" + "\"}";
            var answered = proposal.replace("\"state\":\"open\"", "\"state\":\"accepted\"");
            var chat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.read-back\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]," + proposal + "}";
            var answeredChat = chat.replace(proposal, answered);
            fixture.start((request, response) -> {
                var target = request.target();
                if (target.endsWith("/proposal/accept")) {
                    accepted.set(true);
                    response.json(200, answeredChat);
                } else if (target.endsWith("/chat")) {
                    response.json(200, accepted.get() ? answeredChat : chat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            WorkChatDialogue.Outcome outcome;
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                term.typeOnceShown(out::toString, READ_BACK_KEYS, "\no\n");
                outcome = WorkChatDialogue.runDetailed(fixed, new PrintWriter(out), "plan", subject, false, false);
            }
            var text = TestText.plain(out.toString());
            assertAll(
                                () -> assertTrue(text.contains(
                                                    "\u21bb Revision from the chat queued \u00b7 applies after TASK-4"), text),
                                () -> assertTrue(text.contains("o) open it"), text),
                                () -> assertEquals(new WorkChatDialogue.OpenTarget("plan", "fix-relay", null),
                                                    outcome.openTarget()));
        }

        @Test
        @DisplayName("o with an id opens that target, and a decision's line offers none of its acts")
        void openByIdAndNoTargetActs() throws Exception {
            var outcome = runWithReply("{\"kind\":\"decision\",\"id\":\"Q-007\"}", ENVELOPE,
                                "/api/v1/plans/fix-relay/decisions/Q-007", "o Q-007\n");
            assertAll(
                                () -> assertEquals(new WorkChatDialogue.OpenTarget("decision", "fix-relay/Q-007", null),
                                                    outcome.target()),
                                () -> assertTrue(outcome.text().contains("\u25c6 Q-007"), outcome.text()),
                                () -> assertFalse(outcome.text().contains("plan pause"), outcome.text()),
                                () -> assertFalse(outcome.text().contains("plan answer"), outcome.text()));
        }

        @Test
        @DisplayName("an epic act prints the epic's command with no argument the reference lacks")
        void epicActCommand() throws Exception {
            var outcome = runWithReply(
                                "{\"kind\":\"act\",\"act\":\"next_plan\",\"subject\":{\"kind\":\"epic\",\"id\":\"relay-hardening\"}}",
                                "", "/api/v1/plans/fix-relay/holds", "q\n");
            assertAll(
                                () -> assertTrue(outcome.text().contains("epic next relay-hardening"), outcome.text()),
                                () -> assertFalse(outcome.text().contains("plan next"), outcome.text()),
                                () -> assertFalse(outcome.text().contains("epic next relay-hardening "),
                                                    outcome.text()));
        }

        private record Run(String text, WorkChatDialogue.@Nullable OpenTarget target) {
        }

        private Run runWithReply(String ref, String decisionBody, String sidePath, String after) throws Exception {
            return runWithReply("plan", "fix-relay", ref, decisionBody, sidePath, after);
        }

        private Run runWithReply(String kind, String subject, String ref, String decisionBody, String sidePath,
                            String after) throws Exception {
            var path = new AtomicInteger();
            var chat = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var replied = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + subject
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[{\"turn_id\":\"T-1\",\"kind\":\"message\",\"author\":\"operator\","
                                + "\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,"
                                + "\"text\":\"ask\",\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:00Z\"},"
                                + "{\"turn_id\":\"T-2\",\"kind\":\"message\",\"author\":\"replan\","
                                + "\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,"
                                + "\"text\":\"answer\",\"steps\":[],\"refs\":[" + ref + "],"
                                + "\"at\":\"2026-10-16T10:00:01Z\"}]}";
            fixture.start(OpenDecisions.listing((request, response) -> {
                var target = request.target();
                if (target.endsWith("/chat/turns")) {
                    path.incrementAndGet();
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                } else if (target.endsWith("/chat")) {
                    response.json(200, path.get() == 0 ? chat : replied);
                } else if (sideBodies.containsKey(target)) {
                    response.json(200, sideBodies.get(target));
                } else if (target.equals(sidePath)) {
                    if (target.contains("/holds")) {
                        response.json(200, "[{\"hold_id\":\"H-1\",\"subject_id\":\"" + subject + "\","
                                            + "\"subject_kind\":\"plan\",\"kind\":\"integrity\","
                                            + "\"cause\":\"the file changed\",\"attempts\":1,\"acts\":[\"retry\"]}]");
                    } else {
                        response.json(200, decisionBody);
                    }
                } else {
                    response.send(404, null, "");
                }
            }, Stream.concat(Stream.of("/api/v1/plans/fix-relay/decisions/Q-007"), sideBodies.keySet().stream())
                                .toArray(String[]::new)));
            var out = new StringWriter();
            WorkChatDialogue.Outcome outcome;
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                term.type("ask\n\n" + after);
                term.endOfInput();
                outcome = WorkChatDialogue.runDetailed(fixed, new PrintWriter(out), kind, subject, false, false);
            }
            return new Run(TestText.plain(out.toString()), outcome.openTarget());
        }

        private OperatorContext fixedContext(VirtualScreenTerminal term) {
            var env = new HashMap<>(fixture.environment());
            env.put("LANG", "en_US.UTF-8");
            return new OperatorContext(env, fixture.base().getParent(), true,
                                ClientEnvironment.capture(env), term::terminal, null,
                                Clock.fixed(Instant.parse("2026-10-16T10:00:30Z"),
                                                    ZoneOffset.UTC));
        }
    }

    @Nested
    @DisplayName("what happened meanwhile (D3)")
    class NoticesAndEndedCauses {

        private static final String SUBJECT = "fix-relay";

        @ParameterizedTest(name = "{0} lines")
        @ValueSource(ints = {3, 4})
        @DisplayName("a notice folds above three lines only")
        void noticeFoldsAboveThreeLines(int lineCount) throws Exception {
            ChatTurnCompletedEvent.fromJson(JsonTree.write(noticePayload(lineCount)));
            var combined = runIdleNotice(lineCount, false, true).combined();
            var expectedLines = lineCount == 3;
            assertAll(
                                () -> assertEquals(expectedLines, combined.contains("TASK-4 done"), combined),
                                () -> assertEquals(!expectedLines,
                                                    combined.contains(lineCount + " changes to " + SUBJECT
                                                                        + " \u00b7 changes shows them"), combined));
        }

        @Test
        @DisplayName("changes prints the lines a folded notice kept")
        void changesPrintsTheFoldedLines() throws Exception {
            var combined = runIdleNotice(4, true, true).combined();
            assertAll(
                                () -> assertTrue(combined.contains("4 changes to " + SUBJECT), combined),
                                () -> assertTrue(combined.indexOf("4 changes to " + SUBJECT)
                                                    < combined.lastIndexOf("TASK-4 done"), combined));
        }

        @Test
        @DisplayName("without cursor control the notice prints between the lines at the next prompt")
        void noticeWithoutCursorControl() throws Exception {
            var result = runIdleNotice(2, false, false);
            assertAll(
                                () -> assertTrue(result.text().contains("TASK-4 done"), result.combined()),
                                () -> assertFalse(result.screen().contains("TASK-4 done"),
                                                    "a dumb terminal prints the notice between the lines: "
                                                                        + result.combined()));
        }

        @Test
        @DisplayName("a re-emitted notice turn prints only the lines it has not printed yet")
        void reEmittedNoticePrintsOnlyNewLines() throws Exception {
            var chatId = "C-" + Generators.integers(2, 9).next();
            var turnId = "T-" + Generators.integers(2, 9).next();
            var events = new ArrayBlockingQueue<Integer>(4);
            var done = new CountDownLatch(1);
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        for (int lines = 1; lines <= 4; lines++) {
                            if (events.poll(5, TimeUnit.SECONDS) == null) {
                                return;
                            }
                            stream.send("chat.turn.completed", eventData("chat.turn.completed", SUBJECT,
                                                noticePayload(chatId, turnId, lines)));
                        }
                        assertTrue(done.await(10, TimeUnit.SECONDS), "the stream stays open until the test is done");
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.endsWith("/chat")) {
                    response.json(200, emptyChat(chatId));
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContextWithCursorControl(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        WorkChatDialogue.run(fixed, writer, "plan", SUBJECT, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                assertTrue(term.awaitOutput("you", 1, 5000), term.rawOutput());
                var marks = new ArrayList<String>();
                var seen = term.rawOutput().length();
                for (int lines = 1; lines <= 4; lines++) {
                    events.put(lines);
                    var added = switch (lines) {
                        case 1 -> "TASK-4 done";
                        case 2 -> "phase execute";
                        case 3 -> "Q-009 opened";
                        default -> "4 changes to " + SUBJECT;
                    };
                    assertTrue(term.awaitOutput(added, 1, 5000), term.rawOutput());
                    var raw = term.rawOutput();
                    marks.add(raw.substring(Math.min(seen, raw.length())));
                    seen = raw.length();
                }
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
                done.countDown();
                var all = out.toString();
                assertAll(
                                    () -> assertEquals(1, countIn(all, "TASK-4 done"), all),
                                    () -> assertEquals(1, countIn(all, "phase execute"), all),
                                    () -> assertEquals(1, countIn(all, "Q-009 opened"), all),
                                    () -> assertEquals(1, countIn(all, "4 changes to " + SUBJECT), all),
                                    () -> assertFalse(marks.get(1).contains("TASK-4"), marks.get(1)),
                                    () -> assertFalse(marks.get(2).contains("TASK-4"), marks.get(2)),
                                    () -> assertFalse(marks.get(2).contains("phase execute"), marks.get(2)));
            }
        }

        private static int countIn(String text, String needle) {
            return text.split(Pattern.quote(needle), -1).length - 1;
        }

        @Test
        @Timeout(30)
        @DisplayName("control sequences of a completion and a notice never reach the output")
        void controlSequencesNeverReachTheOutput() throws Exception {
            var chatId = "C-" + Generators.integers(2, 9).next();
            var firstPosted = new CountDownLatch(1);
            var done = new CountDownLatch(1);
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        if (!firstPosted.await(5, TimeUnit.SECONDS)) {
                            return;
                        }
                        stream.send("chat.turn.started", eventData("chat.turn.started", SUBJECT, Map.of(
                                            "chat_id", chatId, "turn_id", "T-2", "kind", "message",
                                            "author", "replan", "format", "plain", "untrusted", false,
                                            "model", "sonnet",
                                            "context", Map.of("knows", List.of(), "as_of", "2026-10-16T10:00:00Z"))));
                        var noticeLine = Map.of("key", "chat.line.row_started",
                                            "args", Map.of("plan", "\u001b]0;pwned-notice\u0007fix-relay"),
                                            "refs", List.of(), "at", "2026-10-16T10:00:20Z");
                        stream.send("chat.turn.completed", eventData("chat.turn.completed", SUBJECT, Map.of(
                                            "chat_id", chatId, "turn_id", "T-9", "kind", "notice", "status", "complete",
                                            "untrusted", false, "text", "", "refs", List.of(),
                                            "lines", List.of(noticeLine))));
                        stream.send("chat.turn.completed", eventData("chat.turn.completed", SUBJECT, Map.of(
                                            "chat_id", chatId, "turn_id", "T-2", "kind", "message",
                                            "status", "complete", "untrusted", false,
                                            "text", "\u001b]0;pwned-complete\u0007visible answer",
                                            "refs", List.of(), "lines", List.of())));
                        assertTrue(done.await(10, TimeUnit.SECONDS), "the stream stays open until the test is done");
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.endsWith("/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    firstPosted.countDown();
                } else if (path.endsWith("/chat")) {
                    response.json(200, emptyChat(chatId));
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        WorkChatDialogue.run(fixed, writer, "plan", SUBJECT, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                assertTrue(term.awaitOutput("you", 1, 5000), term.rawOutput());
                term.type("hi\n\n");
                assertTrue(term.awaitOutput("visible answer", 1, 5000), term.rawOutput());
                // The second chat prompt proves the reply ended and the notices were flushed.
                assertTrue(term.awaitOutput("you", 2, 5000), term.rawOutput());
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
                done.countDown();
                // The raw bytes too: what the copy receives has its control sequences taken out already.
                var all = term.rawOutput() + "\n" + out;
                assertAll(
                                    () -> assertFalse(all.contains("pwned"), all),
                                    () -> assertTrue(all.contains("visible answer"), all),
                                    () -> assertTrue(out.toString().contains("fix-relay started"), all));
            }
        }

        @Test
        @Timeout(30)
        @DisplayName("a new chat takes the new chat's notices and forgets the old status lines")
        void newChatForgetsTheStatusLines() throws Exception {
            var chatId = "C-" + Generators.integers(2, 9).next();
            var newChatId = "C-" + Generators.integers(10, 99).next();
            var decisionId = "Q-" + Generators.integers(100, 999).next();
            var chats = new AtomicInteger();
            var armed = new CountDownLatch(1);
            var done = new CountDownLatch(1);
            var posted = new CopyOnWriteArrayList<String>();
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        if (!armed.await(5, TimeUnit.SECONDS)) {
                            return;
                        }
                        stream.send("chat.turn.completed", eventData("chat.turn.completed", SUBJECT,
                                            noticeMerged(newChatId, "T-9", 216)));
                        assertTrue(done.await(10, TimeUnit.SECONDS), "the stream stays open until the test is done");
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.endsWith("/chat/end")) {
                    response.json(200, emptyChat(chatId));
                } else if (path.endsWith("/chat/turns")) {
                    posted.add(request.bodyText());
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                } else if (path.endsWith("/chat")) {
                    chats.incrementAndGet();
                    var ref = "{\"kind\":\"decision\",\"id\":\"" + decisionId + "\"}";
                    if (chats.get() == 1) {
                        response.json(200, chatJson(chatId, "plan", "plan", "outline",
                                            turnJson("T-1", "operator", "hi", "") + ","
                                                                + turnJson("T-2", "replan", "answer", ref)));
                    } else {
                        response.json(200, emptyChat(newChatId));
                    }
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            var outcome = new AtomicReference<WorkChatDialogue.Outcome>();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContextWithCursorControl(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        outcome.set(WorkChatDialogue.runDetailed(fixed, writer, "plan", SUBJECT, false, false));
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                assertTrue(term.awaitOutput("you", 1, 5000), term.rawOutput());
                term.type("new\n");
                term.type("y\n");
                // The second prompt proves the reset ran and the new chat's id is installed.
                assertTrue(term.awaitOutput("you", 2, 5000), term.rawOutput());
                armed.countDown();
                assertTrue(term.awaitOutput("#216 merged", 1, 5000), term.rawOutput());
                term.type("o " + decisionId + "\n\n");
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
                done.countDown();
                var target = outcome.get() == null ? null : outcome.get().openTarget();
                assertNull(target);
                assertTrue(posted.stream().anyMatch(body -> body.contains("o " + decisionId)), posted.toString());
            }
        }

        @Test
        @Timeout(30)
        @DisplayName("CR2-362: the end of the earlier chat arriving before its answer is said once, not twice")
        void earlierChatNamedOnce() throws Exception {
            var oldChatId = "C-" + Generators.integers(2, 9).next();
            var newChatId = "C-" + Generators.integers(10, 99).next();
            var noticeTurnId = "T-" + Generators.integers(2, 99).next();
            int pullRequest = Generators.integers(100, 999).next();
            var ending = new CountDownLatch(1);
            var arrived = new CountDownLatch(1);
            var reads = new AtomicInteger();
            var out = new StringWriter();
            fixture.start((request, response) -> {
                var path = request.target();
                try {
                    if (path.endsWith("/events")) {
                        try (var stream = response.events(200)) {
                            assertTrue(ending.await(10, TimeUnit.SECONDS));
                            stream.send("chat.ended", eventData("chat.ended", SUBJECT,
                                                Map.of("chat_id", oldChatId, "ended_by", "operator")));
                            // The notice behind it is printed at once: when it stands there, the end was read.
                            stream.send("chat.turn.completed", eventData("chat.turn.completed", SUBJECT,
                                                noticeMerged(oldChatId, noticeTurnId, pullRequest)));
                            assertTrue(awaitWritten(out, "#" + pullRequest + " merged"));
                            arrived.countDown();
                        }
                    } else if (path.endsWith("/chat/end")) {
                        ending.countDown();
                        assertTrue(arrived.await(10, TimeUnit.SECONDS));
                        response.json(200, emptyChat(oldChatId));
                    } else if (path.endsWith("/chat")) {
                        response.json(200, emptyChat(reads.getAndIncrement() == 0 ? oldChatId : newChatId));
                    } else {
                        response.send(404, null, "");
                    }
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                }
            });
            virtual.alsoWriteTo(out);
            virtual.type("new\ny\nq\n");

            WorkChatDialogue.run(fixedContextWithCursorControl(virtual), new PrintWriter(out), "plan", SUBJECT, false, false);

            var text = TestText.plain(out.toString());
            assertEquals(1, text.split("The earlier chat is kept with " + SUBJECT, -1).length - 1, text);
        }

        @Test
        @Timeout(30)
        @DisplayName("an end of another chat is not shown")
        void endOfAnotherChatIsNotShown() throws Exception {
            var chatId = "C-" + Generators.integers(2, 9).next();
            var otherChat = "C-" + Generators.integers(10, 99).next();
            var armed = new CountDownLatch(1);
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(armed.await(5, TimeUnit.SECONDS));
                        stream.send("chat.ended", eventData("chat.ended", SUBJECT,
                                            Map.of("chat_id", otherChat, "ended_by", "subject_ended")));
                        stream.send("chat.ended", eventData("chat.ended", SUBJECT,
                                            Map.of("chat_id", chatId, "ended_by", "operator")));
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.endsWith("/chat")) {
                    response.json(200, emptyChat(chatId));
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContextWithCursorControl(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        WorkChatDialogue.run(fixed, writer, "plan", SUBJECT, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                assertTrue(term.awaitOutput("you", 1, 5000), term.rawOutput());
                armed.countDown();
                assertTrue(term.awaitOutput("The earlier chat is kept with", 1, 5000), term.rawOutput());
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
                var all = out.toString();
                assertFalse(all.contains("has ended; the chat has ended with it"), all);
            }
        }

        @Test
        @DisplayName("a notice turn in the transcript prints its lines, not an empty reply line")
        void noticeTurnPrintsNoEmptyReplyLine() throws Exception {
            var chatId = "C-" + Generators.integers(2, 9).next();
            var turns = turnJson("T-1", "operator", "hi", "") + "," + noticeTurnJson("T-9");
            fixture.start((request, response) -> {
                if (request.target().endsWith("/chat")) {
                    response.json(200, chatJson(chatId, "plan", "plan", "outline", turns));
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        WorkChatDialogue.run(fixed, writer, "plan", SUBJECT, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                assertTrue(term.awaitOutput("you", 1, 5000), term.rawOutput());
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
                assertAll(
                                    () -> assertTrue(out.toString().contains("TASK-4 done"), out.toString()),
                                    () -> assertFalse(out.toString().lines()
                                                        .anyMatch(line -> "replan".equals(line.strip())), out.toString()));
            }
        }

        private static String noticeTurnJson(String turnId) {
            var line = "{\"key\":\"chat.line.task_ended\",\"args\":{\"task_id\":\"TASK-4\",\"outcome\":\"done\"},"
                                + "\"refs\":[],\"at\":\"2026-10-16T10:00:20Z\"}";
            return "{\"turn_id\":\"" + turnId + "\",\"kind\":\"notice\",\"author\":\"replan\","
                                + "\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,\"text\":\"\","
                                + "\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:20Z\",\"lines\":[" + line + "]}";
        }

        @Test
        @Timeout(30)
        @DisplayName("o with a word that names no status line is the operator's message")
        void oWithAWordThatNamesNoTargetIsAMessage() throws Exception {
            var chatId = "C-" + Generators.integers(2, 9).next();
            var posted = new CopyOnWriteArrayList<String>();
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/chat/turns")) {
                    posted.add(request.bodyText());
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                } else if (path.endsWith("/chat")) {
                    response.json(200, posted.isEmpty() ? emptyChat(chatId) : answeredChat(chatId, "o ok"));
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        WorkChatDialogue.run(fixed, writer, "plan", SUBJECT, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                assertTrue(term.awaitOutput("you", 1, 5000), term.rawOutput());
                term.type("o ok\n\n");
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
                assertTrue(posted.stream().anyMatch(body -> body.contains("o ok")), posted.toString());
            }
        }

        @Test
        @Timeout(30)
        @DisplayName("a page that cannot be read says so and the chat goes on")
        void unreadableOlderPageKeepsTheChat() throws Exception {
            var chatId = "C-" + Generators.integers(2, 9).next();
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.contains("?before=")) {
                    response.send(500, null, "");
                } else if (path.endsWith("/chat")) {
                    response.json(200, chatWithBefore(chatId));
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        WorkChatDialogue.run(fixed, writer, "plan", SUBJECT, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                assertTrue(term.awaitOutput("you", 1, 5000), term.rawOutput());
                term.type("older\n");
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
                assertTrue(out.toString().contains("earlier turns could not be read"), out.toString());
                assertFalse(runner.isAlive(), "the chat goes on after the page could not be read");
            }
        }

        private String chatWithBefore(String chatId) {
            return "{\"id\":\"" + chatId + "\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + SUBJECT
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"before\":\"T-0\",\"context\":{\"knows\":[],"
                                + "\"as_of\":\"2026-10-16T10:00:00Z\"},\"turns\":[]}";
        }

        @Test
        @Timeout(30)
        @DisplayName("a chat that ends at an idle prompt says so at once")
        void endedAtIdlePromptIsShownAtOnce() throws Exception {
            var chatId = "C-" + Generators.integers(2, 9).next();
            var armed = new CountDownLatch(1);
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(armed.await(5, TimeUnit.SECONDS));
                        stream.send("chat.ended", eventData("chat.ended", SUBJECT,
                                            Map.of("chat_id", chatId, "ended_by", "operator")));
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.endsWith("/chat")) {
                    response.json(200, emptyChat(chatId));
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContextWithCursorControl(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        WorkChatDialogue.run(fixed, writer, "plan", SUBJECT, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                assertTrue(term.awaitOutput("you", 1, 5000), term.rawOutput());
                armed.countDown();
                assertTrue(term.awaitOutput("The earlier chat is kept with", 1, 5000), term.rawOutput());
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
            }
        }

        @Test
        @Timeout(30)
        @DisplayName("a notice of another chat on the same stream is not printed")
        void noticeOfAnotherChatIsNotPrinted() throws Exception {
            var chatId = "C-" + Generators.integers(2, 9).next();
            var otherChat = "C-" + Generators.integers(10, 99).next();
            var armed = new CountDownLatch(1);
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(armed.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.completed", eventData("chat.turn.completed", SUBJECT,
                                            noticeMerged(otherChat, "T-8", 214)));
                        stream.send("chat.turn.completed", eventData("chat.turn.completed", SUBJECT,
                                            noticeMerged(chatId, "T-9", 215)));
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.endsWith("/chat")) {
                    response.json(200, emptyChat(chatId));
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContextWithCursorControl(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        WorkChatDialogue.run(fixed, writer, "plan", SUBJECT, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                assertTrue(term.awaitOutput("you", 1, 5000), term.rawOutput());
                armed.countDown();
                assertTrue(term.awaitOutput("#215 merged", 1, 5000), term.rawOutput());
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
                var all = out.toString();
                assertFalse(all.contains("#214 merged"), all);
            }
        }

        private Map<String, Object> noticeMerged(String chatId, String turnId, int number) {
            var line = Map.of("key", "chat.line.pr_merged", "args", Map.of("number", number),
                                "refs", List.of(), "at", "2026-10-16T10:00:20Z");
            return Map.of("chat_id", chatId, "turn_id", turnId, "kind", "notice", "status", "complete",
                                "untrusted", false, "text", "", "refs", List.of(), "lines", List.of(line));
        }

        @Test
        @Timeout(20)
        @DisplayName("two threads asking for the reader build one line reader")
        void readerIsBuiltOnce() throws Exception {
            var created = new AtomicInteger();
            var building = new CountDownLatch(1);
            var release = new CountDownLatch(1);
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                OperatorContext.TerminalProvider provider = () -> {
                    if (created.incrementAndGet() == 1) {
                        building.countDown();
                        try {
                            assertTrue(release.await(5, TimeUnit.SECONDS));
                        } catch (InterruptedException _) {
                            Thread.currentThread().interrupt();
                        }
                    }
                    return term.terminal();
                };
                var env = new HashMap<>(fixture.environment());
                env.put("LANG", "en_US.UTF-8");
                var chatContext = new OperatorContext(env, fixture.base().getParent(), true,
                                    ClientEnvironment.capture(env),
                                    new OperatorContext.Seams(provider, null, Clock.systemUTC()));
                var prompt = new StartPrompt(chatContext, new PrintWriter(new StringWriter()), "en_US.UTF-8", false);
                var first = new AtomicReference<LineReader>();
                var second = new AtomicReference<LineReader>();
                var one = Thread.ofPlatform().start(() -> first.set(prompt.reader()));
                assertTrue(building.await(5, TimeUnit.SECONDS), "the first reader is being built");
                var two = Thread.ofPlatform().start(() -> second.set(prompt.reader()));
                release.countDown();
                one.join(5000);
                two.join(5000);
                assertAll(
                                    () -> assertEquals(1, created.get()),
                                    () -> assertSame(first.get(), second.get()));
            }
        }

        /**
         * A notice the stream carries is printed at once with cursor control, and at the next prompt
         * without it. Without cursor control the notice is sent only after the turn is posted, so it
         * is routed while the reply is followed and queued for the prompt that follows: the reply
         * proves it was routed, and that prompt prints it.
         */
        private Result runIdleNotice(int lines, boolean changes, boolean cursorControl) throws Exception {
            var eventsSent = new CountDownLatch(1);
            var turnPosted = new CountDownLatch(1);
            var dialogueLeft = new CountDownLatch(1);
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        if (!cursorControl) {
                            assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                        }
                        stream.send("chat.turn.completed", eventData("chat.turn.completed", SUBJECT,
                                            noticePayload(lines)));
                        eventsSent.countDown();
                        if (!cursorControl) {
                            stream.send("chat.turn.completed", eventData("chat.turn.completed", SUBJECT,
                                                replyPayload()));
                        }
                        // The stream stays open, as the runtime's does, until the dialogue has left it.
                        assertTrue(dialogueLeft.await(20, TimeUnit.SECONDS));
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.endsWith("/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    turnPosted.countDown();
                } else if (path.endsWith("/chat")) {
                    if (cursorControl) {
                        try {
                            eventsSent.await(5, TimeUnit.SECONDS);
                        } catch (InterruptedException _) {
                            Thread.currentThread().interrupt();
                        }
                    }
                    response.json(200, emptyChat());
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            String screen;
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = cursorControl ? fixedContextWithCursorControl(term) : fixedContext(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        WorkChatDialogue.run(fixed, writer, "plan", SUBJECT, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                if (!cursorControl) {
                    term.type("hi\n\n");
                }
                awaitPrinted(term, out, "\u2013");
                if (changes) {
                    term.type("changes\n");
                    awaitPrinted(term, out, "TASK-4 done");
                }
                term.type("q\n");
                term.endOfInput();
                awaitEnd(runner);
                dialogueLeft.countDown();
                screen = String.join("\n", term.screen().lines());
            }
            return new Result(out.toString(), screen);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"operator", "proposal_carried", "answered_elsewhere", "subject_ended", "entry_closed"})
        @DisplayName("a chat ended elsewhere prints the notice of its cause")
        void endedCauseIsPrinted(String endedBy) throws Exception {
            var text = runEnded(endedBy);
            var expected = switch (endedBy) {
                case "operator" -> "The earlier chat is kept with " + SUBJECT + ".";
                case "proposal_carried" -> "The proposal was carried out; the chat has ended and is kept with "
                                    + SUBJECT + ".";
                case "answered_elsewhere" -> SUBJECT + " is answered; the chat has ended with it.";
                case "subject_ended" -> SUBJECT + " has ended; the chat has ended with it.";
                default -> "The request was abandoned; the chat has ended with it.";
            };
            assertTrue(text.contains(expected), text);
        }

        @Test
        @DisplayName("a decision that closes while its chat is open ends the chat with the decision, not with its plan (TE-158)")
        void closedDecisionEndsItsChat() throws Exception {
            var text = runEnded("plan-decision", SUBJECT + "/Q-007", "subject_ended");

            assertAll(
                                () -> assertTrue(text.contains("\u2013 Q-007 is closed; the chat has ended with it."), text),
                                () -> assertFalse(text.contains(SUBJECT + " has ended"), text));
        }

        private String runEnded(String endedBy) throws Exception {
            return runEnded("plan", SUBJECT, endedBy);
        }

        private String runEnded(String kind, String subject, String endedBy) throws Exception {
            var turnPosted = new CountDownLatch(1);
            var dialogueLeft = new CountDownLatch(1);
            var chat = emptyChat();
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(turnPosted.await(5, TimeUnit.SECONDS));
                        var ended = new LinkedHashMap<String, Object>();
                        ended.put("chat_id", "C-1");
                        ended.put("ended_by", endedBy);
                        stream.send("chat.ended", eventData("chat.ended", subject, ended));
                        assertTrue(dialogueLeft.await(20, TimeUnit.SECONDS));
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.endsWith("/chat/turns")) {
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                    turnPosted.countDown();
                } else if (path.endsWith("/chat")) {
                    response.json(200, chat);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(out)) {
                        WorkChatDialogue.run(fixed, writer, kind, subject, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                term.type("hi\n\n");
                awaitEnd(runner);
                dialogueLeft.countDown();
            }
            return out.toString();
        }

        @Test
        @DisplayName("three lines typed while the role writes are kept in order")
        void heldLinesAreKeptInOrder() throws Exception {
            var promptDrawn = new CountDownLatch(1);
            var linesTyped = new CountDownLatch(1);
            fixture.start((request, response) -> {
                if (request.target().endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(promptDrawn.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.started", startedData());
                        assertTrue(linesTyped.await(5, TimeUnit.SECONDS));
                        stream.send("chat.turn.completed", eventData("chat.turn.completed", SUBJECT,
                                            Map.of("chat_id", "C-1", "turn_id", "T-2", "kind", "message",
                                                                "status", "complete", "untrusted", false,
                                                                "text", "Answer", "refs", List.of(), "lines", List.of())));
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else {
                    response.send(404, null, "");
                }
            });
            var client = new WorkActionsClient(context);
            var outcomeRef = new AtomicReference<ChatStreamFollower.Outcome>();
            try (var term = VirtualScreenTerminal.create(160, 40);
                 var follower = ChatStreamFollower.open(client, "plan", SUBJECT, "en_US.UTF-8",
                                     ignoredContext -> {
                                     }, noopListener(), false)) {
                var prompt = new StartPrompt(fixedContext(term), new PrintWriter(new StringWriter()),
                                    "en_US.UTF-8", false);
                var runner = Thread.ofPlatform().start(() -> outcomeRef.set(follower.followReply(
                                    prompt.reader(), "C-1", "T-1", "replan", new HashSet<>())));
                // The header of the reply is printed above the prompt, which draws the prompt again:
                // the reply starts on a drawn prompt, so that this second drawing is always there
                // and is not taken for a line that was read.
                awaitWritingPrompt(term, 1);
                promptDrawn.countDown();
                awaitWritingPrompt(term, 2);
                // From here on each readLine draws the prompt once: the next one appearing proves the
                // previous line was consumed, so the completion cannot overtake a held line.
                term.type("alpha\n");
                awaitWritingPrompt(term, 3);
                term.type("beta\n");
                awaitWritingPrompt(term, 4);
                term.type("gamma\n");
                awaitWritingPrompt(term, 5);
                linesTyped.countDown();
                awaitEnd(runner);
                follower.close();
            }
            assertEquals(List.of("alpha", "beta", "gamma"), outcomeRef.get().heldLines());
        }

        @Test
        @Timeout(30)
        @DisplayName("a line half typed when the reply ends stands in the next first line, and nothing of it is sent")
        void halfTypedLineStandsInTheNextFirstLine() throws Exception {
            var message = Generators.letterStrings(6, 12).next();
            var half = Generators.letterStrings(6, 12).next();
            var rest = Generators.letterStrings(6, 12).next();
            var replyMayEnd = new CountDownLatch(1);
            var posted = new CopyOnWriteArrayList<String>();
            fixture.start((request, response) -> {
                var path = request.target();
                if (path.endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        assertTrue(replyMayEnd.await(10, TimeUnit.SECONDS));
                        stream.send("chat.turn.completed",
                                            eventData("chat.turn.completed", SUBJECT, replyPayload()));
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (path.endsWith("/chat/turns")) {
                    posted.add(request.bodyText());
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                } else if (path.endsWith("/chat")) {
                    response.json(200, posted.isEmpty() ? emptyChat() : answeredChat("C-1", message));
                } else {
                    response.send(404, null, "");
                }
            });
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                var fixed = fixedContext(term);
                var runner = Thread.ofPlatform().start(() -> {
                    try (var writer = new PrintWriter(new StringWriter())) {
                        WorkChatDialogue.run(fixed, writer, "plan", SUBJECT, false, false);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                term.type(message + "\n\n");
                awaitWritingPrompt(term, 1);
                term.type(half);
                assertTrue(term.awaitOutput(half, 1, 5000), term.rawOutput());

                replyMayEnd.countDown();

                // The reply printed above the writing prompt draws that prompt again with the same text:
                // only the row of the next first line, which begins with its word, shows that it was kept.
                var kept = awaitRow(term, "you", half);
                var postedBeforeEnter = List.copyOf(posted);
                term.type(rest + "\n\n");
                term.endOfInput();
                awaitEnd(runner);
                assertAll(
                                    () -> assertTrue(kept, "the next first line shows the half-typed one: " + term.rawOutput()),
                                    () -> assertEquals(1, postedBeforeEnter.size(), postedBeforeEnter.toString()),
                                    () -> assertEquals(2, posted.size(), posted.toString()),
                                    () -> assertTrue(posted.getLast().contains(half + rest), posted.getLast()));
            }
        }

        /** @return whether a row that begins with the word and ends with the text came on the screen in time */
        private static boolean awaitRow(VirtualScreenTerminal term, String word, String text)
                            throws InterruptedException {
            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (term.screen().lines().stream().map(String::strip)
                                .noneMatch(row -> row.startsWith(word) && row.endsWith(text))) {
                if (System.nanoTime() > deadline) {
                    return false;
                }
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
            }
            return true;
        }

        /**
         * Waits until the writing prompt has been drawn {@code expected} times: once for each line the
         * input loop has read and handed over, and once more for each line printed above the prompt.
         */
        private static void awaitWritingPrompt(VirtualScreenTerminal term, int expected)
                            throws InterruptedException {
            assertTrue(term.awaitOutput("the reply goes on", expected, 5000), term.rawOutput());
        }

        @ParameterizedTest(name = "phase {0}, scope {1}, kind {2} -> no-proposal printed {3}")
        @CsvSource({"outline,plan,plan,true", "execute,plan,plan,false", "sanity-check,plan,plan,true",
                            "finalize,plan,plan,false",
                            "outline,archive,plan,false", "outline,plan,epic,false"})
        @DisplayName("the no-proposal notice is said once and only outside the revision window")
        void noProposalNoticeIsPhaseAware(String phase, String scope, String kind, boolean expected) throws Exception {
            var path = new AtomicInteger();
            var empty = chatJson(kind, scope, phase, "");
            var replied = chatJson(kind, scope, phase, turnJson("T-1", "operator", "hi", "")
                                + "," + turnJson("T-2", "replan", "answer", ""));
            fixture.start((request, response) -> {
                var target = request.target();
                if (target.endsWith("/chat/turns")) {
                    path.incrementAndGet();
                    response.json(202, "{\"turn_id\":\"T-1\"}");
                } else if (target.endsWith("/chat")) {
                    response.json(200, path.get() == 0 ? empty : replied);
                } else {
                    response.send(404, null, "");
                }
            });
            var out = new StringWriter();
            try (var term = VirtualScreenTerminal.create(160, 40)) {
                term.alsoWriteTo(out);
                var fixed = fixedContext(term);
                term.type("hi\n\nq\n");
                term.endOfInput();
                WorkChatDialogue.run(fixed, new PrintWriter(out), kind, SUBJECT, false, false);
            }
            assertEquals(expected, out.toString().contains("proposes no change yet"), out.toString());
        }

        private record Result(String text, String screen) {
            private String combined() {
                return screen + "\n" + text;
            }
        }

        /** Waits until the text stands on the screen or in the output. */
        private static void awaitPrinted(VirtualScreenTerminal term, StringWriter out, String text)
                            throws InterruptedException {
            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (!String.join("\n", term.screen().lines()).contains(text) && !out.toString().contains(text)) {
                assertTrue(System.nanoTime() < deadline, text + " was not printed: " + term.rawOutput());
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
            }
        }

        private Map<String, Object> replyPayload() {
            return Map.of("chat_id", "C-1", "turn_id", "T-2", "kind", "message", "status", "complete",
                                "untrusted", false, "text", "Answer", "refs", List.of(), "lines", List.of());
        }

        private Map<String, Object> noticePayload(int lines) {
            return noticePayload("C-1", "T-9", lines);
        }

        private Map<String, Object> noticePayload(String chatId, String turnId, int lines) {
            var narrative = new ArrayList<Map<String, Object>>();
            var keys = List.of("task_ended", "phase_changed", "decision_opened", "pr_merged", "version_changed");
            for (int index = 0; index < lines; index++) {
                var key = keys.get(index);
                var args = switch (key) {
                    case "task_ended" -> Map.of("task_id", "TASK-4", "outcome", "done");
                    case "phase_changed" -> Map.of("phase", "execute");
                    case "decision_opened" -> Map.of("id", "Q-009", "blocks", "plan");
                    case "pr_merged" -> Map.of("number", 214);
                    default -> Map.of("version", 8, "cause", "chat");
                };
                narrative.add(Map.of("key", "chat.line." + key, "args", args, "refs", List.of(),
                                    "at", "2026-10-16T10:00:20Z"));
            }
            return Map.of("chat_id", chatId, "turn_id", turnId, "kind", "notice", "status", "complete",
                                "untrusted", false, "text", "", "refs", List.of(), "lines", narrative);
        }

        private String emptyChat() {
            return emptyChat("C-1");
        }

        private String emptyChat(String chatId) {
            return chatJson(chatId, "plan", "plan", "outline", "");
        }

        /** @return the chat once the runtime answered the message {@code T-1} of the operator */
        private String answeredChat(String chatId, String message) {
            return chatJson(chatId, "plan", "plan", "outline",
                                turnJson("T-1", "operator", message, "") + ","
                                                    + turnJson("T-2", "replan", Generators.letterStrings(6, 12).next(), ""));
        }

        private String chatJson(String kind, String scope, String phase, String turns) {
            return chatJson("C-1", kind, scope, phase, turns);
        }

        private String chatJson(String chatId, String kind, String scope, String phase, String turns) {
            return "{\"id\":\"" + chatId + "\",\"subject\":{\"kind\":\"" + kind + "\",\"id\":\"" + SUBJECT
                                + "\"},\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"" + scope
                                + "\",\"state\":\"chat.turn\",\"context\":{\"knows\":[{\"key\":\"chat.knows.phase\","
                                + "\"args\":{\"phase\":\"" + phase + "\"}}],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[" + turns + "]}";
        }

        private static String turnJson(String id, String author, String text, String refs) {
            return "{\"turn_id\":\"" + id + "\",\"kind\":\"message\",\"author\":\"" + author
                                + "\",\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,\"text\":\""
                                + text + "\",\"steps\":[],\"refs\":[" + refs + "],\"at\":\"2026-10-16T10:00:01Z\"}";
        }

        private static String startedData() {
            return eventData("chat.turn.started", SUBJECT, Map.of(
                                "chat_id", "C-1", "turn_id", "T-2", "kind", "message", "author", "replan",
                                "format", "plain", "untrusted", false, "model", "sonnet",
                                "context", Map.of("knows", List.of(), "as_of", "2026-10-16T10:00:00Z")));
        }

        private static String eventData(String eventName, String subjectId, Map<String, Object> payload) {
            var map = new LinkedHashMap<String, Object>();
            map.put("event", eventName);
            map.put("at", "2026-10-16T10:00:20Z");
            map.put("scope", Map.of("kind", "plan", "id", subjectId));
            map.putAll(payload);
            return JsonTree.write(map);
        }

        private OperatorContext fixedContext(VirtualScreenTerminal term) {
            return contextWithCursorControl(term, false);
        }

        private OperatorContext fixedContextWithCursorControl(VirtualScreenTerminal term) {
            return contextWithCursorControl(term, true);
        }

        /**
         * The environment decides the notice path: the immediate one needs terminal cursor control,
         * the deferred one runs on a dumb terminal. CI clears TERM, so both are set here explicitly.
         */
        private OperatorContext contextWithCursorControl(VirtualScreenTerminal term, boolean cursorControl) {
            var env = new HashMap<>(fixture.environment());
            env.put("LANG", "en_US.UTF-8");
            env.put("TERM", cursorControl ? "xterm-256color" : "dumb");
            return new OperatorContext(env, fixture.base().getParent(), true,
                                ClientEnvironment.capture(env), term::terminal, null,
                                Clock.fixed(Instant.parse("2026-10-16T10:00:30Z"),
                                                    ZoneOffset.UTC));
        }
    }
}
