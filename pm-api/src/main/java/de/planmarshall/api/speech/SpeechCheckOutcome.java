/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.speech;

import org.jspecify.annotations.Nullable;

/**
 * How the check of a local speech model ended (PM-WF-24), by the names of the exits of the state
 * {@code roles.speech-check}: only {@link #FOUND} goes on to the record, every other one returns to
 * the methods with its reason.
 */
public enum SpeechCheckOutcome {

    /** The model was found and understood the sample. */
    FOUND("found", null),

    /** The program or the model file was not found. */
    NOT_FOUND("not_found", "onboard.roles.speech.model_missing"),

    /** The model was found and did not understand the sample. */
    CHECK_FAILED("check_failed", "onboard.roles.speech.sample_failed"),

    /** The check was cancelled before it ended. */
    CANCELLED("cancelled", "onboard.roles.speech.check_cancelled");

    /** The fact of {@code roles.speech} and {@code roles.speech-check} that holds the check. */
    public static final String FACT = "check";

    /** The member of the check that holds its outcome. */
    public static final String KEY_OUTCOME = "outcome";

    private final String wireValue;
    private final @Nullable String reasonKey;

    SpeechCheckOutcome(String wireValue, @Nullable String reasonKey) {
        this.wireValue = wireValue;
        this.reasonKey = reasonKey;
    }

    /**
     * @return the wire value of the outcome, e.g. {@code check_failed}
     */
    public String wireValue() {
        return wireValue;
    }

    /**
     * @return the catalogue key of the reason a client shows at the methods, or {@code null} for a
     *         check that passed
     */
    public @Nullable String reasonKey() {
        return reasonKey;
    }

    /**
     * Resolves an outcome from its wire value.
     *
     * @param value the wire value
     * @return the outcome, or {@code null} for a value this client does not know
     */
    public static @Nullable SpeechCheckOutcome fromWire(@Nullable String value) {
        for (var outcome : values()) {
            if (outcome.wireValue.equals(value)) {
                return outcome;
            }
        }
        return null;
    }
}
