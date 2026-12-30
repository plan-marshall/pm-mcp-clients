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
import java.util.HashMap;
import java.util.List;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@EnableGeneratorController
@DisplayName("config consents withdrawal")
class ConsentWithdrawTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final List<String> bodies = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        bodies.clear();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private int run(String typed, String... args) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(input, new ByteArrayOutputStream()), null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private void fixture(int putStatus, String putBody) throws IOException {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/machine/settings".equals(request.target()) && "PUT".equals(request.method())) {
                bodies.add(request.bodyText());
                response.json(putStatus, putBody);
            } else {
                response.send(404, null, "");
            }
        });
    }

    @Test
    @DisplayName("the withdrawal asks what it does, says it is machine-wide and names the consequence and its step")
    void withdrawalSaysMachineWideAndNamesConsequence() throws Exception {
        fixture(200, "{\"applied\":true,\"conflict\":false,\"revision\":2}");

        int code = run("", "config", "consents", "--withdraw", "scan_harnesses", "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("Withdraw \"look for harnesses\""), text),
                            () -> assertTrue(text.toLowerCase().contains("machine-wide"), text),
                            () -> assertTrue(text.contains("every project"), text),
                            () -> assertTrue(text.contains("in the step it belongs to"), text),
                            () -> assertTrue(text.contains("[2/7] Harnesses"), text),
                            () -> assertFalse(text.contains("onboard.harness"), text),
                            () -> assertTrue(bodies.stream().anyMatch(body -> body.contains("\"key\":\"consent:scan_harnesses\"")),
                                                bodies.toString()),
                            () -> assertTrue(bodies.stream().noneMatch(body -> body.contains("\"project\"")),
                                                bodies.toString()));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
                        "scan_speech_model, look for a local speech model",
                        "transcribe_browser, let the browser turn dictation into text",
                        "transcribe_provider, send dictation to a speech provider"})
    @DisplayName("each consent of the speech role is listed and withdrawn by its kind, asked again in the roles step")
    void withdrawsEachSpeechConsent(String kind, String title) throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SPEECH_SETTINGS);
            } else if ("/api/v1/machine/settings".equals(request.target()) && "PUT".equals(request.method())) {
                bodies.add(request.bodyText());
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":2}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = run("", "config", "consents", "--withdraw", kind, "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains(") look for a local speech model               scan_speech_model"), text),
                            () -> assertTrue(text.contains(") let the browser turn dictation into text    transcribe_browser"),
                                                text),
                            () -> assertTrue(text.contains(") send dictation to a speech provider         transcribe_provider"), text),
                            () -> assertTrue(text.contains("Withdraw \"" + title + "\""), text),
                            () -> assertTrue(text.contains("[4/7] Roles"), text),
                            () -> assertTrue(text.contains("1 consent withdrawn"), text),
                            () -> assertEquals(1, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.getFirst().contains("\"key\":\"consent:" + kind + "\""),
                                                bodies.toString()));
    }

    @Test
    @DisplayName("the interactive confirmation asks to withdraw with Enter and keeps with k, not 'apply yours again'")
    void interactiveConfirmationAsksToWithdraw() throws Exception {
        fixture(200, "{\"applied\":true,\"conflict\":false,\"revision\":2}");

        int code = run("\n", "config", "consents", "--withdraw", "scan_harnesses");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("every project"), text),
                            () -> assertTrue(text.contains("in the step it belongs to"), text),
                            () -> assertFalse(text.contains("Apply yours again"), text),
                            () -> assertEquals(1, bodies.size(), bodies.toString()));
    }

    @Test
    @DisplayName("leaving the list after a consent was withdrawn owes nothing: 0, and no line says nothing was sent")
    void leftAfterAWithdrawal() throws Exception {
        fixture(200, "{\"applied\":true,\"conflict\":false,\"revision\":2}");

        int code = run("1\n\nq\n", "config", "consents");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertEquals(1, bodies.size(), bodies.toString()),
                            () -> assertTrue(text.contains("Left the consents."), text),
                            () -> assertFalse(text.contains("Nothing was sent"), text));
    }

    @Test
    @DisplayName("German keeps a consent with b, the key of the design")
    void germanKeepsWithB() throws Exception {
        fixture(200, "{\"applied\":true,\"conflict\":false,\"revision\":2}");
        var german = new HashMap<>(fixture.environment());
        german.put("LANG", "de_DE.UTF-8");
        german.put("LC_ALL", "de_DE.UTF-8");
        var input = new ByteArrayInputStream("1\nb\nv\n".getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(german, tempDir, true, ClientEnvironment.capture(german),
                            () -> new DumbTerminal(input, new ByteArrayOutputStream()), null);

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "config", "consents");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(3, code, text + err),
                            () -> assertEquals(3, text.split("Die Zustimmungen, die du dir gemerkt hast", -1).length, text),
                            () -> assertFalse(text.contains("wird hier nicht angeboten"), text),
                            () -> assertTrue(bodies.isEmpty(), bodies.toString()));
    }

    @Test
    @DisplayName("the consents list re-asks on ? and out-of-range input and returns to the list after an item")
    void consentsListReAsksAndReturns() throws Exception {
        fixture(200, "{\"applied\":true,\"conflict\":false,\"revision\":2}");

        int code = run("?\n99\n1\n?\nzz\nk\nq\n", "config", "consents");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(3, code, text + err),
                            () -> assertTrue(text.contains("The next question confirms it."), text),
                            () -> assertTrue(text.contains("is not offered here"), text),
                            () -> assertTrue(text.contains("Enter withdraws the consent"), text),
                            () -> assertTrue(text.contains("Enter, k"), text),
                            () -> assertTrue(text.split("The consents you said not to ask again", -1).length >= 3, text),
                            () -> assertTrue(text.contains("Withdraw \"look for harnesses\"?"), text),
                            () -> assertTrue(bodies.isEmpty(), bodies.toString()));
    }

    @Test
    @DisplayName("the consents stand on the terminal before the prompt that asks for one, each time it asks")
    void consentsAreShownBeforeThePrompt() throws Exception {
        fixture(200, "{\"applied\":true,\"conflict\":false,\"revision\":2}");
        var input = new ByteArrayInputStream("1\nk\nq\n".getBytes(StandardCharsets.UTF_8));
        var screen = new ByteArrayOutputStream();
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(input, screen), null);

        int code = PmOperator.execute(context, new PrintWriter(screen, false, StandardCharsets.UTF_8),
                            new PrintWriter(err), "config", "consents");

        var beforePrompts = screen.toString(StandardCharsets.UTF_8).split("1\\) withdraw", -1);
        assertAll(
                            () -> assertEquals(3, code, err.toString()),
                            () -> assertEquals(3, beforePrompts.length, String.join("|", beforePrompts)),
                            () -> assertTrue(beforePrompts[0].contains("1) look for harnesses"), beforePrompts[0]),
                            () -> assertTrue(beforePrompts[1].contains("1) look for harnesses"), beforePrompts[1]));
    }

    @Test
    @DisplayName("a consent conflict names the current value, never an empty one")
    void consentConflictNamesCurrentValue() throws Exception {
        fixture(409, "{\"applied\":false,\"conflict\":true,\"revision\":2,\"current_value\":\"kept\"}");

        int code = run("", "config", "consents", "--withdraw", "scan_harnesses", "--yes");

        var text = out.toString();
        assertAll(
                            // --yes applies it again; the second conflict is the runtime's refusal, never a success.
                            () -> assertEquals(1, code, text + err),
                            () -> assertTrue(text.contains("Changed meanwhile: it is now kept."), text),
                            () -> assertFalse(text.contains("it is now ."), text));
    }

    private static final String SPEECH_SETTINGS = """
                        {"revision":1,
                         "aspects":[{"aspect":"roles","step":4,"summary":"31 roles"}],
                         "language_interface":"en","language_model":"en","documents_mode":"ask",
                         "cleanup_durations":{"plans_after_days":30,"epics_after_days":30,"logs_after_days":30,
                                              "reports_after_days":30,"unenrolled_after_days":30,"remind_after_days":3},
                         "plan_defaults":{"landing":"landing.pull-request","method":"method.test-first",
                                          "asking":"ask.key-points"},
                         "consents":[{"kind":"scan_speech_model","status":"remembered","remember":true,
                                      "channel":"terminal"},
                                     {"kind":"transcribe_browser","status":"remembered","remember":true,
                                      "channel":"web"},
                                     {"kind":"transcribe_provider","status":"remembered","remember":true,
                                      "channel":"web","provider":"openai"}],
                         "credentials":[]}
                        """;

    private static final String SETTINGS = """
                        {"revision":1,
                         "aspects":[{"aspect":"language","step":1,"summary":"English, models English"}],
                         "language_interface":"en","language_model":"en","documents_mode":"ask",
                         "cleanup_durations":{"plans_after_days":30,"epics_after_days":30,"logs_after_days":30,
                                              "reports_after_days":30,"unenrolled_after_days":30,"remind_after_days":3},
                         "plan_defaults":{"landing":"landing.pull-request","method":"method.test-first",
                                          "asking":"ask.key-points"},
                         "consents":[{"kind":"scan_harnesses","status":"remembered","remember":true,
                                      "channel":"terminal"}],
                         "credentials":[]}
                        """;
}
