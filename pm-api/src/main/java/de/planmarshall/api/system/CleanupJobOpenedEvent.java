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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * A cleanup job was opened ({@code cleanup.job_opened}, PM-ARCH-11). The job itself is no member of the
 * event: a client reads it by its id.
 *
 * @param jobId      the cleanup job
 * @param counts     the number of items the job deletes, by kind
 * @param freedBytes the space the job frees, in bytes
 */
public record CleanupJobOpenedEvent(String jobId, Map<String, Integer> counts, long freedBytes) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.CLEANUP_JOB_OPENED.wire();

    private static final String TYPE = "CleanupJobOpenedEvent";
    private static final String FIELD_COUNTS = "counts";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public CleanupJobOpenedEvent {
        Objects.requireNonNull(jobId, "jobId");
        counts = Map.copyOf(Objects.requireNonNull(counts, FIELD_COUNTS));
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("job_id", jobId);
        map.put(FIELD_COUNTS, counts);
        map.put("freed_bytes", freedBytes);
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
    public static CleanupJobOpenedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.CLEANUP_JOB_OPENED, map, TYPE);
        return new CleanupJobOpenedEvent(
                EventPayloads.string(map, "job_id", TYPE),
                EventPayloads.counts(map, FIELD_COUNTS, TYPE),
                EventPayloads.longInteger(map, "freed_bytes", TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static CleanupJobOpenedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
