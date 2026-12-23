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
    private static final String KIND = "kind";
    private static final String ID = "id";
    private static final String SINCE = "since";
    private static final String DURATION = "duration";
    private static final String LAST_CHANGE = "last_change";

    public AwaitedRecord {
        Objects.requireNonNull(kind, KIND);
        Objects.requireNonNull(id, ID);
        Objects.requireNonNull(since, SINCE);
    }

    /**
     * Converts to JSON tree map; the two optional members are left out where none is known.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(KIND, kind);
        map.put(ID, id);
        map.put(SINCE, since.toString());
        if (duration != null) {
            map.put(DURATION, duration.toSeconds());
        }
        if (lastChange != null) {
            map.put(LAST_CHANGE, lastChange.toString());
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
        var kind = required(map, KIND);
        var id = required(map, ID);
        var since = instant(required(map, SINCE), SINCE);
        var seconds = ControlJson.optLong(map, DURATION);
        var lastChange = JsonTree.string(map, LAST_CHANGE);
        return new AwaitedRecord(kind, id, since,
                seconds != null ? Duration.ofSeconds(seconds) : null,
                lastChange != null ? instant(lastChange, LAST_CHANGE) : null);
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
