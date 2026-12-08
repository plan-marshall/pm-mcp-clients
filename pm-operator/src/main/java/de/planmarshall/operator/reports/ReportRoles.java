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

import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.report.ReportItem;
import de.planmarshall.operator.OperatorStyle;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * The colour role of a report's subject cell, shared by the printed report list and the reports
 * view so the two draw the same subject the same way: a report that completed something is done, a
 * report that flags something is attention, and an ended plan or epic takes its outcome's role.
 */
public final class ReportRoles {

    /** The words an ended outcome carries when it went wrong, in both languages. */
    private static final List<String> DANGER_WORDS = List.of("failed", "aborted", "cancelled", "abandoned",
                        "returned", "abgebrochen", "storniert", "aufgegeben", "zurückgegeben");

    /** The words an ended outcome carries when it went through, in both languages. */
    private static final List<String> DONE_WORDS = List.of("merged", "completed", "done", "shipped", "released",
                        "no change", "zusammengeführt", "abgeschlossen", "fertig", "abgegeben", "übergeben",
                        "ohne änderung", "gleich");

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

    /**
     * The outcome arrives as the text the subject carries, not as the wire key the ended work's row
     * gets: the server renders it, so it may read {@code merged (#214)}. The wire key is taken when
     * the text is one, and the outcome's words otherwise, in either language.
     *
     * @param item the ended report
     * @return the outcome's role, or {@code null} when its words name none
     */
    private static Style.@Nullable Role endedRole(ReportItem item) {
        var params = item.subjectParams();
        var spoken = spokenOutcome(params.get("outcome"), params.get("end"));
        var direct = OperatorStyle.stateRole(token(spoken));
        if (direct != null) {
            return direct;
        }
        var words = (spoken + " " + item.subject()).toLowerCase(Locale.ROOT);
        if (DANGER_WORDS.stream().anyMatch(words::contains)) {
            return Style.Role.DANGER;
        }
        if (DONE_WORDS.stream().anyMatch(words::contains)) {
            return Style.Role.DONE;
        }
        return null;
    }

    private static String spokenOutcome(@Nullable Object outcome, @Nullable Object end) {
        var value = outcome != null ? outcome : end;
        return value == null ? "" : String.valueOf(value);
    }

    /**
     * @param text the rendered outcome, for example {@code merged (#214)}
     * @return its leading word, {@code merged}
     */
    private static String token(String text) {
        var trimmed = text.strip();
        var cut = trimmed.indexOf(" (");
        if (cut < 0) {
            cut = trimmed.indexOf(Glyphs.SEP);
        }
        return (cut >= 0 ? trimmed.substring(0, cut) : trimmed).strip();
    }
}
