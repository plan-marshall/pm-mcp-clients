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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The usage limit of a harness that holds a role until it resets ({@code usage_limit}, PM-WORK-3): on an
 * open wait for a model task whose role is held, and on the role itself.
 *
 * @param harness  the harness whose account is at its limit
 * @param resetsAt when the limit resets
 * @param text     the harness's own words. They are untrusted: a client shows them as plain text, never
 *                 as markup and never as a link it follows
 */
public record UsageLimit(String harness, Instant resetsAt, String text) {

    /** The member of a wait and of a role that carries the limit. */
    public static final String MEMBER = "usage_limit";

    private static final String TYPE = "UsageLimit";
    private static final String FIELD_HARNESS = "harness";
    private static final String FIELD_RESETS_AT = "resets_at";
    private static final String FIELD_TEXT = "text";

    /**
     * @throws NullPointerException if a member is {@code null}
     */
    public UsageLimit {
        Objects.requireNonNull(harness, FIELD_HARNESS);
        Objects.requireNonNull(resetsAt, "resetsAt");
        Objects.requireNonNull(text, FIELD_TEXT);
    }

    /**
     * @return the limit as a JSON object
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_HARNESS, harness);
        map.put(FIELD_RESETS_AT, resetsAt.toString());
        map.put(FIELD_TEXT, text);
        return map;
    }

    /**
     * @param map the JSON object
     * @return the limit
     * @throws IOException if the harness or the reset time is missing, or the reset time is no instant
     */
    public static UsageLimit fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var text = TimeJson.optionalText(map, FIELD_TEXT, TYPE);
        return new UsageLimit(TimeJson.text(map, FIELD_HARNESS, TYPE), TimeJson.instant(map, FIELD_RESETS_AT, TYPE),
                text != null ? text : "");
    }
}
