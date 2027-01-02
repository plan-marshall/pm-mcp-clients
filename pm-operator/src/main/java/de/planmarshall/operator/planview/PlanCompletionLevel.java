/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.planview;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.report.ChangeMapRecord;
import de.planmarshall.api.report.DecisionRecord;
import de.planmarshall.api.report.OwnCallRecord;
import de.planmarshall.api.report.PlanCompletionReport;
import de.planmarshall.api.report.TokenFormat;
import de.planmarshall.operator.OutputSafety;
import de.planmarshall.operator.tui.TuiRow;

/**
 * An ended plan's completion report as a level of the full-screen view
 * ({@code doc/design/terminal-client/16-plan-view.adoc#ended}).
 *
 * <p>It is read-only: the report's outcome, reason, deliverables, decisions and tokens are shown
 * as they were recorded, and every runtime text is sanitized first.
 */
public record PlanCompletionLevel(PlanCompletionReport report, String path) {

    private static final String INDENT = "  ";
    private static final String LABEL_WIDTH = "%-16s";
    private static final String OWN_CALL_KIND_WIDTH = "%-19s";
    private static final String KEY_SEPARATOR = ": ";
    private static final String OWN_CALL_ROW_PREFIX = "completion:own-call:";
    private static final String COMMON_UNKNOWN = "common.unknown";

    /**
     * @param report the plan's completion report
     * @param path   the plan's path ({@link PlanPath})
     */
    public PlanCompletionLevel {
        Objects.requireNonNull(report, "report");
        Objects.requireNonNull(path, "path");
    }

    /**
     * @return the plan the report belongs to
     */
    public String planId() {
        return report.planId();
    }

    /**
     * @param locale the interface locale
     * @return the path of the plan view, on to its completion report
     */
    public String breadcrumb(String locale) {
        return path + PlanViewFormatting.PATH_SEPARATOR
                            + MessageCatalogue.format(locale, "operator.plan.keys.completion", Map.of());
    }

    /**
     * @param locale the interface locale
     * @return the report's lines
     */
    public List<TuiRow> rows(String locale) {
        var rows = new ArrayList<TuiRow>();
        rows.add(TuiRow.leaf("completion:summary", summary(locale)));
        rows.add(entry("completion:outcome", locale, "report.completion.outcome",
                            formatOutcome(locale, report.terminalReason() != null ? report.terminalReason() : report.outcome())));
        rows.add(entry("completion:reason", locale, "report.completion.reason",
                            report.reason() != null && !report.reason().isBlank()
                                                ? report.reason()
                                                : MessageCatalogue.format(locale, "common.none", Map.of())));
        var ran = report.ran();
        if (ran != null && !ran.isBlank()) {
            rows.add(entry("completion:ran", locale, "report.completion.ran", ran));
        } else if (report.durationSeconds() > 0) {
            rows.add(entry("completion:ran", locale, "report.completion.ran",
                                Display.duration(locale, report.durationSeconds())));
        }
        appendDeliverables(rows, locale);
        appendDecisions(rows, locale);
        appendOwnCalls(rows, locale);
        appendChange(rows, locale);
        appendChangeMap(rows, locale);
        appendTokens(rows, locale);
        return rows;
    }

    private String summary(String locale) {
        var parts = new ArrayList<String>();
        parts.add(MessageCatalogue.format(locale, "report.completion.title",
                            Map.of("plan", PlanViewFormatting.clean(report.planId()))));
        parts.add(formatOutcome(locale, report.outcome()));
        if (report.pullRequestNumber() != null) {
            parts.add("#" + report.pullRequestNumber());
        }
        var ended = endedText(report, locale, Clock.systemDefaultZone());
        parts.add(ended != null && !ended.isBlank()
                            ? PlanViewFormatting.clean(ended)
                            : unknown(locale));
        return String.join(PlanViewFormatting.DOT_SEPARATOR, parts);
    }

    private void appendDeliverables(List<TuiRow> rows, String locale) {
        var deliverables = report.deliverables();
        if (deliverables.isEmpty()) {
            return;
        }
        long done = deliverables.stream()
                            .filter(deliverable -> "done".equalsIgnoreCase(deliverable.state().trim())).count();
        rows.add(TuiRow.leaf("completion:deliverables", INDENT
                            + MessageCatalogue.format(locale, "report.completion.deliverables", Map.of())
                            + KEY_SEPARATOR + MessageCatalogue.format(locale, "report.completion.deliverables_done",
                            Map.of("done", done, "total", deliverables.size()))));
        int index = 0;
        for (var deliverable : deliverables) {
            rows.add(TuiRow.leaf("completion:deliverable:" + index++,
                                INDENT + INDENT + MessageCatalogue.format(locale,
                                                    "operator.plan.completion.deliverable",
                                                    Map.of("state", formatDeliverableState(locale, deliverable.state()),
                                                                        "name", PlanViewFormatting.clean(deliverable.name())))));
        }
    }

