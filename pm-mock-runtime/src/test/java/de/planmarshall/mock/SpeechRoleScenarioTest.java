/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;


import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.onboarding.MachineSettingsRecord;
import de.planmarshall.api.speech.SpeechMethod;
import de.planmarshall.api.speech.SpeechMethodState;
import de.planmarshall.api.speech.SpeechRole;
import de.planmarshall.api.speech.SpeechUnavailableReason;
import de.planmarshall.api.speech.TranscriptionRequest;
import de.planmarshall.api.speech.TranscriptionResult;
import de.planmarshall.mock.runtime.MockTiming;

/**
 * The speech role as the mock plays it (PM-WF-24): the walk of the roles step, the machine's answer
 * that follows it, and the transcription route. Every recording here is a generated tone.
 */
@DisplayName("SpeechRoleScenario")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class SpeechRoleScenarioTest {

    private static final String MODEL = "~/models/ggml-small.bin";
    private static final String MODEL_ENGLISH = "~/models/ggml-small.en.bin";
    private static final String MODEL_BROKEN = "~/models/ggml-broken.bin";
    private static final String PROVIDER_WITH_TOKEN = "openai";
    private static final String PROVIDER_WITHOUT_TOKEN = "groq";
    private static final String REVIEW = "roles.review";
    private static final String RECONFIGURE = "roles.review";
    /** The scenario's key of the roles' later run, which the mock serves as {@link #RECONFIGURE}. */
    private static final String RECONFIGURE_STATE = "roles.review@later";
    private static final String NOT_ALLOWED = "transcription_not_allowed";
    private static final String CHOOSE = "roles.speech";
    private static final String CONSENT = "roles.speech-consent";
    private static final String CHECK = "roles.speech-check";
    private static final String WRITE = "roles.speech-write";
    private static final String YES_REMEMBER = "yes_remember";

    /** The role as the machine names it before a method is allowed: every method, each off. */
    private static final SpeechRole NOTHING_ALLOWED = new SpeechRole(
            Stream.of(SpeechMethod.values()).map(SpeechMethodState::off).toList());

    /** A scheduler that plays every timed move at once and in order, so no test waits on time. */
    private static final class ImmediateScheduler extends ScheduledThreadPoolExecutor {

        ImmediateScheduler() {
            super(1);
        }

        @Override
        public ScheduledFuture<?> schedule(Runnable command, long delay, TimeUnit unit) {
            return super.schedule(command, 0, unit);
        }

        @Override
        public <V> ScheduledFuture<V> schedule(Callable<V> callable, long delay, TimeUnit unit) {
            return super.schedule(callable, 0, unit);
        }

        /** Keeps the moves queued from now on waiting until the latch that is returned is counted down. */
        CountDownLatch hold() {
            var release = new CountDownLatch(1);
            submit(() -> release.await(10, TimeUnit.SECONDS));
            return release;
        }

        /** Returns once every move queued so far, and the one each of them queued, has run. */
        void settle() throws Exception {
            for (int round = 0; round < 3; round++) {
                submit(() -> null).get();
            }
        }
    }

    /** The members of the choice that name a speech provider with a generated model. */
    private static String providerOf(String providerId) {
        return providerOf(providerId, addressOf(providerId), Generators.letterStrings(4, 12).next());
    }

    /** The members of the choice that name a speech provider, its credential key being its id. */
    private static String providerOf(String providerId, String address, String modelId) {
        return "\"provider_id\":\"%s\",\"base_url\":\"%s\",\"model_id\":\"%s\",\"credential_key\":\"%s\""
                .formatted(providerId, address, modelId, providerId);
    }

    /** An answer to a consent: its link, the consent's kind and the revision the frame carried. */
    private static String consentAnswer(String link, Object kind, @Nullable Object revision) {
        return "{\"link\":\"%s\",\"kind\":\"%s\",\"revision\":%s}".formatted(link, kind, revision);
    }

    private static String addressOf(String providerId) {
        return "https://api." + providerId + ".example";
    }

    /** A running mock with the client of its socket. */
    private static final class Session implements AutoCloseable {

        private final ImmediateScheduler scheduler = new ImmediateScheduler();
        private final MockRuntime runtime;
        private final UnixSocketHttpClient client;
        private final String auth;

        Session(String scenario, String state) throws IOException {
            runtime = MockRuntime.start(MockRuntimeConfig.builder()
                    .scenario(scenario)
                    .webPort(0)
                    .timing(MockTiming.ORDERED)
                    .scheduler(scheduler)
                    .build());
            client = new UnixSocketHttpClient(runtime.socketPath());
            auth = "Bearer " + runtime.token();
            runtime.goToState(state);
        }

        static Session onboarding() throws IOException {
            return new Session(StandardScenarios.ONBOARDING, REVIEW);
        }

        HttpResponse send(HttpRequest request) throws IOException {
            return client.send(request.withHeader("Authorization", auth));
        }

        Map<String, Object> json(HttpResponse response) throws IOException {
            return Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(response.body())));
        }

        HttpResponse stepResponse(String body) throws IOException {
            return send(HttpRequest.json("POST", "/api/v1/onboarding/step", body));
        }

        Map<String, Object> step(String body) throws IOException {
            var response = stepResponse(body);
            assertEquals(200, response.status(), response.bodyText());
            return json(response);
        }

        Map<String, Object> link(String link) throws IOException {
            return step("{\"link\":\"" + link + "\"}");
        }

        /** Answers the consent the state asks now, by its kind and revision, as a client does that shows it. */
        Map<String, Object> answer(String link) throws Exception {
            var asked = state();
            return step(consentAnswer(link, asked.get("kind"), asked.get("revision")));
        }

        Map<String, Object> state() throws Exception {
            scheduler.settle();
            return json(send(HttpRequest.get("/api/v1/onboarding/state")));
        }

        /** Opens the walk and chooses the methods; answers the state the choice leads to. */
        Map<String, Object> choose(String methods, String modelPath, String providerId) throws IOException {
            assertEquals(CHOOSE, link("speech").get("state"));
            return step("{\"link\":\"allow\",\"methods\":[" + methods + "],\"model_path\":\"" + modelPath + "\""
                    + (providerId.isEmpty() ? "" : "," + providerOf(providerId)) + "}");
        }

        /** Walks the role with one method and one answer to its consent, back to the overview. */
        void allow(SpeechMethod method, String modelPath, String providerId, String answer) throws Exception {
            assertEquals(CONSENT, choose('"' + method.wireValue() + '"', modelPath, providerId).get("state"));
            answer(answer);
            assertEquals(REVIEW, state().get("state"));
        }

        /** Walks the role with two methods, so that a project has one to narrow away. */
        void allowBrowserAndLocal() throws Exception {
            assertEquals(CONSENT, choose("\"browser\",\"local\"", MODEL, "").get("state"));
            answer(YES_REMEMBER);
            answer(YES_REMEMBER);
            assertEquals(REVIEW, state().get("state"));
        }

        SpeechRole role() throws IOException {
            var machine = json(send(HttpRequest.get("/api/v1/machine")));
            return SpeechRole.fromMap(Objects.requireNonNull(JsonTree.asObject(machine.get("speech"))));
        }

        void withdraw(String kind) throws IOException {
            var settings = MachineSettingsRecord.fromJson(
                    send(HttpRequest.get("/api/v1/machine/settings")).bodyText());
            var consent = settings.consents().stream()
                    .filter(remembered -> remembered.kind().wireValue().equals(kind)).findFirst().orElseThrow();
            var response = send(HttpRequest.delete(
                    MachineApiPaths.consent(Objects.requireNonNull(consent.consentId()))));
            assertEquals(200, response.status(), response.bodyText());
        }

        HttpResponse transcribe(SpeechMethod method, String project, String language, byte[] recording)
                throws IOException {
            return send(new TranscriptionRequest(method, project, language, recording).toHttpRequest());
        }

        /** The entry of the speech methods in the effective configuration, of a project where one is named. */
        Map<String, Object> methods(String project) throws IOException {
            var body = send(HttpRequest.get("/api/v1/config" + (project == null ? "" : "?project=" + project)))
                    .bodyText();
            for (var entry : Objects.requireNonNull(JsonTree.asArray(JsonTree.parse(body)))) {
                var value = JsonTree.asObject(entry);
                if (value != null && "transcribe.methods".equals(value.get("key"))) {
                    return value;
                }
            }
            return Map.of();
        }

        void inject(String body) throws IOException {
            assertEquals(200, client.send(HttpRequest.json("POST", "/mock/inject", body)).status());
        }

        @Override
        public void close() {
            runtime.close();
        }
    }

    /** A tone of a generated pitch as 16-bit PCM in a RIFF WAVE file. */
    private static byte[] tone(int sampleRate, int channels) {
        var pitch = Generators.integers(200, 1200).next();
        var frames = sampleRate / 10;
        var data = new ByteArrayOutputStream();
        for (int frame = 0; frame < frames; frame++) {
            var sample = (short) (Math.sin(2 * Math.PI * pitch * frame / sampleRate) * 12_000);
            for (int channel = 0; channel < channels; channel++) {
                data.write(sample & 0xFF);
                data.write((sample >> 8) & 0xFF);
            }
        }
        return wav(sampleRate, channels, data.toByteArray());
    }

    private static byte[] wav(int sampleRate, int channels, byte[] data) {
        var out = new ByteArrayOutputStream();
        out.writeBytes("RIFF".getBytes(StandardCharsets.US_ASCII));
        little(out, 36 + data.length, 4);
        out.writeBytes("WAVEfmt ".getBytes(StandardCharsets.US_ASCII));
        little(out, 16, 4);
        little(out, 1, 2);
        little(out, channels, 2);
        little(out, sampleRate, 4);
        little(out, sampleRate * channels * 2, 4);
        little(out, channels * 2, 2);
        little(out, 16, 2);
        out.writeBytes("data".getBytes(StandardCharsets.US_ASCII));
        little(out, data.length, 4);
        out.writeBytes(data);
        return out.toByteArray();
    }

    private static void little(ByteArrayOutputStream out, int value, int bytes) {
        for (int i = 0; i < bytes; i++) {
            out.write((value >> (8 * i)) & 0xFF);
        }
    }

    private static byte[] speech() {
        return tone(16_000, 1);
    }

    @SuppressWarnings("unchecked")
    private static List<String> linkIds(Map<String, Object> state) {
        return new ArrayList<>(((Map<String, Object>) state.get("links")).keySet());
    }

    private static void assertRefused(Session session, HttpResponse response, int status, String code)
            throws IOException {
        assertEquals(status, response.status(), response.bodyText());
        assertEquals(code, session.json(response).get("error"));
    }

    @Nested
    @DisplayName("the walk of the roles step")
    class Walk {

        @Test
        @DisplayName("offers the walk from the overview with no method allowed")
        void shouldOfferTheWalkWithNothingAllowed() throws Exception {
            try (var session = Session.onboarding()) {
                var overview = session.state();

                assertTrue(linkIds(overview).contains("speech"), "the overview offers the link of the speech role");
                assertEquals(NOTHING_ALLOWED.toMap(), overview.get("speech"));
                assertEquals(NOTHING_ALLOWED, session.role());
            }
        }

        @Test
        @DisplayName("walks the browser's transcription through choice, consent and record to allowed")
        void shouldWalkTheBrowserMethod() throws Exception {
            try (var session = Session.onboarding()) {
                var consent = session.choose("\"browser\"", "", "");

                assertAll(
                        () -> assertEquals(CONSENT, consent.get("state")),
                        () -> assertEquals("transcribe_browser", consent.get("kind")),
                        () -> assertFalse(consent.containsKey("method"), "the kind names the method"),
                        () -> assertEquals(1, JsonTree.integer(consent, "position")),
                        () -> assertEquals(1, JsonTree.integer(consent, "count")),
                        () -> assertEquals(List.of(YES_REMEMBER, "no"), linkIds(consent)));
                assertEquals(WRITE, session.answer(YES_REMEMBER).get("state"));
                var overview = session.state();
                var browser = session.role().method(SpeechMethod.BROWSER);
                assertAll(
                        () -> assertEquals(REVIEW, overview.get("state")),
                        () -> assertTrue(browser.allowed()),
                        () -> assertTrue(browser.available()),
                        () -> assertEquals(List.of(SpeechMethod.BROWSER), session.role().allowed()),
                        () -> assertEquals(session.role().toMap(), overview.get("speech")));
            }
        }

        @ParameterizedTest(name = "{0}: english only {2}")
        @DisplayName("goes on from a model the check found to the record and the overview")
        @CsvSource({
                "~/models/ggml-small.bin, whisper.cpp small, false",
                "~/models/ggml-small.en.bin, whisper.cpp small.en, true"})
        void shouldRecordAModelFound(String path, String name, boolean englishOnly) throws Exception {
            try (var session = Session.onboarding()) {
                var consent = session.choose("\"local\"", path, "");

                assertAll(
                        () -> assertEquals(CONSENT, consent.get("state")),
                        () -> assertEquals("scan_speech_model", consent.get("kind")),
                        () -> assertEquals(List.of("yes", YES_REMEMBER, "no"), linkIds(consent)));
                var check = session.answer("yes");
                assertEquals(CHECK, check.get("state"));
                var checked = Objects.requireNonNull(JsonTree.asObject(check.get("check")));
                assertAll(
                        () -> assertEquals("found", checked.get("outcome")),
                        () -> assertEquals(name, checked.get("model")),
                        () -> assertEquals(englishOnly, checked.get("english_only")));
                assertEquals(REVIEW, session.state().get("state"));
                var local = session.role().method(SpeechMethod.LOCAL);
                var model = Objects.requireNonNull(local.model());
                assertAll(
                        () -> assertTrue(local.allowed()),
                        () -> assertTrue(local.available()),
                        () -> assertNull(local.reason()),
                        () -> assertEquals(path, model.modelPath()),
                        () -> assertEquals(name, model.name()),
                        () -> assertEquals(englishOnly, model.englishOnly()));
            }
        }

        @ParameterizedTest(name = "{1}")
        @DisplayName("returns from a check that did not pass to the methods with its reason and allows nothing")
        @CsvSource(nullValues = "-", value = {
                "-, not_found",
                "~/models/ggml-broken.bin, check_failed",
                "~/models/ggml-cancelled.bin, cancelled"})
        void shouldReturnToTheMethodsFromAFailedCheck(String fixture, String outcome) throws Exception {
            // A path no fixture names is input; the paths of the fixtures are the cases.
            var path = fixture != null ? fixture : "~/models/" + Generators.letterStrings(6, 12).next() + ".bin";
            try (var session = Session.onboarding()) {
                session.choose("\"browser\",\"local\"", path, "");
                session.answer(YES_REMEMBER);
                assertEquals(CHECK, session.answer("yes").get("state"));

                var returned = session.state();

                assertEquals(CHOOSE, returned.get("state"));
                var check = Objects.requireNonNull(JsonTree.asObject(returned.get("check")), "the reason is shown");
                assertAll(
                        () -> assertEquals(outcome, check.get("outcome")),
                        () -> assertEquals(path, check.get("model_path")),
                        () -> assertEquals(NOTHING_ALLOWED, session.role(), "nothing is recorded"));
                assertEquals(REVIEW, session.link("back").get("state"));
                assertFalse(session.link("speech").containsKey("check"), "a walk opened again starts without a check");
            }
        }

        @Test
        @DisplayName("keeps the model in use when the check of another one does not pass")
        void shouldKeepTheModelInUseAfterAFailedCheck() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                var recorded = session.role();

                assertEquals(CHECK, session.choose("\"local\"", MODEL_BROKEN, "").get("state"));

                var returned = session.state();
                assertAll(
                        () -> assertEquals(CHOOSE, returned.get("state")),
                        () -> assertEquals(MODEL, returned.get("model_path")),
                        () -> assertEquals(recorded, session.role()),
                        () -> assertTrue(recorded.method(SpeechMethod.LOCAL).available()));
            }
        }

        @Test
        @DisplayName("records a model checked already without checking it again")
        void shouldNotCheckACheckedModelAgain() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);

                assertEquals(WRITE, session.choose("\"local\"", MODEL, "").get("state"));

                assertEquals(REVIEW, session.state().get("state"));
                assertTrue(session.role().method(SpeechMethod.LOCAL).available());
            }
        }

        @Test
        @DisplayName("checks a recorded model again that cannot be used now, and takes it back into use once found")
        void shouldCheckAnUnavailableModelAgain() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                session.inject("{\"speech_local\":\"model_check_failed\"}");
                assertFalse(session.role().method(SpeechMethod.LOCAL).available());

                assertEquals(CHECK, session.choose("\"local\"", MODEL, "").get("state"));

                assertEquals(REVIEW, session.state().get("state"));
                assertTrue(session.role().method(SpeechMethod.LOCAL).available());
            }
        }

        @Test
        @DisplayName("keeps a reason injected while the check runs: that check was made before it")
        void shouldKeepAReasonInjectedDuringTheCheck() throws Exception {
            try (var session = Session.onboarding()) {
                session.choose("\"local\"", MODEL, "");
                var asked = session.state();
                var checking = session.scheduler.hold();
                assertEquals(CHECK, session.step(consentAnswer(YES_REMEMBER, asked.get("kind"), asked.get("revision")))
                        .get("state"));

                session.inject("{\"speech_local\":\"model_check_failed\"}");
                checking.countDown();

                assertEquals(REVIEW, session.state().get("state"));
                assertFalse(session.role().method(SpeechMethod.LOCAL).available());
            }
        }

        @Test
        @DisplayName("announces the return to the methods, so a client that shows the check reads the state again")
        void shouldAnnounceTheReturnToTheMethods() throws Exception {
            try (var session = Session.onboarding();
                 var exchange = session.client.open(HttpRequest.get("/api/v1/events")
                         .withHeader("Authorization", session.auth))) {
                var events = exchange.events();
                session.choose("\"local\"", MODEL_BROKEN, "");

                session.answer("yes");

                var event = events.next();
                assertNotNull(event);
                var data = JsonTree.asObject(JsonTree.parse(event.data()));
                assertAll(
                        () -> assertEquals("state.entered", event.event()),
                        () -> assertEquals("roles", JsonTree.string(data, "node_id")),
                        () -> assertEquals(CHOOSE, JsonTree.string(data, "state_id")));
            }
        }

        @ParameterizedTest(name = "{0}: available {1}")
        @DisplayName("walks a speech provider through choice, consent and record, with and without its token")
        @CsvSource(nullValues = "-", value = {"openai, true, -", "groq, false, credential_missing"})
        void shouldWalkTheProvider(String providerId, boolean available, String reason) throws Exception {
            try (var session = Session.onboarding()) {
                var consent = session.choose("\"provider\"", "", providerId);

                assertAll(
                        () -> assertEquals(CONSENT, consent.get("state")),
                        () -> assertEquals("transcribe_provider", consent.get("kind")),
                        () -> assertEquals(providerId, consent.get("provider_id")),
                        () -> assertEquals(addressOf(providerId), consent.get("base_url")),
                        () -> assertFalse(consent.containsKey("credential_key"), "a consent names no credential"),
                        () -> assertEquals(List.of(YES_REMEMBER, "no"), linkIds(consent)));
                assertEquals(WRITE, session.answer(YES_REMEMBER).get("state"));
                assertEquals(REVIEW, session.state().get("state"));
                var provider = session.role().method(SpeechMethod.PROVIDER);
                assertAll(
                        () -> assertTrue(provider.allowed()),
                        () -> assertEquals(available, provider.available()),
                        () -> assertEquals(reason == null ? null : SpeechUnavailableReason.fromWire(reason),
                                provider.reason()),
                        () -> assertEquals(providerId, provider.providerId()));
            }
        }

        @Test
        @DisplayName("asks one consent per chosen method, in turn, and records only the methods agreed to")
        void shouldAskOneConsentPerMethodInTurn() throws Exception {
            try (var session = Session.onboarding()) {
                var first = session.choose("\"browser\",\"local\",\"provider\"", MODEL, PROVIDER_WITH_TOKEN);
                var second = session.answer(YES_REMEMBER);
                var third = session.answer("no");
                var written = session.answer(YES_REMEMBER);

                assertAll(
                        () -> assertEquals("transcribe_browser", first.get("kind")),
                        () -> assertEquals(1, JsonTree.integer(first, "position")),
                        () -> assertEquals(3, JsonTree.integer(first, "count")),
                        () -> assertEquals("scan_speech_model", second.get("kind")),
                        () -> assertEquals(2, JsonTree.integer(second, "position")),
                        () -> assertEquals(3, JsonTree.integer(second, "count")),
                        () -> assertEquals("transcribe_provider", third.get("kind")),
                        () -> assertEquals(3, JsonTree.integer(third, "position")),
                        () -> assertEquals(WRITE, written.get("state")));
                assertEquals(REVIEW, session.state().get("state"));
                assertEquals(List.of(SpeechMethod.BROWSER, SpeechMethod.PROVIDER), session.role().allowed());
            }
        }

        @Test
        @DisplayName("passes a remembered consent without a question and takes an unchosen method out of use")
        void shouldPassARememberedConsent() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.BROWSER, "", "", YES_REMEMBER);

                var consent = session.choose("\"browser\",\"provider\"", "", PROVIDER_WITH_TOKEN);
                assertAll(
                        () -> assertEquals("transcribe_provider", consent.get("kind")),
                        () -> assertEquals(1, JsonTree.integer(consent, "count")));
                session.answer(YES_REMEMBER);
                assertEquals(REVIEW, session.state().get("state"));
                assertEquals(List.of(SpeechMethod.BROWSER, SpeechMethod.PROVIDER), session.role().allowed());

                assertEquals(WRITE, session.choose("\"provider\"", "", PROVIDER_WITH_TOKEN).get("state"));
                assertEquals(REVIEW, session.state().get("state"));
                assertEquals(List.of(SpeechMethod.PROVIDER), session.role().allowed());
            }
        }

        @Test
        @DisplayName("leaves a method not allowed whose consent is refused")
        void shouldLeaveARefusedMethodOff() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.BROWSER, "", "", "no");

                assertEquals(NOTHING_ALLOWED, session.role());
            }
        }

        @Test
        @DisplayName("refuses the answer yes at a consent that can only be remembered, naming the code")
        void shouldRefuseYesWhereOnlyRememberingIsOffered() throws Exception {
            try (var session = Session.onboarding()) {
                var consent = session.choose("\"browser\"", "", "");

                var refused = session.stepResponse(
                        consentAnswer("yes", "transcribe_browser", consent.get("revision")));

                assertEquals(409, refused.status());
                assertEquals("act_not_available", session.json(refused).get("error"));
                assertEquals(CONSENT, session.state().get("state"));
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("refuses a choice the role cannot record")
        @MethodSource("de.planmarshall.mock.SpeechRoleScenarioTest#unrecordableChoices")
        void shouldRefuseAChoiceItCannotRecord(String label, String body) throws Exception {
            try (var session = Session.onboarding()) {
                session.link("speech");

                var refused = session.stepResponse(body);

                assertEquals(400, refused.status(), label);
                assertEquals("invalid_arguments", session.json(refused).get("error"));
                assertEquals(CHOOSE, session.state().get("state"));
            }
        }

        @Test
        @DisplayName("returns from the choice to the overview and names no provider before one is recorded")
        void shouldReturnFromTheChoice() throws Exception {
            try (var session = Session.onboarding()) {
                var choice = session.link("speech");

                assertAll(
                        () -> assertFalse(choice.containsKey("provider_id")),
                        () -> assertFalse(choice.containsKey("check")),
                        () -> assertFalse(choice.containsKey("runtime"), "the fixture is the mock's own"));
                assertEquals(REVIEW, session.link("back").get("state"));
            }
        }

        @Test
        @DisplayName("names the recorded provider with its address, model and credential key at the next choice")
        void shouldNameTheRecordedProvider() throws Exception {
            try (var session = Session.onboarding()) {
                var model = Generators.letterStrings(4, 12).next();
                session.link("speech");
                session.step("{\"link\":\"allow\",\"methods\":[\"provider\"],"
                        + providerOf(PROVIDER_WITH_TOKEN, addressOf(PROVIDER_WITH_TOKEN), model) + "}");
                session.answer(YES_REMEMBER);
                assertEquals(REVIEW, session.state().get("state"));

                var choice = session.link("speech");

                assertAll(
                        () -> assertEquals(PROVIDER_WITH_TOKEN, choice.get("provider_id")),
                        () -> assertEquals(addressOf(PROVIDER_WITH_TOKEN), choice.get("base_url")),
                        () -> assertEquals(model, choice.get("model_id")),
                        () -> assertEquals(PROVIDER_WITH_TOKEN, choice.get("credential_key")));
            }
        }

        @Test
        @DisplayName("asks the consent again for another address of the same provider")
        void shouldAskAgainForAnotherAddress() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.PROVIDER, "", PROVIDER_WITH_TOKEN, YES_REMEMBER);
                session.link("speech");
                var moved = providerOf(PROVIDER_WITH_TOKEN, addressOf(PROVIDER_WITHOUT_TOKEN),
                        Generators.letterStrings(4, 12).next());

                var asked = session.step("{\"link\":\"allow\",\"methods\":[\"provider\"]," + moved + "}");

                assertAll(
                        () -> assertEquals(CONSENT, asked.get("state")),
                        () -> assertEquals(addressOf(PROVIDER_WITHOUT_TOKEN), asked.get("base_url")));
            }
        }

        @ParameterizedTest(name = "{0} at {1}")
        @DisplayName("remembers one provider with its address: another one replaces it and takes the recorded one out of use")
        @CsvSource({"openai, https://api.groq.example", "groq, https://api.groq.example"})
        void shouldRememberOneProviderWithItsAddress(String providerId, String address) throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.PROVIDER, "", PROVIDER_WITH_TOKEN, YES_REMEMBER);
                assertTrue(session.role().method(SpeechMethod.PROVIDER).available());
                session.link("speech");
                var other = providerOf(providerId, address, Generators.letterStrings(4, 12).next());
                session.step("{\"link\":\"allow\",\"methods\":[\"local\",\"provider\"],\"model_path\":\"" + MODEL_BROKEN
                        + "\"," + other + "}");
                session.answer(YES_REMEMBER);
                assertEquals(CHECK, session.answer(YES_REMEMBER).get("state"));

                assertEquals(CHOOSE, session.state().get("state"));

                var recorded = session.role().method(SpeechMethod.PROVIDER);
                assertAll(
                        () -> assertTrue(recorded.allowed(), "a failed check records nothing"),
                        () -> assertEquals(PROVIDER_WITH_TOKEN, recorded.providerId()),
                        () -> assertEquals(SpeechUnavailableReason.CONSENT_MISSING, recorded.reason()));
            }
        }

        @Test
        @DisplayName("announces the recorded methods, so a client reads the overview again")
        void shouldAnnounceTheRecordedMethods() throws Exception {
            try (var session = Session.onboarding();
                 var exchange = session.client.open(HttpRequest.get("/api/v1/events")
                         .withHeader("Authorization", session.auth))) {
                var events = exchange.events();
                session.choose("\"browser\"", "", "");

                session.answer(YES_REMEMBER);

                var remembered = events.next();
                assertNotNull(remembered);
                var consent = JsonTree.asObject(JsonTree.parse(remembered.data()));
                var event = events.next();
                assertNotNull(event);
                var data = JsonTree.asObject(JsonTree.parse(event.data()));
                assertAll(
                        () -> assertEquals("settings.changed", remembered.event()),
                        () -> assertEquals("machine", JsonTree.string(consent, "level")),
                        () -> assertEquals(List.of("consent:transcribe_browser"), consent.get("keys")),
                        () -> assertEquals("state.entered", event.event()),
                        () -> assertEquals("roles", JsonTree.string(data, "node_id")),
                        () -> assertEquals(REVIEW, JsonTree.string(data, "state_id")));
            }
        }

        @Test
        @DisplayName("takes an answer only for the consent it names, so a client that shows an earlier frame answers nothing")
        void shouldTakeAnAnswerOnlyForTheConsentItNames() throws Exception {
            try (var session = Session.onboarding()) {
                var first = session.choose("\"browser\",\"provider\"", "", PROVIDER_WITH_TOKEN);
                var answer = consentAnswer(YES_REMEMBER, "transcribe_browser", first.get("revision"));
                session.step(answer);

                var late = session.stepResponse(answer);

                assertEquals(409, late.status(), late.bodyText());
                var refusal = session.json(late);
                assertAll(
                        () -> assertEquals("act_not_available", refusal.get("error")),
                        () -> assertEquals("the consent transcribe_browser is no longer asked",
                                refusal.get("message")),
                        () -> assertEquals("transcribe_provider", session.state().get("kind")),
                        () -> assertEquals(NOTHING_ALLOWED, session.role()));
            }
        }

        @Test
        @DisplayName("refuses an answer to an older revision of a consent, so no address is allowed that was not seen")
        void shouldRefuseAnAnswerToAnOlderRevision() throws Exception {
            try (var session = Session.onboarding()) {
                var seen = session.choose("\"provider\"", "", PROVIDER_WITH_TOKEN);
                session.runtime.goToState(REVIEW);
                var asked = session.choose("\"provider\"", "", PROVIDER_WITHOUT_TOKEN);

                var late = session.stepResponse(consentAnswer(YES_REMEMBER, "transcribe_provider", seen.get("revision")));

                assertRefused(session, late, 409, "conflict");
                var state = session.state();
                assertAll(
                        () -> assertEquals(addressOf(PROVIDER_WITH_TOKEN), seen.get("base_url")),
                        () -> assertEquals(CONSENT, state.get("state")),
                        () -> assertEquals(addressOf(PROVIDER_WITHOUT_TOKEN), state.get("base_url")),
                        () -> assertEquals(asked.get("revision"), state.get("revision"), "a read asks nothing anew"),
                        () -> assertEquals(NOTHING_ALLOWED, session.role()));
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("refuses an answer that does not name the consent it is given to")
        @ValueSource(strings = {"{\"link\":\"yes_remember\"}", "{\"link\":\"yes_remember\",\"kind\":7}",
                "{\"link\":\"yes_remember\",\"kind\":\"transcribe_browser\"}",
                "{\"link\":\"yes_remember\",\"kind\":\"transcribe_browser\",\"revision\":\"first\"}",
                "{\"link\":\"yes_remember\",\"kind\":\"transcribe_browser\",\"revision\":1.5}"})
        void shouldRefuseAnAnswerWithoutItsConsent(String unnamed) throws Exception {
            try (var session = Session.onboarding()) {
                session.choose("\"browser\"", "", "");

                var response = session.stepResponse(unnamed);

                assertRefused(session, response, 400, "invalid_arguments");
                assertEquals("transcribe_browser", session.state().get("kind"));
                assertEquals(NOTHING_ALLOWED, session.role());
            }
        }

        @Test
        @DisplayName("refuses an answer the consent does not know instead of taking the first one")
        void shouldRefuseAnUnknownAnswer() throws Exception {
            try (var session = Session.onboarding()) {
                var consent = session.choose("\"local\"", MODEL, "");
                var unknown = Generators.letterStrings(9, 12).next();

                var response = session.stepResponse(
                        consentAnswer(unknown, "scan_speech_model", consent.get("revision")));

                assertRefused(session, response, 409, "act_not_available");
                assertEquals(CONSENT, session.state().get("state"));
                assertEquals(NOTHING_ALLOWED, session.role());
            }
        }

        @ParameterizedTest(name = "methods: {0}")
        @DisplayName("refuses methods that are no list and leaves the allowed ones as they are")
        @ValueSource(strings = {"\"browser\"", "null", "{}"})
        void shouldRefuseMethodsThatAreNoList(String methods) throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.BROWSER, "", "", YES_REMEMBER);
                session.link("speech");

                var response = session.stepResponse("{\"link\":\"allow\",\"methods\":" + methods + "}");

                assertRefused(session, response, 400, "invalid_arguments");
                assertEquals(List.of(SpeechMethod.BROWSER), session.role().allowed());
            }
        }

        @Test
        @DisplayName("looks for no new model when the remembered consent was withdrawn during the walk")
        void shouldNotScanAfterTheConsentWasWithdrawn() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                session.choose("\"local\",\"browser\"", MODEL_ENGLISH, "");
                session.withdraw("scan_speech_model");

                session.answer(YES_REMEMBER);

                assertEquals(List.of(SpeechMethod.BROWSER), session.role().allowed());
            }
        }

        @Test
        @DisplayName("keeps the model checked already when the consent was withdrawn during the walk")
        void shouldKeepTheCheckedModelAfterTheConsentWasWithdrawn() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                session.choose("\"local\",\"browser\"", MODEL, "");
                session.withdraw("scan_speech_model");

                session.answer(YES_REMEMBER);

                assertEquals(List.of(SpeechMethod.BROWSER, SpeechMethod.LOCAL), session.role().allowed());
                assertTrue(session.role().method(SpeechMethod.LOCAL).available());
            }
        }

        @Test
        @DisplayName("allows and remembers through the links' own addresses as through the step route")
        void shouldWalkThroughTheLinksOwnAddresses() throws Exception {
            try (var session = Session.onboarding()) {
                session.link("speech");

                var consent = session.send(HttpRequest.json("POST", "/api/v1/onboarding/roles/speech-allow",
                        "{\"methods\":[\"browser\"]}"));
                var recorded = session.send(HttpRequest.json("POST", "/api/v1/onboarding/roles/speech-remember",
                        consentAnswer(YES_REMEMBER, "transcribe_browser", session.json(consent).get("revision"))));

                assertAll(
                        () -> assertEquals(200, consent.status(), consent.bodyText()),
                        // A link's own address answers the state's representation, its facts beneath it.
                        () -> assertEquals("transcribe_browser", Objects.requireNonNull(
                                JsonTree.asObject(session.json(consent).get("facts"))).get("kind")),
                        () -> assertEquals(200, recorded.status(), recorded.bodyText()),
                        () -> assertEquals(List.of(SpeechMethod.BROWSER), session.role().allowed()),
                        () -> assertTrue(session.role().method(SpeechMethod.BROWSER).available()));
            }
        }

        @Test
        @DisplayName("returns where the scenario says when a state of the walk was entered without its link")
        void shouldFollowTheScenarioWithoutAnOpenedWalk() throws Exception {
            try (var back = new Session(StandardScenarios.FULLY_ONBOARDED, CHOOSE);
                 var allow = new Session(StandardScenarios.FULLY_ONBOARDED, CHOOSE)) {
                var left = back.link("back");
                allow.step("{\"link\":\"allow\",\"methods\":[\"browser\"]}");
                allow.answer(YES_REMEMBER);

                assertEquals(RECONFIGURE, left.get("state"));
                assertEquals(RECONFIGURE, allow.state().get("state"));
                assertEquals(List.of(SpeechMethod.BROWSER), allow.role().allowed());
            }
        }

        @Test
        @DisplayName("keeps a Change run opened from the result open through the walk")
        void shouldKeepTheChangeRunOpenThroughTheWalk() throws Exception {
            try (var session = new Session(StandardScenarios.ONBOARDING, "auto.result")) {
                assertEquals(RECONFIGURE, session.link("change:roles").get("state"));

                var opened = session.link("speech");
                var left = session.link("back");
                var ended = session.link("set");

                assertEquals(CHOOSE, opened.get("state"));
                assertEquals(RECONFIGURE, left.get("state"));
                assertEquals("auto.result", ended.get("state"));
            }
        }

        @Test
        @DisplayName("returns to the settings' roles run when the walk was opened from there")
        void shouldReturnToWhereTheWalkCameFrom() throws Exception {
            try (var session = new Session(StandardScenarios.FULLY_ONBOARDED, RECONFIGURE_STATE)) {
                assertEquals(CONSENT, session.choose("\"browser\"", "", "").get("state"));
                session.answer(YES_REMEMBER);

                assertEquals(RECONFIGURE, session.state().get("state"));
                assertEquals(List.of(SpeechMethod.BROWSER), session.role().allowed());
            }
        }
    }

    static Stream<Arguments> unrecordableChoices() {
        var unknown = Generators.letterStrings(9, 12).next();
        var provider = providerOf(PROVIDER_WITH_TOKEN);
        return Stream.of(
                Arguments.of("an unknown method", "{\"link\":\"allow\",\"methods\":[\"" + unknown + "\"]}"),
                Arguments.of("a local model without its file", "{\"link\":\"allow\",\"methods\":[\"local\"]}"),
                Arguments.of("a provider by its id alone",
                        "{\"link\":\"allow\",\"methods\":[\"provider\"],\"provider_id\":\"openai\"}"),
                Arguments.of("a provider without https",
                        "{\"link\":\"allow\",\"methods\":[\"provider\"]," + provider.replace("https:", "http:") + "}"),
                Arguments.of("a provider without a model",
                        "{\"link\":\"allow\",\"methods\":[\"provider\"]," + providerOf(PROVIDER_WITH_TOKEN,
                                addressOf(PROVIDER_WITH_TOKEN), " ") + "}"));
    }

    @Nested
    @DisplayName("the consents once given")
    class Consents {

        @ParameterizedTest(name = "{0} withdrawn takes {1} out of use")
        @DisplayName("takes a method out of use at once when its consent is withdrawn")
        @CsvSource({"transcribe_browser, BROWSER", "transcribe_provider, PROVIDER"})
        void shouldTakeTheMethodOutOfUse(String kind, SpeechMethod method) throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(method, "", PROVIDER_WITH_TOKEN, YES_REMEMBER);
                assertTrue(session.role().method(method).available());

                session.withdraw(kind);

                var state = session.role().method(method);
                assertAll(
                        () -> assertTrue(state.allowed(), "the method stays the operator's choice"),
                        () -> assertFalse(state.available()),
                        () -> assertEquals(SpeechUnavailableReason.CONSENT_MISSING, state.reason()));
            }
        }

        @Test
        @DisplayName("leaves a checked model in use when the consent to look for it is withdrawn")
        void shouldLeaveACheckedModelInUse() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);

                session.withdraw("scan_speech_model");

                assertTrue(session.role().method(SpeechMethod.LOCAL).available());
                assertEquals(200, session.transcribe(SpeechMethod.LOCAL, null, null, speech()).status());
            }
        }

        @Test
        @DisplayName("lists the remembered speech consents in the machine's settings with the provider")
        void shouldListTheConsentsInTheSettings() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.PROVIDER, "", PROVIDER_WITH_TOKEN, YES_REMEMBER);

                var settings = session.send(HttpRequest.get("/api/v1/machine/settings")).bodyText();

                assertTrue(settings.contains("\"kind\":\"transcribe_provider\""), settings);
                assertTrue(settings.contains("\"provider\":\"openai\""), settings);
            }
        }

        @Test
        @DisplayName("does not remember a consent given for this time only")
        void shouldNotRememberAConsentGivenOnce() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", "yes");

                var settings = session.send(HttpRequest.get("/api/v1/machine/settings")).bodyText();

                assertFalse(settings.contains("scan_speech_model"), settings);
                assertTrue(session.role().method(SpeechMethod.LOCAL).available());
            }
        }
    }

    @Nested
    @DisplayName("the transcription")
    class Transcription {

        /** The refusal names the check that failed, so the order of the checks is what a test reads. */
        private static void assertNotAllowed(Session session, HttpResponse response, String message)
                throws IOException {
            assertEquals(409, response.status(), response.bodyText());
            var body = session.json(response);
            assertEquals(NOT_ALLOWED, body.get("error"));
            assertEquals(message, body.get("message"));
        }

        @Test
        @DisplayName("answers the scripted text for a method the machine allows")
        void shouldAnswerTheScriptedText() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);

                var response = session.transcribe(SpeechMethod.LOCAL, null, "de", speech());

                assertEquals(200, response.status(), response.bodyText());
                assertEquals(new TranscriptionResult("Add a retry to the upload step."),
                        TranscriptionResult.fromJson(response.bodyText()));
            }
        }

        @Test
        @DisplayName("answers an empty text when the control route arms one, once")
        void shouldAnswerAnEmptyTextOnDemand() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                session.inject("{\"transcription\":\"empty\"}");

                var empty = session.transcribe(SpeechMethod.LOCAL, null, null, speech());
                var next = session.transcribe(SpeechMethod.LOCAL, null, null, speech());

                assertTrue(TranscriptionResult.fromJson(empty.bodyText()).nothingHeard());
                assertEquals("Add a retry to the upload step.", TranscriptionResult.fromJson(next.bodyText()).text());
            }
        }

        @Test
        @DisplayName("answers the text the control route names")
        void shouldAnswerAnInjectedText() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.PROVIDER, "", PROVIDER_WITH_TOKEN, YES_REMEMBER);
                var text = Generators.letterStrings(5, 40).next();
                session.inject("{\"transcription\":\"text\",\"text\":\"" + text + "\"}");

                var response = session.transcribe(SpeechMethod.PROVIDER, null, null, speech());

                assertEquals(text, TranscriptionResult.fromJson(response.bodyText()).text());
            }
        }

        @Test
        @DisplayName("answers transcription_failed with its reason when the control route arms the provider's failure")
        void shouldFailOnDemand() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.PROVIDER, "", PROVIDER_WITH_TOKEN, YES_REMEMBER);
                session.inject("{\"transcription\":\"failed\"}");

                var response = session.transcribe(SpeechMethod.PROVIDER, null, null, speech());

                assertRefused(session, response, 502, "transcription_failed");
                assertEquals("error.transcription_failed.cause", session.json(response).get("reason"));
            }
        }

        @Test
        @DisplayName("refuses an armed answer the control route does not know")
        void shouldRefuseAnUnknownArmedAnswer() throws Exception {
            try (var session = Session.onboarding()) {
                var body = "{\"transcription\":\"" + Generators.letterStrings(9, 12).next() + "\"}";

                var response = session.client.send(HttpRequest.json("POST", "/mock/inject", body));

                assertEquals(400, response.status());
            }
        }

        @Test
        @DisplayName("refuses a method the machine does not allow")
        void shouldRefuseAMethodNotAllowed() throws Exception {
            try (var session = Session.onboarding()) {
                var response = session.transcribe(SpeechMethod.LOCAL, null, null, speech());

                assertNotAllowed(session, response, "The machine does not allow the method local");
            }
        }

        @Test
        @DisplayName("refuses a method the project narrows away, and takes it for another project")
        void shouldRefuseAMethodTheProjectNarrowsAway() throws Exception {
            try (var session = Session.onboarding()) {
                session.allowBrowserAndLocal();

                var narrowed = session.transcribe(SpeechMethod.LOCAL, "docs", null, speech());
                var other = session.transcribe(SpeechMethod.LOCAL, Generators.letterStrings(5, 9).next(), null,
                        speech());

                assertNotAllowed(session, narrowed, "The project does not allow the method local");
                assertEquals(200, other.status(), other.bodyText());
            }
        }

        @Test
        @DisplayName("serves the methods in the effective configuration: the project's own, else the machine's")
        void shouldServeTheMethodsInTheConfiguration() throws Exception {
            try (var session = Session.onboarding()) {
                assertEquals(List.of(), session.methods(null).get("value"));
                session.allowBrowserAndLocal();

                var machine = session.methods(null);
                var project = session.methods("docs");
                var other = session.methods(Generators.letterStrings(5, 9).next());

                assertAll(
                        () -> assertEquals(List.of("browser", "local"), machine.get("value")),
                        () -> assertEquals("machine", machine.get("origin")),
                        () -> assertEquals(List.of("browser"), project.get("value")),
                        () -> assertEquals("project", project.get("origin")),
                        () -> assertEquals(List.of("browser", "local"), other.get("value")),
                        () -> assertEquals("machine", other.get("origin")));
            }
        }

        @Test
        @DisplayName("refuses by the value the configuration serves, also one written after the start")
        void shouldRefuseByTheServedValue() throws Exception {
            var project = Generators.letterStrings(5, 9).next();
            var path = "/api/v1/config/project/transcribe.methods?project=" + project;
            try (var session = Session.onboarding()) {
                session.allowBrowserAndLocal();

                var written = session.send(HttpRequest.json("PUT", path, "{\"value\":[\"browser\"],\"revision\":0}"));
                assertEquals(200, written.status(), written.bodyText());
                assertEquals(List.of("browser"), session.methods(project).get("value"));
                assertNotAllowed(session, session.transcribe(SpeechMethod.LOCAL, project, null, speech()),
                        "The project does not allow the method local");
            }
        }

        @Test
        @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
        @DisplayName("announces a change of a project's methods, also that the project takes them back")
        void shouldAnnounceAChangeOfAProjectsMethods() throws Exception {
            var path = "/api/v1/config/project/transcribe.methods?project=" + Generators.letterStrings(5, 9).next();
            try (var session = Session.onboarding()) {
                session.allowBrowserAndLocal();
                try (var exchange = session.client.open(HttpRequest.get("/api/v1/events")
                             .withHeader("Authorization", session.auth))) {
                    var events = exchange.events();
                    var written = session.json(session.send(HttpRequest.json("PUT", path,
                            "{\"value\":[\"browser\"],\"revision\":0}")));
                    var put = events.next();
                    session.send(HttpRequest.json("DELETE", path, "{\"revision\":" + written.get("revision") + "}"));
                    var deleted = events.next();

                    for (var event : Arrays.asList(put, deleted)) {
                        assertNotNull(event);
                        var data = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(event.data())));
                        assertAll(
                                () -> assertEquals("settings.changed", event.event()),
                                () -> assertEquals("project", data.get("level")),
                                () -> assertEquals(List.of("transcribe.methods"), data.get("keys")));
                    }
                }
            }
        }

        @Test
        @DisplayName("forgets what was written for a project when it jumps to a state")
        void shouldForgetAWrittenValueOnAJump() throws Exception {
            var project = Generators.letterStrings(5, 9).next();
            try (var session = Session.onboarding()) {
                session.allowBrowserAndLocal();
                session.send(HttpRequest.json("PUT", "/api/v1/config/project/transcribe.methods?project=" + project,
                        "{\"value\":[\"browser\"],\"revision\":0}"));
                assertEquals("project", session.methods(project).get("origin"));

                session.runtime.goToState(REVIEW);

                assertEquals("machine", session.methods(project).get("origin"));
            }
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"[\"provider\"]", "[\"local\",\"provider\"]", "[\"local\",\"local\"]", "[]", "\"local\"", "null"})
        @DisplayName("takes from a project only a subset of what the machine allows")
        void shouldRefuseAProjectThatWidensTheMethods(String value) throws Exception {
            var project = Generators.letterStrings(5, 9).next();
            try (var session = Session.onboarding()) {
                session.allowBrowserAndLocal();

                var written = session.send(HttpRequest.json("PUT",
                        "/api/v1/config/project/transcribe.methods?project=" + project,
                        "{\"value\":" + value + ",\"revision\":0}"));

                assertAll(
                        () -> assertEquals(400, written.status(), written.bodyText()),
                        () -> assertEquals("invalid_arguments", session.json(written).get("error")),
                        () -> assertEquals("machine", session.methods(project).get("origin")));
            }
        }

        @Test
        @DisplayName("refuses a provider whose consent was withdrawn")
        void shouldRefuseWithoutTheConsent() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.PROVIDER, "", PROVIDER_WITH_TOKEN, YES_REMEMBER);
                session.withdraw("transcribe_provider");

                var response = session.transcribe(SpeechMethod.PROVIDER, null, null, speech());

                assertNotAllowed(session, response, "The method provider is not available: consent_missing");
            }
        }

        @Test
        @DisplayName("refuses a provider whose token is missing")
        void shouldRefuseWithoutTheToken() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.PROVIDER, "", PROVIDER_WITHOUT_TOKEN, YES_REMEMBER);

                var response = session.transcribe(SpeechMethod.PROVIDER, null, null, speech());

                assertNotAllowed(session, response, "The method provider is not available: credential_missing");
            }
        }

        @Test
        @DisplayName("refuses a local model that no longer passes its check")
        void shouldRefuseAModelThatNoLongerPasses() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                session.inject("{\"speech_local\":\"model_check_failed\"}");

                var response = session.transcribe(SpeechMethod.LOCAL, null, null, speech());

                assertNotAllowed(session, response, "The method local is not available: model_check_failed");
            }
        }

        @Test
        @DisplayName("names an allowed local model the engine cannot run yet as unavailable, with core's reason")
        void shouldNameTheLocalTranscriptionUnavailable() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                session.inject("{\"speech_local\":\"local_transcription_unavailable\"}");

                var machine = session.json(session.send(HttpRequest.get("/api/v1/machine")));
                var local = session.role().method(SpeechMethod.LOCAL);

                assertAll(
                        () -> assertTrue(local.allowed()),
                        () -> assertFalse(local.available()),
                        () -> assertTrue(JsonTree.write(machine).contains(
                                "\"reason\":\"local_transcription_unavailable\"")));
            }
        }

        @Test
        @DisplayName("refuses another language than English for a model that knows English only")
        void shouldRefuseAnotherLanguageForAnEnglishOnlyModel() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL_ENGLISH, "", YES_REMEMBER);

                var german = session.transcribe(SpeechMethod.LOCAL, null, "de", speech());
                var unnamed = session.transcribe(SpeechMethod.LOCAL, null, null, speech());
                var english = session.transcribe(SpeechMethod.LOCAL, null, "en", speech());

                assertNotAllowed(session, german, "The local model knows English only");
                assertNotAllowed(session, unnamed, "The local model knows English only");
                assertEquals(200, english.status(), english.bodyText());
            }
        }

        @Test
        @DisplayName("checks in the order of the specification: the project before the model, the model before the language")
        void shouldCheckInTheOrderOfTheSpecification() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                session.inject("{\"speech_local\":\"model_check_failed\"}");

                var narrowedAndBroken = session.transcribe(SpeechMethod.LOCAL, "docs", "de", speech());
                var brokenOnly = session.transcribe(SpeechMethod.LOCAL, null, "de", speech());

                assertNotAllowed(session, narrowedAndBroken, "The project does not allow the method local");
                assertNotAllowed(session, brokenOnly, "The method local is not available: model_check_failed");
            }
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("refuses a request that is not one of the contract's as invalid_arguments")
        @CsvSource({
                "the browser's method, /api/v1/transcriptions?method=browser",
                "no method, /api/v1/transcriptions",
                "a language of three letters, /api/v1/transcriptions?method=local&language=deu",
                "a language in capitals, /api/v1/transcriptions?method=local&language=DE",
                "a malformed query, /api/v1/transcriptions?method=local&project=%zz"})
        void shouldRefuseAnInvalidRequest(String label, String target) throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);

                var response = session.send(new HttpRequest("POST", target,
                        Map.of("Content-Type", "audio/wav"), speech()));

                assertRefused(session, response, 400, "invalid_arguments");
            }
        }

        @Test
        @DisplayName("refuses a recording above 8 MB as invalid_arguments")
        void shouldRefuseARecordingAboveTheBound() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                var tooLarge = wav(16_000, 1, new byte[TranscriptionRequest.MAXIMUM_BYTES]);

                var response = session.send(new HttpRequest("POST", "/api/v1/transcriptions?method=local",
                        Map.of("Content-Type", "audio/wav"), tooLarge));

                assertRefused(session, response, 400, "invalid_arguments");
            }
        }

        @Test
        @DisplayName("refuses a WAV whose data chunk ends past the recording")
        void shouldRefuseAWavWhoseChunkIsCutOff() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                var whole = wav(16_000, 1, Generators.letterStrings(2, 2).next().getBytes(StandardCharsets.US_ASCII));
                var cutOff = Arrays.copyOf(whole, whole.length - 2);

                var response = session.send(new HttpRequest("POST", "/api/v1/transcriptions?method=local",
                        Map.of("Content-Type", "audio/wav"), cutOff));

                assertRefused(session, response, 400, "invalid_arguments");
            }
        }

        @ParameterizedTest(name = "{0} Hz, {1} channel(s)")
        @DisplayName("refuses a WAV that is not 16 kHz mono")
        @CsvSource({"44100, 1", "8000, 1", "16000, 2"})
        void shouldRefuseAWavThatIsNotSixteenKilohertzMono(int sampleRate, int channels) throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);

                var response = session.transcribe(SpeechMethod.LOCAL, null, null, tone(sampleRate, channels));

                assertRefused(session, response, 400, "invalid_arguments");
            }
        }

        @Test
        @DisplayName("refuses a body that is no WAV at all")
        void shouldRefuseABodyThatIsNoWav() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                var noise = Generators.letterStrings(60, 90).next().getBytes(StandardCharsets.US_ASCII);

                var response = session.transcribe(SpeechMethod.LOCAL, null, null, noise);

                assertRefused(session, response, 400, "invalid_arguments");
            }
        }

        @Test
        @DisplayName("reads a recording that holds every byte value unchanged, and keeps none of it")
        void shouldReadEveryByteValueUnchanged() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.LOCAL, MODEL, "", YES_REMEMBER);
                var data = new byte[512];
                var offset = Generators.integers(0, 255).next();
                for (int i = 0; i < data.length; i++) {
                    data[i] = (byte) (i + offset);
                }
                var recording = wav(16_000, 1, data);
                var expected = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(recording));

                var response = HttpClient.newHttpClient().send(java.net.http.HttpRequest.newBuilder()
                        .uri(URI.create("http://127.0.0.1:" + session.runtime.webPort()
                                + "/api/v1/transcriptions?method=local"))
                        .header("Authorization", "Bearer " + session.runtime.deviceSecret())
                        .header("Content-Type", "audio/wav")
                        .POST(java.net.http.HttpRequest.BodyPublishers.ofByteArray(recording))
                        .build(), java.net.http.HttpResponse.BodyHandlers.ofString());

                assertEquals(200, response.statusCode(), response.body());
                assertEquals(expected, response.headers().firstValue("X-Mock-Audio-Sha256").orElse(null),
                        "the mock read the bytes that were sent");
                var logged = session.runtime.requests().stream()
                        .filter(request -> "/api/v1/transcriptions".equals(request.path()))
                        .toList();
                assertEquals(1, logged.size());
                assertArrayEquals(new byte[0], logged.getFirst().body(), "the request log holds no recording");
            }
        }
    }

    @Nested
    @DisplayName("the machine's answer")
    class Machine {

        @Test
        @DisplayName("carries the role beside what the scenario's own route names")
        void shouldCarryTheRoleBesideTheScenarioRoute() throws Exception {
            try (var session = new Session(StandardScenarios.RUNNING_WORK, "running_work.active")) {
                var machine = session.json(session.send(HttpRequest.get("/api/v1/machine")));

                assertEquals(NOTHING_ALLOWED.toMap(), machine.get("speech"));
                assertEquals("mock-machine", machine.get("name"), "the scenario's own members stay");
            }
        }

        @Test
        @DisplayName("forgets the role when the scenario is reset")
        void shouldForgetTheRoleOnReset() throws Exception {
            try (var session = Session.onboarding()) {
                session.allow(SpeechMethod.BROWSER, "", "", YES_REMEMBER);

                session.runtime.reset();

                assertEquals(NOTHING_ALLOWED, session.role());
                assertNull(session.role().method(SpeechMethod.LOCAL).model());
            }
        }
    }
}
