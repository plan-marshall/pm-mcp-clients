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
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.transcript.TerminalTestDriver;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The keys of the three prompts of a decomposition, read from the rendered dialogue: a key that is not offered
 * is refused with the line of the offered ones, and each offered key sends its own act, the instruct request
 * with its action, the reload, or nothing. A key paired with the wrong act therefore fails.
 */
@DisplayName("EpicDecompositionDialogue: the offered keys")
@EnableGeneratorController
class EpicDecompositionDialogueKeysTest {

    private static final String EN = "en";
    private static final String DE = "de";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private String project;
    private String epic;
    private String base;
    private String firstPlan;
    private String secondPlan;
    private String thirdPlan;
    /** Every request the dialogue sent, as {@code METHOD target}. */
    private final List<String> requests = new CopyOnWriteArrayList<>();
    /** The body of every instruct request, in the order it was sent. */
    private final List<String> instructs = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        project = "project-" + Generators.integers(100, 999).next();
        epic = "epic-" + Generators.integers(100, 999).next();
        base = "/api/v1/projects/" + project + "/epics/" + epic + "/decomposition";
        firstPlan = planId(1);
        secondPlan = planId(2);
        thirdPlan = planId(3);
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ((base + "/instruct").equals(request.target()) && "POST".equals(request.method())) {
                instructs.add(request.bodyText());
                response.json(200, threePlans());
            } else if (base.equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, threePlans());
            } else if ((base + "/check").equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, threePlans());
            } else if ((base + "/commit").equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"status\":\"committed\",\"ledger_revision\":4,\"launchable_plan_count\":3}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    /** @param index the plan's position @return the plan id the cut serves at that position */
    private String planId(int index) {
        return "plan-" + index + "-" + Generators.integers(100, 999).next();
    }

    /** @return the cut the fixture serves, with ids drawn for this run */
    private String threePlans() {
        return """
                            {"epic_id":"%s","status":"review","revision":3,
                             "workstreams":[{"id":"WS-1","name":"Reconnect","order":1,
                               "staged_plans":[
                                 {"plan_id":"%s","title":"a","expected_surface":["a"],"dependencies":[],"status":"staged"},
                                 {"plan_id":"%s","title":"b","expected_surface":["b"],"dependencies":[],"status":"staged"},
                                 {"plan_id":"%s","title":"c","expected_surface":["c"],"dependencies":[],"status":"staged"}]}],
                             "findings":[]}
                            """.formatted(epic, firstPlan, secondPlan, thirdPlan);
    }

    /** @return a letter no prompt of the dialogue offers in either language */
    private static String unofferedKey() {
        return Generators.fixedValues("m", "u", "y").next();
    }

    @ParameterizedTest(name = "{0}: {1} refuses a key outside {2}")
    @CsvSource(delimiter = '|', textBlock = """
                        en | cut       | Enter, 1-3, +, r, h, q, ?
                        en | plan      | k, e, b, q, ?
                        en | read-back | Enter, i, x, q, ?
                        de | cut       | Enter, 1-3, +, r, t, v, ?
                        de | plan      | h, i, z, v, ?
                        de | read-back | Enter, w, x, v, ?
                        """)
    @DisplayName("a prompt names exactly its keys when it refuses another")
    void refusesWithItsKeys(String locale, String prompt, String offered) throws Exception {
        var unknown = unofferedKey();
        var edit = DE.equals(locale) ? "i" : "e";
        var way = switch (prompt) {
            case "cut" -> "";
            case "plan" -> "1\n";
            default -> "1\n" + edit + "\n" + freeText() + "\n";
        };

        var rendered = render(locale, way + unknown + "\n");

        var words = DE.equals(locale) ? " wird hier nicht angeboten: " : " is not offered here: ";
        assertTrue(rendered.contains(unknown + words + offered), rendered);
    }

    @ParameterizedTest(name = "{0} at the cut sends {1}")
    @CsvSource({"+, add", "r, rewrite"})
    @DisplayName("every key of the cut that instructs reaches the runtime with its own act")
    void theCutSendsTheActOfItsKey(String key, String action) throws Exception {
        render(EN, key + "\n" + freeText() + "\n");

        assertAll(
                            () -> assertEquals(1, instructs.size(), instructs.toString()),
                            () -> assertTrue(instructs.getFirst().contains("\"" + action + "\""), instructs.getFirst()));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({"en, h", "de, t"})
    @DisplayName("the chat of the cut is the decomposition's own, never the one of a plan or of the epic")
    void theCutOpensItsOwnChat(String locale, String key) throws Exception {
        try {
            render(locale, key + "\n");
        } catch (OperatorRefusedException _) {
            // The fixture serves no chat; which one was asked for is what counts here.
        }

        var chats = requests.stream().filter(request -> request.endsWith("/chat")).distinct().toList();
        assertEquals(List.of("POST /api/v1/epics/" + epic + "/decomposition/chat"), chats, requests.toString());
    }

    @ParameterizedTest(name = "{0} at a plan sends {1} edits")
    @CsvSource({"k, 0", "e, 1", "b, 0"})
    @DisplayName("only edit changes a plan of the cut")
    void onlyEditChangesAPlan(String key, int edits) throws Exception {
        render(EN, "1\n" + key + "\n" + (edits == 1 ? freeText() + "\n" : ""));

        assertAll(
                            () -> assertEquals(edits, instructs.size(), instructs.toString()),
                            () -> assertTrue(instructs.stream().allMatch(body -> body.contains("\"edit\"")
                                                && body.contains(firstPlan)), instructs.toString()));
    }

    @ParameterizedTest(name = "{0} at the read-back: {1} edits, {2} reads")
    @CsvSource({"'', 1, 1", "i, 2, 1", "x, 1, 2"})
    @DisplayName("the read-back accepts, instructs again, or discards")
    void theReadBackTakesItsDecision(String key, int edits, int reads) throws Exception {
        render(EN, "1\ne\n" + freeText() + "\n" + key + "\n" + (edits == 2 ? freeText() + "\n" : ""));

        assertAll(
                            () -> assertEquals(edits, instructs.size(), instructs.toString()),
                            () -> assertEquals(reads, readsOf(base), requests.toString()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {EN, DE})
    @DisplayName("leaving keeps the draft and says so once (CR2-157)")
    void leavingSaysThatTheDraftIsKept(String locale) throws Exception {
        var rendered = render(locale, DE.equals(locale) ? "v\n" : "q\n").replaceAll("\\s+", " ");

        var left = MessageCatalogue.format(locale, "start.decomposition.left_kept", Map.of("epic", epic));
        assertEquals(1, rendered.split(Pattern.quote(left), -1).length - 1, rendered);
    }

    /** @return everything one scripted dialogue run drew */
    private String render(String locale, String script) throws IOException {
        try (var driver = dialogue(locale, script)) {
            var prompt = new StartPrompt(driver.context(), driver.writer(), locale, false);
            var dialogue = new EpicDecompositionDialogue(driver.context(), prompt, project, epic,
                                EpicDecompositionDialogue.Place.START);
            try {
                dialogue.run((String) null);
            } catch (StartPrompt.StartLeftException _) {
                // The script ends after the answer under test; leaving is the expected end.
            }
            return driver.render();
        }
    }

    /** @return how often the dialogue read the cut resource */
    private long readsOf(String target) {
        return requests.stream().filter(("GET " + target)::equals).count();
    }

    private TerminalTestDriver dialogue(String locale, String script) throws IOException {
        var driver = TerminalTestDriver.create();
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", DE.equals(locale) ? "de_DE.UTF-8" : "en_US.UTF-8");
        driver.project(environment, tempDir);
        driver.type(script);
        driver.endOfInput();
        return driver;
    }

    /** @return a free text the operator types as an answer, drawn so no prompt key collides with it */
    private static String freeText() {
        return "answer-" + Generators.integers(100, 999).next();
    }
}
