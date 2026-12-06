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

import java.util.Objects;

/**
 * State of a node within a plan's process tree (UC-PLN-1).
 *
 * <p>The state's glyph is not kept here: {@code pm-api} cannot see the client's glyph table, so the
 * client's {@code Glyphs} class holds the state-to-glyph mapping and its ASCII fallback for every
 * state (PLAN-240).
 */
public enum NodeState {
    DONE("done"),
    RUNNING("running"),
    WAITING_FOR_OPERATOR("waiting_for_operator"),
    FAILED("failed"),
    PLANNED("planned"),
    NOT_TAKEN("not_taken"),
    NOT_IN_PLAN("not_in_plan");

    private final String value;

    NodeState(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static NodeState fromValue(String value) {
        Objects.requireNonNull(value, "value");
        if ("waiting".equalsIgnoreCase(value) || "waiting_for_you".equalsIgnoreCase(value)) {
            return WAITING_FOR_OPERATOR;
        }
        for (var state : values()) {
            if (state.value.equalsIgnoreCase(value) || state.name().equalsIgnoreCase(value)) {
                return state;
            }
        }
        return PLANNED;
    }
}
