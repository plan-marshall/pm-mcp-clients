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
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;

/**
 * What the terminal says about the move of the tokens from one store to another, before it and after it
 * ({@code 07-transcripts-steps-4-7.adoc#t-store-move}).
 */
@UtilityClass
public class StoreMove {

    static final String CONFIRM_STATE = "store.confirm-move";
    static final String CHOOSE_STATE = "store.choose";
    static final String UNAVAILABLE_STATE = "store.unavailable";
    private static final String RECORD_STATE = "store.record";
    private static final String CURRENT = "current";
    private static final String STORE_PREFIX = "store.";
    private static final String KEYS = "onboard.store.confirm-move.";
    private static final List<String> FIELDS = List.of("from", "to", "count");

    /**
     * @param locale the interface locale
     * @param frame  a state of the dialogue
     * @return the lines the confirmation of a move stands on; empty for any other state
     */
    static List<String> content(String locale, StateDialogue.Frame frame) {
        if (!CONFIRM_STATE.equals(frame.stateId()) || !namesTheMove(frame.facts())) {
            return List.of();
        }
        var lines = new ArrayList<String>();
        for (var row : List.of("moves", "each", "if_stopped")) {
            lines.add(MessageCatalogue.format(locale, "onboard.state.fact_line", Map.of(
                                "label", MessageCatalogue.format(locale, KEYS + row, Map.of()),
                                "value", MessageCatalogue.format(locale, KEYS + row + "_value", frame.facts()))));
        }
        return lines;
    }

    /**
     * @param locale      the interface locale
     * @param lastStateId the last state of a later run of the credentials before it returned to the settings
     * @param run         what the run answered at the choice of the store and at the confirmation of a move
     * @return what the run did: the move with both stores, that the tokens were there already, or that it was
     *         left without a choice; {@code null} where the run says none of them
     */
    public static @Nullable String result(String locale, String lastStateId, Run run) {
        if (!lastStateId.startsWith(STORE_PREFIX)) {
            return null;
        }
        if (namesTheMove(run.move())) {
            return MessageCatalogue.format(locale, "onboard.store.move.done", run.move());
        }
        if (run.chosen() == null) {
            return MessageCatalogue.format(locale, "operator.settings.no_setting", Map.of());
        }
        // A chosen store that was recorded without a move is the one the tokens are in.
        return run.chosen().equals(run.recorded()) || RECORD_STATE.equals(lastStateId)
                            ? MessageCatalogue.format(locale, "onboard.store.choose.unchanged", Map.of("store", run.chosen()))
                            : null;
    }

    /**
     * What a later run of the credentials answered so far.
     *
     * @param recorded the store the tokens were in when it was asked; {@code null} where the state named none
     * @param chosen   the store that was chosen last; {@code null} where the choice was left
     * @param move     the facts of the move that was confirmed; empty where none was, or where it failed
     */
    public record Run(@Nullable String recorded, @Nullable String chosen, Map<String, Object> move) {

        static final Run NONE = new Run(null, null, Map.of());

        /**
         * @param stateId the state that is answered
         * @param facts   its facts
         * @param body    the answer, its link among it
         * @return the run with this answer
         */
        Run answered(String stateId, Map<String, Object> facts, Map<String, Object> body) {
            var link = String.valueOf(body.get("link"));
            if (CONFIRM_STATE.equals(stateId)) {
                return new Run(recorded, chosen, "move".equals(link) ? facts : Map.of());
            }
            if (!CHOOSE_STATE.equals(stateId)) {
                return this;
            }
            var store = body.get(CURRENT) instanceof String named ? named : link;
            return new Run(facts.get(CURRENT) instanceof String current ? current : null,
                                "back".equals(link) ? null : store, Map.of());
        }

        /** @return the run at a state that asks for the store again, or says that it does not work: nothing was moved */
        Run at(String stateId) {
            return CHOOSE_STATE.equals(stateId) || UNAVAILABLE_STATE.equals(stateId) ? new Run(recorded, chosen, Map.of()) : this;
        }
    }

    private static boolean namesTheMove(Map<String, Object> facts) {
        return facts.keySet().containsAll(FIELDS);
    }
}
