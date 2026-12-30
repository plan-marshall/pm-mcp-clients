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
 * The eight groups a second of a plan is counted in ({@code split[].group}, PM-WF-14), in the order
 * a client lists them: what the operator can change first. What nobody recorded is no group; it is
 * {@link Unmeasured}.
 * <p>
 * The list is closed for the words and signs a client has; a record keeps the group as the runtime
 * wrote it, so a group this list does not know is still read ({@link #of} answers {@code null}).
 */
public enum TimeGroup {
    /** The plan waited for the operator: a question or a blocking hold. */
    OPERATOR("operator"),
    /** A build or test run that the runtime started ran, or waited for a build slot. */
    BUILD("build"),
    /** A model worked on a task of the plan. */
    MODELS("models"),
    /** The plan waited for something outside the machine: CI, a review, the merge queue, a provider. */
    EXTERNAL("external"),
    /** Another plan had to merge or end first. */
    OTHER_WORK("other_work"),
    /** The operator paused the plan and nothing waited for the operator. */
    PAUSED("paused"),
    /** The machine was asleep or off. */
    ASLEEP("asleep"),
    /** What the runtime did itself between two steps. */
    RUNTIME("runtime");

    private final String wire;

    TimeGroup(String wire) {
        this.wire = wire;
    }

    /**
     * @return the group as the runtime writes it
     */
    public String wire() {
        return wire;
    }

    /**
     * @return the sign of the group
     */
    public String sign() {
        return switch (this) {
            case OPERATOR -> "!";
            case BUILD -> "\u2261";
            case MODELS -> "\u25b6";
            case EXTERNAL -> "\u2197";
            case OTHER_WORK -> "\u00bb";
            case PAUSED -> "\u2016";
            case ASLEEP -> "z";
            case RUNTIME -> "\u00b7";
        };
    }

    /**
     * @return the sign of the group where UTF-8 is missing
     */
    public String plainSign() {
        return switch (this) {
            case OPERATOR -> "!";
            case BUILD -> "=";
            case MODELS -> "|";
            case EXTERNAL -> "@";
            case OTHER_WORK -> "&";
            case PAUSED -> "||";
            case ASLEEP -> "z";
            case RUNTIME -> "-";
        };
    }

    /**
     * @param wire a group as the runtime wrote it, may be {@code null}
     * @return the group, or {@code null} for a group this list does not know
     */
    public static @Nullable TimeGroup of(@Nullable String wire) {
        for (var group : values()) {
            if (group.wire.equals(wire)) {
                return group;
            }
        }
        return null;
    }
}
