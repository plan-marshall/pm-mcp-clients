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
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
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
    private static final String START = "onboard.mode";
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
        for (var stateId : reachableStates(states)) {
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
                    byKey.computeIfAbsent(key.toLowerCase(java.util.Locale.ROOT), k -> new ArrayList<>()).add(link.id());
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
    @DisplayName("the design page's key table matches the catalogue in both languages")
    void designPageGermanAndEnglishKeySetMatchesCatalogue() throws Exception {
        var table = designKeyTable();
        assertFalse(table.isEmpty(), "the design page's key table was not read");
        var failures = new ArrayList<String>();
        for (var entry : table.entrySet()) {
            var relation = entry.getKey();
            var keys = entry.getValue();
            for (var locale : LOCALES) {
                var catalogueKey = "operator.key." + relation;
                if (!MessageCatalogue.hasKey(locale, catalogueKey)) {
                    continue;
                }
                var actual = MessageCatalogue.format(locale, catalogueKey, Map.of());
                var expected = "en".equals(locale) ? keys[0] : keys[1];
                if (!expected.equals(actual)) {
                    failures.add(locale + " " + relation + " is " + actual + " in the catalogue but '"
                                        + expected + "' in 03-dialogues.adoc");
                }
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
        assertTrue(table.containsKey("yes_remember"), "the design table did not name yes_remember");
        assertEquals("j", table.get("yes")[1], "the German yes letter of the design");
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

        assertEquals("begin", prompt.askState("Set up?", choices, null));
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
                                () -> prompt.askStateConsent("Allow?", choices));
            var output = out.toString();
            assertTrue(output.contains(leave + ") "), locale + " consent line lacks leave key:\n" + output);
            var help = output.lines().filter(line -> line.contains("Keys:") || line.contains("Tasten:"))
                                .findFirst().orElse("");
            assertTrue(Pattern.compile("(?<!\\S)" + leave + "(?!\\S)").matcher(help).find()
                                || help.contains(", " + leave), locale + " help lacks leave key: " + help);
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
        assertEquals("yes", prompt.askStateConsent("Allow?", choices));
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

    private static Map<String, String[]> designKeyTable() throws IOException {
        var path = designPage();
        var rows = new LinkedHashMap<String, String[]>();
        var relationCell = Pattern.compile("`([a-z_]+)`");
        var keyCell = Pattern.compile("`([^`]+)`");
        var lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        int index = 0;
        while (index < lines.size()) {
            var line = lines.get(index);
            if (!line.startsWith("|`")) {
                index++;
                continue;
            }
            var block = new ArrayList<String>();
            while (index < lines.size() && lines.get(index).startsWith("|")) {
                block.add(lines.get(index++));
            }
            if (block.size() != 4) {
                continue;
            }
            var enKeys = tokens(block.get(0), keyCell);
            var deKeys = tokens(block.get(1), keyCell);
            var usedIn = block.get(3);
            if (usedIn.contains("decision") || usedIn.contains("waiver request")) {
                continue;
            }
            var relations = tokens(block.get(2), relationCell);
            if (relations.isEmpty() || relations.size() != enKeys.size() || relations.size() != deKeys.size()) {
                continue;
            }
            for (int i = 0; i < relations.size(); i++) {
                rows.put(relations.get(i), new String[]{enKeys.get(i), deKeys.get(i)});
            }
        }
        return rows;
    }

    private static List<String> tokens(String line, Pattern pattern) {
        var tokens = new ArrayList<String>();
        var matcher = pattern.matcher(line);
        while (matcher.find()) {
            tokens.add(matcher.group(1));
        }
        return tokens;
    }

    private static Path designPage() {
        for (var candidate : List.of(Path.of("doc/design/terminal-client/03-dialogues.adoc"),
                            Path.of("..", "doc/design/terminal-client/03-dialogues.adoc"))) {
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        throw new AssertionError("doc/design/terminal-client/03-dialogues.adoc not found from " + Path.of("").toAbsolutePath());
    }

    private static Set<String> reachableStates(Map<String, Object> states) {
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
            var transitions = JsonTree.asObject(state.get("links"));
            if (transitions != null) {
                for (var entry : transitions.entrySet()) {
                    var transition = JsonTree.asObject(entry.getValue());
                    var next = transition != null ? JsonTree.string(transition, "next") : null;
                    if (next != null) {
                        queue.add(next);
                    }
                }
            }
            var auto = JsonTree.asObject(state.get("auto"));
            var automatic = auto != null ? JsonTree.string(auto, "next") : null;
            if (automatic != null) {
                queue.add(automatic);
            }
        }
        return visited;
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
