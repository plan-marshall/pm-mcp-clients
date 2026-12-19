/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.exec;

/**
 * The confinement applied to a job, in the terms of the job record ({@code confinement},
 * {@code landlock_abi}).
 *
 * @param state       {@code confined}, {@code partial(abi=2)} or {@code unavailable}
 * @param landlockAbi the ABI of the applied ruleset, {@code 0} when none was applied
 * @param noNewPrivs  whether {@code PR_SET_NO_NEW_PRIVS} is in effect
 */
record Confinement(String state, int landlockAbi, boolean noNewPrivs) {

    /** A ruleset of ABI 3 or higher was applied; truncation is governed. */
    static final String CONFINED = "confined";
    /** A ruleset of ABI 2 was applied; truncation is not governed yet. */
    static final String PARTIAL_ABI2 = "partial(abi=2)";
    /** No Landlock (ABI 0 or 1), or a platform without it (macOS). */
    static final String UNAVAILABLE = "unavailable";

    /**
     * Classifies a kernel's Landlock ABI by the specification's floor: ABI 0 and ABI 1 are
     * without Landlock, ABI 2 is {@code partial(abi=2)} and confinement starts at ABI 3.
     *
     * @param abi        the ABI the kernel offers, {@code 0} if none
     * @param noNewPrivs whether {@code PR_SET_NO_NEW_PRIVS} is in effect
     * @return the confinement a launch applies with it
     */
    static Confinement forAbi(int abi, boolean noNewPrivs) {
        if (abi < Landlock.MIN_RULESET_ABI) {
            return new Confinement(UNAVAILABLE, 0, noNewPrivs);
        }
        if (abi >= Landlock.MIN_CONFINING_ABI) {
            return new Confinement(CONFINED, abi, noNewPrivs);
        }
        return new Confinement(PARTIAL_ABI2, 2, noNewPrivs);
    }

    /** @return whether the launcher applies a Landlock ruleset with this ABI */
    boolean appliesRuleset() {
        return !UNAVAILABLE.equals(state);
    }

    /** @return whether truncation is governed as well ({@code confined}, not partial) */
    boolean isConfined() {
        return CONFINED.equals(state);
    }

    /**
     * @return the JSON value of {@code landlock_abi}: the ABI of the applied ruleset, else
     *         {@code null}
     */
    String abiJson() {
        return appliesRuleset() ? Integer.toString(landlockAbi) : "null";
    }
}
