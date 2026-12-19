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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.tui.TerminalCapability;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The dumb and piped degradation of the terminal client (PLAN-26 D2): an unknown plan is refused
 * on stderr without first announcing a full-screen fallback, and a piped output carries no SGR.
 */
@DisplayName("dumb and piped terminal degradation")
class DegradationTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("an unknown plan on a dumb terminal is refused without first announcing the fallback")
    void unknownPlanOnDumbTerminalRefusesWithoutFallbackFirst() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> response.send(404, null, ""));
            var environment = new HashMap<>(fixture.environment());
            environment.put("TERM", "dumb");
            environment.put("LANG", "en_US.UTF-8");
            var out = new StringWriter();
            var err = new StringWriter();
            var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                                () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]),
                                                    new ByteArrayOutputStream()), null);

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                                "plan", "nope");

            var fallback = MessageCatalogue.format("en", "operator.tui.unavailable.dumb_terminal", Map.of());
            assertAll(
                                () -> assertEquals(1, code, err.toString()),
                                () -> assertTrue(err.toString().contains("This runtime does not know the request"),
                                                    err.toString()),
                                () -> assertFalse(err.toString().contains(fallback), err.toString())
            );
        }
    }

    @Test
    @DisplayName("the one dumb rule switches OSC, the bell and SGR off on dumb, dumb-color and pipes")
    void dumbRuleCoversOscAndBell() {
        var dumb = TerminalCapability.forEnvironment(true, Map.of("TERM", "dumb"));
        var dumbColor = TerminalCapability.forEnvironment(true, Map.of("TERM", "dumb-color"));
        var piped = TerminalCapability.forEnvironment(false, Map.of("TERM", "xterm-256color"));
        assertAll(
                            () -> assertFalse(dumb.attributesEnabled(), dumb.toString()),
                            () -> assertFalse(dumb.oscEnabled(), dumb.toString()),
                            () -> assertFalse(dumb.bellEnabled(), dumb.toString()),
                            () -> assertFalse(dumbColor.attributesEnabled(), dumbColor.toString()),
                            () -> assertFalse(dumbColor.oscEnabled(), dumbColor.toString()),
                            () -> assertFalse(dumbColor.bellEnabled(), dumbColor.toString()),
                            () -> assertFalse(piped.attributesEnabled(), piped.toString()),
                            () -> assertFalse(piped.oscEnabled(), piped.toString()),
                            () -> assertFalse(piped.bellEnabled(), piped.toString())
        );
    }

    @Test
    @DisplayName("piped output without a terminal carries no SGR sequence")
    void pipedOutputCarriesNoSgr() throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0)
                                 .scenario(StandardScenarios.RUNNING_WORK)
                                 .timing(MockTiming.ORDERED)
                                 .build())) {
            var environment = new HashMap<String, String>();
            environment.put(MachinePaths.ENV_BASE, runtime.base().toString());
            environment.put("LANG", "en_US.UTF-8");
            environment.put("TERM", "xterm-256color");
            var out = new StringWriter();
            var err = new StringWriter();
            var context = new OperatorContext(environment, tempDir, false,
                                ClientEnvironment.capture(environment),
                                () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]),
                                                    new ByteArrayOutputStream()), null);

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "status");
            var output = out.toString();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(output.contains("pm-mcp-clients"), output),
                                () -> assertFalse(output.contains("\u001b"), output)
            );
        }
    }
}
