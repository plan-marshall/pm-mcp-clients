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

import java.io.IOException;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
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
     * @param map the JSON object
     * @return the record
     * @throws IOException if the object carries no outcome or a time that is none
     */
    public static ProcessEnded fromMap(Map<String, Object> map) throws IOException {
        var outcome = JsonTree.string(map, FIELD_OUTCOME);
        if (outcome == null) {
            throw new JsonFormatException("Missing outcome in ProcessEnded");
        }
        return new ProcessEnded(outcome, JsonTree.string(map, FIELD_REASON), instant(JsonTree.string(map, FIELD_ENDED_AT)));
    }

    private static @Nullable Instant instant(@Nullable String iso) throws JsonFormatException {
        if (iso == null) {
            return null;
        }
        try {
            return Instant.parse(iso);
        } catch (DateTimeException _) {
            throw new JsonFormatException("Malformed ended_at in ProcessEnded");
        }
    }
}
