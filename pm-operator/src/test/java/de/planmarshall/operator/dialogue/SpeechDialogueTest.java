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

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import de.planmarshall.api.json.JsonTree;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

@EnableGeneratorController
@DisplayName("the speech role's parts of the dialogue")
class SpeechDialogueTest {

    private static StateDialogue.Frame frame(String stateId, Map<String, Object> facts) {
        return new StateDialogue.Frame(stateId, "operator_wait", 4, 7, null, facts, List.of());
    }

    /** A source that serves the choice once and keeps what the dialogue sends. */
    private static final class ChoiceSource implements StateDialogue.Source {

        private final StateDialogue.Frame choice;
        private final Map<String, Object> sent = new LinkedHashMap<>();

        ChoiceSource(StateDialogue.Frame choice) {
            this.choice = choice;
        }

        @Override
        public StateDialogue.Frame fetch() {
            return choice;
        }

        @Override
        public StateDialogue.Frame choose(String linkId) {
            return choose(linkId, Map.of());
        }

        @Override
        public StateDialogue.Frame choose(String linkId, Map<String, Object> values) {
            sent.put("link", linkId);
            sent.putAll(values);
            return new StateDialogue.Frame("onboard.completed", "completed", 0, 7, null, Map.of(), List.of());
        }
    }

    private static Map<String, Object> sentFor(Map<String, Object> facts, String typed) throws IOException {
        var source = new ChoiceSource(new StateDialogue.Frame(SpeechDialogue.STATE_CHOOSE, "operator_wait", 4, 7, null,
                            facts, List.of(new StateDialogue.Link("allow", "next", true))));
        var out = new PrintWriter(new StringWriter(), true);
        var reader = new BufferedReader(new StringReader(typed));
        new StateDialogue(source, out, "en", stateId -> new ChoicePrompt(reader, out, "en", stateId)).run();
        return source.sent;
    }

    @Test
    @DisplayName("sends the provider with its id, base URL, model id and credential key")
    void sendsTheProvider() throws Exception {
        var id = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
        var model = Generators.letterStrings(4, 10).next();
        var key = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
        var address = "https://" + id + ".example";

        var sent = sentFor(Map.of(), "\n3\n" + id + "\n" + address + "\n" + model + "\n" + key + "\n");

        assertEquals(Map.of("link", "allow", "methods", List.of("provider"), "provider_id", id, "base_url", address,
                            "model_id", model, "credential_key", key), sent);
    }

    @Test
    @DisplayName("keeps the recorded provider with empty answers")
    void keepsTheRecordedProvider() throws Exception {
        var id = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
        var recorded = Map.<String, Object>of("provider_id", id, "base_url", "https://" + id + ".example",
                            "model_id", Generators.letterStrings(4, 10).next(), "credential_key", id + "-speech");

        var sent = sentFor(recorded, "\n3\n\n\n\n\n");

        assertAll(recorded.keySet().stream().map(name -> () -> assertEquals(recorded.get(name), sent.get(name), name)));
    }

    /** The two consents that send what is dictated, with no fact but their kind and, for a provider, its address. */
    static Stream<Arguments> sendingConsents() {
        var id = Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
        var address = "https://" + Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT) + ".example";
        return Stream.of(
                            Arguments.of("en", Map.of("kind", "transcribe_browser"),
                                                "let the browser turn dictation into text",
                                                "Sends: To the speech service of the browser you use: Chrome and Edge their maker's cloud service, Safari Apple's service or this device."),
                            Arguments.of("de", Map.of("kind", "transcribe_browser"),
                                                "den Browser Diktiertes in Text umwandeln lassen",
                                                "Sendet: An den Sprachdienst des Browsers, den du benutzt: Chrome und Edge den Cloud-Dienst ihres Herstellers, Safari den Dienst von Apple oder dieses Gerät."),
                            Arguments.of("en", Map.of("kind", "transcribe_provider", "provider_id", id,
                                                                    "base_url", address),
                                                "send dictation to a speech provider",
                                                "Sends: To " + id + " (" + address + ")."),
                            Arguments.of("de", Map.of("kind", "transcribe_provider", "provider_id", id,
                                                                    "base_url", address),
                                                "Diktiertes an einen Sprach-Provider senden",
                                                "Sendet: An " + id + " (" + address + ")."));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("sendingConsents")
    @DisplayName("says what a consent sends and where from its kind, without a fact that names the method")
    void saysAConsentFromItsKind(String locale, Map<String, Object> facts, String kind, String sends) {
        var lines = SpeechDialogue.consentContent(locale, frame(SpeechDialogue.STATE_CONSENT, facts));

        assertEquals(3, lines.size(), lines::toString);
        assertEquals(List.of(kind, sends), lines.subList(0, 2));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "en|  ✗  not available yet: this machine cannot keep a local model off the network",
                        "de|  ✗  noch nicht verfügbar: Diese Maschine kann ein lokales Modell noch nicht vom Netz fernhalten"})
    @DisplayName("names the reason of core for a local model the engine does not run yet")
    void namesTheLocalTranscriptionUnavailable(String locale, String line) {
        var overview = frame("roles.review", Map.of("speech", Map.of("methods", List.of(Map.of("method", "local",
                            "allowed", true, "available", false, "reason", "local_transcription_unavailable")))));

        assertEquals("  " + line.strip(), SpeechDialogue.resultLines(locale, overview).getFirst());
    }

    @Test
    @DisplayName("names the consent's kind and revision in an answer to the walk, and nothing in any other answer")
    void namesTheConsentInAnAnswerOfTheWalk() throws Exception {
        var kind = Generators.letterStrings(4, 16).next();
        var revision = Generators.integers(1, 9000).next();
        var facts = Map.<String, Object>of("kind", kind, "revision", revision);
        var served = StateDialogue.fromJson("""
                            {"state":"roles.speech-consent","operator":{"state":{"state_id":"roles.speech-consent"},
                             "facts":{"kind":"%s"},"revision":%d,"links":[]}}""".formatted(kind, revision), 7, false);

        assertEquals("{\"kind\":\"%s\",\"revision\":%d}".formatted(kind, revision),
                            JsonTree.write(new TreeMap<>(SpeechDialogue.consentBody(served))));
        assertEquals(facts, SpeechDialogue.consentBody(frame(SpeechDialogue.STATE_CONSENT, facts)));
        assertEquals(Map.of(), SpeechDialogue.consentBody(frame("harness.consent", facts)));
        assertEquals(Map.of(), SpeechDialogue.consentBody(frame(SpeechDialogue.STATE_CONSENT, Map.of())));
    }
}
