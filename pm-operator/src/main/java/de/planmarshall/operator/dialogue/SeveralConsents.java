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
import de.planmarshall.operator.TerminalSanitizer;

/**
 * A state that asks two consents, the model probes and the steward's advice
 * ({@code doc/design/terminal-client/06-transcripts-steps-1-3.adoc#t-models}): each is shown with what it
 * runs and with its own tokens, and each is a question of its own. The second one is asked only after a yes
 * to the first, and a no to it goes on without the advice.
 */
final class SeveralConsents {

    private static final String YES = "yes";
    private static final String REMEMBER = "yes_remember";
    private static final String NO = "no";
    private static final String NO_ADVICE = "no_advice";
    private static final String KIND = "kind";
    private static final String TOKENS = "tokens";
    private static final String TOKENS_UNKNOWN = "common.consent.tokens.unknown";

    private final StateDialogue dialogue;
    private final List<Map<String, Object>> consents;
    /** Whether the state offers the way out of a later run beside the answers. */
    private final boolean leaves;

    private SeveralConsents(StateDialogue dialogue, List<Map<String, Object>> consents, boolean leaves) {
        this.dialogue = dialogue;
        this.consents = consents;
        this.leaves = leaves;
    }

    /**
     * @param link  the link the answers lead to
     * @param value the body that goes with it: the kinds that are remembered, where there are any
     */
    record Answer(String link, Map<String, Object> value) {
    }

    /**
     * @param dialogue the dialogue that shows the state
     * @param frame    a state
     * @return its consents, or {@code null} where it asks one or none
     */
    static @Nullable SeveralConsents of(StateDialogue dialogue, StateDialogue.Frame frame) {
        var consents = new ArrayList<Map<String, Object>>();
        if (frame.facts().get("consents") instanceof List<?> items) {
            for (var item : items) {
                var consent = JsonTree.asObject(item);
                if (consent != null && consent.get(KIND) instanceof String) {
                    consents.add(consent);
                }
            }
        }
        var links = frame.links().stream().map(StateDialogue.Link::id).toList();
        return consents.size() == 2 && links.containsAll(List.of(YES, NO, NO_ADVICE))
                            ? new SeveralConsents(dialogue, consents, links.contains(StateDialogue.STEP_OUT)) : null;
    }

    /** @return each consent under its number, with what it runs and its own tokens */
    List<String> content() {
        var lines = new ArrayList<String>();
        for (var index = 0; index < consents.size(); index++) {
            var consent = consents.get(index);
            lines.add(index + 1 + "  " + title(text(consent, KIND)));
            var runs = runs(consent);
            if (!runs.isEmpty()) {
                lines.add(line("runs", runs));
            }
            var tokens = text(consent, TOKENS);
            if (!tokens.isEmpty()) {
                // The one text a runtime writes in words is said in the language of the dialogue.
                lines.add(line(TOKENS, MessageCatalogue.format("en", TOKENS_UNKNOWN, Map.of()).equals(tokens)
                                    ? say(TOKENS_UNKNOWN, Map.of()) : words(tokens)));
            }
        }
        return lines;
    }

    /**
     * Asks one consent after the other.
     *
     * @param prompt the prompt of the state
     * @return what the answers lead to
     */
    Answer ask(ChoicePrompt prompt) {
        var remembered = new ArrayList<String>();
        var used = ask(prompt, 0, "operator.dialogue.not_now", remembered);
        if (NO.equals(used) || StateDialogue.STEP_OUT.equals(used)) {
            return new Answer(used, Map.of());
        }
        var advice = ask(prompt, 1, "operator.dialogue.no_advice", remembered);
        if (StateDialogue.STEP_OUT.equals(advice)) {
            return new Answer(advice, Map.of());
        }
        return new Answer(NO.equals(advice) ? NO_ADVICE : YES,
                            remembered.isEmpty() ? Map.of() : Map.of("remember", List.copyOf(remembered)));
    }

    private String ask(ChoicePrompt prompt, int index, String no, List<String> remembered) {
        var kind = text(consents.get(index), KIND);
        var choices = new ArrayList<>(List.of(
                            new ChoicePrompt.StateChoice(YES, say("operator.dialogue.yes", Map.of()), null, false),
                            new ChoicePrompt.StateChoice(REMEMBER, say("operator.dialogue.yes_remember", Map.of()), null, false),
                            new ChoicePrompt.StateChoice(NO, say(no, Map.of()), null, false)));
        if (leaves) {
            choices.add(new ChoicePrompt.StateChoice(StateDialogue.STEP_OUT,
                                StateDialogue.inLowerCase(say("onboard.link.step_out", Map.of())),
                                say("operator.key.back", Map.of()), false));
        }
        var answer = prompt.askStateConsent(choices,
                            index + 1 + "  " + say("onboard.catalogue.consent.ask." + kind, Map.of()));
        if (REMEMBER.equals(answer)) {
            remembered.add(kind);
        }
        return answer;
    }

    private String title(String kind) {
        var own = "onboard.catalogue.consent.item." + kind;
        var unnamed = own + "_unnamed";
        return say(MessageCatalogue.hasKey(dialogue.locale(), unnamed) ? unnamed : own, Map.of());
    }

    private String runs(Map<String, Object> consent) {
        var role = text(consent, "role");
        return role.isEmpty() ? words(text(consent, "runs"))
                            : say("common.consent.runs.role", Map.of("role", words(role), "harness", words(text(consent, "harness")),
                            "model", words(text(consent, "model"))));
    }

    private String words(String value) {
        var text = StateDialogue.rendered(dialogue.locale(), value);
        return TerminalSanitizer.sanitizeLine(text == null ? value : text);
    }

    private String line(String field, String value) {
        return say("onboard.state.fact_line", Map.of("label", say("common.consent.field." + field, Map.of()), "value", value));
    }

    private String say(String key, Map<String, ?> arguments) {
        return MessageCatalogue.format(dialogue.locale(), key, arguments);
    }

    private static String text(Map<String, Object> consent, String field) {
        return consent.get(field) instanceof String value ? value.strip() : "";
    }
}
