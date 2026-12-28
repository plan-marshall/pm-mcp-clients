/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.entry;

import org.jspecify.annotations.Nullable;

/**
 * The closed list of the verbs a request for a pairing code names, which the runtime records as the
 * {@code paired_by} of the device the redemption creates (03-web-server.adoc#web-pairing).
 */
public enum PairingVerb {

    /** The code is for a browser elsewhere: {@code web pair}, the network listener, an SSH session. */
    PAIR("pair"),

    /** The code is for the browser of this machine, which the terminal client opens itself. */
    OPEN("open");

    private final String wireValue;

    PairingVerb(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * @return the value used on the wire
     */
    public String wireValue() {
        return wireValue;
    }

    /**
     * Resolves a wire value to its verb.
     *
     * @param value the wire value ({@code pair} or {@code open})
     * @return the verb, or {@code null} when the value names none
     */
    public static @Nullable PairingVerb fromWireOrNull(@Nullable String value) {
        for (var verb : values()) {
            if (verb.wireValue.equals(value)) {
                return verb;
            }
        }
        return null;
    }
}
