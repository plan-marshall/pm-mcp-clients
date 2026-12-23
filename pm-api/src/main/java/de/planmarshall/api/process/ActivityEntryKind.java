/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.process;

import org.jspecify.annotations.Nullable;

/**
 * The kind of an entry in a worker's activity journal (PM-WORK-7, UC-PLN-1): the closed list the
 * runtime writes.
 *
 * <p>The harness's kinds are {@link #TEXT}, {@link #TOOL_CALL}, {@link #TOOL_RESULT},
 * {@link #FILE_CHANGED} (which the runtime writes too, from its own observation of the worktree) and
 * {@link #TURN}; the others are the server's own entries. A kind outside the list has no constant:
 * {@link #fromValue(String)} answers {@code null} for it, and a client shows such an entry as one it
 * does not know.
 */
public enum ActivityEntryKind {
    /** What the model wrote, cut to the runtime's bound. */
    TEXT("text"),
    /** A tool the model called, with its target. */
    TOOL_CALL("tool_call"),
    /** The size of a tool's result and whether the call failed. */
    TOOL_RESULT("tool_result"),
    /** One path of the worktree that changed. */
    FILE_CHANGED("file_changed"),
    /** The end of a turn, with its usage and its stop reason. */
    TURN("turn"),
    /** A link of the task the worker followed. */
    LINK("link"),
    /** A question the worker asked. */
    QUESTION("question"),
    /** The worker's acknowledgement of an answer. */
    ANSWER_ACK("answer_ack"),
    /** An off-track signal with the action the server took. */
    SIGNAL("signal"),
    /** A destination the worker's egress proxy refused. */
    EGRESS("egress"),
    /** A turn that another model than the launch model answered. */
    MODEL_DIFFERS("model_differs"),
    /** The end of an attempt. */
    ATTEMPT_END("attempt_end");

    private final String value;

    ActivityEntryKind(String value) {
        this.value = value;
    }

    /**
     * @return the kind's wire value
     */
    public String value() {
        return value;
    }

    /**
     * @param value a wire value, may be {@code null}
     * @return the kind with exactly that wire value, or {@code null} for any other value
     */
    public static @Nullable ActivityEntryKind fromValue(@Nullable String value) {
        for (var kind : values()) {
            if (kind.value.equals(value)) {
                return kind;
            }
        }
        return null;
    }
}
