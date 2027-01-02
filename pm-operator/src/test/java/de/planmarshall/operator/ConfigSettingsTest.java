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
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.onboarding.ConsentRecord;
import de.planmarshall.api.onboarding.ConsentStatus;
import de.planmarshall.api.onboarding.DocumentsMode;
import de.planmarshall.api.onboarding.MachineSettingsAspectSummary;
import de.planmarshall.api.onboarding.MachineSettingsRecord;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.onboarding.PlanDefaults;
import de.planmarshall.api.system.CleanupDurations;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The machine settings of the terminal (UC-ONB-10): the settings screen, the withdrawal of a
 * remembered consent, and the documents mode with the concurrent-change conflict.
 */
@DisplayName("config settings, consents, and documents")
@EnableGeneratorController
class ConfigSettingsTest {

    private static final String SETTINGS = """
                        {"revision":4,
                         "aspects":[{"aspect":"language","step":1,"summary":"Deutsch, models English"},
                                    {"aspect":"harness","step":2,"summary":"Claude Code"}],
                         "language_interface":"de","language_model":"en","documents_mode":"ask",
                         "cleanup_durations":{"plans_after_days":30,"epics_after_days":30,"logs_after_days":30,"reports_after_days":30,"unenrolled_after_days":30,"remind_after_days":3},
                         "plan_defaults":{"landing":"landing.pull-request","method":"method.test-first","asking":"ask.key-points"},
                         "consents":[{"consent_id":"con-harnesses","kind":"scan_harnesses","status":"remembered","remember":true,"channel":"terminal"}],
                         "credentials":[{"key":"github","provider":"GitHub","kind":"fine-grained","expires_in_days":9,"expired":false}]}
                        """;
    private static final String APPLIED = "{\"applied\":true,\"conflict\":false,\"revision\":%d}";
    private static final String CONFLICT = "{\"applied\":false,\"conflict\":true,\"revision\":%d,\"current_value\":\"%s\"}";

