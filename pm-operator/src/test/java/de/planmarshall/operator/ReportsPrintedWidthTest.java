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

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;

import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.TuiLayout;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("printed reports fit 80 columns and keep the open hint whole (TE-205)")
class ReportsPrintedWidthTest {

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

    @Test
    @DisplayName("every printed reports line fits 80 cells and no hint splits inside its id")
    void printedRowsFitEighty() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {"items":[
                                      {"id":"rep-0143","from":{"project_id":"pm-mcp-clients","epic_id":"relay-hardening",
                                       "plan_id":"relay-token-store"},"kind":"plan.started",
                                       "subject":"relay-token-store started by relay-hardening (2 of 3 at once)",
                                       "created_at":"2026-10-16T11:21:00Z",
                                       "body":"This is a longer body text that wraps across multiple lines in the report card body preview, demonstrating that overflowing body text is clamped to one line until the operator toggles the body display control.",
                                       "detail_link":"/api/v1/plans/relay-token-store"}
                                    ],"unread_count":1,"has_older":false,"older_count":0}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        var context = new OperatorContext(fixture.environment(), tempDir, true);
        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "reports");
        var plain = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, plain),
                            () -> assertTrue(plain.contains("reports open rep-0143"), plain),
                            () -> {
                                for (var line : plain.split("\n")) {
                                    assertTrue(TuiLayout.displayWidth(line) <= 80,
                                                        "line wider than 80 cells (" + TuiLayout.displayWidth(line)
                                                                            + "): " + line);
                                }
                            });
    }
}
