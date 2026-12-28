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
 * A decision was answered ({@code decision.answered}, PM-ARCH-11). The answer is no member of the event:
 * a client reads the decision at its address, and knows its own answer from the response to its own act.
 *
 * @param address  the decision's address {@code <scope_id>/<question_id>}
 * @param revision the decision's revision
 * @param channel  the channel the answer came through
 */
public record DecisionAnsweredEvent(String address, int revision, String channel) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.DECISION_ANSWERED.wire();

    private static final String TYPE = "DecisionAnsweredEvent";
    private static final String FIELD_ADDRESS = "address";
    private static final String FIELD_CHANNEL = "channel";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public DecisionAnsweredEvent {
        Objects.requireNonNull(address, FIELD_ADDRESS);
        Objects.requireNonNull(channel, FIELD_CHANNEL);
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_ADDRESS, address);
        map.put("revision", revision);
        map.put(FIELD_CHANNEL, channel);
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
    public static DecisionAnsweredEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.DECISION_ANSWERED, map, TYPE);
        return new DecisionAnsweredEvent(
                EventPayloads.string(map, FIELD_ADDRESS, TYPE),
                EventPayloads.integer(map, "revision", TYPE),
                EventPayloads.string(map, FIELD_CHANNEL, TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static DecisionAnsweredEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
