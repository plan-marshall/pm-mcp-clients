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
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * What holds a plan, an epic, or a landing ({@code hold.show}, UC-CTL-4).
 *
 * @param holdId          the identifier of the hold
 * @param subjectId       the plan, epic, or landing that is held
 * @param subjectKind     {@code "plan"}, {@code "epic"}, or {@code "landing"}
 * @param kind            the hold's kind, one of {@link HoldKind}, or {@code null}
 * @param cause           why it does not go on
 * @param attempts        how often it was tried
 * @param lastTriedAt     when it was last tried, or {@code null}
 * @param filePath        the tampered file (an integrity hold), or {@code null}
 * @param recordedSize    the recorded size of the tampered file, or {@code null}
 * @param recordedDigest  the recorded SHA-256 digest of the tampered file, or {@code null}
 * @param currentSize     the current size of the tampered file, or {@code null}
 * @param currentDigest   the current SHA-256 digest of the tampered file, or {@code null}
 * @param acts            the acts that resolve it, in wire order
 * @param pullRequestUrl  the pull request an epic's failed landing names, or {@code null}
 * @param since           since when the hold stands, or {@code null} where the runtime names none
 * @param awaited         what the held scope awaits (an overdue wait), or {@code null} where it
 *                        awaits nothing
 * @param planId          the plan the act {@code end_plan} of an epic's hold ends, or {@code null}
 *                        where the hold names none
 */
public record HoldRecord(
        String holdId,
        String subjectId,
        String subjectKind,
        @Nullable String kind,
        String cause,
        int attempts,
        @Nullable Instant lastTriedAt,
        @Nullable String filePath,
        @Nullable Long recordedSize,
        @Nullable String recordedDigest,
        @Nullable Long currentSize,
        @Nullable String currentDigest,
        List<String> acts,
        @Nullable String pullRequestUrl,
        @Nullable Instant since,
        @Nullable AwaitedRecord awaited,
        @Nullable String planId
) {
    private static final String RECORDED_SIZE = "recorded_size";
    private static final String CURRENT_SIZE = "current_size";
    private static final String DEFAULT_SUBJECT_KIND = "plan";
    private static final String KEY_SINCE = "since";
    private static final String LAST_TRIED_AT = "last_tried_at";
    private static final String KEY_AWAITED = "awaited";
    private static final String KEY_PLAN_ID = "plan_id";

    public HoldRecord {
        Objects.requireNonNull(holdId, "holdId");
        Objects.requireNonNull(subjectId, "subjectId");
        subjectKind = subjectKind == null || subjectKind.isBlank() ? DEFAULT_SUBJECT_KIND : subjectKind;
        cause = cause != null ? cause : "";
        acts = acts != null ? List.copyOf(acts) : List.of();
    }

    /**
     * @param act the act value
     * @return {@code true} if the hold offers the act
     */
    public boolean offers(String act) {
        return acts.contains(act);
    }

    /**
     * Converts to JSON tree map.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("hold_id", holdId);
        map.put("subject_id", subjectId);
        map.put("subject_kind", subjectKind);
        map.put("kind", kind);
        map.put("cause", cause);
        if (since != null) {
            map.put(KEY_SINCE, since.toString());
        }
        map.put("attempts", attempts);
        if (lastTriedAt != null) {
            map.put(LAST_TRIED_AT, lastTriedAt.toString());
        }
        if (filePath != null) {
            map.put("file_path", filePath);
        }
        if (recordedSize != null) {
            map.put(RECORDED_SIZE, recordedSize);
        }
        if (recordedDigest != null) {
            map.put("recorded_digest", recordedDigest);
        }
        if (currentSize != null) {
            map.put(CURRENT_SIZE, currentSize);
        }
        if (currentDigest != null) {
            map.put("current_digest", currentDigest);
        }
        map.put("acts", acts);
        if (pullRequestUrl != null) {
            map.put("pull_request_url", pullRequestUrl);
        }
        if (awaited != null) {
            map.put(KEY_AWAITED, awaited.toMap());
        }
        if (planId != null) {
            map.put(KEY_PLAN_ID, planId);
        }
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
     * @return parsed hold
     * @throws IOException on format failure
     */
    public static HoldRecord fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var holdId = JsonTree.string(map, "hold_id");
        if (holdId == null) {
            holdId = JsonTree.string(map, "id");
        }
        if (holdId == null) {
            throw new JsonFormatException("Missing hold_id in HoldRecord");
        }
        var subjectKind = JsonTree.string(map, "subject_kind");
        var subjectId = subjectOf(map, subjectKind, holdId);

        var acts = readActs(map);

        var awaited = JsonTree.object(map, KEY_AWAITED);
        var attempts = JsonTree.integer(map, "attempts");
        var cause = JsonTree.string(map, "cause");

        return new HoldRecord(
                holdId,
                subjectId,
                subjectKind != null && !subjectKind.isBlank() ? subjectKind : DEFAULT_SUBJECT_KIND,
                JsonTree.string(map, "kind"),
                cause != null ? cause : "",
                attempts != null ? attempts : 0,
                instant(map, LAST_TRIED_AT),
                JsonTree.string(map, "file_path"),
                ControlJson.optLong(map, RECORDED_SIZE),
                JsonTree.string(map, "recorded_digest"),
                ControlJson.optLong(map, CURRENT_SIZE),
                JsonTree.string(map, "current_digest"),
                acts,
                JsonTree.string(map, "pull_request_url"),
                instant(map, KEY_SINCE),
                awaited != null ? AwaitedRecord.fromMap(awaited) : null,
                JsonTree.string(map, KEY_PLAN_ID)
        );
    }

    /**
     * Reads the subject of a hold written without {@code subject_id}. An epic's hold may carry the
     * plan whose end ends it beside the epic ({@code plan_id}), so the epic is read first there;
     * every other hold is the plan's where it names one.
     */
    private static String subjectOf(Map<String, Object> map, @Nullable String subjectKind, String holdId) {
        var named = JsonTree.string(map, "subject_id");
        if (named != null) {
            return named;
        }
        var plan = JsonTree.string(map, KEY_PLAN_ID);
        var epic = JsonTree.string(map, "epic_id");
        var first = "epic".equals(subjectKind) ? epic : plan;
        var second = "epic".equals(subjectKind) ? plan : epic;
        if (first != null) {
            return first;
        }
        return second != null ? second : holdId;
    }

    /**
     * @param map the hold's document
     * @param key the member that names an instant
     * @return the instant, or {@code null} where the member is absent
     * @throws JsonFormatException if the member is present and names no instant
     */
    private static @Nullable Instant instant(Map<String, Object> map, String key) throws JsonFormatException {
        var text = JsonTree.string(map, key);
        if (text == null) {
            return null;
        }
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException e) {
            throw new JsonFormatException("Malformed " + key + " in HoldRecord", e);
        }
    }

    /** The acts a document declares, in order; an entry that is not a string is skipped. */
    private static List<String> readActs(Map<String, Object> map) {
        var acts = new ArrayList<String>();
        var list = JsonTree.asArray(map.get("acts"));
        if (list != null) {
            for (var element : list) {
                if (element instanceof String text) {
                    acts.add(text);
                }
            }
        }
        return acts;
    }

    /**
     * Parses from JSON string.
     *
     * @param json JSON string
     * @return parsed hold
     * @throws IOException on format failure
     */
    public static HoldRecord fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        if (obj == null) {
            throw new JsonFormatException("Expected JSON object for HoldRecord");
        }
        return fromMap(obj);
    }
}
