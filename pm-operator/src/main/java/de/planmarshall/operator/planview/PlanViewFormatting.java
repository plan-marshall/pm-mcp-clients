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

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.LeafTask;
import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.process.OffTrackAction;
import de.planmarshall.api.process.ProcessTokens;
import de.planmarshall.api.process.PruneReason;
import de.planmarshall.api.report.TokenFormat;
import de.planmarshall.operator.OutputSafety;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiLayout;

/**
 * Pure formatting helpers of the full-screen plan view: every value the runtime supplies is
 * stripped of control sequences and collapsed to one line before it becomes a cell.
 */
public final class PlanViewFormatting {

    static final String DOT_SEPARATOR = Glyphs.SEP;
    static final String PATH_SEPARATOR = " " + Glyphs.CHEVRON + " ";
    private static final String SHORT_DONE = "plan.node.state.short.done";
    private static final String SHORT_RUNNING = "plan.node.state.short.running";
    private static final String SHORT_WAITING = "plan.node.state.short.waiting";
    private static final String SHORT_FAILED = "plan.node.state.short.failed";
    private static final String SHORT_PLANNED = "plan.node.state.short.planned";
    private static final String SHORT_WAITS_SLOT = "plan.node.state.short.waits_slot";
    private static final String SHORT_UNKNOWN = "plan.node.state.short.unknown";
    private static final String RUNNING = "running";

    private PlanViewFormatting() {
    }

    /**
     * Names a plan by its title; the id is added in brackets only where two entries in the same
     * view share a title. A plan without a title falls back to its id.
     *
     * @param title       the plan's title, or {@code null}
     * @param planId      the plan's id
     * @param sharedTitle whether another entry of the view carries the same title
     * @return the label shown for the plan
     */
    public static String planLabel(@Nullable String title, String planId, boolean sharedTitle) {
        var id = clean(planId);
        var cleanTitle = clean(title);
        if (cleanTitle.isEmpty()) {
            return id;
        }
        return sharedTitle ? cleanTitle + " [" + id + "]" : cleanTitle;
    }

    /**
     * @param text raw text, possibly {@code null}
     * @return the text without control sequences or line breaks
     */
    static String clean(@Nullable String text) {
        return TuiLayout.sanitizeCell(OutputSafety.stripControlSequences(text)).strip();
    }

    /**
     * Names why a part is not in the plan: the catalogue's words of a reason this client knows, and
     * the runtime's own text, cleaned and with spaces for its underscores, of one it does not.
     *
     * @param locale the interface locale
     * @param reason the reason as the runtime wrote it, possibly {@code null}
     * @return the words of the reason, or an empty text where the runtime names none
     */
    public static String pruneReason(String locale, @Nullable String reason) {
        var raw = clean(reason);
        if (raw.isEmpty()) {
            return "";
        }
        var known = PruneReason.fromValue(raw);
        return known != null ? MessageCatalogue.get(locale, known.messageKey()) : raw.replace('_', ' ');
    }

    /**
     * @param locale the interface locale
     * @param state  the node state
     * @return the short closed word the state column carries ({@code running}, {@code done}, ...)
     */
    public static String shortState(String locale, NodeState state) {
        return MessageCatalogue.format(locale, shortKey(state), Map.of());
    }

    /**
     * @param locale the interface locale
     * @param status the task's status value, or {@code null}
     * @return the short closed word the state column carries for that task status
     */
    public static String shortTaskState(String locale, @Nullable String status) {
        if (status == null) {
            return MessageCatalogue.format(locale, SHORT_PLANNED, Map.of());
        }
        return switch (status.toLowerCase(Locale.ROOT)) {
            case "done", "submitted" -> MessageCatalogue.format(locale, SHORT_DONE, Map.of());
            case RUNNING, "executing" -> MessageCatalogue.format(locale, SHORT_RUNNING, Map.of());
            case "waiting", "waiting_for_you" -> MessageCatalogue.format(locale, SHORT_WAITING, Map.of());
            case "failed" -> MessageCatalogue.format(locale, SHORT_FAILED, Map.of());
            case "planned" -> MessageCatalogue.format(locale, SHORT_PLANNED, Map.of());
            case "waits_slot" -> MessageCatalogue.format(locale, SHORT_WAITS_SLOT, Map.of());
            default -> MessageCatalogue.format(locale, SHORT_UNKNOWN, Map.of());
        };
    }

