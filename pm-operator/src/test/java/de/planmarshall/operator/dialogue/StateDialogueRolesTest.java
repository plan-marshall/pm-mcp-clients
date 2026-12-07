/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.PmOperator;
import de.planmarshall.operator.tui.Glyphs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies colour roles and {@code NO_COLOR} stripping on {@link StateDialogue} (PLAN-241 D3).
 */
@DisplayName("StateDialogue roles")
class StateDialogueRolesTest {

    private static final Pattern SGR = Pattern.compile("\u001b\\[[0-9;]*m");
    private static final Pattern COLOUR_SGR = Pattern.compile("\u001b\\[3[0-7]m");

    @Test
    @DisplayName("StateDialogue paints done, failed, attention, running, place and muted roles and strips colour under NO_COLOR")
    void stateDialogueCarriesRoles(@TempDir Path tempDir) throws Exception {
        var coloured = runFrames(tempDir, false, false);
        var noColor = runFrames(tempDir, true, false);
        var dumb = runFrames(tempDir, true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[32m"), "expected DONE (32m): " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[31m"), "expected DANGER (31m): " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[33m"), "expected ATTENTION (33m): " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[36m"), "expected RUNNING (36m): " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[1m"), "expected PLACE (1m): " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[2m"), "expected MUTED (2m): " + coloured),
                            () -> assertFalse(COLOUR_SGR.matcher(noColor).find(),
                                                "NO_COLOR must strip colour escapes: " + noColor),
                            () -> assertEquals(stripSgr(coloured), stripSgr(noColor)),
                            () -> assertTrue(coloured.contains("\u001b[1m[3/10]")
                                                && coloured.contains(Glyphs.SEP + "\u001b[0m\u001b[33m"),
                                                "step name before separator must keep PLACE role: " + coloured),
                            () -> assertEquals(stripSgr(coloured), dumb));
    }

    private static String runFrames(Path tempDir, boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var getStep = new AtomicInteger();
            var postStep = new AtomicInteger();
            var working = """
                                {"state":"detect","step":2,"total_steps":10,
                                 "operator":{"state":{"state_id":"project.detect","kind":"working"},
                                   "facts":{"summary":"Detecting build setup"}}}
                                """;
            var waiting = """
                                {"state":"identity","step":3,"total_steps":10,
                                 "operator":{"state":{"state_id":"project.identity","kind":"operator_wait"},
                                   "facts":{"summary":"Choose identity","looks_for":"claude"},
                                   "links":[{"id":"next","method":"POST","preselected":true}]}}
                                """;
            var failed = """
                                {"state":"probe","step":4,"total_steps":10,
                                 "operator":{"state":{"state_id":"project.probe","kind":"failed"},
                                   "facts":{"summary":"Probe failed"},
                                   "links":[{"id":"next","method":"POST","preselected":true}]}}
                                """;
            var completed = """
                                {"state":"completed","step":10,"total_steps":10,
                                 "operator":{"state":{"state_id":"project.completed","kind":"completed"},
                                   "facts":{"summary":"Project setup complete"}}}
                                """;
            fixture.start((request, response) -> {
                if ("/api/v1/projects/cui-parent/setup".equals(request.target())) {
                    if ("POST".equals(request.method())) {
                        int n = postStep.incrementAndGet();
                        response.json(200, n == 1 ? failed : completed);
                    } else {
                        int n = getStep.getAndIncrement();
                        response.json(200, n == 0 ? working : waiting);
                    }
                } else {
                    response.send(404, null, "");
                }
            });
            var termOut = new ByteArrayOutputStream();
            var out = new StringWriter();
            var err = new StringWriter();
            var env = env(fixture.environment(), noColor, dumb);
            try (var terminal = new DumbTerminal(
                                     new ByteArrayInputStream("1\n1\n".getBytes(StandardCharsets.UTF_8)), termOut)) {
                var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), () -> terminal,
                                    null);
                PmOperator.execute(ctx, new PrintWriter(out, true), new PrintWriter(err, true),
                                    "project", "setup", "cui-parent");
                return out.toString() + err.toString() + termOut.toString(StandardCharsets.UTF_8);
            }
        }
    }

    private static void writeLive(RuntimeFixture fixture) throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid()
                            + ",\"start_instant\":\"" + self.info().startInstant().orElseThrow() + "\"}");
        fixture.writeToken("mock-token");
    }

    private static Map<String, String> env(Map<String, String> baseEnv, boolean noColor, boolean dumb) {
        var env = new HashMap<>(baseEnv);
        env.put("LANG", "en_US.UTF-8");
        env.put("TERM", dumb ? "dumb" : "xterm-256color");
        if (noColor) {
            env.put("NO_COLOR", "1");
        } else {
            env.remove("NO_COLOR");
        }
        return env;
    }

    private static String stripSgr(String text) {
        return SGR.matcher(text).replaceAll("");
    }
}
