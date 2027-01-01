/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.overview;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;

/**
 * The four groups of the overview's needs band, in the order the design lists them
 * ({@code doc/design/terminal-client/15-overview.adoc#full-screen-layout}). Every value of
 * {@link NeedsOperatorKind} belongs to exactly one group.
 */
public enum OverviewGroup {

    /** Decisions and waivers. */
    DECIDE("operator.overview.group.decide"),
    /** New findings and failed landings. */
    REVIEW("operator.overview.group.review"),
    /** Holds, conditions, stalled plans and other blockers. */
    UNBLOCK("operator.overview.group.unblock"),
    /** The machine's own setup, credentials and cleanup. */
    MACHINE("operator.overview.group.machine");

    private static final List<OverviewGroup> ORDER = List.of(DECIDE, REVIEW, UNBLOCK, MACHINE);

    private final String labelKey;

    OverviewGroup(String labelKey) {
        this.labelKey = labelKey;
    }

    /**
     * @return the catalogue key of the group's label
     */
    public String labelKey() {
        return labelKey;
    }

    /**
     * @return the stable id fragment of the group's row
     */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * @return the groups in display order
     */
    public static List<OverviewGroup> ordered() {
        return ORDER;
    }

    /**
     * @param items the items the runtime serves
     * @return the items in the order of their groups, in the served order within a group, so that a number names
     *         the same need in every list of the same items
     */
    public static List<NeedsOperatorItem> inOrder(List<NeedsOperatorItem> items) {
        return items.stream().sorted(Comparator.comparingInt(item -> ORDER.indexOf(of(item.kind())))).toList();
    }

    /**
     * @param kind the needs-operator kind
     * @return the group holding that kind
     */
    public static OverviewGroup of(NeedsOperatorKind kind) {
        return switch (kind) {
            case DECISION, WAIVER -> DECIDE;
            case FINDINGS, LANDING_FAILED -> REVIEW;
            case HELD, CONDITION, STALLED, OVERDUE, INTEGRITY_HOLD, WAITS_FOR_YOU, OTHER -> UNBLOCK;
            case SETUP, CREDENTIAL, CLEANUP_DUE, DISK_SHORT, KIT_REFUSED -> MACHINE;
        };
    }
}
