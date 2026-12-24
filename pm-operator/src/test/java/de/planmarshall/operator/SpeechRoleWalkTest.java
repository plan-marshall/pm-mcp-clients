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
import java.util.List;
import java.util.stream.Stream;

import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The walk of the speech role in the terminal's roles step (PM-WF-24), against the mock runtime:
 * the lines are those of {@code doc/design/terminal-client/07-transcripts-steps-4-7.adoc}
 * ({@code t-roles-speech}), which this test holds literally in both languages.
 */
@EnableGeneratorController
@DisplayName("the speech role in the terminal's roles step")
class SpeechRoleWalkTest {

    private static final String MODEL_FILE = "~/models/ggml-small.bin";

    /**
     * @param rendered what the verb rendered
     * @return its lines without the attributes of the terminal and without trailing blanks
     */
    private static List<String> lines(String rendered) {
        return rendered.replaceAll("\u001b\\[[0-9;]*m", "").lines().map(String::stripTrailing).toList();
    }

    /**
     * Asserts that the transcript holds the expected lines, each after the one before it.
     *
     * @param rendered what the verb rendered
     * @param expected the literal lines of the walk
     */
    private static void assertWalk(String rendered, String... expected) {
        var lines = lines(rendered);
        var from = 0;
        for (var line : expected) {
            var at = lines.subList(from, lines.size()).indexOf(line);
            assertTrue(at >= 0, "missing after line " + from + ": \"" + line + "\" in\n" + String.join("\n", lines));
            from += at + 1;
        }
    }

