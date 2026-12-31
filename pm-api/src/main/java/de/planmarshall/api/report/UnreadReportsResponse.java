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

import de.planmarshall.api.event.EventPayloads;

/**
 * Response payload for {@code POST /api/v1/reports/unread}, which takes the reading of reports back.
 *
 * @param reportIds the named reports that are unread now; one the cleanup deleted meanwhile is left out
 */
public record UnreadReportsResponse(List<String> reportIds) {

    private static final String FIELD_REPORT_IDS = "report_ids";
    private static final String TYPE = "UnreadReportsResponse";

    /**
     * @throws NullPointerException if the ids are {@code null}
     */
    public UnreadReportsResponse {
        reportIds = List.copyOf(Objects.requireNonNull(reportIds, FIELD_REPORT_IDS));
    }

    /**
     * @return the payload with its wire names
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_REPORT_IDS, reportIds);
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
     * @throws IOException if {@code report_ids} is missing or no list of strings
     */
    public static UnreadReportsResponse fromMap(Map<String, Object> map) throws IOException {
        return new UnreadReportsResponse(EventPayloads.strings(map, FIELD_REPORT_IDS, TYPE));
    }

    /**
     * @param json the payload as JSON
     * @return the record
     * @throws IOException if the JSON is no object or {@link #fromMap} refuses it
     */
    public static UnreadReportsResponse fromJson(String json) throws IOException {
        return fromMap(EventPayloads.read(json, TYPE));
    }
}
