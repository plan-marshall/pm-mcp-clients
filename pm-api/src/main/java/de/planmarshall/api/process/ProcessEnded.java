/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.process;

import java.time.DateTimeException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;

/**
 * How a plan ended, as its process says it once it is over ({@code ended}).
 *
 * @param outcome the outcome, the runtime's own value ({@code merged}, {@code cancelled}, ...)
 * @param reason  the reason given for the end, or {@code null}
 * @param endedAt the moment of the end, or {@code null}
 */
public record ProcessEnded(String outcome, @Nullable String reason, @Nullable Instant endedAt) {

    /** The member of the process that carries this record. */
    public static final String MEMBER = "ended";

    /** The outcome of an end that names none. */
    public static final String UNNAMED = "ended";

    private static final String FIELD_OUTCOME = "outcome";
    private static final String FIELD_REASON = "reason";
    private static final String FIELD_ENDED_AT = "ended_at";

    /**
     * @param outcome the outcome
     * @param reason  the reason, or {@code null}
     * @param endedAt the moment of the end, or {@code null}
     */
    public ProcessEnded {
        Objects.requireNonNull(outcome, FIELD_OUTCOME);
    }

    /** @return the record as a JSON object; an absent member is left out */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_OUTCOME, outcome);
        if (reason != null) {
            map.put(FIELD_REASON, reason);
        }
        if (endedAt != null) {
            map.put(FIELD_ENDED_AT, endedAt.toString());
        }
        return map;
    }

    /**
     * Reads the end of a plan. That it ended stands in the record itself, so what is missing in it or cannot
     * be read costs that part only, never the plan: an outcome reads {@value #UNNAMED}, a time as none.
     *
     * @param map the JSON object
     * @return the record
     */
    public static ProcessEnded fromMap(Map<String, Object> map) {
        var outcome = JsonTree.string(map, FIELD_OUTCOME);
        return new ProcessEnded(outcome == null || outcome.isBlank() ? UNNAMED : outcome, JsonTree.string(map, FIELD_REASON),
                instant(JsonTree.string(map, FIELD_ENDED_AT)));
    }

    private static @Nullable Instant instant(@Nullable String iso) {
        if (iso == null) {
            return null;
        }
        try {
            return Instant.parse(iso);
        } catch (DateTimeException _) {
            return null;
        }
    }
}
