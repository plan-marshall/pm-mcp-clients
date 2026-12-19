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

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.runtime.MockTiming;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@EnableGeneratorController
@DisplayName("CatalogueCommand")
class CatalogueCommandTest {

    @TempDir
    Path tempDir;

    private MockRuntime mock;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws IOException {
        mock = MockRuntime.start(MockRuntimeConfig.builder().timing(MockTiming.ORDERED).build());
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (mock != null) {
            mock.close();
        }
    }

    private int executeWithInput(String input, String... args) {
        var context = new OperatorContext(mock.environment(), tempDir, true,
                            ClientEnvironment.capture(mock.environment()),
                            () -> new DumbTerminal(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                                                new ByteArrayOutputStream()),
                            null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private int execute(String... args) {
        return executeWithInput("", args);
    }

    @Test
    @DisplayName("show lists the effective records with their level and host-deciding marker")
    void showListsRecords() {
        int code = execute("catalogue", "domains", "show");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("Catalogue domains"), text),
                            () -> assertTrue(text.contains("java  enabled"), text),
                            () -> assertTrue(text.contains("implementation  maven  shipped  host-deciding"), text));
    }

    @Test
    @DisplayName("a confirmed host-deciding set is written at the machine level")
    void confirmedHostDecidingIsWritten() {
        var value = "gradle-" + Generators.letterStrings(3, 6).next();

        int set = execute("catalogue", "domains", "set", "java", "implementation", value, "--yes");
        out.getBuffer().setLength(0);
        int show = execute("catalogue", "domains", "show");

        assertAll(
                            () -> assertEquals(0, set, out + err.toString()),
                            () -> assertEquals(0, show, err.toString()),
                            () -> assertTrue(out.toString().contains("implementation  " + value + "  machine"), out.toString()));
    }

    @Test
    @DisplayName("an unconfirmed host-deciding set writes nothing")
    void unconfirmedHostDecidingWritesNothing() {
        int refused = executeWithInput("n\n", "catalogue", "domains", "set", "java", "implementation", "gradle");
        var prompt = out.toString();
        out.getBuffer().setLength(0);
        int show = execute("catalogue", "domains", "show");

        assertAll(
                            () -> assertEquals(1, refused, prompt + err.toString()),
                            () -> assertTrue(prompt.contains("implementation"), prompt),
                            () -> assertTrue(prompt.contains("gradle"), prompt),
                            () -> assertTrue(err.toString().contains("Nothing was written"), err.toString()),
                            () -> assertTrue(out.toString().contains("implementation  maven  shipped"), out.toString()));
    }

    @Test
    @DisplayName("a member that does not decide the host is written without confirmation")
    void ordinaryMemberNeedsNoConfirmation() {
        var login = "login-" + Generators.letterStrings(3, 8).next();

        int code = execute("catalogue", "review-bots", "set", "coderabbit", "author_login", login);
        int show = execute("catalogue", "review-bots", "show");

        assertAll(
                            () -> assertEquals(0, code, out + err.toString()),
                            () -> assertEquals(0, show, err.toString()),
                            () -> assertTrue(out.toString().contains("author_login  " + login + "  machine"), out.toString()));
    }

    @Test
    @DisplayName("an invalid effective record is refused invalid_arguments with its finding in the detail")
    void invalidEffectiveRecord() {
        int code = execute("catalogue", "domains", "set", "java", "ecosystem", "rust", "--yes");

        assertAll(
                            () -> assertEquals(1, code, out + err.toString()),
                            () -> assertTrue(err.toString().contains("unknown_ecosystem"), err.toString()),
                            () -> assertTrue(err.toString().contains("/records/java/ecosystem"), err.toString()));
    }

