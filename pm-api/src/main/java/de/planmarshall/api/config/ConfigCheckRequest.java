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

import java.util.LinkedHashMap;
import java.util.Map;

import de.planmarshall.api.json.JsonTree;

/**
 * The body of {@code POST /api/v1/config/check} (candidate wire contract): the absolute root of the
 * checkout whose team configuration is checked.
 *
 * @param root the absolute checkout root
 */
public record ConfigCheckRequest(String root) {

    public static final String FIELD_ROOT = "root";

    public ConfigCheckRequest {
        if (root == null || root.isBlank()) {
            throw new IllegalArgumentException("root must not be blank");
        }
    }

    /** @return the map representation */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_ROOT, root);
        return map;
    }

    /** @return the JSON representation */
    public String toJson() {
        return JsonTree.write(toMap());
    }
}
