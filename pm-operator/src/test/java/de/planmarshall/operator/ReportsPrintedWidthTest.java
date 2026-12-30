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

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@EnableGeneratorController
@DisplayName("printed reports cut nothing: subject, body and open hint are whole (TE-205, CR2-048)")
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
    @DisplayName("a long body and its hint stand whole on the line below the row")
    void printedRowsAreWhole() throws Exception {
        var id = "rep-" + Generators.integers(1000, 9999).next();
        var plan = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
        var epic = "epic-" + Generators.letterStrings(4, 8).next().toLowerCase();
        var subject = "started by " + epic + " (2 of 3 at once)";
        var body = IntStream.range(0, 30).mapToObj(_ -> Generators.letterStrings(4, 9).next())
                            .collect(Collectors.joining(" ")) + ".";
        fixture.start((request, response) -> {
            if ("/api/v1/reports".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {"items":[
                                      {"id":"%1$s","from":{"project_id":"pm-mcp-clients","epic_id":"%3$s",
                                       "plan_id":"%2$s"},"kind":"plan.started",
                                       "subject":"%2$s %4$s",
                                       "created_at":"2026-10-16T11:21:00Z",
                                       "body":"%5$s",
                                       "detail":"/api/v1/plans/%2$s"}
                                    ],"unread_count":1,"has_older":false,"older_count":0}
                                    """.formatted(id, plan, epic, subject, body));
            } else {
                response.send(404, null, "");
            }
        });

        var context = new OperatorContext(fixture.environment(), tempDir, true);
        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "reports");
        var plain = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, plain),
                            () -> assertTrue(plain.contains("reports open " + id), plain),
                            () -> assertTrue(plain.contains(body), plain),
                            () -> assertTrue(plain.contains("Started by " + epic + " (2 of 3 at once)"), plain),
                            () -> assertFalse(plain.contains("\u2026"), plain));
    }
}
