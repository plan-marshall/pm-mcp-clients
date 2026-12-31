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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * {@code --no-input} in {@code config} never asks: a choice the line does not answer ends the run with
 * exit code 3 and one line that names the option, a confirmation among them, which only {@code --yes}
 * answers ({@code doc/design/terminal-client/01-commands.adoc}, common options;
 * {@code 03-dialogues.adoc#no-input}). The terminal of every case holds answers typed ahead, so a
 * question that is asked all the same is answered and the run goes on.
 */
@DisplayName("config --no-input asks nothing and stops at the choice the line does not answer")
@EnableGeneratorController
class ConfigNoInputTest {

    private static final String MACHINE_SETTINGS = "/api/v1/machine/settings";
    private static final String ONBOARDING_STATE = "/api/v1/onboarding/state";
    private static final String ONBOARDING_STEP = "/api/v1/onboarding/step";
    private static final String CONSENT = "/api/v1/machine/consents/con-scan";
    private static final String SETTINGS = """
                        {"revision":%d,
                         "aspects":[{"aspect":"language","step":1,"summary":"Deutsch, models English"}],
                         "language_interface":"en","language_model":"en","documents_mode":"ask",
                         "cleanup_durations":{"plans_after_days":30,"epics_after_days":30,"logs_after_days":30,"reports_after_days":30,"unenrolled_after_days":30,"remind_after_days":3},
                         "plan_defaults":{"landing":"landing.pull-request","method":"method.test-first","asking":"ask.key-points"},
                         "consents":[{"consent_id":"con-scan","kind":"scan_harnesses","status":"remembered","remember":true,"channel":"terminal"}],
                         "credentials":[]}
                        """;
    private static final String APPLIED = "{\"applied\":true,\"conflict\":false,\"revision\":%d}";
    private static final String CONFLICT = "{\"applied\":false,\"conflict\":true,\"revision\":%d,\"current_value\":\"copy\"}";

    /** The revision the settings are read at; a change made meanwhile is the next one, a write the one after. */
    private final int revision = Generators.integers(1, 9_000).next();
    private final String settings = SETTINGS.formatted(revision);
    private final String conflict = CONFLICT.formatted(revision + 1);
    private final String applied = APPLIED.formatted(revision + 2);

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    /** What the terminal shows: the questions, which the verb's own output does not hold. */
    private final ByteArrayOutputStream asked = new ByteArrayOutputStream();
    /** The bodies of the writes the runtime received. */
    private final List<String> writes = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    /** Serves the machine settings and answers each write with the next of the given bodies, the last one repeated. */
    private void machineSettings(String... answers) throws IOException {
        fixture.start((request, response) -> {
            if (CONSENT.equals(request.target()) && "DELETE".equals(request.method())) {
                // A consent is withdrawn by its id, in a route of its own.
                writes.add(request.target());
                response.json(200, answers[answers.length - 1]);
            } else if (!MACHINE_SETTINGS.equals(request.target())) {
                response.send(404, null, "");
            } else if ("GET".equals(request.method())) {
                response.json(200, settings);
            } else {
                var answer = answers[Math.min(writes.size(), answers.length - 1)];
                writes.add(request.bodyText());
                response.json(conflict.equals(answer) ? 409 : 200, answer);
            }
        });
    }

    /** Runs the verb at an interactive terminal on which the given keys were typed ahead. */
    private int run(String typed, String... args) {
        return PmOperator.execute(context(typed), new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    private OperatorContext context(String typed) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        return new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()), () -> new DumbTerminal(input, asked), null);
    }

    private String text() {
        return TestText.plain(out.toString());
    }

    private String questions() {
        return TestText.plain(asked.toString(StandardCharsets.UTF_8));
    }

    private boolean says(String line) {
        return text().lines().anyMatch(line::equals);
    }

    @Test
    @DisplayName("--no-input before the aspect holds for the aspect: config --no-input documents stops at --mode")
    void flagBeforeTheAspectHoldsForTheAspect() throws Exception {
        machineSettings(applied);

        var code = run("2\n\n", "config", "--no-input", "documents");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("Needs a choice: --mode copy|move|ask"), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(List.of(), writes));
    }

    @ParameterizedTest(name = "config {0} --plan <id> --no-input")
    @CsvSource(delimiter = '|', textBlock = """
                        roles         | role.implement
                        providers     | provider.github
                        plan-defaults | landing
                        """)
    @DisplayName("the settings of a plan stop at their choice: nothing is asked and nothing is written")
    void planSettingsStopAtTheirChoice(String aspect, String setting) throws Exception {
        var plan = Generators.letterStrings(6, 12).next().toLowerCase(Locale.ROOT);
        var first = Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var second = Generators.letterStrings(9, 12).next().toLowerCase(Locale.ROOT);
        fixture.start((request, response) -> {
            if (!request.target().endsWith("/settings")) {
                response.send(404, null, "");
            } else if ("GET".equals(request.method())) {
                response.json(200, """
                                    {"plan_id":"%s","revision":%d,"values":[
                                      {"aspect":"%s","value":"%s","origin":"project","choices":["%s","%s"]}]}
                                    """.formatted(plan, revision, setting, first, first, second));
            } else {
                writes.add(request.bodyText());
                response.json(200, APPLIED.formatted(revision + 1));
            }
        });

        var code = run("1\n2\n", "config", aspect, "--plan", plan, "--no-input");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("The settings of " + plan + " need a choice; --no-input stops here."), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(List.of(), writes));
    }

    @Test
    @DisplayName("a withdrawal without --yes stops at its confirmation and names --yes")
    void withdrawalWithoutYesStopsAtItsConfirmation() throws Exception {
        machineSettings(applied);

        var code = run("\n", "config", "consents", "--withdraw", "scan_harnesses", "--no-input");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("Withdraw \"look for harnesses\"?"), text()),
                            () -> assertTrue(says("Needs a choice: --yes"), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(List.of(), writes));
    }

    @Test
    @DisplayName("a withdrawal with --yes is carried out without a question")
    void withdrawalWithYesIsCarriedOut() throws Exception {
        machineSettings(applied);

        var code = run("", "config", "consents", "--withdraw", "scan_harnesses", "--no-input", "--yes");

        assertAll(
                            () -> assertEquals(0, code, text() + err),
                            () -> assertTrue(says("1 consent withdrawn; it is asked again the next time."), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(1, writes.size(), writes.toString()));
    }

    @Test
    @DisplayName("the list of the consents owes no choice: it is printed, nothing is asked, exit 0")
    void listOfConsentsOwesNoChoice() throws Exception {
        machineSettings(applied);

        var code = run("1\n\n", "config", "consents", "--no-input");

        assertAll(
                            () -> assertEquals(0, code, text() + err),
                            () -> assertTrue(text().contains("look for harnesses"), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(List.of(), writes));
    }

    @Test
    @DisplayName("a documents mode without --yes stops at its confirmation and names --yes: --mode answers the mode only")
    void modeWithoutYesStopsAtItsConfirmation() throws Exception {
        machineSettings(applied);

        var code = run("\n", "config", "documents", "--mode", "move", "--no-input");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("Needs a choice: --yes"), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(List.of(), writes));
    }

    @Test
    @DisplayName("a documents mode with --yes is applied again over a change made meanwhile, without a question")
    void modeWithYesIsAppliedAgainOverAConflict() throws Exception {
        machineSettings(conflict, applied);

        var code = run("k\n", "config", "documents", "--mode", "move", "--no-input", "--yes");

        assertAll(
                            () -> assertEquals(0, code, text() + err),
                            () -> assertTrue(text().contains("Changed meanwhile: it is now copy"), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(2, writes.size(), writes.toString()),
                            () -> assertEquals(List.of(revision, revision + 1), writes.stream()
                                                .map(ConfigNoInputTest::revisionOf).toList(), writes.toString()));
    }

    @Test
    @DisplayName("--no-input=false before the aspect is not handed down: the confirmation is asked and Enter applies")
    void noInputSetToFalseBeforeTheAspectIsNotHandedDown() throws Exception {
        machineSettings(applied);

        var code = run("\n", "config", "--no-input=false", "documents", "--mode", "move");

        assertAll(
                            () -> assertEquals(0, code, text() + err),
                            () -> assertTrue(text().lines().noneMatch(line -> line.startsWith("Needs a choice")), text()),
                            () -> assertTrue(questions().contains("Move from now on?"), questions()),
                            () -> assertEquals(1, writes.size(), writes.toString()));
    }

    @ParameterizedTest(name = "config {0} --no-input")
    @CsvSource(delimiter = ';', textBlock = """
                        language      ; language.choose       ; interface,model                                   ; --interface|--model
                        harnesses     ; harness.choose        ; add,remove,default,harnesses                      ; --add|--remove|--default|--yes
                        models        ; catalogue.select      ; allow,models,harnesses,default                    ; --allow
                        roles         ; roles.review          ; set,reset,reset_all,defaults,models,harnesses,roles ; --set|--reset|--reset-all|--defaults
                        credentials   ; store.choose          ; current,stores                                    ; --store
                        providers     ; providers.select      ; verify,use,without,providers                      ; --verify|--use|--without
                        plan-defaults ; defaults.review       ; landing,method,asking,posture                     ; --landing|--method|--asking|--posture|--yes
                        """)
    @DisplayName("an aspect stops at its own state and names the options of its verb that answer it, --yes only where the verb has it")
    void aspectNamesTheOptionsItsVerbTakes(String aspect, String state, String fields, String options) throws Exception {
        var steps = new ArrayList<String>();
        var facts = Stream.of(fields.split(","))
                            .map(field -> "\"%s\":\"%s\"".formatted(field, Generators.letterStrings(3, 8).next()))
                            .collect(Collectors.joining(","));
        fixture.start((request, response) -> {
            if (ONBOARDING_STATE.equals(request.target())) {
                response.json(200, """
                                    {"state":{"state_id":"settings.choose","kind":"operator_wait"},
                                     "links":[{"id":"reconfigure:%s","rel":"alt"},{"id":"done","rel":"next","preselected":true}]}
                                    """.formatted(aspect));
            } else if (ONBOARDING_STEP.equals(request.target())) {
                steps.add(request.bodyText());
                response.json(200, """
                                    {"state":{"state_id":"%s","kind":"operator_wait"},
                                     "facts":{"summary":"%s","aspect":"%s",%s},
                                     "links":[{"id":"back","rel":"abort"},{"id":"set","rel":"submit","preselected":true}]}
                                    """.formatted(state, Generators.letterStrings(4, 12).next(), aspect, facts));
            } else {
                response.send(404, null, "");
            }
        });

        var verb = PmOperator.rootCommandLine(context(""), new PrintWriter(out), new PrintWriter(err))
                            .getSubcommands().get("config").getSubcommands().get(aspect).getCommandSpec();

        var code = run("\n", "config", aspect, "--no-input");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("Stopped at " + state), text()),
                            () -> assertTrue(says("Needs a choice: " + options), text()),
                            () -> assertEquals("", questions()),
                            () -> assertEquals(1, steps.size(), steps.toString()),
                            () -> assertEquals(List.of(), Stream.of(options.split("\\|"))
                                                                    .filter(option -> verb.findOption(option) == null).toList(),
                                                "named, and not an option of config " + aspect));
    }

    /** Serves the machine settings' choice and, after every step, a consent state of the given kind. */
    private void consentStateAfterTheStep(String aspect, String state, String kind) throws IOException {
        fixture.start((request, response) -> {
            if (ONBOARDING_STATE.equals(request.target())) {
                response.json(200, """
                                    {"state":{"state_id":"settings.choose","kind":"operator_wait"},
                                     "links":[{"id":"reconfigure:%s","rel":"alt"},{"id":"done","rel":"next","preselected":true}]}
                                    """.formatted(aspect));
            } else if (ONBOARDING_STEP.equals(request.target())) {
                writes.add(request.bodyText());
                response.json(200, """
                                    {"state":{"state_id":"%s","kind":"operator_wait"},
                                     "facts":{"summary":"%s","kind":"%s"},
                                     "links":[{"id":"yes","rel":"next","preselected":true},{"id":"no","rel":"abort"}]}
                                    """.formatted(state, Generators.letterStrings(4, 12).next(), kind));
            } else {
                response.send(404, null, "");
            }
        });
    }

    private List<String> needs() {
        return text().lines().filter(line -> line.startsWith("Needs a choice: ")).toList();
    }

    @Test
    @DisplayName("a consent state of a verb without --consent names the verb, which asks for it, and no option the verb refuses")
    void consentStateOfAVerbWithoutConsentOptionNamesTheVerb() throws Exception {
        var state = "settings." + Generators.letterStrings(4, 10).next();
        consentStateAfterTheStep("credentials", state, Generators.letterStrings(4, 10).next());
        var verb = PmOperator.rootCommandLine(context(""), new PrintWriter(out), new PrintWriter(err))
                            .getSubcommands().get("config").getSubcommands().get("credentials").getCommandSpec();

        var code = run("\n", "config", "credentials", "--store", Generators.fixedValues("os", "file").next(),
                            "--no-input");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("Stopped at " + state), text()),
                            () -> assertEquals(List.of("Needs a choice: pm-operator config credentials"), needs(), text()),
                            () -> assertEquals(List.of(), needs().stream().flatMap(line -> Stream.of(line.split("[ |]")))
                                                .filter(word -> word.startsWith("--") && verb.findOption(word) == null)
                                                .toList(), "named, and not an option of config credentials"),
                            () -> assertEquals("", questions()));
    }

    @Test
    @DisplayName("credentials migrate stopped at a consent state names itself with its store: it takes no --consent either")
    void consentStateOfCredentialsMigrateNamesTheVerb() throws Exception {
        var state = "settings." + Generators.letterStrings(4, 10).next();
        consentStateAfterTheStep("credentials", state, Generators.letterStrings(4, 10).next());

        var store = Generators.fixedValues("os", "file").next();

        var code = run("\n", "credentials", "migrate", store, "--no-input");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("Stopped at " + state), text()),
                            () -> assertEquals(List.of("Needs a choice: pm-operator credentials migrate " + store), needs(), text()),
                            () -> assertEquals("", questions()));
    }

    @Test
    @DisplayName("a consent state of a verb that takes --consent names --consent with the kind, as before")
    void consentStateOfAVerbWithConsentOptionNamesIt() throws Exception {
        var state = "harness." + Generators.letterStrings(4, 10).next();
        var kind = Generators.letterStrings(4, 10).next();
        consentStateAfterTheStep("harnesses", state, kind);

        var code = run("\n", "config", "harnesses", "--no-input");

        assertAll(
                            () -> assertEquals(3, code, text() + err),
                            () -> assertTrue(says("Stopped at " + state), text()),
                            () -> assertEquals(List.of("Needs a choice: --consent " + kind), needs(), text()),
                            () -> assertEquals("", questions()));
    }

    private static int revisionOf(String body) {
        var matcher = Pattern.compile("\"revision\":(\\d+)").matcher(body);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
    }
}
