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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;

/**
 * What the planning role proposes to do with an item of a review, and why
 * ({@code review-draft.schema.json}, <em>proposal</em>).
 *
 * <p>The kind stays the wire's word, so that a proposal of a newer runtime is kept as it is and not
 * taken for another one: {@link #knownKind()} says whether this client knows it.
 *
 * @param kind      the wire name of the kind
 * @param rationale why the planning role proposes it, in its own words
 */
public record ReviewProposal(String kind, String rationale) {

    private static final String KEY_KIND = "kind";
    private static final String KEY_RATIONALE = "rationale";

    /**
     * The closed set of what the planning role proposes.
     */
    public enum Kind {

        /** Keep the item in its register. */
        KEEP("keep"),

        /** Drop it, with the rationale as the reason. */
        DROP("drop"),

        /** Make a plan of it, whose draft the operator reads before it is staged. */
        PROMOTE("promote"),

        /** Move a finding to the watches. */
        MOVE_TO_WATCHES("move_to_watches");

        private final String wireValue;

        Kind(String wireValue) {
            this.wireValue = wireValue;
        }

        /**
         * @return the wire name, e.g. {@code move_to_watches}
         */
        public String wireValue() {
            return wireValue;
        }
    }

    public ReviewProposal {
        Objects.requireNonNull(kind, KEY_KIND);
        Objects.requireNonNull(rationale, KEY_RATIONALE);
    }

    /**
     * @return the kind, or {@code null} for one this client does not know
     */
    public @Nullable Kind knownKind() {
        for (var known : Kind.values()) {
            if (known.wireValue.equals(kind)) {
                return known;
            }
        }
        return null;
    }

    /**
     * Reads the proposal of an item.
     *
     * @param value the value of the item's member {@code proposal}
     * @return the proposal, or {@code null} where none is made or it names no kind or no rationale
     */
    static @Nullable ReviewProposal fromValue(@Nullable Object value) {
        var map = JsonTree.asObject(value);
        var kind = map != null ? JsonTree.string(map, KEY_KIND) : null;
        var rationale = map != null ? JsonTree.string(map, KEY_RATIONALE) : null;
        return kind == null || kind.isBlank() || rationale == null || rationale.isBlank() ? null
                : new ReviewProposal(kind, rationale);
    }

    /**
     * @return the map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(KEY_KIND, kind);
        map.put(KEY_RATIONALE, rationale);
        return map;
    }
}
