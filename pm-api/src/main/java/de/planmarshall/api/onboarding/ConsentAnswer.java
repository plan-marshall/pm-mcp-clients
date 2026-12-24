/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.onboarding;

import org.jspecify.annotations.Nullable;

/**
 * One answer of a consent state, named as the link the state offers for it (UC-ONB-1, design
 * Consents, The Consent State).
 */
public enum ConsentAnswer {

    /** The action runs this time. */
    YES("yes"),

    /** The action runs and the consent is remembered. */
    YES_REMEMBER("yes_remember"),

    /** Nothing is looked at, nothing is run, nothing is recorded. */
    NO("no");

    private final String wireValue;

    ConsentAnswer(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * @return the id of the link that gives the answer, e.g. {@code yes_remember}
     */
    public String wireValue() {
        return wireValue;
    }

    /**
     * Resolves an answer from the id of its link.
     *
     * @param value the link id
     * @return the answer, or {@code null} if unmatched
     */
    public static @Nullable ConsentAnswer fromWire(@Nullable String value) {
        for (var answer : values()) {
            if (answer.wireValue.equals(value)) {
                return answer;
            }
        }
        return null;
    }
}
