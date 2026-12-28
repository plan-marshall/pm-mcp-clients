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
 * A worker went off track ({@code task.off_track}, PM-ARCH-11).
 *
 * @param planId      the plan the task belongs to, or {@code null} for a task of an epic
 * @param epicId      the epic the task belongs to, or {@code null} for a task of a plan
 * @param queueTaskId the task of the queue
 * @param signal      the signal that was seen
 * @param action      what the runtime did about it
 */
public record TaskOffTrackEvent(
        @Nullable String planId,
        @Nullable String epicId,
        String queueTaskId,
        String signal,
        String action) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.TASK_OFF_TRACK.wire();

    private static final String TYPE = "TaskOffTrackEvent";
    private static final String FIELD_SIGNAL = "signal";
    private static final String FIELD_ACTION = "action";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public TaskOffTrackEvent {
        Objects.requireNonNull(queueTaskId, "queueTaskId");
        Objects.requireNonNull(signal, FIELD_SIGNAL);
        Objects.requireNonNull(action, FIELD_ACTION);
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        if (planId != null) {
            map.put("plan_id", planId);
        }
        if (epicId != null) {
            map.put("epic_id", epicId);
        }
        map.put("queue_task_id", queueTaskId);
        map.put(FIELD_SIGNAL, signal);
        map.put(FIELD_ACTION, action);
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
    public static TaskOffTrackEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.TASK_OFF_TRACK, map, TYPE);
        return new TaskOffTrackEvent(
                EventPayloads.optionalString(map, "plan_id", TYPE),
                EventPayloads.optionalString(map, "epic_id", TYPE),
                EventPayloads.string(map, "queue_task_id", TYPE),
                EventPayloads.string(map, FIELD_SIGNAL, TYPE),
                EventPayloads.string(map, FIELD_ACTION, TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static TaskOffTrackEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
