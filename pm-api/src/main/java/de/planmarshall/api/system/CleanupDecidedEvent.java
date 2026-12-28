/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.system;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * The operator decided for a cleanup job ({@code cleanup.decided}, PM-ARCH-11). Who decided and when is
 * no member of the event: a client reads the job.
 *
 * @param jobId    the cleanup job
 * @param decision the decision: {@code delete}, {@code remind} or {@code ignore}
 * @param remindAt when a reminder is due, or {@code null} for another decision
 */
public record CleanupDecidedEvent(String jobId, String decision, @Nullable Instant remindAt) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.CLEANUP_DECIDED.wire();

    private static final String TYPE = "CleanupDecidedEvent";
    private static final String FIELD_DECISION = "decision";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public CleanupDecidedEvent {
        Objects.requireNonNull(jobId, "jobId");
        Objects.requireNonNull(decision, FIELD_DECISION);
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("job_id", jobId);
        map.put(FIELD_DECISION, decision);
        if (remindAt != null) {
            map.put("remind_at", remindAt.toString());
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
    public static CleanupDecidedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.CLEANUP_DECIDED, map, TYPE);
        return new CleanupDecidedEvent(
                EventPayloads.string(map, "job_id", TYPE),
                EventPayloads.string(map, FIELD_DECISION, TYPE),
                EventPayloads.optionalInstant(map, "remind_at", TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static CleanupDecidedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