    private void appendDecisions(List<TuiRow> rows, String locale) {
        var decisions = report.decisionRecords();
        if (decisions.isEmpty()) {
            return;
        }
        rows.add(TuiRow.leaf("completion:decisions", INDENT
                            + MessageCatalogue.format(locale, "report.completion.decisions", Map.of())
                            + KEY_SEPARATOR + decisions.size()));
        int index = 0;
        for (var decision : decisions) {
            var text = PlanViewFormatting.clean(decision.id());
            if (decision.question() != null && !decision.question().isBlank()) {
                text += " " + PlanViewFormatting.clean(decision.question());
            }
            rows.add(TuiRow.leaf("completion:decision:" + index, INDENT + INDENT + text));
            rows.add(TuiRow.leaf("completion:decision:" + index++ + ":answer",
                                INDENT + INDENT + INDENT + answerLine(decision, locale)));
        }
    }

    /**
     * When the plan ended, as the moment in the interface language
     * ({@code texts-and-languages.adoc}, the short time): the runtime's own text when it wrote one
     * that is no instant.
     *
     * @param report the completion report
     * @param locale the interface locale
     * @param clock  the reference clock
     * @return the end, or {@code null} when the report carries none
     */
    public static @Nullable String endedText(PlanCompletionReport report, String locale, Clock clock) {
        var endedAt = report.endedAt();
        return endedAt != null ? Display.time(locale, endedAt, Display.TimeStyle.SHORT, clock) : report.ended();
    }

    /**
     * The line below a decision: its answer and how it was taken
     * ({@code completion-report.adoc#texts}, {@code report.completion.decision_by}).
     *
     * @param decision the decision's record
     * @param locale   the interface locale
     * @return the answer and who gave it, the answer left out when the record carries none
     */
    public static String answerLine(DecisionRecord decision, String locale) {
        var by = decidedBy(decision, locale);
        var answer = decision.answer();
        return answer == null || answer.isBlank()
                            ? by
                            : PlanViewFormatting.clean(answer) + PlanViewFormatting.DOT_SEPARATOR + by;
    }

    /**
     * How a decision was taken, as its record names it: by you with the client and its device,
     * left to the plan, by a quorum, or withdrawn; any other value is shown as the runtime wrote it.
     */
    private static String decidedBy(DecisionRecord decision, String locale) {
        var channel = decision.channel();
        if ("operator".equals(decision.by()) && (channel == null || channel.isBlank())) {
            return MessageCatalogue.format(locale, "operator.actions.chat.you", Map.of());
        }
        var where = "";
        if (channel != null && !channel.isBlank()) {
            var key = "decision.channel." + channel.toLowerCase(Locale.ROOT);
            where = MessageCatalogue.format(locale,
                                MessageCatalogue.hasKey(locale, key) ? key : "decision.channel.other", Map.of());
            var device = decision.device();
            if (device != null && !device.isBlank()) {
                where += " (" + PlanViewFormatting.clean(device) + ")";
            }
        }
        return MessageCatalogue.format(locale, "report.completion.decision_by", Map.of(
                            "by", PlanViewFormatting.clean(decision.by()),
                            "channel", where));
    }

    private void appendOwnCalls(List<TuiRow> rows, String locale) {
        var ownCalls = report.ownCalls();
        if (ownCalls.isEmpty()) {
            return;
        }
        rows.add(TuiRow.leaf("completion:own-calls", INDENT
                            + String.format(LABEL_WIDTH, MessageCatalogue.format(locale, "report.completion.own_calls", Map.of()))
                            + KEY_SEPARATOR + ownCalls.size()));
        int index = 0;
        for (var ownCall : ownCalls) {
            var kind = MessageCatalogue.format(locale, "report.completion.own_call_kind",
                                Map.of("kind", ownCall.kind()));
            var description = PlanViewFormatting.clean(ownCall.description());
            var judgment = judgmentText(locale, ownCall);
            var line = INDENT + INDENT + String.format(OWN_CALL_KIND_WIDTH, kind) + description;
            if (hasShortcutDetails(ownCall)) {
                rows.add(TuiRow.leaf(OWN_CALL_ROW_PREFIX + index++, line));
                var details = new ArrayList<String>();
                if (ownCall.limit() != null && !ownCall.limit().isBlank()) {
                    details.add(MessageCatalogue.format(locale, "report.completion.own_call_limit",
                                        Map.of("limit", PlanViewFormatting.clean(ownCall.limit()))));
                }
                if (ownCall.endsWhen() != null && !ownCall.endsWhen().isBlank()) {
                    details.add(MessageCatalogue.format(locale, "report.completion.own_call_ends",
                                        Map.of("condition", PlanViewFormatting.clean(ownCall.endsWhen()))));
                }
                details.add(judgment);
                rows.add(TuiRow.leaf(OWN_CALL_ROW_PREFIX + index++ + ":detail",
                                    INDENT + INDENT + INDENT + String.join(PlanViewFormatting.DOT_SEPARATOR, details)));
            } else {
                rows.add(TuiRow.leaf(OWN_CALL_ROW_PREFIX + index++, line
                                    + PlanViewFormatting.DOT_SEPARATOR + judgment));
            }
        }
    }

