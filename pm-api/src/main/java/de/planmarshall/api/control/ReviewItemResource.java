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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * One item of an epic's findings or watches review (design <em>Reviewing Findings or Watches</em>).
 *
 * <p>An item from outside the machine carries {@code untrusted} and its text is shown as text,
 * never rendered.
 *
 * @param itemId    the item id ({@code F-0004})
 * @param register  {@code findings} or {@code watches}
 * @param statement what it says
 * @param rules     the rules a fix or a check must hold
 * @param origin    where it came from, or {@code null}
 * @param trust     {@code trusted} or {@code untrusted}
 * @param disposition the item's disposition ({@code disposition}); an item that names none is open. A
 *                  member {@code state} is not read: the contract names the member {@code disposition}
 * @param proposal  what the planning role proposes to do with it, or {@code null} where it made no proposal
 * @param version   the version of the record the item stands on, which an answer to the proposal names,
 *                  or {@code null} where the runtime names none
 */
public record ReviewItemResource(
        String itemId,
        String register,
        String statement,
        List<String> rules,
        @Nullable String origin,
        String trust,
        ReviewDisposition disposition,
        @Nullable ReviewProposal proposal,
        @Nullable String version
) {

    private static final String DEFAULT_REGISTER = "findings";
    private static final String KEY_VERSION = "version";
    private static final String KEY_DISPOSITION = "disposition";
    private static final String DEFAULT_TRUST = "trusted";

    public ReviewItemResource {
        Objects.requireNonNull(itemId, "itemId");
        register = register != null && !register.isBlank() ? register : DEFAULT_REGISTER;
        statement = statement != null ? statement : "";
        rules = rules != null ? List.copyOf(rules) : List.of();
        trust = trust != null && !trust.isBlank() ? trust : DEFAULT_TRUST;
        disposition = disposition != null ? disposition : ReviewDisposition.OPEN;
    }

    /**
     * @return whether <em>Accept the remaining</em> answers the item's proposal: it is one this client
     *         knows and could show, and the item names the version it was seen at
     */
    public boolean hasProposalToAnswer() {
        return proposal != null && proposal.knownKind() != null && version != null;
    }

    /**
     * @return whether accepting the proposal decides the item. One proposed for a plan or for the
     *         watches stays open, since it needs a drafted plan or a trigger first.
     */
    public boolean isDecidedByItsProposal() {
        if (proposal == null || !hasProposalToAnswer()) {
            return false;
        }
        var kind = proposal.knownKind();
        return kind == ReviewProposal.Kind.KEEP || kind == ReviewProposal.Kind.DROP;
    }

    /**
     * @return {@code true} if the item came from outside the machine
     */
    public boolean isUntrusted() {
        return "untrusted".equals(trust);
    }

    /**
     * @return the map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("item_id", itemId);
        map.put("register", register);
        map.put("statement", statement);
        map.put("rules", rules);
        map.put("origin", origin);
        map.put("trust", trust);
        map.put(KEY_DISPOSITION, disposition.value());
        if (proposal != null) {
            map.put("proposal", proposal.toMap());
        }
        if (version != null) {
            map.put(KEY_VERSION, version);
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
     * @param map the input map
     * @return the parsed item
     * @throws IOException if a required field is missing
     */
    public static ReviewItemResource fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var itemId = JsonTree.string(map, "item_id");
        if (itemId == null) {
            throw new JsonFormatException("Missing item_id in ReviewItemResource");
        }
        var named = JsonTree.string(map, KEY_DISPOSITION);
        var disposition = named != null && !named.isBlank() ? ReviewDisposition.fromValue(named) : ReviewDisposition.OPEN;
        if (disposition == null) {
            throw new JsonFormatException("Unknown disposition in ReviewItemResource: " + named);
        }
        var register = JsonTree.string(map, "register");
        var statement = JsonTree.string(map, "statement");
        var trust = JsonTree.string(map, "trust");
        var version = JsonTree.string(map, KEY_VERSION);
        return new ReviewItemResource(itemId,
                register != null && !register.isBlank() ? register : DEFAULT_REGISTER,
                statement != null ? statement : "",
                ControlJson.readStrings(map, "rules"),
                JsonTree.string(map, "origin"),
                trust != null && !trust.isBlank() ? trust : DEFAULT_TRUST,
                disposition,
                ReviewProposal.fromValue(map.get("proposal")),
                version != null && !version.isBlank() ? version : null);
    }

    /**
     * @param json the JSON object string
     * @return the parsed item
     * @throws IOException if the value is not an object
     */
    public static ReviewItemResource fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        if (obj == null) {
            throw new JsonFormatException("Expected JSON object for ReviewItemResource");
        }
        return fromMap(obj);
    }
}
