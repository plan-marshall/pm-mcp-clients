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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.resource.ApiErrorCode;

/**
 * The body of a refused or failed transcription (PM-WF-24): {@code transcription_not_allowed},
 * {@code invalid_arguments}, or {@code transcription_failed} with its reason.
 *
 * @param code   the error code
 * @param reason the reason of a failure as a message key, or {@code null}
 */
public record TranscriptionFailure(ApiErrorCode code, @Nullable String reason) {

    private static final String KEY_ERROR = "error";
    private static final String KEY_REASON = "reason";

    public TranscriptionFailure {
        Objects.requireNonNull(code, "code");
    }

    /**
     * Converts to a JSON tree map.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(KEY_ERROR, code.wire());
        if (reason != null) {
            map.put(KEY_REASON, reason);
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
     * Parses from a JSON string; a member this client does not know is read over.
     *
     * @param json JSON string
     * @return parsed failure
     * @throws IOException if the body is no object or names no code of the catalogue
     */
    public static TranscriptionFailure fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        var code = obj != null ? ApiErrorCode.fromWireOrNull(JsonTree.string(obj, KEY_ERROR)) : null;
        if (code == null) {
            throw new JsonFormatException("Expected an error code in the failure of a transcription");
        }
        return new TranscriptionFailure(code, JsonTree.string(obj, KEY_REASON));
    }
}
