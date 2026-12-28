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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * A plan's activity changed ({@code activity.changed}, PM-ARCH-11): it runs, it is pausing at a point, or
 * it is paused. A pause, a start and a pause's point are announced by this event.
 *
 * @param planId   the plan
 * @param activity the activity: {@code running}, {@code pausing} or {@code paused}
 * @param point    the pause's point while pausing, {@code task} or {@code phase}; {@code null} otherwise
 */
public record ActivityChangedEvent(String planId, String activity, @Nullable String point) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.ACTIVITY_CHANGED.wire();

    private static final String TYPE = "ActivityChangedEvent";
    private static final String FIELD_ACTIVITY = "activity";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public ActivityChangedEvent {
        Objects.requireNonNull(planId, "planId");
        Objects.requireNonNull(activity, FIELD_ACTIVITY);
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("plan_id", planId);
        map.put(FIELD_ACTIVITY, activity);
        if (point != null) {
            map.put("point", point);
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
    public static ActivityChangedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.ACTIVITY_CHANGED, map, TYPE);
        return new ActivityChangedEvent(
                EventPayloads.string(map, "plan_id", TYPE),
                EventPayloads.string(map, FIELD_ACTIVITY, TYPE),
                EventPayloads.optionalString(map, "point", TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static ActivityChangedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
