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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * The speech role {@code transcribe} as the machine's answer reports it, the member
 * {@value #MEMBER} of {@code GET /api/v1/machine} (PM-WF-24): each method with whether the machine
 * allows it and whether it is available. A client offers the microphone only where a method is
 * available.
 *
 * @param methods the methods the answer names, in its order
 */
public record SpeechRole(List<SpeechMethodState> methods) {

    /** The member of the machine's answer that holds the role. */
    public static final String MEMBER = "speech";

    /** The key of the effective configuration that names the allowed methods, as a project narrows them. */
    public static final String CONFIG_KEY_METHODS = "transcribe.methods";

    private static final String KEY_METHODS = "methods";

    public SpeechRole {
        methods = List.copyOf(Objects.requireNonNull(methods, KEY_METHODS));
    }

    /**
     * @return the role with no method allowed, its state by default
     */
    public static SpeechRole off() {
        return new SpeechRole(List.of());
    }

    /**
     * @param method a method
     * @return the method's state; a method the answer leaves out is not allowed
     */
    public SpeechMethodState method(SpeechMethod method) {
        for (var state : methods) {
            if (state.method() == method) {
                return state;
            }
        }
        return SpeechMethodState.off(method);
    }

    /**
     * @return the methods the machine allows, in the answer's order
     */
    public List<SpeechMethod> allowed() {
        return methods.stream().filter(SpeechMethodState::allowed).map(SpeechMethodState::method).toList();
    }

    /**
     * @return the methods a client may use now, in the answer's order
     */
    public List<SpeechMethod> available() {
        return methods.stream().filter(SpeechMethodState::available).map(SpeechMethodState::method).toList();
    }

    /**
     * Converts to a JSON tree map.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(KEY_METHODS, methods.stream().map(SpeechMethodState::toMap).toList());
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
     * Parses from a JSON tree map; a member and a method this client does not know are read over.
     *
     * @param map map representation
     * @return parsed role
     */
    public static SpeechRole fromMap(Map<String, Object> map) {
        Objects.requireNonNull(map, "map");
        var methods = new ArrayList<SpeechMethodState>();
        var reported = JsonTree.asArray(map.get(KEY_METHODS));
        if (reported != null) {
            for (var item : reported) {
                var entry = JsonTree.asObject(item);
                var state = entry != null ? SpeechMethodState.fromMap(entry) : null;
                if (state != null) {
                    methods.add(state);
                }
            }
        }
        return new SpeechRole(methods);
    }

    /**
     * Parses from a JSON string.
     *
     * @param json JSON string
     * @return parsed role
     * @throws IOException on format failure
     */
    public static SpeechRole fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        if (obj == null) {
            throw new JsonFormatException("Expected JSON object for SpeechRole");
        }
        return fromMap(obj);
    }
}
