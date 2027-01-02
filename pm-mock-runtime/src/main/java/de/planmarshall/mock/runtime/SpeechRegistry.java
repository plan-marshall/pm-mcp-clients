/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.runtime;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Function;


import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.interaction.OperatorStateResource;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.onboarding.ConsentAnswer;
import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.speech.LocalSpeechModel;
import de.planmarshall.api.speech.SpeechCheckOutcome;
import de.planmarshall.api.speech.SpeechMethod;
import de.planmarshall.api.speech.SpeechMethodState;
import de.planmarshall.api.speech.SpeechProvider;
import de.planmarshall.api.speech.SpeechRole;
import de.planmarshall.api.speech.SpeechUnavailableReason;
import de.planmarshall.api.speech.TranscriptionFailure;
import de.planmarshall.api.speech.TranscriptionRequest;
import de.planmarshall.api.speech.TranscriptionResult;
import de.planmarshall.mock.http.MockHttpRequest;
import de.planmarshall.mock.http.MockHttpResponse;

/**
 * The speech role of the mock runtime (PM-WF-24): the methods the machine allows, the walk of the
 * roles step that allows them ({@code roles.speech}, {@code roles.speech-consent},
 * {@code roles.speech-check}, {@code roles.speech-write}), and the transcription route.
 * <p>
 * The scenario's fixture ({@code facts.runtime.speech} of the state {@code roles.speech}) names what
 * the machine holds: the model files with how their check ends, the credential keys whose token is
 * stored ({@code tokens}), the methods allowed from the start with their model file and provider, a
 * project's narrowing, and the answer of a transcription. How the check of a local model ends is
 * decided by the model file the operator names, so one scenario offers a model found, one that knows
 * English only, one that fails the sample, one whose check is cancelled, and none.
 * <p>
 * The exits of the check are those of the state catalogue: only a model found goes on to the record;
 * every other end returns to the methods with its reason, and nothing of the walk is recorded.
 * <p>
 * A recording is never kept: the route reads it, checks its form, and answers; no field of this
 * class holds it and nothing of it is logged.
 */
final class SpeechRegistry {

    /** The state that chooses the methods. */
    static final String STATE_CHOOSE = "roles.speech";

    /** The state that asks one consent per chosen method, in turn. */
    static final String STATE_CONSENT = "roles.speech-consent";

    /** The state that looks for the local model and checks it. */
    static final String STATE_CHECK = "roles.speech-check";

    /** The state that records the allowed methods. */
    static final String STATE_WRITE = "roles.speech-write";

    /** The link of the roles overview that opens the walk. */
    static final String LINK_SPEECH = "speech";

    /** The header that carries the SHA-256 of the recording the route read, for the tests. */
    static final String HEADER_AUDIO_DIGEST = "X-Mock-Audio-Sha256";

    private static final String THE_CONSENT = "the consent ";
    private static final String PATH_INJECT = "/mock/inject";
    private static final String LINK_ALLOW = "allow";
    private static final String LINK_BACK = "back";
    private static final String LINK_STEP_OUT = "step_out";
    private static final String INVALID_METHOD = "method is one of local, provider";
    private static final String KEY_TRANSCRIPTION = "transcription";
    private static final String KEY_METHODS = "methods";
    private static final String KEY_MODEL_PATH = "model_path";
    private static final String KEY_SPEECH_LOCAL = "speech_local";
    private static final String KEY_NAME = "name";
    private static final String KEY_TEXT = "text";
    private static final String KEY_REASON = "reason";
    private static final String KEY_ENGLISH_ONLY = "english_only";
    private static final String KEY_SUMMARY = "summary";
    private static final String KEY_ERROR = "error";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_FACTS = "facts";
    private static final String KEY_LINKS = "links";
    private static final String KEY_ID = "id";
    private static final String KEY_KIND = "kind";
    private static final String FIXTURE_RUNTIME = "runtime";
    private static final String LANGUAGE_ENGLISH = "en";
    private static final String DEFAULT_TEXT = "Add a retry to the upload step.";
    private static final String DEFAULT_FAILURE_REASON = "error.transcription_failed.cause";
    private static final long DEFAULT_DELAY_MS = 400;
    private static final int WAV_SAMPLE_RATE = 16_000;

    /** What the engine keeps of the remembered consents. */
    interface ConsentLedger {

        /**
         * @param kind     a consent kind
         * @param provider the provider a {@code transcribe_provider} names, or {@code null}
         * @return whether the consent is remembered
         */
        boolean remembered(ConsentKind kind, @Nullable String provider);

        /**
         * Remembers a consent.
         *
         * @param kind     the consent kind
         * @param provider the provider a {@code transcribe_provider} names, or {@code null}
         * @param channel  the channel that gave it
         */
        void remember(ConsentKind kind, @Nullable String provider, String channel);
    }

    /** The answer a transcription plays. */
    private enum Outcome {
        TEXT, EMPTY, FAILED;

        static @Nullable Outcome fromWire(@Nullable String value) {
            for (var outcome : values()) {
                if (outcome.name().equalsIgnoreCase(value)) {
                    return outcome;
                }
            }
            return null;
        }
    }

