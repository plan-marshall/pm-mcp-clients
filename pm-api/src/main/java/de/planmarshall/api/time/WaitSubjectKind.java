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
 * What an open wait waits for ({@code subject.kind}, PM-WF-14). A record keeps the kind as the runtime
 * wrote it, so a kind this list does not know is still read ({@link #of} answers {@code null}).
 */
public enum WaitSubjectKind {
    /** A task of the plan. */
    TASK("task"),
    /** A job of the runtime. */
    JOB("job"),
    /** A decision the operator is asked. */
    DECISION("decision"),
    /** A hold. */
    HOLD("hold"),
    /** A pull request. */
    PR("pr"),
    /** A reviewer or a review bot. */
    REVIEWER("reviewer"),
    /** Another plan. */
    PLAN("plan"),
    /** A lease. */
    LEASE("lease"),
    /** A provider. */
    PROVIDER("provider"),
    /** A state of the plan. */
    STATE("state"),
    /** The machine. */
    MACHINE("machine");

    private final String wire;

    WaitSubjectKind(String wire) {
        this.wire = wire;
    }

    /**
     * @return the kind as the runtime writes it
     */
    public String wire() {
        return wire;
    }

    /**
     * @param wire a kind as the runtime wrote it, may be {@code null}
     * @return the kind, or {@code null} for a kind this list does not know
     */
    public static @Nullable WaitSubjectKind of(@Nullable String wire) {
        for (var kind : values()) {
            if (kind.wire.equals(wire)) {
                return kind;
            }
        }
        return null;
    }
}