    /** The revision the settings are read at; a change made meanwhile is the next one, a write the one after. */
    private final int revision = Generators.integers(1, 9_000).next();
    private final String settings = SETTINGS.replace("\"revision\":4,", "\"revision\":" + revision + ",");

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws Exception {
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
    @DisplayName("the remembered consents name their kinds in one column (CR2-044)")
    void consentsStandInColumns() throws Exception {
        var two = SETTINGS.replace("\"consents\":[", "\"consents\":[{\"kind\":\"check_updates\","
                            + "\"status\":\"remembered\",\"remember\":true,\"channel\":\"terminal\"},");
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, two);
            } else {
                response.send(404, null, "");
            }
        });

        var code = run(context(""), "config", "consents", "--no-input");

        var lines = out.toString().lines().toList();
        var first = lines.stream().filter(line -> line.endsWith("check_updates")).findFirst().orElse("");
        var second = lines.stream().filter(line -> line.endsWith("scan_harnesses")).findFirst().orElse("");
        assertAll(
                            () -> assertEquals(0, code, out + err.toString()),
                            () -> assertTrue(first.contains("check_updates"), out.toString()),
                            () -> assertEquals(first.indexOf("check_updates"), second.indexOf("scan_harnesses"),
                                                out.toString()));
    }

    @Test
    @DisplayName("CR2-231: ?1 explains the first settings row instead of refusing it")
    void menuExplainsAnItemOnQuestionMarkOne() throws Exception {
        settings(200);

        var code = run(context("?1\nq\n"), "config");

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, text + err),
                            () -> assertTrue(text.contains("Change: config language"), text),
                            () -> assertTrue(text.contains("1)"), text),
                            () -> assertFalse(text.contains("?1 is not offered"), text));
    }

    @Test
    @DisplayName("CR2-374: the rows after the tokens are not drawn under the Tokens heading")
    void rowsAfterTokensAreNotUnderTokensHeading() throws Exception {
        settings(200);

        var code = run(context("q\n"), "config");

        var lines = TestText.plain(out.toString()).lines().toList();
        var consents = lines.indexOf(lines.stream()
                            .filter(line -> line.contains("Remembered consents")).findFirst().orElse(""));
        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, out + err.toString()),
                            () -> assertTrue(consents > 0, out.toString()),
                            () -> assertEquals("", lines.get(consents - 1), "a blank line ends the Tokens group: " + lines));
    }

    @Test
    @DisplayName("a key with a slash is shown quoted and its token is rotated under the key as it is")
    void keyWithASlashIsRotatedFromTheMenu() throws Exception {
        var key = Generators.letterStrings(3, 8).next() + "/" + Generators.letterStrings(3, 8).next();
        var token = Generators.letterStrings(12, 20).next();
        var path = "/api/v1/credentials/" + key.replace("/", "%2F");
        var server = fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, settings.replace("\"key\":\"github\"", "\"key\":\"" + key + "\""));
            } else if (path.equals(request.target())) {
                response.json(200, "PUT".equals(request.method()) ? "{\"derived_tokens_dropped\":0}"
                                    : "{\"status\":\"present\",\"store\":\"keychain\"}");
            } else {
                response.send(404, null, "");
            }
        });

        run(context("?3\n3\n" + token + "\ny\nq\n"), "config");

        var text = TestText.plain(out.toString());
        var written = server.requests().stream().filter(request -> "PUT".equals(request.method())).toList();
        assertAll(
                            () -> assertTrue(text.contains("Change: credentials rotate \"" + key + "\""), text),
                            () -> assertEquals(List.of(path + "?mode=rotate"), written.stream().map(request -> request.target()
                                                                    + "?mode=" + (request.bodyText().contains("\"mode\":\"rotate\"") ? "rotate" : "")).toList(),
                                                text + err),
                            () -> assertTrue(written.stream().allMatch(request -> request.bodyText().contains(token)), text),
                            () -> assertFalse(text.contains(token), "the token is not shown"),
                            () -> assertTrue(text.contains("Token " + key + " stored"), text));
    }

    private OperatorContext context(String typed) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var rendered = new ByteArrayOutputStream();
        return new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(input, rendered), null);
    }

    private int run(OperatorContext context, String... args) {
        return PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    private void settings(int updateStatus) throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, settings);
            } else if ("/api/v1/machine/settings".equals(request.target()) && "PUT".equals(request.method())) {
                if (updateStatus == 409) {
                    response.json(409, CONFLICT.formatted(revision + 1, "copy"));
                } else {
                    response.json(200, APPLIED.formatted(revision + 1));
                }
            } else if ("/api/v1/machine/consents/con-harnesses".equals(request.target())
                                && "DELETE".equals(request.method())) {
                response.json(200, "{\"status\":\"withdrawn\",\"consent_id\":\"con-harnesses\"}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    @Test
    @DisplayName("config language runs its later run on fully-onboarded")
    void configLanguageOnFullyOnboarded() throws Exception {
        var outcome = StartTestSupport.run(StandardScenarios.FULLY_ONBOARDED, "\n",
                            "config", "language", "--interface", "de");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("Languages recorded"),
                                                outcome.rendered()));
    }

    @Test
    @DisplayName("the settings screen lists aspects, a token, the consents, and the documents mode")
    void settingsScreen() throws Exception {
        settings(200);
        var code = run(context("q\n"), "config");
        var text = out.toString();
        assertEquals(3, code);
        assertTrue(text.contains("How this machine is set up"), text);
        assertTrue(text.contains("Language"), text);
        assertTrue(text.contains("github"), text);
        assertTrue(text.contains("expires in 9 days"), text);
        assertFalse(text.contains("scan_harnesses"), text);
        assertTrue(text.contains("Remembered consents"), text);
        assertTrue(text.contains("Documents"), text);
    }

    @Test
    @DisplayName("the settings screen carries weight: header and groups bold, a token that expires soon yellow")
    void settingsScreenCarriesWeight() throws Exception {
        settings(200);
        var environment = new HashMap<>(fixture.environment());
        environment.put("TERM", "xterm-256color");
        environment.put("LANG", "en_US.UTF-8");
        try (var virtual = VirtualScreenTerminal.create(100, 40)) {
            virtual.type("q\n");
            virtual.endOfInput();
            var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                                virtual::terminal, null);
            var writer = new PrintWriter(virtual.terminal().writer(), true);
            assertEquals(3, PmOperator.execute(context, writer, writer, "config"));
            var text = virtual.rawOutput();
            assertAll(
                                () -> assertTrue(text.lines().anyMatch(line -> line.startsWith("\u001b[1m")
                                                    && line.contains("How this machine is set up")
                                                    && line.stripTrailing().endsWith("\u001b[0m")), text),
                                () -> assertTrue(text.contains("\u001b[33m\u26a0\u001b[0m expires in 9 days"), text),
                                () -> assertTrue(text.contains("1-6) open   q) leave   ?   \u203a "), text));
        }
    }

    @Test
    @DisplayName("a step of the settings opens its aspect as a later run of its sub-workflow")
    void opensAspect() throws Exception {
        var steps = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, settings);
            } else if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText() == null ? "" : request.bodyText();
                steps.add(body);
                if (body.contains("reconfigure:language")) {
                    response.json(200, LANGUAGE_RECONFIGURE);
                } else {
                    response.json(200, SETTINGS_CHOOSE);
                }
            } else {
                response.send(404, null, "");
            }
        });
        var code = run(context("1\n\n"), "config");
        // The aspect was carried out, so the list that ends with the input owes nothing.
        assertEquals(0, code, out.toString());
        assertAll(
                            () -> assertTrue(out.toString().contains("Left the settings."), out.toString()),
                            () -> assertFalse(out.toString().contains("Nothing was sent"), out.toString()),
                            () -> assertEquals(3, steps.size(), steps.toString()),
                            () -> assertTrue(steps.get(0).contains("\"link\":\"settings\""), steps.toString()),
                            () -> assertTrue(steps.get(1).contains("\"link\":\"reconfigure:language\""),
                                                steps.toString()),
                            () -> assertTrue(steps.get(2).contains("\"link\":\"set\""), steps.toString()),
                            () -> assertTrue(out.toString().contains("Change the languages again"), out.toString()));
    }

    private static final String ONBOARD_COMPLETED = """
                        {"state":{"state_id":"onboard.completed","kind":"completed","level":"machine"},
                         "links":[{"id":"settings","rel":"next","method":"POST","href":"/api/v1/onboarding/settings"}]}
                        """;
    private static final String SETTINGS_CHOOSE = """
                        {"state":{"state_id":"settings.choose","kind":"operator_wait","level":"machine"},
                         "links":[{"id":"reconfigure:language","rel":"alt","method":"POST","href":"/api/v1/onboarding/settings/reconfigure/language"},
                                  {"id":"done","rel":"next","method":"POST","href":"/api/v1/onboarding/settings/done","preselected":true}]}
                        """;
    private static final String LANGUAGE_RECONFIGURE = """
                        {"state":{"state_id":"language.choose","kind":"operator_wait","level":"machine"},
                         "facts":{"summary":"The languages run again","aspect":"language","interface":"en","model":"same"},
                         "links":[{"id":"set","rel":"submit","method":"POST","href":"/api/v1/onboarding/language/set","preselected":true}]}
                        """;

    @Test
    @DisplayName("the consents are listed and one is withdrawn on confirmation")
    void withdrawsConsent() throws Exception {
        settings(200);
        var code = run(context("\n"), "config", "consents", "--withdraw", "scan_harnesses");
        var text = out.toString();
        assertEquals(0, code);
        assertTrue(text.contains("The consents you said not to ask again"), text);
        assertTrue(text.contains("Withdraw \"look for harnesses\"?"), text);
        assertTrue(TestText.plain(text).contains("\u2713 1 consent withdrawn"), text);
    }

    @Test
    @DisplayName("a kept consent applies nothing")
    void keepsConsent() throws Exception {
        settings(200);
        var code = run(context("k\n"), "config", "consents", "--withdraw", "scan_harnesses");
        assertEquals(0, code);
        assertFalse(out.toString().contains("consent withdrawn"), out.toString());
    }

    @Test
    @DisplayName("an unknown consent kind is named on stderr as not remembered, and nothing of it on stdout")
    void unknownConsent() throws Exception {
        var kind = "unknown_" + Generators.letterStrings(4, 12).next();
        settings(200);
        var code = run(context(""), "config", "consents", "--withdraw", kind);
        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code),
                            () -> assertTrue(TestText.plain(err.toString()).replaceAll("\\s+", " ")
                                                .contains("No consent of the kind " + kind + " is remembered."), err.toString()),
                            () -> assertFalse(out.toString().contains("is remembered"), out.toString()));
    }

    @Test
    @DisplayName("a kind remembered for two projects is two entries: its name alone withdraws neither, the question which one is asked")
    void asksWhichOfAKindRememberedForTwoProjects() throws Exception {
        var first = Generators.letterStrings(4, 12).next();
        var second = first + Generators.letterStrings(1, 4).next();
        var withConsents = SETTINGS.replace("\"consents\":[", "\"consents\":[{\"consent_id\":\"con-first\",\"kind\":\"update_project_skill\","
                            + "\"status\":\"remembered\",\"remember\":true,\"project\":\"" + first + "\"},"
                            + "{\"consent_id\":\"con-second\",\"kind\":\"update_project_skill\",\"status\":\"remembered\",\"remember\":true,"
                            + "\"project\":\"" + second + "\"},");
        var withdrawals = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("DELETE".equals(request.method()) && request.target().startsWith("/api/v1/machine/consents/")) {
                // A consent is withdrawn by the id of its record, in a route of its own.
                withdrawals.add(request.target());
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, withConsents);
            } else {
                response.send(404, null, "");
            }
        });

        var left = run(context("q\n"), "config", "consents", "--withdraw", "update_project_skill", "--yes");
        var chosen = run(context("2\n"), "config", "consents", "--withdraw", "update_project_skill", "--yes");

        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, left, out + err.toString()),
                            () -> assertEquals(0, chosen, out + err.toString()),
                            () -> assertTrue(out.toString().contains("Asked again in the kit's project skills update"),
                                                "the kit consent names its own kit step: " + out),
                            () -> assertEquals(List.of("/api/v1/machine/consents/con-second"), withdrawals));
    }

    @Test
    @DisplayName("of two consents whose names differ in case only, the one named exactly is withdrawn, and a name that fits both is refused")
    void withdrawsTheConsentNamedExactly() throws Exception {
        var lower = "kind_of_" + Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
        var upper = lower.toUpperCase(Locale.ROOT);
        var mixed = lower.substring(0, 1).toUpperCase(Locale.ROOT) + lower.substring(1);
        var withConsents = SETTINGS.replace("\"consents\":[", "\"consents\":[{\"consent_id\":\"con-lower\",\"kind\":\"" + lower
                            + "\",\"status\":\"remembered\",\"remember\":true},{\"consent_id\":\"con-upper\",\"kind\":\"" + upper
                            + "\",\"status\":\"remembered\",\"remember\":true},");
        var withdrawals = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("DELETE".equals(request.method()) && request.target().startsWith("/api/v1/machine/consents/")) {
                // A consent is withdrawn by the id of its record, in a route of its own.
                withdrawals.add(request.target());
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, withConsents);
            } else {
                response.send(404, null, "");
            }
        });

        var exact = run(context(""), "config", "consents", "--withdraw", upper, "--yes");
        var ambiguous = run(context(""), "config", "consents", "--withdraw", mixed, "--yes");

        assertAll(
                            () -> assertEquals(0, exact, err.toString()),
                            () -> assertEquals(PmOperator.EXIT_FAILURE, ambiguous,
                                                "a name that fits two consents withdraws neither"),
                            () -> assertTrue(TestText.plain(err.toString()).replaceAll("\\s+", " ").contains(mixed
                                                                    + " fits more than one remembered consent: " + lower + ", " + upper + "."),
                                                err.toString()),
                            () -> assertFalse(err.toString().contains("is remembered."), err.toString()),
                            () -> assertEquals(List.of("/api/v1/machine/consents/con-upper"), withdrawals));
    }

    @Test
    @DisplayName("a consent of a kind this client does not know is listed by its wire name and can be withdrawn, beside a consent to updates of a project")
    void listsAndWithdrawsAConsentOfAnUnknownKind() throws Exception {
        var wireName = "kind_of_" + Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
        var project = Generators.letterStrings(4, 12).next();
        var withConsents = SETTINGS.replace("\"consents\":[", "\"consents\":[{\"consent_id\":\"con-unknown\",\"kind\":\"" + wireName
                            + "\",\"status\":\"remembered\",\"remember\":true,\"channel\":\"terminal\"},"
                            + "{\"kind\":\"update_project_skill\",\"status\":\"remembered\",\"remember\":true,"
                            + "\"project\":\"" + project + "\"},");
        var withdrawals = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("DELETE".equals(request.method()) && request.target().startsWith("/api/v1/machine/consents/")) {
                // A consent is withdrawn by the id of its record, in a route of its own.
                withdrawals.add(request.target());
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, withConsents);
            } else {
                response.send(404, null, "");
            }
        });

        var code = run(context(""), "config", "consents", "--withdraw", wireName, "--yes");

        var text = out.toString();
        // The titles are a column: the wire name is padded to the longest title, so the kinds stand below each other.
        var longest = "update the skills of " + project + " without asking";
        var padded = wireName + " ".repeat(longest.length() - wireName.length());
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(text.contains("1) " + padded + "    " + wireName), text),
                            () -> assertTrue(text.contains("2) " + longest + "    update_project_skill"), text),
                            () -> assertTrue(text.contains("3) look for harnesses"), text),
                            () -> assertTrue(text.contains("Withdraw \"" + wireName + "\"?"), text),
                            () -> assertFalse(text.contains("Asked again in"),
                                                "no step of the terminal asks a kind it does not know: " + text),
                            () -> assertTrue(text.contains("1 consent withdrawn"), text),
                            () -> assertEquals(List.of("/api/v1/machine/consents/con-unknown"), withdrawals));
    }

    @Test
    @DisplayName("a consent to update a project's skills that names no project is listed by its wire name, never with a placeholder")
    void listsAConsentOfAProjectWithoutItsProjectByItsWireName() throws Exception {
        var withConsent = SETTINGS.replace("\"consents\":[", "\"consents\":[{\"kind\":\"update_project_skill\","
                            + "\"status\":\"remembered\",\"remember\":true},");
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, withConsent);
            } else {
                response.send(404, null, "");
            }
        });

        run(context(""), "config", "consents");

        var text = out.toString();
        assertAll(
                            () -> assertTrue(text.contains("1) update_project_skill"), text),
                            () -> assertFalse(text.contains("{project}"), text));
    }

    @Test
    @DisplayName("documents mode is chosen and recorded")
    void documentsMode() throws Exception {
        settings(200);
        var code = run(context("\n"), "config", "documents", "--mode", "copy");
        var text = out.toString();
        assertEquals(0, code);
        assertTrue(text.contains("How documents are taken into a plan"), text);
        assertTrue(TestText.plain(text).contains("\u2713 Documents are copied into a plan; the start no longer asks."), text);
    }

    @Test
    @DisplayName("a change made meanwhile is applied again on request")
    void documentsConflictReapplied() throws Exception {
        var updates = new AtomicInteger();
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, settings);
            } else if (updates.getAndIncrement() == 0) {
                response.json(409, CONFLICT.formatted(revision + 1, "copy"));
            } else {
                response.json(200, APPLIED.formatted(revision + 2));
            }
        });
        var code = run(context(""), "config", "documents", "--mode", "copy", "--yes");
        var text = out.toString();
        assertEquals(0, code);
        assertTrue(text.contains("Changed meanwhile: it is now Copy"), text);
        assertTrue(text.contains("Documents are copied into a plan; the start no longer asks."), text);
    }

    @Test
    @DisplayName("a change made meanwhile is kept when the operator keeps the current value")
    void documentsConflictKept() throws Exception {
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, settings);
            } else {
                response.json(409, CONFLICT.formatted(revision + 1, "copy"));
            }
        });
        var code = run(context("\nk\n"), "config", "documents", "--mode", "move");
        var text = out.toString();
        assertEquals(0, code);
        assertTrue(text.contains("Changed meanwhile: it is now Copy"), text);
        assertTrue(text.contains("No setting changed"), text);
    }

    @Test
    @DisplayName("an end of input at a documents conflict is no answer and keeps the other client's mode")
    void documentsConflictEndOfInputKeeps() throws Exception {
        var puts = new AtomicInteger();
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, settings);
            } else {
                puts.incrementAndGet();
                response.json(409, CONFLICT.formatted(revision + 1, "copy"));
            }
        });
        var code = run(context("\n"), "config", "documents", "--mode", "move");
        var text = out.toString();
        assertAll(
                            () -> assertEquals(3, code, text),
                            () -> assertEquals(1, puts.get(), "the mode is never sent again without an answer"),
                            () -> assertTrue(text.contains("Changed meanwhile: it is now Copy"), text),
                            () -> assertTrue(text.contains("Left the settings. Nothing was sent."), text));
    }

    @Test
    @DisplayName("Enter on the documents prompt keeps the current mode and records nothing")
    void documentsUnchanged() throws Exception {
        settings(200);
        var code = run(context("\n"), "config", "documents");
        assertEquals(0, code);
        assertTrue(out.toString().contains("Nothing was changed"), out.toString());
    }

    @Test
    @DisplayName("a settings read that fails is reported")
    void settingsFailure() throws Exception {
        fixture.start((request, response) -> response.send(500, null, ""));
        var code = run(context(""), "config");
        assertEquals(PmOperator.EXIT_FAILURE, code);
        assertTrue(err.toString().contains("The runtime refused"), err.toString());
    }

    @Test
    @DisplayName("round-trips the machine settings contract through its own record")
    void contractRoundTrip() throws Exception {
        var summary = Generators.letterStrings(6, 12).next();
        var written = new MachineSettingsRecord(revision,
                            List.of(new MachineSettingsAspectSummary(OnboardingAspect.PLANS, summary,
                                                "landing.pull-request")),
                            "en", "same", DocumentsMode.ASK, CleanupDurations.defaults(), PlanDefaults.shipped(),
                            List.of(new ConsentRecord(ConsentKind.SCAN_HARNESSES, ConsentStatus.REMEMBERED, true,
                                                null, "terminal", null, null, null)),
                            List.of());

        var parsed = MachineSettingsRecord.fromJson(written.toJson());

        assertAll(
                            () -> assertEquals(revision, parsed.revision()),
                            () -> assertFalse(parsed.aspects().isEmpty()),
                            () -> assertEquals(summary, parsed.aspects().getFirst().summary()));
    }

    @ParameterizedTest(name = "HTTP {0}")
    @ValueSource(ints = {404, 409, 500})
    @DisplayName("a withdrawal the runtime refuses is its refusal also with --yes, sent once and not reported as done (CC-068)")
    void refusedWithdrawalIsNotReportedAsDone(int status) throws Exception {
        var withdrawals = new AtomicInteger();
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, settings);
            } else {
                withdrawals.incrementAndGet();
                response.json(status, "{\"error\":\"target_not_found\",\"message\":\"Consent not found\"}");
            }
        });

        var code = run(context(""), "config", "consents", "--withdraw", "scan_harnesses", "--yes");

        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code, out.toString()),
                            () -> assertEquals(1, withdrawals.get()),
                            () -> assertFalse(out.toString().contains("consent withdrawn"), out.toString()));
    }

    @Test
    @DisplayName("a withdrawal where no consent is remembered names the kind and ends as the state it is, exit 1")
    void withdrawalWithoutAnyConsentNamesTheKind() throws Exception {
        var none = SETTINGS.replaceFirst("\"consents\":\\[.*\\],", "\"consents\":[],");
        fixture.start((request, response) -> response.json(200, none));
        var kind = Generators.letterStrings(5, 9).next();

        var code = run(context(""), "config", "consents", "--withdraw", kind, "--yes");

        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code, out.toString()),
                            () -> assertTrue(err.toString().contains("No consent of the kind " + kind + " is remembered."),
                                                err.toString()));
    }

    @Test
    @DisplayName("the kind of a refused withdrawal is printed without its control characters")
    void refusedKindIsSanitized() throws Exception {
        settings(200);
        var kind = Generators.letterStrings(5, 9).next();

        run(context(""), "config", "consents", "--withdraw", "\u001b[2J" + kind);

        assertAll(
                            () -> assertTrue(err.toString().contains("No consent of the kind " + kind + " is remembered."),
                                                err.toString()),
                            () -> assertFalse(err.toString().contains("\u001b[2J"), err.toString()));
    }

    @Test
    @DisplayName("blanks around the kind of a consent are not part of it")
    void kindIsReadWithoutItsBlanks() throws Exception {
        settings(200);

        var code = run(context(""), "config", "consents", "--withdraw", " scan_harnesses ", "--yes");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("1 consent withdrawn"), out.toString()));
    }

    @Test
    @DisplayName("a kind that is not remembered is named in the refusal (CC-068)")
    void consentKindNotRemembered() throws Exception {
        settings(200);

        var code = run(context(""), "config", "consents", "--withdraw", "model_advice");

        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code),
                            () -> assertTrue(err.toString().contains("No consent of the kind model_advice is remembered."),
                                                err.toString()));
    }

    @Test
    @DisplayName("a word no remembered consent is named by is refused as a state, with the word, on stderr alone (CC-068)")
    void consentKindUnknown() throws Exception {
        settings(200);
        var word = Generators.letterStrings(5, 9).next() + "_x";

        var code = run(context(""), "config", "consents", "--withdraw", word);

        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code),
                            () -> assertTrue(err.toString().contains("No consent of the kind " + word + " is remembered."),
                                                err.toString()),
                            () -> assertFalse(out.toString().contains("is remembered"), out.toString()));
    }

    @Test
    @DisplayName("the documents conflict names the current mode in words (CC-069)")
    void documentsConflictNamesTheModeInWords() throws Exception {
        var updates = new AtomicInteger();
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, settings);
            } else if (updates.getAndIncrement() == 0) {
                response.json(409, CONFLICT.formatted(revision + 1, "copy"));
            } else {
                response.json(200, APPLIED.formatted(revision + 2));
            }
        });

        var code = run(context(""), "config", "documents", "--mode", "move", "--yes");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("Changed meanwhile: it is now Copy."), out.toString()));
    }

    @Test
    @DisplayName("a documents conflict whose body cannot be read is the runtime's refusal, not a parser's sentence (CC-069)")
    void documentsConflictWithABrokenBody() throws Exception {
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, settings);
            } else {
                response.send(409, "application/json", "not json");
            }
        });

        var code = run(context(""), "config", "documents", "--mode", "move", "--yes");

        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code),
                            () -> assertTrue(TestText.plain(err.toString()).contains("✗ The runtime refused"), err.toString()),
                            () -> assertFalse(err.toString().contains("documents:"), err.toString()));
    }
}
