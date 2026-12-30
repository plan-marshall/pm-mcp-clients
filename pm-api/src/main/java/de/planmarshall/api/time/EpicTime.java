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
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * The time of an epic ({@code time} of the epic's resource, PM-WF-14). Its plans run side by side, so
 * their times are never added up: the epic has its own span, and the time in which at least one of its
 * plans waited for the operator.
 *
 * @param startedAt when the epic started
 * @param endedAt   when the epic ended, or {@code null} while it runs
 * @param asOf      the instant the figures are of
 * @param total     the epic's own duration, to the millisecond
 * @param operator  the time in which at least one plan waited for the operator
 * @param atLeast   whether a deleted plan makes {@code operator} a minimum
 * @param plans     the time of each plan that still has one
 */
public record EpicTime(Instant startedAt, @Nullable Instant endedAt, Instant asOf, Duration total, Duration operator,
                       boolean atLeast, List<EpicPlanTime> plans) {

    /** The member of an epic's resource that carries the object. */
    public static final String MEMBER = "time";

    private static final String TYPE = "EpicTime";
    private static final String FIELD_OPERATOR_SECONDS = "operator_seconds";
    private static final String FIELD_AT_LEAST = "at_least";
    private static final String FIELD_PLANS = "plans";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public EpicTime {
        Objects.requireNonNull(startedAt, "startedAt");
        Objects.requireNonNull(asOf, "asOf");
        Objects.requireNonNull(total, "total");
        Objects.requireNonNull(operator, "operator");
        plans = List.copyOf(plans);
    }

    /**
     * @return the object as JSON; an absent member is left out
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(TimeJson.STARTED_AT, startedAt.toString());
        if (endedAt != null) {
            map.put(TimeJson.ENDED_AT, endedAt.toString());
        }
        map.put(TimeJson.AS_OF, asOf.toString());
        map.put(TimeJson.TOTAL_SECONDS, TimeJson.write(total));
        map.put(FIELD_OPERATOR_SECONDS, TimeJson.write(operator));
        map.put(FIELD_AT_LEAST, atLeast);
        map.put(FIELD_PLANS, plans.stream().map(EpicPlanTime::toMap).toList());
        return map;
    }

    /**
     * @param map the JSON object
     * @return the record
     * @throws IOException if the start, the instant of the figures, the total or the operator's time is
     *                     missing, or a member is malformed
     */
    public static EpicTime fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var plans = new ArrayList<EpicPlanTime>();
        for (var plan : TimeJson.objects(map, FIELD_PLANS, TYPE)) {
            plans.add(EpicPlanTime.fromMap(plan));
        }
        return new EpicTime(TimeJson.instant(map, TimeJson.STARTED_AT, TYPE),
                TimeJson.optionalInstant(map, TimeJson.ENDED_AT, TYPE), TimeJson.instant(map, TimeJson.AS_OF, TYPE),
                TimeJson.seconds(map, TimeJson.TOTAL_SECONDS, TYPE),
                TimeJson.seconds(map, FIELD_OPERATOR_SECONDS, TYPE), TimeJson.flag(map, FIELD_AT_LEAST, TYPE), plans);
    }

    /**
     * Reads the member {@code time} of an epic's resource.
     *
     * @param resource the epic's resource
     * @param type     the type name for a refusal
     * @return the record, or {@code null} when the resource carries no {@code time}
     * @throws IOException if the member is no object or is malformed
     */
    public static @Nullable EpicTime of(Map<String, Object> resource, String type) throws IOException {
        var object = TimeJson.optionalObject(resource, MEMBER, type);
        return object != null ? fromMap(object) : null;
    }
}
