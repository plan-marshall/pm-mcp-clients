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

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.dialogue.AspectRunSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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

    private OperatorContext context() throws IOException {
        return new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()), null, null);
    }

    private AspectRunSource source(OperatorContext context, Map<String, String> facts) throws IOException {
        return new AspectRunSource(context.runtime(true), context.gate(), "reconfigure:language", "en", null,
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
        var stateCalls = new ArrayList<Integer>();
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                stateCalls.add(1);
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
