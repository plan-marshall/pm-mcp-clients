/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.onboarding;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * One remembered consent as kept in {@code consents.json} and listed in the machine settings
 * (UC-ONB-10, design Consents, The Remembered Consents).
 *
 * <p>A consent of a kind this contract does not know stays in the list, by its wire name: leaving it
 * out would hide a permission that was given, and the clients list it with that name and can
 * withdraw it.
 *
 * @param kind        the wire name of the consent kind as it was served, e.g. {@code scan_harnesses};
 *                    {@link #knownKind()} resolves it, and a withdrawal names the record by its id
 * @param status      the outcome of the consent state
 * @param remember    {@code true} when {@code yes, and don't ask again} was chosen
 * @param grantedAt   when the consent was given, ISO-8601, or {@code null} where unknown
 * @param channel     the channel that gave it, {@code terminal} or the label of a paired device
 * @param project     the project of a kind that belongs to a project, or {@code null}
 * @param scriptCount the number of scripts a {@code run_checkout_scripts} covers, or {@code null}
 * @param consentId   the id the runtime names this one record by, which its withdrawal is addressed to
 *                    ({@code DELETE /api/v1/machine/consents/{consent_id}}), or {@code null} where the
 *                    runtime names none: such a record cannot be withdrawn by a client
 * @param scripts     the scripts a {@code run_checkout_scripts} covers, where the runtime names them
 */
public record ConsentRecord(
        String kind,
        ConsentStatus status,
        boolean remember,
        @Nullable String grantedAt,
        @Nullable String channel,
        @Nullable String project,
        @Nullable Integer scriptCount,
        @Nullable String consentId,
        List<ConsentScript> scripts
) {
    public ConsentRecord {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(status, "status is required");
        scripts = List.copyOf(scripts);
    }

    /**
     * A consent by its wire name that names no scripts.
     *
     * @param kind        the wire name of the consent kind
     * @param status      the outcome of the consent state
     * @param remember    {@code true} when {@code yes, and don't ask again} was chosen
     * @param grantedAt   when the consent was given, ISO-8601, or {@code null} where unknown
     * @param channel     the channel that gave it
     * @param project     the project of a kind that belongs to a project, or {@code null}
     * @param scriptCount the number of scripts a {@code run_checkout_scripts} covers, or {@code null}
     * @param consentId   the id the runtime names the record by, or {@code null}
     */
    public ConsentRecord(String kind, ConsentStatus status, boolean remember, @Nullable String grantedAt,
                         @Nullable String channel, @Nullable String project, @Nullable Integer scriptCount,
                         @Nullable String consentId) {
        this(kind, status, remember, grantedAt, channel, project, scriptCount, consentId, List.of());
    }

    /**
     * A consent of a kind of the contract.
     *
     * @param kind        the consent kind
     * @param status      the outcome of the consent state
     * @param remember    {@code true} when {@code yes, and don't ask again} was chosen
     * @param grantedAt   when the consent was given, ISO-8601, or {@code null} where unknown
     * @param channel     the channel that gave it
     * @param project     the project of a kind that belongs to a project, or {@code null}
     * @param scriptCount the number of scripts a {@code run_checkout_scripts} covers, or {@code null}
     */
    public ConsentRecord(ConsentKind kind, ConsentStatus status, boolean remember, @Nullable String grantedAt,
                         @Nullable String channel, @Nullable String project, @Nullable Integer scriptCount) {
        this(kind.wireValue(), status, remember, grantedAt, channel, project, scriptCount, null);
    }

    /**
     * A consent of a kind of the contract, as the runtime names it.
     *
     * @param kind        the consent kind
     * @param status      the outcome of the consent state
     * @param remember    {@code true} when {@code yes, and don't ask again} was chosen
     * @param grantedAt   when the consent was given, ISO-8601, or {@code null} where unknown
     * @param channel     the channel that gave it
     * @param project     the project of a kind that belongs to a project, or {@code null}
     * @param scriptCount the number of scripts a {@code run_checkout_scripts} covers, or {@code null}
     * @param consentId   the id the runtime names the record by, or {@code null}
     */
    public ConsentRecord(ConsentKind kind, ConsentStatus status, boolean remember, @Nullable String grantedAt,
                         @Nullable String channel, @Nullable String project, @Nullable Integer scriptCount,
                         @Nullable String consentId) {
        this(kind.wireValue(), status, remember, grantedAt, channel, project, scriptCount, consentId);
    }

    /**
     * @return the kind of the contract the wire name answers to, or {@code null} for a kind this
     *         contract does not know
     */
    public @Nullable ConsentKind knownKind() {
        return ConsentKind.fromWire(kind);
    }

    /**
     * @return the message key of the kind's title, or {@code null} for a kind this contract does not
     *         know, which a client names by its wire name
     */
    public @Nullable String titleKey() {
        var known = knownKind();
        return known != null ? known.titleKey() : null;
    }

    /**
     * Converts to a JSON tree map.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("kind", kind);
        map.put("status", status.wireValue());
        map.put("remember", remember);
        if (grantedAt != null) {
            map.put("granted_at", grantedAt);
        }
        if (channel != null) {
            map.put("channel", channel);
        }
        if (project != null) {
            map.put("project", project);
        }
        if (scriptCount != null) {
            map.put("script_count", scriptCount);
        }
        if (consentId != null) {
            map.put("consent_id", consentId);
        }
        if (!scripts.isEmpty()) {
            map.put("scripts", scripts.stream().map(ConsentScript::toMap).toList());
        }
        return map;
    }

    /**
     * Serializes to a JSON string.
     *
     * @return JSON string
     */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * Parses from a JSON tree map.
     *
     * @param map map representation
     * @return parsed record
     * @throws IOException on format failure
     */
    public static ConsentRecord fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var kind = JsonTree.string(map, "kind");
        if (kind == null || kind.isBlank()) {
            throw new JsonFormatException("Missing kind in ConsentRecord");
        }
        var status = ConsentStatus.fromWire(JsonTree.string(map, "status"));
        if (status == null) {
            status = ConsentStatus.REMEMBERED;
        }
        return new ConsentRecord(kind, status,
                Boolean.TRUE.equals(JsonTree.bool(map, "remember")),
                JsonTree.string(map, "granted_at"),
                JsonTree.string(map, "channel"),
                JsonTree.string(map, "project"),
                JsonTree.integer(map, "script_count"),
                JsonTree.string(map, "consent_id"), ConsentScript.listOf(map));
    }

    /**
     * Parses from a JSON string.
     *
     * @param json JSON string
     * @return parsed record
     * @throws IOException on format failure
     */
    public static ConsentRecord fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        if (obj == null) {
            throw new JsonFormatException("Expected JSON object for ConsentRecord");
        }
        return fromMap(obj);
    }
}
