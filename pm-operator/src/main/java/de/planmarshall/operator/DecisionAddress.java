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

import de.planmarshall.api.decision.DecisionRoutes;
import de.planmarshall.api.decision.DecisionScope;
import de.planmarshall.api.event.EventScopeKind;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.runtime.RuntimeClient;

/**
 * The address of an open decision or waiver request
 * ({@code doc/design/terminal-client/04-console.adoc#answering}): its id is unique within its scope,
 * so across scopes it is {@code <scope_id>/<question_id>}.
 *
 * @param scope   the scope that asked, or {@code null} for one this version does not know
 * @param scopeId the id of the plan, the epic, the entry or the project that asked, {@code machine} for the
 *                machine, or empty where the runtime names none
 * @param id      the id within that scope
 * @param path    the path the decision is read and answered at, or {@code null} where the scope or its id is
 *                not known: nothing is sent then
 */
public record DecisionAddress(@Nullable DecisionScope scope, String scopeId, String id, @Nullable String path) {

    private static final String MACHINE = "machine";

    /** @return the full form, {@code <scope_id>/<question_id>} */
    public String address() {
        return scopeId.isEmpty() ? id : scopeId + "/" + id;
    }

    /** @return whether a plan asked, so that {@code --plan} names the decision too */
    boolean ofPlan() {
        return scope == DecisionScope.PLAN;
    }

    /**
     * Reads the open decisions of every scope.
     *
     * @param runtime the runtime
     * @return the addresses, in the order the runtime lists them, or {@code null} when the list cannot
     *         be read: nothing is known then about the scopes, which is not the same as no open decision
     */
    public static @Nullable List<DecisionAddress> openDecisions(RuntimeClient runtime) {
        try {
            var response = runtime.send(HttpRequest.get(DecisionRoutes.LIST));
            return response.status() == 200 ? of(JsonTree.parse(response.bodyText())) : null;
        } catch (IOException _) {
            return null;
        }
    }

    /**
     * @param listed the document of the open decisions
     * @return the address of every entry that names its id
     */
    static List<DecisionAddress> of(@Nullable Object listed) {
        var addresses = new ArrayList<DecisionAddress>();
        for (var entry : Objects.requireNonNullElse(JsonTree.asArray(listed), List.of())) {
            var decision = JsonTree.asObject(entry);
            var id = decision == null ? null : JsonTree.string(decision, "id");
            if (decision != null && id != null) {
                var scope = scopeOf(JsonTree.string(decision, "scope"));
                var scopeId = scopeIdOf(decision, scope);
                addresses.add(new DecisionAddress(scope, scopeId, id, pathOf(scope, scopeId, id)));
            }
        }
        return addresses;
    }

    /**
     * Reads the address a decision's event names ({@code 06-event-catalogue.adoc}, States, Process &amp;
     * Decisions): the event carries no content of the decision, only {@code <scope_id>/<question_id>}, and
     * the scope of its envelope says what kind of scope that is.
     *
     * @param event the event, its envelope's scope and its members side by side
     * @return the address, or {@code null} for an event that names no decision
     */
    static @Nullable DecisionAddress ofEvent(Map<String, Object> event) {
        var address = JsonTree.string(event, "address");
        var declared = JsonTree.object(event, "scope");
        if (address == null || declared == null) {
            return null;
        }
        var slash = address.lastIndexOf('/');
        if (slash <= 0 || slash == address.length() - 1) {
            return null;
        }
        var kind = JsonTree.string(declared, "kind");
        // The scope that holds a project's setup is its workspace; a decision calls it the setup.
        var scope = EventScopeKind.WORKSPACE.wire().equals(kind) ? DecisionScope.PROJECT_SETUP : scopeOf(kind);
        var scopeId = address.substring(0, slash);
        var id = address.substring(slash + 1);
        return new DecisionAddress(scope, scopeId, id, pathOf(scope, scopeId, id));
    }

    /** The scope's id as the decision's address names it, else the plan or the project the entry names. */
    private static String scopeIdOf(Map<String, Object> decision, @Nullable DecisionScope scope) {
        var address = Objects.requireNonNullElse(JsonTree.string(decision, "address"), "");
        var slash = address.lastIndexOf('/');
        if (slash > 0) {
            return address.substring(0, slash);
        }
        var named = switch (scope) {
            case PLAN -> JsonTree.string(decision, "plan");
            case PROJECT_SETUP -> JsonTree.string(decision, "project");
            case MACHINE -> MACHINE;
            case EPIC, ENTRY -> null;
            case null -> null;
        };
        return Objects.requireNonNullElse(named, "").strip();
    }

    private static @Nullable String pathOf(@Nullable DecisionScope scope, String scopeId, String id) {
        if (scope == null) {
            return null;
        }
        try {
            return DecisionRoutes.decision(scope, scopeId, id);
        } catch (IllegalArgumentException _) {
            // an id that is no path segment names no decision to send anything to
            return null;
        }
    }

    /**
     * @param wire the scope as the runtime wrote it, or {@code null}
     * @return the scope, by any of the names the contract accepts, or {@code null} for an unknown one
     */
    static @Nullable DecisionScope scopeOf(@Nullable String wire) {
        if (wire == null) {
            return null;
        }
        try {
            return DecisionScope.fromValue(wire);
        } catch (IllegalArgumentException _) {
            return null;
        }
    }
}
