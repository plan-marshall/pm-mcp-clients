/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.actions;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import de.planmarshall.api.chat.ChatResource;
import de.planmarshall.api.chat.ChatRoutes;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.OperatorContext;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifies that {@link WorkActionsClient} routes entry chats through {@link ChatRoutes#entry(String)}
 * and opens entry SSE streams on {@code /api/v1/entries/{id}/events}.
 */
@EnableGeneratorController
@DisplayName("WorkActionsClient entry chat routes")
class WorkActionsClientTest {

    private RuntimeFixture fixture;
    private WorkActionsClient client;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        fixture.writeToken("test-token");
        var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true);
        client = new WorkActionsClient(context);
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    @Test
    @DisplayName("awaitReply on an entry chat ends at the interrupt instead of reading on")
    void awaitReplyStopsOnInterrupt() throws Exception {
        var entryId = "ent-" + Generators.letterStrings(4, 10).next();
        var operatorTurn = "T-1";
        var reads = new AtomicInteger();
        var chatJson = """
                            {"id":"C-1","subject":{"kind":"entry","id":"%s"},\
                            "role":{"name":"refine","model":"sonnet"},"scope":"entry","state":"chat.reply",\
                            "context":{"knows":[],"as_of":"2026-10-19T10:00:05Z"},"turns":[\
                            {"turn_id":"T-1","kind":"message","author":"operator","status":"complete",\
                             "format":"plain","untrusted":false,"text":"hi","steps":[],"refs":[],\
                             "at":"2026-10-19T10:00:00Z"},\
                            {"turn_id":"T-2","kind":"message","author":"refine","status":"streaming",\
                             "format":"plain","untrusted":false,"model":"sonnet","text":"","steps":[],"refs":[],\
                             "at":"2026-10-19T10:00:05Z"}]}"""
                            .formatted(entryId);
        fixture.start((request, response) -> {
            if (ChatRoutes.entry(entryId).chat().equals(request.target())) {
                reads.incrementAndGet();
                response.json(200, chatJson);
            } else {
                response.send(404, null, "");
            }
        });

        var finished = new AtomicReference<ChatResource>();
        var aborted = new AtomicBoolean();
        var thread = Thread.ofPlatform().start(() -> {
            try {
                finished.set(client.awaitReply("entry", entryId, operatorTurn, null));
            } catch (IOException _) {
                aborted.set(true);
            }
        });
        var deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (reads.get() == 0 && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
        thread.interrupt();
        thread.join(Duration.ofSeconds(10));

        assertAll(
                            () -> assertTrue(reads.get() >= 1, "the wait read the chat at least once"),
                            () -> assertTrue(reads.get() <= 2,
                                                "the interrupt ends the wait instead of reading on: " + reads.get()),
                            () -> assertFalse(thread.isAlive(), "the waiting thread ends at the interrupt"),
                            () -> assertTrue(finished.get() != null || aborted.get(),
                                                "the wait returns its last read or ends at the aborted read"));
    }

    @Test
    @DisplayName("entry chat operations and event stream reach the entry's routes")
    void reachesEntryChatRoutes() throws Exception {
        var entryId = "ent-" + Generators.letterStrings(4, 10).next();
        var turnId = "T-" + Generators.integers(1, 999).next();
        var clientTurnId = Generators.letterStrings(6, 12).next();
        var message = Generators.letterStrings(6, 16).next();
        var routes = ChatRoutes.entry(entryId);
        var requests = new CopyOnWriteArrayList<String>();
        var chatJson = """
                            {"id":"C-1","subject":{"kind":"entry","id":"%s"},\
                            "role":{"name":"refine","model":"sonnet"},"scope":"entry","state":"chat.turn",\
                            "context":{"knows":[],"as_of":"2026-10-19T10:00:05Z"},"turns":[]}"""
                            .formatted(entryId);
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if (request.target().endsWith("/events")) {
                response.send(200, "text/event-stream", "");
            } else if (request.target().endsWith("/turns")) {
                response.json(202, "{\"turn_id\":\"" + turnId + "\"}");
            } else {
                response.json(200, chatJson);
            }
        });

        client.openChat("entry", entryId);
        client.chat("entry", entryId);
        client.postTurn("entry", entryId, message, clientTurnId);
        client.chatPage("entry", entryId, turnId);
        client.chatProposal("entry", entryId, turnId, true);
        client.chatProposal("entry", entryId, turnId, false);
        client.stopReply("entry", entryId, turnId);
        client.endChat("entry", entryId);
        try (var events = client.openEvents("entry", entryId)) {
            assertEquals(200, events.status());
        }

        assertAll(
                            () -> assertEquals(List.of(
                                                                    "POST " + routes.chat(),
                                                                    "GET " + routes.chat(),
                                                                    "POST " + routes.turns(),
                                                                    "GET " + routes.page(turnId),
                                                                    "POST " + routes.accept(),
                                                                    "POST " + routes.reject(),
                                                                    "POST " + routes.stop(turnId),
                                                                    "POST " + routes.end(),
                                                                    "GET /api/v1/entries/" + entryId + "/events"),
                                                requests),
                            () -> assertTrue(requests.stream().noneMatch(r -> r.contains("/plans/"))));
    }
}
