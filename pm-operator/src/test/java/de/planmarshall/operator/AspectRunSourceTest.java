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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import de.planmarshall.api.host.ProfileDocumentReader;
import de.planmarshall.api.host.ProfileDocumentReader.Profile;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.dialogue.AspectRunSource;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.StateDialogue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("AspectRunSource link values")
class AspectRunSourceTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private final List<String> bodies = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private OperatorContext context() {
        return new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()), null, null);
    }

    private AspectRunSource source(OperatorContext context, Map<String, String> facts) throws IOException {
        return new AspectRunSource(context.runtime(true), context.gate(),
                            new AspectRunSource.Scope("reconfigure:language", "en", null),
                            facts, List.of(), new AspectRunSource.Flags(false, false, false, false));
    }

    private static String settingsChoose() {
        return "{\"state\":{\"state_id\":\"settings.choose\",\"kind\":\"operator_wait\"},"
                            + "\"facts\":{\"summary\":\"Machine settings\"},"
                            + "\"links\":[{\"id\":\"reconfigure:language\",\"rel\":\"alt\"},"
                            + "{\"id\":\"done\",\"rel\":\"next\",\"preselected\":true}]}";
    }

    @Test
    @DisplayName("choose(link, values) puts the typed values into the step body")
    void choosePassesValuesIntoTheBody() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/step".equals(request.target())) {
                bodies.add(request.bodyText());
                response.json(200, settingsChoose());
            } else {
                response.send(404, null, "");
            }
        });
        var context = context();

        source(context, Map.of()).choose("set", Map.of("answer", "42"));

        assertAll(
                            () -> assertEquals(1, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.getFirst().contains("\"link\":\"set\""), bodies.getFirst()),
                            () -> assertTrue(bodies.getFirst().contains("\"answer\":\"42\""), bodies.getFirst()));
    }

    @Test
    @DisplayName("send(link, answered, values) puts the verb's facts into the step body")
    void factsReachTheBodyOfTheAnsweredState() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, settingsChoose());
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                bodies.add(request.bodyText());
                if (bodies.size() == 1) {
                    response.json(200, "{\"state\":{\"state_id\":\"form.choose\",\"kind\":\"operator_wait\"},"
                                        + "\"facts\":{\"field\":\"x\"},"
                                        + "\"links\":[{\"id\":\"next\",\"rel\":\"next\",\"preselected\":true}]}");
                } else {
                    response.json(200, settingsChoose());
                }
            } else {
                response.send(404, null, "");
            }
        });
        var context = context();

        var frame = source(context, Map.of("field", "v")).fetch();

        assertAll(
                            () -> assertEquals("settings.choose", frame.stateId(), bodies.toString()),
                            () -> assertTrue(bodies.size() >= 2, bodies.toString()),
                            () -> assertTrue(bodies.get(1).contains("\"link\":\"next\""), bodies.get(1)),
                            () -> assertTrue(bodies.get(1).contains("\"field\":\"v\""), bodies.get(1)));
    }

    @Test
    @DisplayName("the providers are answered with rows carrying their variant, the body the web app sends")
    void providersAreSentAsTheListThatResults() throws Exception {
        // Each id has a prefix of its own, so the three differ whatever is generated.
        var kept = "k" + Generators.letterStrings(4, 8).next();
        var added = "a" + Generators.letterStrings(4, 8).next();
        var dropped = "d" + Generators.letterStrings(4, 8).next();
        var offered = "[{\"provider\":\"" + kept + "\",\"name\":\"Kept\",\"available\":true,"
                            + "\"variant\":\"gh\",\"variants\":[\"native\",\"gh\"]},"
                            + "{\"provider\":\"" + added + "\",\"name\":\"Added\",\"available\":true,"
                            + "\"variants\":[\"native\"]},"
                            + "{\"provider\":\"" + dropped + "\",\"name\":\"Dropped\",\"available\":true}]";
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, settingsChoose());
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                bodies.add(request.bodyText());
                if (bodies.size() == 1) {
                    response.json(200, "{\"state\":{\"state_id\":\"providers.select\",\"kind\":\"operator_wait\"},"
                                        + "\"facts\":{\"use\":\"" + kept + "," + dropped + "\",\"without\":\"\","
                                        + "\"verify\":\"false\",\"providers\":" + offered + "},"
                                        + "\"links\":[{\"id\":\"set\",\"rel\":\"submit\",\"preselected\":true}]}");
                } else {
                    response.json(200, settingsChoose());
                }
            } else {
                response.send(404, null, "");
            }
        });
        var context = context();

        source(context, Map.of("use", added, "without", dropped, "verify", "true")).fetch();

        var body = JsonTree.asObject(JsonTree.parse(bodies.get(1)));
        var rows = JsonTree.asArray(body == null ? null : body.get("providers")).stream()
                            .map(JsonTree::asObject)
                            .toList();
        assertAll(
                            () -> assertTrue(bodies.size() >= 2, bodies.toString()),
                            () -> assertEquals(List.of(
                                                                    Map.of("provider", kept, "variant", "gh"),
                                                                    Map.of("provider", added, "variant", "native")),
                                                rows, bodies.get(1)),
                            () -> assertTrue(bodies.get(1).contains("\"verify\":\"true\""), bodies.get(1)),
                            () -> assertFalse(bodies.get(1).contains("\"use\""), bodies.get(1)),
                            () -> assertFalse(bodies.get(1).contains("\"without\""), bodies.get(1)));
    }

    @Test
    @DisplayName("a later run's step_out returns to the settings with the client's fixed reason")
    void stepOutLeavesTheLaterRunForTheSettings() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, settingsChoose());
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                bodies.add(request.bodyText());
                if (bodies.size() == 1) {
                    response.json(200, "{\"state\":{\"state_id\":\"language.choose\",\"kind\":\"operator_wait\"},"
                                        + "\"facts\":{\"interface\":\"en\",\"model\":\"same\",\"aspect\":\"language\"},"
                                        + "\"links\":[{\"id\":\"step_out\",\"rel\":\"abort\","
                                        + "\"params\":{\"reason\":\"text[1..2000]\"}},"
                                        + "{\"id\":\"set\",\"rel\":\"submit\",\"preselected\":true}]}");
                } else {
                    response.json(200, settingsChoose());
                }
            } else {
                response.send(404, null, "");
            }
        });
        var context = context();
        var source = source(context, Map.of());

        var stopped = source.fetch();
        var after = source.choose("step_out");

        assertAll(
                            () -> assertEquals("language.choose", stopped.stateId(), bodies.toString()),
                            () -> assertEquals("settings.choose", after.stateId(), bodies.toString()),
                            () -> assertTrue(source.returnedToSettings()),
                            () -> assertEquals(2, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.get(1).contains("\"link\":\"step_out\""), bodies.get(1)),
                            () -> assertTrue(bodies.get(1).contains(
                                                "\"reason\":\"Went back to the settings\""), bodies.get(1)));
    }

    @Test
    @DisplayName("another aspect's later run is left by its step_out on the way to the aspect asked for")
    void enterTakesStepOutFromAnotherAspectsLaterRun() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, "{\"state\":{\"state_id\":\"roles.review\",\"kind\":\"operator_wait\"},"
                                    + "\"facts\":{\"aspect\":\"roles\"},"
                                    + "\"links\":[{\"id\":\"step_out\",\"rel\":\"abort\"},"
                                    + "{\"id\":\"set\",\"rel\":\"submit\",\"preselected\":true}]}");
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                bodies.add(request.bodyText());
                if (bodies.size() == 1) {
                    response.json(200, settingsChoose());
                } else {
                    response.json(200, "{\"state\":{\"state_id\":\"language.choose\",\"kind\":\"operator_wait\"},"
                                        + "\"facts\":{\"interface\":\"en\",\"model\":\"same\",\"aspect\":\"language\"},"
                                        + "\"links\":[{\"id\":\"step_out\",\"rel\":\"abort\"},"
                                        + "{\"id\":\"set\",\"rel\":\"submit\",\"preselected\":true}]}");
                }
            } else {
                response.send(404, null, "");
            }
        });
        var context = context();
        var source = source(context, Map.of());

        var frame = source.fetch();

        assertAll(
                            () -> assertEquals("language.choose", frame.stateId(), bodies.toString()),
                            () -> assertEquals(2, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.getFirst().contains("\"link\":\"step_out\""),
                                                bodies.getFirst()),
                            () -> assertTrue(bodies.getFirst().contains("\"reason\":\"Went back to the settings\""),
                                                bodies.getFirst()),
                            () -> assertTrue(bodies.get(1).contains("\"link\":\"reconfigure:language\""),
                                                bodies.get(1)));
    }

    /** Serves a run whose own state leads to a state that offers the way back to it. */
    private void serveAWayBackToTheOwnState(String field, String value) throws IOException {
        var own = """
                            {"state":{"state_id":"store.choose","kind":"operator_wait"},"facts":{"%s":"%s"},
                             "links":[{"id":"set","rel":"submit","preselected":true}]}
                            """.formatted(field, value);
        var elsewhere = """
                            {"state":{"state_id":"store.unavailable","kind":"operator_wait"},"facts":{},
                             "links":[{"id":"recheck","rel":"next","preselected":true},
                                      {"id":"choose_another","rel":"alt"}]}
                            """;
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, settingsChoose());
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                bodies.add(request.bodyText());
                response.json(200, bodies.size() == 2 ? elsewhere : own);
            } else {
                response.send(404, null, "");
            }
        });
    }

    @ParameterizedTest(name = "answered by --yes: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("the run's own state is answered once: chosen again by the operator, it is asked, whether --yes or an option answered it")
    void ownStateIsAnsweredOnce(boolean byYes) throws Exception {
        var field = "field_" + Generators.letterStrings(4, 8).next();
        var value = Generators.letterStrings(4, 8).next();
        serveAWayBackToTheOwnState(field, value);
        var context = context();
        var source = new AspectRunSource(context.runtime(true), context.gate(),
                            new AspectRunSource.Scope("reconfigure:language", "en", null),
                            byYes ? Map.of() : Map.of(field, value), List.of(),
                            new AspectRunSource.Flags(false, false, byYes, false));

        var stopped = source.fetch();
        var again = source.choose("choose_another");

        assertAll(
                            () -> assertEquals("store.unavailable", stopped.stateId(), bodies.toString()),
                            () -> assertEquals("store.choose", again.stateId(), bodies.toString()),
                            () -> assertEquals(3, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.get(1).contains("\"link\":\"set\""), bodies.get(1)),
                            () -> assertTrue(bodies.get(2).contains("\"link\":\"choose_another\""), bodies.get(2)));
    }

    @Test
    @DisplayName("a state --yes does not answer names the verb under --no-input, never the --yes that was given")
    void givenYesIsNotNamedAsTheNeed() throws Exception {
        serveAWayBackToTheOwnState("field", "value");
        var command = "pm-operator config " + Generators.letterStrings(4, 8).next();
        var context = context();
        var source = new AspectRunSource(context.runtime(true), context.gate(),
                            new AspectRunSource.Scope("reconfigure:language", "en", null,
                                                Map.of("yes", "--yes", AspectRunSource.VERB_COMMAND, command)),
                            Map.of(), List.of(), new AspectRunSource.Flags(false, false, true, true));

        var stop = assertThrows(StartPrompt.MissingInputException.class, source::fetch);

        assertEquals(command, stop.need());
    }

    @Test
    @DisplayName("CR2-027: --yes does not record the roles while one of them has no model")
    void yesRecordsNoOpenRole() throws Exception {
        var role = "role-" + Generators.letterStrings(4, 8).next();
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, settingsChoose().replace("reconfigure:language", "reconfigure:roles"));
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                bodies.add(request.bodyText());
                response.json(200, """
                                    {"state":{"state_id":"roles.review","kind":"operator_wait"},
                                     "facts":{"roles":[{"role":"%s","origin":"unmet"}]},
                                     "links":[{"id":"set","rel":"submit","preselected":true}]}
                                    """.formatted(role));
            } else {
                response.send(404, null, "");
            }
        });
        var context = context();
        var source = new AspectRunSource(context.runtime(true), context.gate(),
                            new AspectRunSource.Scope("reconfigure:roles", "en", null, Map.of("yes", "--yes", "set", "--set")),
                            Map.of(), List.of(), new AspectRunSource.Flags(false, false, true, true));

        var stop = assertThrows(StartPrompt.MissingInputException.class, source::fetch);

        assertAll(
                            () -> assertEquals("--set", stop.need()),
                            () -> assertEquals(1, bodies.size(), bodies.toString()));
    }

    @Test
    @DisplayName("a typed value named link cannot overwrite the link id of the body")
    void linkValueCannotOverwriteLinkId() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/step".equals(request.target())) {
                bodies.add(request.bodyText());
                response.json(200, settingsChoose());
            } else {
                response.send(404, null, "");
            }
        });
        var context = context();

        source(context, Map.of()).choose("set", Map.of("link", "hijack", "x", "1"));

        assertAll(
                            () -> assertEquals(1, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.getFirst().contains("\"link\":\"set\""), bodies.getFirst()),
                            () -> assertTrue(bodies.getFirst().contains("\"x\":\"1\""), bodies.getFirst()));
    }

    /** A state of a later run as the mock's own scenario serves it. */
    private static String served(String scenario, String id) throws IOException {
        try (var in = AspectRunSourceTest.class.getResourceAsStream("/scenarios/" + scenario + ".json")) {
            var root = JsonTree.asObject(JsonTree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
            return JsonTree.write(JsonTree.object(JsonTree.asObject(JsonTree.object(root, "states").get(id)), "representation"));
        }
    }

    /** Serves a run that stands in one state until its own link is taken, which ends it. */
    private void serveOwnState(String own) throws IOException {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, settingsChoose());
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                bodies.add(request.bodyText());
                response.json(200, bodies.size() == 1 ? own : settingsChoose());
            } else {
                response.send(404, null, "");
            }
        });
    }

    private AspectRunSource run(Map<String, String> facts, List<String> consents, boolean noAdvice, boolean confirm)
                        throws IOException {
        var context = context();
        return new AspectRunSource(context.runtime(true), context.gate(),
                            new AspectRunSource.Scope("reconfigure:language", "en", null), facts, consents,
                            new AspectRunSource.Flags(false, noAdvice, confirm, false));
    }

    static Stream<Arguments> refusedValues() {
        var unknown = "x" + Generators.letterStrings(4, 9).next();
        return Stream.of(
                            Arguments.of("language.choose", Map.of("interface", unknown)),
                            Arguments.of("language.choose", Map.of("interface", "en,de")),
                            Arguments.of("language.choose", Map.of("interface", ",")),
                            Arguments.of("language.choose", Map.of("model", unknown)),
                            Arguments.of("language.choose", Map.of("model", "en-")),
                            Arguments.of("language.choose", Map.of("model", "de-AT-CH")),
                            Arguments.of("language.choose", Map.of("model", "en-" + unknown)),
                            Arguments.of("harness.choose", Map.of("add", unknown)),
                            Arguments.of("harness.choose", Map.of("add", ",")),
                            Arguments.of("harness.choose", Map.of("remove", unknown)),
                            Arguments.of("harness.choose", Map.of("default", unknown)),
                            Arguments.of("harness.choose", Map.of("default", "claude,opencode")),
                            Arguments.of("harness.choose", Map.of("default", "claude", "remove", "claude")),
                            Arguments.of("harness.choose", Map.of("default", "claude", "remove", "claude,opencode")),
                            Arguments.of("catalogue.select", Map.of("allow", "claude:" + unknown)),
                            Arguments.of("catalogue.select", Map.of("allow", ",")),
                            Arguments.of("roles.review", Map.of("set", "outline=claude:" + unknown)),
                            Arguments.of("roles.review", Map.of("set", unknown + "=claude:opus-5.5")),
                            Arguments.of("roles.review", Map.of("set", ",")),
                            Arguments.of("roles.review", Map.of("reset", unknown)),
                            Arguments.of("roles.review", Map.of("reset", "outline,outline")),
                            Arguments.of("store.choose", Map.of("current", unknown)),
                            Arguments.of("store.choose", Map.of("current", "os,file")),
                            Arguments.of("providers.select", Map.of("use", unknown)),
                            Arguments.of("providers.select", Map.of("without", unknown)),
                            Arguments.of("defaults.review", Map.of("landing", unknown)),
                            Arguments.of("defaults.review", Map.of("landing", "main,files")),
                            Arguments.of("defaults.review", Map.of("method", unknown)),
                            Arguments.of("defaults.review", Map.of("asking", unknown)),
                            Arguments.of("defaults.review", Map.of("posture", "minimal,full")));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("refusedValues")
    @DisplayName("CR2-024: a value the state does not offer is refused, and nothing is sent")
    void refusedValueSendsNothing(String state, Map<String, String> facts) throws Exception {
        serveOwnState(served("fully-onboarded", state + "@later"));
        var source = run(facts, List.of(), false, true);

        var frame = source.fetch();

        var refusal = source.refusal();
        assertAll(
                            () -> assertEquals(state, frame.stateId()),
                            () -> assertTrue(refusal != null && refusal.contains(" does not take "), String.valueOf(refusal)),
                            () -> assertEquals(1, bodies.size(), "only the way to the state was sent: " + bodies));
    }

    @Test
    @DisplayName("where a verb removes every harness, the one it names as the default is what stays")
    void removalKeepsTheDefault() throws Exception {
        serveOwnState(served("fully-onboarded", "harness.choose@later"));
        var source = run(Map.of("default", "claude", "remove", "claude,opencode"), List.of(), false, true);

        source.fetch();

        assertEquals("--remove does not take claude; it takes opencode.", source.refusal());
    }

    @Test
    @DisplayName("the only harness is not removed, and no other one is named in its place")
    void onlyHarnessIsNotRemoved() throws Exception {
        serveOwnState("""
                            {"state":{"state_id":"harness.choose","kind":"operator_wait"},
                             "facts":{"default":"claude","remove":"","harnesses":[{"harness_id":"claude","enrolled":true}]},
                             "links":[{"id":"set","rel":"submit","preselected":true}]}
                            """);
        var source = run(Map.of("default", "claude", "remove", "claude"), List.of(), false, true);

        source.fetch();

        assertEquals("--remove cannot take claude here.", source.refusal());
    }

    @Test
    @DisplayName("a model whose id begins like a shorter one is taken for itself, not for that one's effort")
    void longestModelIsTaken() throws Exception {
        serveOwnState("""
                            {"state":{"state_id":"roles.review","kind":"operator_wait"},
                             "facts":{"set":"","roles":[{"role":"outline","harness_id":"opencode","model_id":"qwen3"}],
                              "models":[{"harness_id":"opencode","model_id":"qwen3"},{"harness_id":"opencode","model_id":"qwen3:32b"}]},
                             "links":[{"id":"set","rel":"submit","preselected":true}]}
                            """);
        var source = run(Map.of("set", "outline=opencode:qwen3:32b"), List.of(), false, true);

        source.fetch();

        assertAll(
                            () -> assertNull(source.refusal()),
                            () -> assertEquals(2, bodies.size(), bodies.toString()));
    }

    static Stream<Arguments> takenValues() {
        return Stream.of(
                            Arguments.of("language.choose", Map.of("model", "de-AT")),
                            Arguments.of("language.choose", Map.of("model", "zh-hans")),
                            Arguments.of("language.choose", Map.of("model", "es-419")),
                            Arguments.of("harness.choose", Map.of("add", "codex", "default", "codex", "remove", "claude")),
                            Arguments.of("catalogue.select", Map.of("allow", "claude:opus-5.5,opencode:qwen-coder-32b")),
                            Arguments.of("roles.review", Map.of("set", "outline=claude:sonnet-5.5:high")),
                            Arguments.of("defaults.review", Map.of("landing", "main", "posture", "unset")));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("takenValues")
    @DisplayName("a value the state offers is sent as it was typed")
    void offeredValueIsSent(String state, Map<String, String> facts) throws Exception {
        serveOwnState(served("fully-onboarded", state + "@later"));
        var source = run(facts, List.of(), false, true);

        source.fetch();

        assertAll(
                            () -> assertNull(source.refusal()),
                            () -> assertEquals(2, bodies.size(), bodies.toString()),
                            () -> facts.forEach((field, value) -> assertTrue(
                                                bodies.get(1).contains("\"" + field + "\":\"" + value + "\""), bodies.get(1))));
    }

    @Test
    @DisplayName("where one value is refused, the others stand as what Enter records")
    void otherValuesStandAsTheProposal() throws Exception {
        serveOwnState(served("fully-onboarded", "defaults.review@later"));
        var source = run(Map.of("landing", "main", "posture", "x" + Generators.letterStrings(4, 9).next()), List.of(),
                            false, false);

        var frame = source.fetch();

        assertAll(
                            () -> assertEquals("landing.main", frame.facts().get("landing")),
                            () -> assertEquals("posture.standard", frame.facts().get("posture")),
                            () -> assertTrue(source.usedField("landing")),
                            () -> assertFalse(source.usedField("posture")));
    }

    @Test
    @DisplayName("after a refused value --yes never answers the state by itself, also when it is reached again")
    void confirmationEndsWithARefusal() throws Exception {
        serveAWayBackToTheOwnState("interface", "en");
        var source = run(Map.of("interface", "x" + Generators.letterStrings(4, 9).next()), List.of(), false, true);

        source.fetch();
        source.choose("speech");
        var again = source.choose("choose_another");

        assertAll(
                            () -> assertEquals("store.choose", again.stateId()),
                            () -> assertEquals(3, bodies.size(), "the state is asked again: " + bodies));
    }

    @Test
    @DisplayName("the consent to list the models is none to ask the steward, which costs tokens")
    void oneConsentIsNotTwo() throws Exception {
        serveOwnState(served("onboarding", "catalogue.consent"));

        var frame = run(Map.of(), List.of("probe_harness_models"), false, false).fetch();

        assertAll(
                            () -> assertEquals("catalogue.consent", frame.stateId()),
                            () -> assertEquals(1, bodies.size(), bodies.toString()));
    }

    @ParameterizedTest(name = "without the advice: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("both consents of the models are answered by what the verb says of each")
    void bothConsentsAreAnswered(boolean noAdvice) throws Exception {
        serveOwnState(served("onboarding", "catalogue.consent"));

        run(Map.of(), noAdvice ? List.of("probe_harness_models") : List.of("probe_harness_models", "model_advice"),
                            noAdvice, false).fetch();

        assertTrue(bodies.get(1).contains(noAdvice ? "\"link\":\"no_advice\"" : "\"link\":\"yes\""), bodies.get(1));
    }

    @Test
    @DisplayName("--yes decides every departure that is displayed")
    void confirmationDecidesTheDepartures() throws Exception {
        serveOwnState(served("fully-onboarded", "roles.review@later-proposed"));

        run(Map.of(), List.of(), false, true).fetch();

        assertAll(
                            () -> assertTrue(bodies.get(1).contains("\"departures\""), bodies.get(1)),
                            () -> assertTrue(bodies.get(1).contains("\"decision\":\"accept\""), bodies.get(1)),
                            () -> assertTrue(bodies.get(1).contains("\"role\":\"outline\""), bodies.get(1)));
    }

    @Test
    @DisplayName("CR2-227: settings that cannot be reached say what to do about it")
    void unreachableSettingsNameTheRemedy() throws Exception {
        fixture.start((request, response) -> response.json(200,
                            "{\"state\":{\"state_id\":\"onboard.completed\",\"kind\":\"completed\"},\"links\":[]}"));
        var source = run(Map.of(), List.of(), false, false);

        var refused = assertThrows(OperatorRefusedException.class, source::fetch);

        assertTrue(refused.message("en").contains("pm-operator runtime upgrade"), refused.message("en"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"reset_all", "defaults"})
    @DisplayName("putting every role back accepts no departure")
    void resetRejectsTheDepartures(String field) throws Exception {
        serveOwnState(served("fully-onboarded", "roles.review@later-proposed"));

        run(Map.of(field, "true"), List.of(), false, true).fetch();

        assertAll(
                            () -> assertTrue(bodies.get(1).contains("\"decision\":\"reject\""), bodies.get(1)),
                            () -> assertFalse(bodies.get(1).contains("\"decision\":\"accept\""), bodies.get(1)));
    }

    @Test
    @DisplayName("a role without a model stays open where the verb puts it back instead of taking its departure")
    void resetOfAnOpenRoleIsAsked() throws Exception {
        serveOwnState("""
                            {"state":{"state_id":"roles.review","kind":"operator_wait"},
                             "facts":{"reset":"","roles":[{"role":"screener","origin":"unmet",
                               "departure":{"harness_id":"claude","model_id":"sonnet-5.5"}}]},
                             "links":[{"id":"set","rel":"submit","preselected":true}]}
                            """);

        var source = run(Map.of("reset", "screener"), List.of(), false, true);
        var frame = source.fetch();

        assertAll(
                            () -> assertEquals("roles.review", frame.stateId()),
                            () -> assertEquals(1, bodies.size(), bodies.toString()),
                            () -> assertEquals(List.of("yes"), source.unusedAnswers()),
                            () -> assertTrue(source.wasSetAside("yes"), "the state asked although --yes was given"));
    }

    /** An overview with a role that is assigned, one that departs, and one that has no model. */
    private void serveAnOverviewWithAnOpenRole() throws IOException {
        serveOwnState("""
                            {"state":{"state_id":"roles.review","kind":"operator_wait"},
                             "facts":{"set":"","reset":"","reset_all":"false","defaults":"false",
                               "models":[{"harness_id":"claude","model_id":"opus-5.5"}],
                               "roles":[{"role":"outline","harness_id":"claude","model_id":"sonnet-5.5","origin":"default"},
                                 {"role":"review","harness_id":"claude","model_id":"sonnet-5.5","origin":"steward",
                                  "departure":{"harness_id":"claude","model_id":"sonnet-5.5"}},
                                 {"role":"screener","origin":"unmet"}]},
                             "links":[{"id":"set","rel":"submit","preselected":true}]}
                            """);
    }

    @ParameterizedTest
    @ValueSource(strings = {"outline", "review"})
    @DisplayName("a role the verb assigns is sent with the answer, also where another role is still open")
    void givenAssignmentIsSentWithTheAnswer(String role) throws Exception {
        serveAnOverviewWithAnOpenRole();
        var source = run(Map.of("set", role + "=claude:opus-5.5:high"), List.of(), false, false);
        var screen = new StringWriter();
        // The open role is chosen with its harness, its model and the harness's own effort; then Enter records.
        var typed = new BufferedReader(new StringReader("e\n\n1\n1\n1\n\n"));
        var out = new PrintWriter(screen, true);

        new StateDialogue(source, out, "en", id -> new ChoicePrompt(typed, out, "en", id)).run();

        var body = JsonTree.asObject(JsonTree.parse(bodies.get(1)));
        assertAll(
                            () -> assertTrue(String.valueOf(body.get("roles")).contains("role=" + role
                                                + ", "), bodies + screen.toString()),
                            () -> assertTrue(bodies.get(1).contains("\"role\":\"screener\""), bodies.get(1)),
                            () -> assertTrue(screen.toString().contains("- " + role + " · Claude Code · opus-5.5 · high   ✎ Changed"), screen.toString()),
                            () -> assertTrue(bodies.get(1).contains("\"effort\":\"high\""), bodies.get(1)),
                            () -> assertTrue(bodies.get(1).contains("\"decision\":\"" + ("review".equals(role) ? "reject"
                                                : "accept") + "\""), bodies.get(1)),
                            () -> assertEquals(List.of(), source.unusedAnswers()));
    }

    @ParameterizedTest
    @CsvSource({"reset, outline, true", "reset, review, false", "reset_all, true, true", "defaults, true, true"})
    @DisplayName("what the answer of the overview cannot carry is set aside and not lost")
    void putBackThatIsNotCarriedIsSetAside(String field, String value, boolean setAside) throws Exception {
        serveAnOverviewWithAnOpenRole();
        var source = run(Map.of(field, value), List.of(), false, false);

        source.fetch();

        assertAll(
                            () -> assertEquals(setAside ? List.of(field) : List.of(), source.unusedAnswers()),
                            () -> assertEquals(setAside, source.wasSetAside(field)));
    }

    @Test
    @DisplayName("every refused value is named, and a value that could not be proposed is not called unasked")
    void everyRefusedValueIsNamed() throws Exception {
        var unknown = "x" + Generators.letterStrings(5, 9).next();
        serveOwnState(served("fully-onboarded", "defaults.review@later"));
        var defaults = run(Map.of("landing", unknown, "posture", unknown), List.of(), false, false);
        defaults.fetch();
        bodies.clear();
        fixture.close();
        setUp();
        serveOwnState(served("fully-onboarded", "harness.choose@later"));
        var harnesses = run(Map.of("add", "codex", "default", unknown), List.of(), false, false);
        harnesses.fetch();

        var refusal = String.valueOf(defaults.refusal());
        assertAll(
                            () -> assertTrue(refusal.contains("--landing does not take " + unknown), refusal),
                            () -> assertTrue(refusal.contains("--posture does not take " + unknown), refusal),
                            () -> assertTrue(harnesses.wasSetAside("add")),
                            () -> assertFalse(defaults.wasSetAside("landing")));
    }

    @Test
    @DisplayName("an answer that was given up is not reported as what was set")
    void abandonedAnswerIsNotReported() throws Exception {
        serveAWayBackToTheOwnState("current", "os");
        var source = run(Map.of(), List.of(), false, false);
        source.fetch();

        source.choose("set", Map.of("current", "file"));
        var answered = source.ownAnswer();
        source.choose("choose_another");

        assertAll(
                            () -> assertEquals(Map.of("current", "file"), answered),
                            () -> assertEquals(Map.of(), source.ownAnswer()));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(textBlock = """
                        claude, , --remove does not take claude; it takes opencode.
                        claude, opencode,
                        opencode, ,
                        'claude,opencode', , --remove does not take claude; it takes opencode.
                        """)
    @DisplayName("the recorded default is removed only where the verb names another one")
    void recordedDefaultIsNotRemoved(String removed, String chosen, String refusal) throws Exception {
        serveOwnState(served("fully-onboarded", "harness.choose@later"));
        var source = run(chosen == null ? Map.of("remove", removed) : Map.of("remove", removed, "default", chosen),
                            List.of(), false, true);

        source.fetch();

        assertEquals(refusal, source.refusal());
    }

    @Test
    @DisplayName("every harness with a shipped profile can be added, also one the scan did not find")
    void shippedHarnessIsAdded() throws Exception {
        serveOwnState(served("fully-onboarded", "harness.choose@later"));
        var shipped = ProfileDocumentReader.readShippedProfiles().stream().map(Profile::clientId).collect(Collectors.joining(","));
        var source = run(Map.of("add", shipped), List.of(), false, true);

        source.fetch();

        assertNull(source.refusal());
    }

    @Test
    @DisplayName("CC-041: a state no option answers names the verb, never an option the verb does not take")
    void needNamesNoOptionTheVerbLacks() throws Exception {
        var link = Generators.letterStrings(4, 8).next();
        var command = "pm-operator config " + Generators.letterStrings(4, 8).next();
        serveOwnState("""
                            {"state":{"state_id":"harness.ready","kind":"operator_wait"},"facts":{},
                             "links":[{"id":"%s","rel":"next","preselected":true}]}
                            """.formatted(link));
        var context = context();

        for (var options : List.of(Map.of(AspectRunSource.VERB_COMMAND, command), Map.<String, String>of())) {
            bodies.clear();
            var source = new AspectRunSource(context.runtime(true), context.gate(),
                                new AspectRunSource.Scope("reconfigure:language", "en", null, options),
                                Map.of(), List.of(), new AspectRunSource.Flags(false, false, false, true));
            var stop = assertThrows(StartPrompt.MissingInputException.class, source::fetch);
            assertEquals(options.isEmpty() ? "an answer" : command, stop.need());
        }
    }

    @Test
    @DisplayName("CC-197: a run that is answered again and again and never ends is refused, not shown as where it stands")
    void endlessRunIsRefused() throws Exception {
        fixture.start((request, response) -> response.json(200, request.target().endsWith("/state") ? settingsChoose()
                            : """
                                                {"state":{"state_id":"form.confirm","kind":"operator_wait"},"facts":{},
                                                 "links":[{"id":"go","rel":"next","preselected":true}]}
                                                """));
        var source = run(Map.of(), List.of(), false, true);

        assertThrows(OperatorRefusedException.class, source::fetch);
    }

    private static final String SPEECH_OVERVIEW = """
                        {"state":{"state_id":"roles.review","kind":"operator_wait"},
                         "facts":{"set":"","reset":"",
                           "models":[{"harness_id":"claude","model_id":"opus-5.5"},
                             {"harness_id":"claude","model_id":"haiku-5.5","available":false}],
                           "roles":[{"role":"outline","harness_id":"claude","model_id":"sonnet-5.5","origin":"default"},
                             {"role":"review","harness_id":"claude","model_id":"sonnet-5.5","origin":"steward",
                              "departure":{"harness_id":"claude","model_id":"opus-5.5"}},
                             {"role":"screener","origin":"unmet"}]},
                         "links":[{"id":"set","rel":"submit","preselected":true},{"id":"speech","rel":"alt"}]}
                        """;

    @Test
    @DisplayName("the roles the verb assigns are kept over a walk to the speech role and back")
    void givenAssignmentOutlivesTheSpeechRole() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, settingsChoose());
            } else {
                bodies.add(request.bodyText());
                response.json(200, request.bodyText().contains("\"speech\"") ? """
                                    {"state":{"state_id":"roles.speech","kind":"operator_wait"},"facts":{},
                                     "links":[{"id":"back","rel":"abort"}]}
                                    """ : SPEECH_OVERVIEW);
            }
        });
        var source = run(Map.of("set", "outline=claude:opus-5.5:high"), List.of(), false, false);

        var before = String.valueOf(source.fetch().facts().get("roles"));
        source.choose("speech");
        var after = String.valueOf(source.choose("back").facts().get("roles"));

        assertAll(
                            () -> assertTrue(before.contains("effort=high"), before),
                            () -> assertEquals(before, after));
    }

    @Test
    @DisplayName("a role the verb puts back is shown as what it is put back to, not as a proposal")
    void putBackRoleIsNoProposal() throws Exception {
        serveOwnState(SPEECH_OVERVIEW);
        var source = run(Map.of("reset", "review"), List.of(), false, false);
        var screen = new StringWriter();
        var out = new PrintWriter(screen, true);
        var typed = new BufferedReader(new StringReader("q\n"));
        var dialogue = new StateDialogue(source, out, "en", id -> new ChoicePrompt(typed, out, "en", id));

        assertThrows(StartPrompt.StartLeftException.class, dialogue::run);

        var row = screen.toString().lines().filter(line -> line.contains("review") && line.contains("1)")).findFirst()
                            .orElse(screen.toString());
        assertAll(
                            () -> assertTrue(row.contains("sonnet-5.5"), row),
                            () -> assertTrue(row.contains("rejected"), row),
                            () -> assertFalse(row.contains("opus-5.5"), row));
    }

    @Test
    @DisplayName("an assignment without an effort sends none, so that the recorded one stays")
    void assignmentWithoutAnEffortSendsNone() throws Exception {
        serveOwnState(SPEECH_OVERVIEW);
        var source = run(Map.of("set", "outline=claude:opus-5.5"), List.of(), false, false);

        var roles = String.valueOf(source.fetch().facts().get("roles"));

        assertAll(
                            () -> assertTrue(roles.contains("model_id=opus-5.5"), roles),
                            () -> assertFalse(roles.contains("effort"), roles));
    }

    @ParameterizedTest(name = "--{1} {2}")
    @CsvSource(delimiter = '|', value = {
                        "roles.review|set|outline=claude:haiku-5.5|claude:haiku-5.5",
                        "catalogue.select|allow|claude:haiku-5.5|claude:haiku-5.5",
                        "providers.select|use|gitlab|gitlab"})
    @DisplayName("a value the state marks as not available is refused and not sent")
    void unavailableValueIsRefused(String state, String field, String value, String named) throws Exception {
        serveOwnState("""
                            {"state":{"state_id":"%s","kind":"operator_wait"},
                             "facts":{"%s":"","roles":[{"role":"outline","harness_id":"claude","model_id":"opus-5.5"}],
                               "models":[{"harness_id":"claude","model_id":"opus-5.5"},
                                 {"harness_id":"claude","model_id":"haiku-5.5","available":false}],
                               "providers":[{"provider":"github","available":true},{"provider":"gitlab","available":false}]},
                             "links":[{"id":"set","rel":"submit","preselected":true}]}
                            """.formatted(state, field));
        var source = run(Map.of(field, value), List.of(), false, true);

        source.fetch();

        var refusal = String.valueOf(source.refusal());
        assertAll(
                            () -> assertTrue(refusal.contains("--" + field + " does not take " + named + ";"), refusal),
                            () -> assertEquals(1, refusal.split(named, -1).length - 1, refusal),
                            () -> assertTrue(bodies.stream().noneMatch(body -> body.contains(named)), bodies.toString()));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"set:sonar, operator.settings.no_other_setting.token", "yes_remember, operator.settings.no_other_setting.consent",
                        "yes, operator.settings.no_setting"})
    @DisplayName("a run that is left says what was stored before, and never that nothing was")
    void leavingSaysWhatWasStored(String link, String key) throws Exception {
        var state = link.startsWith("set:") ? "providers.credentials" : "harness.consent";
        serveOwnState("""
                            {"state":{"state_id":"%s","kind":"operator_wait"},"facts":{},
                             "links":[{"id":"%s","rel":"alt"},{"id":"step_out","rel":"abort"}]}
                            """.formatted(state, link));
        var source = run(Map.of(), List.of(), false, false);
        source.fetch();

        source.choose(link, link.startsWith("set:") ? Map.of("token", Generators.letterStrings(12, 20).next()) : Map.of());
        source.choose("step_out");

        assertEquals(key, source.leftWith());
    }

    @Test
    @DisplayName("a later run that stops at a missing token names the verb that stores it")
    void missingTokenNamesTheVerb() throws Exception {
        serveOwnState(served("onboarding", "providers.credentials"));
        var context = context();
        var source = new AspectRunSource(context.runtime(true), context.gate(),
                            new AspectRunSource.Scope("reconfigure:language", "en", null, Map.of(AspectRunSource.VERB_COMMAND,
                                                "pm-operator config providers")), Map.of(), List.of(),
                            new AspectRunSource.Flags(false, false, false, true));

        var missing = assertThrows(StartPrompt.MissingInputException.class, source::fetch);

        assertEquals("pm-operator credentials set sonar", missing.need());
    }
}
