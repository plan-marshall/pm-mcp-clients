/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.source.lesson;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * The result of the upstream release of a lesson ({@code PM-ARCH-2}): the issue body rendered from
 * the stored record for the operator, who files it. The runtime writes to no tracker, and the lesson
 * keeps its status.
 *
 * @param lessonId   the lesson the release ran for
 * @param status     {@link #STATUS_RELEASED}, {@link #STATUS_ALREADY_PROMOTED} or {@link #STATUS_REFUSED}
 * @param issueBody  the rendered issue body of a released lesson, or {@code null}
 * @param reason     why the release was refused, or {@code null}
 * @param duplicates the lessons that state the same, empty unless the refusal names them
 */
public record LessonReleaseResult(
        String lessonId,
        String status,
        @Nullable String issueBody,
        @Nullable String reason,
        List<String> duplicates
) {

    /** The issue body was rendered and handed to the operator. */
    public static final String STATUS_RELEASED = "released";

    /** The body of this lesson was handed over before; nothing changed. */
    public static final String STATUS_ALREADY_PROMOTED = "already_promoted";

    /** The release was refused and the lesson was not changed. */
    public static final String STATUS_REFUSED = "refused";

    private static final String FIELD_LESSON_ID = "lesson_id";
    private static final String FIELD_STATUS = "status";
    private static final String FIELD_ISSUE_BODY = "issue_body";
    private static final String FIELD_REASON = "reason";
    private static final String FIELD_DUPLICATES = "duplicates";

    /** Copies the list of duplicates. */
    public LessonReleaseResult {
        Objects.requireNonNull(lessonId, "lessonId");
        Objects.requireNonNull(status, FIELD_STATUS);
        duplicates = List.copyOf(duplicates);
    }

    /**
     * @return the map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_LESSON_ID, lessonId);
        map.put(FIELD_STATUS, status);
        if (issueBody != null) {
            map.put(FIELD_ISSUE_BODY, issueBody);
        }
        if (reason != null) {
            map.put(FIELD_REASON, reason);
        }
        if (!duplicates.isEmpty()) {
            map.put(FIELD_DUPLICATES, duplicates);
        }
        return map;
    }

    /**
     * @return the compact JSON representation
     */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * @param json the JSON object string
     * @return the parsed result
     * @throws IOException if the value is not an object, a required field is missing, or a released
     *                     lesson carries no issue body
     */
    public static LessonReleaseResult fromJson(String json) throws IOException {
        var map = JsonTree.asObject(JsonTree.parse(json));
        if (map == null) {
            throw new JsonFormatException("Expected JSON object for LessonReleaseResult");
        }
        var lessonId = JsonTree.string(map, FIELD_LESSON_ID);
        var status = JsonTree.string(map, FIELD_STATUS);
        if (lessonId == null || status == null) {
            throw new JsonFormatException("Missing required fields for LessonReleaseResult: lesson_id or status");
        }
        var issueBody = JsonTree.string(map, FIELD_ISSUE_BODY);
        if (STATUS_RELEASED.equals(status) && issueBody == null) {
            throw new JsonFormatException("A released lesson carries its issue_body");
        }
        var raw = JsonTree.asArray(map.get(FIELD_DUPLICATES));
        var duplicates = raw == null ? List.<String>of()
                : raw.stream().filter(String.class::isInstance).map(String.class::cast).toList();
        return new LessonReleaseResult(lessonId, status, issueBody, JsonTree.string(map, FIELD_REASON), duplicates);
    }
}
