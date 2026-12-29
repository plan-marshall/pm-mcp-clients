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
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * The German dative of the start chat's subject in the six prepositional carrier messages
 * ({@code doc/design/terminal-client/14-transcripts-decisions.adoc#t-decision-chat},
 * {@code PLAN-244}'s landing residue): the nominative subject heads the chat, the dative one carries
 * it into the lines that say where the chat stays.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@DisplayName("the start chat's German subject takes the dative in its carrier messages")
@Timeout(60)
class StartChatDativeTest {

    private static final String PROJECT = "pm-mcp-clients";

    /** The subject as the chat's head and the nominative messages name it. */
    private static final String DISPLAY_EN = "a new plan in " + PROJECT;
    private static final String DISPLAY_DE = "ein neuer Plan in " + PROJECT;
    /** The subject in the German dative the carrier messages need. */
    private static final String DATIVE_DE = "einem neuen Plan in " + PROJECT;

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
    }

    @AfterEach
    void tearDown() throws IOException {
        if (fixture != null) {
            fixture.close();
        }
    }

    @Test
    @DisplayName("plan: the six carrier messages read right for a new plan")
    void dativeForAPlan() {
        assertSix("plan", "einem neuen Plan");
    }

    @Test
    @DisplayName("epic: the six carrier messages read right for a new epic")
    void dativeForAnEpic() {
        assertSix("epic", "einem neuen Epic");
    }

    @Test
    @DisplayName("the chat itself carries the dative into the line it leaves the subject with")
    void dialogueCarriesTheDative() throws Exception {
        var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
        fixture.start((request, response) -> {
            if (("/api/v1/plans/" + subject + "/chat").equals(request.target())) {
                response.json(200, planChat("C-1", ""));
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de_DE.UTF-8");
        var out = new StringWriter();
        try (var terminal = VirtualScreenTerminal.create(120, 30)) {
            terminal.alsoWriteTo(out);
            var context = new OperatorContext(environment, tempDir, true,
                                ClientEnvironment.capture(environment), terminal::terminal, null);
            var prompt = new StartPrompt(context, new PrintWriter(out), context.clientEnvironment().locale(), false);
            terminal.type("v\n");

            WorkChatDialogue.runOutcome(context, prompt, "plan", subject, DISPLAY_DE, DATIVE_DE);
        }

        var text = out.toString();
        assertAll(
                            () -> assertTrue(text.contains("Chat verlassen; er bleibt bei " + DATIVE_DE + "."), text),
                            () -> assertFalse(text.contains("er bleibt bei " + DISPLAY_DE), text));
    }

    @Test
    @DisplayName("a new chat says the earlier one stays with the subject, in German and in English")
    void newChatNamesTheEarlierOne() throws Exception {
        var german = dative("de", "neu\nj\nv\n", planChat("C-1", ""), null, "Der fr\u00fchere Chat bleibt bei");
        var english = dative("en", "new\ny\nq\n", planChat("C-1", ""), null, "The earlier chat is kept with");

        assertAll(
                            () -> assertTrue(german.contains("Der fr\u00fchere Chat bleibt bei " + DATIVE_DE
                                                + " gespeichert."), german),
                            () -> assertFalse(german.contains("bei " + DISPLAY_DE), german),
                            () -> assertTrue(english.contains("The earlier chat is kept with " + DISPLAY_EN + "."),
                                                english));
    }

    @Test
    @DisplayName("a new chat beside an open proposal names the subject in the body, in German and English")
    void newChatBesideAProposalNamesTheSubject() throws Exception {
        var change = "c-" + Generators.letterStrings(4, 8).next();
        var proposal = """
                            "proposal": {"turn_id": "T-9", "reply_turn_id": "T-8", "kind": "revision",
                              "summary": "%s", "applies": {"key": "chat.applies.after_task",
                              "args": {"task_id": "TASK-4"}}, "state": "open"},""".formatted(change);
        var german = dative("de", "neu\nn\nv\n", planChat("C-1", proposal), null, "Der offene Vorschlag");
        var english = dative("en", "new\nn\nq\n", planChat("C-1", proposal), null, "The open proposal");

        assertAll(
                            () -> assertTrue(unwrapped(german).contains("Der offene Vorschlag (\u00c4nderung des Plans) wird"
                                                                    + " verworfen; der fr\u00fchere Chat bleibt bei " + DATIVE_DE + "."),
                                                german),
                            () -> assertFalse(unwrapped(german).contains("bei " + DISPLAY_DE), german),
                            () -> assertTrue(unwrapped(english).contains("The open proposal (Change to the plan) is dropped;"
                                                + " the earlier chat is kept with " + DISPLAY_EN + "."), english));
    }

    @Test
    @DisplayName("a chat the operator ended elsewhere keeps the subject in the dative, in German and English")
    void endedElsewhereNamesTheSubject() throws Exception {
        var message = "m-" + Generators.letterStrings(4, 8).next();
        var german = dative("de", message + "\n\n", planChat("C-1", ""), StartChatDativeTest::endElsewhere,
                            "Beendet in web");
        var english = dative("en", message + "\n\n", planChat("C-1", ""), StartChatDativeTest::endElsewhere,
                            "Ended in web");

        assertAll(
                            () -> assertTrue(german.contains("Beendet in web (iPad); der fr\u00fchere Chat bleibt bei "
                                                + DATIVE_DE + " gespeichert."), german),
                            () -> assertFalse(german.contains("bei " + DISPLAY_DE), german),
                            () -> assertTrue(english.contains("Ended in web (iPad); the earlier chat is kept with "
                                                + DISPLAY_EN + "."), english));
    }

    @Test
    @DisplayName("a carried proposal keeps the subject in the dative, in German and in English")
    void carriedProposalNamesTheSubject() throws Exception {
        var message = "m-" + Generators.letterStrings(4, 8).next();
        var german = dative("de", message + "\n\n", planChat("C-1", ""), StartChatDativeTest::carriedProposal,
                            "Der Vorschlag wurde \u00fcbernommen");
        var english = dative("en", message + "\n\n", planChat("C-1", ""), StartChatDativeTest::carriedProposal,
                            "The proposal was carried out");

        assertAll(
                            () -> assertTrue(german.contains("Der Vorschlag wurde \u00fcbernommen; der Chat ist beendet"
                                                + " und bleibt bei " + DATIVE_DE + " gespeichert."), german),
                            () -> assertFalse(german.contains("bei " + DISPLAY_DE), german),
                            () -> assertTrue(english.contains("The proposal was carried out; the chat has ended and"
                                                + " is kept with " + DISPLAY_EN + "."), english));
    }

    @Test
    @DisplayName("a folded notice keeps the subject in the dative, in German and in English")
    void foldedNoticeNamesTheSubject() throws Exception {
        var german = folded("de");
        var english = folded("en");

        assertAll(
                            () -> assertTrue(german.contains("4 \u00c4nderungen an " + DATIVE_DE
                                                + " \u00b7 \u00e4nderungen zeigt sie"), german),
                            () -> assertFalse(german.contains("an " + DISPLAY_DE), german),
                            () -> assertTrue(english.contains("4 changes to " + DISPLAY_EN + " \u00b7 changes shows"
                                                + " them"), english));
    }

    /**
     * Runs one chat whose stream folds a four-line notice, so the fold's carrier subject is printed,
     * and returns the dialogue's output and the screen. The keys leave only after the fold is drawn,
     * because the writing prompt reads the keys while a reply is followed.
     *
     * @param locale the interface language ({@code de} or {@code en})
     * @return the dialogue's output
     */
    private String folded(String locale) throws Exception {
        var planId = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
        var message = "m-" + Generators.letterStrings(4, 8).next();
        var turnPosted = new CountDownLatch(1);
        var requests = new CopyOnWriteArrayList<String>();
        fixture.stop();
        fixture.start((request, response) -> {
            var target = request.target();
            requests.add(request.method() + " " + target);
            if (target.equals("/api/v1/plans/" + planId + "/events")) {
                // The notice and the reply are on the stream once the chat posted its turn: the
                // dialogue folds the four lines at the next prompt.
                try (var stream = response.events(200)) {
                    assertTrue(turnPosted.await(5, TimeUnit.SECONDS), "the turn was posted before the notice");
                    fourNoticeLines(stream);
                    stream.send("chat.turn.completed", "{\"chat_id\":\"C-1\",\"turn_id\":\"T-10\","
                                        + "\"kind\":\"message\",\"status\":\"complete\",\"untrusted\":false,"
                                        + "\"text\":\"answered\",\"refs\":[]}");
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                }
            } else if (target.equals("/api/v1/plans/" + planId + "/chat/turns")) {
                response.json(202, "{\"turn_id\":\"T-9\"}");
                turnPosted.countDown();
            } else if (target.endsWith("/chat")) {
                response.json(200, planChat("C-1", ""));
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de".equals(locale) ? "de_DE.UTF-8" : "en_US.UTF-8");
        var out = new StringWriter();
        String drawn;
        try (var terminal = VirtualScreenTerminal.create(120, 30)) {
            terminal.alsoWriteTo(out);
            var context = new OperatorContext(environment, tempDir, true,
                                ClientEnvironment.capture(environment), terminal::terminal, null);
            var prompt = new StartPrompt(context, new PrintWriter(out), context.clientEnvironment().locale(), false);
            var display = "de".equals(locale) ? DISPLAY_DE : DISPLAY_EN;
            var carrier = "de".equals(locale) ? DATIVE_DE : DISPLAY_EN;
            terminal.type(message + "\n\n");
            var failure = new AtomicReference<Throwable>();
            var runner = Thread.ofPlatform().start(() -> {
                try {
                    WorkChatDialogue.runOutcome(context, prompt, "plan", planId, display, carrier);
                }
                // cui-rewrite:disable InvalidExceptionUsageRecipe
                catch (IOException | RuntimeException failed) {
                    failure.set(failed);
                }
            });
            var needle = "de".equals(locale) ? "4 \u00c4nderungen an" : "4 changes to";
            awaitDrawn(terminal, out, requests, needle);
            terminal.endOfInput();
            runner.join(5_000);
            assertFalse(runner.isAlive(), "the chat did not leave after the fold: " + terminal.rawOutput());
            rethrow(failure.get());
            drawn = terminal.rawOutput();
        }
        return out.toString() + "\n" + drawn;
    }

    /**
     * @param terminal the terminal the dialogue draws on
     * @param out      the dialogue's output
     * @param needle   the text the fold prints
     */
    private static void awaitDrawn(VirtualScreenTerminal terminal, StringWriter out, List<String> requests,
                        String needle) {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            if (out.toString().contains(needle)
                                || String.join("\n", terminal.screen().lines()).contains(needle)) {
                return;
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
        }
        throw new AssertionError(needle + " was never drawn: " + requests + " / " + out + " / "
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

    /** One chat event the test sends once the turn is posted. */
    @FunctionalInterface
    private interface StreamScript {

        /**
         * @param stream the chat's event stream
         * @throws IOException on a stream failure
         */
        void play(FakeRuntimeServer.EventStream stream) throws IOException;
    }

    private static void endElsewhere(FakeRuntimeServer.EventStream stream) throws IOException {
        stream.send("chat.ended", "{\"chat_id\":\"C-1\",\"ended_by\":\"operator\","
                            + "\"channel\":\"web\",\"device\":\"iPad\"}");
    }

    private static void carriedProposal(FakeRuntimeServer.EventStream stream) throws IOException {
        stream.send("chat.ended", "{\"chat_id\":\"C-1\",\"ended_by\":\"proposal_carried\"}");
    }

    private static void fourNoticeLines(FakeRuntimeServer.EventStream stream) throws IOException {
        var lines = new ArrayList<String>();
        for (var task : List.of("TASK-1", "TASK-2", "TASK-3", "TASK-4")) {
            lines.add("{\"key\":\"chat.line.task_ended\",\"args\":{\"task_id\":\"" + task
                                + "\",\"outcome\":\"done\"},\"refs\":[],\"at\":\"2026-10-19T10:00:20Z\"}");
        }
        stream.send("chat.turn.completed", "{\"chat_id\":\"C-1\",\"turn_id\":\"T-8\",\"kind\":\"notice\","
                            + "\"status\":\"complete\",\"untrusted\":false,\"text\":\"\",\"refs\":[],\"lines\":["
                            + String.join(",", lines) + "]}");
    }

    /**
     * Runs one plan chat whose fixture answers the chat, its turns and its stream, and returns the
     * dialogue's output. The dialogue runs in a worker, so the keys cannot release a prompt the
     * stream is about to end: the test waits for the carrier line, then ends the input and joins.
     *
     * @param locale the interface language ({@code de} or {@code en})
     * @param keys   the keys typed into the chat
     * @param chat   the chat's JSON, with the proposal when one is open
     * @param script what the stream sends once the chat posted its turn, or {@code null} when the
     *               chat ends on its own
     * @param needle the carrier line the dialogue prints
     * @return the dialogue's output
     */
    private String dative(String locale, String keys, String chat, @Nullable StreamScript script, String needle)
                        throws Exception {
        var planId = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
        var turnPosted = new CountDownLatch(1);
        var requests = new CopyOnWriteArrayList<String>();
        fixture.stop();
        fixture.start((request, response) -> {
            var target = request.target();
            requests.add(request.method() + " " + target);
            if (target.equals("/api/v1/plans/" + planId + "/events")) {
                // The end is on the stream only once the chat posted its turn, so the dialogue is
                // already following when it arrives and takes it; nothing can land in the drain that
                // precedes the post and stay there.
                try (var stream = response.events(200)) {
                    if (script != null) {
                        assertTrue(turnPosted.await(5, TimeUnit.SECONDS), "the turn was posted before the end");
                        script.play(stream);
                    }
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                }
            } else if (target.equals("/api/v1/plans/" + planId + "/chat/turns")) {
                response.json(202, "{\"turn_id\":\"T-9\"}");
                turnPosted.countDown();
            } else if (target.endsWith("/chat/end")) {
                response.json(200, chat);
            } else if (target.endsWith("/chat")) {
                response.json(200, chat);
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de".equals(locale) ? "de_DE.UTF-8" : "en_US.UTF-8");
        var out = new StringWriter();
        String drawn;
        try (var terminal = VirtualScreenTerminal.create(120, 30)) {
            terminal.alsoWriteTo(out);
            var context = new OperatorContext(environment, tempDir, true,
                                ClientEnvironment.capture(environment), terminal::terminal, null);
            var prompt = new StartPrompt(context, new PrintWriter(out), context.clientEnvironment().locale(), false);
            var display = "de".equals(locale) ? DISPLAY_DE : DISPLAY_EN;
            var carrier = "de".equals(locale) ? DATIVE_DE : DISPLAY_EN;
            if (chat.contains("\"proposal\"")) {
                terminal.typeOnceShown(out::toString, "de".equals(locale) ? "l) lehne ab   v) verlassen   ?" : "r) reject   q) leave   ?", keys);
            } else {
                terminal.type(keys);
            }
            var failure = new AtomicReference<Throwable>();
            var runner = Thread.ofPlatform().start(() -> {
                try {
                    WorkChatDialogue.runOutcome(context, prompt, "plan", planId, display, carrier);
                }
                // cui-rewrite:disable InvalidExceptionUsageRecipe
                catch (IOException | RuntimeException failed) {
                    failure.set(failed);
                }
            });
            awaitDrawn(terminal, out, requests, needle);
            terminal.endOfInput();
            runner.join(5_000);
            assertFalse(runner.isAlive(), "the chat did not leave after " + needle + ": " + terminal.rawOutput());
            rethrow(failure.get());
            drawn = terminal.rawOutput();
        }
        return out.toString() + "\n" + drawn;
    }

    private static String planChat(String chatId, String proposal) {
        return """
                            {"id":"%1$s","subject":{"kind":"plan","id":"fix-relay"},
                             "role":{"name":"replan","model":"sonnet"},"scope":"plan",
                             "state":"chat.turn","context":{"knows":[],"as_of":"2026-10-19T10:00:00Z"},
                             %2$s
                             "turns":[]}
                            """.formatted(chatId, proposal);
    }

    private static void assertSix(String kind, String dative) {
        var subject = MessageCatalogue.format("de", "start.chat.subject.dative",
                            Map.of("kind", kind, "project", PROJECT));
        var inProject = dative + " in " + PROJECT;
        assertAll(
                            () -> assertEquals(inProject, subject),
                            () -> assertEquals("Chat verlassen; er bleibt bei " + inProject + ".",
                                                MessageCatalogue.format("de", "operator.actions.chat.left",
                                                                    Map.of("subject", subject))),
                            () -> assertEquals("Der fr\u00fchere Chat bleibt bei " + inProject + " gespeichert.",
                                                MessageCatalogue.format("de", "control.chat.ended",
                                                                    Map.of("subject", subject))),
                            () -> assertEquals("Der offene Vorschlag (revision) wird verworfen; der fr\u00fchere"
                                                + " Chat bleibt bei " + inProject + ".",
                                                MessageCatalogue.format("de", "control.chat.new_confirm.body",
                                                                    Map.of("subject", subject, "kind", "revision"))),
                            () -> assertEquals("Beendet in web (iPad); der fr\u00fchere Chat bleibt bei "
                                                + inProject + " gespeichert.",
                                                MessageCatalogue.format("de", "control.chat.ended_elsewhere",
                                                                    Map.of("subject", subject, "channel", "web",
                                                                                        "device", "iPad"))),
                            () -> assertEquals("Der Vorschlag wurde \u00fcbernommen; der Chat ist beendet und"
                                                + " bleibt bei " + inProject + " gespeichert.",
                                                MessageCatalogue.format("de", "control.chat.carried",
                                                                    Map.of("subject", subject))),
                            () -> assertEquals("3 \u00c4nderungen an " + inProject
                                                + " \u00b7 \u00e4nderungen zeigt sie",
                                                MessageCatalogue.format("de", "operator.actions.chat.lines_folded",
                                                                    Map.of("subject", subject, "count", 3))));
    }

    /** The printed text with the breaks between its words taken back, so a sentence matches at any width. */
    private static String unwrapped(String text) {
        return text.replaceAll("\\u001B\\[[0-9;]*m", "").replaceAll("\\R\\s*", " ");
    }
}
