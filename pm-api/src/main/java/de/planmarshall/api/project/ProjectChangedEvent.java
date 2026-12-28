/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.project;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * A project's fields changed ({@code project.changed}, PM-ARCH-11): the payload names the project and
 * carries the fields that changed, and no other.
 *
 * @param projectId   the project
 * @param displayName the new display name, or {@code null} when it did not change
 * @param readiness   the new readiness, or {@code null} when it did not change
 * @param released    whether the project is released now, or {@code null} when that did not change
 */
public record ProjectChangedEvent(
        String projectId,
        @Nullable String displayName,
        @Nullable String readiness,
        @Nullable Boolean released) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.PROJECT_CHANGED.wire();

    private static final String TYPE = "ProjectChangedEvent";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public ProjectChangedEvent {
        Objects.requireNonNull(projectId, "projectId");
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("project_id", projectId);
        if (displayName != null) {
            map.put("display_name", displayName);
        }
        if (readiness != null) {
            map.put("readiness", readiness);
        }
        if (released != null) {
            map.put("released", released);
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
    public static ProjectChangedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.PROJECT_CHANGED, map, TYPE);
        return new ProjectChangedEvent(
                EventPayloads.string(map, "project_id", TYPE),
                EventPayloads.optionalString(map, "display_name", TYPE),
                EventPayloads.optionalString(map, "readiness", TYPE),
                EventPayloads.optionalBool(map, "released", TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static ProjectChangedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
