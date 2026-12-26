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

/**
 * What makes a watch be checked again (core's {@code review-draft.schema.json}, <em>trigger</em>).
 */
public enum WatchTrigger {

    /** The next landing of the epic. */
    LANDING("landing"),

    /** The next advance of the default branch. */
    BASE_ADVANCED("base_advanced");

    private final String wireValue;

    WatchTrigger(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * @return the wire name, e.g. {@code base_advanced}
     */
    public String wireValue() {
        return wireValue;
    }
}
