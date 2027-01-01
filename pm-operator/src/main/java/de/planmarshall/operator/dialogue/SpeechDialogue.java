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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.interaction.OperatorStateResource;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.speech.LocalSpeechModel;
import de.planmarshall.api.speech.SpeechCheckOutcome;
import de.planmarshall.api.speech.SpeechMethod;
import de.planmarshall.api.speech.SpeechMethodState;
import de.planmarshall.api.speech.SpeechProvider;
import de.planmarshall.api.speech.SpeechRole;
import de.planmarshall.api.speech.SpeechUnavailableReason;
import de.planmarshall.operator.TerminalSanitizer;
import de.planmarshall.operator.tui.Glyphs;

/**
 * The texts of the speech role in the roles step (PM-WF-24): the choice of its methods, the lines
 * of its consents, its line in the overview and the lines its check leaves.
 *
 * <p>The terminal records no audio. It chooses the methods and asks their consents like the web
 * app's roles step; the prompts themselves are those of {@link StateDialogue} and
 * {@link ChoicePrompt}, so this class holds texts only.
 */
final class SpeechDialogue {

    /** The state that asks which methods to allow. */
    static final String STATE_CHOOSE = "roles.speech";

    /** The state that asks one consent of a chosen method. */
    static final String STATE_CONSENT = "roles.speech-consent";

    /** The link that sends the chosen methods. */
    static final String LINK_ALLOW = "allow";

    /** The link of the overview that opens the choice. */
    static final String LINK_SPEECH = "speech";

    /** The parameter of the chosen methods. */
    static final String PARAM_METHODS = "methods";

    /** The parameter of the local model's file. */
    static final String PARAM_MODEL_PATH = "model_path";

    private static final String WALK_PREFIX = STATE_CHOOSE + "-";
    private static final String METHOD = "method";
    private static final String FACT_KIND = "kind";
    private static final String PROVIDER = "provider";
    private static final String FACT_LINE = "onboard.state.fact_line";
    private static final String LABEL = "label";
    private static final String VALUE = "value";
    private static final String KEY_METHOD = "common.transcribe.method";
    private static final String KEY_WHERE = "common.transcribe.where";
    private static final String INDENT = "  ";

    private SpeechDialogue() {
    }

    /**
     * @param frame a state
     * @return whether the state asks which methods to allow
     */
    static boolean isChoice(StateDialogue.Frame frame) {
        return STATE_CHOOSE.equals(StateDialogue.normalise(frame.stateId()))
                            && frame.links().stream().anyMatch(link -> LINK_ALLOW.equals(link.id()));
    }

    /**
     * @param stateId a state
     * @return whether the state lies behind the sent choice: a consent, the check or the record
     */
    static boolean inWalk(String stateId) {
        return StateDialogue.normalise(stateId).startsWith(WALK_PREFIX);
    }

    /**
     * @param stateId a state
     * @return the catalogue key of the state's title where it is not the state's own, or
     *         {@code null}
     */
    static @Nullable String titleKey(String stateId) {
        return STATE_CONSENT.equals(StateDialogue.normalise(stateId))
                            ? "onboard.roles.speech.consent.title" : null;
    }

    /**
     * @param locale the interface locale
     * @param frame  the state of the choice
     * @param marks  the methods with their numbers and marks, or {@code null} where the state asks for none
     * @return the lines of the choice: that the terminal records no audio, and each method with
     *         where what is dictated goes and, where its check did not pass or it cannot be used now,
     *         the reason
     */
    static List<String> choiceContent(String locale, StateDialogue.Frame frame, @Nullable MarkedChoices marks) {
        var lines = new ArrayList<String>();
        lines.add(MessageCatalogue.format(locale, "onboard.roles.speech.terminal_note", Map.of()));
        var number = 1;
        for (var method : SpeechMethod.values()) {
            var name = MessageCatalogue.format(locale, KEY_METHOD, Map.of(METHOD, method.wireValue()));
            var marked = marks == null ? null : marks.header(PARAM_METHODS, method.wireValue(), name);
            lines.add(marked == null ? number + ") " + name : marked);
            lines.add("   " + where(locale, method, null));
            var reason = reasonAtMethod(locale, frame, method);
            if (reason != null) {
                lines.add(reason);
            }
            number++;
        }
        return lines;
    }

