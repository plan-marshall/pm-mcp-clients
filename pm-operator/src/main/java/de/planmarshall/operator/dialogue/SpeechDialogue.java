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

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.speech.LocalSpeechModel;
import de.planmarshall.api.speech.SpeechMethod;
import de.planmarshall.api.speech.SpeechMethodState;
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
    static final String LINK_DICTATION = "dictation";

    /** The parameter of the chosen methods. */
    static final String PARAM_METHODS = "methods";

    /** The parameter of the local model's file. */
    static final String PARAM_MODEL_PATH = "model_path";

    /** The parameter of the chosen provider. */
    static final String PARAM_PROVIDER_ID = "provider_id";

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
     * One provider the choice offers.
     *
     * @param id   the provider's id, which the choice sends
     * @param name the provider's name, which the prompt shows
     */
    record Provider(String id, String name) {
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
     * @return the lines of the choice: that the terminal records no audio, and each method with
     *         where what is dictated goes
     */
    static List<String> choiceContent(String locale) {
        var lines = new ArrayList<String>();
        lines.add(MessageCatalogue.format(locale, "onboard.roles.speech.terminal_note", Map.of()));
        var number = 1;
        for (var method : SpeechMethod.values()) {
            lines.add(number + ") " + MessageCatalogue.format(locale, KEY_METHOD, Map.of(METHOD, method.wireValue())));
            lines.add("   " + where(locale, method, null));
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
     * @param names  names the prompt returned
     * @return the methods they name, in the order of the contract
     */
    static List<SpeechMethod> methodsOf(String locale, List<?> names) {
        var all = methodNames(locale);
        var methods = new ArrayList<SpeechMethod>();
        for (var method : SpeechMethod.values()) {
            if (names.contains(all.get(method.ordinal()))) {
                methods.add(method);
            }
        }
        return methods;
    }

    /**
     * @param locale the interface locale
     * @param frame  the state of the choice
     * @return the names of the methods the machine allows already, which the prompt preselects
     */
    static List<String> allowedNames(String locale, StateDialogue.Frame frame) {
        var role = SpeechRole.fromMap(Map.of(PARAM_METHODS, frame.facts().getOrDefault(PARAM_METHODS, List.of())));
        var all = methodNames(locale);
        return role.allowed().stream().map(method -> all.get(method.ordinal())).toList();
    }

    /**
     * @param locale the interface locale
     * @param frame  the state of the choice
     * @return the names of the methods the state can allow, in the order of the contract: a speech
     *         provider only where the state offers one to choose
     */
    static List<String> offeredNames(String locale, StateDialogue.Frame frame) {
        var names = new ArrayList<>(methodNames(locale));
        if (providers(frame).isEmpty()) {
            names.remove(SpeechMethod.PROVIDER.ordinal());
        }
        return names;
    }

    /**
     * @param providers the providers a state offers
     * @return one label per provider, at its position and no two alike, so that a label names one
     *         provider: the name, with the id where a name is shared; with the id of every provider
     *         where a name reads like the label of another one
     */
    static List<String> providerLabels(List<Provider> providers) {
        var labels = new ArrayList<String>();
        for (var provider : providers) {
            var shared = providers.stream().filter(other -> other.name().equals(provider.name())).count() > 1;
            labels.add(shared ? labelWithId(provider) : provider.name());
        }
        return labels.stream().distinct().count() == labels.size()
                            ? labels
                            : providers.stream().map(SpeechDialogue::labelWithId).toList();
    }

    private static String labelWithId(Provider provider) {
        return provider.name() + " (" + TerminalSanitizer.sanitizeLine(provider.id()) + ")";
    }

    /**
     * @param frame a state
     * @return what an answer to the state sends beside its link: the kind of the consent a frame of
     *         the walk asks, so that the answer is one to the consent the operator saw
     */
    static Map<String, Object> consentBody(StateDialogue.Frame frame) {
        return inWalk(frame.stateId()) && frame.facts().get(FACT_KIND) instanceof String kind
                            ? Map.of(FACT_KIND, kind)
                            : Map.of();
    }

    /**
     * @param frame the state of the choice
     * @return the providers the state offers
     */
    static List<Provider> providers(StateDialogue.Frame frame) {
        var providers = new ArrayList<Provider>();
        var reported = JsonTree.asArray(frame.facts().get("providers"));
        if (reported == null) {
            return providers;
        }
        for (var item : reported) {
            var entry = JsonTree.asObject(item);
            var id = entry != null ? JsonTree.string(entry, "id") : null;
            if (id != null) {
                var name = JsonTree.string(entry, "name");
                providers.add(new Provider(id, TerminalSanitizer.sanitizeLine(name != null ? name : id)));
            }
        }
        return providers;
    }

    /**
     * @param locale the interface locale
     * @param frame  a consent state
     * @return for a consent that sends what is dictated: what it allows, where that goes and what
     *         never happens; no line for any other state
     */
    static List<String> consentContent(String locale, StateDialogue.Frame frame) {
        var method = SpeechMethod.fromWire(frame.facts().get(METHOD) instanceof String wire ? wire : null);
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
                                where(locale, method, frame.facts().get(PROVIDER) instanceof String name ? name : null)));
            lines.add(factLine(locale, MessageCatalogue.format(locale, "common.consent.field.never", Map.of()),
                                MessageCatalogue.format(locale, "common.transcribe.never", Map.of())));
        }
        return lines;
    }

    /**
     * @param locale the interface locale
     * @param frame  a state
     * @return the line of the speech role where the state is the overview that opens its choice,
     *         or {@code null}
     */
    static @Nullable String overviewLine(String locale, StateDialogue.Frame frame) {
        var role = roleOf(frame);
        if (role == null || frame.links().stream().noneMatch(link -> LINK_DICTATION.equals(link.id()))) {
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
        lines.add(mark + factLine(locale, MessageCatalogue.format(locale, "onboard.link.dictation", Map.of()),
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
                            && (METHOD.equals(fact) || PROVIDER.equals(fact));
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
