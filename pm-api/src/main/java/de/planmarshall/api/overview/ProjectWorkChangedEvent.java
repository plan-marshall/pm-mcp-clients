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
import java.util.Set;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * A project gained or lost running work ({@code project.work_started}, {@code project.work_ended},
 * PM-ARCH-11). The counts of the project are no member of the event: a client reads the project.
 *
 * @param event     the name of the event that carries the payload
 * @param projectId the project
 */
public record ProjectWorkChangedEvent(EventName event, String projectId) {

    /** Event name when a project gains running work. */
    public static final String EVENT_WORK_STARTED = EventName.PROJECT_WORK_STARTED.wire();

    /** Event name when a project loses its running work. */
    public static final String EVENT_WORK_ENDED = EventName.PROJECT_WORK_ENDED.wire();

    private static final Set<EventName> EVENTS =
            Set.of(EventName.PROJECT_WORK_STARTED, EventName.PROJECT_WORK_ENDED);

    private static final String TYPE = "ProjectWorkChangedEvent";

    /**
     * @throws NullPointerException if a required member is {@code null}
     * @throws IllegalArgumentException if the event is none this payload belongs to
     */
    public ProjectWorkChangedEvent {
        Objects.requireNonNull(event, "event");
        if (!EVENTS.contains(event)) {
            throw new IllegalArgumentException("ProjectWorkChangedEvent carries no " + event.wire());
        }
        Objects.requireNonNull(projectId, "projectId");
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("project_id", projectId);
        return map;
    }

    /**
     * @return the payload as JSON
     */
    public String toJson() {
        return EventPayloads.write(toMap());
    }

    /**
     * @param event the name of the event that carried the payload
     * @param map the payload
     * @return the record
     * @throws IOException if a required member is missing, a member has another type, or the payload
     *                     carries a member the catalogue does not give this event
     */
    public static ProjectWorkChangedEvent fromMap(EventName event, Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(event, map, TYPE);
        return new ProjectWorkChangedEvent(event, EventPayloads.string(map, "project_id", TYPE));
    }

    /**
     * @param event the name of the event that carried the payload
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static ProjectWorkChangedEvent fromJson(EventName event, String json) throws IOException {
        return fromMap(event, EventPayloads.read(json, TYPE));
    }
}
