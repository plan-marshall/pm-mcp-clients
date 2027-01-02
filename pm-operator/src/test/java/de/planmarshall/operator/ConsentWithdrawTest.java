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
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("config consents withdrawal")
class ConsentWithdrawTest {

    private static final String SETTINGS_PATH = "/api/v1/machine/settings";
    private static final String CONSENT_PATH = "/api/v1/machine/consents/";
    private static final String WITHDRAWN = "{\"status\":\"withdrawn\"}";
    private static final String CONFIG = "config";
    private static final String CONSENTS = "consents";
    private static final String WITHDRAW = "--withdraw";
    private static final String SCAN_HARNESSES = "scan_harnesses";
    private static final String INSPECT_CHECKOUT = "inspect_checkout";
    private static final String DELETE_HARNESSES = "DELETE " + CONSENT_PATH + "con-harnesses";
    private static final String DELETE_CORE = "DELETE " + CONSENT_PATH + "con-core";
    private static final String CLIENTS = "DELETE " + CONSENT_PATH + "con-clients";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    /** Every request but the read of the settings, as {@code METHOD target}. */
    private final List<String> acts = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        acts.clear();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private int run(String typed, String... args) {
        return run(true, typed, args);
    }

    private int run(boolean interactive, String typed, String... args) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(fixture.environment(), tempDir, interactive,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(input, new ByteArrayOutputStream()), null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    /**
     * Serves the settings and answers every other request as a withdrawal is answered.
     *
     * @param settings    the settings the runtime holds
     * @param status      the status of the answer to an act
     * @param answer      its body
     */
    private void fixture(String settings, int status, String answer) throws IOException {
        fixture.start((request, response) -> {
            if (SETTINGS_PATH.equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, settings);
                return;
            }
            acts.add(request.method() + " " + request.target());
            response.json(status, answer);
        });
    }

