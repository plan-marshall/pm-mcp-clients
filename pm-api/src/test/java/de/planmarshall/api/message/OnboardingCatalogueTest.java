/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.message;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.onboarding.ConsentKind;

@DisplayName("Onboarding and machine settings catalogue")
@EnableGeneratorController
class OnboardingCatalogueTest {

    @ParameterizedTest
    @ValueSource(strings = {"onboarding", "settings"})
    @DisplayName("loads the area in English and German with matching keys")
    void shouldHaveMatchingKeys(String area) {
        var en = MessageCatalogue.getMessages("en", area);
        var de = MessageCatalogue.getMessages("de", area);

        assertFalse(en.isEmpty(), "English " + area + " messages must not be empty");
        assertFalse(de.isEmpty(), "German " + area + " messages must not be empty");
        assertEquals(new TreeSet<>(en.keySet()), new TreeSet<>(de.keySet()),
                "Keys in English and German " + area + " packs must match exactly");
    }

    @Test
    @DisplayName("carries every onboarding key the design names")
    void shouldCarryOnboardingKeys() {
        var en = MessageCatalogue.getMessages("en", "onboarding");
        var required = new String[]{
                "onboard.step.language", "onboard.step.done",
                "onboard.entry.title", "onboard.mode.auto", "onboard.mode.guided",
                "onboard.frame.progress",
                "onboard.language.choose.title", "onboard.language.choose.why",
                "onboard.language.choose.web_note",
                "onboard.harness.consent.title", "onboard.harness.none.title",
                "onboard.harness.choose.title", "onboard.harness.probe.title",
                "onboard.harness.blocked.title", "onboard.harness.confirm.title",
                "onboard.harness.fetch_icons.failed",
                "onboard.catalogue.consent.title", "onboard.catalogue.select.title",
                "onboard.roles.review.title", "onboard.roles.consent.title",
                "onboard.store.choose.title", "onboard.store.check.passed",
                "onboard.store.move.key_moved", "onboard.store.move.failed",
                "onboard.providers.consent.title", "onboard.providers.verify.title",
                "onboard.defaults.review.title", "onboard.defaults.validate.title",
                "onboard.auto.consent.title", "onboard.auto.run.title",
                "onboard.auto.result.title", "onboard.auto.reason.all_supported",
                "onboard.completed.title", "onboard.completed.next"
        };
        for (var key : required) {
            assertTrue(en.containsKey(key), "Key '" + key + "' must exist in onboarding.en.properties");
            assertFalse(en.get(key).isBlank(), "Value for '" + key + "' must not be blank");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "de"})
    @DisplayName("the unavailable-store title says so, names the store and is neither the choose nor the check title")
    void shouldTitleTheUnavailableStore(String locale) {
        var store = Generators.letterStrings(3, 24).next();

        var title = MessageCatalogue.format(locale, "onboard.store.unavailable.title", Map.of("store", store));

        assertAll(
                () -> assertEquals("en".equals(locale) ? "The " + store + " is not available now"
                        : store + " ist jetzt nicht verf\u00fcgbar", title),
                () -> assertTrue(MessageCatalogue.get(locale, "onboard.store.unavailable.title")
                        .contains("{store}"), "the title takes the store's name"),
                () -> assertNotEquals(MessageCatalogue.get(locale, "onboard.store.choose.title"), title),
                () -> assertNotEquals(MessageCatalogue.get(locale, "onboard.store.check.title"), title));
    }

    @Test
    @DisplayName("carries every machine settings key the design names")
    void shouldCarrySettingsKeys() {
        var en = MessageCatalogue.getMessages("en", "settings");
        var required = new String[]{
                "web.settings.page.title", "web.settings.aspects.title", "web.settings.aspects.change",
                "web.settings.providers.title", "web.settings.providers.check_all",
                "web.settings.credentials.rotate", "web.settings.credentials.replace",
                "web.settings.consents.title", "web.settings.consents.withdraw",
                "web.settings.consents.none", "web.settings.back",
                "web.settings.harnesses.reassign", "web.settings.harnesses.default_locked",
                "web.settings.devices.title", "web.settings.devices.summary",
                "web.settings.cleanup.title", "web.settings.cleanup.save",
                "web.settings.documents.title"
        };
        for (var key : required) {
            assertTrue(en.containsKey(key), "Key '" + key + "' must exist in settings.en.properties");
            assertFalse(en.get(key).isBlank(), "Value for '" + key + "' must not be blank");
        }
    }

