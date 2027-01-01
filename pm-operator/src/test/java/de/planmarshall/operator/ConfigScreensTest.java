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
import java.util.List;
import java.util.Map;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@EnableGeneratorController
@DisplayName("config screens and texts (D6)")
class ConfigScreensTest {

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

    private int run(String typed, String language, ByteArrayOutputStream terminalOut, String... args) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var env = new ClientEnvironment(language, false, List.of(), Map.of());
        var context = new OperatorContext(fixture.environment(), tempDir, true, env,
                            () -> new DumbTerminal(input, terminalOut == null ? new ByteArrayOutputStream() : terminalOut),
                            null);
        return PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    @Test
    @DisplayName("config harnesses --default does not confirm without --yes and --yes answers the confirmation")
    void harnessDefaultNeedsYes() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText();
                if (body.contains("reconfigure:harnesses")) {
                    response.json(200, HARNESS_CONFIRM);
                } else {
                    response.json(200, SETTINGS_CHOOSE);
                }
            } else {
                response.send(404, null, "");
            }
        });

        int withoutYes = run("", "en", null, "config", "harnesses", "--default", "codex", "--consent",
                            "scan_harnesses", "--no-icons", "--no-input");
        var textWithout = out.toString() + err.toString();
        err.getBuffer().setLength(0);
        out.getBuffer().setLength(0);

        int withYes = run("", "en", null, "config", "harnesses", "--default", "codex", "--consent",
                            "scan_harnesses", "--no-icons", "--yes", "--no-input");

        assertAll(
                            () -> assertEquals(3, withoutYes, textWithout),
                            () -> assertTrue(textWithout.contains("Enrol the harnesses"), textWithout),
                            () -> assertTrue(textWithout.contains("--yes"), textWithout),
                            () -> assertEquals(0, withYes, out.toString() + err.toString()),
                            () -> assertFalse(err.toString().contains("Unknown option"), err.toString()));
    }

    @Test
    @DisplayName("config documents asks before applying: back applies nothing, Enter applies the catalogue text")
    void documentsConfirmationAndCatalogueText() throws Exception {
        var writes = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("PUT".equals(request.method())) {
                writes.add(request.bodyText());
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":2}");
            } else {
                response.send(404, null, "");
            }
        });
        var terminalOut = new ByteArrayOutputStream();

        int back = run("b\n", "en", terminalOut, "config", "documents", "--mode", "copy");
        var promptText = out.toString() + terminalOut.toString(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertEquals(0, back, promptText + err.toString()),
                            () -> assertTrue(writes.isEmpty(), writes.toString()),
                            () -> assertTrue(promptText.contains("Copy from now on?"), promptText));
        out.getBuffer().setLength(0);
        terminalOut.reset();

        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            new ClientEnvironment("en", false, List.of(), Map.of()),
                            () -> new DumbTerminal(new ByteArrayInputStream("\n".getBytes(StandardCharsets.UTF_8)),
                                                terminalOut),
                            null);
        int code = PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true),
                            "config", "documents", "--mode", "copy");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(1, writes.size(), writes.toString()),
                            () -> assertTrue(out.toString().contains(
                                                                    "Documents are copied into a plan; the start no longer asks."),
                                                out.toString()),
                            () -> assertFalse(out.toString().contains("Documents mode updated: copy"), out.toString()));
    }

    @Test
    @DisplayName("config documents keeps the current mode on Enter, offers the numbers, and re-asks on ? and typos")
    void documentsPromptOffersOthersAndReAsks() throws Exception {
        var writes = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("PUT".equals(request.method())) {
                writes.add(request.bodyText());
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":2}");
            } else {
                response.send(404, null, "");
            }
        });
        var terminalOut = new ByteArrayOutputStream();

        int code = run("?\n9\n2\n\n", "en", terminalOut, "config", "documents");

        var promptText = out.toString() + terminalOut.toString(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertEquals(0, code, promptText + err.toString()),
                            () -> assertTrue(promptText.contains("1-3"), promptText),
                            () -> assertTrue(promptText.contains("is not offered here"), promptText),
                            () -> assertTrue(writes.stream().anyMatch(body -> body.contains("\"value\":\"move\"")),
                                                writes.toString()));
    }

    @Test
    @DisplayName("the settings list re-asks on ? and typos and returns to the list after an item")
    void settingsListReAsksAndReturns() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });
        var terminalOut = new ByteArrayOutputStream();

        int code = run("?\n99\n8\nq\nq\n", "en", terminalOut, "config");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(3, code, text + err.toString()),
                            () -> assertTrue(text.contains("is not offered here"), text),
                            () -> assertTrue(text.contains("A number opens"), text),
                            () -> assertTrue(text.contains("The consents you said not to ask again"), text),
                            () -> assertTrue(text.split("How this machine is set up", -1).length >= 2, text));
    }

    @Test
    @DisplayName("the German config screen localizes the aspect summaries")
    void germanConfigLocalizesSummaries() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        run("q\n", "de", null, "config");

        var text = out.toString();
        assertAll(
                            () -> assertTrue(text.contains("Modelle"), text),
                            () -> assertTrue(text.contains("Rollen"), text),
                            () -> assertTrue(text.contains("Englisch"), text),
                            () -> assertFalse(text.contains("models on"), text),
                            () -> assertFalse(text.contains("31 roles"), text),
                            () -> assertFalse(text.contains("models English"), text));
    }

    @Test
    @DisplayName("the German settings prompt offers the German leave key v")
    void germanSettingsPromptUsesGermanLeaveKey() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });
        var terminalOut = new ByteArrayOutputStream();

        run("v\n", "de", terminalOut, "config");

        var promptText = terminalOut.toString(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertTrue(promptText.contains("v) "), promptText),
                            () -> assertFalse(promptText.contains("q) verlasse"), promptText));
    }

    @Test
    @DisplayName("the settings screen carries the Settings prefix, no revision line and indented group titles")
    void settingsScreenPrefixAndGroups() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        run("q\n", "en", null, "config");

        var lines = out.toString().lines().toList();
        assertAll(
                            () -> assertEquals("\u001B[1mSettings \u00b7 How this machine is set up\u001B[0m", lines.getFirst(),
                                                out.toString()),
                            () -> assertFalse(out.toString().contains("Settings revision"), out.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.startsWith("  \u001B[1mAspects")),
                                                out.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.startsWith("  \u001B[1mTokens")),
                                                out.toString()));
    }

    @Test
    @DisplayName("German aspect summaries localize models, roles, readiness and languages")
    void germanSummariesLocalizeAllShapes() {
        assertAll(
                            () -> assertEquals("Englisch, Modelle Englisch", ConfigCommand.localizedSummary(
                                                "de", OnboardingAspect.LANGUAGE, "English, models English")),
                            () -> assertEquals("4 Modelle auf 2 Harnesses", ConfigCommand.localizedSummary(
                                                "de", OnboardingAspect.MODELS, "4 models on 2 harnesses")),
                            () -> assertEquals("Claude Code 2.4.1 (Vorgabe)", ConfigCommand.localizedSummary(
                                                "de", OnboardingAspect.HARNESSES, "Claude Code 2.4.1 (default)")),
                            () -> assertEquals("GitHub (gh) nicht bereit", ConfigCommand.localizedSummary(
                                                "de", OnboardingAspect.PROVIDERS, "GitHub (gh) not ready")),
                            () -> assertEquals("31 Rollen", ConfigCommand.localizedSummary(
                                                "de", OnboardingAspect.ROLES, "31 roles")),
                            () -> assertEquals("English, models English", ConfigCommand.localizedSummary(
                                                "en", OnboardingAspect.LANGUAGE, "English, models English")),
                            () -> assertEquals("Custom, Modelle Foo", ConfigCommand.localizedSummary(
                                                "de", OnboardingAspect.MODELS, "Custom, models Foo")));
    }

    @Test
    @DisplayName("the documents confirmation re-asks on ? and typos and takes the German back key")
    void documentsConfirmReAsksAndGermanBackKeeps() throws Exception {
        var writes = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("PUT".equals(request.method())) {
                writes.add(request.bodyText());
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":2}");
            } else {
                response.send(404, null, "");
            }
        });
        var terminalOut = new ByteArrayOutputStream();

        int code = run("?\nzz\nz\n", "de", terminalOut, "config", "documents", "--mode", "copy");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("z beh\u00e4lt den aktuellen Modus"), text),
                            () -> assertTrue(text.contains("wird hier nicht angeboten"), text),
                            () -> assertTrue(writes.isEmpty(), writes.toString()));
    }

    @Test
    @DisplayName("the project identity pilot text reads as a statement, never as a sentence answered no")
    void pilotTextIsAStatement() {
        var en = MessageCatalogue.format("en", "project.identity.pilot", Map.of());
        var de = MessageCatalogue.format("de", "project.identity.pilot", Map.of());
        assertAll(
                            () -> assertTrue(en.contains("Run plans in this project"), en),
                            () -> assertFalse(en.endsWith("pilot projects"), en),
                            () -> assertTrue(de.contains("in diesem Projekt"), de));
    }

    private static final String ONBOARD_COMPLETED = """
                        {"state":{"state_id":"onboard.completed","kind":"completed","level":"machine"},
                         "links":[{"id":"settings","rel":"next","method":"POST","href":"/api/v1/onboarding/step"}]}
                        """;

    private static final String SETTINGS_CHOOSE = """
                        {"state":{"state_id":"settings.choose","kind":"operator_wait","level":"machine"},
                         "links":[{"id":"reconfigure:harnesses","rel":"alt","method":"POST","href":"/api/v1/onboarding/step"},
                                  {"id":"done","rel":"next","method":"POST","href":"/api/v1/onboarding/step",
                                   "preselected":true}]}
                        """;

    private static final String HARNESS_CONFIRM = """
                        {"state":{"state_id":"harness.confirm","kind":"operator_wait","level":"machine"},
                         "facts":{"default":"codex"},
                         "links":[{"id":"yes","rel":"submit","method":"POST","href":"/api/v1/onboarding/step",
                                   "preselected":true},
                                  {"id":"no","rel":"alt","method":"POST","href":"/api/v1/onboarding/step"}]}
                        """;

    private static final String SETTINGS = """
                        {"revision":4,
                         "aspects":[{"aspect":"language","step":1,"summary":"English, models English"},
                                    {"aspect":"harness","step":2,"summary":"Claude Code 2.4.1 (default)"},
                                    {"aspect":"catalogue","step":3,"summary":"4 models on 2 harnesses"},
                                    {"aspect":"roles","step":4,"summary":"31 roles"},
                                    {"aspect":"providers","step":6,"summary":"GitHub (gh) ready"},
                                    {"aspect":"defaults","step":7,"summary":"pull-request, test-first"}],
                         "language_interface":"en","language_model":"en","documents_mode":"ask",
                         "cleanup_durations":{"plans_after_days":30,"epics_after_days":30,"logs_after_days":30,
                                              "reports_after_days":30,"unenrolled_after_days":30,"remind_after_days":3},
                         "plan_defaults":{"landing":"landing.pull-request","method":"method.test-first",
                                          "asking":"ask.key-points"},
                         "consents":[{"kind":"scan_harnesses","status":"remembered","remember":true,
                                      "channel":"terminal"}],
                         "credentials":[{"key":"github","provider":"GitHub","kind":"fine-grained",
                                         "expires_in_days":9,"expired":false}]}
                        """;
}
