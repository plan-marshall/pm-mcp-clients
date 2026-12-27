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
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.decision.DecisionRoutes;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.FakeRuntimeServer;

/**
 * Serves the list of the open decisions in front of a test's own answers. A decision is read and answered
 * below its scope only, and a short id finds its scope in that list, so a test that types a short id serves
 * both.
 */
public final class OpenDecisions {

    private static final String LIST = "/api/v1/decisions";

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
        var address = Objects.requireNonNull(DecisionRoutes.addressIn(path), path);
        var decision = new LinkedHashMap<String, Object>();
        decision.put("id", address.questionId());
        decision.put("scope", address.scope().value());
        decision.put("address", address.scopeId() + "/" + address.questionId());
        decision.put("title", address.questionId());
        return decision;
    }
}
