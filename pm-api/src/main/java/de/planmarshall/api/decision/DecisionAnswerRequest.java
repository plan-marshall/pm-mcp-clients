/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.decision;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * Payload sent by an operator client to answer, waive, decline, or withdraw a decision (UC-PLN-2).
 * <p>
 * The channel is the listener's: the runtime knows on which listener an answer arrived. An absent channel
 * stays absent and is never read as a default; the terminal still sends its own {@code cli}.
 *
 * @param revision    the revision of the decision this answers, as the client read it: an act against an older
 *                    one is refused {@code conflict}
 * @param partAnswers map of part ID to chosen option key or entered value
 * @param option      single choice option if answering single-part decision directly
 * @param ownWords    free-text answer in operator's own words
 * @param note        optional accompanying note
 * @param action      explicit action ({@code "answer"}, {@code "waive"}, {@code "decline"}, {@code "withdraw"})
 * @param reason      mandatory operator reason when action is {@code "waive"} or {@code "decline"}
 * @param channel     operator channel ({@code cli} or {@code web}), or {@code null} when the client sent none
 * @param device      optional device identifier or label
 * @param requestId   the client's own identifier of this answer, or {@code null} when the client sent none;
 *                    {@link DecisionAnsweredEvent} does not carry it: a client knows its own answer from the
 *                    response to its own act
 */
public record DecisionAnswerRequest(
        int revision,
        Map<String, Object> partAnswers,
        @Nullable String option,
        @Nullable String ownWords,
        @Nullable String note,
        @Nullable String action,
        @Nullable String reason,
        @Nullable String channel,
        @Nullable String device,
        @Nullable String requestId
) {
    /** The wire name of the revision, the same in the withdrawal of a decision. */
    public static final String FIELD_REVISION = "revision";

    public DecisionAnswerRequest {
        partAnswers = partAnswers != null ? Map.copyOf(partAnswers) : Map.of();
    }

    /**
     * Converts to JSON tree map.
     *
     * @return map
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_REVISION, revision);
        if (!partAnswers.isEmpty()) {
            map.put("part_answers", partAnswers);
        }
        if (option != null) {
            map.put("option", option);
        }
        if (ownWords != null) {
            map.put("words", ownWords);
        }
        if (note != null) {
            map.put("note", note);
        }
        if (action != null) {
            map.put("action", action);
        }
        if (reason != null) {
            map.put("reason", reason);
        }
        if (channel != null) {
            map.put("channel", channel);
        }
        if (device != null) {
            map.put("device", device);
        }
        if (requestId != null) {
            map.put("request_id", requestId);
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
     * Parses from a JSON string.
     *
     * @param json JSON string
     * @return parsed DecisionAnswerRequest
     * @throws IOException on error
     */
    public static DecisionAnswerRequest fromJson(String json) throws IOException {
        var parsed = JsonTree.parse(json);
        var map = JsonTree.asObject(parsed);
        if (map == null) throw new JsonFormatException("Expected JSON object for DecisionAnswerRequest");
        return fromMap(map);
    }

    /**
     * Parses from a JSON map.
     *
     * @param map tree map
     * @return parsed request
     * @throws JsonFormatException if the answer names no whole revision: it is not known then what it answers
     */
    public static DecisionAnswerRequest fromMap(Map<String, Object> map) throws JsonFormatException {
        Objects.requireNonNull(map, "map");
        var revision = JsonTree.positiveInteger(map, FIELD_REVISION);
        if (revision == null) {
            throw new JsonFormatException("No revision in DecisionAnswerRequest");
        }
        var channel = JsonTree.string(map, "channel");
        var device = JsonTree.string(map, "device");
        var option = JsonTree.string(map, "option");
        var ownWords = JsonTree.string(map, "words");
        if (ownWords == null) ownWords = JsonTree.string(map, "own_words");
        var note = JsonTree.string(map, "note");
        var action = JsonTree.string(map, "action");
        var reason = JsonTree.string(map, "reason");
        var requestId = JsonTree.string(map, "request_id");

        var answers = new LinkedHashMap<String, Object>();
        var paObj = map.get("part_answers");
        if (paObj instanceof Map<?, ?> pm) {
            for (var entry : pm.entrySet()) {
                answers.put(String.valueOf(entry.getKey()), entry.getValue());
            }
        } else if (option != null) {
            answers.put("1", option);
        }

        return new DecisionAnswerRequest(revision, answers, option, ownWords, note, action, reason, channel, device, requestId);
    }
}
