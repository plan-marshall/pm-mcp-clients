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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

import de.planmarshall.api.chat.ChatEndedEvent;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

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
            assertEquals("C-1", pending.ends().getFirst().chatId());        }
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
