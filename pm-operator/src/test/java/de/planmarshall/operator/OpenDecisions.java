/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.FakeRuntimeServer;

/**
 * Serves the list of the open decisions in front of a test's own answers. A decision is read and answered
 * below its scope only, and a short id finds its scope in that list, so a test that types a short id serves
 * both.
 */
public final class OpenDecisions {

    private static final String LIST = "/api/v1/decisions";

    /** The wire name of the scope of each collection of the local API. */
    private static final Map<String, String> SCOPES = Map.of("plans", "plan", "epics", "epic", "entries", "entry",
                        "projects", "setup", "machine", "machine");

    private OpenDecisions() {
        // Factory only
    }

    /**
     * @param rest  the test's own answers, asked for every request but the list
     * @param paths the path of each open decision, such as {@code /api/v1/epics/e-1/decisions/Q-1}
     * @return the handler that lists them, each with its scope and its address
     */
    public static FakeRuntimeServer.Handler listing(FakeRuntimeServer.Handler rest, String... paths) {
        var body = JsonTree.write(Arrays.stream(paths).map(OpenDecisions::listed).toList());
        return (request, response) -> {
            if (LIST.equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, body);
            } else {
                rest.handle(request, response);
            }
        };
    }

    private static Map<String, Object> listed(String path) {
        var segments = List.of(path.split("/"));
        var collection = segments.get(3);
        var id = segments.getLast();
        var scopeId = "machine".equals(collection) ? collection : segments.get(4);
        var decision = new LinkedHashMap<String, Object>();
        decision.put("id", id);
        decision.put("scope", SCOPES.get(collection));
        decision.put("address", scopeId + "/" + id);
        decision.put("title", id);
        return decision;
    }
}
