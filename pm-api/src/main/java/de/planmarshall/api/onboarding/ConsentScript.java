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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import de.planmarshall.api.json.JsonTree;

/**
 * One script a remembered {@code run_checkout_scripts} covers: the consent holds for its content, so a
 * script that changed is asked about again.
 *
 * @param command the script with its arguments, as it is run
 * @param sha256  the digest of the script's content
 */
public record ConsentScript(String command, String sha256) {

    private static final String FIELD_COMMAND = "command";
    private static final String FIELD_SHA256 = "sha256";

    public ConsentScript {
        Objects.requireNonNull(command, FIELD_COMMAND);
        Objects.requireNonNull(sha256, FIELD_SHA256);
    }

    /**
     * @return the JSON tree of this script
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_COMMAND, command);
        map.put(FIELD_SHA256, sha256);
        return map;
    }

    /**
     * @param map the JSON tree of a consent
     * @return the scripts it names; an entry without a command or a digest is left out, since the count of
     *         the consent still names it
     */
    static List<ConsentScript> listOf(Map<String, Object> map) {
        return Optional.ofNullable(JsonTree.asArray(map.get("scripts"))).orElse(List.of()).stream()
                .map(JsonTree::asObject).filter(Objects::nonNull)
                .filter(script -> JsonTree.string(script, FIELD_COMMAND) != null
                        && JsonTree.string(script, FIELD_SHA256) != null)
                .map(script -> new ConsentScript(Objects.requireNonNull(JsonTree.string(script, FIELD_COMMAND)),
                        Objects.requireNonNull(JsonTree.string(script, FIELD_SHA256)))).toList();
    }
}
