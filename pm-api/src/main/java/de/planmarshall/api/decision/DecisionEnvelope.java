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
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.identity.IdentityMark;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.NeedsOperatorItem;

/**
 * Self-contained envelope of a decision delivered to an operator (UC-PLN-2).
 *
 * @param id            unique identifier (e.g. {@code "Q-007"} or {@code "WR-2"})
 * @param revision      revision number (increments on modification)
 * @param title         concise title
 * @param header        optional category or context header
 * @param subject       subject identifier or path (e.g. {@code "plan fix-relay"} or {@code "setup of pm-mcp-clients"})
 * @param scope         scope category ({@code PLAN}, {@code EPIC}, {@code ENTRY}, {@code PROJECT_SETUP}, {@code MACHINE})
 * @param askingPhase   phase or setup step that asked the decision
 * @param askingRole    role asking the question
 * @param blocks        what this decision blocks ({@code "plan"}, {@code "epic"}, {@code "setup"}, {@code "entry"}, {@code "task"}, {@code "nothing"}); an absent or blank value reads as {@link NeedsOperatorItem#BLOCKS_OTHER}, and a value outside the vocabulary is stored as the wire carries it and worded as the unknown word where it is shown
 * @param reversibility reversibility rating
 * @param description   full explanation or rationale
 * @param evidence      structured evidence payload (files, lines, diffs, metrics)
 * @param parts         constituent decision parts
 * @param deliveredAt   timestamp when delivered to the operator
 * @param isWaiver      whether this represents a gate waiver request
 * @param waiverGate    the gate under waiver if applicable
 * @param waiverResult  the gate evaluation result if applicable
 * @param waiverReason  the reason submitted by the asking role if applicable
 * @param project       the project the decision belongs to, if the runtime names one
 * @param plan          the plan the decision belongs to, if the runtime names one
 * @param projectMark   the project's identity mark, or {@code null} when the runtime sends none
 * @param address       the decision's address {@code <scope_id>/<question_id>}: its id is unique within its
 *                      scope only; {@code null} when the runtime sends none
 */
