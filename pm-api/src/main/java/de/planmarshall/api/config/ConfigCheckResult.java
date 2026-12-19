/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * The result of {@code POST /api/v1/config/check} (candidate wire contract): the findings of the
 * checked configuration root.
 *
 * @param findings the findings
 */
public record ConfigCheckResult(List<ConfigCheckFinding> findings) {

    public static final String FIELD_FINDINGS = "findings";

    public ConfigCheckResult {
        findings = List.copyOf(findings);
    }

    /**
     * @return the map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_FINDINGS, findings.stream().map(ConfigCheckFinding::toMap).toList());
        return map;
    }

    /** @return the JSON representation */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * @param map the map representation
     * @return the result
     * @throws IOException on format failure
     */
    public static ConfigCheckResult fromMap(Map<String, Object> map) throws IOException {
        var array = JsonTree.asArray(map.get(FIELD_FINDINGS));
        if (array == null) {
            throw new JsonFormatException("Missing or non-array " + FIELD_FINDINGS + " in ConfigCheckResult");
        }
        var parsed = new ArrayList<ConfigCheckFinding>();
        for (var element : array) {
            var finding = JsonTree.asObject(element);
            if (finding == null) {
                throw new JsonFormatException("A finding of ConfigCheckResult is no JSON object");
            }
            parsed.add(ConfigCheckFinding.fromMap(finding));
        }
        return new ConfigCheckResult(parsed);
    }

    /**
     * @param json the JSON representation
     * @return the result
     * @throws IOException on format failure
     */
    public static ConfigCheckResult fromJson(String json) throws IOException {
        var map = JsonTree.asObject(JsonTree.parse(json));
        if (map == null) {
            throw new JsonFormatException("Expected JSON object for ConfigCheckResult");
        }
        return fromMap(map);
    }
}
