/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.control;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * A hold opened, changed or cleared ({@code hold.opened}, {@code hold.changed}, {@code hold.cleared},
 * PM-ARCH-11). What is held is the scope of the event's envelope and no member of the payload.
 *
 * @param event     the name of the event that carries the payload
 * @param holdId    the hold
 * @param kind      the hold's kind
 * @param clearedBy what cleared the hold, {@code act} or {@code self}; {@code null} unless it cleared
 */
public record HoldChangedEvent(EventName event, String holdId, String kind, @Nullable String clearedBy) {

    /** Event name when a hold opens. */
    public static final String EVENT_OPENED = EventName.HOLD_OPENED.wire();

    /** Event name when a hold changes. */
    public static final String EVENT_CHANGED = EventName.HOLD_CHANGED.wire();

    /** Event name when a hold clears. */
    public static final String EVENT_CLEARED = EventName.HOLD_CLEARED.wire();

    private static final Set<EventName> EVENTS =
            Set.of(EventName.HOLD_OPENED, EventName.HOLD_CHANGED, EventName.HOLD_CLEARED);

    private static final String TYPE = "HoldChangedEvent";

    /**
     * @throws NullPointerException if a required member is {@code null}
     * @throws IllegalArgumentException if the event is none this payload belongs to
     */
    public HoldChangedEvent {
        Objects.requireNonNull(event, "event");
        if (!EVENTS.contains(event)) {
            throw new IllegalArgumentException("HoldChangedEvent carries no " + event.wire());
        }
        Objects.requireNonNull(holdId, "holdId");
        Objects.requireNonNull(kind, "kind");
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("hold_id", holdId);
        map.put("kind", kind);
        if (clearedBy != null && event == EventName.HOLD_CLEARED) {
            map.put("cleared_by", clearedBy);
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
     * @param event the name of the event that carried the payload
     * @param map the payload
     * @return the record
     * @throws IOException if a required member is missing, a member has another type, or the payload
     *                     carries a member the catalogue does not give this event
     */
    public static HoldChangedEvent fromMap(EventName event, Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(event, map, TYPE);
        return new HoldChangedEvent(
                event,
                EventPayloads.string(map, "hold_id", TYPE),
                EventPayloads.string(map, "kind", TYPE),
                event == EventName.HOLD_CLEARED ? EventPayloads.string(map, "cleared_by", TYPE) : null);
    }

    /**
     * @param event the name of the event that carried the payload
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static HoldChangedEvent fromJson(EventName event, String json) throws IOException {
        return fromMap(event, EventPayloads.read(json, TYPE));
    }
}
