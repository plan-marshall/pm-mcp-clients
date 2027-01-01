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
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectOverviewResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * {@code pm-operator status --watch}: the tree is printed again whenever the work changes, until
 * the stream ends ({@code 15-overview.adoc#status-tree}).
 */
@DisplayName("status --watch prints the tree again as the work changes (CR2-097, CC-009)")
@EnableGeneratorController
class StatusWatchTest {

    private static final String STATUS_BODY = "{\"version\":\"0.1.0\",\"running_since\":\"2026-11-14T10:00:00Z\","
                        + "\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":4}";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private int execute(String... args) {
        var context = new OperatorContext(fixture.environment(), tempDir, true);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private static String overview(String projectId, String name) {
        return new ProjectOverviewResponse(List.of(
                            new ProjectSummary(projectId, name, 0, 0, 0, null, false, Instant.now(), null, false))).toJson();
    }

    @Test
    @DisplayName("an event that changes the work prints the tree again, the watch says how it ends, and a stream"
                        + " the runtime ends is said on stderr with exit 1 (R3-m8)")
    void printsAgainOnAChange() throws Exception {
        var projectId = "prj-" + Generators.letterStrings(4, 8).next();
        var before = "Before " + Generators.letterStrings(5, 9).next();
        var after = "After " + Generators.letterStrings(5, 9).next();
        var reads = new AtomicInteger();
        var detail = new ProjectDetailResponse(projectId, before, List.of(), List.of(), List.of(), null).toJson();
        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, overview(projectId, reads.getAndIncrement() == 0 ? before : after));
            } else if (("/api/v1/projects/" + projectId).equals(request.target())) {
                response.json(200, detail);
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, STATUS_BODY);
            } else if ("/api/v1/events".equals(request.target())) {
                try (var stream = response.events(200)) {
                    stream.send("phase.changed", "{}");
                }
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("status", "--watch");
        var text = out.toString();

        assertAll(
                            () -> assertEquals(1, code, text + err),
                            () -> assertEquals(List.of(
                                                                    "\u2717 The runtime ended the stream of events, so status --watch ends.",
                                                                    "\u2192 pm-operator status shows whether the runtime runs."),
                                                TestText.plain(err.toString()).lines().toList()),
                            () -> assertTrue(text.contains(before), text),
                            () -> assertTrue(text.contains(after), text),
                            () -> assertTrue(text.contains("Watching: printed again when it changes. Ctrl+C ends it."),
                                                text));
    }

    @Test
    @DisplayName("in the console, Ctrl+C ends the watch and nothing else: the verb returns, and says no lost stream")
    void ctrlCInTheConsoleEndsTheWatchOnly() throws Exception {
        var projectId = "prj-" + Generators.letterStrings(4, 8).next();
        var name = "Project " + Generators.letterStrings(5, 9).next();
        var detail = new ProjectDetailResponse(projectId, name, List.of(), List.of(), List.of(), null).toJson();
        var release = new CountDownLatch(1);
        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, overview(projectId, name));
            } else if (("/api/v1/projects/" + projectId).equals(request.target())) {
                response.json(200, detail);
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, STATUS_BODY);
            } else if ("/api/v1/events".equals(request.target())) {
                try (var stream = response.events(200)) {
                    stream.send("heartbeat", "{}");
                    await(release);
                }
            } else {
                response.send(404, null, "");
            }
        });
        var watching = new CountDownLatch(1);
        var printed = new StringWriter() {
            @Override
            public void write(String text, int offset, int length) {
                super.write(text, offset, length);
                if (toString().contains("Ctrl+C ends it.")) {
                    watching.countDown();
                }
            }
        };
        var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream());
        var context = new OperatorContext(fixture.environment(), tempDir, true);
        context.setConsoleActive(true);
        context.useTerminal(terminal);

        try (var executor = Executors.newSingleThreadExecutor()) {
            var run = executor.submit(() -> PmOperator.execute(context, new PrintWriter(printed, true),
                                new PrintWriter(err, true), "status", "--watch"));
            try {
                assertTrue(watching.await(30, TimeUnit.SECONDS), printed + err.toString());

                terminal.raise(Terminal.Signal.INT);

                int code = run.get(30, TimeUnit.SECONDS);
                assertAll(
                                    () -> assertEquals(0, code, printed + err.toString()),
                                    () -> assertEquals("", err.toString()));
            } finally {
                release.countDown();
            }
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    @DisplayName("a stream that cannot be opened is a refusal on stderr with exit 1")
    void refusesWithoutAStream() throws Exception {
        var projectId = "prj-" + Generators.letterStrings(4, 8).next();
        var name = "Project " + Generators.letterStrings(5, 9).next();
        var detail = new ProjectDetailResponse(projectId, name, List.of(), List.of(), List.of(), null).toJson();
        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, overview(projectId, name));
            } else if (("/api/v1/projects/" + projectId).equals(request.target())) {
                response.json(200, detail);
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, STATUS_BODY);
            } else {
                response.send(503, null, "");
            }
        });

        int code = execute("status", "--watch");

        assertAll(
                            () -> assertEquals(1, code, out.toString() + err),
                            () -> assertFalse(err.toString().isBlank(), "the refusal is said: " + out));
    }
}
