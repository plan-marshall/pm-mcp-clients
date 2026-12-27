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
 * A plan has a new instance version ({@code instance.changed}, PM-ARCH-11); a client reads the process
 * again.
 *
 * @param instanceVersion  the new instance version
 * @param compositionEvent the composition event that made the version, or {@code null} when none is named
 */
public record InstanceChangedEvent(int instanceVersion, @Nullable String compositionEvent) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.INSTANCE_CHANGED.wire();

    private static final String TYPE = "InstanceChangedEvent";

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("instance_version", instanceVersion);
        if (compositionEvent != null) {
            map.put("composition_event", compositionEvent);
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
    public static InstanceChangedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.INSTANCE_CHANGED, map, TYPE);
        return new InstanceChangedEvent(
                EventPayloads.integer(map, "instance_version", TYPE),
                EventPayloads.optionalString(map, "composition_event", TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static InstanceChangedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
