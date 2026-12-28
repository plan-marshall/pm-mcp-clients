/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.entry;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * The body of a request for a pairing code ({@code POST /api/v1/web/pairings}): the verb the code is
 * issued for, without which the runtime refuses the request, and the label the operator named
 * (03-web-server.adoc#web-pairing).
 *
 * @param verb  the verb the code is issued for
 * @param label the label the device is recorded with, or {@code null} when the operator named none
 */
public record PairingRequest(PairingVerb verb, @Nullable String label) {

    private static final String FIELD_VERB = "verb";
    private static final String FIELD_LABEL = "label";

    public PairingRequest {
        Objects.requireNonNull(verb, FIELD_VERB);
    }

    /**
     * Converts to a JSON tree map, omitting an absent label.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_VERB, verb.wireValue());
        if (label != null) {
            map.put(FIELD_LABEL, label);
        }
        return map;
    }

    /**
     * @return compact JSON
     */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * Parses a request from a JSON tree map.
     *
     * @param map the input map
     * @return the request
     * @throws JsonFormatException when the request names no verb of the closed list
     */
    public static PairingRequest fromMap(Map<String, Object> map) throws JsonFormatException {
        Objects.requireNonNull(map, "map");
        var verb = PairingVerb.fromWireOrNull(JsonTree.string(map, FIELD_VERB));
        if (verb == null) {
            throw new JsonFormatException("The request names no verb: pair or open");
        }
        return new PairingRequest(verb, JsonTree.string(map, FIELD_LABEL));
    }
}
