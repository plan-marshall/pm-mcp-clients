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
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * The time of one wait reason ({@code reasons[]}, PM-WF-14). Reasons may overlap, so their times are
 * never added.
 *
 * @param reason  the reason as the runtime wrote it; one this client does not know is kept as text
 * @param seconds the time in waits of that reason, to the millisecond
 * @param count   how many waits of that reason there were
 */
public record ReasonTime(String reason, Duration seconds, long count) {

    private static final String TYPE = "ReasonTime";
    private static final String FIELD_REASON = "reason";
    private static final String FIELD_SECONDS = "seconds";
    private static final String FIELD_COUNT = "count";

    /**
     * @throws NullPointerException if the reason or its time is {@code null}
     */
    public ReasonTime {
        Objects.requireNonNull(reason, FIELD_REASON);
        Objects.requireNonNull(seconds, FIELD_SECONDS);
    }

    /**
     * @return the reason, or {@code null} for a reason {@link WaitReason} does not know
     */
    public @Nullable WaitReason knownReason() {
        return WaitReason.of(reason);
    }

    /**
     * @return the object as JSON
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_REASON, reason);
        map.put(FIELD_SECONDS, TimeJson.write(seconds));
        map.put(FIELD_COUNT, count);
        return map;
    }

    /**
     * @param map the JSON object
     * @return the record
     * @throws IOException if the reason or its time is missing or malformed
     */
    public static ReasonTime fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        return new ReasonTime(TimeJson.text(map, FIELD_REASON, TYPE), TimeJson.seconds(map, FIELD_SECONDS, TYPE),
                TimeJson.count(map, FIELD_COUNT, TYPE));
    }
}
