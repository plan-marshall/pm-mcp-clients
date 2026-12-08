/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.epicview;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.control.EpicTokens;
import de.planmarshall.api.control.EpicWaitReason;
import de.planmarshall.api.control.RegisterSummary;
import de.planmarshall.api.control.TokenFigure;
import de.planmarshall.api.control.WorkRow;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.report.TokenFormat;
import de.planmarshall.operator.OutputSafety;
import de.planmarshall.operator.tui.Glyphs;

/**
 * Pure formatting of an epic's view: the state and mode of the head, the status and the cause a
 * row waits for, the counts of a workstream, the tokens with their floor and coverage, and the
 * events' times.
 *
 * <p>Every runtime text passes through {@link OutputSafety} before it is composed. Nothing here
 * reads or writes anything.
 */
public final class EpicViewFormatting {

    private static final String DOT = Glyphs.SEP;
    private static final String PULL_REQUEST = "#";
    private static final String RUNNING = "running";
    private static final String STAGED = "staged";
    private static final String HELD = "held";
    private static final String WAITING = "waiting";
    private static final String SCOPE = "scope";

    /** The rendered running count when the runtime does not say it. */
    public static final String UNKNOWN_COUNT = "?";

    /** The wait text of a row that can start, named once because two branches read it. */
    private static final String WAITS_NONE = "overview.epic.waits.none";

    private EpicViewFormatting() {
    }

    /**
     * @param text the runtime text
     * @return the text without control sequences or line breaks
     */
    public static String clean(@Nullable String text) {
        if (text == null) {
            return "";
        }
        return OutputSafety.stripControlSequences(text).replace('\n', ' ').replace('\t', ' ');
    }

    /**
     * @param locale the interface locale
     * @param epic   the epic
     * @return the state of the head, from the closed list
     */
    public static String stateText(String locale, EpicResource epic) {
        return MessageCatalogue.format(locale, "overview.epic.state",
                            Map.of("state", clean(epic.state()).toLowerCase(Locale.ROOT)));
    }

    /**
     * @param locale the interface locale
     * @param epic   the epic
     * @return {@code automatic} or {@code manual}
     */
    public static String modeText(String locale, EpicResource epic) {
        return MessageCatalogue.format(locale, "overview.epic.mode",
                            Map.of("mode", epic.autoStart() ? "automatic" : "manual"));
    }

    /**
     * @param locale  the interface locale
     * @param running how many plans run, or {@code null} when the runtime does not say
     * @param scope   how many may run at once
     * @return the {@code 3 of 3 at once} phrase, or {@code ? of 3 at once} when the count is unknown
     */
    public static String atOnce(String locale, @Nullable Integer running, int scope) {
        return MessageCatalogue.format(locale, "overview.epic.at_once",
                            Map.of(RUNNING, running != null ? running : UNKNOWN_COUNT, SCOPE, scope));
    }

    /**
     * @param locale the interface locale
     * @param row    the row
     * @return the row's status from the closed list
     */
    public static String statusText(String locale, WorkRow row) {
        return MessageCatalogue.format(locale, "overview.epic.status",
                            Map.of("status", statusKey(row.status())));
    }

    /**
     * @param locale the interface locale
     * @param row    the row
     * @return the row's status as the grid's twelve-cell state column draws it: the short word
     *         where the catalogue carries one, else the status text unchanged
     */
    public static String statusShort(String locale, WorkRow row) {
        var shortKey = "overview.epic.status.short." + statusKey(row.status());
        return MessageCatalogue.hasKey(locale, shortKey)
                            ? MessageCatalogue.format(locale, shortKey, Map.of())
                            : statusText(locale, row);
    }

    /**
     * @param locale   the interface locale
     * @param row      the row
     * @param running  how many plans run, or {@code null} when the runtime does not say
     * @param scope    how many may run at once
     * @return what the row waits for, or {@code can start}
     */
    public static String waitText(String locale, WorkRow row, @Nullable Integer running, int scope) {
        var reason = row.waits();
        if (reason == null) {
            var raw = clean(row.waitReason());
            if (raw.isBlank()) {
                return MessageCatalogue.format(locale, WAITS_NONE, Map.of());
            }
            // A word outside the closed set is echoed, never read as a row that can start.
            return MessageCatalogue.format(locale, "overview.epic.waits.other", Map.of("reason", raw));
        }
        if (reason == EpicWaitReason.NONE) {
            return MessageCatalogue.format(locale, WAITS_NONE, Map.of());
        }
        var params = new LinkedHashMap<String, Object>();
        params.put("plan", clean(row.waitPlanId() != null ? row.waitPlanId() : row.planId()));
        params.put("lock", clean(row.waitPlanId() != null ? row.waitPlanId() : ""));
        params.put(RUNNING, running != null ? running : UNKNOWN_COUNT);
        params.put(SCOPE, scope);
        var key = switch (reason) {
            case NONE -> WAITS_NONE;
            case DEPENDENCY -> "overview.epic.waits.dependency";
            case LOCK -> "overview.epic.waits.lock";
            case SCOPE -> "overview.epic.waits.scope";
            case OVERLAP -> "overview.epic.waits.overlap";
            case UNREADABLE -> "overview.epic.waits.unreadable";
            case HELD -> "overview.epic.waits.held";
        };
        return MessageCatalogue.format(locale, key, params);
    }

