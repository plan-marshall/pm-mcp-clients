/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.overview;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * A wait of a plan opened or closed ({@code plan.wait_changed}, PM-ARCH-11).
 *
 * @param planId         the plan
 * @param stateEnteredAt when the plan entered its state
 * @param openWait       the plan's first open wait ({@code group}, {@code reason}, {@code since}), or {@code null}
 * @param unmeasured     whether the plan's state waits for something no writer recorded ({@code unmeasured: true})
 */
public record PlanWaitChangedEvent(String planId, Instant stateEnteredAt, @Nullable Map<String, Object> openWait,
                                   boolean unmeasured) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.PLAN_WAIT_CHANGED.wire();

    private static final String TYPE = "PlanWaitChangedEvent";
    private static final String FIELD_UNMEASURED = "unmeasured";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public PlanWaitChangedEvent {
        Objects.requireNonNull(planId, "planId");
        Objects.requireNonNull(stateEnteredAt, "stateEnteredAt");
        openWait = openWait != null ? EventPayloads.copyOf(openWait) : null;
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("plan_id", planId);
        map.put("state_entered_at", stateEnteredAt.toString());
        if (openWait != null) {
            map.put("wait", openWait);
        }
        if (unmeasured) {
            map.put(FIELD_UNMEASURED, true);
        }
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
    public static PlanWaitChangedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.PLAN_WAIT_CHANGED, map, TYPE);
        return new PlanWaitChangedEvent(
                EventPayloads.string(map, "plan_id", TYPE),
                EventPayloads.instant(map, "state_entered_at", TYPE),
                EventPayloads.optionalObject(map, "wait", TYPE),
                unmeasuredOf(map));
    }

    private static boolean unmeasuredOf(Map<String, Object> map) throws IOException {
        return map.get(FIELD_UNMEASURED) != null && EventPayloads.bool(map, FIELD_UNMEASURED, TYPE);
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static PlanWaitChangedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
