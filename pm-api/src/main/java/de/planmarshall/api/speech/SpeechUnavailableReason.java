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
 * Why a method of the speech role the machine allows is not available (PM-WF-24).
 */
public enum SpeechUnavailableReason {

    /** The consent of the method is not given, or was withdrawn. */
    CONSENT_MISSING("consent_missing"),

    /** No local speech model was found on the machine. */
    MODEL_NOT_FOUND("model_not_found"),

    /** A local speech model was found and did not understand the sample of its check. */
    MODEL_CHECK_FAILED("model_check_failed"),

    /**
     * The engine runs no local model yet: the job launcher cannot refuse it an outbound connection, and
     * a recording that is to stay on the machine is never given to a program that could send it.
     */
    LOCAL_TRANSCRIPTION_UNAVAILABLE("local_transcription_unavailable"),

    /** The credential of the speech provider is missing. */
    CREDENTIAL_MISSING("credential_missing");

    private final String wireValue;

    SpeechUnavailableReason(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * @return the wire value of the reason, e.g. {@code model_not_found}
     */
    public String wireValue() {
        return wireValue;
    }

    /**
     * Resolves a reason from its wire value.
     *
     * @param value the wire value
     * @return the reason, or {@code null} for a value this client does not know
     */
    public static @Nullable SpeechUnavailableReason fromWire(@Nullable String value) {
        for (var reason : values()) {
            if (reason.wireValue.equals(value)) {
                return reason;
            }
        }
        return null;
    }
}
