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

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * A state was left ({@code state.left}, PM-ARCH-11).
 *
 * @param nodeId  the node of the process
 * @param stateId the state
 * @param kind    the state's kind
 * @param outcome the outcome the state was left with
 */
public record StateLeftEvent(String nodeId, String stateId, String kind, String outcome) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.STATE_LEFT.wire();

    private static final String TYPE = "StateLeftEvent";
    private static final String FIELD_OUTCOME = "outcome";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public StateLeftEvent {
        Objects.requireNonNull(nodeId, "nodeId");
        Objects.requireNonNull(stateId, "stateId");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(outcome, FIELD_OUTCOME);
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("node_id", nodeId);
        map.put("state_id", stateId);
        map.put("kind", kind);
        map.put(FIELD_OUTCOME, outcome);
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
    public static StateLeftEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.STATE_LEFT, map, TYPE);
        return new StateLeftEvent(
                EventPayloads.string(map, "node_id", TYPE),
                EventPayloads.string(map, "state_id", TYPE),
                EventPayloads.string(map, "kind", TYPE),
                EventPayloads.string(map, FIELD_OUTCOME, TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static StateLeftEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
