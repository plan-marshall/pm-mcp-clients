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
import java.util.HashMap;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.testsupport.RuntimeFixture;

/**
 * A plan's pull request in a printed verb ({@code 19-actions.adoc}): its number is a terminal
 * hyperlink (OSC 8) where the terminal takes escape sequences, and the plain number elsewhere.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@DisplayName("The pull request number of a printed verb")
class PullRequestLinkTest {

    private static final String OSC_8 = "\u001b]8;;";
    private static final String ST = "\u001b\\";

    @TempDir
    Path home;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private int number;
    private String url;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        number = Generators.integers(1, 9_999).next();
        url = "https://github.com/" + Generators.letterStrings(4, 12).next() + "/pull/" + number;
        var epic = """
                            {"epic_id":"relay-hardening","project_id":"pm-mcp-clients",
                             "display_name":"pm-mcp-clients","state":"running","auto_start":true,
                             "overlap_max_files":0,"scope":1,"running":0,
                             "workstreams":[{"id":"WS-1","name":"Reconnect","open":true,"rows":[
                               {"plan_id":"relay-reconnect-backoff","title":"relay-reconnect-backoff",
                                "status":"shipped","pull_request_number":%d,"pull_request_url":"%s"}]}],
                             "sources":[],"landings":1,
                             "findings":{"new":0,"open":0,"kept":0},"watches":{"new":0,"open":0,"kept":0},
                             "tokens":{"total":{"total":0,"input":0,"output":0,"measured":false,"floor":false,
                                               "measured_tasks":0,"not_measured_tasks":0},
                                       "own":{"total":0,"input":0,"output":0,"measured":false,"floor":false,
                                              "measured_tasks":0,"not_measured_tasks":0},"plans":[]},
                             "events":[]}
                            """.formatted(number, url);
        fixture.start((request, response) -> {
            if ("/api/v1/epics/relay-hardening".equals(request.target())) {
                response.json(200, epic);
            } else {
                response.send(404, null, "");
            }
        });
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private int epic(String term, String language, boolean terminal) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("TERM", term);
        environment.put("LANG", language);
        var context = new OperatorContext(environment, home, terminal);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "epic", "relay-hardening");
    }

    @Test
    @DisplayName("is a hyperlink on a terminal that takes escape sequences")
    void isAHyperlinkOnATerminal() {
        var exit = epic("xterm-256color", "en_US.UTF-8", true);

        var link = OSC_8 + url + ST + "#" + number + OSC_8 + ST;
        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals(2, ConsoleSession.count(out.toString(), link),
                                                "the plan's row and its landing: " + out)
        );
    }

    @ParameterizedTest(name = "TERM={0} LANG={1} terminal={2}")
    @CsvSource({"dumb, en_US.UTF-8, true", "xterm-256color, C, true", "xterm-256color, en_US.UTF-8, false"})
    @DisplayName("is the plain number on a dumb terminal, in ASCII and in a pipe")
    void isPlainElsewhere(String term, String language, boolean terminal) {
        var exit = epic(term, language, terminal);

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertTrue(out.toString().contains("#" + number), out.toString()),
                            () -> assertFalse(out.toString().contains(OSC_8), out.toString())
        );
    }
}
