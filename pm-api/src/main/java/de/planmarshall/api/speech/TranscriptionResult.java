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

import java.io.IOException;
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * The answer of a transcription (PM-WF-24). An empty text is an answer and no failure: nothing was
 * heard.
 *
 * @param text the text of the recording, empty where nothing was heard
 */
public record TranscriptionResult(String text) {

    private static final String KEY_TEXT = "text";

    public TranscriptionResult {
        Objects.requireNonNull(text, KEY_TEXT);
    }

    /**
     * @return whether nothing was heard
     */
    public boolean nothingHeard() {
        return text.isEmpty();
    }

    /**
     * Converts to a JSON tree map.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        return Map.of(KEY_TEXT, text);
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
     * Parses from a JSON string; a member this client does not know is read over.
     *
     * @param json JSON string
     * @return parsed answer
     * @throws IOException if the answer is no object or carries no text
     */
    public static TranscriptionResult fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        var text = obj != null ? JsonTree.string(obj, KEY_TEXT) : null;
        if (text == null) {
            throw new JsonFormatException("Expected a text in the answer of a transcription");
        }
        return new TranscriptionResult(text);
    }
}