    /**
     * @param locale the interface locale
     * @return the names of the methods, in the order the choice numbers them
     */
    static List<String> methodNames(String locale) {
        var names = new ArrayList<String>();
        for (var method : SpeechMethod.values()) {
            names.add(MessageCatalogue.format(locale, KEY_METHOD, Map.of(METHOD, method.wireValue())));
        }
        return names;
    }

    /**
     * @param locale the interface locale
     * @param frame  the state of the choice
     * @return the names of the methods the machine allows already, which the prompt preselects
     */
    static List<String> allowedNames(String locale, StateDialogue.Frame frame) {
        var all = methodNames(locale);
        return choiceRole(frame).allowed().stream().map(method -> all.get(method.ordinal())).toList();
    }

    /**
     * The reason a method carries at the choice: how the check that returned there ended, or why the
     * method the machine allows already cannot be used now.
     */
    private static @Nullable String reasonAtMethod(String locale, StateDialogue.Frame frame, SpeechMethod method) {
        if (method == SpeechMethod.LOCAL) {
            var check = checkOf(frame);
            var outcome = check != null
                                ? SpeechCheckOutcome.fromWire(JsonTree.string(check, SpeechCheckOutcome.KEY_OUTCOME)) : null;
            var reasonKey = outcome != null ? outcome.reasonKey() : null;
            if (reasonKey != null) {
                return failed(MessageCatalogue.format(locale, reasonKey, Map.of()));
            }
        }
        for (var state : inUse(choiceRole(frame))) {
            if (state.method() == method && !state.available()) {
                return checkLine(locale, state);
            }
        }
        return null;
    }

    /**
     * @param frame the state a check of the walk led to
     * @return whether the check did not pass
     */
    static boolean checkFailed(StateDialogue.Frame frame) {
        var check = checkOf(frame);
        var outcome = check != null ? SpeechCheckOutcome.fromWire(JsonTree.string(check, SpeechCheckOutcome.KEY_OUTCOME)) : null;
        return outcome != null && outcome.reasonKey() != null;
    }

    private static @Nullable Map<String, Object> checkOf(StateDialogue.Frame frame) {
        return JsonTree.asObject(frame.facts().get(SpeechCheckOutcome.FACT));
    }

    private static SpeechRole choiceRole(StateDialogue.Frame frame) {
        return SpeechRole.fromMap(Map.of(PARAM_METHODS, frame.facts().getOrDefault(PARAM_METHODS, List.of())));
    }

    /**
     * @param frame the state of the choice
     * @return the model file an empty answer keeps: the one whose check returned here, else the
     *         recorded one; empty where there is none
     */
    static String namedModelFile(StateDialogue.Frame frame) {
        var check = checkOf(frame);
        var checked = check != null ? JsonTree.string(check, PARAM_MODEL_PATH) : null;
        if (checked != null && !checked.isBlank()) {
            return checked.trim();
        }
        return frame.facts().get(PARAM_MODEL_PATH) instanceof String path ? path.trim() : "";
    }

    /**
     * @param locale the interface locale
     * @param field  a member of the speech provider
     * @return the line that says what a value of the member must be
     */
    static String invalidProviderValue(String locale, SpeechProvider.Field field) {
        return MessageCatalogue.format(locale, "onboard.roles.speech.provider_invalid", Map.of("field", field.wireValue()));
    }

