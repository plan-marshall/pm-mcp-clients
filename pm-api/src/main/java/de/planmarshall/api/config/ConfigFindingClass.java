/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.config;

import org.jspecify.annotations.Nullable;

/**
 * The consequence class of a configuration-check finding (candidate wire contract):
 * {@code refuse_lifecycle} and {@code refuse_use} are refusing classes, {@code degrade} is the
 * degradation class.
 */
public enum ConfigFindingClass {

    /** The finding prevents the lifecycle from being planned or run. */
    REFUSE_LIFECYCLE("refuse_lifecycle", true),
    /** The finding prevents the configuration from being used. */
    REFUSE_USE("refuse_use", true),
    /** The finding degrades the configuration without refusing it. */
    DEGRADE("degrade", false);

    private final String wire;
    private final boolean refusing;

    ConfigFindingClass(String wire, boolean refusing) {
        this.wire = wire;
        this.refusing = refusing;
    }

    /** @return the wire spelling of the class */
    public String wire() {
        return wire;
    }

    /** @return {@code true} for a refusing class */
    public boolean refusing() {
        return refusing;
    }

    /**
     * @param wire the wire spelling
     * @return the class, or {@code null} when unknown
     */
    public static @Nullable ConfigFindingClass fromWireOrNull(@Nullable String wire) {
        for (var value : values()) {
            if (value.wire.equals(wire)) {
                return value;
            }
        }
        return null;
    }
}
