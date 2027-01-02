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
    private static final String COUNT = "count";
    private static final String PAIRED_DEVICES = "paired_devices_count";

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
        for (var group : OverviewGroup.values()) {
            counts.put(groupKey(group), 0);
        }
        if (status == null || !(status.get(NEEDS_OPERATOR) instanceof Map<?, ?> needs)) {
            return counts;
        }
        for (var entry : needs.entrySet()) {
            var count = ConsoleNotice.wholeCount(entry.getValue());
            if (count <= 0) {
                continue;
            }
            var kind = NeedsOperatorKind.fromWireOrOther(String.valueOf(entry.getKey()));
            counts.merge(groupKey(OverviewGroup.of(kind)), count, Integer::sum);
        }
        return counts;
    }

    private static String groupKey(OverviewGroup group) {
        return group.name().toLowerCase(Locale.ROOT);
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
        var first = healthLine(locale, status, unreadReports);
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
            var breakdownParams = new LinkedHashMap<String, Integer>();
            for (var group : OverviewGroup.values()) {
                var key = groupKey(group);
                breakdownParams.put(key, counts.getOrDefault(key, 0));
            }
            var breakdownText = MessageCatalogue.format(locale, "operator.console.status.breakdown",
                                breakdownParams);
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
            return MessageCatalogue.format(locale, "operator.console.status.draining", Map.of(COUNT, count));
        }
        return MessageCatalogue.format(locale, "system.stopping.line", Map.of(COUNT, count, "what", what));
    }

    /**
     * @return the first line: the runtime with its version and state, web access and the reports. What
     *         the runtime did not say is left out: a word for it would contradict the line beside it
     */
    private static String healthLine(String locale, @Nullable Map<String, Object> status, int unreadReports) {
        var runtime = new ArrayList<>(List.of("pm-mcpd"));
        var parts = new ArrayList<String>();
        if (status != null && !status.isEmpty()) {
            var version = JsonTree.string(status, VERSION);
            if (version != null && !version.isBlank()) {
                runtime.add(TerminalSanitizer.sanitizeLine(version));
            }
            runtime.add(stateWord(locale, status));
        }
        parts.add(String.join(" ", runtime));
        var web = status != null ? webWord(locale, status) : null;
        if (web != null) {
            parts.add(MessageCatalogue.format(locale, "operator.console.status.web_access", Map.of(WEB, web)));
        }
        parts.add(MessageCatalogue.format(locale, "operator.console.status.reports",
                            Map.of(COUNT, Math.max(0, unreadReports))));
        return String.join(Glyphs.SEP, parts);
    }

    private static String stateWord(String locale, Map<String, Object> status) {
        var raw = JsonTree.string(status, "lifecycle_state");
        var state = raw != null && !raw.isBlank() ? raw.toLowerCase(Locale.ROOT) : "running";
        return MessageCatalogue.format(locale, "operator.console.state." + state, Map.of());
    }

    /** @return the state of web access, or {@code null} where the runtime does not say it */
    private static @Nullable String webWord(String locale, Map<String, Object> status) {
        var open = WebAccess.of(status).open();
        if (open == null) {
            return null;
        }
        if (!open) {
            return MessageCatalogue.format(locale, "operator.console.status.web.off", Map.of());
        }
        if (!status.containsKey(PAIRED_DEVICES)) {
            return null;
        }
        int paired = ConsoleNotice.wholeCount(status.get(PAIRED_DEVICES));
        return MessageCatalogue.format(locale,
                            paired > 0 ? "operator.console.status.web.paired" : "operator.console.status.web.unpaired",
                            Map.of());
    }
}
