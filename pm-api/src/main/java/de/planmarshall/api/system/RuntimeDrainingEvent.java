/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.system;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * The runtime was asked to drain ({@code runtime.draining}, PM-ARCH-11). The items the drain still waits
 * for are no member of the event: a client reads them from the system resource.
 *
 * @param askedBy      who asked for the drain: {@code operator}, {@code signal} or {@code service_manager}
 * @param withdrawable whether the drain can still be withdrawn
 * @param then         what follows the drain: {@code exit} or {@code restart}
 * @param deadlineAt   when the drain ends at the latest, or {@code null} when it has no deadline
 */
public record RuntimeDrainingEvent(String askedBy, boolean withdrawable, String then, @Nullable Instant deadlineAt) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.RUNTIME_DRAINING.wire();

    private static final String TYPE = "RuntimeDrainingEvent";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public RuntimeDrainingEvent {
        Objects.requireNonNull(askedBy, "askedBy");
        Objects.requireNonNull(then, "then");
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("asked_by", askedBy);
        map.put("withdrawable", withdrawable);
        map.put("then", then);
        if (deadlineAt != null) {
            map.put("deadline_at", deadlineAt.toString());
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
    public static RuntimeDrainingEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.RUNTIME_DRAINING, map, TYPE);
        return new RuntimeDrainingEvent(
                EventPayloads.string(map, "asked_by", TYPE),
                EventPayloads.bool(map, "withdrawable", TYPE),
                EventPayloads.string(map, "then", TYPE),
                EventPayloads.optionalInstant(map, "deadline_at", TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static RuntimeDrainingEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
