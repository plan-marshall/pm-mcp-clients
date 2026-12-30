/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.time;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Where a running plan stands now ({@code time.now}, PM-WF-14).
 *
 * @param nodeId    the node of the plan's state
 * @param enteredAt when the plan entered that state
 * @param unmeasured whether the state waits for something no writer recorded ({@code unmeasured: true}): no
 *                   wait of {@code waits} names it, and the present second counts as unmeasured
 * @param waits     the open waits in the order the runtime serves them: the first is the one whose
 *                  group counts the present second; empty while nothing waits
 */
public record TimeNow(String nodeId, Instant enteredAt, boolean unmeasured, List<OpenWait> waits) {

    private static final String TYPE = "TimeNow";
    private static final String FIELD_NODE_ID = "node_id";
    private static final String FIELD_ENTERED_AT = "entered_at";
    private static final String FIELD_UNMEASURED = "unmeasured";
    private static final String FIELD_WAITS = "waits";

    /**
     * @throws NullPointerException if a member is {@code null}
     */
    public TimeNow {
        Objects.requireNonNull(nodeId, "nodeId");
        Objects.requireNonNull(enteredAt, "enteredAt");
        waits = List.copyOf(waits);
    }

    /**
     * @return the object as JSON
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_NODE_ID, nodeId);
        map.put(FIELD_ENTERED_AT, enteredAt.toString());
        if (unmeasured) {
            map.put(FIELD_UNMEASURED, true);
        }
        map.put(FIELD_WAITS, waits.stream().map(OpenWait::toMap).toList());
        return map;
    }

    /**
     * @param map the JSON object
     * @return the record
     * @throws IOException if the node or the instant is missing, {@code unmeasured} is no boolean, or a wait is
     *                     malformed
     */
    public static TimeNow fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var waits = new ArrayList<OpenWait>();
        for (var wait : TimeJson.objects(map, FIELD_WAITS, TYPE)) {
            waits.add(OpenWait.fromMap(wait));
        }
        return new TimeNow(TimeJson.text(map, FIELD_NODE_ID, TYPE), TimeJson.instant(map, FIELD_ENTERED_AT, TYPE),
                TimeJson.flag(map, FIELD_UNMEASURED, TYPE), waits);
    }
}
