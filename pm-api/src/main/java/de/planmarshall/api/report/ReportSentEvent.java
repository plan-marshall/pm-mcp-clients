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
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;

/**
 * A report was sent ({@code report.sent}, PM-ARCH-11). The report itself is no member of the event: a
 * client reads it by its id.
 *
 * @param reportId the report
 * @param kind     the report's kind
 * @param from     where it comes from: the project or the machine, with the epic and the plan where there are
 */
public record ReportSentEvent(String reportId, String kind, ReportFrom from) {

    /** The event's name in the catalogue. */
    public static final String EVENT_NAME = EventName.REPORT_SENT.wire();

    private static final String TYPE = "ReportSentEvent";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public ReportSentEvent {
        Objects.requireNonNull(reportId, "reportId");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(from, "from");
    }

    /**
     * @return the payload with the catalogue's members, in the catalogue's order
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("report_id", reportId);
        map.put("kind", kind);
        map.put("from", from.toMap());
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
    public static ReportSentEvent fromMap(Map<String, Object> map) throws IOException {
        EventPayloads.requireMembers(EventName.REPORT_SENT, map, TYPE);
        return new ReportSentEvent(
                EventPayloads.string(map, "report_id", TYPE),
                EventPayloads.string(map, "kind", TYPE),
                ReportFrom.fromMap(EventPayloads.object(map, "from", TYPE)));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static ReportSentEvent fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
