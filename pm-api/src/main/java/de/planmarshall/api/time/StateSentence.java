/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.time;

import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The state of a plan in one sentence, as a row of a list says it (PM-WF-14): derived from what the row
 * carries, its activity ({@code phase_state}) and the short form of its first open wait. The wait whose
 * group counts the present second speaks, so the sentence and the parts of the time never disagree.
 * <p>
 * The web client derives the same sentence in TypeScript; one table of cases holds both to one result.
 *
 * @param key        the catalogue key of the sentence
 * @param pausing    whether the plan is pausing, so that its point stands before the sentence
 * @param alsoPaused whether the plan is paused beside the wait that speaks
 * @param timeFrom   which instant the time of the sentence counts from
 */
public record StateSentence(String key, boolean pausing, boolean alsoPaused, TimeFrom timeFrom) {

    private static final String STATE_HELD = "held";
    private static final String STATE_PAUSING = "pausing";
    private static final String STATE_PAUSED = "paused";
    private static final String STATE_WAITING_FOR_YOU = "waiting_for_you";
    private static final String STATE_PREFIX = "state.plan.";
    private static final String NOW_PREFIX = "common.time.now.";
    private static final String KEY_HELD = "common.time.state.held";
    private static final String KEY_DECISION = "common.time.state.decision";
    private static final String KEY_BUILD = "common.time.state.build";
    private static final String KEY_UNRECORDED = "common.time.state.unrecorded";
    private static final String WORKS = NOW_PREFIX + "runtime";
    /** The reasons of a wait for the operator that are a hold, not a question. */
    static final Set<String> HOLD_REASONS = Set.of("integrity_hold", "condition_hold", "stalled");

    /**
     * The instant the time of a sentence counts from.
     */
    public enum TimeFrom {
        /** The start of the row's wait ({@code wait.since}). */
        WAIT("wait"),
        /** The instant the plan entered its state ({@code state_entered_at}). */
        STATE("state"),
        /** The hold's own record in what needs the operator, because the row's wait is another one. */
        HOLD("hold");

        private final String wire;

        TimeFrom(String wire) {
            this.wire = wire;
        }

        /**
         * @return the name the table of cases uses
         */
        public String wire() {
            return wire;
        }
    }

    /**
     * Derives the sentence of a row.
     *
     * @param phaseState    the plan's activity, or {@code null} where the runtime sends none
     * @param wait          the short form of the plan's first open wait, or {@code null} while nothing waits
     * @param decisionKnown whether the place knows that what waits for the operator is a decision
     * @param unmeasured    whether the row says that the state waits for something no writer recorded
     *                      ({@code unmeasured: true}); where nothing else speaks, the plan then waits and
     *                      does not work
     * @return the sentence
     */
    public static StateSentence of(@Nullable String phaseState, @Nullable OpenWait wait, boolean decisionKnown,
                                   boolean unmeasured) {
        var group = wait != null ? TimeGroup.of(wait.group()) : null;
        var hold = wait != null && group == TimeGroup.OPERATOR && HOLD_REASONS.contains(wait.reason());
        if (STATE_HELD.equals(phaseState)) {
            return new StateSentence(KEY_HELD, false, false, hold ? TimeFrom.WAIT : TimeFrom.HOLD);
        }
        if (hold) {
            return new StateSentence(KEY_HELD, false, false, TimeFrom.WAIT);
        }
        var pausing = STATE_PAUSING.equals(phaseState);
        if (wait == null) {
            var key = keyWithoutWait(phaseState, decisionKnown);
            return new StateSentence(unmeasured && WORKS.equals(key) ? KEY_UNRECORDED : key, pausing, false,
                    TimeFrom.STATE);
        }
        if (group == null) {
            var key = phaseState != null ? STATE_PREFIX + phaseState : nowOf(TimeGroup.RUNTIME);
            return new StateSentence(key, pausing, false, TimeFrom.WAIT);
        }
        var alsoPaused = STATE_PAUSED.equals(phaseState) && group != TimeGroup.PAUSED;
        return new StateSentence(keyOf(group, decisionKnown), pausing, alsoPaused, TimeFrom.WAIT);
    }

    /**
     * @param phaseState    the plan's activity, or {@code null}
     * @param decisionKnown whether what waits for the operator is known to be a decision
     * @return the sentence of a row that carries no wait
     */
    private static String keyWithoutWait(@Nullable String phaseState, boolean decisionKnown) {
        if (STATE_PAUSED.equals(phaseState)) {
            return nowOf(TimeGroup.PAUSED);
        }
        if (STATE_WAITING_FOR_YOU.equals(phaseState)) {
            return keyOf(TimeGroup.OPERATOR, decisionKnown);
        }
        return nowOf(TimeGroup.RUNTIME);
    }

    /**
     * @param group         the group the present second counts for
     * @param decisionKnown whether what waits for the operator is known to be a decision
     * @return the sentence of that group
     */
    private static String keyOf(TimeGroup group, boolean decisionKnown) {
        if (group == TimeGroup.OPERATOR && decisionKnown) {
            return KEY_DECISION;
        }
        return group == TimeGroup.BUILD ? KEY_BUILD : nowOf(group);
    }

    /**
     * @param group a group of the time
     * @return the key of the words that say the group holds the plan now
     */
    private static String nowOf(TimeGroup group) {
        return NOW_PREFIX + group.wire();
    }
}
