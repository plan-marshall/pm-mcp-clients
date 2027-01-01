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
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.ActivityEntry;
import de.planmarshall.api.process.ActivityEntryKind;
import de.planmarshall.operator.system.SystemFormatting;
import de.planmarshall.operator.tui.TuiLayout;

/**
 * The lines of a worker's activity, one per entry that draws one, the same in the full-screen level
 * and in the scrollback ({@code plan <id> --activity <task>}; PM-WORK-7, UC-PLN-1).
 *
 * <p>An entry is the journal's own ({@link ActivityEntry}). A {@code tool_result} is no line of its
 * own: its size and its failure stand on the line of the call it answers, found by the harness's
 * {@code call_id} or, where the entries carry none, by their order, and a call without a result is
 * drawn without them. The id is compared and never drawn. A {@code turn} draws nothing, its tokens
 * are in the head. A kind the client does not know draws its time and a neutral word, never the
 * word of what the model wrote.
 *
 * <p>Every text, target, path, destination and id of an entry is untrusted: it is stripped of
 * control sequences before it becomes part of a line.
 */
public final class ActivityLines {

    private static final String INDENT = "  ";
    private static final String KEY_SEPARATOR = "  ";
    private static final int KIND_COLUMN = 10;
    private static final String KIND_PREFIX = "plan.activity.kind.";

    private ActivityLines() {
    }

    /**
     * One drawn line of the activity.
     *
     * @param entryIndex the index of the entry the line draws, in the list the lines were built from
     * @param text       the line
     * @param says       what the entry says, without its time and the word of its kind
     */
    public record Line(int entryIndex, String text, String says) {

        /** @return the cells before what the entry says */
        int saysColumn() {
            return Math.max(0, TuiLayout.displayWidth(text) - TuiLayout.displayWidth(says));
        }
    }

    /**
     * @param locale  the interface locale
     * @param clock   the clock whose zone the times are shown in
     * @param entries the entries of the task's activity, oldest first
     * @return one line per entry that draws one, in the order of the entries
     */
    public static List<Line> of(String locale, Clock clock, List<ActivityEntry> entries) {
        var results = resultsByCall(entries);
        var lines = new ArrayList<Line>();
        for (int index = 0; index < entries.size(); index++) {
            var entry = entries.get(index);
            var kind = entry.knownKind();
            if (kind != ActivityEntryKind.TOOL_RESULT && kind != ActivityEntryKind.TURN) {
                lines.add(line(index, locale, clock, entry, results.get(index)));
            }
        }
        return List.copyOf(lines);
    }

    /**
     * Assigns each result to the call it answers, within its attempt: a result with a
     * {@code call_id} belongs to the call with the same one, and a result without one to the
     * earliest call without one that has no result yet. A result with no such call is assigned to
     * nothing.
     *
     * @param entries the entries of the task's activity, oldest first
     * @return the result of each call that has one, by the call's index
     */
    private static Map<Integer, ActivityEntry.Result> resultsByCall(List<ActivityEntry> entries) {
        var openCalls = new HashMap<CallKey, ArrayDeque<Integer>>();
        var results = new HashMap<Integer, ActivityEntry.Result>();
        for (int index = 0; index < entries.size(); index++) {
            var entry = entries.get(index);
            var kind = entry.knownKind();
            if (kind == ActivityEntryKind.TOOL_CALL) {
                openCalls.computeIfAbsent(CallKey.of(entry), _ -> new ArrayDeque<>()).add(index);
            } else if (kind == ActivityEntryKind.TOOL_RESULT) {
                var open = openCalls.get(CallKey.of(entry));
                var result = entry.result();
                if (open != null && !open.isEmpty() && result != null) {
                    results.put(open.poll(), result);
                }
            }
        }
        return results;
    }

    /**
     * What a call and its result have in common while they are paired.
     *
     * @param attempt the attempt of both
     * @param callId  the harness's id of the call, or {@code null} where the entry carries none
     */
    private record CallKey(int attempt, @Nullable String callId) {

        private static CallKey of(ActivityEntry entry) {
            return new CallKey(entry.attempt(), entry.callId());
        }
    }

