/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.transcript;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import io.nayuki.qrcodegen.QrCode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Predicate;
import org.jline.reader.LineReader;
import org.jline.terminal.Terminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.testsupport.BinaryUnderTest;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.PmOperator;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import com.fasterxml.jackson.core.JsonFactory;

import picocli.CommandLine;

/**
 * End-to-end PTY integration tests for the terminal chat dialogue ({@code PLAN-138} D5) against the
 * mock runtime: unseeded chat opening, streamed reply and stop, leaving and returning to an open
 * proposal, {@code new}, proposal accept and reject, an overtaken proposal, and ended-work
 * follow-up opening.
 */
@EnableGeneratorController
@DisplayName("pm-operator chat dialogue on a real PTY")
@EnabledOnOs({OS.MAC, OS.LINUX})
class ChatDialogueIT {

    private static final String PLAN_SEEDED = "fix-relay";
    private static final String PLAN_UNSEEDED = "relay-auth-v2";
    private static final String PLAN_ENDED = "docs-typo";
    private static final String SCRIPT = "/usr/bin/script";

    @Test
    @DisplayName("opens unseeded plan chat, streams reply, confirms new, and leaves on q")
    void planChatStreamAndNew() throws Exception {
        var question = "Question-" + Generators.letterStrings(5, 8).next();
        try (var harness = DialogueHarness.start(StandardScenarios.RUNNING_WORK);
             var session = harness.open("plan", "chat", PLAN_UNSEEDED)) {
            assertTrue(session.awaitText("you  ›", DialogueHarness.TIMEOUT),
                                session.rawOutput());

            DialogueHarness.type(session, question + "\nsecond line\n\n");
            assertTrue(session.awaitText("replan answers", DialogueHarness.TIMEOUT), session.rawOutput());
            awaitAfter(session, "replan answers", "you  ›");
            var chatBeforeNew = harness.send(HttpRequest.get("/api/v1/plans/" + PLAN_UNSEEDED + "/chat"));

            DialogueHarness.type(session, "new\n");
            assertTrue(session.awaitText("Start a new chat?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "n\n");
            awaitAfter(session, "Start a new chat?", "you  ›");
            DialogueHarness.type(session, "new\n");
            awaitLatestAfter(session, "you  ›", "Start a new chat?");
            DialogueHarness.type(session, "y\n");
            assertTrue(session.awaitText("The earlier chat is kept with " + PLAN_UNSEEDED + ".",
                                DialogueHarness.TIMEOUT), session.rawOutput());
            awaitAfter(session, "The earlier chat is kept with " + PLAN_UNSEEDED + ".", "you  ›");
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());

            assertAll(
                                () -> assertEquals(0, session.exitCode(), session.rawOutput()),
                                () -> assertTrue(session.rawOutput().contains(question)
                                                    && session.rawOutput().contains("second line"),
                                                    session.rawOutput()),
                                () -> assertTrue(chatBeforeNew.bodyText().contains(question + "\\nsecond line"),
                                                    chatBeforeNew.bodyText()),
                                () -> assertTrue(session.screenText().contains(
                                                                        "Left the chat; it stays with " + PLAN_UNSEEDED + "."),
                                                    session.screenText()),
                                () -> harness.assertAct("POST", "/api/v1/plans/" + PLAN_UNSEEDED + "/chat"),
                                () -> harness.assertAct("POST", "/api/v1/plans/" + PLAN_UNSEEDED + "/chat/turns"),
                                () -> harness.assertAct("POST", "/api/v1/plans/" + PLAN_UNSEEDED + "/chat/end"));
        }
    }

    @Test
    @DisplayName("s during streamed reply stops the reply and keeps the text so far")
    void streamedReplyStopKeepsPartialText() throws Exception {
        Assumptions.assumeTrue(Files.isExecutable(Path.of(SCRIPT)), SCRIPT + " is not available");
        var question = "Slow-" + Generators.letterStrings(5, 8).next();
        var binary = BinaryUnderTest.locate("pm-operator", PmOperator.class, MachinePaths.class,
                            CommandLine.class, JsonFactory.class, Terminal.class, LineReader.class, QrCode.class);
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .scenario(StandardScenarios.RUNNING_WORK).recordActBodies(true)
                                 .timing(MockTiming.REALISTIC).build())) {
            MockMachine.recordLiveRuntime(runtime);
            var env = new HashMap<>(runtime.environment());
            env.put("USER", "operator");
            env.put("HOSTNAME", "dialogue-host");
            env.put("LANG", "en_US.UTF-8");
            env.put("TERM", "xterm-256color");
            env.put("PATH", "/usr/bin:/bin");
            env.put("XDG_STATE_HOME", runtime.base().resolve("xdg-state").toString());
            try (var session = PtySession.start(binary.with("plan", "chat", PLAN_UNSEEDED), env,
                                     Path.of("").toAbsolutePath(), 120, 30)) {
                assertTrue(session.awaitText("you  ›", DialogueHarness.TIMEOUT),
                                    session.rawOutput());

                session.send(question + "\n\n");
                assertTrue(session.awaitText("s) stop the reply", DialogueHarness.TIMEOUT), session.rawOutput());
                session.send("s\n");
                assertTrue(session.awaitText("Stopped; the reply so far is kept.", DialogueHarness.TIMEOUT),
                                    session.rawOutput());
                awaitAfter(session, "Stopped; the reply so far is kept.", "you  ›");
                session.send("q\n");
                assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());

                var actsResp = runtime.client().send(HttpRequest.get("/mock/acts"));
                var acts = DialogueHarness.actsOf(actsResp.bodyText());
                assertAll(
                                    () -> assertEquals(0, session.exitCode(), session.rawOutput()),
                                    () -> assertTrue(session.screenText().contains("Stopped; the reply so far is kept."),
                                                        session.screenText()),
                                    () -> assertTrue(acts.stream().anyMatch(
                                                                            act -> "POST".equals(act.method()) && act.path().endsWith("/stop")),
                                                        acts.toString()));
            }
        }
    }

    @Test
    @DisplayName("leaving an open proposal does not end chat; returning shows proposal again and r rejects")
    void leaveAndReturnAndRejectProposal() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.RUNNING_WORK)) {
            try (var first = harness.open("plan", "chat", PLAN_SEEDED)) {
                assertTrue(first.awaitText("Accept?", DialogueHarness.TIMEOUT), first.rawOutput());
                DialogueHarness.type(first, "q\n");
                assertTrue(first.awaitExit(DialogueHarness.TIMEOUT), first.rawOutput());
                assertAll(
                                    () -> assertEquals(0, first.exitCode(), first.rawOutput()),
                                    () -> assertTrue(first.screenText().contains(
                                                                            "Left the chat; it stays with " + PLAN_SEEDED + "."),
                                                        first.screenText()),
                                    () -> assertFalse(harness.acts().stream().anyMatch(
                                                                            act -> act.path().endsWith("/chat/end")),
                                                        harness.acts().toString()));
            }
            try (var second = harness.open("plan", "chat", PLAN_SEEDED)) {
                assertTrue(second.awaitText("Accept?", DialogueHarness.TIMEOUT), second.rawOutput());
                DialogueHarness.type(second, "r\n");
                assertTrue(second.awaitText("you  ›", DialogueHarness.TIMEOUT), second.rawOutput());
                DialogueHarness.type(second, "q\n");
                assertTrue(second.awaitExit(DialogueHarness.TIMEOUT), second.rawOutput());
                assertAll(
                                    () -> assertEquals(0, second.exitCode(), second.rawOutput()),
                                    () -> harness.assertAct("POST",
                                                        "/api/v1/plans/" + PLAN_SEEDED + "/chat/proposal/reject"));
            }
        }
    }

    @Test
    @DisplayName("Enter accepts open revision proposal and prints accepted boundary")
    void acceptOpenProposal() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.RUNNING_WORK);
             var session = harness.open("plan", "chat", PLAN_SEEDED)) {
            assertTrue(session.awaitText("Accept?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "\n");
            awaitAfter(session, "accepted: applies after the current task", "you  ›");
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());

            assertAll(
                                () -> assertEquals(0, session.exitCode(), session.rawOutput()),
                                () -> assertTrue(session.screenText().contains("accepted: applies after the current task"),
                                                    session.screenText()),
                                () -> harness.assertAct("POST",
                                                    "/api/v1/plans/" + PLAN_SEEDED + "/chat/proposal/accept"));
        }
    }

    @Test
    @DisplayName("overtaken proposal prints changed_since with version and offers r) reject only")
    void overtakenProposalChangedSince() throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.RUNNING_WORK);
             var session = harness.open("plan", "chat", PLAN_SEEDED)) {
            assertTrue(session.awaitText("Accept?", DialogueHarness.TIMEOUT), session.rawOutput());
            var broadcast = harness.send(HttpRequest.json("POST", "/mock/broadcast",
                                "{\"event\":\"instance.changed\",\"data\":{\"plan_id\":\"" + PLAN_SEEDED
                                                    + "\",\"instance_version\":9,\"cause\":\"replan\"}}"));
            assertEquals(200, broadcast.status(), broadcast.bodyText());

            DialogueHarness.type(session, "\n");
            assertTrue(session.awaitText("not applied: " + PLAN_SEEDED + " changed since (version 9)",
                                DialogueHarness.TIMEOUT), session.rawOutput());
            assertTrue(session.awaitText("r) reject", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "r\n");
            assertTrue(session.awaitText("you  ›", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "q\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());

            assertAll(
                                () -> assertEquals(0, session.exitCode(), session.rawOutput()),
                                () -> harness.assertAct("POST",
                                                    "/api/v1/plans/" + PLAN_SEEDED + "/chat/proposal/reject"));
        }
    }

    @Test
    @DisplayName("ended-work follow-up accept prints control.chat.follow_up.opened and leaves without ending chat")
    void endedWorkFollowUpOpened() throws Exception {
        var prompt = "FollowUp-" + Generators.letterStrings(4, 7).next();
        try (var harness = DialogueHarness.start(StandardScenarios.RUNNING_WORK);
             var session = harness.open("plan", "chat", PLAN_ENDED)) {
            assertTrue(session.awaitText("you  ›", DialogueHarness.TIMEOUT),
                                session.rawOutput());
            DialogueHarness.type(session, prompt + "\n\n");
            assertTrue(session.awaitText("Start a plan with it?", DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());

            assertAll(
                                () -> assertEquals(0, session.exitCode(), session.rawOutput()),
                                () -> assertTrue(session.screenText().contains(
                                                                        "A new plan is being started in pm-mcp-clients with this description; go on with its sources."),
                                                    session.screenText()),
                                () -> assertTrue(session.screenText().contains(
                                                                        "Left the chat; it stays with " + PLAN_ENDED + "."),
                                                    session.screenText()),
                                () -> harness.assertAct("POST",
                                                    "/api/v1/plans/" + PLAN_ENDED + "/chat/proposal/accept"),
                                () -> assertFalse(harness.acts().stream().anyMatch(
                                                                        act -> act.path().endsWith("/chat/end")),
                                                    harness.acts().toString()));
        }
    }

    @Test
    @DisplayName("start dialogue opens start chat in English and German via WorkChatDialogue")
    void startChatInEnglishAndGerman() throws Exception {
        var entry = "ent-3f9a2c41";
        assertStartChat("en_US.UTF-8", entry, "Chat",
                            "Chat \u00b7 a new plan in pm-mcp-clients \u00b7 with refine \u00b7 the request",
                            "Proposed addition to the description", "Accept?", "description stored",
                            "you  \u203a", "Left the chat; it stays with a new plan in pm-mcp-clients.", "q");
        assertStartChat("de_DE.UTF-8", entry, "Weiter   Chat",
                            "Chat \u00b7 ein neuer Plan in pm-mcp-clients \u00b7 mit refine \u00b7 die Anfrage",
                            "Vorgeschlagene Erg\u00e4nzung der Beschreibung", "Annehmen?",
                            "Beschreibung gespeichert", "du  \u203a",
                            "Chat verlassen; er bleibt bei einem neuen Plan in pm-mcp-clients.", "v");
    }

    private static void assertStartChat(String lang, String entry, String sourcesMarker, String expectedHead,
                        String expectedProposal, String acceptPrompt, String expectedStored,
                        String turnPrompt, String expectedLeft, String leaveKey) throws Exception {
        try (var harness = DialogueHarness.start(StandardScenarios.PROJECTS_AND_START).goTo("start.chat");
             var session = harness.openWithLocale(lang, "plan", "add", "--project", "pm-mcp-clients",
                                 "--entry", entry)) {
            awaitAfter(session, sourcesMarker, "?  \u203a");
            DialogueHarness.type(session, "h\n");
            assertTrue(session.awaitText(acceptPrompt, DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, "\n");
            awaitAfter(session, expectedStored, turnPrompt);
            DialogueHarness.type(session, "\n");
            assertTrue(session.awaitText(expectedLeft, DialogueHarness.TIMEOUT), session.rawOutput());
            DialogueHarness.type(session, leaveKey + "\n");
            assertTrue(session.awaitExit(DialogueHarness.TIMEOUT), session.rawOutput());

            var screen = session.screenText();
            assertAll(
                                () -> assertEquals(0, session.exitCode(), session.rawOutput()),
                                () -> assertTrue(screen.contains(expectedHead), screen),
                                () -> assertTrue(screen.contains(expectedProposal), screen),
                                () -> assertTrue(screen.contains(expectedStored), screen),
                                () -> assertTrue(screen.contains(expectedLeft), screen),
                                () -> harness.assertAct("POST", "/api/v1/entries/" + entry + "/chat"),
                                () -> harness.assertAct("POST",
                                                    "/api/v1/entries/" + entry + "/chat/proposal/accept"),
                                () -> assertFalse(harness.acts().stream().anyMatch(
                                                                        act -> act.path().endsWith("/chat/end")),
                                                    harness.acts().toString()));
        }
    }

    private static void awaitAfter(PtySession session, String earlier, String expected)
                        throws InterruptedException {
        awaitScreen(session, screen -> {
            var idx = screen.indexOf(earlier);
            return idx >= 0 && screen.indexOf(expected, idx + earlier.length()) >= 0;
        });
    }

    private static void awaitLatestAfter(PtySession session, String earlier, String expected)
                        throws InterruptedException {
        awaitScreen(session, screen -> {
            var earlierIdx = screen.lastIndexOf(earlier);
            var expectedIdx = screen.lastIndexOf(expected);
            return earlierIdx >= 0 && expectedIdx > earlierIdx;
        });
    }

    private static void awaitScreen(PtySession session, Predicate<String> condition)
                        throws InterruptedException {
        var deadline = System.nanoTime() + DialogueHarness.TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.test(session.screenText())) {
                return;
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(25));
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
        }
        assertTrue(condition.test(session.screenText()), session.rawOutput());
    }
}
