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
    private static final String CHOOSE_STATE = "store.choose";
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
     * @param move        the facts of the move the run confirmed; empty where none was asked
     * @param asked       the store the verb asked for, or {@code null}
     * @return what the run did: the move with both stores, or that the tokens were there already;
     *         {@code null} where the run says neither
     */
    public static @Nullable String result(String locale, String lastStateId, Map<String, Object> move,
                        @Nullable String asked) {
        if (!lastStateId.startsWith(STORE_PREFIX)) {
            return null;
        }
        if (!CHOOSE_STATE.equals(lastStateId)) {
            return namesTheMove(move) ? MessageCatalogue.format(locale, "onboard.store.move.done", move) : null;
        }
        return asked == null ? null
                            : MessageCatalogue.format(locale, "onboard.store.choose.unchanged", Map.of("store", asked));
    }

    private static boolean namesTheMove(Map<String, Object> facts) {
        return facts.keySet().containsAll(FIELDS);
    }
}
