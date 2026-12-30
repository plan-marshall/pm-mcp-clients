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

import org.jspecify.annotations.Nullable;

/**
 * The reasons of a wait the runtime attributes time to ({@code waits[].reason}, {@code reasons[].reason},
 * {@code unmeasured.reasons[]}; PM-WF-14). Which group a reason counts in is the runtime's to say
 * ({@code group}); a client never maps a reason itself.
 * <p>
 * A record keeps the reason as the runtime wrote it, so a reason this list does not know is still read
 * ({@link #of} answers {@code null}).
 */
public enum WaitReason {
    /** A question, a waiver request or another wait for the operator. */
    OPERATOR_WAIT("operator_wait"),
    /** Files were changed outside the runtime. */
    INTEGRITY_HOLD("integrity_hold"),
    /** A condition holds the plan. */
    CONDITION_HOLD("condition_hold"),
    /** The plan did not move. */
    STALLED("stalled"),
    /** The operator paused the plan. */
    PAUSED("paused"),
    /** The machine slept. */
    ASLEEP("asleep"),
    /** A model works on a task. */
    MODEL_JOB("model_job"),
    /** A build of the runtime's own. */
    BUILD("build"),
    /** The checks and the analysis of a pull request. */
    CI("ci"),
    /** The merge queue. */
    MERGE_QUEUE("merge_queue"),
    /** The window in which review bots answer. */
    REVIEW_BOT_WINDOW("review_bot_window"),
    /** The rate limit of a provider. */
    PROVIDER_RATE_LIMIT("provider_rate_limit"),
    /** The turn to merge. */
    MERGE_MUTEX("merge_mutex"),
    /** A plan that must end first. */
    PREREQUISITE("prerequisite"),
    /** A git operation of the runtime. */
    GIT("git"),
    /** A step tried again because a server did not answer. */
    SERVER_RETRY("server_retry");

    private final String wire;

    WaitReason(String wire) {
        this.wire = wire;
    }

    /**
     * @return the reason as the runtime writes it
     */
    public String wire() {
        return wire;
    }

    /**
     * @param wire a reason as the runtime wrote it, may be {@code null}
     * @return the reason, or {@code null} for a reason this list does not know
     */
    public static @Nullable WaitReason of(@Nullable String wire) {
        for (var reason : values()) {
            if (reason.wire.equals(wire)) {
                return reason;
            }
        }
        return null;
    }
}
