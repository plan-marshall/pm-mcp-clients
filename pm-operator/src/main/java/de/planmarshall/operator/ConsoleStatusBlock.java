/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.operator.overview.OverviewGroup;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

/**
 * Builds the greeting's status block of the agreed console design
 * ({@code doc/claude_review/ux/terminal-assessment-2026-12.adoc}, _The Agreed Design_, _The
 * Console_): the runtime, web and report state on the first line, and what needs the operator,
 * what runs and what is paused with the group breakdown on the second line when it fits whole; a
 * runtime that is draining adds its progress line.
 */
public final class ConsoleStatusBlock {

    private static final String NEEDS_OPERATOR = "needs_operator";
    private static final String WEB = "web";
    private static final String VERSION = "version";
    private static final String GAP = "   ";
    private static final String DECIDE = "decide";
    private static final String REVIEW = "review";
    private static final String UNBLOCK = "unblock";
    private static final String MACHINE = "machine";
    private static final String COUNT = "count";

    private ConsoleStatusBlock() {
    }

    /**
     * @param status the runtime's status map, or {@code null}
     * @return the total count of items that need the operator, from the runtime's own summary
     */
    public static int needsCount(@Nullable Map<String, Object> status) {
        int total = 0;
        for (var count : breakdown(status).values()) {
            total += count;
        }
        return total;
    }

    /**
     * @param status the runtime's status map, or {@code null}
     * @return the counts per group, keyed by the group's lower-case name
     */
    private static Map<String, Integer> breakdown(@Nullable Map<String, Object> status) {
        var counts = new LinkedHashMap<String, Integer>();
        counts.put(DECIDE, 0);
        counts.put(REVIEW, 0);
        counts.put(UNBLOCK, 0);
        counts.put(MACHINE, 0);
        if (status == null || !(status.get(NEEDS_OPERATOR) instanceof Map<?, ?> needs)) {
            return counts;
        }
        for (var entry : needs.entrySet()) {
            var count = ConsoleNotice.wholeCount(entry.getValue());
            if (count <= 0) {
                continue;
            }
            var kind = NeedsOperatorKind.fromWireOrOther(String.valueOf(entry.getKey()));
            var group = OverviewGroup.of(kind);
            counts.merge(group.name().toLowerCase(Locale.ROOT), count, Integer::sum);
        }
        return counts;
    }

    /**
     * Formats the status block.
     *
     * @param locale        the interface locale
     * @param status        the runtime's status map, or {@code null}
     * @param running       the number of running plans
     * @param paused        the number of paused plans
     * @param unreadReports the number of unread reports
     * @param width         the terminal width in cells, or {@code 0} when unknown
     * @param style         the colour roles and weights the terminal allows
     * @return the block's lines, separated by {@code \n}
     */
    public static String format(String locale, @Nullable Map<String, Object> status, int running, int paused,
                        int unreadReports, int width, Style style) {
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(style, "style");
        var version = version(status, locale);
        var state = stateWord(locale, status);
        var web = webWord(locale, status);
        var first = MessageCatalogue.format(locale, "operator.console.status.health",
                            Map.of(VERSION, version, "state", state, WEB, web, "reports", Math.max(0, unreadReports)));
        var counts = breakdown(status);
        int needs = counts.values().stream().mapToInt(Integer::intValue).sum();
        var needsText = MessageCatalogue.format(locale, "operator.console.status.needs", Map.of(COUNT, needs));
        var runsText = MessageCatalogue.format(locale, "operator.console.status.runs", Map.of(COUNT, running));
        var pausedText = MessageCatalogue.format(locale, "operator.console.status.paused", Map.of(COUNT, paused));
        var second = new StringBuilder();
        second.append(style.paint(Style.Role.ATTENTION, "!"))
                            .append(' ')
                            .append(style.paint(Style.Role.PLACE, needsText))
                            .append(GAP)
                            .append(style.paint(Style.Role.RUNNING, Glyphs.RUNNING))
                            .append(' ')
                            .append(runsText)
                            .append(GAP)
                            .append(style.paint(Style.Role.ATTENTION, Glyphs.PAUSED))
                            .append(' ')
                            .append(pausedText);
        var plainSecond = "! " + needsText + GAP + Glyphs.RUNNING + " " + runsText + GAP + Glyphs.PAUSED + " "
                            + pausedText;
        if (needs > 0) {
            var breakdownText = MessageCatalogue.format(locale, "operator.console.status.breakdown", Map.of(
                                DECIDE, counts.get(DECIDE),
                                REVIEW, counts.get(REVIEW),
                                UNBLOCK, counts.get(UNBLOCK),
                                MACHINE, counts.get(MACHINE)));
            var extended = second + GAP + ": " + breakdownText;
            if (width <= 0 || TuiLayout.displayWidth(plainSecond + GAP + ": " + breakdownText) <= width) {
                second.setLength(0);
                second.append(extended);
            }
        }
        var progress = progressLine(locale, status);
        return progress == null ? first + "\n" + second : first + "\n" + second + "\n" + progress;
    }

    /**
     * @return the progress line of a runtime that is draining its remaining work, or {@code null}
     *         when the runtime is not stopping anything
     */
    private static @Nullable String progressLine(String locale, @Nullable Map<String, Object> status) {
        if (status == null) {
            return null;
        }
        var state = JsonTree.string(status, "lifecycle_state");
        if (state == null || !("draining".equalsIgnoreCase(state) || "stopping".equalsIgnoreCase(state))) {
            return null;
        }
        int count = ConsoleNotice.wholeCount(status.get("drain_remaining_count"));
        if (count <= 0) {
            return null;
        }
        var what = "";
        if (status.get("drain_remaining_items") instanceof List<?> items && !items.isEmpty()) {
            var names = new ArrayList<String>();
            for (var item : items) {
                names.add(TerminalSanitizer.sanitizeLine(String.valueOf(item)));
            }
            what = String.join(", ", names);
        }
        if (what.isBlank()) {
            what = MessageCatalogue.format(locale, "common.unknown", Map.of());
        }
        return MessageCatalogue.format(locale, "system.stopping.line", Map.of(COUNT, count, "what", what));
    }

    private static String version(@Nullable Map<String, Object> status, String locale) {
        if (status != null) {
            var value = JsonTree.string(status, VERSION);
            if (value != null && !value.isBlank()) {
                return TerminalSanitizer.sanitizeLine(value);
            }
        }
        return MessageCatalogue.format(locale, "common.unknown", Map.of());
    }

    private static String stateWord(String locale, @Nullable Map<String, Object> status) {
        var raw = status != null ? JsonTree.string(status, "lifecycle_state") : null;
        var state = raw != null && !raw.isBlank() ? raw.toLowerCase(Locale.ROOT) : "running";
        return MessageCatalogue.format(locale, "operator.console.state." + state, Map.of());
    }

    private static String webWord(String locale, @Nullable Map<String, Object> status) {
        Map<String, Object> web = null;
        if (status != null && status.get(WEB) instanceof Map<?, ?> webMap) {
            web = JsonTree.asObject(webMap);
        }
        boolean enabled = web != null && Boolean.TRUE.equals(web.get("enabled"));
        if (!enabled) {
            return MessageCatalogue.format(locale, "operator.console.status.web.off", Map.of());
        }
        int paired = ConsoleNotice.wholeCount(status.get("paired_devices_count"));
        return MessageCatalogue.format(locale,
                            paired > 0 ? "operator.console.status.web.paired" : "operator.console.status.web.unpaired",
                            Map.of());
    }
}
