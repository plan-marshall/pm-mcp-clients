/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.system;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.system.RuntimeMetrics;
import de.planmarshall.api.system.SystemSnapshot;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.PmOperator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("system --watch prints the view again as figures change (TE-209)")
class SystemWatchD4Test {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid()
                            + ",\"start_instant\":\"" + self.info().startInstant().orElseThrow() + "\"}");
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private static String version() {
        return Generators.integers(1, 9).next() + "." + Generators.integers(10, 99).next() + "."
                            + Generators.integers(100, 999).next();
    }

    private static String snapshotJson(String version) {
        var base = SystemLevelTest.sampleSnapshot();
        var rt = base.runtime();
        var changed = new RuntimeMetrics(version, rt.build(), rt.startedAt(), rt.uptimeSeconds(),
                            rt.heapUsedBytes(), rt.heapMaxBytes(), rt.residentMemoryBytes(), rt.cpuPercent(),
                            rt.machineStoreBytes(), rt.diskFreeBytes(), rt.measuredAt(), rt.socketListener(),
                            rt.loopbackListener(), rt.networkListener(), rt.pairedDevicesCount(),
                            rt.relaysBehindCount(), rt.relaysBehindVersion(), rt.newerVersion(),
                            rt.newerVersionDate(), rt.newerVersionCheckedAt(), rt.releaseNotesLink(),
                            rt.upgradeSupported(), rt.upgradeUnsupportedReason(), List.of());
        return JsonTree.write(new SystemSnapshot(changed, base.work(), base.workers(), base.jobs(), base.models(),
                            base.cleanup(), base.window(), base.project()).toMap());
    }

    @ParameterizedTest
    @ValueSource(strings = {"system.metrics", "runtime.draining", "runtime.drain_withdrawn"})
    @DisplayName("an event the runtime sends for the figures prints the snapshot again (CR2-281)")
    void watchPrintsOnTheRuntimesEvents(String eventName) throws Exception {
        var reads = new AtomicInteger();
        var firstVersion = version();
        var secondVersion = version();
        var first = snapshotJson(firstVersion);
        var second = snapshotJson(secondVersion);
        fixture.start((request, response) -> {
            if (request.target().startsWith("/api/v1/system")) {
                response.json(200, reads.getAndIncrement() == 0 ? first : second);
            } else if ("/api/v1/events".equals(request.target())) {
                try (var stream = response.events(200)) {
                    stream.send(eventName, "{}");
                }
            } else {
                response.send(404, null, "");
            }
        });
        var env = fixture.environment();
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env));

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "system", "--watch");
        var text = out.toString();

        assertAll(
                            // the fixture ends the stream, which the watch says: only the operator ends a watch
                            () -> assertEquals(1, code, text + err.toString()),
                            () -> assertTrue(err.toString().contains("so system --watch ends."), err.toString()),
                            () -> assertTrue(text.contains(firstVersion), text),
                            () -> assertTrue(text.contains(secondVersion), text),
                            () -> assertTrue(text.contains("Watching: printed again when it changes. Ctrl+C ends it."),
                                                text),
                            () -> assertTrue(reads.get() >= 2, "reads: " + reads.get()));
    }

    @Test
    @DisplayName("a stream that cannot be opened is a refusal on stderr with exit 1, never a silent end (CC-073)")
    void watchRefusesWithoutAStream() throws Exception {
        var first = snapshotJson(version());
        fixture.start((request, response) -> {
            if (request.target().startsWith("/api/v1/system")) {
                response.json(200, first);
            } else {
                response.send(503, null, "");
            }
        });
        var env = fixture.environment();
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env));

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "system", "--watch");

        assertAll(
                            () -> assertEquals(1, code, out.toString() + err),
                            () -> assertFalse(err.toString().isBlank(), "the refusal is said: " + out));
    }

    @Test
    @DisplayName("a runtime that does not answer the watch is a refusal on stderr with exit 1, never 'not running'"
                        + " with exit 0")
    void watchRefusesWhenTheRuntimeDoesNotAnswer() {
        // The record names a live process, and nothing listens where the watch opens its stream.
        var env = fixture.environment();
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env));

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "system", "--watch");

        assertAll(
                            () -> assertEquals(1, code, out.toString() + err),
                            () -> assertFalse(err.toString().isBlank(), "the refusal is said: " + out),
                            () -> assertEquals("", out.toString()));
    }

    @Test
    @DisplayName("without --watch, a runtime that does not answer is said as not running, with exit 0")
    void printSaysNotRunningWhenTheRuntimeDoesNotAnswer() {
        var env = fixture.environment();
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env));

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "system");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertTrue(out.toString().contains("The runtime is not running."), out.toString()),
                            () -> assertEquals("", err.toString()));
    }
}
