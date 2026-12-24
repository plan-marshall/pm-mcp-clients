/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.speech;

import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;

/**
 * The local speech model of the method {@code local} (PM-WF-24).
 *
 * @param name        the model's name as its check found it, or {@code null} before a check
 * @param modelPath   the model file by its path on the machine, or {@code null} where none is named
 * @param englishOnly whether the model knows English only
 */
public record LocalSpeechModel(@Nullable String name, @Nullable String modelPath, boolean englishOnly) {

    private static final String KEY_NAME = "name";
    private static final String KEY_MODEL_PATH = "model_path";
    private static final String KEY_ENGLISH_ONLY = "english_only";

    /**
     * Converts to a JSON tree map.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        if (name != null) {
            map.put(KEY_NAME, name);
        }
        if (modelPath != null) {
            map.put(KEY_MODEL_PATH, modelPath);
        }
        map.put(KEY_ENGLISH_ONLY, englishOnly);
        return map;
    }

    /**
     * Parses from a JSON tree map; a member this client does not know is read over.
     *
     * @param map map representation
     * @return parsed model
     */
    public static LocalSpeechModel fromMap(Map<String, Object> map) {
        return new LocalSpeechModel(JsonTree.string(map, KEY_NAME), JsonTree.string(map, KEY_MODEL_PATH),
                Boolean.TRUE.equals(JsonTree.bool(map, KEY_ENGLISH_ONLY)));
    }
}
