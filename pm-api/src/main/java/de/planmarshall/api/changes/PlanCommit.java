/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.changes;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * One of a plan's own commits, as the list of the plan's changes names it ({@code commits[]},
 * PM-ARCH-11): the plan's commits up to the capture's head, newest first. A merge of the base into the
 * plan's branch is no entry, because its lines are not the plan's.
 * <p>
 * The title is written by a worker: a client shows it as plain text, never as markup and never as a
 * link it follows.
 *
 * @param sha         the commit
 * @param title       the first line of its message
 * @param at          when it was made, or {@code null} where the runtime names no time
 * @param deliverable the deliverable it belongs to where the change ledger names one, or {@code null}
 * @param remediation the remediation it belongs to where the change ledger names one, or {@code null}
 * @param files       how many files it changed
 * @param added       the lines it added
 * @param removed     the lines it removed
 */
public record PlanCommit(
        String sha,
        String title,
        @Nullable Instant at,
        @Nullable String deliverable,
        @Nullable String remediation,
        int files,
        int added,
        int removed
) {

    private static final String FIELD_SHA = "sha";
    private static final String FIELD_TITLE = "title";
    private static final String FIELD_AT = "at";
    private static final String FIELD_DELIVERABLE = "deliverable";
    private static final String FIELD_REMEDIATION = "remediation";
    private static final String FIELD_FILES = "files";
    private static final String FIELD_ADDED = "added";
    private static final String FIELD_REMOVED = "removed";

    public PlanCommit {
        Objects.requireNonNull(sha, FIELD_SHA);
        Objects.requireNonNull(title, FIELD_TITLE);
        if (sha.isBlank()) {
            throw new IllegalArgumentException("A commit names its sha");
        }
        if (files < 0 || added < 0 || removed < 0) {
            throw new IllegalArgumentException("A size of a commit is never negative");
        }
    }

    /**
     * @return the map representation, in the order of the wire contract
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_SHA, sha);
        map.put(FIELD_TITLE, title);
        if (at != null) {
            map.put(FIELD_AT, at.toString());
        }
        if (deliverable != null) {
            map.put(FIELD_DELIVERABLE, deliverable);
        }
        if (remediation != null) {
            map.put(FIELD_REMEDIATION, remediation);
        }
        map.put(FIELD_FILES, files);
        map.put(FIELD_ADDED, added);
        map.put(FIELD_REMOVED, removed);
        return map;
    }

    /**
     * @param map the map representation
     * @return the parsed commit
     * @throws IOException if the sha is missing or blank, the time is no instant, or a size is no count
     */
    public static PlanCommit fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var sha = JsonTree.string(map, FIELD_SHA);
        if (sha == null || sha.isBlank()) {
            throw new JsonFormatException("Missing " + FIELD_SHA + " in a commit of a plan");
        }
        var title = JsonTree.string(map, FIELD_TITLE);
        return new PlanCommit(sha, title != null ? title : "", instant(map),
                JsonTree.string(map, FIELD_DELIVERABLE), JsonTree.string(map, FIELD_REMEDIATION),
                (int) JsonTree.integralNumber(map, FIELD_FILES, 0, Integer.MAX_VALUE),
                (int) JsonTree.integralNumber(map, FIELD_ADDED, 0, Integer.MAX_VALUE),
                (int) JsonTree.integralNumber(map, FIELD_REMOVED, 0, Integer.MAX_VALUE));
    }

    private static @Nullable Instant instant(Map<String, Object> map) throws JsonFormatException {
        var text = JsonTree.string(map, FIELD_AT);
        if (text == null) {
            return null;
        }
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException _) {
            throw new JsonFormatException("The time of a commit is no instant: " + text);
        }
    }
}
