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
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * A plan's phase changed ({@code phase.changed}, PM-ARCH-11).
 *
 * @param planId         the plan
 * @param phase          the phase the plan entered
 * @param phaseEnteredAt when the plan entered it
 */
public record PhaseChangedEvent(String planId, String phase, Instant phaseEnteredAt) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.PHASE_CHANGED.wire();

    private static final String TYPE = "PhaseChangedEvent";
    private static final String FIELD_PHASE = "phase";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public PhaseChangedEvent {
        Objects.requireNonNull(planId, "planId");
        Objects.requireNonNull(phase, FIELD_PHASE);
        Objects.requireNonNull(phaseEnteredAt, "phaseEnteredAt");
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("plan_id", planId);
        map.put(FIELD_PHASE, phase);
        map.put("phase_entered_at", phaseEnteredAt.toString());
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
    public static PhaseChangedEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.PHASE_CHANGED, map, TYPE);
        return new PhaseChangedEvent(
                EventPayloads.string(map, "plan_id", TYPE),
                EventPayloads.string(map, FIELD_PHASE, TYPE),
                EventPayloads.instant(map, "phase_entered_at", TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static PhaseChangedEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