    @Test
    @DisplayName("carries a title for every consent kind")
    void shouldCarryEveryConsentKindTitle() {
        for (var kind : ConsentKind.values()) {
            assertTrue(MessageCatalogue.hasKey(kind.titleKey()),
                    "Missing title for consent kind " + kind.wireValue() + ": " + kind.titleKey());
        }
    }

    @Test
    @DisplayName("formats the consent fields and the conflict line")
    void shouldFormatConsentAndConflictLines() {
        assertEquals("about 50 k tokens",
                MessageCatalogue.format("en", "common.consent.tokens.estimate", Map.of("tokens", "50 k")));
        assertEquals("not known yet: first run",
                MessageCatalogue.get("common.consent.tokens.unknown"));
        assertEquals("Consent remembered: look for harnesses",
                MessageCatalogue.format("en", "common.consent.remembered", Map.of("action", "look for harnesses")));
        assertTrue(MessageCatalogue.format("en", "web.settings.providers.expires_soon", Map.of("days", 9))
                .contains("9 days"));
        assertTrue(MessageCatalogue.format("en", "web.settings.devices.summary",
                Map.of("count", 3, "lan", "off")).contains("3 devices"));
    }

    @Test
    @DisplayName("formats the onboarding progress and step titles")
    void shouldFormatProgress() {
        assertEquals("Step 3 of 7",
                MessageCatalogue.format("en", "onboard.frame.progress", Map.of("step", 3, "total", 7)));
        assertEquals("Step 3 of 8",
                MessageCatalogue.format("en", "onboard.frame.progress", Map.of("step", 3, "total", 8)));
        assertEquals("Schritt 3 von 8",
                MessageCatalogue.format("de", "onboard.frame.progress", Map.of("step", 3, "total", 8)));
        assertEquals("Modelle", MessageCatalogue.format("de", "onboard.step.models", Map.of()));
    }

