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

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("config aspect --project")
class ConfigAspectProjectTest {

    private static final String PROJECT_ID = "pm-mcp-clients";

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

    private int execute(String... args) {
        return executeWithTyped("q\n", args);
    }

    private int executeWithTyped(String typed, String... args) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(input, new ByteArrayOutputStream()), null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    @ParameterizedTest(name = "{0} accepts --project")
    @ValueSource(strings = {"language", "models", "roles", "providers", "plan-defaults"})
    @DisplayName("a project-level aspect accepts --project and scopes its state, step and result reads to the project")
    void projectLevelAspectAcceptsProject(String verb) throws Exception {
        var targets = new ArrayList<String>();
        var steps = new ArrayList<String>();
        fixture.start((request, response) -> {
            var path = path(request);
            targets.add(request.method() + " " + request.target());
            if ("/api/v1/onboarding/state".equals(path)) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(path)) {
                steps.add(request.bodyText());
                response.json(200, request.bodyText().contains("reconfigure:" + verb)
                                    ? aspectFrame(verb) : settingsChoose(verb));
            } else if ("/api/v1/config".equals(path)) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("1\n", "config", verb, "--project", PROJECT_ID);

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertTrue(targets.contains("GET /api/v1/onboarding/state?project=" + PROJECT_ID),
                                                targets.toString()),
                            () -> assertTrue(targets.stream().anyMatch(target -> target.startsWith(
                                                                    "POST /api/v1/onboarding/step?project=" + PROJECT_ID)),
                                                targets.toString()),
                            () -> assertTrue(steps.stream().anyMatch(body -> body.contains(
                                                "reconfigure:" + verb)), steps.toString()),
                            () -> assertTrue(targets.contains("GET /api/v1/config?project=" + PROJECT_ID),
                                                targets.toString()));
    }

    @ParameterizedTest(name = "{0} accepts --project")
    @ValueSource(strings = {"harnesses", "credentials"})
    @DisplayName("an aspect without a project level accepts the option and names the levels it has")
    void machineOnlyAspectRefusesProject(String verb) throws Exception {
        fixture.start((request, response) -> response.send(404, null, ""));

        int code = execute("config", verb, "--project", PROJECT_ID);

        assertAll(
                            () -> assertEquals(2, code, err.toString()),
                            () -> assertFalse(err.toString().contains("Unknown option"), err.toString()),
                            () -> assertTrue(err.toString().toLowerCase().contains("machine"), err.toString()));
    }

    @Test
    @DisplayName("--project ? offers the enrolled projects as a list and scopes the run to the chosen project")
    void projectQuestionOffersTheEnrolledProjects() throws Exception {
        var targets = new ArrayList<String>();
        fixture.start((request, response) -> {
            var path = path(request);
            targets.add(request.method() + " " + request.target());
            if ("/api/v1/projects".equals(path)) {
                response.json(200, "{\"favourites\":[],\"recent\":[],\"all_projects\":["
                                    + "{\"project_id\":\"pm-mcp-clients\",\"display_name\":\"pm-mcp-clients\"}],"
                                    + "\"being_added\":[]}");
            } else if ("/api/v1/onboarding/state".equals(path)) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(path)) {
                response.json(200, request.bodyText().contains("reconfigure:language")
                                    ? aspectFrame("language") : settingsChoose("language"));
            } else if ("/api/v1/config".equals(path)) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("1\n1\n", "config", "language", "--project", "?");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertTrue(targets.contains("GET /api/v1/projects"), targets.toString()),
                            () -> assertTrue(targets.contains("GET /api/v1/onboarding/state?project=" + PROJECT_ID),
                                                targets.toString()),
                            () -> assertTrue(targets.stream().anyMatch(target -> target.startsWith(
                                                                    "POST /api/v1/onboarding/step?project=" + PROJECT_ID)),
                                                targets.toString()),
                            () -> assertTrue(targets.contains("GET /api/v1/config?project=" + PROJECT_ID),
                                                targets.toString()));
    }

    private static String path(FakeRuntimeServer.Request request) {
        var target = request.target();
        var question = target.indexOf('?');
        return question < 0 ? target : target.substring(0, question);
    }

    private static final String ONBOARD_COMPLETED = """
                        {"state":{"state_id":"onboard.completed","kind":"completed"},
                         "facts":{"summary":"done"},
                         "links":[{"id":"settings","rel":"next","method":"POST","href":"/api/v1/onboarding/step"}]}
                        """;

    private static String settingsChoose(String verb) {
        return """
                            {"state":{"state_id":"settings.choose","kind":"operator_wait"},
                             "facts":{"summary":"Machine settings"},
                             "links":[{"id":"reconfigure:%s","rel":"alt","method":"POST",
                                       "href":"/api/v1/onboarding/step"},
                                      {"id":"done","rel":"next","method":"POST",
                                       "href":"/api/v1/onboarding/step","preselected":true}]}
                            """.formatted(verb);
    }

    private static String aspectFrame(String verb) {
        var stateId = switch (verb) {
            case "language" -> "language.reconfigure";
            case "models" -> "catalogue.reconfigure";
            case "roles" -> "roles.reconfigure";
            case "providers" -> "providers.reconfigure";
            case "plan-defaults" -> "defaults.reconfigure";
            default -> throw new IllegalArgumentException("no aspect frame for " + verb);
        };
        return """
                            {"state":{"state_id":"%s","kind":"operator_wait"},
                             "facts":{"summary":"Aspect rerun"},
                             "links":[{"id":"set","rel":"submit","method":"POST",
                                       "href":"/api/v1/onboarding/step","preselected":true}]}
                            """.formatted(stateId);
    }
}
