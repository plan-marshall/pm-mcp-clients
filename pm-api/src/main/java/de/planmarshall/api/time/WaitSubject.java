/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.time;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * What an open wait waits for ({@code subject}, PM-WF-14).
 *
 * @param kind    the kind as the runtime wrote it; one this client does not know is kept as text
 * @param address the resource path or external link of the subject, or {@code null} where none applies
 * @param label   a display name of the subject (a reviewer, a plan), or {@code null}; it may come from
 *                outside the runtime, so a client shows it as plain text
 */
public record WaitSubject(String kind, @Nullable String address, @Nullable String label) {

    private static final String TYPE = "WaitSubject";
    private static final String FIELD_KIND = "kind";
    private static final String FIELD_ADDRESS = "address";
    private static final String FIELD_LABEL = "label";

    /**
     * @throws NullPointerException if the kind is {@code null}
     */
    public WaitSubject {
        Objects.requireNonNull(kind, FIELD_KIND);
    }

    /**
     * @return the kind, or {@code null} for a kind {@link WaitSubjectKind} does not know
     */
    public @Nullable WaitSubjectKind knownKind() {
        return WaitSubjectKind.of(kind);
    }

    /**
     * @return the subject as a JSON object; {@code address} is written as {@code null} where none applies
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_KIND, kind);
        map.put(FIELD_ADDRESS, address);
        if (label != null) {
            map.put(FIELD_LABEL, label);
        }
        return map;
    }

    /**
     * @param map the JSON object
     * @return the subject
     * @throws IOException if the kind is missing
     */
    public static WaitSubject fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        return new WaitSubject(TimeJson.text(map, FIELD_KIND, TYPE),
                TimeJson.optionalText(map, FIELD_ADDRESS, TYPE), TimeJson.optionalText(map, FIELD_LABEL, TYPE));
    }
}
