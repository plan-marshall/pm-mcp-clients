/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.start;

import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The closed list of the reasons the start's commit re-check refuses a creation (MCP Tools
 * Specification, Start Commit Re-Check): what the start checked while it gathered can change before
 * the commit. A refused creation creates nothing and returns the entry to its ready state with the
 * reason ({@link CommitRefusal}).
 * <p>
 * The wire value is the one of the message key {@code start.commit_refused.<wire>}. A reason
 * read from the wire that is not of the list is {@link #OTHER}: the creation was refused all the same.
 */
public enum CommitRefusalReason {

    /** The id names a plan or an epic that exists already. */
    PLAN_ID_TAKEN("plan_id_taken"),

    /** The project takes no plan: it was released, or it is not enrolled as a pilot. */
    LIFECYCLE_CLOSED("lifecycle_closed"),

    /** A file of the project's team configuration is changed and not committed. */
    CONFIG_DIRTY("config_dirty"),

    /** A file of the project's team configuration fails its validation. */
    CONFIG_INVALID("config_invalid"),

    /** A file of the project's team configuration has an older format than supported. */
    FORMAT_OUTDATED("format_outdated"),

    /** A file of the project's team configuration has a newer format than supported. */
    FORMAT_NEWER("format_newer"),

    /** The workflow names a role the role set does not define, or an invalid one. */
    ROLE_UNDEFINED("role_undefined"),

    /** The workflow uses a role whose class does not fit its use. */
    CLASS_MISMATCH("class_mismatch"),

    /** The workflow names a skill the project's catalogue does not resolve. */
    SKILL_UNRESOLVED("skill_unresolved"),

    /** A quorum declaration of the workflow does not fit the role set. */
    QUORUM_INVALID("quorum_invalid"),

    /** A quorum declaration of the workflow is not diverse enough. */
    QUORUM_NOT_DIVERSE("quorum_not_diverse"),

    /** An integration needs the operator's choice of its variant. */
    INTEGRATION_VARIANT_UNSET("integration_variant_unset"),

    /** The source lesson was claimed, retired, or is gone. */
    LESSON_UNAVAILABLE("lesson_unavailable"),

    /** The checkout holds no local change any more. */
    NO_LOCAL_CHANGES("no_local_changes"),

    /** The pull request is not open any more. */
    PR_NOT_OPEN("pr_not_open"),

    /** The pull request's branch cannot be pushed to any more. */
    HEAD_NOT_WRITABLE("head_not_writable"),

    /** The id is the one of a plan an epic starts itself. */
    EPIC_POINTER_MISMATCH("epic_pointer_mismatch"),

    /** A reason this client does not know: nothing was created, and the cause is told without it. */
    OTHER("other");

    private final String wireValue;

    CommitRefusalReason(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * @return the wire value used in representations and message keys
     */
    public String wireValue() {
        return wireValue;
    }

    /**
     * @return {@code true} if the id itself is what was refused, so the same id is refused again
     */
    public boolean refusesId() {
        return this == PLAN_ID_TAKEN || this == EPIC_POINTER_MISMATCH;
    }

    /**
     * Resolves a reason from its wire value, ignoring case.
     *
     * @param value the wire value
     * @return the matching reason, or {@code null} if none matches
     */
    public static @Nullable CommitRefusalReason fromWireOrNull(@Nullable String value) {
        if (value == null) {
            return null;
        }
        var clean = value.trim();
        return Arrays.stream(values())
                .filter(reason -> reason.wireValue.equalsIgnoreCase(clean))
                .findFirst()
                .orElse(null);
    }

    /**
     * Resolves a reason from its wire value, ignoring case.
     *
     * @param value the wire value
     * @return the matching reason
     * @throws IllegalArgumentException if no reason carries that value (fail-closed)
     */
    public static CommitRefusalReason fromWire(String value) {
        var reason = fromWireOrNull(value);
        if (reason == null) {
            throw new IllegalArgumentException("Unknown commit refusal reason: " + value);
        }
        return reason;
    }

    /**
     * @return the wire values of every reason, in catalogue order
     */
    public static List<String> wireValues() {
        return Arrays.stream(values()).map(CommitRefusalReason::wireValue).toList();
    }
}
