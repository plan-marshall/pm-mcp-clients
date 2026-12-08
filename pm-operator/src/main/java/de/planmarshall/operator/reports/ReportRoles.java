/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.reports;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.report.ReportItem;
import de.planmarshall.operator.OperatorStyle;
import de.planmarshall.operator.tui.Style;

/**
 * The colour role of a report's subject cell, shared by the printed report list and the reports
 * view so the two draw the same subject the same way: a report that completed something is done, a
 * report that flags something is attention, and an ended plan or epic takes its outcome's role.
 */
public final class ReportRoles {

    private ReportRoles() {
    }

    /**
     * @param item the report
     * @return the role of its subject, or {@code null} for a report that carries none
     */
    public static Style.@Nullable Role subjectRole(ReportItem item) {
        return switch (item.kind()) {
            case PROJECT_ONBOARDED, PROJECT_RELEASED, PLAN_HOLD_RELEASED, EPIC_THROUGH, EPIC_RECUT_APPLIED ->
                Style.Role.DONE;
            case TASK_OFF_TRACK, SOURCE_FLAGGED, EPIC_WAITS_OVERLAP, DECISION_CLOSED_ELSEWHERE,
                SYSTEM_CLEANUP_DUE -> Style.Role.ATTENTION;
            case PLAN_ENDED, EPIC_ENDED -> endedRole(item);
            case PLAN_STARTED, PLAN_REVISED, EPIC_LAUNCHABLE -> null;
        };
    }

    private static Style.@Nullable Role endedRole(ReportItem item) {
        var outcome = item.subjectParams().get("outcome");
        if (outcome != null) {
            return OperatorStyle.stateRole(String.valueOf(outcome));
        }
        var lower = item.subject().toLowerCase(Locale.ROOT);
        int marker = lower.indexOf("ended:");
        if (marker < 0) {
            marker = lower.indexOf("beendet:");
        }
        var tail = marker >= 0 ? lower.substring(marker) : "";
        if (tail.contains("failed") || tail.contains("aborted") || tail.contains("cancelled")
                            || tail.contains("abandoned")) {
            return Style.Role.DANGER;
        }
        if (tail.contains("merged") || tail.contains("completed") || tail.contains("done")) {
            return Style.Role.DONE;
        }
        return null;
    }
}
