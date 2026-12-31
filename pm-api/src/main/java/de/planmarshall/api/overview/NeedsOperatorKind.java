/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.overview;

import org.jspecify.annotations.Nullable;

/**
 * Closed enumeration of reasons why an item needs operator attention, in the order of the
 * specification: the decision, the waiver, any other operator wait, the holds, new findings, the
 * setup, then the machine's own items — and, after them, the client's fallback for a reason this
 * version does not know ({@link #OTHER}), which no runtime serves.
 */
public enum NeedsOperatorKind {
    DECISION("decision"),
    WAIVER("waiver"),
    WAITS_FOR_YOU("waits_for_you"),
    STALLED("stalled"),
    OVERDUE("overdue"),
    CONDITION("condition"),
    INTEGRITY_HOLD("integrity_hold"),
    HELD("held"),
    LANDING_FAILED("landing_failed"),
    FINDINGS("findings"),
    SETUP("setup"),
    CREDENTIAL("credential"),
    CLEANUP_DUE("cleanup_due"),
    DISK_SHORT("disk_short"),
    KIT_REFUSED("kit_refused"),

    /**
     * The word for a reason this version does not know: a runtime that serves a kind added after
     * this client was built still renders a row (04-console.adoc#pushed), instead of failing the
     * whole list. No runtime serves this value.
     */
    OTHER("other");

    private final String value;

    NeedsOperatorKind(String value) {
        this.value = value;
    }

    /**
     * @return the wire string value
     */
    public String value() {
        return value;
    }

    /**
     * Resolves an enum constant from its wire string value, accepting the specification's spellings
     * of the two waits a decision can ask ({@code waiver_request}, {@code operator_wait}) beside the
     * values this enum has always served, and reading {@code integrity_pause}, the spelling written
     * before, as {@link #INTEGRITY_HOLD}.
     *
     * @param value wire string
     * @return enum constant, or {@code null} if unmatched
     */
    public static @Nullable NeedsOperatorKind fromValue(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        var name = value.trim();
        if ("waiver_request".equalsIgnoreCase(name)) {
            return WAIVER;
        }
        if ("operator_wait".equalsIgnoreCase(name)) {
            return WAITS_FOR_YOU;
        }
        if ("integrity_pause".equalsIgnoreCase(name)) {
            return INTEGRITY_HOLD;
        }
        for (NeedsOperatorKind kind : values()) {
            if (kind.value.equalsIgnoreCase(name) || kind.name().equalsIgnoreCase(name)) {
                return kind;
            }
        }
        return null;
    }

    /**
     * Resolves an enum constant from its wire string value for a client that must keep rendering: a
     * kind this version does not know resolves to {@link #OTHER}, so one new runtime kind never
     * fails the whole list.
     *
     * @param value wire string
     * @return the enum constant, or {@link #OTHER} for a value this version does not know
     */
    public static NeedsOperatorKind fromWireOrOther(@Nullable String value) {
        var kind = fromValue(value);
        return kind != null ? kind : OTHER;
    }

    /**
     * Resolves an enum constant or throws IllegalArgumentException.
     *
     * @param value wire string
     * @return enum constant
     */
    public static NeedsOperatorKind parse(String value) {
        var kind = fromValue(value);
        if (kind == null) {
            throw new IllegalArgumentException("Unknown NeedsOperatorKind: " + value);
        }
        return kind;
    }
}
