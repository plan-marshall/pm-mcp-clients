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
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The answer dialogue loses nothing the operator typed and hides nothing the runtime said
 * ({@code doc/design/terminal-client/14-transcripts-decisions.adoc}): the prompt held by the chat, a
 * waiver refused {@code conflict}, words that could not be interpreted, votes without a consensus and an
 * act whose connection breaks.
 */
@DisplayName("AnswerCommand loses nothing and hides nothing")
@EnableGeneratorController
@Timeout(60)
class AnswerLosesNothingTest {

    private static final String QUESTION = "Q-007";
    private static final String WAIVER = "WR-2";
    private static final String CONFLICT = "{\"error\":\"conflict\"}";
    private static final String ACCEPTED = "{\"ok\":true}";

    @TempDir
    Path tempDir;

    private final String planId = "pln-" + lower();
    private final String projectId = "prj-" + lower();
    private final String title = "ttl-" + lower();
    private final String question = "qst-" + lower() + "?";
    private final String rationale = "rsn-" + lower();
    private final String firstLabel = "one-" + lower();
    private final String secondLabel = "two-" + lower();
    private final CopyOnWriteArrayList<String> posted = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<String> interpreted = new CopyOnWriteArrayList<>();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicBoolean writing = new AtomicBoolean(true);
    /** Whether the chat holds an open proposal, which stays open when the chat ends. */
    private final AtomicBoolean proposed = new AtomicBoolean();
    private final StringWriter out = new StringWriter();
    private final StringWriter err = new StringWriter();
    private RuntimeFixture fixture;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
    }

    @AfterEach
    void tearDown() throws Exception {
        fixture.close();
    }

    @Nested
    @DisplayName("(a) the prompt while the chat holds the decision")
    @EnableGeneratorController
    class Held {

        private Thread dialogue = Thread.currentThread();

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | h | l | is not offered here: h, l, ?, q",
                            "de | t | s | wird hier nicht angeboten: t, s, ?, v"})
        @DisplayName("an input that is not offered is answered with one line that names the keys")
        void unknownKey(String locale, String chat, String later, String line) throws Exception {
            serve(decision(1, null));
            var typed = "9" + lower();

            var code = run(locale, chat + "\n\n" + typed + "\n" + later + "\n", QUESTION);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains(typed + " " + line), out.toString()));
        }

        @ParameterizedTest(name = "{0}: {2}")
        @CsvSource(delimiter = '|', value = {
                            "en | h | q | Left Q-007. Nothing was sent.",
                            "de | t | v | Verlassen: Q-007. Es wurde nichts gesendet."})
        @DisplayName("the leave key leaves")
        void leaveKey(String locale, String chat, String leave, String line) throws Exception {
            serve(decision(1, null));

            var code = run(locale, chat + "\n\n" + leave + "\n", QUESTION);

            var held = "de".equals(locale) ? "Antworte, sobald" : "Answer once";
            assertAll(
                                () -> assertEquals(3, code, err.toString()),
                                () -> assertTrue(out.toString().contains(line), out.toString()),
                                () -> assertEquals(1, count(out.toString(), held), "asked once: " + out));
        }

        @ParameterizedTest(name = "{0}: {2}")
        @CsvSource(delimiter = '|', value = {
                            "en | h | l | – Q-007 is closed; the chat has ended with it. | stays open",
                            "de | t | s | – Q-007 ist geschlossen; der Chat endet mit ihr. | bleibt offen"})
        @DisplayName("later says that the decision was closed meanwhile, never that it stays open")
        void laterOnAClosedDecision(String locale, String chat, String later, String line, String open) throws Exception {
            closeOnceHeld();

            var code = run(locale, chat + "\n\n" + later + "\n", QUESTION);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains(line), out.toString()),
                                () -> assertFalse(out.toString().contains(open), out.toString()));
        }

        @Test
        @DisplayName("once the reply has ended the decision is asked again without a key")
        void replyEndsWhileThePromptWaits() throws Exception {
            var ended = new CountDownLatch(1);
            serveHeld(ended, () -> decision(1, null));

            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = answering(terminal);
                await(terminal, "Answer once the reply has finished.");
                writing.set(false);
                ended.countDown();

                await(terminal, "2) " + secondLabel, 3);
                await(terminal, "m) add a note", 2);
                terminal.type("1\n");
                assertTrue(awaitExit(code), terminal.rawOutput());

                assertAll(
                                    () -> assertEquals(0, code.get(), err.toString()),
                                    () -> assertEquals(1, posted.size(), posted.toString()),
                                    () -> assertTrue(posted.getFirst().contains("\"1\""), posted.toString()));
            }
        }

        @ParameterizedTest(name = "found by the key {0}")
        @ValueSource(strings = {"", "?\n"})
        @DisplayName("an Enter typed before the decision stands there again accepts no recommendation")
        void typedBeforeTheDecisionIsShown(String key) throws Exception {
            var ended = new CountDownLatch(1);
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var pressed = new AtomicBoolean();
                serveHeld(ended, () -> {
                    if (!writing.get() && pressed.compareAndSet(false, true)) {
                        terminal.typeAhead("\n");
                    }
                    return decision(1, "unanimous");
                });
                var code = answering(terminal);
                await(terminal, "Answer once the reply has finished.");
                writing.set(false);
                if (key.isEmpty()) {
                    ended.countDown();
                } else {
                    terminal.type(key);
                }

                await(terminal, "m) add a note", 2);
                terminal.type("l\n");
                assertTrue(awaitExit(code), terminal.rawOutput());
                ended.countDown();

                assertAll(
                                    () -> assertEquals(List.of(), posted),
                                    () -> assertTrue(out.toString().contains("Q-007 stays open"), out.toString()));
            }
        }

        @ParameterizedTest(name = "revision {0}, then {1}")
        @CsvSource({"1, ''", "2, 1"})
        @DisplayName("what stands at the prompt when the hold ends stays there, unless the decision changed")
        void halfTypedLine(int revision, String rest) throws Exception {
            var ended = new CountDownLatch(1);
            serveHeld(ended, () -> decision(writing.get() ? 1 : revision, null));
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = answering(terminal);
                await(terminal, "Answer once the reply has finished.");
                terminal.type("1");
                assertTrue(waitFor(() -> terminal.lines().stream().anyMatch(line -> line.stripTrailing().endsWith("› 1"))),
                                    terminal.lines().toString());
                writing.set(false);
                ended.countDown();

                await(terminal, "m) add a note", 2);
                terminal.type(rest + "\n");
                assertTrue(awaitExit(code), terminal.rawOutput());

                assertAll(
                                    () -> assertEquals(1, posted.size(), posted.toString()),
                                    () -> assertTrue(posted.getFirst().contains("\"1\""), posted.toString()));
            }
        }

        @ParameterizedTest(name = "answered {0}")
        @ValueSource(ints = {200, 404})
        @DisplayName("the end of the reply is noticed also where its events break off")
        void eventsBreakOff(int status) throws Exception {
            fixture.start(OpenDecisions.listing((request, response) -> {
                if (request.target().endsWith("/events")) {
                    response.events(status).close();
                } else {
                    answer(request, response, decision(1, null));
                }
            }, decisionPath(QUESTION)));
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = answering(terminal);
                await(terminal, "Answer once the reply has finished.");
                writing.set(false);

                await(terminal, "m) add a note", 2);
                terminal.type("1\n");
                assertTrue(awaitExit(code), terminal.rawOutput());

                assertEquals(1, posted.size(), posted.toString());
            }
        }

        @ParameterizedTest(name = "found by the key {0}")
        @ValueSource(strings = {"", "?\n"})
        @DisplayName("a chat that cannot be read holds on: no answer is offered while the reply can go on")
        void unreadableChatHoldsOn(String key) throws Exception {
            var readable = new AtomicBoolean(true);
            var refused = new AtomicInteger();
            fixture.start(OpenDecisions.listing((request, response) -> {
                if (request.target().endsWith("/events")) {
                    response.json(503, "{\"error\":\"internal_error\"}");
                } else if (request.target().equals(chatPath()) && !readable.get()) {
                    refused.incrementAndGet();
                    response.json(503, "{\"error\":\"internal_error\"}");
                } else {
                    answer(request, response, decision(1, null));
                }
            }, decisionPath(QUESTION)));
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = answering(terminal);
                await(terminal, "Answer once the reply has finished.");
                readable.set(false);
                terminal.type(key);
                assertTrue(waitFor(() -> refused.get() >= 4), "the chat was not read again");
                var answers = count(out + terminal.rawOutput(), "m) add a note");
                readable.set(true);
                writing.set(false);

                await(terminal, "m) add a note", 2);
                terminal.type("l\n");
                assertTrue(awaitExit(code), terminal.rawOutput());

                assertEquals(1, answers, "every answer was offered while the chat could not be read");
            }
        }

        @Test
        @DisplayName("a chat that cannot be read right after it was left holds the decision")
        void unreadableRightAfterTheChat() throws Exception {
            var left = new AtomicBoolean();
            fixture.start(OpenDecisions.listing((request, response) -> {
                if (request.target().endsWith("/events")) {
                    response.json(503, "{\"error\":\"internal_error\"}");
                } else if (request.target().equals(chatPath()) && left.get()) {
                    response.json(503, "{\"error\":\"internal_error\"}");
                } else {
                    answer(request, response, decision(1, null));
                }
            }, decisionPath(QUESTION)));
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = dialogue(terminal, QUESTION);
                await(terminal, "h) chat");
                terminal.type("h\n");
                awaitChat(terminal);
                left.set(true);
                terminal.type("q\n");

                await(terminal, "l) later", 2);
                var held = count(out + terminal.rawOutput(), "Answer once the reply has finished.");
                terminal.type("l\n");
                assertTrue(awaitExit(code), terminal.rawOutput());

                assertEquals(1, held, out + terminal.rawOutput());
            }
        }

        @Test
        @DisplayName("the hold never starts a runtime that was stopped, and goes on once one runs again")
        void stoppedRuntimeStaysStopped() throws Exception {
            var started = tempDir.resolve("started");
            var daemon = Files.createDirectories(tempDir.resolve("home/bin")).resolve("pm-mcpd");
            Files.writeString(daemon, "#!/bin/sh\necho started >> '" + started + "'\n");
            Files.setPosixFilePermissions(daemon, PosixFilePermissions.fromString("rwx------"));
            var handler = OpenDecisions.listing((request, response) -> {
                if (request.target().endsWith("/events")) {
                    response.json(503, "{\"error\":\"internal_error\"}");
                } else {
                    answer(request, response, decision(1, null));
                }
            }, decisionPath(QUESTION));
            fixture.start(handler);
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = dialogue(terminal, QUESTION, Map.of("PM_MCP_HOME", tempDir.resolve("home").toString()));
                await(terminal, "h) chat");
                terminal.type("h\n");
                awaitChat(terminal);
                terminal.type("q\n");
                await(terminal, "Answer once the reply has finished.");
                fixture.stop();
                // Each input that is not offered reads the hold again before the prompt stands there once more.
                terminal.type("9\n");
                await(terminal, "is not offered here");
                await(terminal, "Answer once the reply has finished.", 2);
                var starts = Files.exists(started);
                writing.set(false);
                fixture.start(handler);

                await(terminal, "m) add a note", 2);
                terminal.type("l\n");
                assertTrue(awaitExit(code), terminal.rawOutput());

                assertFalse(starts, "the held prompt started the runtime");
            }
        }

        @Test
        @DisplayName("an Enter typed before the first part stands there again after a refusal accepts nothing")
        void typedBeforeARefusedAnswerIsAskedAgain() throws Exception {
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                fixture.start(OpenDecisions.listing((request, response) -> {
                    if (request.target().endsWith("/answer")) {
                        posted.add(request.bodyText());
                        terminal.typeAhead("\n");
                        response.json(422, "{\"error\":\"invalid_answer\"}");
                    } else {
                        answer(request, response, decision(1, "unanimous"));
                    }
                }, decisionPath(QUESTION)));
                var code = dialogue(terminal, QUESTION);
                await(terminal, "m) add a note");
                terminal.type("1\n");

                await(terminal, "m) add a note", 2);
                terminal.type("l\n");
                assertTrue(awaitExit(code), terminal.rawOutput());

                assertEquals(1, posted.size(), posted.toString());
            }
        }

        @Test
        @DisplayName("what was typed before a changed waiver request stands there waives nothing")
        void typedBeforeAChangedWaiver() throws Exception {
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                fixture.start(OpenDecisions.listing((request, response) -> {
                    if (request.target().endsWith("/answer")) {
                        posted.add(request.bodyText());
                        terminal.typeAhead("y\n\n");
                        response.json(409, CONFLICT);
                    } else {
                        answer(request, response, waiver(1 + posted.size(), lower()));
                    }
                }, decisionPath(WAIVER)));
                var code = dialogue(terminal, WAIVER);
                await(terminal, "y) waive");
                terminal.type("y\n");
                await(terminal, "eason", 2);
                terminal.type(lower() + "\n");

                await(terminal, "y) waive", 2);
                terminal.type("l\n");
                assertTrue(awaitExit(code), terminal.rawOutput());

                assertEquals(1, posted.size(), posted.toString());
            }
        }

        @Test
        @DisplayName("what was typed before a refused waiver is asked again does not send it again")
        void typedBeforeARefusedWaiverIsAskedAgain() throws Exception {
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                fixture.start(OpenDecisions.listing((request, response) -> {
                    if (request.target().endsWith("/answer")) {
                        posted.add(request.bodyText());
                        terminal.typeAhead("y\n\n");
                        response.json(422, "{\"error\":\"invalid_answer\"}");
                    } else {
                        answer(request, response, waiver(1, lower()));
                    }
                }, decisionPath(WAIVER)));
                var code = dialogue(terminal, WAIVER);
                await(terminal, "y) waive");
                terminal.type("y\n");
                await(terminal, "eason", 2);
                terminal.type(lower() + "\n");

                await(terminal, "y) waive", 2);
                terminal.type("l\n");
                assertTrue(awaitExit(code), terminal.rawOutput());

                assertEquals(1, posted.size(), posted.toString());
            }
        }

        @Test
        @DisplayName("Ctrl+C leaves the dialogue and sends nothing")
        void interruptLeaves() throws Exception {
            var ended = new CountDownLatch(1);
            serveHeld(ended, () -> decision(1, null));
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = answering(terminal);
                await(terminal, "Answer once the reply has finished.");
                await(terminal, "l) later", 2);
                terminal.terminal().raise(Terminal.Signal.INT);
                terminal.type("\u0003");

                assertTrue(awaitExit(code), terminal.rawOutput());
                ended.countDown();

                assertAll(
                                    () -> assertEquals(130, code.get(), out.toString()),
                                    () -> assertEquals(List.of(), posted));
            }
        }

        @Test
        @DisplayName("an interrupt of the program ends the dialogue and sends nothing")
        void programInterrupted() throws Exception {
            var ended = new CountDownLatch(1);
            serveHeld(ended, () -> decision(1, null));
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = answering(terminal);
                await(terminal, "Answer once the reply has finished.");
                await(terminal, "l) later", 2);
                dialogue.interrupt();

                assertTrue(awaitExit(code), terminal.rawOutput());
                ended.countDown();

                assertEquals(List.of(), posted);
            }
        }

        @Test
        @DisplayName("a decision closed while the prompt waits is told as closed without a key")
        void closedWhileThePromptWaits() throws Exception {
            var ended = new CountDownLatch(1);
            serveStream(ended, "chat.ended", "{\"chat_id\":\"C-1\",\"ended_by\":\"answered_elsewhere\"}");

            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = answering(terminal);
                await(terminal, "Answer once the reply has finished.");
                closed.set(true);
                writing.set(false);
                ended.countDown();

                assertTrue(awaitExit(code), terminal.rawOutput());

                assertAll(
                                    () -> assertEquals(0, code.get(), err.toString()),
                                    () -> assertTrue(out.toString().contains("– Q-007 is closed; the chat has ended with it."),
                                                        out.toString()));
            }
        }

        @Test
        @DisplayName("a decision closed while its proposal waits is told as closed without a key")
        void closedWhileTheProposalWaits() throws Exception {
            proposed.set(true);
            writing.set(false);
            var ended = new CountDownLatch(1);
            serveStream(ended, "chat.ended", "{\"chat_id\":\"C-1\",\"ended_by\":\"answered_elsewhere\"}");

            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = dialogue(terminal, QUESTION);
                await(terminal, "h) chat");
                terminal.type("h\n");
                await(terminal, "Answer in these words?");
                terminal.type("q\n");
                await(terminal, "Answer once the proposal is accepted or rejected.");
                closed.set(true);
                ended.countDown();

                assertTrue(awaitExit(code), terminal.rawOutput());

                assertTrue(out.toString().contains("– Q-007 is closed; the chat has ended with it."), out.toString());
            }
        }

        @Test
        @DisplayName("the prompt reads a key while the runtime has not answered the request for its events")
        void eventsNotAnswered() throws Exception {
            var left = new CountDownLatch(1);
            var chatLeft = new AtomicBoolean();
            fixture.start(OpenDecisions.listing((request, response) -> {
                if (!request.target().endsWith("/events")) {
                    answer(request, response, decision(1, null));
                } else if (chatLeft.get()) {
                    awaitQuietly(left);
                } else {
                    response.events(200).close();
                }
            }, decisionPath(QUESTION)));
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = dialogue(terminal, QUESTION);
                await(terminal, "h) chat");
                terminal.type("h\n");
                awaitChat(terminal);
                chatLeft.set(true);
                terminal.type("q\n");
                await(terminal, "Answer once the reply has finished.");
                terminal.type("q\n");

                assertTrue(awaitExit(code), terminal.rawOutput());
                assertTrue(out.toString().contains("Left Q-007. Nothing was sent."), out.toString());
                assertTrue(waitFor(() -> Thread.getAllStackTraces().keySet().stream()
                                    .noneMatch(thread -> "held-prompt-events".equals(thread.getName()))),
                                    "the request for the events ends with the prompt");
            } finally {
                left.countDown();
            }
        }

        @Test
        @DisplayName("the leave key leaves while the runtime has not answered whether the decision is still open")
        void closureCheckNotAnswered() throws Exception {
            var left = new CountDownLatch(1);
            var followed = new AtomicBoolean();
            var asked = new CountDownLatch(1);
            fixture.start(OpenDecisions.listing((request, response) -> {
                if (request.target().endsWith("/events")) {
                    followed.set(true);
                    try (var _ = response.events(200)) {
                        awaitQuietly(left);
                    }
                } else {
                    if (followed.get() && "GET".equals(request.method())) {
                        // The read that asks whether the decision is gone is not answered before the test ends.
                        asked.countDown();
                        awaitQuietly(left);
                    }
                    answer(request, response, decision(1, null));
                }
            }, decisionPath(QUESTION)));
            try (var terminal = VirtualScreenTerminal.create(160, 40)) {
                var code = dialogue(terminal, QUESTION);
                await(terminal, "h) chat");
                assertTrue(asked.await(30, TimeUnit.SECONDS), "the decision was not read again beside the prompt");
                terminal.type("q\n");

                assertTrue(awaitExit(code), terminal.rawOutput());
                assertEquals(3, code.get(), err.toString());
                assertTrue(out.toString().contains("Left Q-007. Nothing was sent."), out.toString());
                assertTrue(waitFor(() -> Thread.getAllStackTraces().keySet().stream()
                                    .noneMatch(thread -> "held-prompt-check".equals(thread.getName()))),
                                    "the unanswered read ends with the prompt");
            } finally {
                left.countDown();
            }
        }

        private static void awaitQuietly(CountDownLatch latch) {
            try {
                assertTrue(latch.await(30, TimeUnit.SECONDS), "the test has not ended");
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            }
        }

        private void closeOnceHeld() throws IOException {
            fixture.start(OpenDecisions.listing((request, response) -> {
                var target = request.target();
                if (target.equals(chatPath()) && "GET".equals(request.method())) {
                    // The chat still writes when it is left; the decision is closed right after.
                    response.json(200, chat());
                    closed.set(true);
                } else {
                    answer(request, response, decision(1, null));
                }
            }, decisionPath(QUESTION)));
        }

        /** Serves a decision whose chat writes until its reply ends. */
        private void serveHeld(CountDownLatch ended, Supplier<String> envelope) throws IOException {
            serveStream(ended, "chat.turn.completed", """
                                {"chat_id":"C-1","turn_id":"T-8","kind":"message","status":"complete",
                                 "untrusted":false,"text":"answered","refs":[]}""", envelope);
        }

        private void serveStream(CountDownLatch ended, String event, String data) throws IOException {
            serveStream(ended, event, data, () -> decision(1, null));
        }

        private void serveStream(CountDownLatch ended, String event, String data, Supplier<String> envelope)
                            throws IOException {
            fixture.start(OpenDecisions.listing((request, response) -> {
                if (request.target().equals("/api/v1/plans/" + planId + "/events")) {
                    try (var stream = response.events(200)) {
                        if (ended.await(20, TimeUnit.SECONDS)) {
                            stream.send(event, data);
                        }
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else if (request.target().equals(decisionPath(QUESTION)) && !closed.get()) {
                    response.json(200, envelope.get());
                } else {
                    answer(request, response, decision(1, null));
                }
            }, decisionPath(QUESTION)));
        }

        /** Runs the dialogue, opens the chat and leaves it while the role writes. */
        private AtomicInteger answering(VirtualScreenTerminal terminal) {
            var code = dialogue(terminal, QUESTION);
            await(terminal, "h) chat");
            terminal.type("h\n");
            awaitChat(terminal);
            terminal.type("q\n");
            return code;
        }

        /**
         * While the role writes, the chat's own prompt offers to stop the reply or to leave it running; a
         * chat whose events do not come through cannot follow the reply and asks for a message.
         */
        private void awaitChat(VirtualScreenTerminal terminal) {
            assertTrue(waitFor(() -> {
                var shown = terminal.rawOutput();
                return shown.contains("leave: the reply goes on") || shown.contains("you   \u203a");
            }), "the chat did not open: " + out + terminal.rawOutput());
        }

        private AtomicInteger dialogue(VirtualScreenTerminal terminal, String id) {
            return dialogue(terminal, id, Map.of());
        }

        private AtomicInteger dialogue(VirtualScreenTerminal terminal, String id, Map<String, String> more) {
            var code = new AtomicInteger(-1);
            var context = context("en", terminal::terminal, more);
            dialogue = Thread.ofPlatform().daemon(true).start(() -> code.set(PmOperator.execute(context,
                                new PrintWriter(out, true), new PrintWriter(err, true), new String[]{"answer", id, "-i"})));
            return code;
        }

        private boolean awaitExit(AtomicInteger code) {
            return waitFor(() -> code.get() >= 0);
        }

        private void await(VirtualScreenTerminal terminal, String text) {
            await(terminal, text, 1);
        }

        private void await(VirtualScreenTerminal terminal, String text, int times) {
            assertTrue(waitFor(() -> count(out + terminal.rawOutput(), text) >= times),
                                text + " was not shown " + times + " times: " + out + terminal.rawOutput());
        }
    }

    @Nested
    @DisplayName("(b) a waiver refused conflict")
    @EnableGeneratorController
    class WaiverConflict {

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | y | Something changed in the meantime: the decision was updated.",
                            "de | w | In der Zwischenzeit hat sich etwas geändert: Die Entscheidung wurde aktualisiert."})
        @DisplayName("prints the request as it stands now and offers the reason typed before")
        void printsTheRequestAndKeepsTheReason(String locale, String waive, String line) throws Exception {
            var before = "before " + lower();
            var now = "now " + lower();
            var reason = lower();
            fixture.start(OpenDecisions.listing((request, response) -> {
                if (request.target().endsWith("/answer")) {
                    posted.add(request.bodyText());
                    response.json(posted.size() == 1 ? 409 : 200, posted.size() == 1 ? CONFLICT : ACCEPTED);
                } else {
                    response.json(200, posted.isEmpty() ? waiver(1, before) : waiver(2, now));
                }
            }, decisionPath(WAIVER)));

            var code = run(locale, waive + "\n" + reason + "\n" + waive + "\n\n", WAIVER);

            var text = out.toString();
            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(text.contains(line), text),
                                () -> assertTrue(text.indexOf(now) > text.indexOf(line), text),
                                () -> assertEquals(2, posted.size(), posted.toString()),
                                () -> assertEquals(reason, member(posted.getLast(), "reason"), posted.toString()),
                                () -> assertEquals("2", member(posted.getLast(), "revision"), posted.toString()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | d | WR-2 is closed. Nothing was sent.",
                            "de | a | WR-2 ist geschlossen. Es wurde nichts gesendet."})
        @DisplayName("tells a request that is closed by now as closed")
        void tellsAClosedRequest(String locale, String decline, String line) throws Exception {
            fixture.start(OpenDecisions.listing((request, response) -> {
                if (request.target().endsWith("/answer")) {
                    posted.add(request.bodyText());
                    response.json(409, CONFLICT);
                } else if (posted.isEmpty()) {
                    response.json(200, waiver(1, lower()));
                } else {
                    response.json(404, "{\"error\":\"not_found\"}");
                }
            }, decisionPath(WAIVER)));

            var code = run(locale, decline + "\n" + lower() + "\n", WAIVER);

            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(out.toString().contains(line), out.toString()));
        }
    }

    @Nested
    @DisplayName("(c) words that could not be interpreted")
    @EnableGeneratorController
    class Interpretation {

        @ParameterizedTest(name = "{0}: {1}")
        @CsvSource(delimiter = '|', value = {
                            "en | 409 | Your words could not be read (Something changed in the meantime). Choose an option, or press w: they are offered again.",
                            "en | 500 | Your words could not be read (The runtime refused: internal_error). Choose an option, or press w: they are offered again.",
                            "en | 0   | Your words could not be read (no answer arrived). Choose an option, or press w: they are offered again.",
                            "de | 409 | Deine Worte ließen sich nicht lesen (Etwas hat sich inzwischen geändert). Wähle eine Option oder drücke w: Sie stehen dann wieder da.",
                            "de | 0   | Deine Worte ließen sich nicht lesen (es kam keine Antwort an). Wähle eine Option oder drücke w: Sie stehen dann wieder da."})
        @DisplayName("returns to the options with the reason and offers the words again")
        void offersTheWordsAgain(String locale, int status, String line) throws Exception {
            var words = lower();
            var attempts = new AtomicInteger();
            fixture.start(OpenDecisions.listing((request, response) -> {
                if (!request.target().endsWith("/interpret")) {
                    answer(request, response, decision(1, null));
                    return;
                }
                interpreted.add(member(request.bodyText(), "words"));
                if (attempts.incrementAndGet() > 1) {
                    response.json(200, "{\"interpretation_type\":\"own_option\",\"read_back_text\":\"" + words + "\"}");
                } else if (status > 0) {
                    response.json(status, status == 409 ? CONFLICT : "{\"error\":\"internal_error\"}");
                } else {
                    // The connection ends in the middle of the answer.
                    response.raw("HTTP/1.1 200 X\r\nContent-Length: 90\r\n\r\n{");
                }
            }, decisionPath(QUESTION)));

            var code = run(locale, "w\n" + words + "\nw\n\n\n", QUESTION);

            var text = out.toString();
            assertAll(
                                () -> assertEquals(0, code, text + err),
                                () -> assertTrue(text.contains(line), text),
                                () -> assertTrue(text.lastIndexOf("2) " + secondLabel) > text.indexOf(line), text),
                                () -> assertEquals(List.of(words, words), interpreted, text),
                                () -> assertEquals(1, posted.size(), posted.toString()),
                                () -> assertEquals(words, member(posted.getFirst(), "words"), posted.toString()));
        }
    }

    @Test
    @DisplayName("own words stand at the prompt again after back at the confirmation")
    void backKeepsTheWords() throws Exception {
        var words = lower();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if (request.target().endsWith("/interpret")) {
                interpreted.add(member(request.bodyText(), "words"));
                response.json(200, "{\"interpretation_type\":\"own_option\",\"read_back_text\":\"" + words + "\"}");
            } else {
                answer(request, response, decision(1, null).replace("\"reversible\"", "\"irreversible\""));
            }
        }, decisionPath(QUESTION)));

        var code = run("en", "w\n" + words + "\n\nb\nw\n\n\n\n", QUESTION);

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertEquals(List.of(words, words), interpreted, out.toString()));
    }

    @ParameterizedTest(name = "{0} {1}, the same question: {2}")
    @CsvSource({"409, conflict, true", "422, invalid_answer, true", "409, conflict, false"})
    @DisplayName("own words whose answer was refused are offered again where the same question stands")
    void refusedOwnWords(int status, String error, boolean sameQuestion) throws Exception {
        var words = lower();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if (request.target().endsWith("/interpret")) {
                interpreted.add(member(request.bodyText(), "words"));
                response.json(200, "{\"interpretation_type\":\"own_option\",\"read_back_text\":\"" + words + "\"}");
            } else if (request.target().endsWith("/answer") && posted.isEmpty()) {
                posted.add(request.bodyText());
                response.json(status, "{\"error\":\"" + error + "\"}");
            } else {
                var revised = decision(posted.isEmpty() || !"conflict".equals(error) ? 1 : 2, null);
                answer(request, response, posted.isEmpty() || sameQuestion ? revised
                                    : revised.replace(question, "new-" + lower() + "?"));
            }
        }, decisionPath(QUESTION)));

        // Where the words are not offered, the Enter behind w leaves the words' prompt, and l the decision.
        var code = run("en", "w\n" + words + "\n\nw\n\n" + (sameQuestion ? "\n" : "l\n"), QUESTION);

        assertAll(
                            () -> assertEquals(0, code, out + err.toString()),
                            () -> assertEquals(sameQuestion ? List.of(words, words) : List.of(words), interpreted),
                            () -> assertEquals(sameQuestion ? 2 : 1, posted.size(), posted.toString()));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "en | l | Q-007 could not be read; nothing was sent. Try again. | stays open",
                        "de | s | Q-007 ließ sich nicht lesen; nichts wurde gesendet. Versuche es noch einmal. | bleibt offen"})
    @DisplayName("later never says that a decision stays open that could not be read again")
    void laterOnAnUnreadableOne(String locale, String later, String line, String open) throws Exception {
        var reads = new AtomicInteger();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if (request.target().equals(decisionPath(QUESTION)) && reads.incrementAndGet() > 1) {
                response.json(500, "{\"error\":\"internal_error\"}");
            } else {
                answer(request, response, decision(1, null));
            }
        }, decisionPath(QUESTION)));

        var code = run(locale, later + "\n", QUESTION);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(err.toString().contains(line), err.toString()),
                            () -> assertFalse(out.toString().contains(open), out.toString()));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "en | l | no_consensus | Votes: no consensus.",
                        "de | s | no_consensus | Stimmen: keine Einigkeit.",
                        "en | l | split        | Votes: split.",
                        "de | s | split        | Stimmen: geteilt."})
    @DisplayName("(d) the votes are named by the band the runtime gave them")
    void namesTheBand(String locale, String later, String band, String line) throws Exception {
        serve(decision(1, band));

        var code = run(locale, later + "\n", QUESTION);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains(line), out.toString()));
    }

    @ParameterizedTest(name = "{0}: {2}")
    @CsvSource(delimiter = '|', value = {
                        "en | Q-007 | 1   | The connection broke: it is not known whether the answer to Q-007 was taken. answer Q-007 shows it only while it is still open.",
                        "de | Q-007 | 1   | Die Verbindung ist abgebrochen: Es ist nicht bekannt, ob die Antwort auf Q-007 angenommen wurde. Nur solange Q-007 offen ist, zeigt answer Q-007 den Stand.",
                        "en | Q-007 | x,  | The connection broke: it is not known whether the answer to Q-007 was taken.",
                        "en | WR-2  | y,r | The connection broke: it is not known whether the answer to WR-2 was taken."})
    @DisplayName("an act whose connection breaks says that it is not known whether it was taken")
    void brokenAct(String locale, String id, String keys, String line) throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if (request.target().endsWith("/answer") || request.target().endsWith("/withdraw")) {
                posted.add(request.bodyText());
                response.raw("HTTP/1.1 200 X\r\nContent-Length: 90\r\n\r\n{");
            } else {
                answer(request, response, WAIVER.equals(id) ? waiver(1, lower()) : decision(1, null));
            }
        }, decisionPath(id)));

        var code = run(locale, keys.replace(',', '\n') + "\n", id);

        assertAll(
                            () -> assertEquals(1, code, out.toString()),
                            () -> assertEquals(1, posted.size(), posted.toString()),
                            () -> assertTrue(err.toString().contains(line), err.toString()),
                            () -> assertFalse(err.toString().contains("interactive input"), err.toString()));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "en | 1        | The connection broke: it is not known whether the answer to Q-007 was taken.",
                        "en | later    | The connection broke: it is not known whether the answer to Q-007 was taken.",
                        "de | withdraw | Die Verbindung ist abgebrochen: Es ist nicht bekannt, ob die Antwort auf Q-007 angenommen wurde."})
    @DisplayName("the direct form says it as well")
    void brokenDirectAct(String locale, String value, String line) throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("POST".equals(request.method())) {
                response.raw("HTTP/1.1 200 X\r\nContent-Length: 90\r\n\r\n{");
            } else {
                answer(request, response, decision(1, null));
            }
        }, decisionPath(QUESTION)));

        var code = PmOperator.execute(context(locale, () -> new DumbTerminal(
                            new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream())), new PrintWriter(out),
                            new PrintWriter(err), new String[]{"answer", QUESTION, value, "--no-input"});

        assertAll(
                            () -> assertEquals(1, code, out.toString()),
                            () -> assertTrue(err.toString().contains(line), err.toString()));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', value = {
                        "en | Q-007 | l | Q-007 is closed. Nothing was sent. | stays open",
                        "de | WR-2  | s | WR-2 ist geschlossen. Es wurde nichts gesendet. | bleibt offen"})
    @DisplayName("later never says that a closed decision stays open")
    void laterOnAClosedOne(String locale, String id, String later, String line, String open) throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            answer(request, response, WAIVER.equals(id) ? waiver(1, lower()) : decision(1, null));
            closed.set(true);
        }, decisionPath(id)));

        var code = run(locale, later + "\n", id);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains(line), out.toString()),
                            () -> assertFalse(out.toString().contains(open), out.toString()));
    }

    private void serve(String envelope) throws IOException {
        fixture.start(OpenDecisions.listing((request, response) -> answer(request, response, envelope),
                            decisionPath(QUESTION)));
    }

    /** Answers as a runtime does whose chat writes a reply until {@link #writing} is taken back. */
    private void answer(FakeRuntimeServer.Request request, FakeRuntimeServer.Response response, String envelope)
                        throws IOException {
        var target = request.target();
        if (target.endsWith("/chat")) {
            response.json(200, chat());
        } else if (target.endsWith("/answer")) {
            posted.add(request.bodyText());
            response.json(200, ACCEPTED);
        } else if ("GET".equals(request.method()) && target.contains("/decisions/") && !closed.get()) {
            response.json(200, envelope);
        } else {
            response.json(404, "{\"error\":\"not_found\"}");
        }
    }

    private int run(String locale, String input, String id) {
        var context = context(locale, () -> new DumbTerminal(
                            new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)), new ByteArrayOutputStream()));
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), new String[]{"answer", id, "-i"});
    }

    private OperatorContext context(String locale, OperatorContext.TerminalProvider terminal) {
        return context(locale, terminal, Map.of());
    }

    private OperatorContext context(String locale, OperatorContext.TerminalProvider terminal, Map<String, String> more) {
        var environment = new HashMap<>(fixture.environment());
        environment.putAll(more);
        environment.put("LANG", "de".equals(locale) ? "de_DE.UTF-8" : "en_US.UTF-8");
        return new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment), terminal, null);
    }

    private String decisionPath(String id) {
        return "/api/v1/plans/" + planId + "/decisions/" + id;
    }

    private String chatPath() {
        return decisionPath(QUESTION) + "/chat";
    }

    /** @param band the band of a vote on both options, or {@code null} for a part nobody voted on */
    private String decision(int revision, @Nullable String band) {
        var support = band == null ? "" : """
                            , "quorum_support": {"votes_count": 1, "total_votes": 3, "models_count": 1, "band": "%s"}"""
                            .formatted(band);
        return """
                            {
                              "id": "%1$s", "revision": %5$d, "title": "%6$s",
                              "subject": "plan %2$s", "scope": "plan", "asking_phase": "execute",
                              "asking_role": "implement", "blocks": "plan", "reversibility": "reversible",
                              "plan": "%2$s", "project": "%3$s", "is_waiver": false,
                              "parts": [{
                                "part_id": "1", "question": "%7$s",
                                "recommendation": "2", "recommending_role": "implement",
                                "recommendation_rationale": "%8$s",
                                "allow_own_words": true, "allow_note": true,
                                "options": [{"key": "1", "label": "%9$s"%4$s},
                                            {"key": "2", "label": "%10$s"%4$s}]
                              }]
                            }
                            """.formatted(QUESTION, planId, projectId, support, revision, title, question, rationale,
                            firstLabel, secondLabel);
    }

    private String waiver(int revision, String reason) {
        return """
                            {
                              "id": "WR-2", "revision": %4$d, "title": "%5$s",
                              "subject": "plan %1$s", "scope": "plan", "blocks": "plan",
                              "reversibility": "reversible", "is_waiver": true, "waiver_gate": "ci_check:integration-tests",
                              "waiver_reason": "%3$s", "plan": "%1$s", "project": "%2$s", "parts": []
                            }
                            """.formatted(planId, projectId, reason, revision, title);
    }

    private String chat() {
        return """
                            {"id":"C-1","subject":{"kind":"decision","id":"%s/%s"},
                             "role":{"name":"implement","model":"sonnet"},"scope":"decision",
                             "state":"%s","context":{"knows":[],"as_of":"2026-10-19T10:00:05Z"},%s
                             "turns":[
                               {"turn_id":"T-1","kind":"message","author":"operator","status":"complete",
                                "format":"plain","untrusted":false,"text":"%s",
                                "steps":[],"refs":[],"at":"2026-10-19T10:00:00Z"},
                               {"turn_id":"T-8","kind":"message","author":"implement","status":"%s",
                                "format":"plain","untrusted":false,"model":"sonnet","text":"",
                                "steps":[],"refs":[],"at":"2026-10-19T10:00:05Z"}]}
                            """.formatted(planId, QUESTION, chatState(), proposed.get() ? proposal() : "", lower(),
                            writing.get() ? "streaming" : "complete");
    }

    private String chatState() {
        if (proposed.get()) {
            return closed.get() ? "chat.end" : "chat.read-back";
        }
        return writing.get() ? "chat.reply" : "chat.turn";
    }

    private static String proposal() {
        return """
                            "proposal":{"turn_id":"T-9","reply_turn_id":"T-8","kind":"answer",
                              "summary":"%s","after":"%s","state":"open"},""".formatted(lower(), lower());
    }

    private static String member(String json, String name) throws IOException {
        return String.valueOf(JsonTree.asObject(JsonTree.parse(json)).get(name));
    }

    private static int count(String text, String part) {
        return text.split(Pattern.quote(part), -1).length - 1;
    }

    private static boolean waitFor(BooleanSupplier condition) {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
        }
        return condition.getAsBoolean();
    }

    private static String lower() {
        return Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
    }
}
