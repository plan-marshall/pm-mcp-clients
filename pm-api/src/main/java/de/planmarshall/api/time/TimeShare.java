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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * The time of one group ({@code split[]}, PM-WF-14).
 *
 * @param group   the group as the runtime wrote it; one this client does not know is kept as text
 * @param seconds the time counted in the group, to the millisecond
 * @param queued  of the group {@code models}: the part in which a task waited for a worker, or
 *                {@code null} where it was not measured
 */
public record TimeShare(String group, Duration seconds, @Nullable Duration queued) {

    private static final String TYPE = "TimeShare";
    private static final String FIELD_GROUP = "group";
    private static final String FIELD_SECONDS = "seconds";
    private static final String FIELD_QUEUED_SECONDS = "queued_seconds";

    /**
     * @throws NullPointerException if the group or its time is {@code null}
     */
    public TimeShare {
        Objects.requireNonNull(group, FIELD_GROUP);
        Objects.requireNonNull(seconds, FIELD_SECONDS);
    }

    /**
     * @return the group, or {@code null} for a group {@link TimeGroup} does not know
     */
    public @Nullable TimeGroup knownGroup() {
        return TimeGroup.of(group);
    }

    /**
     * @return the share as a JSON object
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_GROUP, group);
        map.put(FIELD_SECONDS, TimeJson.write(seconds));
        if (queued != null) {
            map.put(FIELD_QUEUED_SECONDS, TimeJson.write(queued));
        }
        return map;
    }

    /**
     * @param map the JSON object
     * @return the share
     * @throws IOException if the group or its time is missing or malformed
     */
    public static TimeShare fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        return new TimeShare(TimeJson.text(map, FIELD_GROUP, TYPE), TimeJson.seconds(map, FIELD_SECONDS, TYPE),
                TimeJson.optionalSeconds(map, FIELD_QUEUED_SECONDS, TYPE));
    }

    /**
     * Reads the member {@code split} of an object.
     *
     * @param map  the object that carries {@code split}
     * @param type the type name for a refusal
     * @return the shares in the order served; empty when the member is absent
     * @throws IOException if the member is no array of objects, or a share is malformed
     */
    static List<TimeShare> splitOf(Map<String, Object> map, String type) throws IOException {
        var split = new ArrayList<TimeShare>();
        for (var share : TimeJson.objects(map, "split", type)) {
            split.add(fromMap(share));
        }
        return split;
    }

    /**
     * @param split the shares
     * @return the shares as a JSON array
     */
    static List<Map<String, Object>> write(List<TimeShare> split) {
        return split.stream().map(TimeShare::toMap).toList();
    }
}