    static Stream<Arguments> speechTexts() {
        return Stream.of(
                Arguments.of("onboard.roles.speech.title",
                        "Dictation \u00b7 the speech role",
                        "Diktieren \u00b7 die Sprach-Rolle"),
                Arguments.of("onboard.roles.speech.text",
                        "Turns what you dictate in the web app into text. Your system's dictation works without it.",
                        "Wandelt in Text um, was du in der Web-App diktierst. Das Diktieren deines Systems geht auch ohne."),
                Arguments.of("onboard.roles.speech.allowed",
                        "{count, plural, =0 {Off} other {{methods}}}",
                        "{count, plural, =0 {Aus} other {{methods}}}"),
                Arguments.of("onboard.roles.speech.choose",
                        "Allow methods\u2026",
                        "Erlaube Methoden\u2026"),
                Arguments.of("onboard.roles.speech.choose_title",
                        "Allow methods for dictation",
                        "Erlaube Methoden zum Diktieren"),
                Arguments.of("onboard.roles.speech.action",
                        "{count, plural, =0 {Allow no method} one {Allow # method} other {Allow # methods}}",
                        "{count, plural, =0 {Erlaube keine Methode} one {Erlaube # Methode} other {Erlaube # Methoden}}"),
                Arguments.of("onboard.roles.speech.consent.title",
                        "Allow these methods for dictation?",
                        "Diese Methoden zum Diktieren erlauben?"),
                Arguments.of("onboard.roles.speech.model_file",
                        "Model file",
                        "Modelldatei"),
                Arguments.of("onboard.roles.speech.sample_failed",
                        "the model did not understand the sample",
                        "das Modell hat die Probe nicht verstanden"),
                Arguments.of("onboard.roles.speech.check_cancelled",
                        "the check was cancelled",
                        "die Pr\u00fcfung wurde abgebrochen"),
                Arguments.of("onboard.roles.speech.local_unavailable",
                        "not available yet: this machine cannot keep a local model off the network",
                        "noch nicht verf\u00fcgbar: Diese Maschine kann ein lokales Modell noch nicht vom Netz fernhalten"),
                Arguments.of("onboard.roles.speech.model_found",
                        "{model} found",
                        "{model} gefunden"),
                Arguments.of("onboard.roles.speech.english_only",
                        "English only",
                        "nur Englisch"),
                Arguments.of("onboard.roles.speech.limit",
                        "recordings up to {length}",
                        "Aufnahmen bis {length}"),
                Arguments.of("onboard.roles.speech.model_missing",
                        "No local speech model found. Install one and look again.",
                        "Kein lokales Sprachmodell gefunden. Installiere eines und such erneut."),
                Arguments.of("onboard.roles.speech.not_scanned",
                        "not looked for yet",
                        "noch nicht gesucht"),
                Arguments.of("onboard.roles.speech.provider_id",
                        "Provider",
                        "Provider"),
                Arguments.of("onboard.roles.speech.base_url",
                        "Base URL",
                        "Basis-URL"),
                Arguments.of("onboard.roles.speech.model_id",
                        "Model",
                        "Modell"),
                Arguments.of("onboard.roles.speech.credential_key",
                        "Credential key",
                        "Credential-Schl\u00fcssel"),
                Arguments.of("onboard.roles.speech.credential_hint",
                        "The token is not asked here: it is stored with the credentials.",
                        "Nach dem Token wird hier nicht gefragt: Es liegt bei den Zugangsdaten."),
                Arguments.of("onboard.roles.speech.provider_invalid",
                        "{field, select, provider_id {Up to 32 lower-case letters, digits and hyphens, beginning with a letter.} base_url {An address with https:// and without a path, such as https://api.example.com.} model_id {At most 128 characters.} other {3 to 64 lower-case letters, digits and hyphens, with no hyphen at the beginning or the end.}}",
                        "{field, select, provider_id {Bis zu 32 Kleinbuchstaben, Ziffern und Bindestriche, am Anfang ein Buchstabe.} base_url {Eine Adresse mit https:// und ohne Pfad, etwa https://api.example.com.} model_id {H\u00f6chstens 128 Zeichen.} other {3 bis 64 Kleinbuchstaben, Ziffern und Bindestriche, am Anfang und Ende kein Bindestrich.}}"),
                Arguments.of("onboard.roles.speech.token_missing",
                        "token missing",
                        "Token fehlt"),
                Arguments.of("onboard.roles.speech.terminal_note",
                        "The microphone is the web app's; the terminal records no audio.",
                        "Das Mikrofon geh\u00f6rt zur Web-App; das Terminal nimmt nichts auf."),
                Arguments.of("onboard.roles.speech-check.title",
                        "Looking for the local speech model and checking it with a sample",
                        "Das lokale Sprachmodell wird gesucht und mit einer Probe gepr\u00fcft"),
                Arguments.of("onboard.roles.speech-write.title",
                        "Recording the methods allowed for dictation",
                        "Die zum Diktieren erlaubten Methoden werden vermerkt"),
                Arguments.of("common.consent.field.sends",
                        "Sends",
                        "Sendet"),
                Arguments.of("common.consent.kind.scan_speech_model",
                        "look for a local speech model",
                        "nach einem lokalen Sprachmodell suchen"),
                Arguments.of("common.consent.kind.transcribe_browser",
                        "let the browser turn dictation into text",
                        "den Browser Diktiertes in Text umwandeln lassen"),
                Arguments.of("common.consent.kind.transcribe_provider",
                        "send dictation to a speech provider",
                        "Diktiertes an einen Sprach-Provider senden"),
                Arguments.of("common.transcribe.method",
                        "{method, select, off {Off} browser {The browser's recognition} local {A local model on this machine} other {A speech provider}}",
                        "{method, select, off {Aus} browser {Die Spracherkennung des Browsers} local {Ein lokales Modell auf dieser Maschine} other {Ein Sprach-Provider}}"),
                Arguments.of("common.transcribe.where",
                        "{method, select, off {Not through the app; your system's own dictation sends it where its settings say.} browser {To the speech service of the browser you use: Chrome and Edge their maker's cloud service, Safari Apple's service or this device.} local {From this browser over the paired connection to this machine, and it stays there.} other {{provider, select, none {To the provider you choose, with its token.} other {To {provider}.}}}}",
                        "{method, select, off {Nicht \u00fcber die App; das Diktieren deines Systems sendet sie, wohin seine Einstellungen sagen.} browser {An den Sprachdienst des Browsers, den du benutzt: Chrome und Edge den Cloud-Dienst ihres Herstellers, Safari den Dienst von Apple oder dieses Ger\u00e4t.} local {Von diesem Browser \u00fcber die gekoppelte Verbindung zu dieser Maschine, und sie bleibt dort.} other {{provider, select, none {An den Provider, den du w\u00e4hlst, mit seinem Token.} other {An {provider}.}}}}"),
                Arguments.of("common.transcribe.method_short",
                        "{method, select, browser {browser} local {local model} other {provider}}",
                        "{method, select, browser {Browser} local {lokales Modell} other {Provider}}"),
                Arguments.of("common.transcribe.never",
                        "keeps a recording on this machine or in this browser, or uses the models that work your plans; what the chosen service keeps is that service's decision",
                        "eine Aufnahme auf dieser Maschine oder in diesem Browser behalten oder die Modelle nutzen, die deine Pl\u00e4ne bearbeiten; was der gew\u00e4hlte Dienst beh\u00e4lt, ist Sache dieses Dienstes"));
    }

