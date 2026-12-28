/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.decision;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * A decision closed ({@code decision.closed}, PM-ARCH-11).
 *
 * @param address  the decision's address {@code <scope_id>/<question_id>}
 * @param revision the decision's revision
 * @param closure  how the decision closed
 */
public record DecisionClosedEvent(String address, int revision, String closure) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.DECISION_CLOSED.wire();

    private static final String TYPE = "DecisionClosedEvent";
    private static final String FIELD_ADDRESS = "address";
    private static final String FIELD_CLOSURE = "closure";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public DecisionClosedEvent {
        Objects.requireNonNull(address, FIELD_ADDRESS);
        Objects.requireNonNull(closure, FIELD_CLOSURE);
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_ADDRESS, address);
        map.put("revision", revision);
        map.put(FIELD_CLOSURE, closure);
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
    public static DecisionClosedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.DECISION_CLOSED, map, TYPE);
        return new DecisionClosedEvent(
                EventPayloads.string(map, FIELD_ADDRESS, TYPE),
                EventPayloads.integer(map, "revision", TYPE),
                EventPayloads.string(map, FIELD_CLOSURE, TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static DecisionClosedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