    /**
     * @param frame a state
     * @return what an answer to the state sends beside its link: the kind of the consent a frame of
     *         the walk asks and the revision it carries, so that the answer is one to the consent the
     *         operator saw, with the address it named
     */
    static Map<String, Object> consentBody(StateDialogue.Frame frame) {
        if (!inWalk(frame.stateId()) || !(frame.facts().get(FACT_KIND) instanceof String kind)) {
            return Map.of();
        }
        var revision = frame.facts().get(OperatorStateResource.FIELD_REVISION);
        return revision == null
                            ? Map.of(FACT_KIND, kind)
                            : Map.of(FACT_KIND, kind, OperatorStateResource.FIELD_REVISION, revision);
    }

    /**
     * @param locale the interface locale
     * @param frame  a consent state
     * @return for a consent of the speech role, which its kind alone names: what it allows and, where
     *         what is dictated leaves the machine, where that goes and what never happens; no line for
     *         any other state
     */
    static List<String> consentContent(String locale, StateDialogue.Frame frame) {
        var method = SpeechMethod.ofConsent(frame.facts().get(FACT_KIND) instanceof String wire ? wire : null);
        if (!STATE_CONSENT.equals(StateDialogue.normalise(frame.stateId())) || method == null) {
            return List.of();
        }
        var lines = new ArrayList<String>();
        var kind = "common.consent.kind." + method.consentKind().wireValue();
        var position = frame.facts().get("position");
        var count = frame.facts().get("count");
        var text = MessageCatalogue.format(locale, kind, Map.of());
        lines.add(position != null && count != null ? position + "/" + count + " " + text : text);
        if (method.consentKind().onlyRemembered()) {
            lines.add(factLine(locale, MessageCatalogue.format(locale, "common.consent.field.sends", Map.of()),
                                where(locale, method, providerOf(frame))));
            lines.add(factLine(locale, MessageCatalogue.format(locale, "common.consent.field.never", Map.of()),
                                MessageCatalogue.format(locale, "common.transcribe.never", Map.of())));
        }
        return lines;
    }

    /** The provider a consent names, with the address what is dictated goes to. */
    private static @Nullable String providerOf(StateDialogue.Frame frame) {
        var id = JsonTree.string(frame.facts(), SpeechProvider.Field.PROVIDER_ID.wireValue());
        var address = JsonTree.string(frame.facts(), SpeechProvider.Field.BASE_URL.wireValue());
        if (id == null || address == null) {
            return id != null ? id : address;
        }
        return id + " (" + address + ")";
    }

    /**
     * @param locale the interface locale
     * @param frame  a state
     * @return the line of the speech role where the state is the overview that opens its choice,
     *         or {@code null}
     */
    static @Nullable String overviewLine(String locale, StateDialogue.Frame frame) {
        var role = roleOf(frame);
        if (role == null || frame.links().stream().noneMatch(link -> LINK_SPEECH.equals(link.id()))) {
            return null;
        }
        return factLine(locale, MessageCatalogue.format(locale, "onboard.roles.speech.title", Map.of()),
                            allowedText(locale, role));
    }

    /**
     * @param locale the interface locale
     * @param frame  the state the walk returned to
     * @return the lines the walk leaves: the check of each method in use that has one, then the
     *         methods now allowed; none where the state names no speech role
     */
    static List<String> resultLines(String locale, StateDialogue.Frame frame) {
        var role = roleOf(frame);
        if (role == null) {
            return List.of();
        }
        var lines = new ArrayList<String>();
        for (var state : inUse(role)) {
            var check = checkLine(locale, state);
            if (check != null) {
                lines.add(INDENT + check);
            }
        }
        var mark = inUse(role).isEmpty() ? "" : Glyphs.CHECK + " ";
        lines.add(mark + factLine(locale, MessageCatalogue.format(locale, "onboard.link.speech", Map.of()),
                            allowedText(locale, role)));
        return lines;
    }