    @ParameterizedTest
    @MethodSource("speechTexts")
    @DisplayName("holds every text of the speech role and its consents in English and German")
    void shouldHoldTheSpeechTexts(String key, String english, String german) {
        assertAll(key,
                () -> assertEquals(english, MessageCatalogue.get("en", key)),
                () -> assertEquals(german, MessageCatalogue.get("de", key)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"onboard.roles.speech-consent.title", "onboard.link.dictation", "operator.key.dictation"})
    @DisplayName("keeps no key of the speech role that has no reader")
    void shouldKeepNoUnreadSpeechKey(String key) {
        assertFalse(MessageCatalogue.hasKey("en", key), key);
        assertFalse(MessageCatalogue.hasKey("de", key), key);
    }

    @Test
    @DisplayName("formats the allowed methods, the action and where the audio goes")
    void shouldFormatSpeechTexts() {
        // Prefixed, so the name is never `none`, the select key for a provider not named.
        var provider = "speech-" + Generators.letterStrings(3, 12).next();
        var model = Generators.letterStrings(3, 12).next();
        assertAll(
                () -> assertEquals("Off", MessageCatalogue.format("en", "onboard.roles.speech.allowed",
                        Map.of("count", 0, "methods", ""))),
                () -> assertEquals("browser, local model", MessageCatalogue.format("en",
                        "onboard.roles.speech.allowed", Map.of("count", 2, "methods", "browser, local model"))),
                () -> assertEquals("Allow no method", MessageCatalogue.format("en", "onboard.roles.speech.action",
                        Map.of("count", 0))),
                () -> assertEquals("Allow 1 method", MessageCatalogue.format("en", "onboard.roles.speech.action",
                        Map.of("count", 1))),
                () -> assertEquals("Erlaube 2 Methoden", MessageCatalogue.format("de",
                        "onboard.roles.speech.action", Map.of("count", 2))),
                () -> assertEquals("To " + provider + ".", MessageCatalogue.format("en", "common.transcribe.where",
                        Map.of("method", "provider", "provider", provider))),
                () -> assertEquals("An den Provider, den du w\u00e4hlst, mit seinem Token.",
                        MessageCatalogue.format("de", "common.transcribe.where",
                                Map.of("method", "provider", "provider", "none"))),
                () -> assertEquals("lokales Modell", MessageCatalogue.format("de", "common.transcribe.method_short",
                        Map.of("method", "local"))),
                () -> assertEquals(model + " found", MessageCatalogue.format("en",
                        "onboard.roles.speech.model_found", Map.of("model", model))));
    }
}
