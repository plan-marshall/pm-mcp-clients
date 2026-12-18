/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@EnableGeneratorController
@DisplayName("StateDialogue parameter defaults and optional parameters")
class DialogueDefaultsTest {

    private static final class RecordingSource implements StateDialogue.Source {
        private final List<StateDialogue.Frame> frames;
        private final List<String> sent = new ArrayList<>();
        private final List<Map<String, Object>> bodies = new ArrayList<>();
        private int index;

        RecordingSource(StateDialogue.Frame... frames) {
            this.frames = List.of(frames);
        }

        @Override
        public StateDialogue.Frame fetch() {
            return frames.get(Math.min(index, frames.size() - 1));
        }

        @Override
        public StateDialogue.Frame choose(String linkId) {
            sent.add(linkId);
            bodies.add(new LinkedHashMap<>());
            index++;
            return fetch();
        }

        @Override
        public StateDialogue.Frame choose(String linkId, Map<String, Object> values) {
            sent.add(linkId);
            bodies.add(new LinkedHashMap<>(values));
            index++;
            return fetch();
        }
    }

    private static StateDialogue.Frame completed() {
        return new StateDialogue.Frame("onboard.completed", "completed", 7, 7, "This machine is ready",
                            Map.of(), List.of());
    }

    private static StateDialogue dialogue(StateDialogue.Source source, String input, StringWriter writer) {
        var out = new PrintWriter(writer, true);
        var reader = new BufferedReader(new StringReader(input));
        return new StateDialogue(source, out, "en", stateId -> new ChoicePrompt(reader, out, "en", stateId));
    }

    private static StateDialogue.Frame form(String facts, String params) throws IOException {
        return StateDialogue.fromJson("""
                            {"state":"form.choose","operator":{"state":{"state_id":"form.choose","kind":"operator_wait"},
                              "facts":%s,
                              "links":[{"id":"submit","rel":"submit","method":"POST","preselected":true,
                                "params":%s}]}}
                            """.formatted(facts, params), 7, false);
    }

    @Test
    @DisplayName("an enum shows the runtime's current value as its default and Enter takes it")
    void enumDefaultFromCurrentValue() throws Exception {
        var source = new RecordingSource(
                            form("{\"summary\":\"Pick one\",\"choice\":\"beta\"}",
                                                "{\"choice\":\"enum[alpha|beta]\"}"),
                            completed());
        var writer = new StringWriter();

        dialogue(source, "\n\n", writer).run();

        assertAll(
                            () -> assertEquals("beta", source.bodies.getFirst().get("choice")),
                            () -> assertTrue(writer.toString().contains("\u2190"), writer.toString()),
                            () -> assertTrue(writer.toString().contains("beta"), writer.toString()));
    }

    @Test
    @DisplayName("an enum takes the runtime's recommendation as its default when no value is current")
    void enumDefaultFromRecommendation() throws Exception {
        var source = new RecordingSource(
                            form("{\"summary\":\"Pick one\",\"recommendation\":\"alpha\"}",
                                                "{\"choice\":\"enum[alpha|beta]\"}"),
                            completed());

        dialogue(source, "\n\n", new StringWriter()).run();

        assertEquals("alpha", source.bodies.getFirst().get("choice"));
    }

    @Test
    @DisplayName("a toggle posts the list the person saw as its default, not an empty list")
    void toggleDefaultFromFactList() throws Exception {
        var source = new RecordingSource(
                            form("{\"summary\":\"Pick toggles\",\"toggles\":[\"alpha\"]}",
                                                "{\"toggles\":\"list<enum[alpha|beta]>\"}"),
                            completed());
        var writer = new StringWriter();

        dialogue(source, "\n\n", writer).run();

        assertAll(
                            () -> assertEquals(List.of("alpha"), source.bodies.getFirst().get("toggles")),
                            () -> assertTrue(writer.toString().contains("[x] alpha"), writer.toString()));
    }

    @Test
    @DisplayName("a toggle over fact items posts the items the person saw as its default")
    void toggleDefaultFromFactItems() throws Exception {
        var source = new RecordingSource(
                            form("{\"summary\":\"Pick harnesses\",\"harnesses\":[{\"id\":\"claude\"},{\"id\":\"codex\"}]}",
                                                "{\"harnesses\":\"list<text>\"}"),
                            completed());

        dialogue(source, "\n\n", new StringWriter()).run();

        assertEquals(List.of("claude", "codex"), source.bodies.getFirst().get("harnesses"));
    }

    @Test
    @DisplayName("the language enums take their values from the interface and model facts")
    void languageEnumsUseTheirCurrentFacts() throws Exception {
        var source = new RecordingSource(
                            form("{\"summary\":\"Choose your languages\",\"interface\":\"de\",\"model\":\"same\"}",
                                                "{\"language_interface\":\"enum[de|en]\",\"language_model\":\"enum[same|de|en]\"}"),
                            completed());

        dialogue(source, "\n\n\n", new StringWriter()).run();

        var body = source.bodies.getFirst();
        assertAll(
                            () -> assertEquals("de", body.get("language_interface"), body.toString()),
                            () -> assertEquals("same", body.get("language_model"), body.toString()));
    }

    @Test
    @DisplayName("a parameter named language_model uses the model fact as its default")
    void languageModelEnumUsesModelFact() throws Exception {
        var source = new RecordingSource(
                            form("{\"summary\":\"Choose the model language\",\"model\":\"de\"}",
                                                "{\"language_model\":\"enum[same|de|en]\"}"),
                            completed());

        dialogue(source, "\n\n", new StringWriter()).run();

        assertEquals("de", source.bodies.getFirst().get("language_model"));
    }

    @Test
    @DisplayName("a numbered toggle unchecks a displayed default")
    void numberedToggleUnchecksDisplayedDefault() throws Exception {
        var source = new RecordingSource(
                            form("{\"summary\":\"Pick toggles\",\"toggles\":[\"alpha\",\"beta\"]}",
                                                "{\"toggles\":\"list<enum[alpha|beta]>\"}"),
                            completed());

        dialogue(source, "\n1\n\n", new StringWriter()).run();

        assertEquals(List.of("beta"), source.bodies.getFirst().get("toggles"));
    }

    @Test
    @DisplayName("an optional parameter left empty is skipped and not sent")
    void optionalParametersLeftEmptyAreNotSent() throws Exception {
        var source = new RecordingSource(
                            form("{\"summary\":\"Optional form\"}",
                                                "{\"note\":\"text?\",\"count\":\"int?\"}"),
                            completed());

        dialogue(source, "\n\n\n", new StringWriter()).run();

        var body = source.bodies.getFirst();
        assertAll(
                            () -> assertFalse(body.containsKey("note"), body.toString()),
                            () -> assertFalse(body.containsKey("count"), body.toString()));
    }
}
