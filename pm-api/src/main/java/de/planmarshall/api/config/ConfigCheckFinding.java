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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * One finding of {@code POST /api/v1/config/check} (candidate wire contract): the file of the
 * team configuration, the JSON pointer and/or line within it, the reason, and the consequence
 * class.
 *
 * @param file           the configuration file
 * @param pointer        the JSON pointer within the file, or {@code null}
 * @param line           the line within the file, or {@code null}
 * @param reason         the human-readable reason
 * @param classification the consequence class
 */
public record ConfigCheckFinding(String file, @Nullable String pointer, @Nullable Integer line, String reason,
                                 ConfigFindingClass classification) {

    public static final String FIELD_FILE = "file";
    public static final String FIELD_POINTER = "pointer";
    public static final String FIELD_LINE = "line";
    public static final String FIELD_REASON = "reason";
    public static final String FIELD_CLASS = "class";

    public ConfigCheckFinding {
        if (file == null || file.isBlank()) {
            throw new IllegalArgumentException("file must not be blank");
        }
        if (reason == null) {
            throw new IllegalArgumentException("reason must not be null");
        }
        Objects.requireNonNull(classification, "classification");
        if (line != null && line < 1) {
            throw new IllegalArgumentException("line must be positive: " + line);
        }
    }

    /**
     * @return the map representation
     */
    public Map<String, @Nullable Object> toMap() {
        var map = new LinkedHashMap<String, @Nullable Object>();
        map.put(FIELD_FILE, file);
        if (pointer != null) {
            map.put(FIELD_POINTER, pointer);
        }
        if (line != null) {
            map.put(FIELD_LINE, line);
        }
        map.put(FIELD_REASON, reason);
        map.put(FIELD_CLASS, classification.wire());
        return map;
    }

    /** @return the JSON representation */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * @param map the map representation
     * @return the finding
     * @throws IOException on format failure
     */
    public static ConfigCheckFinding fromMap(Map<String, Object> map) throws IOException {
        var file = JsonTree.string(map, FIELD_FILE);
        if (file == null || file.isBlank()) {
            throw new JsonFormatException("Missing " + FIELD_FILE + " in ConfigCheckFinding");
        }
        var reason = JsonTree.string(map, FIELD_REASON);
        if (reason == null) {
            throw new JsonFormatException("Missing " + FIELD_REASON + " in ConfigCheckFinding");
        }
        var classification = ConfigFindingClass.fromWireOrNull(JsonTree.string(map, FIELD_CLASS));
        if (classification == null) {
            throw new JsonFormatException(
                    "Unknown " + FIELD_CLASS + " in ConfigCheckFinding: " + JsonTree.string(map, FIELD_CLASS));
        }
        var pointer = JsonTree.string(map, FIELD_POINTER);
        Integer line = null;
        if (map.get(FIELD_LINE) != null) {
            try {
                line = Math.toIntExact(JsonTree.integralNumber(map, FIELD_LINE, 1, Integer.MAX_VALUE));
            } catch (IllegalArgumentException e) {
                throw new JsonFormatException("Invalid " + FIELD_LINE + " in ConfigCheckFinding", e);
            }
        }
        return new ConfigCheckFinding(file, pointer, line, reason, classification);
    }

    /**
     * @param json the JSON representation
     * @return the finding
     * @throws IOException on format failure
     */
    public static ConfigCheckFinding fromJson(String json) throws IOException {
        var map = JsonTree.asObject(JsonTree.parse(json));
        if (map == null) {
            throw new JsonFormatException("Expected JSON object for ConfigCheckFinding");
        }
        return fromMap(map);
    }
}
