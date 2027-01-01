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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import java.util.regex.Pattern;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.StartPrompt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * PLAN-22 D7: every link of every onboarding state has a unique key within its state in both
 * languages (03-dialogues.adoc:41), the prompt shows each key once and a second link is reachable
 * by its own key, the German letter set is the one written in the design page, the consent line and
 * the Keys help show the leave key, and a typed y is accepted where the design says so.
 */
@DisplayName("OnboardingKeySetTest")
class OnboardingKeySetTest {

    private static final String SCENARIO = "/scenarios/onboarding.json";
    private static final List<String> LOCALES = List.of("en", "de");

    private record ScenarioLink(String id, String rel, boolean preselected) {
        ScenarioLink(String id, String rel) {
            this(id, rel, false);
        }
    }

    @Test
    @DisplayName("every state of the onboarding catalogue has unique link keys in every language")
    void everyStateOffersUniqueKeysInEveryLanguage() throws Exception {
        var failures = new ArrayList<String>();
        var states = scenarioStates();
        for (var stateId : new TreeSet<>(states.keySet())) {
            var state = JsonTree.asObject(states.get(stateId));
            var links = linksOf(state);
            for (var locale : LOCALES) {
                var byKey = new LinkedHashMap<String, List<String>>();
                for (var link : links) {
                    var key = keyOf(locale, link);
                    if (key == null || key.isBlank()) {
                        continue;
                    }
                    if ("Enter".equalsIgnoreCase(key) && !link.preselected()) {
                        // Enter always takes the primary link; a second link carries its number.
                        continue;
                    }
                    byKey.computeIfAbsent(key.toLowerCase(Locale.ROOT), _ -> new ArrayList<>()).add(link.id());
                    if (key.matches("\\d|\\?")) {
                        failures.add(locale + " " + stateId + ": link " + link.id() + " uses non-letter key "
                                            + key);
                    }
                }
                for (var entry : byKey.entrySet()) {
                    if (entry.getValue().size() > 1) {
                        failures.add(locale + " " + stateId + ": key '" + entry.getKey() + "' shared by "
                                            + entry.getValue());
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    @DisplayName("every state of the design's key table has unique keys in every language")
    void everyDesignStateOffersUniqueKeysInEveryLanguage() {
        // ADR 002 forbids tests reading doc/: the relations 03-dialogues.adoc#keys lists per state
        // are carried here as literal expectations. The mock scenario offers a part of them only
        // (harness.blocked without choose_another, no store.unavailable, no entry.other-device), so
        // a walk over the mock's states cannot see two relations of one state sharing a key.
        var design = Map.ofEntries(
                            Map.entry("harness.choose", List.of("add", "recheck")),
                            Map.entry("harness.none", List.of("add", "recheck")),
                            Map.entry("catalogue.select", List.of("add")),
                            Map.entry("harness.blocked", List.of("recheck", "leave_out", "choose_another",
                                                "choose_again")),
                            Map.entry("store.unavailable", List.of("recheck", "choose_another", "choose_again")),
                            Map.entry("providers.failed", List.of("recheck", "fix_credential", "continue_without")),
                            // One act and the way back: no relation of its own beside them.
                            Map.entry("providers.credentials", List.<String>of()),
                            Map.entry("roles.review", List.of("edit", "ask_steward", "reset_default", "speech")),
                            Map.entry("harness.add", List.of("edit")),
                            Map.entry("harness.verify-profile", List.of("edit")),
                            Map.entry("catalogue.advise", List.of("no_advice")),
                            Map.entry("onboard.mode", List.of("auto")),
                            Map.entry("entry.other-device", List.of("yes", "no")),
                            Map.entry("a consent state", List.of("yes", "yes_remember", "no")));
        var failures = new ArrayList<String>();
        for (var stateId : new TreeSet<>(design.keySet())) {
            for (var locale : LOCALES) {
                var byKey = new LinkedHashMap<String, List<String>>();
                // back is a link of every state with a previous choice, and the leave key is taken in
                // every dialogue: neither may be the key of a relation of the state.
                byKey.computeIfAbsent("de".equals(locale) ? "v" : "q", _ -> new ArrayList<>()).add("leave");
                var relations = new ArrayList<>(design.get(stateId));
                relations.add("back");
                for (var relation : relations) {
                    var key = MessageCatalogue.format(locale, "operator.key." + relation, Map.of());
                    byKey.computeIfAbsent(key.toLowerCase(Locale.ROOT), _ -> new ArrayList<>()).add(relation);
                }
                byKey.forEach((key, shared) -> {
                    if (shared.size() > 1) {
                        failures.add(locale + " " + stateId + ": key '" + key + "' shared by " + shared);
                    }
                });
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    @DisplayName("the catalogue carries the design page's English and German letter set")
    void designLetterSetMatchesCatalogue() throws Exception {
        // ADR 002 forbids tests reading doc/: the letters written in 03-dialogues.adoc#keys are
        // carried here as literal expectations and checked against the catalogue in both languages.
        var design = Map.ofEntries(
                            Map.entry("yes", new String[]{"y", "j"}),
                            Map.entry("yes_remember", new String[]{"r", "m"}),
                            Map.entry("no", new String[]{"n", "n"}),
                            Map.entry("back", new String[]{"b", "z"}),
                            Map.entry("add", new String[]{"a", "h"}),
                            Map.entry("recheck", new String[]{"l", "e"}),
                            Map.entry("reset_default", new String[]{"r", "r"}),
                            Map.entry("leave_out", new String[]{"x", "l"}),
                            Map.entry("choose_another", new String[]{"o", "o"}),
                            Map.entry("choose_again", new String[]{"g", "n"}),
                            Map.entry("edit", new String[]{"e", "i"}),
                            Map.entry("settings", new String[]{"s", "e"}),
                            Map.entry("ask_steward", new String[]{"s", "s"}),
                            Map.entry("fix_credential", new String[]{"t", "t"}),
                            Map.entry("continue_without", new String[]{"w", "o"}),
                            Map.entry("speech", new String[]{"v", "d"}),
                            Map.entry("no_advice", new String[]{"a", "k"}),
                            Map.entry("auto", new String[]{"a", "t"}),
                            Map.entry("add_epic", new String[]{"e", "e"}),
                            Map.entry("add_plan", new String[]{"p", "p"}),
                            Map.entry("running_work", new String[]{"r", "l"}),
                            Map.entry("continue_setup", new String[]{"c", "f"}),
                            Map.entry("keep", new String[]{"k", "b"}),
                            Map.entry("answer", new String[]{"y", "u"}),
                            Map.entry("decline", new String[]{"d", "a"}),
                            Map.entry("waive", new String[]{"y", "w"}),
                            Map.entry("later", new String[]{"l", "s"}),
                            Map.entry("submit", new String[]{"Enter", "Enter"}),
                            Map.entry("next", new String[]{"Enter", "Enter"}),
                            Map.entry("choose", new String[]{"Enter", "Enter"}),
                            Map.entry("continue", new String[]{"Enter", "Enter"}),
                            Map.entry("accept", new String[]{"Enter", "Enter"}),
                            Map.entry("settings", new String[]{"s", "e"}),
                            Map.entry("known", new String[]{"u", "m"}),
                            Map.entry("withdraw", new String[]{"w", "w"}),
                            Map.entry("documents_mode", new String[]{"d", "d"}),
                            Map.entry("listener_off", new String[]{"n", "n"}),
                            Map.entry("rename", new String[]{"r", "u"}),
                            Map.entry("revoke", new String[]{"x", "w"}),
                            Map.entry("revoke_others", new String[]{"o", "a"}),
                            Map.entry("qr", new String[]{"c", "c"}),
                            Map.entry("terminal", new String[]{"h", "h"}),
                            Map.entry("web", new String[]{"w", "w"}),
                            Map.entry("restart", new String[]{"r", "n"}));
        var failures = new ArrayList<String>();
        for (var entry : design.entrySet()) {
            var relation = entry.getKey();
            var keys = entry.getValue();
            for (var locale : LOCALES) {
                var catalogueKey = "operator.key." + relation;
                if (!MessageCatalogue.hasKey(locale, catalogueKey)) {
                    failures.add(locale + " has no " + catalogueKey);
                    continue;
                }
                var actual = MessageCatalogue.format(locale, catalogueKey, Map.of());
                var expected = keys[LOCALES.indexOf(locale)];
                if (!expected.equals(actual)) {
                    failures.add(locale + " " + relation + " is " + actual + " in the catalogue but '"
                                        + expected + "' in the design's letter set");
                }
            }
        }
        try (InputStream in = OnboardingKeySetTest.class.getResourceAsStream("/messages/operator.en.properties")) {
            assertNotNull(in, "the operator catalogue is not on the classpath");
            var properties = new Properties();
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            var catalogueRelations = new TreeSet<String>();
            for (var name : properties.stringPropertyNames()) {
                if (name.startsWith("operator.key.")) {
                    catalogueRelations.add(name.substring("operator.key.".length()));
                }
            }
            assertEquals(new TreeSet<>(design.keySet()), catalogueRelations,
                                "every operator.key.* relation needs a literal expectation");
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    @DisplayName("the prompt shows each key once and the second link is reachable by its own key")
    void secondLinkIsReachableByItsOwnKey() {
        var choices = List.of(
                            new ChoicePrompt.StateChoice("auto", "Automatic", "a", true),
                            new ChoicePrompt.StateChoice("begin", "Begin", "b", false));
        var out = new StringWriter();
        var prompt = new ChoicePrompt(new BufferedReader(new StringReader("b\n")), new PrintWriter(out, true),
                            "en", "onboard.mode");

        assertEquals("begin", prompt.askState(choices, null));
        var output = out.toString();
        assertTrue(output.contains("Automatic? [Enter]"), output);
        assertTrue(output.contains("b) Begin"), output);
        assertFalse(output.contains("a) Automatic"), "the primary's key is not shown a second time:\n" + output);
        assertEquals(1, Pattern.compile("(?<!\\S)b\\)").matcher(output).results().count(),
                            "a key was printed twice:\n" + output);
    }

    @Test
    @DisplayName("the consent line and the Keys help show the leave key in both languages")
    void consentLineAndHelpShowLeaveKey() {
        for (var locale : LOCALES) {
            var leave = "de".equals(locale) ? "v" : "q";
            var out = new StringWriter();
            var prompt = new ChoicePrompt(new BufferedReader(new StringReader("?\n" + leave + "\n")),
                                new PrintWriter(out, true), locale, "harness.consent");
            var choices = List.of(
                                new ChoicePrompt.StateChoice("yes", "Yes", null, false),
                                new ChoicePrompt.StateChoice("no", "No", null, false));
            assertThrows(StartPrompt.StartLeftException.class,
                                () -> prompt.askStateConsent(choices));
            var output = out.toString();
            assertTrue(output.contains(leave + ") "), locale + " consent line lacks leave key:\n" + output);
            assertFalse(output.contains("Keys:") || output.contains("Tasten:"),
                                locale + " help lists the keys the prompt shows:\n" + output);
        }
    }

    @Test
    @DisplayName("a typed y grants the English consent where the design names y")
    void typedYAcceptedWhereDesignSaysSo() {
        var out = new StringWriter();
        var prompt = new ChoicePrompt(new BufferedReader(new StringReader("y\n")), new PrintWriter(out, true),
                            "en", "harness.consent");
        var choices = List.of(
                            new ChoicePrompt.StateChoice("yes", "Yes", "y", false),
                            new ChoicePrompt.StateChoice("no", "No", "n", false));
        assertEquals("yes", prompt.askStateConsent(choices));
    }

    private static String keyOf(String locale, ScenarioLink link) {
        for (var candidate : new String[]{link.id(), link.rel()}) {
            if (candidate == null || candidate.isBlank()) {
                continue;
            }
            var key = "operator.key." + candidate;
            if (MessageCatalogue.hasKey(locale, key)) {
                var text = MessageCatalogue.format(locale, key, Map.of());
                if (!text.isBlank()) {
                    return text;
                }
            }
        }
        return null;
    }

    private static List<ScenarioLink> linksOf(Map<String, Object> state) {
        var links = new ArrayList<ScenarioLink>();
        if (state == null) {
            return links;
        }
        var rels = new LinkedHashMap<String, String>();
        var preselected = new LinkedHashSet<String>();
        var representation = JsonTree.asObject(state.get("representation"));
        var representationLinks = representation != null ? representation.get("links") : null;
        if (representationLinks instanceof List<?> list) {
            for (var item : list) {
                var link = JsonTree.asObject(item);
                if (link != null) {
                    var id = JsonTree.string(link, "id");
                    rels.put(id, JsonTree.string(link, "rel"));
                    if (Boolean.TRUE.equals(link.get("preselected"))) {
                        preselected.add(id);
                    }
                }
            }
        }
        var transitions = JsonTree.asObject(state.get("links"));
        if (transitions != null) {
            for (var id : transitions.keySet()) {
                links.add(new ScenarioLink(id, rels.get(id), preselected.contains(id)));
            }
        }
        return links;
    }

    private static Map<String, Object> scenarioStates() throws IOException {
        try (InputStream in = OnboardingKeySetTest.class.getResourceAsStream(SCENARIO)) {
            assertNotNull(in, "the scenario " + SCENARIO + " is not on the test classpath");
            var root = JsonTree.asObject(JsonTree.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
            var states = root != null ? JsonTree.object(root, "states") : null;
            assertNotNull(states, "the scenario carries no states");
            return states;
        }
    }
}
