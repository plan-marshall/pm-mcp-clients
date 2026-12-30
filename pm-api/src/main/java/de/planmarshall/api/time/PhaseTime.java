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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * The time of one phase over all its runs ({@code phases[]}, PM-WF-14).
 *
 * @param phase      the phase
 * @param runs       how often the phase ran
 * @param total      the time of all its runs, to the millisecond
 * @param split      the time per group
 * @param unmeasured the time in a wait nobody recorded, or {@code null} where there is none
 */
public record PhaseTime(String phase, long runs, Duration total, List<TimeShare> split,
                        @Nullable Unmeasured unmeasured) {

    private static final String TYPE = "PhaseTime";
    private static final String FIELD_PHASE = "phase";
    private static final String FIELD_RUNS = "runs";

    /**
     * @throws NullPointerException if the phase, its time or the split is {@code null}
     */
    public PhaseTime {
        Objects.requireNonNull(phase, FIELD_PHASE);
        Objects.requireNonNull(total, "total");
        split = List.copyOf(split);
    }

    /**
     * @return the object as JSON
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_PHASE, phase);
        map.put(FIELD_RUNS, runs);
        map.put(TimeJson.TOTAL_SECONDS, TimeJson.write(total));
        map.put(TimeJson.SPLIT, TimeShare.write(split));
        if (unmeasured != null) {
            map.put(Unmeasured.MEMBER, unmeasured.toMap());
        }
        return map;
    }

    /**
     * @param map the JSON object
     * @return the record
     * @throws IOException if the phase or its time is missing, or a member is malformed
     */
    public static PhaseTime fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        return new PhaseTime(TimeJson.text(map, FIELD_PHASE, TYPE), TimeJson.count(map, FIELD_RUNS, TYPE),
                TimeJson.seconds(map, TimeJson.TOTAL_SECONDS, TYPE), TimeShare.splitOf(map, TYPE),
                Unmeasured.of(map, TYPE));
    }
}
