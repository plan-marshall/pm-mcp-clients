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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@EnableGeneratorController
@DisplayName("config aspect effective values and non-interactive runs")
class ConfigAspectValuesTest {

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

    private int execute(String typed, boolean interactive, String... args) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(fixture.environment(), tempDir, interactive,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(input, new ByteArrayOutputStream()), null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    static Stream<Arguments> aspectCases() {
        return Stream.of(OnboardingAspect.values()).map(aspect -> {
            var expected = expectedFor(aspect);
            return Arguments.of(expected[0], expected[1], expected[2], expected[3], expected[4]);
        });
    }

    private static String[] expectedFor(OnboardingAspect aspect) {
        return switch (aspect) {
            case LANGUAGE -> new String[]{"language", "language.choose", "language.interface", "fr", "machine"};
            case HARNESSES -> new String[]{"harnesses", "harness.choose", "harness.enrolled",
                                "claude", "machine"};
            case MODELS -> new String[]{"models", "catalogue.select", "models.allowed",
                                "anthropic:claude", "project"};
            case ROLES -> new String[]{"roles", "roles.review", "roles", "default", "machine"};
            case CREDENTIALS -> new String[]{"credentials", "store.choose",
                                "credentials.store", "operating system's store", "machine"};
            case PROVIDERS -> new String[]{"providers", "providers.select",
                                "providers.verified", "github", "team"};
            case PLANS -> new String[]{"plan-defaults", "defaults.review",
                                "plan_defaults.landing", "pull-request", "machine"};
        };
    }

    @ParameterizedTest(name = "{0} prints its effective values and their source")
    @MethodSource("aspectCases")
    @DisplayName("each aspect prints its effective values and their source after the run")
    void eachAspectPrintsEffectiveValuesAndSource(String verb, String stateId, String key, String value,
                        String origin) throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText();
                if (body.contains("reconfigure:" + verb)) {
                    response.json(200, frame(stateId, "{\"" + field(stateId) + "\":\"" + value + "\"}"));
                } else {
                    response.json(200, SETTINGS_CHOOSE);
                }
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[{\"key\":\"" + key + "\",\"value\":\"" + value + "\",\"origin\":\""
                                    + origin + "\",\"revision\":1}]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("\n\n", true, "config", verb);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains(MessageCatalogue.hasKey("en", "operator.config.label." + key)
                                                ? MessageCatalogue.get("en", "operator.config.label." + key) : key), text),
                            () -> assertTrue(text.contains(value), text),
                            () -> assertTrue(text.contains(origin), text));
    }

    @Test
    @DisplayName("config plan-defaults labels landing, method, asking and posture and shows their values")
    void planDefaultsShowsLabelledCurrentValues() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText();
                if (body.contains("reconfigure:plan-defaults")) {
                    response.json(200, frame("defaults.review",
                                        "{\"landing\":\"main\",\"method\":\"test-first\","
                                                            + "\"asking\":\"key-points\",\"posture\":\"standard\"}"));
                } else {
                    response.json(200, SETTINGS_CHOOSE);
                }
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("", true, "config", "plan-defaults", "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("Landing"), text),
                            () -> assertTrue(text.contains("Method"), text),
                            () -> assertTrue(text.contains("Asking"), text),
                            () -> assertTrue(text.contains("Posture"), text),
                            () -> assertTrue(text.contains("main"), text),
                            () -> assertTrue(text.contains("test-first"), text),
                            () -> assertTrue(text.contains("key-points"), text),
                            () -> assertTrue(text.contains("standard"), text));
    }

    @Test
    @DisplayName("the values an aspect prints after its run stand in columns (CR2-044)")
    void effectiveValuesStandInColumns() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                response.json(200, request.bodyText().contains("reconfigure:plan-defaults")
                                    ? frame("defaults.review", "{}") : SETTINGS_CHOOSE);
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[{\"key\":\"plan_defaults.asking\",\"value\":\"ask.key-points\","
                                    + "\"origin\":\"default\",\"revision\":0},"
                                    + "{\"key\":\"plan_defaults.landing\",\"value\":\"landing.pull-request\","
                                    + "\"origin\":\"machine\",\"revision\":3}]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("", true, "config", "plan-defaults", "--yes");

        var rows = TestText.plain(out.toString()).lines().filter(line -> line.startsWith("  \u2713"))
                            .map(line -> line.split("(?<=\\S) {3,}")).toList();
        var lines = TestText.plain(out.toString()).lines().filter(line -> line.startsWith("  \u2713")).toList();
        assertAll(
                            () -> assertEquals(0, code, out + err.toString()),
                            () -> assertEquals(2, rows.size(), out.toString()),
                            () -> assertEquals(lines.get(0).indexOf(rows.get(0)[1]), lines.get(1).indexOf(rows.get(1)[1]),
                                                "the values start in one column: " + lines),
                            () -> assertEquals(lines.get(0).lastIndexOf(rows.get(0)[2]),
                                                lines.get(1).lastIndexOf(rows.get(1)[2]),
                                                "the levels start in one column: " + lines));
    }

    @Test
    @DisplayName("an argument the dialogue never used stays unused and is never credited as the change")
    void unusedArgumentIsNotCreditedAsTheChange() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText();
                if (body.contains("reconfigure:plan-defaults")) {
                    response.json(200, frame("defaults.review", "{\"method\":\"test-first\"}"));
                } else {
                    response.json(200, SETTINGS_CHOOSE);
                }
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[{\"key\":\"plan_defaults.landing\",\"value\":\"main\","
                                    + "\"origin\":\"machine\",\"revision\":1}]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("\n", true, "config", "plan-defaults", "--landing", "main");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("--landing was not used"), text),
                            () -> assertFalse(text.contains("(--landing main)"), text));
    }

    @Test
    @DisplayName("a --yes run prints what changed with the argument that set it")
    void yesRunPrintsWhatChanged() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText();
                if (body.contains("reconfigure:plan-defaults")) {
                    response.json(200, frame("defaults.review",
                                        "{\"landing\":\"main\",\"method\":\"test-first\",\"asking\":\"key-points\"}"));
                } else {
                    response.json(200, SETTINGS_CHOOSE);
                }
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[{\"key\":\"plan_defaults.landing\",\"value\":\"main\","
                                    + "\"origin\":\"machine\",\"revision\":1}]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("", true, "config", "plan-defaults", "--landing", "main", "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("main"), text),
                            () -> assertTrue(text.contains("--landing main"), text));
    }

    @Test
    @DisplayName("a value another client changed is not attributed to this run's argument")
    void changedByAnotherClientIsNotAttributedToTheArgument() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText();
                if (body.contains("reconfigure:plan-defaults")) {
                    response.json(200, frame("defaults.review",
                                        "{\"landing\":\"main\",\"method\":\"test-first\",\"asking\":\"key-points\"}"));
                } else {
                    response.json(200, SETTINGS_CHOOSE);
                }
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[{\"key\":\"plan_defaults.landing\",\"value\":\"files\","
                                    + "\"origin\":\"machine\",\"revision\":2}]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("", true, "config", "plan-defaults", "--landing", "main", "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("files"), text),
                            () -> assertFalse(text.contains("(--landing main)"), text));
    }

    @Test
    @DisplayName("a --no-input stop names the state and the option that answers it")
    void noInputStopNamesStateAndAnsweringOption() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                response.json(200, request.bodyText().contains("reconfigure:harnesses")
                                    ? HARNESS_CONSENT : SETTINGS_CHOOSE);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("", true, "config", "harnesses", "--add", "codex", "--no-input");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(3, code, text + err),
                            () -> assertTrue(text.contains("Look for harnesses on this machine?"), text),
                            () -> assertTrue(text.contains("--consent scan_harnesses"), text));
    }

    @Test
    @DisplayName("CR2-024: a value outside the known set is refused, names the option and never prints a check mark")
    void valueOutsideTheKnownSetIsRefused() throws Exception {
        var server = fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                response.json(200, request.bodyText().contains("reconfigure:language")
                                    ? frame("language.choose", "{\"interface\":\"en\",\"model\":\"same\"}")
                                    : SETTINGS_CHOOSE);
            } else {
                response.send(404, null, "");
            }
        });

        var code = execute("", true, "config", "language", "--interface", "xx");

        var text = out.toString();
        assertAll(
                            () -> assertNotEquals(0, code, text + err),
                            () -> assertTrue((text + err).contains("--interface does not take xx"), text + err),
                            () -> assertTrue((text + err).contains("it takes en, de"), text + err),
                            () -> assertFalse(text.contains("language.interface"), text),
                            () -> assertTrue(server.requests().stream()
                                                                    .noneMatch(request -> request.bodyText().contains("\"link\":\"set\"")),
                                                server.requests().toString()));
    }

    @Test
    @DisplayName("config documents without --mode and without a terminal writes nothing and says so")
    void documentsWithoutModeAndTerminalDoesNotWrite() throws Exception {
        var writes = new AtomicInteger();
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("PUT".equals(request.method())) {
                writes.incrementAndGet();
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else {
                response.send(404, null, "");
            }
        });
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()), () -> {
                                throw new IOException("no terminal available");
                            }, null);

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "config", "documents");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertEquals(0, writes.get(), "a run without --mode and without a terminal "
                                                + "must not write the current mode back"),
                            () -> assertTrue(text.contains("Nothing was changed."), text),
                            () -> assertFalse(text.contains("Documents mode updated"), text));
    }

    private static String field(String stateId) {
        return stateId.substring(0, stateId.indexOf('.'));
    }

    private static String frame(String stateId, String facts) {
        return "{\"state\":{\"state_id\":\"" + stateId + "\",\"kind\":\"operator_wait\",\"level\":\"machine\"},"
                            + "\"facts\":" + facts + ","
                            + "\"links\":[{\"id\":\"set\",\"rel\":\"submit\",\"method\":\"POST\","
                            + "\"href\":\"/api/v1/onboarding/step\",\"preselected\":true}]}";
    }

    private static final String ONBOARD_COMPLETED = """
                        {"state":{"state_id":"onboard.completed","kind":"completed","level":"machine"},
                         "links":[{"id":"settings","rel":"next","method":"POST","href":"/api/v1/onboarding/step"}]}
                        """;

    private static final String SETTINGS_CHOOSE = settingsChoose();

    private static String settingsChoose() {
        var links = new StringBuilder();
        for (var aspect : OnboardingAspect.values()) {
            links.append("{\"id\":\"reconfigure:")
                                .append(expectedFor(aspect)[0])
                                .append("\",\"rel\":\"alt\",\"method\":\"POST\",\"href\":\"/api/v1/onboarding/step\"},");
        }
        links.append("{\"id\":\"done\",\"rel\":\"next\",\"method\":\"POST\","
                            + "\"href\":\"/api/v1/onboarding/step\",\"preselected\":true}");
        return "{\"state\":{\"state_id\":\"settings.choose\",\"kind\":\"operator_wait\",\"level\":\"machine\"},"
                            + "\"links\":[" + links + "]}";
    }

    private static final String HARNESS_CONSENT = """
                        {"state":{"state_id":"harness.consent","kind":"operator_wait","level":"machine"},
                         "facts":{"summary":"Look for harnesses?","kind":"scan_harnesses"},
                         "links":[{"id":"no","rel":"alt","method":"POST","href":"/api/v1/onboarding/step"},
                                  {"id":"yes","rel":"next","method":"POST","href":"/api/v1/onboarding/step",
                                   "preselected":true}]}
                        """;

    private static final String SETTINGS = """
                        {"revision":4,
                         "aspects":[{"aspect":"language","step":1,"summary":"English, models English"}],
                         "language_interface":"en","language_model":"en","documents_mode":"ask",
                         "cleanup_durations":{"plans_after_days":30,"epics_after_days":30,"logs_after_days":30,
                                              "reports_after_days":30,"unenrolled_after_days":30,"remind_after_days":3},
                         "plan_defaults":{"landing":"landing.pull-request","method":"method.test-first",
                                          "asking":"ask.key-points"},
                         "consents":[],"credentials":[]}
                        """;
}
