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
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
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

    /** The wire keys {@code overview.ended.outcome} renders, in the order the catalogue lists them. */
    private static final List<String> OUTCOMES = List.of("completed", "merged", "no_change", "handed_back",
                        "returned", "cancelled", "abandoned", "released", "aborted");

    /** The languages the report's subject can be rendered in. */
    private static final List<String> LANGUAGES = List.of("en", "de");

    private ReportRoles() {
    }

    /**
     * @param item the report
     * @return the role of its subject, or {@code null} for a report that carries none
     */
    public static Style.@Nullable Role subjectRole(ReportItem item) {
        return switch (item.kind()) {
            case PROJECT_ONBOARDED, PROJECT_RELEASED, PLAN_HOLD_RELEASED, EPIC_THROUGH, EPIC_RECUT_APPLIED,
                KIT_UPDATED -> Style.Role.DONE;
            case SYSTEM_UPGRADED -> "failed".equals(item.subjectParams().get("result"))
                                ? Style.Role.DANGER
                                : Style.Role.DONE;
            case TASK_OFF_TRACK, SOURCE_FLAGGED, EPIC_WAITS_OVERLAP, DECISION_CLOSED_ELSEWHERE,
                SYSTEM_CLEANUP_DUE -> Style.Role.ATTENTION;
            case PLAN_ENDED, EPIC_ENDED -> endedRole(item);
            case PLAN_STARTED, PLAN_REVISED, EPIC_LAUNCHABLE -> null;
        };
    }

    /**
     * The outcome arrives as the text the subject carries, not as the wire key the ended work's row
     * gets: the server renders it, so it may read {@code merged (#214)}. The supplied outcome alone
     * decides when there is one, so a neutral outcome stays neutral; a report without one is decided
     * from the word its subject carries after {@code ended:} or {@code beendet:}.
     *
     * @param item the ended report
     * @return the outcome's role, or {@code null} when its words name none
     */
    private static Style.@Nullable Role endedRole(ReportItem item) {
        var params = item.subjectParams();
        var spoken = spokenOutcome(params.get("outcome"), params.get("end"));
        return outcomeRole(spoken.isEmpty() ? endedTail(item.subject()) : spoken);
    }

    /**
     * @param text a rendered outcome, for example {@code merged (#214)} or {@code ohne Änderung}
     * @return the role the ended work's row gives that outcome, or {@code null} when it names none
     */
    private static Style.@Nullable Role outcomeRole(String text) {
        var token = token(text);
        var direct = OperatorStyle.stateRole(token);
        if (direct != null) {
            return direct;
        }
        for (var outcome : OUTCOMES) {
            for (var language : LANGUAGES) {
                var rendered = MessageCatalogue.format(language, "overview.ended.outcome", Map.of("outcome",
                                    outcome));
                if (rendered.strip().equalsIgnoreCase(token)) {
                    return OperatorStyle.stateRole(outcome);
                }
            }
        }
        return null;
    }

    private static String spokenOutcome(@Nullable Object outcome, @Nullable Object end) {
        var value = outcome != null ? outcome : end;
        return value == null ? "" : String.valueOf(value);
    }

    /**
     * @param subject the report's subject
     * @return the words after its {@code ended:} or {@code beendet:}, or the whole subject
     */
    private static String endedTail(String subject) {
        var lower = subject.toLowerCase(Locale.ROOT);
        for (var marker : List.of("ended:", "beendet:")) {
            var index = lower.indexOf(marker);
            if (index >= 0) {
                return subject.substring(index + marker.length()).strip();
            }
        }
        return subject.strip();
    }

    /**
     * @param text the rendered outcome, for example {@code merged (#214)}
     * @return its leading words up to the pull request number or the facts separator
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