    @Test
    @DisplayName("an unknown catalogue or member is refused target_not_found")
    void unknownCatalogueOrMember() {
        int unknownCatalogue = execute("catalogue", "no-such", "show");
        err.getBuffer().setLength(0);
        int unknownMember = execute("catalogue", "domains", "set", "java", "no-such", "x", "--yes");

        assertAll(
                            () -> assertEquals(1, unknownCatalogue, out + err.toString()),
                            () -> assertEquals(1, unknownMember, out + err.toString()),
                            () -> assertTrue(err.toString().contains(ErrorTexts.title("en", ApiErrorCode.TARGET_NOT_FOUND)),
                                                err.toString()));
    }

    @Test
    @DisplayName("a stale write is refused conflict")
    void staleWriteConflict() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            fixture.start((request, response) -> {
                if ("GET".equals(request.method())) {
                    response.json(200, """
                                        {"catalogue":"domains","records":[{"key":"java","enabled":true,"revision":1,
                                         "members":[{"name":"ecosystem","value":"java","level":"shipped","host_deciding":false}]}]}
                                        """);
                } else {
                    response.json(409, "{\"error\":\"conflict\"}");
                }
            });
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()),
                                () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]),
                                                    new ByteArrayOutputStream()),
                                null);

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                                "catalogue", "domains", "set", "java", "ecosystem", "python", "--yes");

            assertAll(
                                () -> assertEquals(1, code, out + err.toString()),
                                () -> assertTrue(err.toString().contains(ErrorTexts.title("en", ApiErrorCode.CONFLICT)),
                                                    err.toString()));
        }
    }

    @Test
    @DisplayName("set, unset, disable and enable change the record at the machine level")
    void unsetAndSwitch() {
        int set = execute("catalogue", "domains", "set", "java", "ecosystem", "python", "--yes");
        out.getBuffer().setLength(0);
        int afterSet = execute("catalogue", "domains", "show");
        var setText = out.toString();
        int unset = execute("catalogue", "domains", "unset", "java", "ecosystem");
        out.getBuffer().setLength(0);
        int afterUnset = execute("catalogue", "domains", "show");
        var unsetText = out.toString();
        int disable = execute("catalogue", "domains", "disable", "java");
        out.getBuffer().setLength(0);
        int afterDisable = execute("catalogue", "domains", "show");
        var disableText = out.toString();
        int enable = execute("catalogue", "domains", "enable", "java");
        out.getBuffer().setLength(0);
        int afterEnable = execute("catalogue", "domains", "show");
        var enableText = out.toString();

        assertAll(
                            () -> assertEquals(0, set, err.toString()),
                            () -> assertTrue(afterSet == 0 && setText.contains("ecosystem  python  machine"), setText),
                            () -> assertEquals(0, unset, err.toString()),
                            () -> assertTrue(afterUnset == 0 && unsetText.contains("ecosystem  java  shipped"), unsetText),
                            () -> assertEquals(0, disable, err.toString()),
                            () -> assertTrue(afterDisable == 0 && disableText.contains("java  disabled"), disableText),
                            () -> assertEquals(0, enable, err.toString()),
                            () -> assertTrue(afterEnable == 0 && enableText.contains("java  enabled"), enableText));
    }

    @Test
    @DisplayName("--project selects the project level for writes and reads")
    void projectScope() {
        int set = execute("catalogue", "domains", "set", "java", "ecosystem", "python", "--project", "pm", "--yes");
        out.getBuffer().setLength(0);
        int projectShow = execute("catalogue", "domains", "show", "--project", "pm");
        var projectText = out.toString();
        out.getBuffer().setLength(0);
        int machineShow = execute("catalogue", "domains", "show");
        var machineText = out.toString();

        assertAll(
                            () -> assertEquals(0, set, err.toString()),
                            () -> assertEquals(0, projectShow, err.toString()),
                            () -> assertTrue(projectText.contains("ecosystem  python  project"), projectText),
                            () -> assertEquals(0, machineShow, err.toString()),
                            () -> assertTrue(machineText.contains("ecosystem  java  shipped"), machineText));
    }
}
