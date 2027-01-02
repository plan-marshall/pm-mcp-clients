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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import de.planmarshall.mock.StandardScenarios;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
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
                            "v\n1 2\n\n" + MODEL_FILE + "\nr\ny\nb\nq\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "Roles · Change the roles again",
                                                "  Dictation · the speech role: no method allowed",
                                                "Record this choice? [Enter]   e) adjust roles   b) back to the settings",
                                                "v) dictation   q) leave   ?   › v",
                                                "Roles · Dictation · the speech role",
                                                "  The microphone is the web app's; the terminal records no audio.",
                                                "  1) [ ] The browser's recognition",
                                                "  To the speech service of the browser you use: Chrome and Edge their maker's",
                                                "  cloud service, Safari Apple's service or this device.",
                                                "  2) [ ] A local model on this machine",
                                                "  From this browser over the paired connection to this machine, and it stays",
                                                "  there.",
                                                "  3) [ ] A speech provider",
                                                "  To the provider you choose, with its token.",
                                                "Allow? [Enter]   toggle: 1-3   b) back   s) back to the settings   q) leave",
                                                "?   › 1 2",
                                                "Allow? [Enter]   toggle: 1-3   b) back   s) back to the settings   q) leave",
                                                "?   ›",
                                                "Model file   q) leave   ?   › " + MODEL_FILE,
                                                "Roles · Allow these methods for dictation?",
                                                "  1/2 let the browser turn dictation into text",
                                                "  Sends: To the speech service of the browser you use: Chrome and Edge their",
                                                "  maker's cloud service, Safari Apple's service or this device.",
                                                "  Never: keeps a recording on this machine or in this browser, or uses the",
                                                "  models that work your plans; what the chosen service keeps is that service's",
                                                "  decision",
                                                "r) yes, and don't ask again   n) not now   b) back to the settings   q) leave",
                                                "?   › r",
                                                "Roles · Allow these methods for dictation?",
                                                "  2/2 look for a local speech model",
                                                "  Looks for: the program whisper-cli of a local speech model",
                                                "  In: the directories of the login PATH",
                                                "  Runs: its check with the model file " + MODEL_FILE,
                                                "  Never: uses the network or sends a recording off this machine",
                                                "y) yes   r) yes, and don't ask again   n) not now   b) back to the settings",
                                                "q) leave   ?   › y",
                                                "  ✓  whisper.cpp small found",
                                                "✓ Dictation: browser, local model",
                                                "Roles · Change the roles again",
                                                "  Dictation · the speech role: browser, local model",
                                                "Record this choice? [Enter]   e) adjust roles   b) back to the settings",
                                                "v) dictation   q) leave   ?   › b"),
                            () -> assertTrue(lines(outcome.rendered()).contains("  2) [x] A local model on this machine \u270e"),
                                                outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains("Revision"), outcome.rendered()));
    }

    @Test
    @DisplayName("walks the same way in German, with the German keys")
    void walksTheSpeechRoleInGerman() throws Exception {
        var outcome = StartTestSupport.runIn("de_DE.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "d\n1 2\n\n" + MODEL_FILE + "\nm\nj\nz\nv\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "Rollen · Die Rollen erneut ändern",
                                                "  Diktieren · die Sprach-Rolle: keine Methode erlaubt",
                                                "Diese Auswahl aufnehmen? [Enter]   i) passe Rollen an",
                                                "z) zurück zu den Einstellungen   d) diktieren   v) verlassen   ?   › d",
                                                "Rollen · Diktieren · die Sprach-Rolle",
                                                "  Das Mikrofon gehört zur Web-App; das Terminal nimmt nichts auf.",
                                                "  1) [ ] Die Spracherkennung des Browsers",
                                                "  An den Sprachdienst des Browsers, den du benutzt: Chrome und Edge den",
                                                "  Cloud-Dienst ihres Herstellers, Safari den Dienst von Apple oder dieses",
                                                "  Gerät.",
                                                "  2) [ ] Ein lokales Modell auf dieser Maschine",
                                                "  Von diesem Browser über die gekoppelte Verbindung zu dieser Maschine, und",
                                                "  sie bleibt dort.",
                                                "  3) [ ] Ein Sprach-Provider",
                                                "  An den Provider, den du wählst, mit seinem Token.",
                                                "Erlauben? [Enter]   umschalten: 1-3   z) zurück   e) zurück zu den Einstellungen v) verlassen   ?   ›",
                                                "Modelldatei   v) verlassen   ?   › " + MODEL_FILE,
                                                "Rollen · Diese Methoden zum Diktieren erlauben?",
                                                "  1/2 den Browser Diktiertes in Text umwandeln lassen",
                                                "  Sendet: An den Sprachdienst des Browsers, den du benutzt: Chrome und Edge",
                                                "  den Cloud-Dienst ihres Herstellers, Safari den Dienst von Apple oder dieses",
                                                "  Gerät.",
                                                "  Niemals: eine Aufnahme auf dieser Maschine oder in diesem Browser behalten",
                                                "  oder die Modelle nutzen, die deine Pläne bearbeiten; was der gewählte Dienst",
                                                "  behält, ist Sache dieses Dienstes",
                                                "m) ja, und nicht wieder fragen   n) nicht jetzt   z) zurück zu den Einstellungen v) verlassen   ?   › m",
                                                "Rollen · Diese Methoden zum Diktieren erlauben?",
                                                "  2/2 nach einem lokalen Sprachmodell suchen",
                                                "  Sucht nach: the program whisper-cli of a local speech model",
                                                "  In: the directories of the login PATH",
                                                "  Führt aus: its check with the model file " + MODEL_FILE,
                                                "  Niemals: uses the network or sends a recording off this machine",
                                                "j) ja   m) ja, und nicht wieder fragen   n) nicht jetzt",
                                                "z) zurück zu den Einstellungen   v) verlassen   ?   › j",
                                                "  ✓  whisper.cpp small gefunden",
                                                "✓ Diktieren: Browser, lokales Modell",
                                                "Rollen · Die Rollen erneut ändern",
                                                "  Diktieren · die Sprach-Rolle: Browser, lokales Modell",
                                                "Diese Auswahl aufnehmen? [Enter]   i) passe Rollen an",
                                                "z) zurück zu den Einstellungen   d) diktieren   v) verlassen   ?   › z"));
    }

    @ParameterizedTest(name = "typed {0}")
    @CsvSource(delimiter = '|', value = {
                        "v,s,q|?   › s",
                        "v,1,,b,q|?   › b"})
    @DisplayName("leaves the walk for the settings from the methods and from a consent, and allows nothing")
    void leavesTheWalkForTheSettings(String typed, String left) throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            typed.replace(',', '\n') + "\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(), "Roles · Dictation · the speech role", left, "Machine settings"),
                            () -> assertFalse(outcome.rendered().contains("✓ Dictation"), outcome.rendered()));
    }

    @Test
    @DisplayName("refuses y at the consent that is only remembered, with the answers it offers")
    void refusesYesWhereOnlyRememberedIsOffered() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n1\n\ny\nr\nb\nq\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "  1/1 let the browser turn dictation into text",
                                                "r) yes, and don't ask again   n) not now   b) back to the settings   q) leave",
                                                "?   › y",
                                                "y is not offered here: r, n, b, q, ?",
                                                "r) yes, and don't ask again   n) not now   b) back to the settings   q) leave",
                                                "?   › r",
                                                "✓ Dictation: browser"));
    }

    @Test
    @DisplayName("leaves the role off and says so when the consent is not given")
    void leavesTheRoleOffWithoutTheConsent() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n1\n\nn\nb\nq\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "r) yes, and don't ask again   n) not now   b) back to the settings   q) leave",
                                                "?   › n",
                                                "Dictation: no method allowed",
                                                "  Dictation · the speech role: no method allowed"));
    }

    @Test
    @DisplayName("goes on to the next consent after a refused one, without saying that nothing was done")
    void goesOnAfterARefusedConsent() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n1 2\n\n" + MODEL_FILE + "\nn\ny\nb\nq\n", "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "  1/2 let the browser turn dictation into text",
                                                "r) yes, and don't ask again   n) not now   b) back to the settings   q) leave",
                                                "?   › n",
                                                "Roles · Allow these methods for dictation?",
                                                "  2/2 look for a local speech model",
                                                "  ✓  whisper.cpp small found",
                                                "✓ Dictation: local model"),
                            () -> assertTrue(lines(outcome.rendered()).stream().noneMatch("  Nothing was done."::equals),
                                                outcome.rendered()));
    }

    @Test
    @DisplayName("asks a provider's id, address, model and credential key, and says a missing token after the walk")
    void asksTheProviderAndSaysAMissingToken() throws Exception {
        var id = lowerLetters();
        var address = "https://" + lowerLetters() + ".example";
        var model = lowerLetters();
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            String.join("\n", "v", "3", "", id, address, model, id, "r", "b", "q", ""), "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "  The token is not asked here: it is stored with the credentials.",
                                                "Provider   q) leave   ?   › " + id,
                                                "Base URL   q) leave   ?   › " + address,
                                                "Model   q) leave   ?   › " + model,
                                                "Credential key   q) leave   ?   › " + id,
                                                "  1/1 send dictation to a speech provider",
                                                "  Sends: To " + id + " (" + address + ").",
                                                "  ✗  provider: token missing",
                                                "✓ Dictation: provider"));
    }

    @Test
    @DisplayName("asks a value again that a provider cannot have, with what it must be, in German")
    void asksAnImpossibleProviderValueAgain() throws Exception {
        var id = lowerLetters();
        var address = "https://" + lowerLetters() + ".example";
        var model = lowerLetters();
        var outcome = StartTestSupport.runIn("de_DE.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            """
                                                d
                                                3
                                                
                                                Open AI
                                                %1$s
                                                http://api.example
                                                %2$s/v1
                                                %2$s
                                                
                                                %3$s
                                                o
                                                %1$s
                                                m
                                                z
                                                v
                                                """.formatted(id, address, model),
                            "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                "  Nach dem Token wird hier nicht gefragt: Es liegt bei den Zugangsdaten.",
                                                "Provider   v) verlassen   ?   › Open AI",
                                                "  Bis zu 32 Kleinbuchstaben, Ziffern und Bindestriche, am Anfang ein Buchstabe.",
                                                "Provider   v) verlassen   ?   › " + id,
                                                "Basis-URL   v) verlassen   ?   › http://api.example",
                                                "  Eine Adresse mit https:// und ohne Pfad, etwa https://api.example.com.",
                                                "Basis-URL   v) verlassen   ?   › " + address + "/v1",
                                                "  Eine Adresse mit https:// und ohne Pfad, etwa https://api.example.com.",
                                                "Basis-URL   v) verlassen   ?   › " + address,
                                                "Modell   v) verlassen   ?   ›",
                                                "  Fülle dieses Feld aus.",
                                                "Modell   v) verlassen   ?   › " + model,
                                                "Credential-Schlüssel   v) verlassen   ?   › o",
                                                "  3 bis 64 Kleinbuchstaben, Ziffern und Bindestriche, am Anfang und Ende kein Bindestrich.",
                                                "Credential-Schlüssel   v) verlassen   ?   › " + id,
                                                "  Sendet: An " + id + " (" + address + ").",
                                                "✓ Diktieren: Provider"));
    }

    @Test
    @DisplayName("says that a model found knows English only")
    void saysAModelThatKnowsEnglishOnly() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n2\n\n~/models/ggml-small.en.bin\nr\nb\nq\n", "config", "roles");

        assertWalk(outcome.rendered(), "  ✓  whisper.cpp small.en found · English only", "✓ Dictation: local model");
    }

    /** Each exit of the check that did not pass: the language, the keys, the file typed and the reason shown. */
    static Stream<Arguments> failedChecks() {
        // A file no fixture names: the scenario's models are ggml-*.bin.
        var absent = "~/models/" + Generators.letterStrings(6, 12).next() + ".bin";
        return Stream.of(
                            Arguments.of("en_US.UTF-8", "\n~/models/ggml-broken.bin",
                                                "  ✗  the model did not understand the sample"),
                            Arguments.of("en_US.UTF-8", absent,
                                                "  ✗  No local speech model found. Install one and look again."),
                            Arguments.of("en_US.UTF-8", "~/models/ggml-cancelled.bin", "  ✗  the check was cancelled"),
                            Arguments.of("de_DE.UTF-8", "~/models/ggml-broken.bin",
                                                "  ✗  das Modell hat die Probe nicht verstanden"),
                            Arguments.of("de_DE.UTF-8", "~/models/ggml-cancelled.bin",
                                                "  ✗  die Prüfung wurde abgebrochen"));
    }

    @ParameterizedTest(name = "{0}: {2}")
    @MethodSource("failedChecks")
    @DisplayName("returns to the methods with the reason of a check that did not pass, and allows nothing")
    void returnsToTheMethodsWithTheReason(String language, String typed, String reason) throws Exception {
        var german = language.startsWith("de");
        var keys = german ? "d\n2\n\n" + typed + "\nm\nz\nz\nv\n" : "v\n2\n\n" + typed + "\nr\nb\nb\nq\n";
        var outcome = StartTestSupport.runIn(language, StandardScenarios.FULLY_ONBOARDED, keys, "config", "roles");

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertWalk(outcome.rendered(),
                                                german ? "Rollen · Diese Methoden zum Diktieren erlauben?"
                                                                    : "Roles · Allow these methods for dictation?",
                                                german ? "Rollen · Diktieren · die Sprach-Rolle" : "Roles · Dictation · the speech role",
                                                german ? "  2) [ ] Ein lokales Modell auf dieser Maschine"
                                                                    : "  2) [ ] A local model on this machine",
                                                reason,
                                                german ? "  3) [ ] Ein Sprach-Provider" : "  3) [ ] A speech provider",
                                                german ? "  Diktieren · die Sprach-Rolle: keine Methode erlaubt" : "  Dictation · the speech role: no method allowed"));
    }

    @Test
    @DisplayName("keeps the file of a failed check for the next try with an empty answer")
    void keepsTheFileOfAFailedCheck() throws Exception {
        var outcome = StartTestSupport.runIn("en_US.UTF-8", StandardScenarios.FULLY_ONBOARDED,
                            "v\n2\n\n~/models/ggml-cancelled.bin\nr\n2\n\n\nb\nb\nq\n", "config", "roles");

        assertWalk(outcome.rendered(), "  ✗  the check was cancelled",
                            "Model file [~/models/ggml-cancelled.bin]   q) leave   ?   ›",
                            "  ✗  the check was cancelled");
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

    private static String lowerLetters() {
        return Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
    }
}
