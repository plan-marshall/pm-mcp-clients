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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The catalogue guard of the state dialogue ({@code CLI-UC-S-06}): every state the onboarding
 * scenario can reach from its start, and every link such a state offers, carries its text in both
 * locales. A state or a link without text is a raw identifier on the screen, so the guard fails
 * rather than letting the dialogue fall back to one.
 */
@DisplayName("Onboarding catalogue completeness")
class OnboardingCatalogueTest {

    private static final String SCENARIO = "/scenarios/onboarding.json";
    private static final String START = "onboard.mode";
    private static final List<String> LOCALES = List.of("en", "de");

    @Test
    @DisplayName("every state the scenario reaches carries a title in both locales")
    void everyReachableStateHasATitle() throws Exception {
        var missing = new ArrayList<String>();
        var states = scenarioStates().keySet();
        for (var stateId : reachableStates()) {
            var key = titleKey(stateId, states);
            for (var locale : LOCALES) {
                if (!MessageCatalogue.hasKey(locale, key)) {
                    missing.add(locale + ": " + key);
                }
            }
        }
        assertEquals(List.of(), missing, "states the dialogue may show without catalogue text");
    }

    @Test
    @DisplayName("every link a reachable state offers carries a label in both locales")
    void everyLinkHasALabel() throws Exception {
        var missing = new ArrayList<String>();
        for (var entry : reachableLinks().entrySet()) {
            for (var linkId : entry.getValue()) {
                for (var locale : LOCALES) {
                    if (!MessageCatalogue.hasKey(locale, "onboard.link." + linkId)
                                        && !MessageCatalogue.hasKey(locale, "onboard.mode." + linkId)
                                        && !MessageCatalogue.hasKey(locale, "common.consent." + linkId)) {
                        missing.add(locale + ": " + entry.getKey() + " -> " + linkId);
                    }
                }
            }
        }
        assertEquals(List.of(), missing, "links the dialogue may offer without catalogue text");
    }

    @Test
    @DisplayName("every value a link of both scenarios takes carries a field label in both locales")
    void everyParamHasAFieldLabel() throws Exception {
        var missing = new ArrayList<String>();
        var asked = 0;
        for (var scenario : List.of(SCENARIO, "/scenarios/fully-onboarded.json")) {
            for (var state : scenarioStates(scenario).entrySet()) {
                for (var param : paramsOf(state.getKey(), JsonTree.asObject(state.getValue()))) {
                    asked++;
                    for (var locale : LOCALES) {
                        if (!MessageCatalogue.hasKey(locale, "onboard.field." + param)
                                            && !MessageCatalogue.hasKey(locale,
                                            "onboard.field." + param.replace('_', '-'))) {
                            missing.add(locale + ": " + scenario + " " + state.getKey() + " -> " + param);
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), missing, "values the dialogue would ask for by their wire name");
        assertTrue(asked > 20, "the scenarios were read for their link values, found " + asked);
    }

    /**
     * @return the values the links of a state take, as the dialogue asks for them by a field label;
     *         the choice of the speech role is left out, because {@code SpeechDialogue} asks for its
     *         values under its own keys
     */
    private static List<String> paramsOf(String stateId, Map<String, Object> state) {
        var params = new ArrayList<String>();
        var representation = state != null ? JsonTree.object(state, "representation") : null;
        var links = representation != null ? JsonTree.asArray(representation.get("links")) : null;
        if (links == null) {
            return params;
        }
        for (var item : links) {
            var link = JsonTree.asObject(item);
            var taken = link != null ? JsonTree.object(link, "params") : null;
            if (taken == null
                                || "roles.speech".equals(stateId)
                                && SpeechDialogue.LINK_ALLOW.equals(JsonTree.string(link, "id"))) {
                continue;
            }
            params.addAll(taken.keySet());
        }
        return params;
    }

    @Test
    @DisplayName("the traversal reads the scenario it guards")
    void traversalReadsTheScenario() throws Exception {
        var states = reachableStates();
        assertTrue(states.size() > 20, "the traversal found only " + states);
        assertTrue(states.contains(START), states.toString());

        var text = scenarioText();
        assertNotNull(text);
    }

    private static String titleKey(String stateId, Set<String> served) {
        if (stateId.endsWith("@later") && !served.contains(stateId.substring(0, stateId.indexOf('@')))) {
            // A state only a later run stands in has one title: there is no first form to tell it from.
            return titleKey(stateId.substring(0, stateId.indexOf('@')), served);
        }
        // The scenario keys a second form of a state <state id>@<mark> and serves the state id alone.
        // A later run (@later) stands in a state of the first under a title of its own.
        var mark = stateId.indexOf('@');
        var bare = mark < 0 ? stateId : stateId.substring(0, mark);
        if (stateId.contains("@later")) {
            return "onboard." + StateDialogue.normalise(bare) + ".title_later";
        }
        // A state whose title the design keeps under another key is read where the dialogue reads it.
        var own = SpeechDialogue.titleKey(bare);
        return own != null ? own : "onboard." + StateDialogue.normalise(bare) + ".title";
    }

    /**
     * @return the state ids the onboarding dialogue can reach from the scenario's start, following
     *         the links of every state and the automatic transitions
     */
    private static Set<String> reachableStates() throws IOException {
        var states = scenarioStates();
        var visited = new LinkedHashSet<String>();
        var queue = new ArrayDeque<String>();
        queue.add(START);
        while (!queue.isEmpty()) {
            var stateId = queue.poll();
            if (!visited.add(stateId)) {
                continue;
            }
            var state = JsonTree.asObject(states.get(stateId));
            if (state == null) {
                continue;
            }
            queue.addAll(nextOf(state));
        }
        return visited;
    }

    /**
     * @return the link ids each reachable state offers, by state id
     */
    private static Map<String, Set<String>> reachableLinks() throws IOException {
        var states = scenarioStates();
        var links = new LinkedHashMap<String, Set<String>>();
        for (var stateId : reachableStates()) {
            var state = JsonTree.asObject(states.get(stateId));
            if (state == null) {
                continue;
            }
            var offered = JsonTree.object(state, "links");
            links.put(stateId, offered == null ? Set.of() : new LinkedHashSet<>(offered.keySet()));
        }
        return links;
    }

    private static List<String> nextOf(Map<String, Object> state) {
        var next = new ArrayList<String>();
        var links = JsonTree.object(state, "links");
        if (links != null) {
            for (var entry : links.entrySet()) {
                var link = JsonTree.asObject(entry.getValue());
                var target = link != null ? JsonTree.string(link, "next") : null;
                if (target != null) {
                    next.add(target);
                }
            }
        }
        var auto = JsonTree.asObject(state.get("auto"));
        var automatic = auto != null ? JsonTree.string(auto, "next") : null;
        if (automatic != null) {
            next.add(automatic);
        }
        return next;
    }

    private static Map<String, Object> scenarioStates() throws IOException {
        return scenarioStates(SCENARIO);
    }

    private static Map<String, Object> scenarioStates(String scenario) throws IOException {
        var root = JsonTree.asObject(JsonTree.parse(scenarioText(scenario)));
        var states = root != null ? JsonTree.object(root, "states") : null;
        assertNotNull(states, "the scenario carries no states");
        return states;
    }

    private static String scenarioText() throws IOException {
        return scenarioText(SCENARIO);
    }

    private static String scenarioText(String scenario) throws IOException {
        try (var in = OnboardingCatalogueTest.class.getResourceAsStream(scenario)) {
            assertNotNull(in, "the scenario " + scenario + " is not on the test classpath");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