    private static Line line(int index, String locale, Clock clock, ActivityEntry entry,
                        ActivityEntry.@Nullable Result result) {
        var kind = entry.knownKind();
        var kindWord = word(locale, KIND_PREFIX + (kind != null ? kind.value() : "unknown"));
        var body = (kind != null ? body(locale, kind, entry, result) : clean(entry.kind())).stripTrailing();
        var padding = " ".repeat(Math.max(1, KIND_COLUMN - TuiLayout.displayWidth(kindWord)));
        return new Line(index, (INDENT + time(locale, clock, entry.at()) + KEY_SEPARATOR + kindWord + padding + body)
                            .stripTrailing(), body);
    }

    private static String body(String locale, ActivityEntryKind kind, ActivityEntry entry,
                        ActivityEntry.@Nullable Result result) {
        return switch (kind) {
            case TEXT -> text(locale, entry);
            case TOOL_CALL -> toolCall(locale, entry.tool(), result);
            case FILE_CHANGED -> clean(entry.path());
            case LINK -> link(locale, entry.link());
            case QUESTION, ANSWER_ACK -> clean(entry.questionId());
            case SIGNAL -> signal(locale, entry.signal());
            case EGRESS -> egress(locale, entry.egress());
            case MODEL_DIFFERS -> MessageCatalogue.format(locale, "plan.activity.model_differs",
                                Map.of("served", clean(entry.servedModel()), "launched", clean(entry.launchModel())));
            case ATTEMPT_END -> MessageCatalogue.format(locale, "plan.activity.attempt_end",
                                Map.of("attempt", entry.attempt(), "end", end(locale, entry.end())));
            case TOOL_RESULT, TURN -> "";
        };
    }

    private static String time(String locale, Clock clock, String at) {
        try {
            return Display.time(locale, Instant.parse(at.strip()), Display.TimeStyle.CLOCK, clock);
        } catch (DateTimeParseException _) {
            return clean(at);
        }
    }

    private static String text(String locale, ActivityEntry entry) {
        var text = clean(entry.text());
        return entry.truncated()
                            ? MessageCatalogue.format(locale, "plan.activity.text_cut", Map.of("text", text))
                            : text;
    }

    private static String toolCall(String locale, ActivityEntry.@Nullable Tool tool,
                        ActivityEntry.@Nullable Result result) {
        var name = tool != null ? clean(tool.name()) : "";
        var target = tool != null ? clean(tool.target()) : "";
        var call = target.isEmpty() ? name : name + " " + target;
        if (result == null) {
            return call;
        }
        var size = SystemFormatting.bytes(locale, Math.max(0L, result.bytes()));
        return call + INDENT + (result.failed()
                            ? MessageCatalogue.format(locale, KIND_PREFIX + "tool_failed", Map.of("size", size))
                            : size);
    }

    /**
     * Renders a link as what the link does and the id of its target: the journal carries no title
     * of the target.
     */
    private static String link(String locale, ActivityEntry.@Nullable Link link) {
        if (link == null) {
            return "";
        }
        var key = "plan.activity.link." + link.rel();
        var action = MessageCatalogue.hasKey(key) ? word(locale, key) : clean(link.rel());
        var target = clean(link.target());
        return target.isEmpty() ? action : action + " " + target;
    }

    private static String signal(String locale, ActivityEntry.@Nullable Signal signal) {
        if (signal == null) {
            return "";
        }
        return MessageCatalogue.format(locale, "plan.activity.signal", Map.of(
                            "signal", PlanViewFormatting.signal(locale, signal.signal()),
                            "action", PlanViewFormatting.action(locale, signal.action())));
    }

    private static String egress(String locale, ActivityEntry.@Nullable Egress egress) {
        if (egress == null) {
            return "";
        }
        return MessageCatalogue.format(locale, "plan.activity.egress",
                            Map.of("destination", clean(egress.destination())));
    }

    /**
     * @return the word of how an attempt ended, or the cleaned value for an end the catalogue has no
     *         word for
     */
    private static String end(String locale, @Nullable String end) {
        if (end == null) {
            return "";
        }
        var key = "plan.activity.end." + end;
        return MessageCatalogue.hasKey(key) ? word(locale, key) : clean(end);
    }

    private static String word(String locale, String key) {
        return MessageCatalogue.format(locale, key, Map.of());
    }

    private static String clean(@Nullable String text) {
        return PlanViewFormatting.clean(text);
    }
}