    private static @Nullable String checkLine(String locale, SpeechMethodState state) {
        if (state.method() == SpeechMethod.PROVIDER) {
            return state.reason() == SpeechUnavailableReason.CREDENTIAL_MISSING
                                ? failed(factLine(locale, shortName(locale, state.method()),
                                MessageCatalogue.format(locale, "onboard.roles.speech.token_missing", Map.of())))
                                : null;
        }
        if (state.method() != SpeechMethod.LOCAL) {
            return null;
        }
        if (state.reason() == SpeechUnavailableReason.MODEL_NOT_FOUND) {
            return failed(MessageCatalogue.format(locale, "onboard.roles.speech.model_missing", Map.of()));
        }
        if (state.reason() == SpeechUnavailableReason.MODEL_CHECK_FAILED) {
            return failed(MessageCatalogue.format(locale, "onboard.roles.speech.sample_failed", Map.of()));
        }
        if (state.reason() == SpeechUnavailableReason.LOCAL_TRANSCRIPTION_UNAVAILABLE) {
            return failed(MessageCatalogue.format(locale, "onboard.roles.speech.local_unavailable", Map.of()));
        }
        if (!state.available()) {
            // A model no check has passed is not reported as found.
            return failed(MessageCatalogue.format(locale, "onboard.roles.speech.not_scanned", Map.of()));
        }
        var model = state.model();
        var found = MessageCatalogue.format(locale, "onboard.roles.speech.model_found",
                            Map.of("model", TerminalSanitizer.sanitizeLine(modelLabel(model))));
        var line = Glyphs.CHECK + INDENT + found;
        return model != null && model.englishOnly()
                            ? line + Glyphs.SEP + MessageCatalogue.format(locale, "onboard.roles.speech.english_only", Map.of())
                            : line;
    }

    /**
     * @param frame a state
     * @param fact  a fact of the state
     * @return whether the fact is said by the lines of the speech consent already and is left out
     *         of the state's own list
     */
    static boolean saysFact(StateDialogue.Frame frame, String fact) {
        return STATE_CONSENT.equals(StateDialogue.normalise(frame.stateId()))
                            && (SpeechProvider.Field.PROVIDER_ID.wireValue().equals(fact)
                            || SpeechProvider.Field.BASE_URL.wireValue().equals(fact));
    }

    private static String where(String locale, SpeechMethod method, @Nullable String provider) {
        return MessageCatalogue.format(locale, KEY_WHERE, Map.of(METHOD, method.wireValue(), PROVIDER,
                            provider != null && !provider.isBlank() ? TerminalSanitizer.sanitizeLine(provider) : "none"));
    }

    private static String modelLabel(@Nullable LocalSpeechModel model) {
        if (model == null) {
            return "";
        }
        var name = model.name() != null ? model.name() : model.modelPath();
        return name != null ? name : "";
    }

    private static String failed(String text) {
        return Glyphs.CROSS + INDENT + text;
    }

    private static List<SpeechMethodState> inUse(SpeechRole role) {
        return role.methods().stream()
                            .filter(state -> state.allowed() && state.reason() != SpeechUnavailableReason.CONSENT_MISSING)
                            .toList();
    }

    private static String allowedText(String locale, SpeechRole role) {
        var names = inUse(role).stream().map(state -> shortName(locale, state.method())).toList();
        return MessageCatalogue.format(locale, "onboard.roles.speech.allowed",
                            Map.of("count", names.size(), PARAM_METHODS, String.join(", ", names)));
    }

    private static String shortName(String locale, SpeechMethod method) {
        return MessageCatalogue.format(locale, "common.transcribe.method_short", Map.of(METHOD, method.wireValue()));
    }

    private static String factLine(String locale, String label, String value) {
        return MessageCatalogue.format(locale, FACT_LINE, Map.of(LABEL, label, VALUE, value));
    }

    private static @Nullable SpeechRole roleOf(StateDialogue.Frame frame) {
        var role = JsonTree.asObject(frame.facts().get(SpeechRole.MEMBER));
        return role != null ? SpeechRole.fromMap(role) : null;
    }
}
