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
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.regex.Pattern;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The decision dialogue's chat ({@code doc/design/terminal-client/14-transcripts-decisions.adoc#t-decision-chat}):
 * the key stands with none fits and later, is absent from a waiver, is refused for a question the
 * setup's workflow raised itself, carries a proposed answer to interpret unchanged, holds the
 * decision while the chat writes or proposes, and ends the chat when the decision is answered.
 */
@DisplayName("AnswerCommand offers the decision's chat")
@EnableGeneratorController
@Timeout(60)
class AnswerChatTest {

    private static final String QUESTION = "Q-007";
    /** The read of one decision below its scope, and not of its chat. */
    private static final Pattern OPEN_DECISION = Pattern.compile("/api/v1/.+/decisions/[^/]+");

    @TempDir
    Path tempDir;

    private final String planId = "pln-" + Generators.letterStrings(4, 8).next();
    private final String projectId = "prj-" + Generators.letterStrings(4, 8).next();

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private StringWriter terminalText;
    private final List<String> postedBodies = new ArrayList<>();
    private final List<String> interpreted = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        terminalText = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    @Test
    @DisplayName("the key stands in en and de beside none fits and later")
    void keyOfferedInBothLanguages() throws Exception {
        serve(planEnvelope(), openChat());
        var english = run("en", "q\n", "answer", "Q-007", "-i");
        assertAll(
                            () -> assertEquals(3, english, err.toString()),
                            () -> assertTrue(terminalText.toString().contains("h) chat"), terminalText.toString()),
                            () -> assertTrue(terminalText.toString().contains("x) none fits"), terminalText.toString()),
                            () -> assertTrue(terminalText.toString().contains("l) later"), terminalText.toString()));
        reset();
        serve(planEnvelope(), openChat());
        var german = run("de", "v\n", "answer", "Q-007", "-i");
        assertAll(
                            () -> assertEquals(3, german, err.toString()),
                            () -> assertTrue(terminalText.toString().contains("t) Chat"), terminalText.toString()),
                            () -> assertTrue(terminalText.toString().contains("x) nichts passt"), terminalText.toString()),
                            () -> assertTrue(terminalText.toString().contains("s) sp\u00e4ter"), terminalText.toString()));
    }

