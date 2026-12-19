/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.relay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.planmarshall.api.PmVersion;
import de.planmarshall.api.host.HostDetection;
import de.planmarshall.api.testsupport.RuntimeFixture;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

@DisplayName("pm-mcp command line")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class PmMcpTest {

    private RuntimeFixture fixture;
    private LineSink out;
    private LineSink err;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        out = new LineSink();
        err = new LineSink();
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private int run(Map<String, String> environment, InputStream stdin, String... args) {
        var context = new CliContext(environment, stdin, Path.of("").toAbsolutePath(), fixture.base().getParent());
        return PmMcp.execute(context, out.writer(), err.writer(), args);
    }

    private int run(String... args) {
        return run(fixture.environment(), new ByteArrayInputStream(new byte[0]), args);
    }

    @Test
    @DisplayName("--version prints the release version")
    void version() throws Exception {
        assertEquals(0, run("--version"));
        assertEquals("pm-mcp " + PmVersion.current(), out.next(1));
    }

    @Test
    @DisplayName("--help names the harness and the job relay")
    void help() {
        assertEquals(0, run("--help"));
        assertTrue(out.text().contains("Harness-facing command line of PM-MCP."), out.text());
        assertTrue(out.text().contains("serve"), out.text());
    }

    @Nested
    @DisplayName("serve refuses")
    class Refusals {

        @Test
        @DisplayName("serve without --job is refused")
        void usage() {
            assertEquals(ServeCommand.EXIT_REFUSED, run("serve"));
            assertTrue(err.text().startsWith("pm-mcp serve: "));
            assertTrue(err.text().contains("--job"));
            assertEquals("", out.text());
        }

        @Test
        @DisplayName("serve --client is an unknown option")
        void clientOptionRemoved() {
            assertEquals(2, run("serve", "--client", "claude"));
            assertTrue(err.text().contains("Unknown option"), err.text());
            assertEquals("", out.text());
        }

        @Test
        @DisplayName("a worker relay without its token or socket is refused")
        void missingWorkerArguments() {
            assertEquals(ServeCommand.EXIT_REFUSED, run("serve", "--job"));
            assertEquals(ServeCommand.EXIT_REFUSED, run("serve", "--job", "--socket", "/s"));
        }
    }

    @Nested
    @DisplayName("serve relays")
    class Relays {

        @Test
        @DisplayName("a worker through its job token, reading no file of PM_MCP_BASE")
        void worker() throws Exception {
            var jobToken = "job-" + Generators.letterStrings(8, 16).next();
            var jobId = "job-" + Generators.letterStrings(4, 10).next();
            var server = fixture.start((request, response) -> response.json(200, "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{}}"));
            fixture.acceptJobToken(jobToken);
            Files.delete(fixture.paths().runtimeToken());
            var environment = new HashMap<String, String>();
            environment.put("PM_MCP_JOB_TOKEN", jobToken);
            environment.put("PM_MCP_JOB_ID", jobId);
            environment.put("PM_MCP_BASE", "/nonexistent");
            var stdin = new ByteArrayInputStream("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}\n"
                    .getBytes(StandardCharsets.UTF_8));
            var exit = new AtomicInteger(-1);
            var relay = Thread.ofPlatform().start(() -> exit.set(run(environment, stdin, "serve", "--job", "--socket",
                    fixture.paths().socket().toString())));

            var request = server.awaitRequest(Duration.ofSeconds(5));
            relay.join(5000);

            assertEquals(0, exit.get());
            assertEquals(jobId, request.header("PM-MCP-Generation"));
            assertEquals(jobToken, request.header("PM-MCP-Job-Token"));
        }
    }
}
