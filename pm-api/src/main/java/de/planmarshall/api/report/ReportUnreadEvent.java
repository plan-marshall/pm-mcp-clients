/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.report;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * The reading of reports was taken back ({@code report.unread}, PM-ARCH-11): one event names every
 * report that is unread again by one act.
 *
 * @param reportIds the reports that are unread again
 */
public record ReportUnreadEvent(List<String> reportIds) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.REPORT_UNREAD.wire();

    private static final String TYPE = "ReportUnreadEvent";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public ReportUnreadEvent {
        reportIds = List.copyOf(Objects.requireNonNull(reportIds, "reportIds"));
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("report_ids", reportIds);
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
    public static ReportUnreadEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.REPORT_UNREAD, map, TYPE);
        return new ReportUnreadEvent(EventPayloads.strings(map, "report_ids", TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static ReportUnreadEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