    /** A model file of the fixture with how its check ends. */
    private record ModelFile(String path, String name, boolean englishOnly, SpeechCheckOutcome outcome) {
    }

    /** A checked local model: what the check found and how it ended. */
    private record CheckedModel(String path, @Nullable String name, boolean englishOnly, SpeechCheckOutcome outcome) {

        boolean found() {
            return outcome == SpeechCheckOutcome.FOUND;
        }

        Map<String, Object> toFacts() {
            var facts = new LinkedHashMap<String, Object>();
            facts.put(SpeechCheckOutcome.KEY_OUTCOME, outcome.wireValue());
            facts.put(KEY_MODEL_PATH, path);
            if (name != null) {
                facts.put("model", name);
            }
            facts.put(KEY_ENGLISH_ONLY, englishOnly);
            return facts;
        }
    }

    /** The provider and the address the remembered consent was given for. */
    private record ConsentedAddress(String providerId, String baseUrl) {
    }

    /** The answer of one transcription. */
    private record Script(Outcome outcome, String text, String reason) {
    }

    /** What a step of the walk leads to: the next state, or a refusal. */
    record Step(@Nullable String next, @Nullable ApiErrorCode refusal, @Nullable String detail) {

        static Step to(String next) {
            return new Step(next, null, null);
        }

        static Step refused(ApiErrorCode code, String detail) {
            return new Step(null, code, detail);
        }
    }

    private final ConsentLedger ledger;
    private final Function<String, @Nullable Object> projectMethods;
    private final MockTiming timing;

    private final Map<String, ModelFile> modelFiles = new LinkedHashMap<>();
    private final Set<String> tokens = new HashSet<>();
    private final Deque<Script> injected = new ArrayDeque<>();
    private Script scripted = new Script(Outcome.TEXT, DEFAULT_TEXT, DEFAULT_FAILURE_REASON);
    private long delayMs = DEFAULT_DELAY_MS;

    private final Set<SpeechMethod> allowed = EnumSet.noneOf(SpeechMethod.class);
    private @Nullable CheckedModel model;
    private @Nullable SpeechProvider provider;
    /** Why the recorded local model cannot be used now, as the control route set it, or {@code null}. */
    private @Nullable SpeechUnavailableReason localUnavailable;
    /**
     * The one provider with its address the remembered consent covers: a consent to another one replaces
     * it, as the engine's does. It counts only while that consent is remembered.
     */
    private @Nullable ConsentedAddress consentedAddress;

    private @Nullable String origin;

    /** Whether the walk was opened from the overview of a later run, which the settings called. */
    private volatile boolean openedFromLaterRun;
    private final Deque<SpeechMethod> pending = new ArrayDeque<>();
    private final Set<SpeechMethod> granted = EnumSet.noneOf(SpeechMethod.class);
    /** The methods consented to for this walk only, which no withdrawal of a remembered consent undoes. */
    private final Set<SpeechMethod> grantedOnce = EnumSet.noneOf(SpeechMethod.class);
    private int asked;
    /** Counts every consent asked, over all walks: the revision an answer names, never given twice. */
    private long consentRevision;
    private @Nullable String walkModelPath;
    private @Nullable SpeechProvider walkProvider;
    /** The last check of the open walk, until the walk goes on. */
    private @Nullable CheckedModel walkCheck;
    /** Whether a reason was injected after the check of the walk was made, which it then outlasts. */
    private boolean injectedSinceCheck;