    /**
     * @param locale the interface locale
     * @param row    the row
     * @return why that row cannot start, in one line, or an empty string for a row that can start
     */
    public static String waitReasonLine(String locale, WorkRow row) {
        var reason = row.waits();
        if (reason == null) {
            // No closed reason to name: a row that can start, or a word this contract does not
            // know, which waitText echoes rather than reads as "can start".
            return "";
        }
        var other = clean(row.waitPlanId() != null ? row.waitPlanId() : "");
        var params = new LinkedHashMap<String, Object>();
        params.put("plan", clean(row.planId()));
        params.put("other", other);
        var message = switch (reason) {
            case NONE -> null;
            case DEPENDENCY -> "operator.actions.epic.reason.dependency";
            case LOCK -> "operator.actions.epic.reason.lock";
            case SCOPE -> "operator.actions.epic.reason.scope";
            case OVERLAP -> "operator.actions.epic.reason.overlap";
            case UNREADABLE -> "operator.actions.epic.reason.unreadable";
            case HELD -> "operator.actions.epic.reason.held";
        };
        return message == null ? "" : MessageCatalogue.format(locale, message, params);
    }

    /**
     * @param locale the interface locale
     * @param rows   the workstream's rows
     * @return the counts of the rows, in the order of the closed status list
     */
    public static String countsText(String locale, List<WorkRow> rows) {
        var counts = new LinkedHashMap<String, Integer>();
        for (var row : rows) {
            counts.merge(statusKey(row.status()), 1, Integer::sum);
        }
        var parts = new ArrayList<String>();
        for (var entry : counts.entrySet()) {
            var key = countsKey(entry.getKey());
            if (key != null) {
                parts.add(MessageCatalogue.format(locale, key, Map.of("count", entry.getValue())));
            }
        }
        return String.join(DOT, parts);
    }

    /**
     * @param locale the interface locale
     * @param row    the row
     * @return the status glyph the row carries
     */
    public static String statusGlyph(WorkRow row) {
        return switch (statusKey(row.status())) {
            case "shipped" -> Glyphs.CHECK;
            case RUNNING, "pausing" -> Glyphs.RUNNING;
            case "paused" -> Glyphs.PAUSED_BARS;
            case STAGED -> Glyphs.PLANNED;
            case "cancelled", "abandoned", "returned" -> Glyphs.CROSS;
            case HELD, WAITING -> "!";
            default -> Glyphs.BULLET;
        };
    }

    /**
     * @param row the row
     * @return the pull request by its number, or {@code null} when the row names none
     */
    public static @Nullable String pullRequest(WorkRow row) {
        return row.pullRequestNumber() != null ? PULL_REQUEST + row.pullRequestNumber() : null;
    }

    /**
     * @param locale the interface locale
     * @param tokens the epic's tokens
     * @param plans  the number of plans of the epic
     * @return the tokens line with the split, the floor, and the coverage
     */
    public static String tokensText(String locale, EpicTokens tokens, int plans) {
        var scope = MessageCatalogue.format(locale, "overview.epic.tokens_scope", Map.of("plans", plans));
        var total = tokens.total();
        String figure;
        if (!total.measured()) {
            figure = MessageCatalogue.format(locale, "operator.epic.not_measured", Map.of());
        } else {
            figure = TokenFormat.formatSplit(total.total(), total.input(), total.output(), total.floor(), locale);
        }
        return MessageCatalogue.format(locale, "operator.epic.tokens_line",
                            Map.of("split", figure, SCOPE, scope));
    }

    /**
     * @param locale the interface locale
     * @param figure the figure
     * @return the figure with its split
     */
    public static String tokenFigure(String locale, TokenFigure figure) {
        if (!figure.measured()) {
            return MessageCatalogue.format(locale, "operator.epic.not_measured", Map.of());
        }
        return TokenFormat.formatSplit(figure.total(), figure.input(), figure.output(), figure.floor(), locale);
    }

    /**
     * @param locale    the interface locale
     * @param findings  the findings register
     * @param register  {@code findings} or {@code watches}
     * @return the register's counts
     */
    public static String registerCounts(String locale, RegisterSummary findings, String register) {
        if ("watches".equals(register)) {
            return MessageCatalogue.format(locale, "overview.epic.watches_counts",
                                Map.of("open", findings.open(), "kept", findings.kept()));
        }
        return MessageCatalogue.format(locale, "overview.epic.findings_counts",
                            Map.of("new", findings.newCount(), "open", findings.open(), "kept", findings.kept()));
    }

    /**
     * @param status the runtime's status
     * @return the key of the closed list
     */
    public static String statusKey(@Nullable String status) {
        if (status == null || status.isBlank()) {
            return STAGED;
        }
        var key = clean(status).trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        return "waiting_for_you".equals(key) ? WAITING : key;
    }

    /**
     * @param status a status as {@link #statusKey(String)} normalises it
     * @return the key of the status' count line, or {@code null} when the catalogue holds none
     */
    private static @Nullable String countsKey(String status) {
        var key = "overview.epic.counts." + status;
        return MessageCatalogue.hasKey(key) ? key : null;
    }
}
