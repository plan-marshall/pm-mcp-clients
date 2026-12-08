/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.system;

import org.jspecify.annotations.Nullable;

/**
 * Closed enumeration of what follows stopping the runtime daemon.
 */
public enum PostStopAction {
    EXIT("exit"),
    RESTART("restart");

    private final String value;

    PostStopAction(String value) {
        this.value = value;
    }

    /**
     * Wire value for JSON.
     *
     * @return action string
     */
    public String value() {
        return value;
    }

    /**
     * Resolves from string.
     *
     * @param value wire representation, or {@code null}
     * @return resolved post-stop action
     */
    public static PostStopAction fromValue(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return EXIT;
        }
        for (var a : values()) {
            if (a.value.equalsIgnoreCase(value) || a.name().equalsIgnoreCase(value)) {
                return a;
            }
        }
        return EXIT;
    }

    @Override
    public String toString() {
        return value;
    }
}