    private static boolean hasShortcutDetails(OwnCallRecord ownCall) {
        return ownCall.limit() != null && !ownCall.limit().isBlank()
                            || ownCall.endsWhen() != null && !ownCall.endsWhen().isBlank();
    }

    private static String judgmentText(String locale, OwnCallRecord ownCall) {
        if ("conflicts".equalsIgnoreCase(ownCall.judgment())) {
            var target = ownCall.conflictTarget();
            var item = target != null && !target.isBlank()
                                ? PlanViewFormatting.clean(target)
                                : unknown(locale);
            return MessageCatalogue.format(locale, "report.completion.own_call_conflicts", Map.of("item", item));
        }
        if ("consistent".equalsIgnoreCase(ownCall.judgment())) {
            return MessageCatalogue.format(locale, "report.completion.own_call_consistent", Map.of());
        }
        return PlanViewFormatting.clean(ownCall.judgment());
    }

    private void appendChange(List<TuiRow> rows, String locale) {
        var change = report.change();
        if (change == null) {
            return;
        }
        rows.add(entry("completion:change", locale, "report.completion.change",
                            MessageCatalogue.format(locale, "plan.change.size", change.toMap())));
    }

    private void appendChangeMap(List<TuiRow> rows, String locale) {
        var changeMap = report.changeMap();
        if (changeMap == null) {
            return;
        }
        var value = changeMapState(locale, changeMap);
        if (changeMap.cause() != null && !changeMap.cause().isBlank()) {
            value += PlanViewFormatting.DOT_SEPARATOR
                                + MessageCatalogue.format(locale, "report.completion.change_map_cause",
                                Map.of("cause", PlanViewFormatting.clean(changeMap.cause())));
        }
        rows.add(TuiRow.leaf("completion:change-map", INDENT
                            + String.format(LABEL_WIDTH, MessageCatalogue.format(locale, "report.completion.change_map", Map.of()))
                            + KEY_SEPARATOR + value));
        var lines = changeMap.diagram().split("\n", -1);
        int index = 0;
        for (var line : lines) {
            rows.add(TuiRow.leaf("completion:change-map:" + index++,
                                INDENT + INDENT + diagramLine(line)));
        }
    }

    private static String changeMapState(String locale, ChangeMapRecord changeMap) {
        return MessageCatalogue.format(locale, "report.completion.change_map_state",
                            Map.of("state", changeMap.state().toLowerCase(Locale.ROOT)));
    }

    private static String diagramLine(String line) {
        return OutputSafety.stripControlSequences(line);
    }

    private void appendTokens(List<TuiRow> rows, String locale) {
        var usage = report.tokenUsage();
        if (usage == null) {
            return;
        }
        var split = TokenFormat.formatSplit(usage.total(), usage.input(), usage.output(), usage.floor(), locale);
        rows.add(TuiRow.leaf("completion:tokens", INDENT
                            + MessageCatalogue.format(locale, "report.completion.tokens", Map.of())
                            + KEY_SEPARATOR + split));
        var unmeasured = Math.max(0, usage.tasksTotal() - usage.tasksMeasured());
        rows.add(TuiRow.leaf("completion:coverage", INDENT + INDENT
                            + MessageCatalogue.format(locale, "report.tokens.coverage", Map.of())
                            + KEY_SEPARATOR + unmeasured + " / " + usage.tasksTotal()));
    }

    private static TuiRow entry(String id, String locale, String labelKey, @Nullable String value) {
        return TuiRow.leaf(id, INDENT
                            + String.format(LABEL_WIDTH, MessageCatalogue.format(locale, labelKey, Map.of()))
                            + PlanViewFormatting.clean(value));
    }

    public static String formatOutcome(String locale, @Nullable String value) {
        if (value == null || value.isBlank()) {
            return unknown(locale);
        }
        var cleaned = PlanViewFormatting.clean(value).trim().toLowerCase(Locale.ROOT).replace('-', '_');
        return MessageCatalogue.format(locale, "overview.ended.outcome", Map.of("outcome", cleaned));
    }

    public static String formatDeliverableState(String locale, @Nullable String state) {
        if (state == null || state.isBlank()) {
            return unknown(locale);
        }
        var clean = PlanViewFormatting.clean(state).trim().toLowerCase(Locale.ROOT);
        return Display.word(locale, "task", clean);
    }

    private static String unknown(String locale) {
        return MessageCatalogue.format(locale, COMMON_UNKNOWN, Map.of());
    }
}