    @Test
    @DisplayName("a waiver request offers no chat")
    void waiverOffersNoChat() throws Exception {
        serve(waiverEnvelope(), openChat());
        var code = run("en", "l\n", "answer", "WR-2", "-i");
        assertEquals(0, code, err.toString());
        assertFalse(terminalText.toString().contains("h) chat"), terminalText.toString());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"plan, plans", "epic, epics", "entry, entries"})
    @DisplayName("the chat of a decision opens below the scope that asked it")
    void chatOpensBelowItsScope(String scope, String collection) throws Exception {
        var path = "/api/v1/" + collection + "/s-" + Generators.letterStrings(4, 9).next() + "/decisions/" + QUESTION;
        fixture.start(OpenDecisions.listing((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if (path.equals(request.target())) {
                response.json(200, planEnvelope().replace("\"scope\": \"plan\"", "\"scope\": \"" + scope + "\""));
            } else if ((path + "/chat").equals(request.target())) {
                response.json(200, openChat());
            } else {
                response.send(404, null, "");
            }
        }, path));

        var code = run("en", "h\nq\nl\n", "answer", QUESTION, "-i");

        assertTrue(requests.contains("POST " + path + "/chat"), code + " " + requests + err);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "en | h | q | A decision about this machine has no chat: no plan, epic or project asked it.",
                        "de | t | v | Eine Entscheidung über diese Maschine hat keinen Chat: Kein Plan, kein Epic und kein Projekt hat sie gestellt."})
    @DisplayName("a decision of the machine offers no chat: the key says why and sends nothing")
    void machineDecisionHasNoChat(String locale, String key, String leave, String reason) throws Exception {
        serve(setupEnvelopeWithRole("Q-016").replace("\"scope\": \"project_setup\"", "\"scope\": \"machine\""), openChat());

        var code = run(locale, key + "\n\n" + leave + "\n", "answer", "Q-016", "-i");

        assertAll(
                            () -> assertEquals(3, code, err.toString()),
                            () -> assertTrue(out.toString().contains(reason), out.toString()),
                            () -> assertTrue(requests.stream().noneMatch(request -> request.endsWith("/chat")),
                                                requests.toString()));
    }

    @Test
    @DisplayName("a question the setup's workflow raised itself is refused with the catalogue text")
    void setupQuestionWithoutRoleIsRefused() throws Exception {
        serve(setupEnvelope(), openChat());
        var code = run("en", "h\n\nq\n", "answer", "Q-031", "-i");
        assertAll(
                            () -> assertEquals(3, code, err.toString()),
                            () -> assertTrue(out.toString().contains(
                                                                    "This question comes from the setup itself: no planning role can chat about it."),
                                                out.toString()));
    }

    @Test
    @DisplayName("a proposed answer reaches interpret unchanged and answering ends the chat")
    void proposedAnswerReachesInterpret() throws Exception {
        var after = "merge main into the branch, " + Generators.letterStrings(4, 8).next();
        serve(planEnvelope(), answerProposal(after));
        var code = run("en", "h\n\n\n\n", "answer", "Q-007", "-i");
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(List.of(after), interpreted, interpreted.toString()),
                            () -> assertTrue(requests.contains("POST " + chatPath() + "/proposal/accept"),
                                                requests.toString()),
                            () -> assertTrue(requests.contains("POST " + decisionPath() + "/answer"),
                                                requests.toString()),
                            () -> assertTrue(requests.contains("POST " + chatPath() + "/end"), requests.toString()));
    }

    @Test
    @DisplayName("the held prompt while the role writes offers chat, later and help alone")
    void heldPromptWhileWriting() throws Exception {
        serve(planEnvelope(), writingChat());
        var code = run("en", "h\n\nl\n", "answer", "Q-007", "-i");
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("Answer once the reply has finished."),
                                                out.toString()),
                            () -> assertTrue(terminalText.toString().contains("h) chat   l) later   ?"),
                                                terminalText.toString()));
    }

    @Test
    @DisplayName("the held prompt with a proposal open says the proposal decides it")
    void heldPromptWithProposalOpen() throws Exception {
        serve(planEnvelope(), openProposalChat());
        var code = run("en", "h\nq\nl\n", "answer", "Q-007", "-i");
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains(
                                                "Answer once the proposal is accepted or rejected."), out.toString()));
    }

    @Test
    @DisplayName("CR2-126: with LANG=C the chat opened from a decision keeps every line of its head on a line of its own")
    void chatKeepsItsLinesInPlainSigns() throws Exception {
        serve(planEnvelope(), openProposalChat());

        var code = runIn("C", "h\nq\nl\n", "answer", "Q-007", "-i");

        var lines = out.toString().lines().toList();
        var head = lines.stream().filter(line -> line.startsWith("Chat - ")).findFirst();
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(head.isPresent(), "the head of the chat starts a line: " + out),
                            () -> assertFalse(head.orElse("").contains("Answer once"),
                                                "the head and the held prompt are two lines: " + out),
                            () -> assertTrue(lines.stream().anyMatch(
                                                "Answer once the proposal is accepted or rejected."::equals), out.toString()),
                            () -> assertTrue(out.toString().chars().allMatch(character -> character < 0x80), out.toString()));
    }

    @Test
    @DisplayName("a chat the runtime refuses is printed and the decision stays answerable")
    void chatRefusedKeepsTheDecision() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("GET".equals(request.method()) && request.target().equals(decisionPath())) {
                response.json(200, planEnvelope());
            } else if (request.target().endsWith("/chat")) {
                response.json(409, "{\"message\":\"no configuration of implement qualifies yet\"}");
            } else if (request.target().endsWith("/answer")) {
                postedBodies.add(request.bodyText());
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, decisionPath()));

        var code = run("en", "h\n1\n", "answer", "Q-007", "-i");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("no configuration of implement qualifies yet"),
                                                out.toString()),
                            () -> assertEquals(1, postedBodies.size(), postedBodies.toString()));
    }

    @Test
    @DisplayName("a setup question that names its asking role opens its workspace chat")
    void setupQuestionWithRoleOpensItsWorkspaceChat() throws Exception {
        var question = "Q-" + Generators.integers(100, 999).next();
        var workspaceChat = "/api/v1/projects/" + projectId + "/workspace/decisions/" + question + "/chat";
        fixture.start(OpenDecisions.listing((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method()) && request.target().endsWith("/" + question)) {
                response.json(200, setupEnvelopeWithRole(question));
            } else if (workspaceChat.equals(request.target())) {
                response.json(200, """
                                    {"id":"C-1","subject":{"kind":"decision","id":"%s/%s"},
                                     "role":{"name":"enrich","model":"sonnet"},"scope":"decision",
                                     "state":"chat.turn","context":{"knows":[],"as_of":"2026-10-19T10:00:05Z"},
                                     "turns":[]}
                                    """.formatted(projectId, question));
            } else {
                response.send(404, null, "");
            }
        }, workspaceChat.replace("/chat", "")));

        var code = run("en", "h\nq\nl\n", "answer", question, "-i");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(requests.contains("POST " + workspaceChat), requests.toString()),
                            () -> assertTrue(out.toString().contains("with enrich"), out.toString()));
    }

    @Test
    @DisplayName("r) reject drops the open proposal and the chat goes on")
    void rejectDropsTheProposal() throws Exception {
        serve(planEnvelope(), answerProposal("merge main into the branch"));
        var code = run("en", "h\nr\nq\nl\n", "answer", "Q-007", "-i");

        var asked = terminalText.toString().split(Pattern.quote("Answer in these words?"), -1).length - 1;
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(requests.contains("POST " + chatPath() + "/proposal/reject"),
                                                requests.toString()),
                            () -> assertFalse(requests.contains("POST " + chatPath() + "/proposal/accept"),
                                                requests.toString()),
                            () -> assertEquals(1, asked,
                                                "the rejected proposal is not asked a second time: " + terminalText));
    }

    @Test
    @DisplayName("the answered-elsewhere notice names the decision when the chat ends with it")
    void answeredElsewherePrintsItsNotice() throws Exception {
        var turnPosted = new CountDownLatch(1);
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            requests.add(request.method() + " " + target);
            if ("GET".equals(request.method()) && target.equals(decisionPath())) {
                response.json(200, planEnvelope());
            } else if (target.equals("/api/v1/plans/" + planId + "/events")) {
                // The end is written once the chat posted its turn: by then the chat exists and the
                // follower is reading for it, which is the state an event needs to be taken. An end
                // written earlier is lost, and that is the race a loaded runner loses. The duplicate
                // is one chat's end, deduplicated by the follower.
                try (var stream = response.events(200)) {
                    if (!turnPosted.await(10, TimeUnit.SECONDS)) {
                        return;
                    }
                    var end = "{\"chat_id\":\"C-1\",\"ended_by\":\"answered_elsewhere\"}";
                    stream.send("chat.ended", end);
                    stream.send("chat.ended", end);
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                }
            } else if (target.equals(chatPath() + "/turns")) {
                response.json(202, "{\"turn_id\":\"T-9\"}");
                turnPosted.countDown();
            } else if (target.equals(chatPath())) {
                response.json(200, openChat());
            } else {
                response.send(404, null, "");
            }
        }, decisionPath()));

        var message = "m-" + Generators.letterStrings(4, 8).next();
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "en_US.UTF-8");
        var outcome = new AtomicReference<Integer>();
        var failure = new AtomicReference<Throwable>();

        try (var terminal = VirtualScreenTerminal.create(120, 30)) {
            var context = new OperatorContext(environment, tempDir, true,
                                ClientEnvironment.capture(environment), terminal::terminal, null);
            var runner = Thread.ofPlatform().start(() -> {
                try {
                    outcome.set(PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                                        new String[]{"answer", "Q-007", "-i"}));
                }
                // cui-rewrite:disable InvalidExceptionUsageRecipe
                catch (RuntimeException failed) {
                    failure.set(failed);
                }
            });
            // What is typed before the dialogue reads is discarded, so the first key waits for the prompt.
            awaitDrawn(terminal, "l) later");
            terminal.type("h\n" + message + "\n\n");
            awaitDrawn(terminal, "is answered; the chat has ended with it");
            terminal.endOfInput();
            runner.join(5_000);
            assertFalse(runner.isAlive(), "the decision did not leave after the notice: " + terminal.rawOutput());
            rethrow(failure.get());
        }

        var code = outcome.get();
        assertAll(
                            () -> assertEquals(0, code == null ? -1 : code, requests + " / " + err),
                            () -> assertTrue(out.toString().contains("Q-007 is answered; the chat has ended with it."),
                                                requests + " / " + out));
    }

    @Test
    @DisplayName("a hold the chat sees cleared prints its line at the next prompt")
    void holdReleasePrintsItsNotice() throws Exception {
        var turnPosted = new CountDownLatch(1);
        fixture.start((request, response) -> {
            var target = request.target();
            requests.add(request.method() + " " + target);
            if (target.equals("/api/v1/plans/" + planId + "/events")) {
                // The notice and the reply are on the stream once the chat posted its turn: the
                // dialogue prints the notice at the next prompt.
                try (var stream = response.events(200)) {
                    assertTrue(turnPosted.await(5, TimeUnit.SECONDS), "the turn was posted before the notice");
                    stream.send("chat.turn.completed", holdClearedNotice());
                    stream.send("chat.turn.completed", completedReply("T-10"));
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                }
            } else if (target.equals(chatPath() + "/turns")) {
                response.json(202, "{\"turn_id\":\"T-9\"}");
                turnPosted.countDown();
            } else if (target.equals(chatPath())) {
                response.json(200, openChat());
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "en_US.UTF-8");
        var message = "m-" + Generators.letterStrings(4, 8).next();
        var outcome = new AtomicReference<WorkChatDialogue.Outcome>();
        String drawn;

        try (var terminal = VirtualScreenTerminal.create(120, 30)) {
            var context = new OperatorContext(environment, tempDir, true,
                                ClientEnvironment.capture(environment), terminal::terminal, null);
            var prompt = new StartPrompt(context, new PrintWriter(out), context.clientEnvironment().locale(), false);
            terminal.type(message + "\n\n");
            var failure = new AtomicReference<Throwable>();
            var runner = Thread.ofPlatform().start(() -> {
                try {
                    outcome.set(WorkChatDialogue.runOutcome(context, prompt, "plan-decision",
                                        planId + "/" + QUESTION, null));
                }
                // cui-rewrite:disable InvalidExceptionUsageRecipe
                catch (IOException | RuntimeException failed) {
                    failure.set(failed);
                }
            });
            awaitDrawn(terminal, "hold cleared");
            terminal.endOfInput();
            runner.join(5_000);
            assertFalse(runner.isAlive(), "the chat did not leave after the notice: " + terminal.rawOutput());
            rethrow(failure.get());
            drawn = terminal.rawOutput();
        }

        var code = outcome.get();
        var text = out + "\n" + drawn;
        assertAll(
                            () -> assertEquals(0, code == null ? -1 : code.exitCode(), requests + " / " + err),
                            () -> assertTrue(code != null && code.sent(), "the message was sent, and the outcome says so"),
                            () -> assertTrue(text.contains("hold cleared: the branch is free"), text));
    }

    @Test
    @DisplayName("Ctrl+C leaves the chat and sends nothing")
    void ctrlCLeavesWithNothingSent() throws Exception {
        fixture.start((request, response) -> {
            var target = request.target();
            requests.add(request.method() + " " + target);
            if (target.equals(chatPath())) {
                response.json(200, openChat());
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "en_US.UTF-8");
        var outcome = new AtomicReference<WorkChatDialogue.Outcome>();

        try (var terminal = VirtualScreenTerminal.create(120, 30)) {
            var context = new OperatorContext(environment, tempDir, true,
                                ClientEnvironment.capture(environment), terminal::terminal, null);
            var prompt = new StartPrompt(context, new PrintWriter(out), context.clientEnvironment().locale(), false);
            var subject = planId + "/" + QUESTION;
            var failure = new AtomicReference<Throwable>();
            var runner = Thread.ofPlatform().start(() -> {
                try {
                    outcome.set(WorkChatDialogue.runOutcome(context, prompt, "plan-decision", subject, null));
                }
                // cui-rewrite:disable InvalidExceptionUsageRecipe
                catch (IOException | RuntimeException failed) {
                    failure.set(failed);
                }
            });
            awaitDrawn(terminal, "you ");
            // The operator's Ctrl+C arrives while the chat waits for a line: the signal the terminal
            // forwards, raised again until the reader that reads it has installed its handler.
            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (runner.isAlive() && System.nanoTime() < deadline) {
                terminal.terminal().raise(Terminal.Signal.INT);
                terminal.type("\u0003");
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
            }
            runner.join(5_000);
            assertFalse(runner.isAlive(), "the chat did not leave after Ctrl+C: " + terminal.rawOutput());
            rethrow(failure.get());
            terminal.endOfInput();
        }

        var code = outcome.get();
        assertAll(
                            () -> assertEquals(130, code == null ? -1 : code.exitCode(),
                                                "Ctrl+C leaves the chat: " + requests),
                            () -> assertFalse(requests.contains("POST " + chatPath() + "/turns"),
                                                requests.toString()));
    }

    /**
     * @param terminal the terminal a verb draws on
     * @param marker   the text the verb prints when it asks
     */
    private void awaitDrawn(VirtualScreenTerminal terminal, String marker) {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            if (out.toString().contains(marker)
                                || String.join("\n", terminal.screen().lines()).contains(marker)) {
                return;
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
        }
        throw new AssertionError(marker + " was never drawn: " + out + " / " + requests + " / "
                            + terminal.rawOutput());
    }

    /**
     * Rethrows what a worker failed with, so a dialogue that threw after printing the awaited line
     * still fails the test.
     *
     * @param failure what the worker captured, or {@code null}
     */
    private static void rethrow(@Nullable Throwable failure) {
        if (failure instanceof RuntimeException runtime) {
            throw runtime;
        }
        if (failure != null) {
            throw new AssertionError("the dialogue failed: " + failure, failure);
        }
    }

    private String holdClearedNotice() {
        return """
                            {"chat_id":"C-1","turn_id":"T-8","kind":"notice","status":"complete",
                             "untrusted":false,"text":"","refs":[],
                             "lines":[{"key":"chat.line.hold_cleared","args":{"reason":"the branch is free"},
                                       "refs":[],"at":"2026-10-19T10:00:20Z"}]}
                            """;
    }

    private static String completedReply(String turnId) {
        return """
                            {"chat_id":"C-1","turn_id":"%s","kind":"message","status":"complete",
                             "untrusted":false,"text":"answered","refs":[]}
                            """.formatted(turnId);
    }

    private String setupEnvelopeWithRole(String question) {
        return """
                            {
                              "id": "%1$s", "revision": 1, "title": "Describe the generated sources",
                              "subject": "setup of %2$s", "scope": "project_setup",
                              "asking_phase": "descriptions", "asking_role": "enrich", "blocks": "setup",
                              "reversibility": "reversible", "project": "%2$s", "is_waiver": false,
                              "parts": [{
                                "part_id": "1", "question": "Describe them?",
                                "allow_own_words": true,
                                "options": [{"key": "1", "label": "yes"}, {"key": "2", "label": "no"}]
                              }]
                            }
                            """.formatted(question, projectId);
    }

    private List<String> requests = new CopyOnWriteArrayList<>();

    private void reset() {
        out = new StringWriter();
        err = new StringWriter();
        terminalText = new StringWriter();
        postedBodies.clear();
        interpreted.clear();
        requests = new CopyOnWriteArrayList<>();
    }

    private void serve(String envelope, String chat) throws IOException {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            var method = request.method();
            requests.add(method + " " + target);
            if ("GET".equals(method) && OPEN_DECISION.matcher(target).matches()) {
                response.json(200, envelope);
            } else if ((decisionPath() + "/interpret").equals(target)) {
                var words = String.valueOf(JsonTree.asObject(JsonTree.parse(request.bodyText())).get("words"));
                interpreted.add(words);
                response.json(200, "{\"interpretation_type\":\"own_option\",\"read_back_text\":\""
                                    + words.replace("\"", "") + "\"}");
            } else if ((decisionPath() + "/answer").equals(target)
                                || (setupPath() + "/answer").equals(target)) {
                postedBodies.add(request.bodyText());
                response.json(200, "{\"ok\":true}");
            } else if (target.endsWith("/chat/proposal/reject")) {
                // The rejected proposal is gone and the chat goes on: the next step asks for a message.
                response.json(200, openChat());
            } else if (target.endsWith("/chat/end") || target.endsWith("/chat/proposal/accept")
                                || target.endsWith("/chat/proposal/reject")) {
                response.json(200, chat);
            } else if (target.endsWith("/chat/turns")) {
                response.json(202, "{\"turn_id\":\"T-10\"}");
            } else if (target.endsWith("/chat")) {
                response.json(200, chat);
            } else {
                response.send(404, null, "");
            }
        }, decisionPath(), setupPath(), "/api/v1/plans/" + planId + "/decisions/WR-2", "/api/v1/machine/decisions/Q-016"));
    }

    private int run(String language, String input, String... args) {
        return runIn("de".equals(language) ? "de_DE.UTF-8" : "en_US.UTF-8", input, args);
    }

    private int runIn(String lang, String input, String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.remove("LC_ALL");
        environment.remove("LC_CTYPE");
        environment.put("LANG", lang);
        var terminalBytes = new ByteArrayOutputStream();
        InputStream inStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        var termProvider = (OperatorContext.TerminalProvider) () -> new DumbTerminal(inStream, terminalBytes);
        var context = new OperatorContext(environment, tempDir, true,
                            ClientEnvironment.capture(environment), termProvider, null);
        var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        terminalText.write(terminalBytes.toString(StandardCharsets.UTF_8));
        return code;
    }

    private String decisionPath() {
        return "/api/v1/plans/" + planId + "/decisions/" + QUESTION;
    }

    private String setupPath() {
        return "/api/v1/projects/" + projectId + "/workspace/decisions/Q-031";
    }

    private String chatPath() {
        return "/api/v1/plans/" + planId + "/decisions/" + QUESTION + "/chat";
    }

    private String planEnvelope() {
        return """
                            {
                              "id": "%1$s", "revision": 1, "title": "Resolve rebase conflict",
                              "subject": "plan %2$s", "scope": "plan", "asking_phase": "execute",
                              "asking_role": "implement", "blocks": "plan", "reversibility": "reversible",
                              "plan": "%2$s", "project": "%3$s", "is_waiver": false,
                              "parts": [{
                                "part_id": "1", "question": "How should the conflict be resolved?",
                                "recommendation": "2", "recommending_role": "implement",
                                "recommendation_rationale": "Keeps history linear",
                                "allow_own_words": true, "allow_note": true,
                                "options": [{"key": "1", "label": "Merge main into the branch"},
                                            {"key": "2", "label": "Rebase onto main"}]
                              }]
                            }
                            """.formatted(QUESTION, planId, projectId);
    }

    private String waiverEnvelope() {
        return """
                            {
                              "id": "WR-2", "revision": 1, "title": "Waive the integration tests",
                              "subject": "plan %1$s", "scope": "plan", "blocks": "plan",
                              "reversibility": "reversible", "is_waiver": true, "waiver_gate": "ci_check:integration-tests",
                              "waiver_reason": "The test needs a second machine the CI does not have.",
                              "plan": "%1$s", "project": "%2$s", "parts": []
                            }
                            """.formatted(planId, projectId);
    }

    private String setupEnvelope() {
        return """
                            {
                              "id": "Q-031", "revision": 1, "title": "Describe the generated sources",
                              "subject": "setup of %1$s", "scope": "project_setup",
                              "asking_phase": "descriptions", "blocks": "setup", "reversibility": "reversible",
                              "project": "%1$s", "is_waiver": false,
                              "parts": [{
                                "part_id": "1", "question": "Should the generated sources be described as a module of their own?",
                                "allow_own_words": true,
                                "options": [{"key": "1", "label": "yes"}, {"key": "2", "label": "no, with pm-api"}]
                              }]
                            }
                            """.formatted(projectId);
    }

    private String openChat() {
        return chat(null);
    }

    private String answerProposal(String after) {
        return chat("""
                            "proposal": {"turn_id": "T-9", "reply_turn_id": "T-8", "kind": "answer",
                              "summary": "an answer in your words", "after": "%s", "state": "open"},"""
                            .formatted(after));
    }

    private String openProposalChat() {
        return answerProposal("merge main into the branch");
    }

    private String writingChat() {
        return """
                            {"id": "C-1", "subject": {"kind": "decision", "id": "%1$s/%2$s"},
                             "role": {"name": "implement", "model": "sonnet"}, "scope": "decision",
                             "state": "chat.reply",
                             "context": {"knows": [], "as_of": "2026-10-19T10:00:05Z"},
                             "turns": [
                               {"turn_id": "T-1", "kind": "message", "author": "operator", "status": "complete",
                                "format": "plain", "untrusted": false, "text": "What does a rebase mean?",
                                "steps": [], "refs": [], "at": "2026-10-19T10:00:00Z"},
                               {"turn_id": "T-2", "kind": "message", "author": "implement", "status": "streaming",
                                "format": "plain", "untrusted": false, "model": "sonnet", "text": "",
                                "steps": [], "refs": [], "at": "2026-10-19T10:00:05Z"}
                             ]}
                            """.formatted(planId, QUESTION);
    }

    private String chat(String proposal) {
        return """
                            {"id": "C-1", "subject": {"kind": "decision", "id": "%1$s/%2$s"},
                             "role": {"name": "implement", "model": "sonnet"}, "scope": "decision",
                             "state": "chat.turn",
                             "context": {"knows": [], "as_of": "2026-10-19T10:00:05Z"},
                             %3$s
                             "turns": []}
                            """.formatted(planId, QUESTION, proposal == null ? "" : proposal);
    }
}
