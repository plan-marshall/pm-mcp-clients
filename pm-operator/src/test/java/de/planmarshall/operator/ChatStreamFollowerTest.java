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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jline.reader.LineReader;
import org.jline.reader.UserInterruptException;
import org.jline.reader.Widget;
import org.jline.terminal.Terminal;

import de.planmarshall.api.chat.ChatEndedEvent;
import de.planmarshall.api.chat.ChatTurn;
import de.planmarshall.api.json.JsonTree;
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
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What the follower does with the stream outside a followed reply: it keeps the subject's notices
 * and the chat's end for the next prompt, and it drops a malformed or foreign event instead of
 * ending the dialogue.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@DisplayName("ChatStreamFollower")
@Timeout(30)
class ChatStreamFollowerTest {

    private static final String SUBJECT = "fix-relay";

    /** A part of the prompt the operator types at while the role writes. */
    private static final String WRITING = "the reply goes on";

    private RuntimeFixture fixture;
    private VirtualScreenTerminal virtual;
    private OperatorContext context;
    private WorkActionsClient client;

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
                            ClientEnvironment.capture(env), virtual::terminal, null,
                            Clock.fixed(Instant.parse("2026-10-16T10:00:30Z"), ZoneOffset.UTC));
        client = new WorkActionsClient(context);
    }

    @AfterEach
    void tearDown() throws Exception {
        virtual.close();
        fixture.close();
    }

    @Test
    @DisplayName("an end the listener does not show stays in the queue")
    void endTheListenerRefusesStaysQueued() throws Exception {
        var chatId = "C-" + Generators.integers(2, 9).next();
        var refused = new AtomicInteger();
        fixture.start((request, response) -> {
            if (request.target().endsWith("/events")) {
                try (var stream = response.events(200)) {
                    stream.send("chat.ended",
                                        eventData("chat.ended", Map.of("chat_id", chatId, "ended_by", "operator")));
                }
            } else {
                response.send(404, null, "");
            }
        });
        try (var follower = open(true, new ChatStreamFollower.Listener() {

                 @Override
                 public void notice(ChatStreamFollower.NoticeTurn notice) {
                     // this test only carries the end
                 }

                 @Override
                 public boolean ended(ChatEndedEvent ended) {
                     refused.incrementAndGet();
                     return false;
                 }
             })) {
            awaitStreamEnd(follower);
            var pending = follower.drainNotices();
            assertEquals(1, pending.ends().size(), pending.toString());
            assertEquals(1, refused.get());
        }
    }

    @Test
    @DisplayName("both drains keep the first end the stream carried")
    void bothDrainsKeepTheFirstEnd() throws Exception {
        var chatId = "C-" + Generators.integers(2, 9).next();
        fixture.start((request, response) -> {
            if (request.target().endsWith("/events")) {
                try (var stream = response.events(200)) {
                    stream.send("chat.ended",
                                        eventData("chat.ended", Map.of("chat_id", chatId, "ended_by", "operator")));
                    stream.send("chat.ended", eventData("chat.ended",
                                        Map.of("chat_id", chatId, "ended_by", "subject_ended")));
                }
            } else {
                response.send(404, null, "");
            }
        });
        try (var follower = open()) {
            awaitStreamEnd(follower);
            follower.drainQueuedEvents();
            var taken = follower.takePendingEnded(chatId);
            assertNotNull(taken);
            assertEquals(ChatEndedEvent.EndedBy.OPERATOR, taken.endedBy());
        }
    }

    @Test
    @DisplayName("draining the notices keeps the first end the stream carried")
    void drainNoticesKeepsTheFirstEnd() throws Exception {
        var chatId = "C-" + Generators.integers(2, 9).next();
        fixture.start((request, response) -> {
            if (request.target().endsWith("/events")) {
                try (var stream = response.events(200)) {
                    stream.send("chat.ended",
                                        eventData("chat.ended", Map.of("chat_id", chatId, "ended_by", "operator")));
                    stream.send("chat.ended", eventData("chat.ended",
                                        Map.of("chat_id", chatId, "ended_by", "subject_ended")));
                }
            } else {
                response.send(404, null, "");
            }
        });
        try (var follower = open()) {
            awaitStreamEnd(follower);
            var pending = follower.drainNotices();
            assertEquals(1, pending.ends().size(), pending.toString());
            assertEquals(ChatEndedEvent.EndedBy.OPERATOR, pending.ends().getFirst().endedBy());
        }
    }

    @Test
    @DisplayName("a notice and an end queued before the next prompt are taken from the queue")
    void queuedEventsWaitForTheNextPrompt() throws Exception {
        fixture.start((request, response) -> {
            if (request.target().endsWith("/events")) {
                try (var stream = response.events(200)) {
                    stream.send("chat.turn.completed", eventData("chat.turn.completed", notice()));
                    stream.send("chat.ended",
                                        eventData("chat.ended", Map.of("chat_id", "C-1", "ended_by", "operator")));
                }
            } else {
                response.send(404, null, "");
            }
        });
        try (var follower = open()) {
            awaitStreamEnd(follower);
            follower.drainQueuedEvents();
            var pending = follower.drainNotices();
            assertEquals(1, pending.notices().size(), pending.toString());
            assertEquals(1, pending.ends().size(), pending.toString());
            assertEquals("C-1", pending.ends().getFirst().chatId());
        }
    }

    @Test
    @DisplayName("draining the notices reads what is still in the queue")
    void drainNoticesReadsTheQueue() throws Exception {
        fixture.start((request, response) -> {
            if (request.target().endsWith("/events")) {
                try (var stream = response.events(200)) {
                    stream.send("chat.turn.completed", eventData("chat.turn.completed", notice()));
                    stream.send("chat.ended",
                                        eventData("chat.ended", Map.of("chat_id", "C-1", "ended_by", "operator")));
                }
            } else {
                response.send(404, null, "");
            }
        });
        try (var follower = open()) {
            awaitStreamEnd(follower);
            var pending = follower.drainNotices();
            assertEquals(1, pending.notices().size(), pending.toString());
            assertEquals(1, pending.ends().size(), pending.toString());
        }
    }

    @Test
    @DisplayName("a malformed or unrouted stream event is dropped")
    void malformedEventsAreDropped() throws Exception {
        fixture.start((request, response) -> {
            if (request.target().endsWith("/events")) {
                try (var stream = response.events(200)) {
                    stream.send("chat.turn.delta", "[]");
                    stream.send("chat.other", "{\"a\":1}");
                    stream.send("chat.turn.completed", "{}");
                    stream.send("chat.ended", "{}");
                }
            } else {
                response.send(404, null, "");
            }
        });
        try (var follower = open()) {
            awaitStreamEnd(follower);
            var pending = follower.drainNotices();
            assertTrue(pending.notices().isEmpty(), pending.toString());
            assertTrue(pending.ends().isEmpty(), pending.toString());
        }
    }

    @Test
    @DisplayName("a notice and a foreign reply that arrive during a reply do not end it")
    void replyKeepsNoticesAndIgnoresForeignReplies() throws Exception {
        fixture.start((request, response) -> {
            if (request.target().endsWith("/events")) {
                try (var stream = response.events(200)) {
                    stream.send("chat.turn.started", eventData("chat.turn.started", started()));
                    stream.send("chat.turn.completed", eventData("chat.turn.completed", notice()));
                    stream.send("chat.turn.completed",
                                        eventData("chat.turn.completed", message("C-2", "T-8", "Other answer")));
                    stream.send("chat.turn.completed",
                                        eventData("chat.turn.completed", message("C-1", "T-2", "Answer")));
                }
            } else {
                response.send(404, null, "");
            }
        });
        try (var follower = open()) {
            var reader = new StartPrompt(context, new PrintWriter(new StringWriter()), "en_US.UTF-8", false)
                                .reader();
            var outcome = follower.followReply(reader, "C-1", "T-1", "replan", new HashSet<>());
            assertTrue(outcome.completedViaStream());
            var pending = follower.drainNotices();
            assertEquals(1, pending.notices().size(), pending.toString());
            assertTrue(pending.ends().isEmpty(), pending.toString());
        }
    }

    @Nested
    @DisplayName("a reply begun before the chat was read")
    class OpenReplies {

        private static final String STARTED = "chat.turn.started";
        private static final String DELTA = "chat.turn.delta";
        private static final String COMPLETED = "chat.turn.completed";

        private final String first = "First " + Generators.letterStrings(4, 8).next();
        private final String second = "Second " + Generators.letterStrings(4, 8).next();
        private final String third = "Third " + Generators.letterStrings(4, 8).next();
        private final String foreign = "Foreign " + Generators.letterStrings(4, 8).next();
        private final CountDownLatch settled = new CountDownLatch(1);
        /** Whether the stream ends with the finished reply, or closes without it. */
        private boolean completes = true;

        /** Waits until that many events of the stream wait in the follower, without taking one. */
        private static void awaitWaiting(ChatStreamFollower follower, int events) {
            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (follower.waiting() < events && System.nanoTime() < deadline) {
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
            }
            assertTrue(follower.waiting() >= events, "the stream brought " + follower.waiting() + " of " + events);
        }

        /** Serves the events before the gate, waits where {@code gated}, and ends with the finished reply. */
        private void serve(List<String> beforeTheGate, boolean gated, List<String> afterTheGate) throws IOException {
            fixture.start((request, response) -> {
                if (request.target().endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        sendAll(stream, beforeTheGate);
                        if (gated) {
                            settled.await();
                        }
                        sendAll(stream, afterTheGate);
                        if (completes) {
                            stream.send(COMPLETED, eventData(COMPLETED,
                                                message("C-1", "T-2", first + "\n" + second + "\n" + third)));
                        }
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else {
                    response.send(404, null, "");
                }
            });
        }

        /** Sends each entry: {@code null} is the start of the reply, anything else one of its pieces. */
        private void sendAll(FakeRuntimeServer.EventStream stream, List<String> entries) throws IOException {
            for (var entry : entries) {
                if (entry == null) {
                    stream.send(STARTED, eventData(STARTED, started()));
                } else {
                    stream.send(DELTA, eventData(DELTA, piece("C-1", "T-2", entry)));
                    // A piece of another reply and one of another chat are nobody's here.
                    stream.send(DELTA, eventData(DELTA, piece("C-1", "T-1", foreign)));
                    stream.send(DELTA, eventData(DELTA, piece("C-0", "T-2", foreign)));
                }
            }
        }

        private ChatTurn writing(String shown) throws IOException {
            return ChatTurn.fromMap(Map.of("turn_id", "T-2", "kind", "message", "author", "replan",
                                "status", "streaming", "format", "plain", "untrusted", false, "text", shown,
                                "steps", List.of(), "refs", List.of(), "at", "2026-10-16T10:00:01Z"));
        }

        private LineReader reader() {
            return new StartPrompt(context, new PrintWriter(new StringWriter()), "en_US.UTF-8", false).reader();
        }

        private void assertShownOnce(ChatStreamFollower.Outcome outcome, int restarts) {
            var screen = String.join("\n", virtual.screen().lines());
            assertAll(
                                () -> assertTrue(outcome.completedViaStream(), screen),
                                () -> assertEquals(1, times(screen, first), screen),
                                () -> assertEquals(1, times(screen, second), screen),
                                () -> assertEquals(1, times(screen, third), screen),
                                () -> assertEquals(0, times(screen, foreign), screen),
                                () -> assertEquals(restarts + 1, times(screen, "replan answers"), screen),
                                () -> assertEquals(restarts, times(screen, "starts again"), screen));
        }

        @Test
        @DisplayName("with its start in the stream: no piece twice, none lost, and that start is no restart")
        void anchoredByItsStart() throws Exception {
            // The chat showed the reply up to the middle of its second line; the stream had brought more.
            var shown = first + "\nSec";
            serve(Arrays.asList(null, shown, second.substring(3) + "\n", third + "\n"), false, List.of());
            try (var follower = open()) {
                awaitStreamEnd(follower);
                var writing = writing(shown);

                var held = follower.settleQueuedPieces("C-1", writing);
                var outcome = follower.followOpenReply(reader(), "C-1", writing, held, new HashSet<>());

                assertShownOnce(outcome, 0);
            }
        }

        @Test
        @DisplayName("with the stream opened in its middle: the pieces go on where the text ends")
        void openedInTheMiddle() throws Exception {
            var shown = first + "\nSec";
            serve(List.of("Sec", second.substring(3) + "\n", third + "\n"), false, List.of());
            try (var follower = open()) {
                awaitStreamEnd(follower);
                var writing = writing(shown);

                var held = follower.settleQueuedPieces("C-1", writing);
                var outcome = follower.followOpenReply(reader(), "C-1", writing, held, new HashSet<>());

                assertShownOnce(outcome, 0);
            }
        }

        @Test
        @DisplayName("begun again after the chat was read: the start stays and the reply says that it starts again")
        void begunAgain() throws Exception {
            var shown = "Earlier " + Generators.letterStrings(4, 8).next();
            serve(Arrays.asList(null, first + "\n", second + "\n", third + "\n"), false, List.of());
            try (var follower = open()) {
                awaitStreamEnd(follower);
                var writing = writing(shown);

                var held = follower.settleQueuedPieces("C-1", writing);
                var outcome = follower.followOpenReply(reader(), "C-1", writing, held, new HashSet<>());

                assertAll(
                                    () -> assertEquals(ChatStreamFollower.OpenReply.NONE, held),
                                    () -> assertShownOnce(outcome, 1));
            }
        }

        @Test
        @DisplayName("with a piece of the text still on its way: it is passed over when it comes")
        void pieceOnItsWay() throws Exception {
            // The chat showed two lines; the stream has brought the first and brings the second afterwards.
            var shown = first + "\n" + second + "\n";
            serve(Arrays.asList(null, first + "\n"), true, List.of(second + "\n", third + "\n"));
            try (var follower = open()) {
                var writing = writing(shown);
                var awaited = new ChatStreamFollower.OpenReply("", second + "\n", true);

                // The start, the piece and the two foreign pieces sent with it wait; the chat is settled once.
                awaitWaiting(follower, 4);
                var held = follower.settleQueuedPieces("C-1", writing);
                var atTheRead = held;
                settled.countDown();
                var outcome = follower.followOpenReply(reader(), "C-1", writing, held, new HashSet<>());

                assertAll(
                                    () -> assertEquals(awaited, atTheRead),
                                    () -> assertShownOnce(outcome, 0));
            }
        }

        @Test
        @DisplayName("begun again with no piece in the stream yet: the first piece that differs says that it starts again")
        void begunAgainWithoutAPiece() throws Exception {
            var shown = "Earlier " + Generators.letterStrings(4, 8).next();
            serve(Arrays.asList((String) null), true, List.of(first + "\n", second + "\n", third + "\n"));
            try (var follower = open()) {
                var writing = writing(shown);
                var awaited = new ChatStreamFollower.OpenReply("", shown, true);

                awaitWaiting(follower, 1);
                var held = follower.settleQueuedPieces("C-1", writing);
                var atTheRead = held;
                settled.countDown();
                var outcome = follower.followOpenReply(reader(), "C-1", writing, held, new HashSet<>());

                assertAll(
                                    () -> assertEquals(awaited, atTheRead),
                                    () -> assertShownOnce(outcome, 1));
            }
        }

        @Test
        @DisplayName("begun again with pieces that agree at first: the new text keeps its beginning")
        void begunAgainAfterAPieceThatAgrees() throws Exception {
            // The text the chat showed and the new one begin alike; the stream brings that beginning first.
            var alike = first.substring(0, 4);
            var shown = alike + Generators.letterStrings(4, 8).next() + "9";
            serve(Arrays.asList((String) null), true,
                                List.of(alike, first.substring(4) + "\n", second + "\n", third + "\n"));
            try (var follower = open()) {
                var writing = writing(shown);

                awaitWaiting(follower, 1);
                var held = follower.settleQueuedPieces("C-1", writing);
                settled.countDown();
                var outcome = follower.followOpenReply(reader(), "C-1", writing, held, new HashSet<>());

                assertShownOnce(outcome, 1);
            }
        }

        @Test
        @DisplayName("begun again with a piece that agrees already in the stream: the new text keeps that piece too")
        void begunAgainAfterAQueuedPieceThatAgrees() throws Exception {
            var alike = first.substring(0, 4);
            var shown = alike + Generators.letterStrings(4, 8).next() + "9";
            serve(Arrays.asList(null, alike), true, List.of(first.substring(4) + "\n", second + "\n", third + "\n"));
            try (var follower = open()) {
                var writing = writing(shown);

                // The start, the piece and the two foreign pieces sent with it wait; the chat is settled once.
                awaitWaiting(follower, 4);
                var held = follower.settleQueuedPieces("C-1", writing);
                settled.countDown();
                var outcome = follower.followOpenReply(reader(), "C-1", writing, held, new HashSet<>());

                assertAll(
                                    () -> assertEquals(new ChatStreamFollower.OpenReply("", shown.substring(4), true), held),
                                    () -> assertShownOnce(outcome, 1));
            }
        }

        @Test
        @DisplayName("ended by the stream without its completion: the begun line the chat showed is not lost")
        void streamEndsWithoutCompletion() throws Exception {
            var begun = "Begun " + Generators.letterStrings(4, 8).next();
            completes = false;
            serve(List.of(), false, List.of());
            try (var follower = open()) {
                awaitStreamEnd(follower);
                var writing = writing(first + "\n" + begun);

                var held = follower.settleQueuedPieces("C-1", writing);
                var outcome = follower.followOpenReply(reader(), "C-1", writing, held, new HashSet<>());

                var screen = String.join("\n", virtual.screen().lines());
                assertAll(
                                    () -> assertFalse(outcome.completedViaStream(), screen),
                                    () -> assertEquals(1, times(screen, first), screen),
                                    () -> assertEquals(1, times(screen, begun), screen));
            }
        }

        @Test
        @DisplayName("where the chat shows no reply being written: the pieces go, the start stays for the next reply")
        void noneWritten() throws Exception {
            serve(Arrays.asList(null, first + "\n", second + "\n"), false, List.of());
            try (var follower = open()) {
                awaitStreamEnd(follower);

                var held = follower.settleQueuedPieces("C-1", null);
                var outcome = follower.followReply(reader(), "C-1", "", "replan", new HashSet<>());

                assertAll(
                                    () -> assertEquals(ChatStreamFollower.OpenReply.NONE, held),
                                    () -> assertShownOnce(outcome, 0));
            }
        }
    }

    private static int times(String text, String part) {
        return text.split(Pattern.quote(part), -1).length - 1;
    }

    private static Map<String, Object> piece(String chatId, String turnId, String text) {
        return Map.of("chat_id", chatId, "turn_id", turnId, "text", text);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("snapshots")
    @DisplayName("the pieces the stream brought before the chat was read are held against the reply's text")
    void piecesAgainstTheSnapshot(String name, String text, String queued, boolean anchored,
                        ChatStreamFollower.OpenReply expected) {
        assertEquals(expected, ChatStreamFollower.OpenReply.of(text, queued, anchored), name);
    }

    static Stream<Arguments> snapshots() {
        var a = Generators.letterStrings(3, 6).next() + "1";
        var b = Generators.letterStrings(3, 6).next() + "2";
        var c = Generators.letterStrings(3, 6).next() + "3";
        return Stream.of(
                            Arguments.of("no start, no piece", a, "", false, held("", "")),
                            Arguments.of("no start, every piece is in the text", a + b + c, b, false, held("", c)),
                            Arguments.of("no start, the text ends between two pieces", a + b, b + c, false, held(c, "")),
                            Arguments.of("no start, every piece is newer", a, b + c, false, held(b + c, "")),
                            Arguments.of("no start, an empty text holds none", "", a, false, held(a, "")),
                            Arguments.of("a start, no piece yet", a, "", true, sinceStart(a)),
                            Arguments.of("a start, the stream is ahead", a, a + b, true, held(b, "")),
                            Arguments.of("a start, the stream is behind", a + b, a, true, sinceStart(b)),
                            Arguments.of("a start, a piece repeats the end of the text", a + "\n", a + "\n\n" + b, true,
                                                held("\n" + b, "")),
                            Arguments.of("a start, another text: begun again", a, b, true, null));
    }

    private static ChatStreamFollower.OpenReply held(String past, String awaited) {
        return new ChatStreamFollower.OpenReply(past, awaited, false);
    }

    private static ChatStreamFollower.OpenReply sinceStart(String awaited) {
        return new ChatStreamFollower.OpenReply("", awaited, true);
    }

    @Nested
    @DisplayName("what is typed while the role writes")
    class TypedWhileTheRoleWrites {

        private static final String CTRL_C = "\u0003";

        private final CountDownLatch typed = new CountDownLatch(1);
        private final AtomicBoolean closedByTheReply = new AtomicBoolean();
        private final AtomicReference<ChatStreamFollower.Outcome> outcome = new AtomicReference<>();

        /** Serves a reply that starts at once and ends when {@link #typed} is counted down. */
        private void serveAReply() throws IOException {
            var reply = Generators.letterStrings(6, 12).next();
            fixture.start((request, response) -> {
                if (request.target().endsWith("/events")) {
                    try (var stream = response.events(200)) {
                        stream.send("chat.turn.started", eventData("chat.turn.started", started()));
                        if (typed.await(10, TimeUnit.SECONDS)) {
                            stream.send("chat.turn.completed",
                                                eventData("chat.turn.completed", message("C-1", "T-2", reply)));
                        }
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                } else {
                    response.send(404, null, "");
                }
            });
        }

        private Thread follow(ChatStreamFollower follower) {
            return follow(follower, UnaryOperator.identity());
        }

        private Thread follow(ChatStreamFollower follower, UnaryOperator<LineReader> wrapped) {
            var reader = wrapped.apply(new StartPrompt(context, new PrintWriter(new StringWriter()), "en_US.UTF-8", false)
                                .reader());
            return Thread.ofPlatform().start(() -> outcome.set(
                                follower.followReply(reader, "C-1", "T-1", "replan", new HashSet<>())));
        }

        /** Types the text and waits until the line editor drew it, which proves that it took it. */
        private void typeHalf(String text) throws InterruptedException {
            virtual.type(text);
            assertTrue(virtual.awaitOutput(text, 1, 5000), virtual.rawOutput());
        }

        @Test
        @DisplayName("and not entered when the reply ends is kept as it stands, its last space included")
        void keepsAHalfTypedLine() throws Exception {
            var half = Generators.letterStrings(6, 12).next() + " " + Generators.letterStrings(6, 12).next() + " ";
            serveAReply();
            try (var follower = open()) {
                var following = follow(follower);
                assertTrue(virtual.awaitOutput(WRITING, 1, 5000), virtual.rawOutput());
                typeHalf(half);

                typed.countDown();
                following.join(5000);

                assertEquals(List.of(half), outcome.get().heldLines());
            }
        }

        @Test
        @DisplayName("stands behind the lines entered before it, in order")
        void keepsAHalfTypedLineBehindTheEnteredOnes() throws Exception {
            var entered = Generators.letterStrings(6, 12).next();
            var half = Generators.letterStrings(13, 20).next();
            serveAReply();
            try (var follower = open()) {
                var following = follow(follower);
                assertTrue(virtual.awaitOutput(WRITING, 1, 5000), virtual.rawOutput());
                virtual.type(entered + "\n");
                typeHalf(half);

                typed.countDown();
                following.join(5000);

                assertEquals(List.of(entered, half), outcome.get().heldLines());
            }
        }

        @Test
        @DisplayName("is given up by Ctrl+C, which interrupts the chat as it did")
        void ctrlCStillInterrupts() throws Exception {
            var entered = Generators.letterStrings(13, 20).next();
            serveAReply();
            try (var follower = open()) {
                var following = follow(follower);
                assertTrue(virtual.awaitOutput(WRITING, 1, 5000), virtual.rawOutput());
                virtual.type(entered + "\n");
                typeHalf(Generators.letterStrings(6, 12).next());

                virtual.type(CTRL_C);
                following.join(5000);

                assertAll(
                                    () -> assertTrue(outcome.get().interrupted(), "Ctrl+C interrupts the chat"),
                                    () -> assertEquals(List.of(entered), outcome.get().heldLines(),
                                                        "the line entered before is told, the one given up is not"));
            } finally {
                typed.countDown();
            }
        }

        @ParameterizedTest(name = "as a signal: {0}")
        @ValueSource(booleans = {false, true})
        @DisplayName("and given up by Ctrl+C is not kept when the reply ends before the interrupt is handled")
        void ctrlCAtTheEndOfTheReplyKeepsNothing(boolean signal) throws Exception {
            serveAReply();
            try (var follower = open()) {
                var following = follow(follower, this::endTheReplyBeforeTheInterruptIsHandled);
                assertTrue(virtual.awaitOutput(WRITING, 1, 5000), virtual.rawOutput());
                typeHalf(Generators.letterStrings(6, 12).next());

                if (signal) {
                    virtual.terminal().raise(Terminal.Signal.INT);
                } else {
                    virtual.type(CTRL_C);
                }
                following.join(5000);

                assertAll(
                                    () -> assertTrue(closedByTheReply.get(), "the reply ended before the interrupt was handled"),
                                    () -> assertEquals(List.of(), outcome.get().heldLines()));
            } finally {
                typed.countDown();
            }
        }

        @Test
        @DisplayName("leaves the line editor as it was, and what another reply installed since then in place")
        void restoresOnlyItsOwnWidgets() throws Exception {
            serveAReply();
            var editor = new AtomicReference<LineReader>();
            try (var follower = open()) {
                var following = follow(follower, reader -> {
                    editor.set(reader);
                    return reader;
                });
                assertTrue(virtual.awaitOutput(WRITING, 1, 5000), virtual.rawOutput());
                var widgets = editor.get().getWidgets();
                Widget newer = () -> true;
                widgets.put(LineReader.INTERRUPT, newer);

                typed.countDown();
                following.join(5000);

                assertAll(
                                    () -> assertSame(newer, widgets.get(LineReader.INTERRUPT)),
                                    () -> assertNull(widgets.get(LineReader.CALLBACK_INIT)));
            }
        }

        /** The reader, which passes an interrupt on only after the reply ended and closes the prompt. */
        private LineReader endTheReplyBeforeTheInterruptIsHandled(LineReader reader) {
            return (LineReader) Proxy.newProxyInstance(LineReader.class.getClassLoader(), new Class<?>[]{LineReader.class},
                                (_, method, arguments) -> {
                                    try {
                                        return method.invoke(reader, arguments);
                                    } catch (InvocationTargetException e) {
                                        if (e.getCause() instanceof UserInterruptException) {
                                            var closing = new CountDownLatch(1);
                                            reader.getTerminal().handle(Terminal.Signal.INT, _ -> closing.countDown());
                                            typed.countDown();
                                            closedByTheReply.set(closing.await(5, TimeUnit.SECONDS));
                                        }
                                        throw e.getCause();
                                    }
                                });
        }
    }

    private ChatStreamFollower open() {
        return open(false, noopListener());
    }

    private ChatStreamFollower open(boolean immediateNotices, ChatStreamFollower.Listener listener) {
        return ChatStreamFollower.open(client, "plan", SUBJECT, "en_US.UTF-8", ignored -> {
        }, listener, immediateNotices);
    }

    private static ChatStreamFollower.Listener noopListener() {
        return new ChatStreamFollower.Listener() {

            @Override
            public void notice(ChatStreamFollower.NoticeTurn notice) {
                // this follower test reads the queue, not the printed notices
            }

            @Override
            public boolean ended(ChatEndedEvent ended) {
                // this follower test reads the queue, not the printed end
                return false;
            }
        };
    }

    private static void awaitStreamEnd(ChatStreamFollower follower) {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (follower.isActive() && System.nanoTime() < deadline) {
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
        }
    }

    private static Map<String, Object> notice() {
        var line = Map.of("key", "chat.line.task_ended", "args", Map.of("task_id", "TASK-4", "outcome", "done"),
                            "refs", List.of(), "at", "2026-10-16T10:00:20Z");
        return Map.of("chat_id", "C-1", "turn_id", "T-9", "kind", "notice", "status", "complete",
                            "untrusted", false, "text", "", "refs", List.of(), "lines", List.of(line));
    }

    private static Map<String, Object> message(String chatId, String turnId, String text) {
        return Map.of("chat_id", chatId, "turn_id", turnId, "kind", "message", "status", "complete",
                            "untrusted", false, "text", text, "refs", List.of(), "lines", List.of());
    }

    private static Map<String, Object> started() {
        return Map.of("chat_id", "C-1", "turn_id", "T-2", "kind", "message", "author", "replan",
                            "format", "plain", "untrusted", false, "model", "sonnet",
                            "context", Map.of("knows", List.of(), "as_of", "2026-10-16T10:00:00Z"));
    }

    private static String eventData(String eventName, Map<String, Object> payload) {
        var map = new LinkedHashMap<String, Object>();
        map.put("event", eventName);
        map.put("at", "2026-10-16T10:00:01Z");
        map.put("scope", Map.of("kind", "plan", "id", SUBJECT));
        map.putAll(payload);
        return JsonTree.write(map);
    }
}
