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

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.operator.StartPrompt;

import lombok.experimental.UtilityClass;

/** The states of the setup as the mock's own scenario serves them, and a dialogue over them. */
@UtilityClass
class SetupScreens {

    private static final String SCENARIO = "/scenarios/onboarding.json";
    static final int STEPS = 8;
    static final StateDialogue.Frame READY = new StateDialogue.Frame("onboard.completed", "completed", STEPS,
                        STEPS, "This machine is ready", Map.of(), List.of());

    /** Serves states in their order and keeps what was sent to them. */
    static final class Served implements StateDialogue.Source {
        private final List<StateDialogue.Frame> frames;
        final List<String> sent = new ArrayList<>();
        final List<Map<String, Object>> bodies = new ArrayList<>();
        boolean later;
        private int index;

        Served(StateDialogue.Frame... frames) {
            this.frames = List.of(frames);
        }

        @Override
        public boolean laterRun() {
            return later;
        }

        @Override
        public StateDialogue.Frame fetch() {
            var frame = frames.get(Math.min(index, frames.size() - 1));
            if (frame.links().isEmpty() && index < frames.size() - 1) {
                // A state that works is left by itself.
                index++;
            }
            return frame;
        }

        @Override
        public StateDialogue.Frame choose(String linkId) {
            return choose(linkId, Map.of());
        }

        @Override
        public StateDialogue.Frame choose(String linkId, Map<String, Object> values) {
            sent.add(linkId);
            bodies.add(values);
            index++;
            return fetch();
        }
    }

    static Map<String, StateDialogue.Frame> states() throws IOException {
        try (var in = SetupScreens.class.getResourceAsStream(SCENARIO)) {
            assertNotNull(in, "the scenario is not on the test classpath");
            var root = JsonTree.asObject(JsonTree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
            assertNotNull(root, "the scenario is an object");
            var frames = new LinkedHashMap<String, StateDialogue.Frame>();
            for (var entry : JsonTree.object(root, "states").entrySet()) {
                var representation = JsonTree.object(JsonTree.asObject(entry.getValue()), "representation");
                if (representation != null) {
                    frames.put(entry.getKey(), StateDialogue.fromJson(
                                        JsonTree.write(Map.of("state", entry.getKey(), "operator", representation)), STEPS, false));
                }
            }
            return frames;
        }
    }

    static StateDialogue.Frame state(String id) throws IOException {
        var frame = states().get(id);
        assertNotNull(frame, "the mock serves " + id);
        return frame;
    }

    static StateDialogue dialogue(Served source, String locale, String typed, StringWriter screen) {
        var out = new PrintWriter(screen, true);
        var in = new BufferedReader(new StringReader(typed));
        return new StateDialogue(source, out, locale, stateId -> new ChoicePrompt(in, out, locale, stateId), _ -> {
        });
    }

    static List<String> content(String id, String locale) throws IOException {
        var frame = state(id);
        var source = new Served(frame);
        source.later = id.contains("@later");
        return dialogue(source, locale, "", new StringWriter()).content(frame);
    }

    static String run(Served source, String locale, String typed) throws IOException {
        var screen = new StringWriter();
        try {
            dialogue(source, locale, typed, screen).run();
        } catch (StartPrompt.StartLeftException _) {
            // What was typed is used up, and the end of the input leaves.
        }
        return screen.toString();
    }
}
