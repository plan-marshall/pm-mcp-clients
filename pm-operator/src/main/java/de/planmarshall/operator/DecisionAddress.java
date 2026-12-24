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

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.runtime.RuntimeClient;

/**
 * The address of an open decision or waiver request
 * ({@code doc/design/terminal-client/04-console.adoc#answering}): its id is unique within its scope,
 * so across scopes it is {@code <scope_id>/<question_id>}.
 *
 * @param scopeId   the id of the scope that asked: a plan, an epic, an entry or a project
 * @param id        the id within that scope
 * @param scopePath the route the decision is read and answered below
 */
record DecisionAddress(String scopeId, String id, String scopePath) {

    private static final String API = "/api/v1/";

    /** The wire value of a project setup's scope ({@code DecisionScope#PROJECT_SETUP}). */
    private static final String SETUP = "setup";

    /** @return the full form, {@code <scope_id>/<question_id>} */
    String address() {
        return scopeId + "/" + id;
    }

    /**
     * Reads the open decisions of every scope. An answer names its decision on its own, so a list that
     * cannot be read is no failure of the verb: it answers no address.
     *
     * @param runtime the runtime
     * @return the addresses, in the order the runtime lists them
     */
    static List<DecisionAddress> openDecisions(RuntimeClient runtime) {
        try {
            var response = runtime.send(HttpRequest.get(API + "decisions"));
            return response.status() == 200 ? of(JsonTree.parse(response.bodyText())) : List.of();
        } catch (IOException _) {
            return List.of();
        }
    }

    /**
     * @param listed the document of the open decisions
     * @return the address of every entry that names its id and its scope
     */
    static List<DecisionAddress> of(@Nullable Object listed) {
        var addresses = new ArrayList<DecisionAddress>();
        for (var entry : Objects.requireNonNullElse(JsonTree.asArray(listed), List.of())) {
            var decision = JsonTree.asObject(entry);
            if (decision == null) {
                continue;
            }
            var id = JsonTree.string(decision, "id");
            var scopeId = scopeIdOf(decision);
            if (id != null && !scopeId.isEmpty()) {
                addresses.add(new DecisionAddress(scopeId, id, scopePathOf(decision, scopeId)));
            }
        }
        return addresses;
    }

    private static String scopeIdOf(Map<String, Object> decision) {
        var plan = JsonTree.string(decision, "plan");
        if (plan != null && !plan.isBlank()) {
            return plan;
        }
        var project = JsonTree.string(decision, "project");
        if (isSetup(decision) && project != null && !project.isBlank()) {
            return project;
        }
        // The subject ends with the id: "epic storage-v2", "setup of pm-mcp-clients", "start in …".
        var subject = Objects.requireNonNullElse(JsonTree.string(decision, "subject"), "").strip();
        return subject.substring(subject.lastIndexOf(' ') + 1);
    }

    private static boolean isSetup(Map<String, Object> decision) {
        return SETUP.equals(JsonTree.string(decision, "scope"));
    }

    private static String scopePathOf(Map<String, Object> decision, String scopeId) {
        var segment = OperatorUrlUtil.encodePathSegment(scopeId);
        return switch (Objects.requireNonNullElse(JsonTree.string(decision, "scope"), "")) {
            case "epic" -> API + "epics/" + segment;
            case SETUP -> API + "projects/" + segment + "/workspace";
            default -> API + "plans/" + segment;
        };
    }
}