    @Test
    @DisplayName("walks from the overview through the methods, the model file, each consent and the check, in English")
    void walksTheSpeechRoleInEnglish() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n\n1 2\n" + MODEL_FILE + "\nr\ny\nb\nq\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "Roles · Change the roles again",
                                                "  Dictation · the speech role: Off",
                                                "Record this choice? [Enter]   b) Back   v) Dictation   q) leave   ?  › v",
                                                "Roles · Dictation · the speech role",
                                                "  The microphone is the web app's; the terminal records no audio.",
                                                "  1) The browser's recognition",
                                                "  To the speech service of the browser you use: Chrome and Edge their maker's",
                                                "  cloud service, Safari Apple's service or this device.",
                                                "  2) A local model on this machine",
                                                "  From this browser over the paired connection to this machine, and it stays",
                                                "  there.",
                                                "  3) A speech provider",
                                                "  To the provider you choose, with its token.",
                                                "Allow? [Enter]   b) Back   q) leave   ?  ›",
                                                "Model file: › " + MODEL_FILE,
                                                "Roles · Allow these methods for dictation?",
                                                "  1/2 let the browser turn dictation into text",
                                                "  Sends: To the speech service of the browser you use: Chrome and Edge their",
                                                "  maker's cloud service, Safari Apple's service or this device.",
                                                "  Never: keeps a recording on this machine or in this browser, or uses the",
                                                "  models that work your plans; what the chosen service keeps is that service's",
                                                "  decision",
                                                "r) Yes, and don't ask again   n) Not now   q) leave   ?  › r",
                                                "Roles · Allow these methods for dictation?",
                                                "  2/2 look for a local speech model",
                                                "  Looks for: the program whisper-cli of a local speech model",
                                                "  In: the directories of the login PATH",
                                                "  Runs: its check with the model file " + MODEL_FILE,
                                                "  Never: uses the network or sends a recording off this machine",
                                                "y) Yes   r) Yes, and don't ask again   n) Not now   q) leave   ?  › y",
                                                "  ✓  whisper.cpp small found",
                                                "✓ Dictation: browser, local model",
                                                "Roles · Change the roles again",
                                                "  Dictation · the speech role: browser, local model",
                                                "Record this choice? [Enter]   b) Back   v) Dictation   q) leave   ?  › b"),
                            () -> assertTrue(lines(outcome.rendered()).stream().anyMatch(line -> line.startsWith(
                                                                    "Allow methods for dictation:  1) [ ] The browser's recognition  2) [ ] A local")),
                                                outcome.rendered()));
    }

    @Test
    @DisplayName("walks the same way in German, with the German keys")
    void walksTheSpeechRoleInGerman() throws Exception {
        var outcome = StartTestSupport.runIn("de_DE.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "d\n\n1 2\n" + MODEL_FILE + "\nm\nj\nz\nv\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "Rollen · Die Rollen erneut ändern",
                                                "  Diktieren · die Sprach-Rolle: Aus",
                                                "Diese Auswahl aufnehmen? [Enter]   z) Zurück   d) Diktieren",
                                                "v) verlassen   ?  › d",
                                                "Rollen · Diktieren · die Sprach-Rolle",
                                                "  Das Mikrofon gehört zur Web-App; das Terminal nimmt nichts auf.",
                                                "  1) Die Spracherkennung des Browsers",
                                                "  An den Sprachdienst des Browsers, den du benutzt: Chrome und Edge den",
                                                "  Cloud-Dienst ihres Herstellers, Safari den Dienst von Apple oder dieses",
                                                "  Gerät.",
                                                "  2) Ein lokales Modell auf dieser Maschine",
                                                "  Von diesem Browser über die gekoppelte Verbindung zu dieser Maschine, und",
                                                "  sie bleibt dort.",
                                                "  3) Ein Sprach-Provider",
                                                "  An den Provider, den du wählst, mit seinem Token.",
                                                "Erlauben? [Enter]   z) Zurück   v) verlassen   ?  ›",
                                                "Modelldatei: › " + MODEL_FILE,
                                                "Rollen · Diese Methoden zum Diktieren erlauben?",
                                                "  1/2 den Browser Diktiertes in Text umwandeln lassen",
                                                "  Sendet: An den Sprachdienst des Browsers, den du benutzt: Chrome und Edge",
                                                "  den Cloud-Dienst ihres Herstellers, Safari den Dienst von Apple oder dieses",
                                                "  Gerät.",
                                                "  Niemals: eine Aufnahme auf dieser Maschine oder in diesem Browser behalten",
                                                "  oder die Modelle nutzen, die deine Pläne bearbeiten; was der gewählte Dienst",
                                                "  behält, ist Sache dieses Dienstes",
                                                "m) Ja, und nicht mehr fragen   n) Nicht jetzt   v) verlassen   ?  › m",
                                                "Rollen · Diese Methoden zum Diktieren erlauben?",
                                                "  2/2 nach einem lokalen Sprachmodell suchen",
                                                "  Sucht nach: the program whisper-cli of a local speech model",
                                                "  In: the directories of the login PATH",
                                                "  Führt aus: its check with the model file " + MODEL_FILE,
                                                "  Niemals: uses the network or sends a recording off this machine",
                                                "j) Ja   m) Ja, und nicht mehr fragen   n) Nicht jetzt   v) verlassen   ?  › j",
                                                "  ✓  whisper.cpp small gefunden",
                                                "✓ Diktieren: Browser, lokales Modell",
                                                "Rollen · Die Rollen erneut ändern",
                                                "  Diktieren · die Sprach-Rolle: Browser, lokales Modell",
                                                "Diese Auswahl aufnehmen? [Enter]   z) Zurück   d) Diktieren",
                                                "v) verlassen   ?  › z"));
    }

    @Test
    @DisplayName("refuses y at the consent that is only remembered, with the answers it offers")
    void refusesYesWhereOnlyRememberedIsOffered() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n\n1\ny\nr\nb\nq\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "  1/1 let the browser turn dictation into text",
                                                "r) Yes, and don't ask again   n) Not now   q) leave   ?  › y",
                                                "y is not offered here: r, n, q",
                                                "r) Yes, and don't ask again   n) Not now   q) leave   ?  › r",
                                                "✓ Dictation: browser"));
    }

    @Test
    @DisplayName("leaves the role off and says so when the consent is not given")
    void leavesTheRoleOffWithoutTheConsent() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n\n1\nn\nb\nq\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "r) Yes, and don't ask again   n) Not now   q) leave   ?  › n",
                                                "Dictation: Off",
                                                "  Dictation · the speech role: Off"));
    }

    @Test
    @DisplayName("goes on to the next consent after a refused one, without saying that nothing was done")
    void goesOnAfterARefusedConsent() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n\n1 2\n" + MODEL_FILE + "\nn\ny\nb\nq\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "  1/2 let the browser turn dictation into text",
                                                "r) Yes, and don't ask again   n) Not now   q) leave   ?  › n",
                                                "Roles · Allow these methods for dictation?",
                                                "  2/2 look for a local speech model",
                                                "  ✓  whisper.cpp small found",
                                                "✓ Dictation: local model"),
                            () -> assertTrue(lines(outcome.rendered()).stream().noneMatch("  Nothing was done."::equals),
                                                outcome.rendered()));
    }

    @Test
    @DisplayName("asks the provider by its name and says a missing token after the walk")
    void asksTheProviderAndSaysAMissingToken() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n\n3\n2\nr\nb\nq\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "Choose a provider:  1) OpenAI  2) Groq: › 2",
                                                "  1/1 send dictation to a speech provider",
                                                "  Sends: To Groq.",
                                                "  ✗  provider: token missing",
                                                "✓ Dictation: provider"));
    }

    /** Each outcome of the check: the model files typed, and the lines the walk then says. */
    static Stream<Arguments> checkOutcomes() {
        // A file no fixture names: the scenario's models are ggml-*.bin.
        var absent = "~/models/" + Generators.letterStrings(6, 12).next() + ".bin";
        return Stream.of(
                            Arguments.of("English only", "~/models/ggml-small.en.bin", List.of(
                                                "  ✓  whisper.cpp small.en found · English only",
                                                "✓ Dictation: local model")),
                            Arguments.of("the sample failed, after an empty answer", "\n~/models/ggml-broken.bin", List.of(
                                                "  Fill in this field.",
                                                "  ✗  the model did not understand the sample")),
                            Arguments.of("no model found", absent, List.of(
                                                "  ✗  No local speech model found. Install one and look again.")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("checkOutcomes")
    @DisplayName("says the outcome of the local model's check")
    void saysTheOutcomeOfTheCheck(String outcomeName, String typed, List<String> expected) throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n\n2\n" + typed + "\nr\nb\nq\n", "config", "roles");

        assertWalk(outcome.rendered(), expected.toArray(String[]::new));
    }

    @Test
    @DisplayName("goes back from the choice without a line about the role")
    void goesBackFromTheChoice() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\nb\nb\nq\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertTrue(lines(outcome.rendered()).stream().noneMatch(line -> line.contains("Dictation: ")),
                                                outcome.rendered()));
    }
}
