/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.control;

import org.jspecify.annotations.Nullable;

/**
 * Closed enumeration of what holds a plan, an epic, or a landing (UC-CTL-4).
 *
 * <p>A hold is exactly one of these six kinds; a paused plan is no hold, since pausing is the
 * operator's own choice and the plan shows it by its state. {@link #OVERDUE} is the hold of a plan
 * or an epic whose stall-watched wait passed its bound: the wait goes on, and the hold names what
 * it awaits ({@link HoldRecord#awaited()}).
 */
public enum HoldKind {
    STALLED("stalled"),
    OVERDUE("overdue"),
    CONDITION("condition"),
    INTEGRITY_HOLD("integrity_hold"),
    HELD("held"),
    LANDING_FAILED("landing_failed");

    /** The spelling of {@link #INTEGRITY_HOLD} that records and events written before carry. */
    private static final String LEGACY_INTEGRITY_PAUSE = "integrity_pause";

    private final String value;

    HoldKind(String value) {
        this.value = value;
    }

    /**
     * @return the wire string value
     */
    public String value() {
        return value;
    }

    /**
     * Resolves an enum constant from its wire string value, reading the spelling a record or an event
     * carried before ({@code integrity_pause}) as {@link #INTEGRITY_HOLD}; only {@code integrity_hold}
     * is ever written.
     *
     * @param value wire string
     * @return enum constant, or {@code null} if unmatched
     */
    public static @Nullable HoldKind fromValue(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (LEGACY_INTEGRITY_PAUSE.equalsIgnoreCase(value.trim())) {
            return INTEGRITY_HOLD;
        }
        for (HoldKind kind : values()) {
            if (kind.value.equalsIgnoreCase(value) || kind.name().equalsIgnoreCase(value)) {
                return kind;
            }
        }
        return null;
    }

    /**
     * Resolves an enum constant or throws.
     *
     * @param value wire string
     * @return enum constant
     */
    public static HoldKind parse(String value) {
        var kind = fromValue(value);
        if (kind == null) {
            throw new IllegalArgumentException("Unknown HoldKind: " + value);
        }
        return kind;
    }
}
