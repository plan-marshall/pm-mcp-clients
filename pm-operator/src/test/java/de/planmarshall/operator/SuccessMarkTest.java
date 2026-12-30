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
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The success mark is drawn one way by every verb (CR2-359): a leading {@code ✓} in the done role,
 * painted where the line is printed by {@link OperatorStyle#done(String, Style)}, never by the writer.
 */
@EnableGeneratorController
@DisplayName("the success mark")
class SuccessMarkTest {

    private static final String DONE_MARK = "\u001b[32m\u2713\u001b[0m ";

    @TempDir
    Path tempDir;

    private final String project = "pr-" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        fixture.start((request, response) -> {
            if (request.target().startsWith("/api/v1/projects/" + project + "/")) {
                response.json(200, "{\"ok\":true}");
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[{\"key\":\"custom.timeout\",\"value\":\"30\",\"origin\":\"machine\",\"revision\":4}]");
            } else if (request.target().startsWith("/api/v1/config/")) {
                response.json(200, "{\"key\":\"custom.timeout\",\"value\":\"60\",\"origin\":\"machine\",\"revision\":5}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        fixture.close();
    }

    private int execute(String term, String... args) throws IOException {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "en_US.UTF-8");
        environment.put("TERM", term);
        var terminal = new DumbTerminal("xterm", "xterm-256color", new ByteArrayInputStream(new byte[0]),
                            new ByteArrayOutputStream(), StandardCharsets.UTF_8);
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                            () -> terminal, null);
        return PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    @ParameterizedTest(name = "[{0}] -> [{1}]")
    @CsvSource(delimiter = '|', ignoreLeadingAndTrailingWhitespace = false, value = {
                        "\u2713 stored|\u001b[32m\u2713\u001b[0m stored",
                        "stored|\u001b[32m\u2713\u001b[0m stored",
                        "  \u2713 stored|  \u001b[32m\u2713\u001b[0m stored",
                        "  stored|  \u001b[32m\u2713\u001b[0m stored"})
    @DisplayName("the helper paints the leading mark, adds it where the text has none, and keeps the indentation")
    void helperPaintsTheLeadingMark(String line, String expected) {
        assertEquals(expected, OperatorStyle.done(line, Style.enabled()));
    }

    @Test
    @DisplayName("the helper leaves the mark plain where colour is off, and a line that is painted already as it is")
    void helperWithoutColour() {
        var painted = OperatorStyle.done("stored", Style.enabled());

        assertAll(
                            () -> assertEquals("\u2713 stored", OperatorStyle.done("stored", Style.forEnvironment(false, new HashMap<>(), null))),
                            () -> assertEquals(painted, OperatorStyle.done(painted, Style.enabled())));
    }

    @Test
    @DisplayName("project favourite prints its success with the mark in the done role")
    void projectFavourite() throws Exception {
        int code = execute("xterm-256color", "project", "favourite", project);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().startsWith(DONE_MARK + "Project " + project + " favourite: on"), out.toString()));
    }

    @Test
    @DisplayName("config set prints its success with the mark in the done role")
    void configSet() throws Exception {
        int code = execute("xterm-256color", "config", "set", "custom.timeout", "60");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains(DONE_MARK), out.toString()));
    }

    @Test
    @DisplayName("a terminal without attributes gets the mark without a sequence")
    void dumbTerminalIsPlain() throws Exception {
        int code = execute("dumb", "project", "favourite", project);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().startsWith("\u2713 Project " + project + " favourite: on"),
                                                out.toString()),
                            () -> assertFalse(out.toString().contains("\u001b["), out.toString()));
    }
}