public record DecisionEnvelope(
        String id,
        int revision,
        String title,
        @Nullable String header,
        String subject,
        DecisionScope scope,
        @Nullable String askingPhase,
        @Nullable String askingRole,
        String blocks,
        Reversibility reversibility,
        @Nullable String description,
        @Nullable Map<String, Object> evidence,
        List<DecisionPart> parts,
        @Nullable Instant deliveredAt,
        boolean isWaiver,
        @Nullable String waiverGate,
        @Nullable String waiverResult,
        @Nullable String waiverReason,
        @Nullable String project,
        @Nullable String plan,
        @Nullable IdentityMark projectMark,
        @Nullable String address
) {
    private static final String TITLE_KEY = "title";
    private static final String SUBJECT_KEY = "subject";
    private static final String SCOPE_KEY = "scope";
    private static final String ADDRESS_KEY = "address";
    private static final String BLOCKS_KEY = "blocks";
    private static final String REVERSIBILITY_KEY = "reversibility";

    public DecisionEnvelope {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, TITLE_KEY);
        Objects.requireNonNull(subject, SUBJECT_KEY);
        Objects.requireNonNull(scope, SCOPE_KEY);
        Objects.requireNonNull(blocks, BLOCKS_KEY);
        Objects.requireNonNull(reversibility, REVERSIBILITY_KEY);
        parts = parts != null ? List.copyOf(parts) : List.of();
    }

    /**
     * Converts to JSON tree map.
     *
     * @return map
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("id", id);
        map.put("revision", revision);
        map.put(TITLE_KEY, title);
        if (header != null) map.put("header", header);
        map.put(SUBJECT_KEY, subject);
        map.put(SCOPE_KEY, scope.value());
        if (address != null) map.put(ADDRESS_KEY, address);
        if (askingPhase != null) map.put("asking_phase", askingPhase);
        if (askingRole != null) map.put("asking_role", askingRole);
        map.put(BLOCKS_KEY, blocks);
        map.put(REVERSIBILITY_KEY, reversibility.value());
        if (description != null) map.put("description", description);
        if (evidence != null) map.put("evidence", evidence);

        var partsList = new ArrayList<Map<String, Object>>();
        for (var p : parts) {
            partsList.add(p.toMap());
        }
        map.put("parts", partsList);

        if (deliveredAt != null) {
            map.put("delivered_at", deliveredAt.toString());
        }
        map.put("is_waiver", isWaiver);
        if (waiverGate != null) map.put("waiver_gate", waiverGate);
        if (waiverResult != null) map.put("waiver_result", waiverResult);
        if (waiverReason != null) map.put("waiver_reason", waiverReason);
        if (project != null) map.put("project", project);
        if (plan != null) map.put("plan", plan);
        IdentityMark.write(map, IdentityMark.PROJECT_MEMBER, projectMark);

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
     * @return parsed DecisionEnvelope
     * @throws IOException on error
     */
    public static DecisionEnvelope fromJson(String json) throws IOException {
        var parsed = JsonTree.parse(json);
        var map = JsonTree.asObject(parsed);
        if (map == null) throw new JsonFormatException("Expected JSON object for DecisionEnvelope");
        return fromMap(map);
    }

    /**
     * Parses from a JSON map.
     *
     * @param map tree map
     * @return parsed DecisionEnvelope
     * @throws IOException if the message carries no id, or names a scope this version does not know: such a
     *                     decision cannot be answered
     */
    public static DecisionEnvelope fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var id = JsonTree.string(map, "id");
        if (id == null || id.isBlank()) {
            throw new JsonFormatException("Missing id in DecisionEnvelope");
        }
        var rev = Objects.requireNonNullElse(JsonTree.integer(map, "revision"), 1);
        var title = Objects.requireNonNullElse(JsonTree.string(map, TITLE_KEY), "");
        var subject = JsonTree.string(map, SUBJECT_KEY);
        if (subject == null) {
            var plan = JsonTree.string(map, "plan");
            subject = plan != null ? "plan " + plan : id;
        }

        var scope = scopeOf(map);
        var revStr = JsonTree.string(map, REVERSIBILITY_KEY);
        var reversibility = revStr != null ? Reversibility.fromValue(revStr) : Reversibility.REVERSIBLE;
        var isWaiver = Boolean.TRUE.equals(JsonTree.bool(map, "is_waiver")) || id.startsWith("WR-")
                || "waiver".equalsIgnoreCase(JsonTree.string(map, "kind"));

        return new DecisionEnvelope(
                id, rev, title, JsonTree.string(map, "header"), subject, scope,
                firstString(map, "asking_phase", "phase"), firstString(map, "asking_role", "role"),
                blocksOf(map), reversibility,
                JsonTree.string(map, "description"), evidenceOf(map.get("evidence")), partsOf(map.get("parts")),
                deliveredAt(JsonTree.string(map, "delivered_at")),
                isWaiver, firstString(map, "waiver_gate", "gate"), firstString(map, "waiver_result", "result"),
                firstString(map, "waiver_reason", "reason"),
                JsonTree.string(map, "project"), JsonTree.string(map, "plan"),
                IdentityMark.fromValue(map.get(IdentityMark.PROJECT_MEMBER)),
                JsonTree.string(map, ADDRESS_KEY)
        );
    }

    /**
     * The scope as the wire names it; an unknown one is refused, never read as a plan's. A decision that
     * names no scope is a plan's only where it names that plan.
     */
    private static DecisionScope scopeOf(Map<String, Object> map) throws JsonFormatException {
        var wire = JsonTree.string(map, SCOPE_KEY);
        if (wire == null) {
            if (JsonTree.string(map, "plan") != null) {
                return DecisionScope.PLAN;
            }
            throw new JsonFormatException("Missing scope in DecisionEnvelope");
        }
        try {
            return DecisionScope.fromValue(wire);
        } catch (IllegalArgumentException _) {
            throw new JsonFormatException("Unknown scope in DecisionEnvelope: " + wire);
        }
    }

    /**
     * Reads what the decision blocks: the wire value as it stands, or
     * {@link NeedsOperatorItem#BLOCKS_OTHER} for an absent or blank one; never a default that claims
     * the decision blocks its plan. A value outside the vocabulary keeps its wire spelling here and
     * is worded as the unknown word where it is shown, so a record read from a later runtime is
     * re-served unchanged.
     */
    private static String blocksOf(Map<String, Object> map) {
        var wire = JsonTree.string(map, BLOCKS_KEY);
        return wire == null || wire.isBlank() ? NeedsOperatorItem.BLOCKS_OTHER : wire;
    }

    /** The member under the current name, else the one under the legacy name. */
    private static @Nullable String firstString(Map<String, Object> map, String current, String legacy) {
        var value = JsonTree.string(map, current);
        return value != null ? value : JsonTree.string(map, legacy);
    }

    private static @Nullable Map<String, Object> evidenceOf(@Nullable Object evidence) {
        if (!(evidence instanceof Map<?, ?> source)) {
            return null;
        }
        var copy = new LinkedHashMap<String, Object>();
        for (var entry : source.entrySet()) {
            copy.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return copy;
    }

    private static List<DecisionPart> partsOf(@Nullable Object parts) {
        var result = new ArrayList<DecisionPart>();
        if (parts instanceof List<?> list) {
            for (var item : list) {
                var part = JsonTree.asObject(item);
                if (part != null) {
                    result.add(DecisionPart.fromMap(part));
                }
            }
        }
        return result;
    }

    /**
     * An unreadable delivery time is unknown, never the moment of reading: that would invent how long the
     * decision has waited.
     */
    private static @Nullable Instant deliveredAt(@Nullable String text) {
        if (text == null) {
            return null;
        }
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException _) {
            return null;
        }
    }
}
