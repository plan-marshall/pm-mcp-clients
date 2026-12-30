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
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * Where the time of a plan went: the object {@code time} of the plan's resource and of its completion
 * report (PM-WF-14). The runtime computes it on read; the split and what was not measured add up to
 * the total, and a client adds up nothing itself.
 *
 * @param startedAt  when the plan started
 * @param endedAt    when the plan ended, or {@code null} while it runs
 * @param asOf       the instant the figures are of
 * @param total      the whole duration, to the millisecond
 * @param now        where a running plan stands, or {@code null} once it has ended
 * @param split      the time per group
 * @param unmeasured the time in a wait nobody recorded, or {@code null} where there is none
 * @param reasons    the time per wait reason; reasons overlap and are never added
 * @param phases     the time per phase
 */
public record PlanTime(Instant startedAt, @Nullable Instant endedAt, Instant asOf, Duration total,
                       @Nullable TimeNow now, List<TimeShare> split, @Nullable Unmeasured unmeasured, List<ReasonTime> reasons,
                       List<PhaseTime> phases) {

    /** The member of a plan's resource and of a completion report that carries the object. */
    public static final String MEMBER = "time";

    private static final String TYPE = "PlanTime";
    private static final String FIELD_NOW = "now";
    private static final String FIELD_REASONS = "reasons";
    private static final String FIELD_PHASES = "phases";

    /**
     * @throws NullPointerException if a required member is {@code null}
     */
    public PlanTime {
        Objects.requireNonNull(startedAt, "startedAt");
        Objects.requireNonNull(asOf, "asOf");
        Objects.requireNonNull(total, "total");
        split = List.copyOf(split);
        reasons = List.copyOf(reasons);
        phases = List.copyOf(phases);
    }

    /**
     * @return the first open wait, the one whose group counts the present second, or {@code null} when
     *         the plan has ended or nothing waits
     */
    public @Nullable OpenWait firstWait() {
        return now != null && !now.waits().isEmpty() ? now.waits().getFirst() : null;
    }

    /**
     * @return the object as JSON; an absent member is left out
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(TimeJson.STARTED_AT, startedAt.toString());
        if (endedAt != null) {
            map.put(TimeJson.ENDED_AT, endedAt.toString());
        }
        map.put(TimeJson.AS_OF, asOf.toString());
        map.put(TimeJson.TOTAL_SECONDS, TimeJson.write(total));
        if (now != null) {
            map.put(FIELD_NOW, now.toMap());
        }
        map.put(TimeJson.SPLIT, TimeShare.write(split));
        if (unmeasured != null) {
            map.put(Unmeasured.MEMBER, unmeasured.toMap());
        }
        map.put(FIELD_REASONS, reasons.stream().map(ReasonTime::toMap).toList());
        map.put(FIELD_PHASES, phases.stream().map(PhaseTime::toMap).toList());
        return map;
    }

    /**
     * @return the object as a JSON text
     */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * Reads the object. A group, a reason or a kind of subject this client does not know is kept as
     * text; a figure in seconds may have decimals and is read to the millisecond.
     *
     * @param map the JSON object
     * @return the record
     * @throws IOException if the start, the instant of the figures or the total is missing, or a member
     *                     is malformed
     */
    public static PlanTime fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var now = TimeJson.optionalObject(map, FIELD_NOW, TYPE);
        var reasons = new ArrayList<ReasonTime>();
        for (var reason : TimeJson.objects(map, FIELD_REASONS, TYPE)) {
            reasons.add(ReasonTime.fromMap(reason));
        }
        var phases = new ArrayList<PhaseTime>();
        for (var phase : TimeJson.objects(map, FIELD_PHASES, TYPE)) {
            phases.add(PhaseTime.fromMap(phase));
        }
        return new PlanTime(TimeJson.instant(map, TimeJson.STARTED_AT, TYPE),
                TimeJson.optionalInstant(map, TimeJson.ENDED_AT, TYPE), TimeJson.instant(map, TimeJson.AS_OF, TYPE),
                TimeJson.seconds(map, TimeJson.TOTAL_SECONDS, TYPE), now != null ? TimeNow.fromMap(now) : null,
                TimeShare.splitOf(map, TYPE), Unmeasured.of(map, TYPE), reasons, phases);
    }

    /**
     * @param json the JSON text
     * @return the record
     * @throws IOException if the text is no JSON object or {@link #fromMap} refuses it
     */
    public static PlanTime fromJson(String json) throws IOException {
        var object = JsonTree.asObject(JsonTree.parse(json));
        if (object == null) {
            throw new JsonFormatException("Expected JSON object for " + TYPE);
        }
        return fromMap(object);
    }

    /**
     * Reads the member {@code time} of a resource.
     *
     * @param resource the plan's resource or its completion report
     * @param type     the type name for a refusal
     * @return the record, or {@code null} when the resource carries no {@code time}
     * @throws IOException if the member is no object or is malformed
     */
    public static @Nullable PlanTime of(Map<String, Object> resource, String type) throws IOException {
        var object = TimeJson.optionalObject(resource, MEMBER, type);
        return object != null ? fromMap(object) : null;
    }
}