    @Test
    @DisplayName("the withdrawal names the consent and its step, sends the id of its entry and claims nothing machine-wide")
    void withdrawalNamesItsEntryOnly() throws Exception {
        fixture(SETTINGS, 200, WITHDRAWN);

        int code = run("", CONFIG, CONSENTS, WITHDRAW, SCAN_HARNESSES, "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("Withdraw \"look for harnesses\""), text),
                            () -> assertTrue(text.contains("[3/8] Harnesses"), text),
                            () -> assertFalse(text.toLowerCase().contains("machine-wide"), text),
                            () -> assertFalse(text.contains("every project"), text),
                            () -> assertFalse(text.contains("onboard.harness"), text),
                            () -> assertEquals(List.of(DELETE_HARNESSES), acts, "one withdrawal, by the id of the entry"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
                        "scan_speech_model, look for a local speech model, con-model",
                        "transcribe_browser, let the browser turn dictation into text, con-browser",
                        "transcribe_provider, send dictation to a speech provider, con-provider"})
    @DisplayName("each consent of the speech role is listed and withdrawn by its own id, asked again in the roles step")
    void withdrawsEachSpeechConsent(String kind, String title, String consentId) throws Exception {
        fixture(SPEECH_SETTINGS, 200, WITHDRAWN);

        int code = run("", CONFIG, CONSENTS, WITHDRAW, kind, "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains(") look for a local speech model               scan_speech_model"), text),
                            () -> assertTrue(text.contains(") let the browser turn dictation into text    transcribe_browser"),
                                                text),
                            () -> assertTrue(text.contains(") send dictation to a speech provider         transcribe_provider"), text),
                            () -> assertTrue(text.contains("Withdraw \"" + title + "\""), text),
                            () -> assertTrue(text.contains("[5/8] Roles"), text),
                            () -> assertTrue(text.contains("1 consent withdrawn"), text),
                            () -> assertEquals(List.of("DELETE " + CONSENT_PATH + consentId), acts));
    }

    @Test
    @DisplayName("the interactive confirmation asks to withdraw with Enter and keeps with k, not 'apply yours again'")
    void interactiveConfirmationAsksToWithdraw() throws Exception {
        fixture(SETTINGS, 200, WITHDRAWN);

        int code = run("\n", CONFIG, CONSENTS, WITHDRAW, SCAN_HARNESSES);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("Asked again in [3/8] Harnesses"), text),
                            () -> assertFalse(text.contains("Apply yours again"), text),
                            () -> assertEquals(List.of(DELETE_HARNESSES), acts));
    }

    @Test
    @DisplayName("leaving the list after a consent was withdrawn owes nothing: 0, and no line says nothing was sent")
    void leftAfterAWithdrawal() throws Exception {
        fixture(SETTINGS, 200, WITHDRAWN);

        int code = run("1\n\nq\n", CONFIG, CONSENTS);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertEquals(List.of(DELETE_HARNESSES), acts),
                            () -> assertTrue(text.contains("Left the consents."), text),
                            () -> assertFalse(text.contains("Nothing was sent"), text));
    }

    @Test
    @DisplayName("German keeps a consent with b, the key of the design")
    void germanKeepsWithB() throws Exception {
        fixture(SETTINGS, 200, WITHDRAWN);
        var german = new HashMap<>(fixture.environment());
        german.put("LANG", "de_DE.UTF-8");
        german.put("LC_ALL", "de_DE.UTF-8");
        var input = new ByteArrayInputStream("1\nb\nv\n".getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(german, tempDir, true, ClientEnvironment.capture(german),
                            () -> new DumbTerminal(input, new ByteArrayOutputStream()), null);

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), CONFIG, CONSENTS);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, text + err),
                            () -> assertEquals(3, text.split("Die Zustimmungen, die du dir gemerkt hast", -1).length, text),
                            () -> assertFalse(text.contains("wird hier nicht angeboten"), text),
                            () -> assertTrue(acts.isEmpty(), acts.toString()));
    }

    @Test
    @DisplayName("the consents list re-asks on ? and out-of-range input and returns to the list after an item")
    void consentsListReAsksAndReturns() throws Exception {
        fixture(SETTINGS, 200, WITHDRAWN);

        int code = run("?\n99\n1\n?\nzz\nk\nq\n", CONFIG, CONSENTS);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, text + err),
                            () -> assertTrue(text.contains("The next question confirms it."), text),
                            () -> assertTrue(text.contains("is not offered here"), text),
                            () -> assertTrue(text.contains("Enter withdraws the consent"), text),
                            () -> assertTrue(text.contains("Enter, k"), text),
                            () -> assertTrue(text.split("The consents you said not to ask again", -1).length >= 3, text),
                            () -> assertTrue(text.contains("Withdraw \"look for harnesses\"?"), text),
                            () -> assertTrue(acts.isEmpty(), acts.toString()));
    }

    @Test
    @DisplayName("the consents stand on the terminal before the prompt that asks for one, each time it asks")
    void consentsAreShownBeforeThePrompt() throws Exception {
        fixture(SETTINGS, 200, WITHDRAWN);
        var input = new ByteArrayInputStream("1\nk\nq\n".getBytes(StandardCharsets.UTF_8));
        var screen = new ByteArrayOutputStream();
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(input, screen), null);

        int code = PmOperator.execute(context, new PrintWriter(screen, false, StandardCharsets.UTF_8),
                            new PrintWriter(err), CONFIG, CONSENTS);

        var beforePrompts = screen.toString(StandardCharsets.UTF_8).split("1\\) withdraw", -1);
        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, err.toString()),
                            () -> assertEquals(3, beforePrompts.length, String.join("|", beforePrompts)),
                            () -> assertTrue(beforePrompts[0].contains("1) look for harnesses"), beforePrompts[0]),
                            () -> assertTrue(beforePrompts[1].contains("1) look for harnesses"), beforePrompts[1]));
    }

    @Test
    @DisplayName("a consent that is gone meanwhile is refused with the runtime's reason, and nothing says it was withdrawn")
    void consentGoneMeanwhileIsRefused() throws Exception {
        fixture(SETTINGS, 404, "{\"error\":\"target_not_found\",\"message\":\"Consent not found\"}");

        int code = run("", CONFIG, CONSENTS, WITHDRAW, SCAN_HARNESSES, "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertNotEquals(0, code, text + err),
                            () -> assertEquals(List.of(DELETE_HARNESSES), acts),
                            () -> assertFalse(text.contains("consent withdrawn"), text));
    }

    @Test
    @DisplayName("the list names the project of a project's consent, and a number withdraws that entry alone")
    void withdrawsTheEntryChosenInTheList() throws Exception {
        fixture(PROJECT_SETTINGS, 200, WITHDRAWN);

        int code = run("3\n\nq\n", CONFIG, CONSENTS);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("pm-mcp-clients \u00b7 "), text),
                            () -> assertTrue(text.contains("pm-mcp-core \u00b7 "), text),
                            () -> assertTrue(text.contains("Asked again in the setup of pm-mcp-core"), text),
                            () -> assertEquals(List.of(DELETE_CORE), acts, "the third entry, and no other of its kind"));
    }

    @Test
    @DisplayName("--withdraw with a kind remembered for several projects asks which, and withdraws the one chosen")
    void withdrawByKindAsksWhich() throws Exception {
        fixture(PROJECT_SETTINGS, 200, WITHDRAWN);

        int code = run("2\n\n", CONFIG, CONSENTS, WITHDRAW, INSPECT_CHECKOUT);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("2 consents of the kind inspect_checkout are remembered. Which one?"),
                                                text),
                            () -> assertTrue(text.contains("1 consent withdrawn"), text),
                            () -> assertEquals(List.of(DELETE_CORE), acts, "the second of the two, by its id"));
    }

    @Test
    @DisplayName("?n explains an entry of the kind at the question which, as it does in the whole list")
    void withdrawByKindExplainsAnEntry() throws Exception {
        fixture(PROJECT_SETTINGS, 200, WITHDRAWN);

        int code = run("?2\n2\n\n", CONFIG, CONSENTS, WITHDRAW, INSPECT_CHECKOUT);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.replaceAll("\\s+", " ").contains("2) look at a project's checkout pm-mcp-core"), text),
                            () -> assertFalse(text.contains("?2 is not offered"), text),
                            () -> assertEquals(List.of(DELETE_CORE), acts));
    }

    @Test
    @DisplayName("--withdraw --yes with a kind remembered for several projects still asks which: --yes confirms an entry, it chooses none")
    void withdrawByKindWithYesStillAsksWhich() throws Exception {
        fixture(PROJECT_SETTINGS, 200, WITHDRAWN);

        int code = run("1\n", CONFIG, CONSENTS, WITHDRAW, INSPECT_CHECKOUT, "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("Which one?"), text),
                            () -> assertEquals(List.of(CLIENTS), acts, "the first of the two, by its id"));
    }

    @Test
    @DisplayName("--withdraw with several projects withdraws none when the question which is left")
    void withdrawByKindLeftWithdrawsNone() throws Exception {
        fixture(PROJECT_SETTINGS, 200, WITHDRAWN);

        int code = run("q\n", CONFIG, CONSENTS, WITHDRAW, INSPECT_CHECKOUT);

        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, out + err.toString()),
                            () -> assertTrue(out.toString().contains("Which one?"), out.toString()),
                            () -> assertTrue(out.toString().contains("Left the consents."), out.toString()),
                            () -> assertTrue(acts.isEmpty(), acts.toString()));
    }

    @Test
    @DisplayName("--withdraw with several projects and no interactive terminal chooses none: the piped number is not read, and the run says what it needs")
    void withdrawByKindWithoutATerminalChoosesNone() throws Exception {
        fixture(PROJECT_SETTINGS, 200, WITHDRAWN);

        int code = run(false, "1\n", CONFIG, CONSENTS, WITHDRAW, INSPECT_CHECKOUT, "--yes");

        var refusal = err.toString();
        assertAll(
                            () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, code, out + refusal),
                            () -> assertTrue(refusal.contains("not attached to an interactive terminal"), refusal),
                            () -> assertFalse(out.toString().contains("consent withdrawn"), out.toString()),
                            () -> assertTrue(acts.isEmpty(), acts.toString()));
    }

    @Test
    @DisplayName("--withdraw of a kind several projects carry stops under --no-input at the choice: nothing is asked, nothing withdrawn")
    void withdrawByKindUnderNoInputStopsAtTheChoice() throws Exception {
        fixture(PROJECT_SETTINGS, 200, WITHDRAWN);

        int code = run("1\n", CONFIG, CONSENTS, WITHDRAW, INSPECT_CHECKOUT, "--no-input", "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, text + err),
                            () -> assertTrue(text.contains("Needs a choice: which of these consents to withdraw"), text),
                            () -> assertTrue(acts.isEmpty(), acts.toString()));
    }

    @Test
    @DisplayName("German names the choice a run under --no-input stopped at in German, without an English word")
    void germanNamesTheChoiceUnderNoInput() throws Exception {
        fixture(PROJECT_SETTINGS, 200, WITHDRAWN);
        var german = new HashMap<>(fixture.environment());
        german.put("LANG", "de_DE.UTF-8");
        german.put("LC_ALL", "de_DE.UTF-8");
        var context = new OperatorContext(german, tempDir, true, ClientEnvironment.capture(german),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()), null);

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), CONFIG, CONSENTS, WITHDRAW,
                            INSPECT_CHECKOUT, "--no-input", "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, text + err),
                            () -> assertTrue(text.contains("Braucht eine Wahl: welche dieser Zustimmungen du zur\u00fccknimmst"), text),
                            () -> assertFalse(text.contains("a choice"), text),
                            () -> assertTrue(acts.isEmpty(), acts.toString()));
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"", ".", ".."})
    @DisplayName("a consent whose id leaves its path segment is one without an id: --withdraw says so and sends nothing")
    void recordWithAnIdThatLeavesItsSegmentIsRefused(String id) throws Exception {
        fixture(NO_ID_SETTINGS.replace("{\"kind\"", "{\"consent_id\":\"" + id + "\",\"kind\""), 200, WITHDRAWN);

        int code = run("", CONFIG, CONSENTS, WITHDRAW, SCAN_HARNESSES, "--yes");

        var refusal = err.toString();
        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code, out + refusal),
                            () -> assertTrue(refusal.contains("cannot be withdrawn from here"), refusal),
                            () -> assertTrue(acts.isEmpty(), acts.toString()));
    }

    @Test
    @DisplayName("a consent whose id leaves its path segment says so in the list too, and the list is asked again")
    void recordWithAnIdThatLeavesItsSegmentInTheList() throws Exception {
        fixture(NO_ID_SETTINGS.replace("{\"kind\"", "{\"consent_id\":\"..\",\"kind\""), 200, WITHDRAWN);

        int code = run("1\nq\n", CONFIG, CONSENTS);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, text + err),
                            () -> assertTrue(text.contains("cannot be withdrawn from here"), text),
                            () -> assertFalse(text.contains("Withdraw \"look for harnesses\"?"), text),
                            () -> assertTrue(acts.isEmpty(), acts.toString()));
    }

    @Test
    @DisplayName("a consent the runtime names no id for cannot be withdrawn from here: --withdraw says so and sends nothing")
    void recordWithoutAnIdIsRefused() throws Exception {
        fixture(NO_ID_SETTINGS, 200, WITHDRAWN);

        int code = run("", CONFIG, CONSENTS, WITHDRAW, SCAN_HARNESSES, "--yes");

        var refusal = err.toString();
        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code, out + refusal),
                            () -> assertTrue(refusal.contains("cannot be withdrawn from here"), refusal),
                            () -> assertTrue(acts.isEmpty(), acts.toString()));
    }

    @Test
    @DisplayName("a consent the runtime names no id for says so in the list too, and the list is asked again")
    void recordWithoutAnIdInTheList() throws Exception {
        fixture(NO_ID_SETTINGS, 200, WITHDRAWN);

        int code = run("1\nq\n", CONFIG, CONSENTS);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, text + err),
                            () -> assertTrue(text.contains("cannot be withdrawn from here"), text),
                            () -> assertFalse(text.contains("Withdraw \"look for harnesses\"?"), text),
                            () -> assertTrue(acts.isEmpty(), acts.toString()));
    }

    private static final String SETTINGS_HEAD = """
                        {"revision":1,
                         "aspects":[{"aspect":"language","step":1,"summary":"English, models English"}],
                         "language_interface":"en","language_model":"en","documents_mode":"ask",
                         "cleanup_durations":{"plans_after_days":30,"epics_after_days":30,"logs_after_days":30,
                                              "reports_after_days":30,"unenrolled_after_days":30,"remind_after_days":3},
                         "plan_defaults":{"landing":"landing.pull-request","method":"method.test-first",
                                          "asking":"ask.key-points"},
                         "credentials":[],
                        """;

    private static final String SPEECH_SETTINGS = SETTINGS_HEAD + """
                         "consents":[{"consent_id":"con-model","kind":"scan_speech_model","status":"remembered",
                                      "remember":true,"channel":"terminal"},
                                     {"consent_id":"con-browser","kind":"transcribe_browser","status":"remembered",
                                      "remember":true,"channel":"web"},
                                     {"consent_id":"con-provider","kind":"transcribe_provider","status":"remembered",
                                      "remember":true,"channel":"web","provider":"openai"}]}
                        """;

    @ParameterizedTest(name = "{0} names its step")
    @EnumSource(ConsentKind.class)
    @DisplayName("every ConsentKind names the step it will be asked again in, the kit kinds with a step of their own")
    void everyConsentKindNamesItsStep(ConsentKind kind) throws Exception {
        var settings = SETTINGS_HEAD + "\"consents\":[{\"consent_id\":\"con-k\",\"kind\":\""
                            + kind.wireValue()
                            + "\",\"status\":\"remembered\",\"remember\":true,\"channel\":\"terminal\"}]}";
        fixture(settings, 200, WITHDRAWN);

        int code = run("", CONFIG, CONSENTS, WITHDRAW, kind.wireValue(), "--yes");

        assertAll(kind.wireValue(),
                            () -> assertEquals(0, code, out + err.toString()),
                            () -> assertTrue(out.toString().contains("Asked again in " + expectedStep(kind)),
                                                out.toString()));
    }

    private static String expectedStep(ConsentKind kind) {
        return switch (kind) {
            case SCAN_HARNESSES, FETCH_ICONS, PROBE_HARNESS_LOGIN, VERIFY_HARNESS_PROFILE -> "[3/8] Harnesses";
            case PROBE_HARNESS_MODELS, MODEL_ADVICE -> "[4/8] Models";
            case CHECK_CREDENTIAL_STORE -> "[6/8] Credentials";
            case SCAN_SPEECH_MODEL, TRANSCRIBE_BROWSER, TRANSCRIBE_PROVIDER -> "[5/8] Roles";
            case SCAN_PROVIDERS, VERIFY_PROVIDERS -> "[7/8] Providers";
            case INSPECT_CHECKOUT, RUN_CHECKOUT_SCRIPTS, MODEL_COST -> "the project setup";
            case AUTO_RUN -> "the automatic run";
            case UPDATE_KIT_SKILL -> "the kit's skills update";
            case UPDATE_KIT_SERVER -> "the kit's MCP server update";
            case UPDATE_PROJECT_SKILL -> "the kit's project skills update";
            case CHECK_KIT_UPDATES -> "the check for kit updates";
            case INSTALL_RELEASE -> "the PM-MCP upgrade";
            case CHECK_UPDATES -> "check for updates";
        };
    }

    private static final String SETTINGS = SETTINGS_HEAD + """
                         "consents":[{"consent_id":"con-harnesses","kind":"scan_harnesses","status":"remembered",
                                      "remember":true,"channel":"terminal"}]}
                        """;

    private static final String NO_ID_SETTINGS = SETTINGS_HEAD + """
                         "consents":[{"kind":"scan_harnesses","status":"remembered","remember":true,
                                      "channel":"terminal"}]}
                        """;

    private static final String PROJECT_SETTINGS = SETTINGS_HEAD + """
                         "consents":[{"consent_id":"con-harnesses","kind":"scan_harnesses","status":"remembered",
                                      "remember":true,"channel":"terminal"},
                                     {"consent_id":"con-clients","kind":"inspect_checkout","status":"remembered",
                                      "remember":true,"channel":"terminal","project":"pm-mcp-clients"},
                                     {"consent_id":"con-core","kind":"inspect_checkout","status":"remembered",
                                      "remember":true,"channel":"terminal","project":"pm-mcp-core"}]}
                        """;

    @Test
    @DisplayName("a control character in the command of a script does not reach the screen")
    void controlCharacterOfAScriptIsNotShown() throws Exception {
        var script = Generators.letterStrings(4, 9).next();
        var digest = "a1".repeat(32);
        fixture(SETTINGS_HEAD + """
                            "consents":[{"consent_id":"con-scripts","kind":"run_checkout_scripts","status":"remembered",
                                         "remember":true,"channel":"terminal","project":"pm-mcp-core","script_count":2,
                                         "scripts":[{"command":"./%1$s\\u001b[2J.sh\\n--all","sha256":"%2$s"},
                                                    {"command":"./second.sh","sha256":"%2$s"}]}]}
                            """.formatted(script, digest), 200, WITHDRAWN);

        run("?1\nq\n", CONFIG, CONSENTS);

        var lines = out.toString().lines().toList();
        var first = lines.stream().filter(line -> line.startsWith("./" + script)).toList();
        assertAll(
                            () -> assertEquals(1, first.size(), out.toString()),
                            () -> assertFalse(out.toString().contains("\u001b[2J"), "the escape sequence is gone"),
                            () -> assertTrue(lines.contains("./second.sh"), out.toString()),
                            () -> assertTrue(lines.contains("  SHA-256 " + digest), out.toString()));
    }
}
