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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.dialogue.AspectRunSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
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
                                                "\"reason\":\"Left the settings without a change\""), bodies.get(1)));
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
                            () -> assertTrue(bodies.getFirst().contains("\"reason\":\"Left the settings without a change\""),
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
}
