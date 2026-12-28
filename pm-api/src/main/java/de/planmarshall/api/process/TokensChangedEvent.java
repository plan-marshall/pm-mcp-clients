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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * The tokens a plan or an epic used so far changed ({@code tokens.changed}, PM-ARCH-11). A figure that is
 * not measured is absent, never zero.
 *
 * @param totalTokens the tokens in all, or {@code null} when none is measured
 * @param tokensIn    the tokens read, or {@code null} when none is measured
 * @param tokensOut   the tokens written, or {@code null} when none is measured
 * @param coverage    how many tasks the figures cover: {@code tasks_total} and {@code tasks_measured}
 */
public record TokensChangedEvent(
        @Nullable Long totalTokens,
        @Nullable Long tokensIn,
        @Nullable Long tokensOut,
        Map<String, Integer> coverage) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.TOKENS_CHANGED.wire();

    private static final String TYPE = "TokensChangedEvent";
    private static final String FIELD_COVERAGE = "coverage";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public TokensChangedEvent {
        coverage = Map.copyOf(Objects.requireNonNull(coverage, FIELD_COVERAGE));
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        if (totalTokens != null) {
            map.put("total_tokens", totalTokens);
        }
        if (tokensIn != null) {
            map.put("tokens_in", tokensIn);
        }
        if (tokensOut != null) {
            map.put("tokens_out", tokensOut);
        }
        map.put(FIELD_COVERAGE, coverage);
        return map;
    }

    /**
     * @return the payload as JSON
     */
    public String toJson() {
        return EventPayloads.write(toMap());
    }

    /**
     * @param map the payload
     * @return the record
     * @throws IOException if a required member is missing, a member has another type, or the payload
     *                     carries a member the catalogue does not give this event
     */
    public static TokensChangedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.TOKENS_CHANGED, map, TYPE);
        return new TokensChangedEvent(
                EventPayloads.optionalLong(map, "total_tokens", TYPE),
                EventPayloads.optionalLong(map, "tokens_in", TYPE),
                EventPayloads.optionalLong(map, "tokens_out", TYPE),
                EventPayloads.counts(map, FIELD_COVERAGE, TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static TokensChangedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
