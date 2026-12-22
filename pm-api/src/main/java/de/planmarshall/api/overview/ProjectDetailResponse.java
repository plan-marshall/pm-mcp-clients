/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.overview;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.identity.IdentityMark;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * Detailed project overview response representing active plans, epics, and alongside landings
 * within a single project ({@code GET /api/v1/projects/{projectId}}).
 *
 * @param projectId         project identifier
 * @param displayName       human-readable project name
 * @param plans             active plans in the project
 * @param epics             active epics in the project
 * @param alongsideLandings short landings running alongside plans/epics
 * @param mark              the project's identity mark, or {@code null} when the runtime sends none
 */
public record ProjectDetailResponse(
        String projectId,
        String displayName,
        List<ActivePlanSummary> plans,
        List<ActiveEpicSummary> epics,
        List<AlongsideLanding> alongsideLandings,
        @Nullable IdentityMark mark
) {
    public ProjectDetailResponse {
        Objects.requireNonNull(projectId, "projectId");
        displayName = displayName == null || displayName.isBlank() ? projectId : displayName;
        plans = plans != null ? List.copyOf(plans) : List.of();
        epics = epics != null ? List.copyOf(epics) : List.of();
        alongsideLandings = alongsideLandings != null ? List.copyOf(alongsideLandings) : List.of();
    }

    /** A response for a project the runtime sends without an identity mark. */
    public ProjectDetailResponse(String projectId, String displayName, List<ActivePlanSummary> plans,
            List<ActiveEpicSummary> epics, List<AlongsideLanding> alongsideLandings) {
        this(projectId, displayName, plans, epics, alongsideLandings, null);
    }

    /**
     * Converts to JSON tree map.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("project_id", projectId);
        map.put("display_name", displayName);
        map.put("plans", plans.stream().map(ActivePlanSummary::toMap).toList());
        map.put("epics", epics.stream().map(ActiveEpicSummary::toMap).toList());
        map.put("alongside_landings", alongsideLandings.stream().map(AlongsideLanding::toMap).toList());
        IdentityMark.write(map, IdentityMark.MEMBER, mark);
        return map;
    }

    /**
     * Serializes to JSON string.
     *
     * @return JSON string
     */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * Parses from JSON tree map.
     *
     * @param map map representation
     * @return parsed response
     * @throws IOException on format failure
     */
    public static ProjectDetailResponse fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var projectId = JsonTree.string(map, "project_id");
        if (projectId == null) {
            projectId = JsonTree.string(map, "id");
        }
        if (projectId == null) {
            throw new JsonFormatException("Missing project_id in ProjectDetailResponse");
        }

        var displayName = JsonTree.string(map, "display_name");
        if (displayName == null) {
            displayName = JsonTree.string(map, "name");
        }
        if (displayName == null) {
            displayName = projectId;
        }

        var plans = readObjects(JsonTree.asArray(map.get("plans")), ActivePlanSummary::fromMap);
        var epics = readObjects(JsonTree.asArray(map.get("epics")), ActiveEpicSummary::fromMap);

        var landingsListObj = JsonTree.asArray(map.get("alongside_landings"));
        if (landingsListObj == null) {
            landingsListObj = JsonTree.asArray(map.get("alongside"));
        }
        var alongside = readObjects(landingsListObj, AlongsideLanding::fromMap);

        return new ProjectDetailResponse(projectId, displayName, plans, epics, alongside,
                IdentityMark.fromValue(map.get(IdentityMark.MEMBER)));
    }

    /** Reads one element of a list from its JSON object. */
    @FunctionalInterface
    private interface ElementReader<T> {
        T read(Map<String, Object> map) throws IOException;
    }

    /**
     * Reads every object element of a list, in order, skipping the elements that are no object.
     *
     * @param list   the parsed array, or {@code null} when the member is absent
     * @param reader the reader of one element
     * @return the elements that are objects, in order; empty for an absent array
     * @throws IOException on format failure
     */
    private static <T> List<T> readObjects(@Nullable List<Object> list, ElementReader<T> reader)
            throws IOException {
        var result = new ArrayList<T>();
        if (list == null) {
            return result;
        }
        for (var elem : list) {
            var element = JsonTree.asObject(elem);
            if (element != null) {
                result.add(reader.read(element));
            }
        }
        return result;
    }

    /**
     * Parses from JSON string.
     *
     * @param json JSON string
     * @return parsed response
     * @throws IOException on format failure
     */
    public static ProjectDetailResponse fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        if (obj == null) {
            throw new JsonFormatException("Expected JSON object for ProjectDetailResponse");
        }
        return fromMap(obj);
    }
}
