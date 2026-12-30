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
 * The time of one plan of an epic ({@code time.plans[]} of an epic, PM-WF-14). A deleted plan leaves no
 * times and has no entry.
 *
 * @param planId     the plan
 * @param total      the plan's whole duration, to the millisecond
 * @param split      the time per group
 * @param unmeasured the time in a wait nobody recorded, or {@code null} where there is none
 */
public record EpicPlanTime(String planId, Duration total, List<TimeShare> split, @Nullable Unmeasured unmeasured) {

    private static final String TYPE = "EpicPlanTime";
    private static final String FIELD_PLAN_ID = "plan_id";

    /**
     * @throws NullPointerException if the plan, its time or the split is {@code null}
     */
    public EpicPlanTime {
        Objects.requireNonNull(planId, "planId");
        Objects.requireNonNull(total, "total");
        split = List.copyOf(split);
    }

    /**
     * @return the object as JSON
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_PLAN_ID, planId);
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
     * @throws IOException if the plan or its time is missing, or a member is malformed
     */
    public static EpicPlanTime fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        return new EpicPlanTime(TimeJson.text(map, FIELD_PLAN_ID, TYPE),
                TimeJson.seconds(map, TimeJson.TOTAL_SECONDS, TYPE), TimeShare.splitOf(map, TYPE),
                Unmeasured.of(map, TYPE));
    }
}
