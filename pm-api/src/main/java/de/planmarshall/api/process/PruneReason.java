/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.process;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

/**
 * Closed list of reasons why a phase or node was omitted/pruned from the composed plan (UC-PLN-1), in
 * the order of the catalogue of the plan's route. A node keeps the reason as the runtime wrote it, so
 * a reason this list does not know is still read; it only has no words here.
 */
public enum PruneReason {
    /** The part belongs to a planning lane this plan did not take. */
    OTHER_LANE("other_lane"),
    /** The part belongs to landing finished work. */
    LAND_LANE("land_lane"),
    /** The part belongs to taking over an existing pull request. */
    ADOPT("adopt"),
    /** The part belongs to a way of working this plan did not choose. */
    PLAN_DEFAULT("plan_default"),
    /** The part runs only in plans with more checks and documents. */
    POSTURE("posture"),
    /** No code analysis is connected. */
    PROVIDER_UNCONFIGURED("provider_unconfigured"),
    /** The project has no remote repository. */
    LOCAL_ONLY("local_only"),
    /** The operator merges the plan. */
    MERGE_BY_OPERATOR("merge_by_operator"),
    /** The plan was given back. */
    RETURNED("returned"),
    /** The plan was handed back to the operator. */
    HANDED_BACK("handed_back"),
    /** Nothing was found to change. */
    EMPTY_HARVEST("empty_harvest"),
    /** The plan changed no code. */
    NO_CODE_DELTA("no_code_delta"),
    /** The plan changed no production code. */
    NO_PRODUCTION_DELTA("no_production_delta");

    private final String value;

    PruneReason(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    /**
     * @return the key of the reason's words in the catalogue
     */
    public String messageKey() {
        return "plan.prune." + value;
    }

    /**
     * @param value a reason as the runtime wrote it
     * @return the reason, or {@code null} for one this list does not know: it is never read as
     *         another reason
     */
    public static @Nullable PruneReason fromValue(String value) {
        Objects.requireNonNull(value, "value");
        for (var reason : values()) {
            if (reason.value.equalsIgnoreCase(value)) {
                return reason;
            }
        }
        return null;
    }
}
