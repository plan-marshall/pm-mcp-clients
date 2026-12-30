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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.LineReaders;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * The prompt that stays open while a decision is open ends once the decision is answered elsewhere,
 * also when the event that says so arrives while a check is still asked (PLAN-UI3-15, deliverable 8).
 */
@EnableGeneratorController
@DisplayName("HeldPrompt")
class HeldPromptTest {

    /** The changes the prompt takes up before the first check may answer: the opened stream, and the event. */
    private static final int CHANGES_BEFORE_THE_ANSWER = 2;

    private final String plan = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
    private final String address = plan + "/Q-" + Generators.integers(100, 999).next();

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

    @Test
    @Timeout(60)
    @DisplayName("an event that arrives while a check runs leads to one more check, which ends the prompt")
    void eventDuringACheckLeadsToOneMoreCheck() throws Exception {
        var firstCheckRunning = new CountDownLatch(1);
        var secondCheck = new CountDownLatch(1);
        var done = new CountDownLatch(1);
        fixture.start((request, response) -> {
            if (!request.target().endsWith("/events")) {
                response.send(404, null, "");
                return;
            }
            try (var stream = response.events(200)) {
                if (firstCheckRunning.await(20, TimeUnit.SECONDS)) {
                    stream.send("decision.answered", answered());
                    done.await(40, TimeUnit.SECONDS);
                }
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            }
        });
        var closing = new AtomicReference<@Nullable Map<String, Object>>();
        var checks = new AtomicInteger();
        // The prompt acknowledges each change it takes up: the opened stream first, then the event.
        var taken = new CountDownLatch(CHANGES_BEFORE_THE_ANSWER);
        var eventTaken = new AtomicBoolean();
        BooleanSupplier released = () -> {
            if (checks.getAndIncrement() == 0) {
                // The first check is still asked when the event arrives: it answers only once the
                // prompt has acknowledged the event, and it answers that the decision is still open.
                firstCheckRunning.countDown();
                eventTaken.set(awaitQuietly(taken));
                return false;
            }
            secondCheck.countDown();
            return closing.get() != null;
        };
        var outcome = new AtomicReference<HeldPrompt.@Nullable Outcome>();
        var left = new AtomicReference<@Nullable RuntimeException>();
        try (var term = VirtualScreenTerminal.create(80, 24)) {
            var env = new HashMap<>(fixture.environment());
            var context = new OperatorContext(env, fixture.base().getParent(), true, ClientEnvironment.capture(env),
                                term::terminal, null);
            var reader = LineReaders.on(term.terminal());
            var runner = Thread.ofPlatform().unstarted(() -> {
                try {
                    outcome.set(HeldPrompt.askWhileOpen(new WorkActionsClient(context), "plan-decision", address,
                                        new HeldPrompt.Row(reader, "> ", ""), closing, released, taken::countDown));
                } catch (StartPrompt.StartLeftException e) {
                    left.set(e);
                }
            });
            runner.start();

            var checkedAgain = secondCheck.await(15, TimeUnit.SECONDS);
            if (!checkedAgain) {
                // Without the second check nothing ends the prompt: the test ends it.
                term.endOfInput();
                runner.interrupt();
            }
            runner.join(TimeUnit.SECONDS.toMillis(20));
            done.countDown();

            var ended = outcome.get();
            assertAll(
                                () -> assertTrue(eventTaken.get(),
                                                    "the prompt took the event up while the first check was still asked"),
                                () -> assertNotNull(closing.get(), "the event that ended the decision was read"),
                                () -> assertTrue(checkedAgain, "one more check follows the event; checks: " + checks.get()),
                                () -> assertFalse(runner.isAlive(), "the prompt ended"),
                                () -> assertNull(left.get(), "the prompt was not left"),
                                () -> assertNotNull(ended, "the prompt ended by the decision's end"),
                                () -> assertNull(ended == null ? "" : ended.line(), "it ended without a line"));
        }
    }

    /** @return whether the latch was released in time; a check that is interrupted answers that it was not */
    private static boolean awaitQuietly(CountDownLatch latch) {
        try {
            return latch.await(15, TimeUnit.SECONDS);
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private String answered() {
        var map = new LinkedHashMap<String, Object>();
        map.put("event", "decision.answered");
        map.put("at", Instant.ofEpochSecond(Generators.integers(0, Integer.MAX_VALUE).next()).toString());
        map.put("scope", Map.of("kind", "plan", "id", plan));
        map.put("address", address);
        return JsonTree.write(map);
    }
}
