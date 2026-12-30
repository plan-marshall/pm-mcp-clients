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
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * The time in a wait nobody recorded ({@code unmeasured}, PM-WF-14). It is no group, is absent where
 * there is none, and is never shown as zero.
 *
 * @param seconds the time, to the millisecond
 * @param reasons the wait reasons whose record is missing, as the runtime wrote them
 */
public record Unmeasured(Duration seconds, List<String> reasons) {

    /** The sign of what was not measured. */
    public static final String SIGN = "?";

    /** The sign of what was not measured where UTF-8 is missing. */
    public static final String PLAIN_SIGN = "?";

    /** The member that carries the object. */
    static final String MEMBER = "unmeasured";

    private static final String TYPE = "Unmeasured";
    private static final String FIELD_SECONDS = "seconds";
    private static final String FIELD_REASONS = "reasons";

    /**
     * @throws NullPointerException if a member is {@code null}
     */
    public Unmeasured {
        Objects.requireNonNull(seconds, FIELD_SECONDS);
        reasons = List.copyOf(reasons);
    }

    /**
     * @return the object as JSON
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_SECONDS, TimeJson.write(seconds));
        map.put(FIELD_REASONS, reasons);
        return map;
    }

    /**
     * @param map the JSON object
     * @return the record
     * @throws IOException if the time is missing or malformed, or a reason is no text
     */
    public static Unmeasured fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        return new Unmeasured(TimeJson.seconds(map, FIELD_SECONDS, TYPE), TimeJson.texts(map, FIELD_REASONS, TYPE));
    }

    /**
     * Reads the member {@code unmeasured} of an object.
     *
     * @param map  the object that may carry it
     * @param type the type name for a refusal
     * @return the record, or {@code null} when the member is absent
     * @throws IOException if the member is no object or is malformed
     */
    static @Nullable Unmeasured of(Map<String, Object> map, String type) throws IOException {
        var object = TimeJson.optionalObject(map, MEMBER, type);
        return object != null ? fromMap(object) : null;
    }
}
