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

import de.planmarshall.api.onboarding.ConsentKind;

/**
 * A method of the speech role: what turns the operator's dictation into text (PM-WF-24).
 */
public enum SpeechMethod {

    /** The browser's own recognition; the runtime takes no part. */
    BROWSER("browser", ConsentKind.TRANSCRIBE_BROWSER, false),

    /** A local speech model on the machine, run by the runtime. */
    LOCAL("local", ConsentKind.SCAN_SPEECH_MODEL, true),

    /** A speech provider with its own credential, called by the runtime. */
    PROVIDER("provider", ConsentKind.TRANSCRIBE_PROVIDER, true);

    private final String wireValue;
    private final ConsentKind consentKind;
    private final boolean transcribedByRuntime;

    SpeechMethod(String wireValue, ConsentKind consentKind, boolean transcribedByRuntime) {
        this.wireValue = wireValue;
        this.consentKind = consentKind;
        this.transcribedByRuntime = transcribedByRuntime;
    }

    /**
     * @return the wire value of the method, e.g. {@code local}
     */
    public String wireValue() {
        return wireValue;
    }

    /**
     * @return the kind of consent asked before the method is allowed
     */
    public ConsentKind consentKind() {
        return consentKind;
    }

    /**
     * @return {@code true} if a recording of the method is sent to the runtime's transcription
     *         route; {@code false} for the browser's own recognition, which never reaches it
     */
    public boolean transcribedByRuntime() {
        return transcribedByRuntime;
    }

    /**
     * @param kind the wire value of a consent kind
     * @return the method the consent allows, or {@code null} where the kind is none of the speech role
     */
    public static @Nullable SpeechMethod ofConsent(@Nullable String kind) {
        for (var method : values()) {
            if (method.consentKind.wireValue().equals(kind)) {
                return method;
            }
        }
        return null;
    }

    /**
     * Resolves a method from its wire value.
     *
     * @param value the wire value
     * @return the method, or {@code null} for a value this client does not know
     */
    public static @Nullable SpeechMethod fromWire(@Nullable String value) {
        for (var method : values()) {
            if (method.wireValue.equals(value)) {
                return method;
            }
        }
        return null;
    }
}
