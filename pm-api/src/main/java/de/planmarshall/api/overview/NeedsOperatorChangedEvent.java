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
 * A {@code needs_operator} summary changed ({@code needs_operator.changed}, PM-ARCH-11).
 *
 * @param kind    what the summary is of: {@code plan}, {@code epic}, {@code project} or {@code machine}
 * @param id      the summarized plan, epic or project, or {@code null} for the machine
 * @param summary the new summary, as the resource of the scope gives it
 */
public record NeedsOperatorChangedEvent(String kind, @Nullable String id, NeedsOperatorSummary summary) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.NEEDS_OPERATOR_CHANGED.wire();

    private static final String TYPE = "NeedsOperatorChangedEvent";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public NeedsOperatorChangedEvent {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(summary, "summary");
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("kind", kind);
        if (id != null) {
            map.put("id", id);
        }
        map.put("needs_operator", summary.toMap());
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
    public static NeedsOperatorChangedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.NEEDS_OPERATOR_CHANGED, map, TYPE);
        return new NeedsOperatorChangedEvent(
                EventPayloads.string(map, "kind", TYPE),
                EventPayloads.optionalString(map, "id", TYPE),
                NeedsOperatorSummary.fromMap(EventPayloads.object(map, "needs_operator", TYPE)));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static NeedsOperatorChangedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
