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
 * A sub-workflow returned ({@code subworkflow.returned}, PM-ARCH-11).
 *
 * @param nodeId      the node that called it
 * @param subworkflow the sub-workflow
 * @param outcome     the outcome it returned with
 */
public record SubworkflowReturnedEvent(String nodeId, String subworkflow, String outcome) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.SUBWORKFLOW_RETURNED.wire();

    private static final String TYPE = "SubworkflowReturnedEvent";
    private static final String FIELD_SUBWORKFLOW = "subworkflow";
    private static final String FIELD_OUTCOME = "outcome";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public SubworkflowReturnedEvent {
        Objects.requireNonNull(nodeId, "nodeId");
        Objects.requireNonNull(subworkflow, FIELD_SUBWORKFLOW);
        Objects.requireNonNull(outcome, FIELD_OUTCOME);
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("node_id", nodeId);
        map.put(FIELD_SUBWORKFLOW, subworkflow);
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
    public static SubworkflowReturnedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.SUBWORKFLOW_RETURNED, map, TYPE);
        return new SubworkflowReturnedEvent(
                EventPayloads.string(map, "node_id", TYPE),
                EventPayloads.string(map, FIELD_SUBWORKFLOW, TYPE),
                EventPayloads.string(map, FIELD_OUTCOME, TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static SubworkflowReturnedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