    /**
     * @param state the node state
     * @return the catalogue key of the short state word
     */
    private static String shortKey(NodeState state) {
        return switch (state) {
            case DONE -> SHORT_DONE;
            case RUNNING -> SHORT_RUNNING;
            case WAITING_FOR_OPERATOR -> SHORT_WAITING;
            case FAILED -> SHORT_FAILED;
            case NOT_TAKEN -> "plan.node.state.short.not_taken";
            case NOT_IN_PLAN -> "plan.node.state.short.not_in_plan";
            case PLANNED -> SHORT_PLANNED;
        };
    }

    /**
     * @param locale the interface locale
     * @param state  the state value the runtime reported
     * @return the localized state label
     */
    public static String phaseState(String locale, @Nullable String state) {
        var clean = state != null ? state : RUNNING;
        return switch (clean.toLowerCase(Locale.ROOT)) {
            case "done" -> MessageCatalogue.format(locale, "plan.node.state.done", Map.of());
            case RUNNING -> MessageCatalogue.format(locale, "plan.node.state.running", Map.of());
            case "waiting", "waiting_for_you", "waiting_for_operator" ->
                MessageCatalogue.format(locale, "plan.node.state.waiting", Map.of());
            case "failed" -> MessageCatalogue.format(locale, "plan.node.state.failed", Map.of());
            case "planned" -> MessageCatalogue.format(locale, "plan.node.state.planned", Map.of());
            case "paused" -> MessageCatalogue.format(locale, "overview.state.paused", Map.of());
            case "held" -> MessageCatalogue.format(locale, "overview.state.held", Map.of());
            case "pausing" -> MessageCatalogue.format(locale, "overview.state.pausing", Map.of());
            default -> clean;
        };
    }

    /**
     * @param locale the interface locale
     * @param tokens the plan's tokens so far
     * @return the total with its split, a floor with {@code ≥}, and how many tasks were not measured;
     *         {@code not measured} or {@code none yet} where there is no figure
     */
    static String tokens(String locale, ProcessTokens tokens) {
        if (tokens.noneYet()) {
            return MessageCatalogue.format(locale, "plan.view.tokens_none", Map.of());
        }
        int unmeasured = Math.max(0, tokens.tasksTotal() - tokens.tasksMeasured());
        var coverage = unmeasured == 0 ? "" : DOT_SEPARATOR + MessageCatalogue.format(locale, "common.tokens.coverage",
                            Map.of("unmeasured", unmeasured, "total", tokens.tasksTotal(), "reason", "none"));
        // What nobody measured is no zero: the plan has cost something, only how much is not known (CR2-002).
        if (tokens.notMeasured()) {
            return MessageCatalogue.format(locale, "common.tokens.not_measured", Map.of()) + coverage;
        }
        return MessageCatalogue.format(locale, "operator.plan.tokens.split", Map.of(
                            "total", TokenFormat.formatTokens(tokens.total(), tokens.floor(), locale),
                            "input", TokenFormat.formatTokens(tokens.input(), tokens.floor(), locale),
                            "output", TokenFormat.formatTokens(tokens.output(), tokens.floor(), locale))) + coverage;
    }

