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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * The plan's resource ({@code GET /api/v1/plans/{plan_id}}) as far as a client reads where the plan's
 * time goes (PM-WF-14, PM-ARCH-11): the plan with its phase and state, and its {@code time}, the one
 * place the open waits of a running plan stand in full.
 *
 * @param planId         the plan
 * @param title          the plan's title, or {@code null} where the runtime sends none
 * @param currentPhase   the phase the plan is in, or {@code null}
 * @param phaseState     the plan's activity ({@code running}, {@code pausing}, {@code paused},
 *                       {@code waiting_for_you}, {@code held}), or {@code null}
 * @param createdAt      when the plan was created, or {@code null}
 * @param phaseEnteredAt when the plan entered its phase, or {@code null}
 * @param time           where the plan's time went, or {@code null} where the resource carries none, as
 *                       what a cleanup left of a deleted plan does
 */
public record PlanResource(String planId, @Nullable String title, @Nullable String currentPhase,
                           @Nullable String phaseState, @Nullable Instant createdAt, @Nullable Instant phaseEnteredAt,
                           @Nullable PlanTime time) {

    private static final String TYPE = "PlanResource";
    private static final String FIELD_PLAN_ID = "plan_id";
    private static final String FIELD_TITLE = "title";
    private static final String FIELD_CURRENT_PHASE = "current_phase";
    private static final String FIELD_PHASE_STATE = "phase_state";
    private static final String FIELD_CREATED_AT = "created_at";
    private static final String FIELD_PHASE_ENTERED_AT = "phase_entered_at";

    /**
     * @throws NullPointerException if the plan is {@code null}
     */
    public PlanResource {
        Objects.requireNonNull(planId, "planId");
    }

    /**
     * @param planId the plan
     * @return the path of the plan's resource
     */
    public static String path(String planId) {
        return "/api/v1/plans/" + URLEncoder.encode(Objects.requireNonNull(planId, "planId"),
                StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * @return the members this record reads, as a JSON object; an absent member is left out
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_PLAN_ID, planId);
        putText(map, FIELD_TITLE, title);
        putText(map, FIELD_CURRENT_PHASE, currentPhase);
        putText(map, FIELD_PHASE_STATE, phaseState);
        putText(map, FIELD_CREATED_AT, createdAt != null ? createdAt.toString() : null);
        putText(map, FIELD_PHASE_ENTERED_AT, phaseEnteredAt != null ? phaseEnteredAt.toString() : null);
        if (time != null) {
            map.put(PlanTime.MEMBER, time.toMap());
        }
        return map;
    }

    private static void putText(Map<String, Object> map, String name, @Nullable String value) {
        if (value != null) {
            map.put(name, value);
        }
    }

    /**
     * @param map the JSON object
     * @return the record
     * @throws IOException if the plan's id is missing, or a member is malformed
     */
    public static PlanResource fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        return new PlanResource(TimeJson.text(map, FIELD_PLAN_ID, TYPE),
                TimeJson.optionalText(map, FIELD_TITLE, TYPE), TimeJson.optionalText(map, FIELD_CURRENT_PHASE, TYPE),
                TimeJson.optionalText(map, FIELD_PHASE_STATE, TYPE),
                TimeJson.optionalInstant(map, FIELD_CREATED_AT, TYPE),
                TimeJson.optionalInstant(map, FIELD_PHASE_ENTERED_AT, TYPE), PlanTime.of(map, TYPE));
    }

    /**
     * @param json the JSON text
     * @return the record
     * @throws IOException if the text is no JSON object or {@link #fromMap} refuses it
     */
    public static PlanResource fromJson(String json) throws IOException {
        var object = JsonTree.asObject(JsonTree.parse(json));
        if (object == null) {
            throw new JsonFormatException("Expected JSON object for " + TYPE);
        }
        return fromMap(object);
    }
}
