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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.awaitility.Awaitility;

import de.planmarshall.api.chat.ChatResource;
import de.planmarshall.api.chat.ChatRoutes;
import de.planmarshall.api.decomposition.DecompositionInstructRequest;
import de.planmarshall.api.decomposition.InstructAction;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.api.project.ProjectReadiness;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.EntryOpenRequest;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The start contract's error surface: every call reports a refusal of the runtime as the dialogue
 * expects it, and the endpoints that answer a benign absence return the documented value.
 */
@EnableGeneratorController
@DisplayName("start contract client")
class StartApiTest {

    private static final String PROJECT = "/api/v1/projects/pm-mcp-clients";
    private static final String DECOMPOSITION = PROJECT + "/epics/relay-hardening/decomposition";
    private static final String ENTRY = "ent-1";
    private static final String CHAT_TURN = "chat.turn";

    private RuntimeFixture fixture;
    private OperatorContext context;
    private StartApi api;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true);
        api = new StartApi(context);
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private void serve(FakeRuntimeServer.Handler handler) throws IOException {
        fixture.start(handler);
    }

    private static FakeRuntimeServer.Handler failure(int status, String body) {
        return (request, response) -> response.send(status, "application/json", body);
    }

    @Test
    @DisplayName("open, fetch, and act report a refusal")
    void openFetchActRefused() throws Exception {
        serve(failure(500, "{\"message\":\"no\"}"));
        assertAll(
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> api.open("pm-mcp-clients", EntryOpenRequest.of(EntryKind.PLAN))),
                            () -> assertThrows(OperatorRefusedException.class, () -> api.fetch("ent-1")),
                            () -> assertThrows(StartApi.StartActException.class,
                                                () -> api.act("ent-1", "add_issue", Map.of())));
    }

    @Test
    @DisplayName("a link id outside the closed form is refused before the request")
    void unsafeLinkIdRefused() throws Exception {
        serve(failure(500, "{}"));
        assertThrows(IllegalArgumentException.class,
                            () -> api.act("ent-1", "bad id?query", Map.of()));
    }

    @Test
    @DisplayName("a refused act carries the runtime's message")
    void actRefusedCarriesMessage() throws Exception {
        serve(failure(409, "{\"message\":\"the source does not combine\"}"));
        var refused = assertThrows(StartApi.StartActException.class,
                            () -> api.act("ent-1", "add_issue", Map.of()));
        assertTrue(refused.getMessage().contains("the source does not combine"), refused.getMessage());
    }

    @Test
    @DisplayName("a refused act whose body message is a one-line sentence shows it as it is")
    void actRefusedShowsAOneLineMessage() throws Exception {
        var message = Generators.letterStrings(8, 40).next();
        serve(failure(409, "{\"message\":\"" + message + "\"}"));

        var refused = assertThrows(StartApi.StartActException.class,
                            () -> api.act(ENTRY, "add_issue", Map.of()));

        assertEquals("add_issue: " + message, refused.message("en"));
    }

    @Test
    @DisplayName("a refused act whose body message is a Java stack trace never prints a frame of it")
    void actRefusedNeverPrintsAStackTrace() throws Exception {
        var exception = "de.planmarshall." + Generators.letterStrings(4, 12).next() + "Exception";
        var trace = exception + ": " + Generators.letterStrings(4, 12).next()
                            + "\\n\\tat de.planmarshall.engine." + Generators.letterStrings(4, 12).next()
                            + ".run(Engine.java:42)\\n\\tat java.base/java.lang.Thread.run(Thread.java:1583)";
        serve(failure(500, "{\"message\":\"" + trace + "\"}"));

        var refused = assertThrows(StartApi.StartActException.class,
                            () -> api.act(ENTRY, "add_issue", Map.of()));

        var text = refused.message("en");
        assertAll(
                            () -> assertEquals("add_issue: The runtime's answer cannot be read as a refusal", text),
                            () -> assertFalse(text.contains("at de."), text),
                            () -> assertFalse(text.contains("Exception"), text));
    }

    @Test
    @DisplayName("a chat refusal whose body message is a stack trace beside a known code shows the code's title")
    void chatRefusedTraceBesideACodeShowsTheTitle() throws Exception {
        var trace = "java.lang.IllegalStateException: " + Generators.letterStrings(4, 12).next()
                            + "\\n\\tat de.planmarshall.engine.Chat.end(Chat.java:7)";
        serve(failure(409, "{\"error\":\"act_not_available\",\"message\":\"" + trace + "\"}"));

        var refused = assertThrows(StartApi.StartActException.class, () -> api.endEntryChat(ENTRY));

        var text = refused.message("en");
        assertAll(
                            () -> assertEquals("chat: " + ErrorTexts.title("en", ApiErrorCode.ACT_NOT_AVAILABLE), text),
                            () -> assertFalse(text.contains("at de."), text),
                            () -> assertFalse(text.contains("Exception"), text));
    }

    @Test
    @DisplayName("a refused act whose body message is over-long is capped as every refusal caps it")
    void actRefusedCapsAnOverLongMessage() throws Exception {
        var message = Generators.letterStrings(OperatorRefusedException.MAX_MESSAGE_LENGTH + 50,
                            OperatorRefusedException.MAX_MESSAGE_LENGTH + 400).next();
        serve(failure(409, "{\"message\":\"" + message + "\"}"));

        var refused = assertThrows(StartApi.StartActException.class,
                            () -> api.act(ENTRY, "add_issue", Map.of()));

        assertEquals("add_issue: " + message.substring(0, OperatorRefusedException.MAX_MESSAGE_LENGTH) + "…",
                            refused.message("en"));
    }

    @Test
    @DisplayName("the entry chat's open, turn, proposal answer, and end report a refusal")
    void chatRefused() throws Exception {
        serve(failure(409, "{\"message\":\"no chat\"}"));
        assertAll(
                            () -> assertThrows(StartApi.StartActException.class,
                                                () -> api.openEntryChat("ent-1")),
                            () -> assertThrows(StartApi.StartActException.class,
                                                () -> api.entryChatTurn("ent-1", "hello")),
                            () -> assertThrows(StartApi.StartActException.class,
                                                () -> api.answerEntryChatProposal("ent-1", "T-1", true)),
                            () -> assertThrows(StartApi.StartActException.class,
                                                () -> api.answerEntryChatProposal("ent-1", "T-1", false)),
                            () -> assertThrows(StartApi.StartActException.class,
                                                () -> api.endEntryChat("ent-1")));
    }

    @Test
    @DisplayName("a chat refusal carries the error code of its body")
    void chatRefusalCarriesCode() throws Exception {
        var message = Generators.letterStrings(4, 24).next();
        serve(failure(409, "{\"error\":\"act_not_available\",\"message\":\"" + message + "\"}"));

        var refused = assertThrows(StartApi.StartActException.class, () -> api.endEntryChat(ENTRY));

        assertEquals(ApiErrorCode.ACT_NOT_AVAILABLE, refused.code());
        assertTrue(refused.getMessage().contains(ErrorTexts.title("en", ApiErrorCode.ACT_NOT_AVAILABLE)),
                            refused.getMessage());
        assertFalse(refused.getMessage().contains(message), refused.getMessage());
    }

    @Test
    @DisplayName("a chat refusal whose body names no known code carries none")
    void chatRefusalWithoutCode() throws Exception {
        serve(failure(503, "{\"message\":\"" + Generators.letterStrings(4, 24).next() + "\"}"));

        var refused = assertThrows(StartApi.StartActException.class, () -> api.endEntryChat(ENTRY));

        assertNull(refused.code());
    }

    @ParameterizedTest(name = "in {0}: shows catalogue title for act_not_available instead of server message")
    @ValueSource(strings = {"en", "de"})
    @DisplayName("a refused act with a known code shows the catalogue text in the operator's locale before the server message")
    void actRefusedWithKnownCodeShowsCatalogueTitleFirst(String locale) throws Exception {
        var serverMessage = Generators.letterStrings(12, 32).next();
        serve(failure(409, "{\"error\":\"act_not_available\",\"message\":\"" + serverMessage + "\"}"));

        var refused = assertThrows(StartApi.StartActException.class,
                            () -> api.act(ENTRY, "add_issue", Map.of()));

        var text = refused.message(locale);
        assertAll(
                            () -> assertEquals("add_issue: " + ErrorTexts.title(locale, ApiErrorCode.ACT_NOT_AVAILABLE),
                                                text),
                            () -> assertFalse(text.contains(serverMessage), text));
    }

    @ParameterizedTest(name = "in {0}: shows catalogue title when body names known code in top-level code field")
    @ValueSource(strings = {"en", "de"})
    @DisplayName("a refused act whose body carries a top-level code field shows the catalogue text")
    void actRefusedWithTopLevelCodeFieldShowsCatalogueTitleFirst(String locale) throws Exception {
        var serverMessage = Generators.letterStrings(12, 32).next();
        serve(failure(409, "{\"code\":\"scope_not_found\",\"message\":\"" + serverMessage + "\"}"));

        var refused = assertThrows(StartApi.StartActException.class,
                            () -> api.act(ENTRY, "add_issue", Map.of()));

        var text = refused.message(locale);
        assertAll(
                            () -> assertEquals("add_issue: " + ErrorTexts.title(locale, ApiErrorCode.SCOPE_NOT_FOUND),
                                                text),
                            () -> assertFalse(text.contains(serverMessage), text));
    }

    @Test
    @DisplayName("a reply still written is read again until it is written")
    void entryChatTurnWaitsForTheReply() throws Exception {
        var text = Generators.letterStrings(8, 24).next();
        var reads = new AtomicInteger();
        serve((request, response) -> {
            if ("POST".equals(request.method())) {
                response.json(202, "{\"turn_id\":\"T-1\"}");
            } else if (reads.incrementAndGet() < 3) {
                response.json(200, chatJson("chat.reply", "streaming", ""));
            } else {
                response.json(200, chatJson(CHAT_TURN, "complete", text));
            }
        });
        var waiting = new StartApi(context, new StartApi.ReplyWait(5, Duration.ZERO));
        var chat = waiting.entryChatTurn(ENTRY, Generators.letterStrings(4, 12).next());
        assertAll(
                            () -> assertEquals(3, reads.get()),
                            () -> assertFalse(StartApi.isWriting(chat)),
                            () -> assertEquals(text, chat.turns().getLast().text()));
    }

    @Test
    @DisplayName("the wait for a reply ends after its reads, with the reply still written")
    void entryChatTurnWaitIsBounded() throws Exception {
        var reads = new AtomicInteger();
        serve((request, response) -> {
            if ("POST".equals(request.method())) {
                response.json(202, "{\"turn_id\":\"T-1\"}");
            } else {
                reads.incrementAndGet();
                response.json(200, chatJson(CHAT_TURN, "streaming", ""));
            }
        });
        var waiting = new StartApi(context, new StartApi.ReplyWait(3, Duration.ZERO));
        var chat = waiting.entryChatTurn(ENTRY, Generators.letterStrings(4, 12).next());
        assertAll(
                            () -> assertEquals(3, reads.get()),
                            () -> assertTrue(StartApi.isWriting(chat)));
    }

    @Test
    @DisplayName("interrupting the thread waiting for a start-chat reply ends the wait without the next read")
    void entryChatTurnStopsOnInterruptWithoutNextRead() throws Exception {
        var reads = new AtomicInteger();
        var firstReadDone = new CountDownLatch(1);
        serve((request, response) -> {
            if ("POST".equals(request.method())) {
                response.json(202, "{\"turn_id\":\"T-1\"}");
            } else {
                reads.incrementAndGet();
                response.json(200, chatJson("chat.reply", "streaming", ""));
                firstReadDone.countDown();
            }
        });
        var waiting = new StartApi(context, new StartApi.ReplyWait(5, Duration.ofSeconds(10)));
        var chatRef = new AtomicReference<ChatResource>();
        var failureRef = new AtomicReference<Throwable>();
        var interruptedFlag = new AtomicBoolean();
        var message = Generators.letterStrings(6, 12).next();
        var caller = Thread.ofPlatform().unstarted(() -> {
            try {
                chatRef.set(waiting.entryChatTurn(ENTRY, message));
                interruptedFlag.set(Thread.currentThread().isInterrupted());
            } catch (IOException | RuntimeException e) {
                failureRef.set(e);
            }
        });
        caller.start();
        assertTrue(firstReadDone.await(5, TimeUnit.SECONDS), "first chat read must complete");
        Awaitility.await().atMost(Duration.ofSeconds(5))
                            .until(() -> caller.getState() == Thread.State.TIMED_WAITING);
        caller.interrupt();
        caller.join(5_000);

        assertAll(
                            () -> assertFalse(caller.isAlive(), "waiting thread must exit after interrupt"),
                            () -> assertNull(failureRef.get(), "interrupt must not fail entryChatTurn: " + failureRef.get()),
                            () -> assertEquals(1, reads.get(), "must stop without performing the next read"),
                            () -> assertTrue(interruptedFlag.get(), "interrupt status must be preserved"),
                            () -> assertTrue(StartApi.isWriting(chatRef.get()),
                                                "chat stays in writing state as last read"));
    }

    @Test
    @DisplayName("accept and reject post the proposal's turn to the entry chat's proposal routes")
    void proposalAnswerCarriesTheTurn() throws Exception {
        var turnId = "T-" + Generators.integers(1, 9999).next();
        var posted = new CopyOnWriteArrayList<String>();
        serve((request, response) -> {
            posted.add(request.target() + " " + request.bodyText());
            response.json(200, chatJson(CHAT_TURN, "complete", "done"));
        });
        api.answerEntryChatProposal(ENTRY, turnId, true);
        api.answerEntryChatProposal(ENTRY, turnId, false);
        var body = "{\"turn_id\":\"" + turnId + "\"}";
        assertEquals(List.of(ChatRoutes.entry(ENTRY).accept() + " " + body,
                            ChatRoutes.entry(ENTRY).reject() + " " + body), posted);
    }

    @Test
    @DisplayName("the page before a turn is read on the entry chat's page route, and a refusal is reported")
    void entryChatPageReadsBeforeTheTurn() throws Exception {
        var turnId = "T-" + Generators.integers(1, 9999).next();
        var text = Generators.letterStrings(8, 24).next();
        var read = new CopyOnWriteArrayList<String>();
        serve((request, response) -> {
            read.add(request.method() + " " + request.target());
            if (read.size() == 1) {
                response.json(200, chatJson(CHAT_TURN, "complete", text));
            } else {
                response.json(409, "{\"message\":\"no chat\"}");
            }
        });
        var page = api.entryChatPage(ENTRY, turnId);
        var refused = assertThrows(StartApi.StartActException.class, () -> api.entryChatPage(ENTRY, turnId));
        assertAll(
                            () -> assertEquals("GET " + ChatRoutes.entry(ENTRY).page(turnId), read.getFirst()),
                            () -> assertEquals(text, page.turns().getLast().text()),
                            () -> assertTrue(refused.getMessage().contains("no chat"), refused.getMessage()));
    }

    @Test
    @DisplayName("a reply wait reads at least once and pauses no negative time")
    void replyWaitBounds() {
        var negative = Duration.ofMillis(-1);
        assertAll(
                            () -> assertThrows(IllegalArgumentException.class,
                                                () -> new StartApi.ReplyWait(0, Duration.ZERO)),
                            () -> assertThrows(IllegalArgumentException.class,
                                                () -> new StartApi.ReplyWait(1, negative)));
    }

    /** A chat of the entry with one reply of the role in the given state and status. */
    private static String chatJson(String state, String status, String text) {
        return """
                            {"id":"C-1","subject":{"kind":"entry","id":"ent-1"},
                            "role":{"name":"refine","model":"sonnet"},"scope":"entry","state":"%s",
                            "context":{"knows":[{"key":"chat.knows.description"}],"as_of":"2026-10-19T10:00:05Z"},
                            "turns":[{"turn_id":"T-2","kind":"message","author":"refine","status":"%s",
                            "format":"markdown","untrusted":false,"model":"sonnet","text":"%s","steps":[],
                            "refs":[],"at":"2026-10-19T10:00:05Z"}]}
                            """.formatted(state, status, text);
    }

    @Test
    @DisplayName("a refused projects read is no project")
    void projectsRefused() throws Exception {
        serve(failure(500, "{}"));
        assertTrue(api.projects().isEmpty());
    }

    @ParameterizedTest(name = "a refusal with the body {0} names the catalogue's refusal")
    @ValueSource(strings = {"{}", "{\"message\":null}"})
    @DisplayName("a refused act whose body names nothing says what the catalogue calls an unknown refusal")
    void refusalWithoutAMessageNamesTheCatalogueText(String body) throws Exception {
        serve(failure(409, body));
        var refused = assertThrows(StartApi.StartActException.class,
                            () -> api.act("ent-1", "add_issue", Map.of()));
        assertEquals("add_issue: " + ErrorTexts.title("en", (ApiErrorCode) null), refused.getMessage());
        assertFalse(refused.getMessage().contains("HTTP"), refused.getMessage());
    }

    @ParameterizedTest(name = "a refusal with the body {0} names the runtime's text")
    @ValueSource(strings = {"[]", "not json"})
    @DisplayName("a refused act whose body is a plain text shows it behind the catalogue's prefix")
    void refusalWithAPlainBodyShowsItBehindThePrefix(String body) throws Exception {
        serve(failure(409, body));
        var refused = assertThrows(StartApi.StartActException.class,
                            () -> api.act("ent-1", "add_issue", Map.of()));
        assertEquals("add_issue: The runtime refused: " + body, refused.getMessage());
    }

    @Test
    @DisplayName("a refused act shows the catalogue's text in the operator's locale, the default only for diagnostics")
    void refusalTextTakesTheOperatorLocale() throws Exception {
        var body = Generators.letterStrings(8, 24).next();
        serve(failure(409, body));
        var refused = assertThrows(StartApi.StartActException.class,
                            () -> api.act("ent-1", "add_issue", Map.of()));
        assertAll(
                            () -> assertEquals("add_issue: Die Runtime hat die Anfrage abgelehnt: " + body,
                                                refused.message("de")),
                            () -> assertEquals("add_issue: The runtime refused: " + body, refused.message("en")),
                            () -> assertEquals("add_issue: The runtime refused: " + body, refused.getMessage()));
    }

    @Test
    @DisplayName("the decomposition is absent, and a failed check or commit is reported")
    void decompositionPaths() throws Exception {
        serve((request, response) -> {
            if (DECOMPOSITION.equals(request.target()) && "GET".equals(request.method())) {
                response.send(500, "application/json", "{}");
            } else if ((DECOMPOSITION + "/check").equals(request.target())) {
                response.send(404, "application/json", "{}");
            } else if ((DECOMPOSITION + "/instruct").equals(request.target())) {
                response.send(409, "application/json", "{}");
            } else if ((DECOMPOSITION + "/commit").equals(request.target())) {
                response.send(409, "application/json", "{}");
            } else {
                response.send(404, "application/json", "{}");
            }
        });
        assertAll(
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> api.decomposition("pm-mcp-clients", "relay-hardening")),
                            () -> assertNull(api.checkDecomposition("pm-mcp-clients", "relay-hardening")),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> api.instruct("pm-mcp-clients", "relay-hardening",
                                                                    new DecompositionInstructRequest(null, "x",
                                                                                        InstructAction.EDIT))),
                            () -> assertNull(api.commit("pm-mcp-clients", "relay-hardening")));
    }

    @Test
    @DisplayName("an absent decomposition is null")
    void decompositionAbsent() throws Exception {
        serve(failure(404, "{}"));
        assertNull(api.decomposition("pm-mcp-clients", "relay-hardening"));
    }

    @Test
    @DisplayName("the projects are every enrolled project the explorer reports, favourites included")
    void projectsAreTheExplorersEnrolledProjects() throws Exception {
        var favourite = project(Generators.letterStrings(4, 12).next());
        var other = project(Generators.letterStrings(13, 20).next());
        var explorer = new ProjectExplorer(List.of(favourite), List.of(), List.of(favourite, other), List.of());
        serve((request, response) -> response.json(200, explorer.toJson()));
        assertEquals(List.of(favourite.projectId(), other.projectId()), api.projects());
    }

    @Test
    @DisplayName("an answer that is not the explorer's is refused, never read as no project")
    void projectsAnswerThatIsNotTheExplorersIsRefused() throws Exception {
        var id = Generators.letterStrings(4, 12).next();
        serve((request, response) -> response.json(200, "[{\"project_id\":\"" + id + "\"}]"));
        assertThrows(JsonFormatException.class, () -> api.projects());
    }

    private static EnrolledProject project(String id) {
        return new EnrolledProject(id, id, null, ProjectReadiness.READY, null, 0, 0, 0, null, false, false);
    }
}