    /**
     * @param locale the interface locale
     * @param tokens the plan's tokens so far
     * @return the total alone, a floor with {@code ≥}; {@code not measured} or {@code none yet} where there is
     *         no figure
     */
    static String total(String locale, ProcessTokens tokens) {
        if (tokens.noneYet()) {
            return MessageCatalogue.format(locale, "plan.view.tokens_none", Map.of());
        }
        return tokens.notMeasured() ? MessageCatalogue.format(locale, "common.tokens.not_measured", Map.of())
                            : TokenFormat.formatTokens(tokens.total(), tokens.floor(), locale);
    }

    /**
     * @param locale the interface locale
     * @param figure a figure of a task
     * @return the figure in the unit its size has
     */
    static String figure(String locale, long figure) {
        return TokenFormat.formatTokens(figure, false, locale);
    }

    /**
     * @param locale the interface locale
     * @param task   the leaf task
     * @return the task's one-line detail
     */
    static String taskLine(String locale, LeafTask task) {
        return clean(task.taskId()) + DOT_SEPARATOR
                            + MessageCatalogue.format(locale, "plan.leaf.task", Map.of(
                            "role", clean(task.role()),
                            "harness", clean(task.harness()),
                            "model", clean(task.model()),
                            "attempt", task.attempt()));
    }

    /**
     * @param locale the interface locale
     * @param status the task's status value
     * @return its catalogue word, or the cleaned value when the closed list has no key
     */
    static String taskStatus(String locale, @Nullable String status) {
        return closedWord(locale, "plan.task.status.", status);
    }

    /**
     * @param locale  the interface locale
     * @param outcome the task's outcome value
     * @return its catalogue word, or the cleaned value when the closed list has no key
     */
    static String taskOutcome(String locale, @Nullable String outcome) {
        return closedWord(locale, "plan.task.outcome.", outcome);
    }

    /**
     * @param locale  the interface locale
     * @param outcome the job's outcome value
     * @return its catalogue word, or the cleaned value when the closed list has no key
     */
    static String jobOutcome(String locale, @Nullable String outcome) {
        return closedWord(locale, "plan.job.outcome.", outcome);
    }

    private static String closedWord(String locale, String prefix, @Nullable String value) {
        if (value == null || value.isBlank()) {
            return MessageCatalogue.format(locale, "common.none", Map.of());
        }
        var key = prefix + value.toLowerCase(Locale.ROOT);
        return MessageCatalogue.format(locale,
                            MessageCatalogue.hasKey(locale, key) ? key : "common.unknown",
                            Map.of());
    }

    /**
     * @param locale the interface locale
     * @param signal the off-track signal
     * @param action the action the server took
     * @return the localized banner text
     */
    static String offTrack(String locale, String signal, @Nullable String action,
                        @Nullable Integer value, @Nullable Integer threshold) {
        var signalText = signal(locale, signal);
        var actionText = action(locale, action != null ? action : OffTrackAction.SHOW.value());
        var params = new LinkedHashMap<String, Object>();
        params.put("signal", signalText);
        params.put("action", actionText);
        params.put("value", value != null ? value : 0);
        params.put("threshold", threshold != null ? threshold : 0);
        if (value != null && threshold != null) {
            return MessageCatalogue.format(locale, "operator.plan.activity.off_track_banner", params);
        }
        return MessageCatalogue.format(locale, "operator.plan.activity.off_track_plain", params);
    }

    /**
     * @param signal the signal value
     * @return its localized name, or the cleaned value when the closed list has no key
     */
    public static String signal(String locale, @Nullable String signal) {
        if (signal == null) {
            return "";
        }
        var key = "plan.signal." + signal;
        return MessageCatalogue.hasKey(key)
                            ? MessageCatalogue.format(locale, key, Map.of())
                            : clean(signal);
    }

    /**
     * @param locale the interface locale
     * @param action the action value
     * @return its localized name, or the cleaned value when the closed list has no key
     */
    public static String action(String locale, @Nullable String action) {
        if (action == null) {
            return "";
        }
        var key = "plan.signal.action." + action;
        return MessageCatalogue.hasKey(key)
                            ? MessageCatalogue.format(locale, key, Map.of())
                            : clean(action);
    }
}
