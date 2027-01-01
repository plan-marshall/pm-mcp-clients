/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.runtime;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


import lombok.experimental.UtilityClass;

/**
 * The states a project that is set up is changed in: {@code project.completed} offers the whole setup again,
 * one aspect alone, and the name; an aspect opens at its first state that asks the operator, and its answer
 * leads back ({@code 15-project-onboarding.adoc}, {@code 06-setup-epic-other.adoc}).
 */
@UtilityClass
class ProjectSetupStates {

    private static final String METHOD = "method";
    private static final String COMPLETED = "project.completed";
    private static final String OWN = "project.operator";
    private static final String TEAM = "setup.project-settings";
    private static final String BUILD_MAP = "setup.seed-build-map";
    private static final String PROVIDERS = "setup.select-providers";
    private static final String FINALIZE = "setup.configure-finalize";
    private static final String QUALIFY = "setup.qualify-consent";
    private static final String DISCOVER = "setup.discover-modules";
    private static final String ENRICH = "setup.enrich-consent";

    private static final Map<String, String> STATE_BY_LINK = Map.of(
            "reconcile", BUILD_MAP,
            "aspect:operator_values", OWN,
            "aspect:team_settings", TEAM,
            "aspect:build_map", BUILD_MAP,
            "aspect:providers", PROVIDERS,
            "aspect:finalize", FINALIZE,
            "aspect:qualification", QUALIFY,
            "aspect:architecture", DISCOVER);

    private static final Map<String, List<String>> LINKS_BY_STATE = Map.of(
            COMPLETED, List.of("reconcile", "aspect:operator_values", "aspect:team_settings", "aspect:build_map",
                    "aspect:providers", "aspect:finalize", "aspect:qualification", "aspect:architecture", "rename"),
            OWN, List.of("continue"),
            TEAM, List.of("configure_project"),
            BUILD_MAP, List.of("confirm_build_map"),
            PROVIDERS, List.of("configure_providers"),
            FINALIZE, List.of("configure_finalize"),
            QUALIFY, List.of("yes", "yes_remember", "no"),
            ENRICH, List.of("yes", "yes_remember", "no"));

    private static final Map<String, Integer> STEP_BY_STATE = Map.of(OWN, 4, TEAM, 5, BUILD_MAP, 5, DISCOVER, 6,
            PROVIDERS, 7, FINALIZE, 7, QUALIFY, 8, ENRICH, 9);

    /** A state whose work is done when it is read again: only the discovery works without asking. */
    static String afterRead(String state) {
        return DISCOVER.equals(state) ? ENRICH : state;
    }

    /** The state a link leads to; a link the state does not offer leaves it as it is. */
    static String after(String state, String link) {
        if (!LINKS_BY_STATE.getOrDefault(state, List.of()).contains(link)) {
            return state;
        }
        return COMPLETED.equals(state) ? STATE_BY_LINK.getOrDefault(link, state) : COMPLETED;
    }

    static int stepOf(String state) {
        return STEP_BY_STATE.getOrDefault(state, 10);
    }

    static Map<String, Object> links(String state, String href) {
        var links = new LinkedHashMap<String, Object>();
        for (var link : LINKS_BY_STATE.getOrDefault(state, List.of())) {
            links.put(link, "rename".equals(link)
                    ? Map.of("href", href, METHOD, "POST", "params", Map.of("name", "text"))
                    : Map.of("href", href, METHOD, "POST"));
        }
        return links;
    }

    static Map<String, Object> facts(String state) {
        return switch (state) {
            case OWN -> Map.of(METHOD, "method.test-first", "asking", "ask.key-points");
            case FINALIZE -> Map.of("landing", "landing.pull-request");
            case QUALIFY -> Map.of("kind", "model_cost", "runs", "one task per role on its assigned model",
                    "tokens", "about 40 k tokens");
            case ENRICH -> Map.of("kind", "model_cost", "runs", "one task of the role enrich per module",
                    "tokens", "about 120 k tokens");
            default -> Map.of();
        };
    }
}