    /**
     * @param ledger         the engine's remembered consents
     * @param projectMethods the project's own value of {@link SpeechRole#CONFIG_KEY_METHODS} in the
     *                       configuration the mock serves, or {@code null} where it has none
     * @param timing         the timing; only the realistic one delays a transcription's answer
     */
    SpeechRegistry(ConsentLedger ledger, Function<String, @Nullable Object> projectMethods, MockTiming timing) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.projectMethods = Objects.requireNonNull(projectMethods, "projectMethods");
        this.timing = Objects.requireNonNull(timing, "timing");
    }

    /**
     * Seeds the role from a scenario's fixture and forgets everything of the scenario before.
     *
     * @param fixture the fixture {@code facts.runtime.speech}, or {@code null} for a scenario that
     *                names none: no model file, no provider, no method allowed
     */
    synchronized void init(@Nullable Map<String, Object> fixture) {
        modelFiles.clear();
        tokens.clear();
        consentedAddress = null;
        injected.clear();
        allowed.clear();
        scripted = new Script(Outcome.TEXT, DEFAULT_TEXT, DEFAULT_FAILURE_REASON);
        delayMs = DEFAULT_DELAY_MS;
        model = null;
        provider = null;
        localUnavailable = null;
        resetWalk(null);
        if (fixture == null) {
            return;
        }
        seedModels(JsonTree.asArray(fixture.get("models")));
        seedTokens(JsonTree.asArray(fixture.get("tokens")));
        var transcription = JsonTree.asObject(fixture.get(KEY_TRANSCRIPTION));
        if (transcription != null) {
            scripted = scriptOf(transcription, scripted);
            var delay = JsonTree.integer(transcription, "delay_ms");
            delayMs = delay != null && delay >= 0 ? delay : DEFAULT_DELAY_MS;
        }
        seedAllowed(fixture);
    }

    private void seedModels(@Nullable List<@Nullable Object> models) {
        if (models == null) {
            return;
        }
        for (var item : models) {
            var declared = JsonTree.asObject(item);
            if (declared == null) {
                continue;
            }
            var path = JsonTree.string(declared, "path");
            if (path != null) {
                modelFiles.put(path, new ModelFile(path,
                        orElse(JsonTree.string(declared, KEY_NAME), path),
                        Boolean.TRUE.equals(JsonTree.bool(declared, KEY_ENGLISH_ONLY)),
                        outcomeOf(JsonTree.string(declared, "sample"))));
            }
        }
    }

    private static SpeechCheckOutcome outcomeOf(@Nullable String sample) {
        return switch (sample) {
            case "fails" -> SpeechCheckOutcome.CHECK_FAILED;
            case "cancelled" -> SpeechCheckOutcome.CANCELLED;
            case null, default -> SpeechCheckOutcome.FOUND;
        };
    }

    private void seedTokens(@Nullable List<@Nullable Object> keys) {
        if (keys == null) {
            return;
        }
        for (var key : keys) {
            if (key instanceof String text) {
                tokens.add(text);
            }
        }
    }

    private void seedAllowed(Map<String, Object> fixture) {
        allowed.addAll(methodsOf(JsonTree.asArray(fixture.get("allowed"))));
        var named = SpeechProvider.fromMap(fixture);
        if (named != null) {
            provider = named;
            rememberAddress(named);
        }
        var path = JsonTree.string(fixture, KEY_MODEL_PATH);
        if (path != null) {
            model = check(path);
        }
    }

    private static Set<SpeechMethod> methodsOf(@Nullable List<@Nullable Object> names) {
        var methods = EnumSet.noneOf(SpeechMethod.class);
        if (names != null) {
            for (var name : names) {
                var method = name instanceof String text ? SpeechMethod.fromWire(text) : null;
                if (method != null) {
                    methods.add(method);
                }
            }
        }
        return methods;
    }

    private static Script scriptOf(Map<String, Object> source, Script fallback) {
        var outcome = Outcome.fromWire(JsonTree.string(source, SpeechCheckOutcome.KEY_OUTCOME));
        return new Script(outcome != null ? outcome : fallback.outcome(),
                orElse(JsonTree.string(source, KEY_TEXT), fallback.text()),
                orElse(JsonTree.string(source, KEY_REASON), fallback.reason()));
    }

    private static String orElse(@Nullable String value, String fallback) {
        return value != null ? value : fallback;
    }

    private void resetWalk(@Nullable String from) {
        origin = from;
        openedFromLaterRun = MockRuntimeEngine.isLaterRun(from);
        pending.clear();
        granted.clear();
        grantedOnce.clear();
        asked = 0;
        walkModelPath = null;
        walkProvider = null;
        walkCheck = null;
    }

    // ---- the machine's answer ------------------------------------------------------------------

    /**
     * @return the role as the machine's answer reports it now: every method with whether it is
     *         allowed and whether it is available, the consents read as they stand
     */
    synchronized SpeechRole role() {
        var states = new ArrayList<SpeechMethodState>();
        for (var method : SpeechMethod.values()) {
            states.add(switch (method) {
                case BROWSER -> browserState();
                case LOCAL -> localState();
                case PROVIDER -> providerState();
            });
        }
        return new SpeechRole(states);
    }

    private SpeechMethodState browserState() {
        if (!allowed.contains(SpeechMethod.BROWSER)) {
            return SpeechMethodState.off(SpeechMethod.BROWSER);
        }
        var consent = ledger.remembered(ConsentKind.TRANSCRIBE_BROWSER, null);
        return new SpeechMethodState(SpeechMethod.BROWSER, true, consent,
                consent ? null : SpeechUnavailableReason.CONSENT_MISSING, null, null);
    }

    private SpeechMethodState localState() {
        if (!allowed.contains(SpeechMethod.LOCAL)) {
            return SpeechMethodState.off(SpeechMethod.LOCAL);
        }
        var recorded = model;
        if (recorded == null) {
            return new SpeechMethodState(SpeechMethod.LOCAL, true, false, null,
                    new LocalSpeechModel(null, null, false), null);
        }
        // A checked model stays in use when the consent to look for it is withdrawn.
        var reason = localUnavailable != null ? localUnavailable : reasonOf(recorded.outcome());
        return new SpeechMethodState(SpeechMethod.LOCAL, true, reason == null, reason,
                new LocalSpeechModel(recorded.name(), recorded.path(), recorded.englishOnly()), null);
    }

    private static @Nullable SpeechUnavailableReason reasonOf(SpeechCheckOutcome outcome) {
        return switch (outcome) {
            case FOUND -> null;
            case NOT_FOUND -> SpeechUnavailableReason.MODEL_NOT_FOUND;
            case CHECK_FAILED, CANCELLED -> SpeechUnavailableReason.MODEL_CHECK_FAILED;
        };
    }

    private SpeechMethodState providerState() {
        if (!allowed.contains(SpeechMethod.PROVIDER)) {
            return SpeechMethodState.off(SpeechMethod.PROVIDER);
        }
        var recorded = provider;
        SpeechUnavailableReason reason = null;
        if (recorded == null || !consented(recorded)) {
            reason = SpeechUnavailableReason.CONSENT_MISSING;
        } else if (!tokens.contains(recorded.credentialKey())) {
            reason = SpeechUnavailableReason.CREDENTIAL_MISSING;
        }
        return new SpeechMethodState(SpeechMethod.PROVIDER, true, reason == null, reason, null,
                recorded != null ? recorded.providerId() : null);
    }

    /** Binds the remembered consent to a provider and its address; what it covered before asks again. */
    private void rememberAddress(SpeechProvider named) {
        consentedAddress = new ConsentedAddress(named.providerId(), named.baseUrl());
    }

    /** A consent holds for the provider and the address it was given for: another address asks again. */
    private boolean consented(SpeechProvider named) {
        return ledger.remembered(ConsentKind.TRANSCRIBE_PROVIDER, named.providerId())
                && new ConsentedAddress(named.providerId(), named.baseUrl()).equals(consentedAddress);
    }

    // ---- the walk of the roles step ------------------------------------------------------------

    /**
     * @param stateId a state
     * @return whether the state is one of the walk's four
     */
    static boolean isWalkState(@Nullable String stateId) {
        return STATE_CHOOSE.equals(stateId) || STATE_CONSENT.equals(stateId) || STATE_CHECK.equals(stateId)
                || STATE_WRITE.equals(stateId);
    }

    /**
     * @param stateId a state
     * @return whether the state is one of a walk opened from a later run of the roles: it belongs to
     *         that run, which the operator can leave for the settings from every question
     */
    boolean isWalkOfLaterRun(@Nullable String stateId) {
        return openedFromLaterRun && isWalkState(stateId);
    }

    /**
     * Completes a state's representation with what the role holds now: the role itself on the
     * overview that opens the walk, the methods with the recorded model file and provider on
     * {@code roles.speech} and the check that returned there, the consent asked on
     * {@code roles.speech-consent} with the answers its kind offers and the revision an answer names, the
     * outcome of the check, and the recorded methods.
     *
     * @param stateId        the state
     * @param representation the scenario's representation of the state
     * @return the representation to serve; the scenario's own for a state the role adds nothing to
     */
    synchronized Map<Object, Object> represent(@Nullable String stateId, Map<?, ?> representation) {
        var offersWalk = offers(representation, LINK_SPEECH);
        var served = new LinkedHashMap<Object, Object>(representation);
        if (!isWalkState(stateId) && !offersWalk) {
            return served;
        }
        var facts = new LinkedHashMap<String, Object>();
        var declared = JsonTree.asObject(representation.get(KEY_FACTS));
        if (declared != null) {
            declared.forEach((key, value) -> {
                if (!FIXTURE_RUNTIME.equals(key)) {
                    facts.put(key, value);
                }
            });
        }
        if (STATE_CHOOSE.equals(stateId)) {
            chooseFacts(facts);
            served.put(KEY_LINKS, offeredLinks(representation, stateId));
        } else if (STATE_CONSENT.equals(stateId)) {
            consentFacts(facts);
            served.put(KEY_LINKS, offeredLinks(representation, stateId));
            served.put(OperatorStateResource.FIELD_REVISION, consentRevision);
        } else if (STATE_CHECK.equals(stateId)) {
            if (walkCheck != null) {
                facts.put(SpeechCheckOutcome.FACT, walkCheck.toFacts());
            }
        } else {
            facts.put(SpeechRole.MEMBER, role().toMap());
        }
        served.put(KEY_FACTS, facts);
        return served;
    }

    private static boolean offers(Map<?, ?> representation, String linkId) {
        var links = JsonTree.asArray(representation.get(KEY_LINKS));
        if (links == null) {
            return false;
        }
        for (var item : links) {
            var link = JsonTree.asObject(item);
            if (link != null && linkId.equals(link.get(KEY_ID))) {
                return true;
            }
        }
        return false;
    }

    private void chooseFacts(Map<String, Object> facts) {
        facts.put(KEY_METHODS, role().toMap().get(KEY_METHODS));
        if (model != null) {
            facts.put(KEY_MODEL_PATH, model.path());
        }
        if (provider != null) {
            facts.putAll(provider.toMap());
        }
        if (walkCheck != null) {
            facts.put(SpeechCheckOutcome.FACT, walkCheck.toFacts());
        }
    }

    /** The method whose consent the state asks now; the browser's where no walk is open. */
    private SpeechMethod currentConsent() {
        var current = pending.peekFirst();
        return current != null ? current : SpeechMethod.BROWSER;
    }

    private void consentFacts(Map<String, Object> facts) {
        var method = currentConsent();
        facts.keySet().removeIf(key -> !KEY_SUMMARY.equals(key));
        facts.put(KEY_KIND, method.consentKind().wireValue());
        facts.put("position", asked + 1);
        facts.put("count", asked + Math.max(pending.size(), 1));
        if (method == SpeechMethod.PROVIDER) {
            if (walkProvider != null) {
                facts.put(SpeechProvider.Field.PROVIDER_ID.wireValue(), walkProvider.providerId());
                facts.put(SpeechProvider.Field.BASE_URL.wireValue(), walkProvider.baseUrl());
            }
        } else if (method == SpeechMethod.LOCAL) {
            facts.put("looks_for", "the program whisper-cli of a local speech model");
            facts.put("in", "the directories of the login PATH");
            facts.put("runs", "its check with the model file " + Objects.requireNonNullElse(walkModelPath, "you name"));
            facts.put("never", "uses the network or sends a recording off this machine");
        }
    }

    private List<Object> offeredLinks(Map<?, ?> representation, @Nullable String stateId) {
        var offered = new ArrayList<Object>();
        var links = JsonTree.asArray(representation.get(KEY_LINKS));
        if (links == null) {
            return offered;
        }
        for (var item : links) {
            var link = JsonTree.asObject(item);
            var linkId = link != null ? JsonTree.string(link, KEY_ID) : null;
            if (linkId == null || offersLink(stateId, linkId)) {
                offered.add(item);
            }
        }
        return offered;
    }

    /**
     * @param stateId the state
     * @param linkId  a link of the state's scenario definition
     * @return whether the state offers the link now: a consent offers only the answers of the kind
     *         it asks, and a question of the walk offers {@code step_out} only within a later run
     */
    synchronized boolean offersLink(@Nullable String stateId, String linkId) {
        if (LINK_STEP_OUT.equals(linkId) && isWalkState(stateId)) {
            return isWalkOfLaterRun(stateId);
        }
        if (!STATE_CONSENT.equals(stateId)) {
            return true;
        }
        var answer = ConsentAnswer.fromWire(linkId);
        return answer == null || currentConsent().consentKind().answers().contains(answer);
    }

    /**
     * Takes one step of the walk.
     *
     * @param stateId      the state the step leaves
     * @param linkId       the link taken
     * @param body         the step's body
     * @param scenarioNext the state the scenario's link names
     * @param channel      the channel the step came through
     * @return the state to enter, or the refusal
     */
    synchronized Step step(String stateId, @Nullable String linkId, Map<String, Object> body, String scenarioNext,
            String channel) {
        if (LINK_SPEECH.equals(linkId) && !isWalkState(stateId)) {
            resetWalk(stateId);
            return Step.to(scenarioNext);
        }
        if (LINK_STEP_OUT.equals(linkId) && isWalkState(stateId)) {
            if (!isWalkOfLaterRun(stateId)) {
                return Step.refused(ApiErrorCode.ACT_NOT_AVAILABLE, "the first run has no settings to step out to");
            }
            resetWalk(null);
            return Step.to(scenarioNext);
        }
        if (STATE_CHOOSE.equals(stateId)) {
            return LINK_ALLOW.equals(linkId) ? choose(body) : leave(linkId, scenarioNext);
        }
        if (STATE_CONSENT.equals(stateId)) {
            var refused = refusedAnswer(ConsentAnswer.fromWire(linkId), body);
            return refused != null ? refused : answer(ConsentAnswer.fromWire(linkId), channel, scenarioNext);
        }
        return Step.to(scenarioNext);
    }

    private Step leave(@Nullable String linkId, String scenarioNext) {
        return Step.to(LINK_BACK.equals(linkId) ? cameFrom(scenarioNext) : scenarioNext);
    }

    /**
     * @param scenarioNext the state the scenario names
     * @return the overview the walk was opened from; the scenario's own state where the walk was
     *         entered without its link, as a test that jumps to one of its states does
     */
    private String cameFrom(String scenarioNext) {
        return origin != null ? origin : scenarioNext;
    }

    private Step choose(Map<String, Object> body) {
        var list = JsonTree.asArray(body.get(KEY_METHODS));
        if (list == null && body.containsKey(KEY_METHODS)) {
            return Step.refused(ApiErrorCode.INVALID_ARGUMENTS, "methods is a list of the methods to allow");
        }
        var chosen = methodsOf(list);
        if (list != null && new HashSet<>(list).size() != chosen.size()) {
            return Step.refused(ApiErrorCode.INVALID_ARGUMENTS, "methods names a method the role does not have");
        }
        var path = named(JsonTree.string(body, KEY_MODEL_PATH), model != null ? model.path() : null);
        if (chosen.contains(SpeechMethod.LOCAL) && path == null) {
            return Step.refused(ApiErrorCode.INVALID_ARGUMENTS, "a local model needs its model file");
        }
        var named = namesProvider(body) ? SpeechProvider.fromMap(body) : provider;
        if (chosen.contains(SpeechMethod.PROVIDER) && named == null) {
            return Step.refused(ApiErrorCode.INVALID_ARGUMENTS,
                    "a speech provider needs its id, its https address, its model and its credential key");
        }
        var from = origin;
        resetWalk(from);
        walkModelPath = path;
        walkProvider = named;
        askOrGrant(chosen);
        return askNext();
    }

    /** Whether the step names a provider: a step that names none keeps the recorded one. */
    private static boolean namesProvider(Map<String, Object> body) {
        return Arrays.stream(SpeechProvider.Field.values())
                .map(field -> JsonTree.string(body, field.wireValue()))
                .anyMatch(value -> value != null && !value.isBlank());
    }

    /**
     * @param sent     the value the step sent, or {@code null}
     * @param recorded the value recorded before, or {@code null}
     * @return the sent value, the recorded one where none was sent, or {@code null} where neither
     *         names anything
     */
    private static @Nullable String named(@Nullable String sent, @Nullable String recorded) {
        if (sent != null && !sent.isBlank()) {
            return sent;
        }
        return recorded != null && !recorded.isBlank() ? recorded : null;
    }

    /** Sorts the chosen methods: a remembered consent passes its state without a question. */
    private void askOrGrant(Set<SpeechMethod> chosen) {
        for (var method : chosen) {
            var remembered = method == SpeechMethod.PROVIDER
                    ? walkProvider != null && consented(walkProvider)
                    : ledger.remembered(method.consentKind(), null);
            if (remembered) {
                granted.add(method);
            } else {
                pending.addLast(method);
            }
        }
    }

    /** Asks the next consent as a revision of its own, or goes on where none is left to ask. */
    private Step askNext() {
        if (pending.isEmpty()) {
            return checkOrRecord();
        }
        consentRevision++;
        return Step.to(STATE_CONSENT);
    }

    /**
     * An answer names the consent of the frame the operator saw, by its kind and its revision: the state
     * asks several kinds under one id, and one kind for one address after another, and a client that still
     * shows an earlier frame never answers the one asked now.
     *
     * @param answer the answer, or {@code null} for one no consent knows
     * @param body   the step's body
     * @return the refusal, or {@code null} for an answer to the consent asked now
     */
    private @Nullable Step refusedAnswer(@Nullable ConsentAnswer answer, Map<String, Object> body) {
        var method = pending.peekFirst();
        if (method == null) {
            return null;
        }
        var kind = method.consentKind();
        var answeredKind = JsonTree.string(body, KEY_KIND);
        if (answeredKind == null) {
            return Step.refused(ApiErrorCode.INVALID_ARGUMENTS, "the answer names no consent: kind");
        }
        if (!answeredKind.equals(kind.wireValue())) {
            return Step.refused(ApiErrorCode.ACT_NOT_AVAILABLE,
                    THE_CONSENT + answeredKind + " is no longer asked");
        }
        var revision = JsonTree.positiveInteger(body, OperatorStateResource.FIELD_REVISION);
        if (revision == null) {
            return Step.refused(ApiErrorCode.INVALID_ARGUMENTS, "the answer names no revision of the consent: revision");
        }
        if (revision != consentRevision) {
            return Step.refused(ApiErrorCode.CONFLICT,
                    THE_CONSENT + answeredKind + " is asked anew: read it before you answer it");
        }
        if (answer == null || !kind.answers().contains(answer)) {
            return Step.refused(ApiErrorCode.ACT_NOT_AVAILABLE,
                    THE_CONSENT + kind.wireValue() + " does not offer this answer");
        }
        return null;
    }

    private Step answer(@Nullable ConsentAnswer answer, String channel, String scenarioNext) {
        var method = pending.peekFirst();
        if (method == null) {
            return Step.to(cameFrom(scenarioNext));
        }
        var kind = method.consentKind();
        pending.removeFirst();
        asked++;
        if (answer != ConsentAnswer.NO) {
            granted.add(method);
        }
        if (answer == ConsentAnswer.YES_REMEMBER) {
            var named = method == SpeechMethod.PROVIDER ? walkProvider : null;
            if (named != null) {
                rememberAddress(named);
            }
            ledger.remember(kind, named != null ? named.providerId() : null, channel);
        } else if (answer == ConsentAnswer.YES) {
            grantedOnce.add(method);
        }
        return askNext();
    }

    /**
     * Checks the local model where its consent was given and it is not in use already, and otherwise
     * records the methods whose consent was given.
     */
    private Step checkOrRecord() {
        var keepsModel = allowed.contains(SpeechMethod.LOCAL) && model != null && model.found()
                && localUnavailable == null && model.path().equals(walkModelPath);
        if (granted.contains(SpeechMethod.LOCAL) && !keepsModel) {
            // The consent to look for a model may be withdrawn while the walk waits for another answer: no
            // new model is looked for then, and a model checked already stays as it is.
            if (grantedOnce.contains(SpeechMethod.LOCAL) || ledger.remembered(ConsentKind.SCAN_SPEECH_MODEL, null)) {
                walkCheck = check(Objects.requireNonNull(walkModelPath));
                injectedSinceCheck = false;
                return Step.to(STATE_CHECK);
            }
            granted.remove(SpeechMethod.LOCAL);
        }
        recordWalk();
        return Step.to(STATE_WRITE);
    }

    /** Records the methods whose consent was given, with the model just checked and the provider named. */
    private void recordWalk() {
        allowed.clear();
        allowed.addAll(granted);
        if (granted.contains(SpeechMethod.PROVIDER)) {
            provider = walkProvider;
        }
        if (granted.contains(SpeechMethod.LOCAL) && walkCheck != null) {
            model = walkCheck;
            if (!injectedSinceCheck) {
                localUnavailable = null;
            }
        }
        walkCheck = null;
    }

    private CheckedModel check(String path) {
        var file = modelFiles.get(path);
        return file != null
                ? new CheckedModel(path, file.name(), file.englishOnly(), file.outcome())
                : new CheckedModel(path, null, false, SpeechCheckOutcome.NOT_FOUND);
    }

    /**
     * Ends a working state of the walk: a check that found the model records the methods, and one that
     * did not returns to the methods; a record returns to the overview the walk came from.
     *
     * @param stateId      the state an automatic move leaves
     * @param scenarioNext the state the scenario names
     * @return the state to enter
     */
    synchronized String autoTarget(String stateId, String scenarioNext) {
        if (STATE_CHECK.equals(stateId) && walkCheck != null) {
            if (!walkCheck.found()) {
                return STATE_CHOOSE;
            }
            recordWalk();
            return scenarioNext;
        }
        return STATE_WRITE.equals(stateId) ? cameFrom(scenarioNext) : scenarioNext;
    }

    // ---- the transcription ---------------------------------------------------------------------

    /**
     * Serves {@code POST /mock/inject} with a {@code transcription} member, which arms the answer of the
     * next transcription, played once, or with a {@code speech_local} member, which makes the recorded
     * local model unavailable for the reason it names until a check finds a model.
     *
     * @param request  the request
     * @param response the response
     * @return {@code true} if the request armed a transcription and has been answered
     * @throws IOException if the answer cannot be written
     */
    boolean handleInject(MockHttpRequest request, MockHttpResponse response) throws IOException {
        if (!PATH_INJECT.equals(request.path()) || !"POST".equals(request.method())) {
            return false;
        }
        Map<String, Object> body;
        try {
            body = JsonTree.asObject(JsonTree.parse(request.body()));
        } catch (IOException _) {
            return false;
        }
        if (body != null && body.containsKey(KEY_SPEECH_LOCAL)) {
            injectLocalReason(JsonTree.string(body, KEY_SPEECH_LOCAL), response);
            return true;
        }
        if (body == null || !body.containsKey(KEY_TRANSCRIPTION)) {
            return false;
        }
        var outcome = Outcome.fromWire(JsonTree.string(body, KEY_TRANSCRIPTION));
        if (outcome == null) {
            response.json(ApiErrorCode.INVALID_ARGUMENTS.status(), Map.of(KEY_ERROR,
                    ApiErrorCode.INVALID_ARGUMENTS.wire(), KEY_MESSAGE,
                    "transcription is one of text, empty, failed"));
            return true;
        }
        int waiting;
        synchronized (this) {
            var script = scriptOf(body, scripted);
            injected.addLast(new Script(outcome, script.text(), script.reason()));
            waiting = injected.size();
        }
        response.json(200, Map.of("armed", outcome.name().toLowerCase(Locale.ROOT), "pending", waiting));
        return true;
    }

    private void injectLocalReason(@Nullable String value, MockHttpResponse response) throws IOException {
        var reason = SpeechUnavailableReason.fromWire(value);
        if (reason == null) {
            response.json(ApiErrorCode.INVALID_ARGUMENTS.status(), Map.of(KEY_ERROR,
                    ApiErrorCode.INVALID_ARGUMENTS.wire(), KEY_MESSAGE, "speech_local is a reason of the role"));
            return;
        }
        synchronized (this) {
            localUnavailable = reason;
            injectedSinceCheck = true;
        }
        response.json(200, Map.of(KEY_SPEECH_LOCAL, reason.wireValue()));
    }

    /**
     * Serves {@code POST /api/v1/transcriptions}: checks the request, then the method against what
     * the machine allows, the project's narrowing, the consent, and the language of a model that
     * knows English only, then the form of the recording, and answers with the scripted text.
     *
     * @param request  the request
     * @param response the response
     * @return {@code true} if the request was the transcription route's and has been answered
     * @throws IOException if the answer cannot be written
     */
    boolean handle(MockHttpRequest request, MockHttpResponse response) throws IOException {
        if (!MachineApiPaths.TRANSCRIPTIONS.equals(request.path()) || !"POST".equals(request.method())) {
            return false;
        }
        var recording = request.body();
        Map<String, String> query;
        try {
            query = queryOf(request.query());
        } catch (IllegalArgumentException _) {
            refuse(response, ApiErrorCode.INVALID_ARGUMENTS, "The query has malformed percent-encoding");
            return true;
        }
        var method = SpeechMethod.fromWire(query.get(MachineApiPaths.TRANSCRIPTION_METHOD_PARAM));
        var language = query.get(MachineApiPaths.TRANSCRIPTION_LANGUAGE_PARAM);
        var invalid = method == null ? INVALID_METHOD : invalidArguments(method, language, recording.length);
        if (method == null || invalid != null) {
            refuse(response, ApiErrorCode.INVALID_ARGUMENTS, Objects.requireNonNullElse(invalid, INVALID_METHOD));
            return true;
        }
        Script script;
        synchronized (this) {
            var refusal = notAllowed(method, query.get(MachineApiPaths.TRANSCRIPTION_PROJECT_PARAM), language);
            if (refusal != null) {
                refuse(response, ApiErrorCode.TRANSCRIPTION_NOT_ALLOWED, refusal);
                return true;
            }
            if (!isSpeechWav(recording)) {
                refuse(response, ApiErrorCode.INVALID_ARGUMENTS, "The recording is no 16 kHz mono WAV");
                return true;
            }
            var armed = injected.pollFirst();
            script = armed != null ? armed : scripted;
        }
        pause();
        response.header(HEADER_AUDIO_DIGEST, sha256(recording));
        if (script.outcome() == Outcome.FAILED) {
            response.json(ApiErrorCode.TRANSCRIPTION_FAILED.status(),
                    new TranscriptionFailure(ApiErrorCode.TRANSCRIPTION_FAILED, script.reason()).toMap());
            return true;
        }
        response.json(200, new TranscriptionResult(script.outcome() == Outcome.EMPTY ? "" : script.text()).toMap());
        return true;
    }

    private static void refuse(MockHttpResponse response, ApiErrorCode code, String message) throws IOException {
        response.json(code.status(), Map.of(KEY_ERROR, code.wire(), KEY_MESSAGE, message));
    }

    private static Map<String, String> queryOf(@Nullable String query) {
        var parameters = new LinkedHashMap<String, String>();
        if (query == null) {
            return parameters;
        }
        for (var part : query.split("&")) {
            var eq = part.indexOf('=');
            if (eq > 0) {
                parameters.put(part.substring(0, eq), URLDecoder.decode(part.substring(eq + 1), StandardCharsets.UTF_8));
            }
        }
        return parameters;
    }

    private static @Nullable String invalidArguments(SpeechMethod method, @Nullable String language, int bytes) {
        if (!method.transcribedByRuntime()) {
            return INVALID_METHOD;
        }
        if (language != null && !TranscriptionRequest.isLanguage(language)) {
            return "language is two letters of ISO 639-1";
        }
        if (!TranscriptionRequest.isWithinBound(bytes)) {
            return "The recording is larger than " + TranscriptionRequest.MAXIMUM_BYTES + " bytes";
        }
        return null;
    }

    /**
     * The order of the specification: allowed by the machine, not narrowed away by the project, the
     * consent and what else the method needs, the language of a model that knows English only.
     */
    private @Nullable String notAllowed(SpeechMethod method, @Nullable String project, @Nullable String language) {
        if (!allowed.contains(method)) {
            return "The machine does not allow the method " + method.wireValue();
        }
        var narrowed = project != null ? JsonTree.asArray(projectMethods.apply(project)) : null;
        if (narrowed != null && !methodsOf(narrowed).contains(method)) {
            return "The project does not allow the method " + method.wireValue();
        }
        var state = method == SpeechMethod.LOCAL ? localState() : providerState();
        if (!state.available()) {
            var reason = state.reason();
            return "The method " + method.wireValue() + " is not available: "
                    + (reason != null ? reason.wireValue() : "no model is checked");
        }
        if (method == SpeechMethod.LOCAL && model != null && model.englishOnly() && !LANGUAGE_ENGLISH.equals(language)) {
            return "The local model knows English only";
        }
        return null;
    }

    private void pause() {
        if (timing != MockTiming.REALISTIC) {
            return;
        }
        // parkNanos may return early, so the wait runs to its deadline.
        var deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(delayMs);
        for (var left = deadline - System.nanoTime(); left > 0; left = deadline - System.nanoTime()) {
            LockSupport.parkNanos(left);
        }
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is a digest every Java runtime has", e);
        }
    }

    /**
     * @param bytes a request body
     * @return whether the body is a RIFF WAVE file of 16-bit PCM at 16 kHz with one channel that
     *         holds a data chunk
     */
    static boolean isSpeechWav(byte[] bytes) {
        if (bytes.length < 12 || !tag(bytes, 0, "RIFF") || !tag(bytes, 8, "WAVE")) {
            return false;
        }
        var formatFits = false;
        var hasData = false;
        var offset = 12;
        while (offset + 8 <= bytes.length) {
            var size = littleEndian(bytes, offset + 4, 4);
            // A chunk lies whole inside the recording; only the pad byte of the last one may be absent.
            if (size < 0 || size > bytes.length - offset - 8) {
                return false;
            }
            if (tag(bytes, offset, "fmt ")) {
                formatFits = size >= 16 && offset + 24 <= bytes.length && formatFits(bytes, offset + 8);
            } else if (tag(bytes, offset, "data")) {
                hasData = true;
            }
            // A chunk of odd size is followed by one pad byte.
            offset += 8 + size + (size & 1);
        }
        return formatFits && hasData;
    }

    private static boolean formatFits(byte[] bytes, int offset) {
        return littleEndian(bytes, offset, 2) == 1
                && littleEndian(bytes, offset + 2, 2) == 1
                && littleEndian(bytes, offset + 4, 4) == WAV_SAMPLE_RATE
                && littleEndian(bytes, offset + 14, 2) == 16;
    }

    private static boolean tag(byte[] bytes, int offset, String tag) {
        for (int i = 0; i < tag.length(); i++) {
            if (bytes[offset + i] != tag.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    private static int littleEndian(byte[] bytes, int offset, int length) {
        var value = 0;
        for (int i = length - 1; i >= 0; i--) {
            value = (value << 8) | (bytes[offset + i] & 0xFF);
        }
        return value;
    }
}
