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
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * The event {@code activity} of a task's activity stream (PM-WORK-7): its payload is one entry of
 * the task's activity journal, with no wrapper around it. The stream is the task's own, so the entry
 * names neither the plan nor the task.
 *
 * <p>The entry is read from the event's {@code data} object, whose {@code at} is the entry's own:
 * the envelope reserves that member for the instant of the event, and the instant of this event is
 * the instant its entry was recorded. The envelope's {@code event} and {@code scope} are read past.
 *
 * @param entry the new entry of the journal
 */
public record ActivityEvent(ActivityEntry entry) {

    /** The event's name on the wire. */
    public static final String EVENT_NAME = "activity";

    public ActivityEvent {
        Objects.requireNonNull(entry, "entry");
    }

    /**
     * @return the event's payload: the entry in the form of the journal's schema
     */
    public Map<String, Object> toMap() {
        return entry.toMap();
    }

    /**
     * @return the event's payload as JSON
     */
    public String toJson() {
        return entry.toJson();
    }

    /**
     * @param map the event's {@code data} object, or the entry alone
     * @return the event with the entry the payload is
     */
    public static ActivityEvent fromMap(Map<String, Object> map) {
        return new ActivityEvent(ActivityEntry.fromMap(map));
    }

    /**
     * @param json the event's payload as JSON
     * @return the event
     * @throws IOException if the JSON is malformed or is not an object
     */
    public static ActivityEvent fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        if (obj == null) {
            throw new JsonFormatException("Expected JSON object for ActivityEvent");
        }
        return fromMap(obj);
    }
}
