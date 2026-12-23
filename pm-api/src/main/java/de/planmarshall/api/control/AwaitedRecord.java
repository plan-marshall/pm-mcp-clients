/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.control;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * What the scope of a hold awaits ({@code awaited} of a hold record, UC-CTL-4): the object, since
 * when the scope waits for it, and the two members a client shows the wait against.
 *
 * <p>The hold {@code overdue} carries it: its scope still waits, and the operator reads what for.
 * A hold whose scope awaits nothing, such as {@code stalled}, carries none.
 *
 * @param kind       the kind of the awaited object, which gives the object of {@code id}:
 *                   {@code job}, {@code task}, {@code wait} or {@code lease}; a word this version does
 *                   not know is kept as it was sent
 * @param id         the id of the awaited object
 * @param since      when the wait began
 * @param duration   the bound or the expected duration of the wait, in whole seconds on the wire, or
 *                   {@code null} where none is known
 * @param lastChange the last observed change of the awaited object, or {@code null} where none was
 *                   observed
 */
public record AwaitedRecord(
        String kind,
        String id,
        Instant since,
        @Nullable Duration duration,
        @Nullable Instant lastChange
) {
    private static final String KEY_KIND = "kind";
    private static final String KEY_ID = "id";
    private static final String KEY_SINCE = "since";
    private static final String KEY_DURATION = "duration";
    private static final String KEY_LAST_CHANGE = "last_change";

    public AwaitedRecord {
        Objects.requireNonNull(kind, KEY_KIND);
        Objects.requireNonNull(id, KEY_ID);
        Objects.requireNonNull(since, KEY_SINCE);
    }

    /**
     * Converts to JSON tree map; the two optional members are left out where none is known.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(KEY_KIND, kind);
        map.put(KEY_ID, id);
        map.put(KEY_SINCE, since.toString());
        if (duration != null) {
            map.put(KEY_DURATION, duration.toSeconds());
        }
        if (lastChange != null) {
            map.put(KEY_LAST_CHANGE, lastChange.toString());
        }
        return map;
    }

    /**
     * Parses from JSON tree map.
     *
     * @param map map representation
     * @return what the scope awaits
     * @throws IOException if {@code kind}, {@code id} or {@code since} is missing, or an instant does
     *                     not read
     */
    public static AwaitedRecord fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var kind = required(map, KEY_KIND);
        var id = required(map, KEY_ID);
        var since = instant(required(map, KEY_SINCE), KEY_SINCE);
        var seconds = ControlJson.optLong(map, KEY_DURATION);
        var lastChange = JsonTree.string(map, KEY_LAST_CHANGE);
        return new AwaitedRecord(kind, id, since,
                seconds != null ? Duration.ofSeconds(seconds) : null,
                lastChange != null ? instant(lastChange, KEY_LAST_CHANGE) : null);
    }

    private static String required(Map<String, Object> map, String key) throws JsonFormatException {
        var value = JsonTree.string(map, key);
        if (value == null || value.isBlank()) {
            throw new JsonFormatException("Missing " + key + " in AwaitedRecord");
        }
        return value;
    }

    private static Instant instant(String text, String key) throws JsonFormatException {
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException e) {
            throw new JsonFormatException("Malformed " + key + " in AwaitedRecord", e);
        }
    }
}
