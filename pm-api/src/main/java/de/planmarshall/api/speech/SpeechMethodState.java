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
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;

/**
 * One method of the speech role as the machine's answer reports it (PM-WF-24): whether the machine
 * allows it, whether it is available, and if not, why.
 *
 * @param method     the method
 * @param allowed    whether the machine allows the method
 * @param available  whether a client may use the method now; never {@code true} for a method that
 *                   is not allowed
 * @param reason     why an allowed method is not available, or {@code null}
 * @param model      the local model of the method {@code local}, or {@code null}
 * @param providerId the provider of the method {@code provider}, or {@code null}
 */
public record SpeechMethodState(
        SpeechMethod method,
        boolean allowed,
        boolean available,
        @Nullable SpeechUnavailableReason reason,
        @Nullable LocalSpeechModel model,
        @Nullable String providerId
) {

    private static final String KEY_METHOD = "method";
    private static final String KEY_ALLOWED = "allowed";
    private static final String KEY_AVAILABLE = "available";
    private static final String KEY_REASON = "reason";
    private static final String KEY_MODEL = "model";
    private static final String KEY_PROVIDER_ID = "provider_id";

    public SpeechMethodState {
        Objects.requireNonNull(method, KEY_METHOD);
        if (available && !allowed) {
            throw new IllegalArgumentException("A method that is not allowed is never available: "
                    + method.wireValue());
        }
    }

    /**
     * @param method the method
     * @return the method as the machine does not allow it
     */
    public static SpeechMethodState off(SpeechMethod method) {
        return new SpeechMethodState(method, false, false, null, null, null);
    }

    /**
     * @param method the method
     * @return the method allowed and available, with no model and no provider named
     */
    public static SpeechMethodState available(SpeechMethod method) {
        return new SpeechMethodState(method, true, true, null, null, null);
    }

    /**
     * Converts to a JSON tree map.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(KEY_METHOD, method.wireValue());
        map.put(KEY_ALLOWED, allowed);
        map.put(KEY_AVAILABLE, available);
        if (reason != null) {
            map.put(KEY_REASON, reason.wireValue());
        }
        if (model != null) {
            map.put(KEY_MODEL, model.toMap());
        }
        if (providerId != null) {
            map.put(KEY_PROVIDER_ID, providerId);
        }
        return map;
    }

    /**
     * Parses from a JSON tree map; a member and a reason this client does not know are read over.
     *
     * @param map map representation
     * @return the parsed state, or {@code null} for a method this client does not know
     */
    public static @Nullable SpeechMethodState fromMap(Map<String, Object> map) {
        var method = SpeechMethod.fromWire(JsonTree.string(map, KEY_METHOD));
        if (method == null) {
            return null;
        }
        var allowed = Boolean.TRUE.equals(JsonTree.bool(map, KEY_ALLOWED));
        var model = JsonTree.object(map, KEY_MODEL);
        return new SpeechMethodState(method, allowed,
                allowed && Boolean.TRUE.equals(JsonTree.bool(map, KEY_AVAILABLE)),
                SpeechUnavailableReason.fromWire(JsonTree.string(map, KEY_REASON)),
                model != null ? LocalSpeechModel.fromMap(model) : null,
                JsonTree.string(map, KEY_PROVIDER_ID));
    }
}
