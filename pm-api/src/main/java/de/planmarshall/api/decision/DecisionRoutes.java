/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.decision;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import de.planmarshall.api.chat.ChatRoutes;

/**
 * The HTTP paths of the decisions ({@code 01-processes-and-transport.adoc}, the route table): the list of
 * the open ones across every scope, and one decision below its scope. A decision's id is unique within its
 * scope only, so no path names one without it.
 * <p>
 * Every id is encoded as one path segment; a blank id and a dot segment are refused.
 */
public final class DecisionRoutes {

    /** The list of the open decisions, the one path that names no scope. */
    public static final String LIST = ChatRoutes.API_PREFIX + "/decisions";

    private static final String DECISIONS = "/decisions/";
    private static final String NAME_SCOPE_ID = "scopeId";
    private static final String NAME_QUESTION_ID = "questionId";
    private static final String ONE_SEGMENT = "([^/]+)";
    /** The path of each scope's decisions, derived from {@link #decision}, so that both change together. */
    private static final Map<DecisionScope, Pattern> PATHS = Arrays.stream(DecisionScope.values())
            .collect(Collectors.toUnmodifiableMap(Function.identity(), scope -> Pattern.compile(
                    decision(scope, NAME_SCOPE_ID, NAME_QUESTION_ID).replace(NAME_SCOPE_ID, ONE_SEGMENT)
                            .replace(NAME_QUESTION_ID, ONE_SEGMENT))));

    private DecisionRoutes() {
        // Builders only
    }

    /**
     * @param scope      the scope that asked
     * @param scopeId    the id of the plan, the epic, the entry or the project; not read for the machine,
     *                   of which there is one
     * @param questionId the decision's id within its scope
     * @return the path the decision is read at; its acts are the segments below it
     */
    public static String decision(DecisionScope scope, String scopeId, String questionId) {
        var below = switch (scope) {
            case PLAN -> "/plans/" + segment(scopeId, NAME_SCOPE_ID);
            case EPIC -> "/epics/" + segment(scopeId, NAME_SCOPE_ID);
            case ENTRY -> "/entries/" + segment(scopeId, NAME_SCOPE_ID);
            case PROJECT_SETUP -> "/projects/" + segment(scopeId, NAME_SCOPE_ID) + "/workspace";
            case MACHINE -> "/machine";
        };
        return ChatRoutes.API_PREFIX + below + DECISIONS + segment(questionId, NAME_QUESTION_ID);
    }

    /**
     * What a path of {@link #decision(DecisionScope, String, String)} names.
     *
     * @param scope      the scope that asked
     * @param scopeId    the id of the plan, the epic, the entry or the project, {@code machine} for the machine
     * @param questionId the decision's id within its scope
     */
    public record Address(DecisionScope scope, String scopeId, String questionId) {
    }

    /**
     * Reads a path back.
     *
     * @param path a path of the local API
     * @return what it names, or {@code null} where it is no decision's path; one below it, as an act's, is none
     */
    public static @Nullable Address addressIn(String path) {
        for (var known : PATHS.entrySet()) {
            var found = known.getValue().matcher(path);
            if (found.matches()) {
                try {
                    var id = URLDecoder.decode(found.group(found.groupCount()), StandardCharsets.UTF_8);
                    return new Address(known.getKey(), found.groupCount() == 1 ? DecisionScope.MACHINE.value()
                            : URLDecoder.decode(found.group(1), StandardCharsets.UTF_8), id);
                } catch (IllegalArgumentException _) {
                    // a segment that is not encoded names nothing
                    return null;
                }
            }
        }
        return null;
    }

    private static String segment(String id, String name) {
        Objects.requireNonNull(id, name);
        if (id.isBlank() || ".".equals(id) || "..".equals(id)) {
            throw new IllegalArgumentException(name + " must be an id");
        }
        return URLEncoder.encode(id, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
