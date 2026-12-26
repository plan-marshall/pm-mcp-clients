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
 * The closed set of the acts on one item of a register under review ({@code
 * 01-processes-and-transport.adoc#register-review}); each is the last segment of its route.
 */
public enum ReviewItemAction {

    /** Keep the item, as a finding or as a watch. */
    KEEP("keep"),

    /** Drop it, with the operator's reason. */
    DROP("drop"),

    /** Have a plan drafted for it. */
    PROMOTE("promote"),

    /** Ask to change the item, or the plan drafted for it. */
    EDIT("edit"),

    /** Send the operator's words on what to change. */
    INSTRUCT("instruct"),

    /** Take the change read back. */
    ACCEPT("accept"),

    /** Ask to instruct again in place of taking the change read back. */
    INSTRUCT_AGAIN("instruct_again"),

    /** Discard the change read back. */
    DISCARD("discard"),

    /** Stage the drafted plan. */
    STAGE("stage"),

    /** Return from the drafted plan to the item and stage nothing. */
    BACK("back");

    private final String wireValue;

    ReviewItemAction(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * @return the wire name, e.g. {@code instruct_again}
     */
    public String wireValue() {
        return wireValue;
    }
}
