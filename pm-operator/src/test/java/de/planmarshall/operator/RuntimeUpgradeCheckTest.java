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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("runtime upgrade --check asks the consent and names both versions (TE-204)")
class RuntimeUpgradeCheckTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final AtomicInteger checks = new AtomicInteger();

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

    private void stubCheck(String consents) throws IOException {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.9.1\"}");
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, "{\"revision\":1,\"consents\":" + consents + "}");
            } else if ("/api/v1/operator/runtime/upgrade/check".equals(request.target())) {
                checks.incrementAndGet();
                response.json(200, """
                                    {"version":"0.10.0","available":true,"release_date":"2026-10-11",
                                     "release_notes_url":"/api/v1/system/release-notes?version=0.10.0"}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });
    }

    private int executeWithInput(String input, String... args) throws IOException {
        stubCheck("[]");
        var terminal = new DumbTerminal(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                            new ByteArrayOutputStream());
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            new OperatorContext.Seams(() -> terminal, null, null));
        var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        return code;
    }

    @Test
    @DisplayName("asks the check_updates consent and prints the newer version, the date, the installed one and the notes hint")
    void asksConsentAndPrintsBothVersions() throws IOException {
        var code = executeWithInput("y\n", "runtime", "upgrade", "--check");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(1, checks.get(), "the check is sent after the consent"),
                            () -> assertTrue(out.toString().contains("Check for a newer version?"), out.toString()),
                            () -> assertTrue(out.toString().contains("0.10.0 available (2026-10-11)"), out.toString()),
                            () -> assertTrue(out.toString().contains("installed 0.9.1"), out.toString()),
                            () -> assertTrue(out.toString().contains("runtime upgrade --notes"), out.toString()));
    }

    @Test
    @DisplayName("--consent check_updates answers the consent for this run without asking")
    void consentOptionAnswersWithoutAsking() throws IOException {
        var code = executeWithInput("", "runtime", "upgrade", "--check", "--consent", "check_updates");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(1, checks.get()),
                            () -> assertTrue(out.toString().contains("0.10.0 available (2026-10-11)"), out.toString()),
                            () -> assertTrue(out.toString().contains("installed 0.9.1"), out.toString()));
    }

    @Test
    @DisplayName("declining the consent sends no check and prints nothing found")
    void decliningSendsNoCheck() throws IOException {
        var code = executeWithInput("n\n", "runtime", "upgrade", "--check");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(0, checks.get()),
                            () -> assertTrue(out.toString().contains("Nothing was done."), out.toString()));
    }
}
