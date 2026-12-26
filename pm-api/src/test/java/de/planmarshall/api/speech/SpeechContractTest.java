/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.speech;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.resource.ApiErrorCode;

/**
 * The contract of the speech role (PM-WF-24): the methods of the machine's answer in every
 * availability, the exits of its check and its provider, the transcription's request and answer, and its two error codes, each with the
 * literal names of the wire.
 */
@DisplayName("Speech role contract")
@EnableGeneratorController
class SpeechContractTest {

    private static byte[] recording() {
        var bytes = new byte[Generators.integers(16, 64).next()];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = Generators.integers(-128, 127).next().byteValue();
        }
        return bytes;
    }

    @Nested
    @DisplayName("SpeechMethod")
    class MethodTests {

        @ParameterizedTest
        @CsvSource({
                "BROWSER, browser, TRANSCRIBE_BROWSER, false",
                "LOCAL, local, SCAN_SPEECH_MODEL, true",
                "PROVIDER, provider, TRANSCRIBE_PROVIDER, true"})
        @DisplayName("carries its wire name, its consent kind and whether the runtime transcribes it")
        void shouldCarryWireNameAndConsent(SpeechMethod method, String wire, ConsentKind consent,
                                           boolean transcribedByRuntime) {
            assertAll(
                    () -> assertEquals(wire, method.wireValue()),
                    () -> assertEquals(consent, method.consentKind()),
                    () -> assertEquals(transcribedByRuntime, method.transcribedByRuntime()),
                    () -> assertEquals(method, SpeechMethod.fromWire(wire)));
        }

        @Test
        @DisplayName("reads a name it does not know as no method")
        void shouldReadUnknownAsNull() {
            assertNull(SpeechMethod.fromWire(Generators.letterStrings(12, 20).next()));
            assertNull(SpeechMethod.fromWire(null));
        }

        @ParameterizedTest
        @EnumSource(SpeechMethod.class)
        @DisplayName("is found by the kind of its consent, which names no method beside it")
        void shouldBeFoundByItsConsent(SpeechMethod method) {
            var kind = switch (method) {
                case BROWSER -> "transcribe_browser";
                case LOCAL -> "scan_speech_model";
                case PROVIDER -> "transcribe_provider";
            };

            assertEquals(method, SpeechMethod.ofConsent(kind));
        }

        @Test
        @DisplayName("is none for the kind of another consent")
        void shouldFindNoMethodForAnotherConsent() {
            assertNull(SpeechMethod.ofConsent(Generators.letterStrings(12, 20).next()));
            assertNull(SpeechMethod.ofConsent(null));
        }
    }

    @Nested
    @DisplayName("SpeechCheckOutcome")
    class CheckOutcomeTests {

        @ParameterizedTest
        @EnumSource(SpeechCheckOutcome.class)
        @DisplayName("carries the name of its exit and, but for a check that passed, the text of its reason")
        void shouldCarryWireNameAndReason(SpeechCheckOutcome outcome) {
            var wire = switch (outcome) {
                case FOUND -> "found";
                case NOT_FOUND -> "not_found";
                case CHECK_FAILED -> "check_failed";
                case CANCELLED -> "cancelled";
            };
            var reasonKey = switch (outcome) {
                case FOUND -> null;
                case NOT_FOUND -> "onboard.roles.speech.model_missing";
                case CHECK_FAILED -> "onboard.roles.speech.sample_failed";
                case CANCELLED -> "onboard.roles.speech.check_cancelled";
            };

            assertAll(
                    () -> assertEquals(wire, outcome.wireValue()),
                    () -> assertEquals(outcome, SpeechCheckOutcome.fromWire(wire)),
                    () -> assertEquals(reasonKey, outcome.reasonKey()));
        }

        @Test
        @DisplayName("reads an exit it does not know as none")
        void shouldReadUnknownAsNull() {
            assertNull(SpeechCheckOutcome.fromWire(Generators.letterStrings(12, 20).next()));
        }
    }

    @Nested
    @DisplayName("SpeechProvider")
    class ProviderTests {

        private final Map<String, Object> members = new HashMap<>(Map.of(
                "provider_id", Generators.letterStrings(3, 12).next().toLowerCase(Locale.ROOT),
                "base_url", "https://" + Generators.letterStrings(3, 12).next().toLowerCase(Locale.ROOT) + ".example",
                "model_id", Generators.letterStrings(3, 12).next(),
                "credential_key", Generators.letterStrings(3, 12).next().toLowerCase(Locale.ROOT)));

        @Test
        @DisplayName("carries the four members of the machine's configuration by their names")
        void shouldRoundTrip() {
            assertEquals(members, SpeechProvider.fromMap(members).toMap());
        }

        @ParameterizedTest
        @EnumSource(SpeechProvider.Field.class)
        @DisplayName("is none where a member is missing")
        void shouldBeNoneWithoutAMember(SpeechProvider.Field field) {
            members.remove(field.wireValue());

            assertNull(SpeechProvider.fromMap(members));
        }

        @ParameterizedTest
        @CsvSource({
                "PROVIDER_ID, OpenAI", "PROVIDER_ID, 1ai",
                "BASE_URL, http://api.example", "BASE_URL, https://api.example/v1", "BASE_URL, https://u@api.example",
                "BASE_URL, https://api.example?x=1", "BASE_URL, https://api.example#x", "BASE_URL, https://a b",
                "BASE_URL, api.example", "BASE_URL, https://a..b.example", "BASE_URL, https://-a.example",
                "BASE_URL, https://a-.example", "BASE_URL, https://api.1example", "BASE_URL, https://1.2.3",
                "BASE_URL, https://256.1.1.1", "BASE_URL, https://.example",
                "MODEL_ID, ' '",
                "CREDENTIAL_KEY, ai", "CREDENTIAL_KEY, -openai", "CREDENTIAL_KEY, Open_AI"})
        @DisplayName("is none where a member has a value the engine does not record")
        void shouldRefuseAValueTheEngineRefuses(SpeechProvider.Field field, String value) {
            members.put(field.wireValue(), value);

            assertAll(
                    () -> assertFalse(field.accepts(value)),
                    () -> assertNull(SpeechProvider.fromMap(members)));
        }

        @ParameterizedTest
        @ValueSource(strings = {"https://localhost", "https://127.0.0.1:8080", "https://[::1]", "https://a-b.example/",
                "https://api.example."})
        @DisplayName("takes each form of a host the web app takes too")
        void shouldTakeEachFormOfAHost(String address) {
            assertTrue(SpeechProvider.Field.BASE_URL.accepts(address));
        }

        @Test
        @DisplayName("takes an address with a closing slash")
        void shouldTakeAClosingSlash() {
            assertTrue(SpeechProvider.Field.BASE_URL.accepts(members.get("base_url") + "/"));
        }
    }

    @Nested
    @DisplayName("SpeechUnavailableReason")
    class ReasonTests {

        @ParameterizedTest
        @CsvSource({
                "CONSENT_MISSING, consent_missing",
                "MODEL_NOT_FOUND, model_not_found",
                "MODEL_CHECK_FAILED, model_check_failed",
                "CREDENTIAL_MISSING, credential_missing",
                "LOCAL_TRANSCRIPTION_UNAVAILABLE, local_transcription_unavailable"})
        @DisplayName("carries its wire name")
        void shouldCarryWireName(SpeechUnavailableReason reason, String wire) {
            assertEquals(wire, reason.wireValue());
            assertEquals(reason, SpeechUnavailableReason.fromWire(wire));
        }

        @Test
        @DisplayName("reads a reason it does not know as none")
        void shouldReadUnknownAsNull() {
            assertNull(SpeechUnavailableReason.fromWire(Generators.letterStrings(12, 20).next()));
        }
    }

    @Nested
    @DisplayName("SpeechRole in the machine's answer")
    class RoleTests {

        @Test
        @DisplayName("reads every method allowed and available")
        void shouldReadEveryMethodAvailable() throws Exception {
            var name = Generators.letterStrings(4, 16).next();
            var path = "~/models/" + Generators.letterStrings(4, 16).next() + ".bin";
            var provider = Generators.letterStrings(4, 12).next();
            var role = SpeechRole.fromJson("""
                    {"methods":[
                      {"method":"browser","allowed":true,"available":true},
                      {"method":"local","allowed":true,"available":true,
                       "model":{"name":"%s","model_path":"%s","english_only":false}},
                      {"method":"provider","allowed":true,"available":true,"provider_id":"%s"}]}
                    """.formatted(name, path, provider));

            assertAll(
                    () -> assertEquals(3, role.methods().size()),
                    () -> assertEquals(List.of(SpeechMethod.BROWSER, SpeechMethod.LOCAL, SpeechMethod.PROVIDER),
                            role.allowed()),
                    () -> assertEquals(List.of(SpeechMethod.BROWSER, SpeechMethod.LOCAL, SpeechMethod.PROVIDER),
                            role.available()),
                    () -> assertEquals(new LocalSpeechModel(name, path, false),
                            role.method(SpeechMethod.LOCAL).model()),
                    () -> assertEquals(provider, role.method(SpeechMethod.PROVIDER).providerId()),
                    () -> assertNull(role.method(SpeechMethod.BROWSER).reason()));
        }

        @ParameterizedTest
        @CsvSource({
                "browser, consent_missing, CONSENT_MISSING",
                "local, consent_missing, CONSENT_MISSING",
                "local, model_not_found, MODEL_NOT_FOUND",
                "local, model_check_failed, MODEL_CHECK_FAILED",
                "provider, consent_missing, CONSENT_MISSING",
                "provider, credential_missing, CREDENTIAL_MISSING"})
        @DisplayName("reads a method that is allowed and not available with its reason")
        void shouldReadUnavailableMethodWithReason(String method, String wireReason,
                                                   SpeechUnavailableReason reason) throws Exception {
            var role = SpeechRole.fromJson("{\"methods\":[{\"method\":\"" + method
                    + "\",\"allowed\":true,\"available\":false,\"reason\":\"" + wireReason + "\"}]}");

            var state = role.method(SpeechMethod.fromWire(method));

            assertAll(
                    () -> assertTrue(state.allowed()),
                    () -> assertFalse(state.available()),
                    () -> assertEquals(reason, state.reason()),
                    () -> assertTrue(role.available().isEmpty()));
        }

        @Test
        @DisplayName("reads a method the machine does not allow, and a method the answer leaves out, as off")
        void shouldReadOffMethods() throws Exception {
            var role = SpeechRole.fromJson("{\"methods\":[{\"method\":\"browser\",\"allowed\":false,\"available\":false}]}");

            assertAll(
                    () -> assertFalse(role.method(SpeechMethod.BROWSER).allowed()),
                    () -> assertEquals(SpeechMethodState.off(SpeechMethod.LOCAL), role.method(SpeechMethod.LOCAL)),
                    () -> assertTrue(role.allowed().isEmpty()),
                    () -> assertEquals(SpeechRole.off(), SpeechRole.fromJson("{}")));
        }

        @Test
        @DisplayName("reads a local model that knows English only")
        void shouldReadEnglishOnlyModel() throws Exception {
            var role = SpeechRole.fromJson("""
                    {"methods":[{"method":"local","allowed":true,"available":true,
                      "model":{"name":"%s","model_path":"/%s","english_only":true}}]}
                    """.formatted(Generators.letterStrings(4, 16).next(), Generators.letterStrings(4, 16).next()));

            assertTrue(role.method(SpeechMethod.LOCAL).model().englishOnly());
        }

        @Test
        @DisplayName("reads over a member, a method and a reason it does not know")
        void shouldReadOverUnknownMembers() throws Exception {
            var unknownMember = Generators.letterStrings(8, 16).next();
            var unknownValue = Generators.letterStrings(8, 16).next();
            var model = Generators.letterStrings(1, 12).next();
            var role = SpeechRole.fromJson("{\"" + unknownMember + "\":{\"deep\":[1,2]},\"methods\":["
                    + "{\"method\":\"" + unknownValue + "x\",\"allowed\":true,\"available\":true},"
                    + "{\"method\":\"local\",\"allowed\":true,\"available\":false,\"reason\":\"" + unknownValue
                    + "x\",\"" + unknownMember + "\":7,\"model\":{\"name\":\"" + model + "\",\"" + unknownMember
                    + "\":true}}]}");

            assertAll(
                    () -> assertEquals(1, role.methods().size()),
                    () -> assertEquals(SpeechMethod.LOCAL, role.methods().getFirst().method()),
                    () -> assertNull(role.methods().getFirst().reason()),
                    () -> assertEquals(new LocalSpeechModel(model, null, false), role.methods().getFirst().model()));
        }

        @Test
        @DisplayName("writes every method with the literal names of the wire and reads it back")
        void shouldWriteLiteralWireNames() {
            var name = Generators.letterStrings(3, 12).next();
            var path = "/" + Generators.letterStrings(3, 12).next();
            var provider = Generators.letterStrings(3, 12).next();
            var role = new SpeechRole(List.of(
                    SpeechMethodState.available(SpeechMethod.BROWSER),
                    new SpeechMethodState(SpeechMethod.LOCAL, true, false, SpeechUnavailableReason.MODEL_NOT_FOUND,
                            new LocalSpeechModel(name, path, true), null),
                    new SpeechMethodState(SpeechMethod.PROVIDER, true, false,
                            SpeechUnavailableReason.CREDENTIAL_MISSING, null, provider)));

            var json = role.toJson();

            assertAll(
                    () -> assertEquals("{\"methods\":["
                            + "{\"method\":\"browser\",\"allowed\":true,\"available\":true},"
                            + "{\"method\":\"local\",\"allowed\":true,\"available\":false,\"reason\":\"model_not_found\","
                            + "\"model\":{\"name\":\"" + name + "\",\"model_path\":\"" + path
                            + "\",\"english_only\":true}},"
                            + "{\"method\":\"provider\",\"allowed\":true,\"available\":false,"
                            + "\"reason\":\"credential_missing\",\"provider_id\":\"" + provider + "\"}]}", json),
                    () -> assertEquals(role, SpeechRole.fromJson(json)));
        }

        @Test
        @DisplayName("refuses an answer that is no object")
        void shouldRefuseNonObject() {
            assertThrows(JsonFormatException.class, () -> SpeechRole.fromJson("[]"));
        }

        @Test
        @DisplayName("never reports a method as available that is not allowed")
        void shouldNotBeAvailableWithoutAllowed() {
            assertThrows(IllegalArgumentException.class,
                    () -> new SpeechMethodState(SpeechMethod.BROWSER, false, true, null, null, null));
        }
    }

    @Nested
    @DisplayName("Transcription")
    class TranscriptionTests {

        @Test
        @DisplayName("names the route and its parameters")
        void shouldNameRoute() {
            assertAll(
                    () -> assertEquals("/api/v1/transcriptions", MachineApiPaths.TRANSCRIPTIONS),
                    () -> assertEquals("method", MachineApiPaths.TRANSCRIPTION_METHOD_PARAM),
                    () -> assertEquals("project", MachineApiPaths.TRANSCRIPTION_PROJECT_PARAM),
                    () -> assertEquals("language", MachineApiPaths.TRANSCRIPTION_LANGUAGE_PARAM),
                    () -> assertEquals("audio/wav", TranscriptionRequest.MEDIA_TYPE),
                    () -> assertEquals(TranscriptionRequest.MAXIMUM_BYTES, 8 * 1024 * 1024));
        }

        @Test
        @DisplayName("sends the method alone where no project and no language is named")
        void shouldBuildTargetWithMethodOnly() {
            var audio = recording();

            var request = new TranscriptionRequest(SpeechMethod.LOCAL, null, null, audio).toHttpRequest();

            assertAll(
                    () -> assertEquals("POST", request.method()),
                    () -> assertEquals("/api/v1/transcriptions?method=local", request.target()),
                    () -> assertEquals("audio/wav", request.headers().get("Content-Type")),
                    () -> assertArrayEquals(audio, request.body()));
        }

        @Test
        @DisplayName("sends the project and the language as parameters")
        void shouldBuildTargetWithProjectAndLanguage() {
            var audio = recording();
            var first = Generators.letterStrings(2, 8).next();
            var second = Generators.letterStrings(2, 8).next();
            var third = Generators.letterStrings(2, 8).next();

            // A space and a slash in the project, so the target shows both encoded.
            var request = new TranscriptionRequest(SpeechMethod.PROVIDER, first + " " + second + "/" + third, "de",
                    audio).toHttpRequest();

            assertEquals("/api/v1/transcriptions?method=provider&project=" + first + "+" + second + "%2F" + third
                    + "&language=de", request.target());
        }

        @Test
        @DisplayName("never asks the runtime for the browser's own recognition")
        void shouldRefuseBrowserMethod() {
            var audio = recording();

            assertThrows(IllegalArgumentException.class,
                    () -> new TranscriptionRequest(SpeechMethod.BROWSER, null, null, audio));
        }

        @ParameterizedTest
        @ValueSource(strings = {"en", "de", "fr", "ja"})
        @DisplayName("takes a language of two lower-case letters")
        void shouldAcceptIsoLanguage(String language) {
            assertTrue(TranscriptionRequest.isLanguage(language));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "e", "eng", "EN", "e1", "de-DE", "d e", "\u00e4\u00f6"})
        @DisplayName("refuses a language that is not two letters of ISO 639-1")
        void shouldRefuseOtherLanguage(String language) {
            var audio = recording();

            assertAll(
                    () -> assertFalse(TranscriptionRequest.isLanguage(language)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> new TranscriptionRequest(SpeechMethod.LOCAL, null, language, audio)));
        }

        @Test
        @DisplayName("takes a recording of exactly the bound and refuses one byte more")
        void shouldBoundTheRecording() {
            var atBound = new byte[TranscriptionRequest.MAXIMUM_BYTES];
            var above = new byte[TranscriptionRequest.MAXIMUM_BYTES + 1];

            assertAll(
                    () -> assertTrue(TranscriptionRequest.isWithinBound(atBound.length)),
                    () -> assertEquals(atBound.length,
                            new TranscriptionRequest(SpeechMethod.LOCAL, null, null, atBound).audio().length),
                    () -> assertFalse(TranscriptionRequest.isWithinBound(above.length)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> new TranscriptionRequest(SpeechMethod.LOCAL, null, null, above)));
        }

        @Test
        @DisplayName("keeps its own copy of the recording and compares by its bytes")
        void shouldCopyTheRecording() {
            var audio = recording();
            var request = new TranscriptionRequest(SpeechMethod.LOCAL, null, null, audio);
            var same = new TranscriptionRequest(SpeechMethod.LOCAL, null, null, audio.clone());
            var first = audio[0];

            audio[0] = (byte) (first + 1);

            assertAll(
                    () -> assertEquals(first, request.audio()[0]),
                    () -> assertEquals(same, request),
                    () -> assertEquals(same.hashCode(), request.hashCode()),
                    () -> assertTrue(request.toString().contains("audioBytes=" + audio.length)));
        }

        @Test
        @DisplayName("reads the text of an answer, an empty one where nothing was heard")
        void shouldReadAnswer() throws Exception {
            var text = Generators.letterStrings(4, 40).next();

            var heard = TranscriptionResult.fromJson(JsonTree.write(Map.of("text", text, "extra", 1)));
            var nothing = TranscriptionResult.fromJson("{\"text\":\"\"}");

            assertAll(
                    () -> assertEquals(text, heard.text()),
                    () -> assertFalse(heard.nothingHeard()),
                    () -> assertTrue(nothing.nothingHeard()),
                    () -> assertEquals("{\"text\":\"\"}", nothing.toJson()),
                    () -> assertEquals("{\"text\":\"" + text + "\"}", heard.toJson()));
        }

        @Test
        @DisplayName("refuses an answer without a text")
        void shouldRefuseAnswerWithoutText() {
            assertThrows(IOException.class, () -> TranscriptionResult.fromJson("{}"));
            assertThrows(IOException.class, () -> TranscriptionResult.fromJson("7"));
        }

        @Test
        @DisplayName("names the two error codes with their status")
        void shouldNameErrorCodes() {
            assertAll(
                    () -> assertEquals("transcription_not_allowed", ApiErrorCode.TRANSCRIPTION_NOT_ALLOWED.wire()),
                    () -> assertEquals(409, ApiErrorCode.TRANSCRIPTION_NOT_ALLOWED.status()),
                    () -> assertEquals("transcription_failed", ApiErrorCode.TRANSCRIPTION_FAILED.wire()),
                    () -> assertEquals(502, ApiErrorCode.TRANSCRIPTION_FAILED.status()));
        }

        @Test
        @DisplayName("reads and writes a failure with its reason as a message key")
        void shouldCarryFailureReason() throws Exception {
            var failure = TranscriptionFailure.fromJson(
                    "{\"error\":\"transcription_failed\",\"reason\":\"error.transcription_failed.cause\",\"x\":1}");

            assertAll(
                    () -> assertEquals(ApiErrorCode.TRANSCRIPTION_FAILED, failure.code()),
                    () -> assertEquals("error.transcription_failed.cause", failure.reason()),
                    () -> assertEquals("{\"error\":\"transcription_failed\","
                            + "\"reason\":\"error.transcription_failed.cause\"}", failure.toJson()),
                    () -> assertNull(TranscriptionFailure.fromJson("{\"error\":\"transcription_not_allowed\"}")
                            .reason()),
                    () -> assertThrows(IOException.class, () -> TranscriptionFailure.fromJson("{\"error\":\"nope\"}")));
        }
    }
}
