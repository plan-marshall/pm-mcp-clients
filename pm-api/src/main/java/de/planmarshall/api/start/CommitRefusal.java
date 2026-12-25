/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.start;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import de.planmarshall.api.chat.MessageText;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * The fact {@code commit_refused} of a ready step (State Catalogue, {@code start.ready} and
 * {@code start-epic.ready}): the creation was refused, nothing was created, and the entry stands at
 * its ready step again with the cause.
 *
 * @param reason the closed reason, or {@link CommitRefusalReason#OTHER} for one this client does not know
 * @param detail the cause as a message key with its arguments, such as the id that was taken and one
 *               that is free
 */
public record CommitRefusal(CommitRefusalReason reason, MessageText detail) {

    public static final String FIELD_REASON = "reason";
    public static final String FIELD_DETAIL = "detail";

    /** The prefix of the message keys, followed by the reason's wire value. */
    public static final String KEY_PREFIX = "start.commit_refused.";

    /** The argument that names the refused id. */
    public static final String ARG_ID = "id";

    /** The argument that names an id that is free. */
    public static final String ARG_FREE = "free";

    private static final String TYPE = "CommitRefusal";
    private static final Set<String> KNOWN_FIELDS = Set.of(FIELD_REASON, FIELD_DETAIL);

    public CommitRefusal {
        Objects.requireNonNull(reason, FIELD_REASON);
        Objects.requireNonNull(detail, FIELD_DETAIL);
    }

    /**
     * @param reason the reason
     * @param args   the arguments of the reason's own message key
     * @return a refusal whose detail is the reason's own message
     */
    public static CommitRefusal of(CommitRefusalReason reason, Map<String, Object> args) {
        return new CommitRefusal(reason, new MessageText(KEY_PREFIX + reason.wireValue(), args));
    }

    /**
     * @param id   the id that was taken
     * @param free an id that is free
     * @return a refusal because the id was taken meanwhile
     */
    public static CommitRefusal idTaken(String id, String free) {
        return of(CommitRefusalReason.PLAN_ID_TAKEN, Map.of(ARG_ID, id, ARG_FREE, free));
    }

    /**
     * @return the map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_REASON, reason.wireValue());
        map.put(FIELD_DETAIL, detail.toMap());
        return map;
    }

    /**
     * @param map the input map
     * @return the parsed refusal
     * @throws IOException if a member is missing or unknown
     */
    public static CommitRefusal fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        StartJson.requireOnlyKnown(map, KNOWN_FIELDS, TYPE);
        var wire = JsonTree.string(map, FIELD_REASON);
        if (wire == null || wire.isBlank()) {
            throw new JsonFormatException("Missing required field for " + TYPE + ": " + FIELD_REASON);
        }
        var known = CommitRefusalReason.fromWireOrNull(wire);
        var reason = known != null ? known : CommitRefusalReason.OTHER;
        var detail = JsonTree.optionalObject(map, FIELD_DETAIL, TYPE);
        if (detail.isEmpty()) {
            throw new JsonFormatException("Missing required field for " + TYPE + ": " + FIELD_DETAIL);
        }
        return new CommitRefusal(reason, MessageText.fromMap(detail.get()));
    }
}
