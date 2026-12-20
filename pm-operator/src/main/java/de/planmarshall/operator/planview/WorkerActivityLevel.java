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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.ActivityEntry;
import de.planmarshall.api.process.ActivityEntryKind;
import de.planmarshall.api.process.TaskActivity;
import de.planmarshall.api.report.TokenFormat;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

/**
 * The live level of one worker at work: the task's head and the activity stream as plain text
 * ({@code doc/design/terminal-client/16-plan-view.adoc#activity}).
 *
 * <p>Nothing of a stream entry is markup or a terminal sequence: the harness writes untrusted
 * text, so every timestamp, tool target, file name, question, and content cell is stripped of
 * control sequences before it becomes a row.
 */
public final class WorkerActivityLevel {

    /** The row id of the task's head. */
    public static final String SUBHEADER_ROW_ID = "activity:subheader";
    private static final String ENTRY_PREFIX = "activity:entry:";
    private static final String INDENT = "  ";
    private static final String KEY_SEPARATOR = "  ";
    private static final int KIND_COLUMN = 10;
    private static final int WRAP_MARGIN = 6;

    private TaskActivity activity;
    private final String planId;
    private final @Nullable String planTitle;
    private final String nodeId;
    private String taskState;
    private final Set<EntryKey> openedEntries = new HashSet<>();

    /**
     * An opened entry, keyed by its content and its occurrence counted from the journal's tail so
     * that trimming older entries keeps the expansion on the occurrence that survived, while two
     * equal occurrences still open separately.
     */
    private record EntryKey(ActivityEntry entry, int reverseOccurrence) {
    }

    /**
     * @param planId   the plan id
     * @param nodeId   the leaf's node id
     * @param activity the task's activity
     */
    public WorkerActivityLevel(String planId, @Nullable String nodeId, TaskActivity activity) {
        this(planId, null, nodeId, activity);
    }

    /**
     * @param planId    the plan id
     * @param planTitle the plan's title, or {@code null} to fall back to the id
     * @param nodeId    the leaf's node id
     * @param activity  the task's activity
     */
    public WorkerActivityLevel(String planId, @Nullable String planTitle, @Nullable String nodeId,
                        TaskActivity activity) {
        this(planId, planTitle, nodeId, activity, "running");
    }

    /**
     * @param planId    the plan id
     * @param planTitle the plan's title, or {@code null} to fall back to the id
     * @param nodeId    the leaf's node id
     * @param activity  the task's activity
     * @param taskState the leaf task's wire status, or {@code null} when the caller has none
     */
    public WorkerActivityLevel(String planId, @Nullable String planTitle, @Nullable String nodeId,
                        TaskActivity activity, @Nullable String taskState) {
        this.planId = Objects.requireNonNull(planId, "planId");
        this.planTitle = planTitle;
        this.nodeId = nodeId != null ? nodeId : "";
        this.activity = Objects.requireNonNull(activity, "activity");
        this.taskState = taskState != null && !taskState.isBlank() ? taskState : "running";
    }

    /** @return the task's activity as last read */
    public TaskActivity activity() {
        return activity;
    }

    /** @return the plan id */
    public String planId() {
        return planId;
    }

    /** @return the task id */
    public String taskId() {
        return activity.taskId();
    }

    /** @return the leaf node id */
    public String nodeId() {
        return nodeId;
    }

    /**
     * Replaces the activity after a live update.
     *
     * @param fresh the fresh activity
     */
    public void update(TaskActivity fresh) {
        replaceActivity(fresh);
    }

    /**
     * Replaces the activity and refreshes the selected task's state.
     *
     * @param fresh     the fresh activity
     * @param taskState the leaf task's wire status, or {@code null} when unavailable
     */
    public void update(TaskActivity fresh, @Nullable String taskState) {
        replaceActivity(fresh);
        if (taskState != null && !taskState.isBlank()) {
            this.taskState = taskState;
        }
    }

    private void replaceActivity(TaskActivity fresh) {
        this.activity = Objects.requireNonNull(fresh, "fresh");
        var surviving = new HashSet<EntryKey>();
        var entries = activity.entries();
        for (int index = 0; index < entries.size(); index++) {
            surviving.add(entryKey(entries, index));
        }
        openedEntries.retainAll(surviving);
    }

    /**
     * @return the header path from the plan through the leaf to the task
     */
    public String breadcrumb() {
        return PlanViewFormatting.planLabel(planTitle, planId, false)
                            + PlanViewFormatting.PATH_SEPARATOR
                            + PlanViewFormatting.clean(nodeId) + PlanViewFormatting.PATH_SEPARATOR
                            + PlanViewFormatting.clean(activity.taskId());
    }

    /**
     * @param rowId a row id
     * @return {@code true} when the row is one of the worker's activity entries
     */
    public static boolean isEntryRowId(@Nullable String rowId) {
        return rowId != null && rowId.startsWith(ENTRY_PREFIX);
    }

    /**
     * Opens an activity entry so that its full text is drawn below the row; an entry is opened
     * once and never toggled closed, and a row that is not an entry opens nothing.
     *
     * @param rowId the selected row
     * @return {@code true} when the entry became open
     */
    public boolean openRow(@Nullable String rowId) {
        if (!isEntryRowId(rowId)) {
            return false;
        }
        try {
            var index = Integer.parseInt(rowId.substring(ENTRY_PREFIX.length()));
            var entries = activity.entries();
            return index >= 0 && index < entries.size() && openedEntries.add(entryKey(entries, index));
        } catch (NumberFormatException _) {
            return false;
        }
    }

    private static EntryKey entryKey(List<ActivityEntry> entries, int index) {
        var entry = entries.get(index);
        int reverseOccurrence = 0;
        for (int later = index + 1; later < entries.size(); later++) {
            if (entries.get(later).equals(entry)) {
                reverseOccurrence++;
            }
        }
        return new EntryKey(entry, reverseOccurrence);
    }

    /**
     * @param locale  the interface locale
     * @param columns the terminal's width in columns
     * @return the head, the off-track banner, the gap, the server-only note, and the entries
     */
    public List<TuiRow> rows(String locale, int columns) {
        var rows = new ArrayList<TuiRow>();
        rows.add(TuiRow.leaf(SUBHEADER_ROW_ID, head(locale)));
        var offTrack = activity.offTrack();
        if (offTrack != null) {
            rows.add(TuiRow.leaf("activity:off_track",
                                PlanViewFormatting.offTrack(locale, offTrack.signal(), offTrack.action(),
                                                    offTrack.value(), offTrack.threshold())));
        }
        if (activity.gapCount() > 0) {
            rows.add(TuiRow.leaf("activity:gap", MessageCatalogue.format(locale, "plan.activity.gap",
                                Map.of("count", activity.gapCount()))));
        }
        if (activity.serverOnly()) {
            rows.add(TuiRow.leaf("activity:server_only",
                                MessageCatalogue.format(locale, "plan.activity.server_only", Map.of())));
        }
        if (activity.entries().isEmpty()) {
            rows.add(TuiRow.leaf("activity:empty",
                                MessageCatalogue.format(locale, "plan.activity.empty", Map.of())));
        }
        var sharedTitles = sharedLinkTitles();
        var entries = activity.entries();
        for (int index = 0; index < entries.size(); index++) {
            var entry = entries.get(index);
            var line = entryLine(locale, entry, sharedTitles);
            var details = openedEntries.contains(entryKey(entries, index))
                                ? String.join("\n", wrap(line, Math.max(20, columns - WRAP_MARGIN))) : null;
            rows.add(new TuiRow(ENTRY_PREFIX + index, List.of(TuiSegment.plain(line)), details, false, false));
        }
        return rows;
    }

    /**
     * @param locale the interface locale
     * @return the head, the off-track banner, the gap, the server-only note, and the entries
     */
    public List<TuiRow> rows(String locale) {
        return rows(locale, 1000);
    }

    private static List<String> wrap(String text, int width) {
        var lines = new ArrayList<String>();
        var rest = text;
        while (TuiLayout.displayWidth(rest) > width) {
            int end = widthEnd(rest, width);
            int space = rest.lastIndexOf(' ', Math.max(0, end - 1));
            int cut = space > 0 ? space : end;
            if (cut <= 0) {
                cut = Math.max(1, end);
            }
            lines.add(rest.substring(0, cut).stripTrailing());
            rest = rest.substring(cut).stripLeading();
        }
        lines.add(rest);
        return List.copyOf(lines);
    }

    private static int widthEnd(String text, int width) {
        int used = 0;
        int index = 0;
        int end = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            int cells = TuiLayout.displayWidth(new String(Character.toChars(codePoint)));
            if (used + cells > width) {
                break;
            }
            used += cells;
            index += Character.charCount(codePoint);
            end = index;
        }
        return end;
    }

    /**
     * @return the link target titles that two different target ids share in this activity
     */
    private Set<String> sharedLinkTitles() {
        var idsByTitle = new HashMap<String, Set<String>>();
        for (var entry : activity.entries()) {
            var title = safe(entry.targetTitle());
            if (ActivityEntryKind.fromValue(entry.kind()) == ActivityEntryKind.LINK && !title.isEmpty()) {
                var targetId = linkTargetId(entry);
                idsByTitle.computeIfAbsent(title, key -> new HashSet<>()).add(targetId);
            }
        }
        var shared = new HashSet<String>();
        idsByTitle.forEach((title, ids) -> {
            if (ids.size() > 1) {
                shared.add(title);
            }
        });
        return shared;
    }

    /**
     * @return the row a live update should keep at the bottom
     */
    public String lastRowId() {
        var rows = rows("en");
        return rows.isEmpty() ? SUBHEADER_ROW_ID : rows.getLast().id();
    }

    private String head(String locale) {
        var duration = Display.duration(locale, Math.max(0L, activity.durationSeconds()));
        var tokens = MessageCatalogue.format(locale, "plan.activity.tokens",
                            Map.of("tokens", TokenFormat.formatTokens(activity.tokensSoFar(), false, locale)));
        return MessageCatalogue.format(locale, "operator.plan.activity.subheader", Map.of(
                            "role", PlanViewFormatting.clean(activity.role()),
                            "harness", PlanViewFormatting.clean(activity.harness()),
                            "model", PlanViewFormatting.clean(activity.model()),
                            "attempt", activity.attempt(),
                            "state", PlanViewFormatting.shortTaskState(locale, taskState),
                            "duration", duration,
                            "tokens", tokens));
    }

    private static String entryLine(String locale, ActivityEntry entry, Set<String> sharedTitles) {
        var timestamp = PlanViewFormatting.clean(entry.timestamp());
        var kind = ActivityEntryKind.fromValue(entry.kind());
        var kindWord = switch (kind) {
            case MODEL_TEXT -> MessageCatalogue.format(locale, "plan.activity.kind.text", Map.of());
            case TOOL_CALL -> MessageCatalogue.format(locale, "plan.activity.kind.tool_call", Map.of());
            case FILES_CHANGED -> MessageCatalogue.format(locale, "plan.activity.kind.file_changed", Map.of());
            case QUESTIONS_ASKED -> MessageCatalogue.format(locale, "plan.activity.kind.question", Map.of());
            case LINK -> MessageCatalogue.format(locale, "plan.activity.kind.link", Map.of());
            case ANSWER_ACK -> MessageCatalogue.format(locale, "plan.activity.kind.answer_ack", Map.of());
            case MODEL_DIFFERS -> MessageCatalogue.format(locale, "plan.activity.kind.model_differs", Map.of());
        };
        var body = switch (kind) {
            case MODEL_TEXT -> safe(entry.content());
            case TOOL_CALL -> toolCall(locale, entry);
            case FILES_CHANGED -> String.join(", ", entry.files().stream()
                                .map(PlanViewFormatting::clean).toList());
            case QUESTIONS_ASKED -> asked(entry);
            case LINK -> linkEvent(locale, entry, sharedTitles);
            case ANSWER_ACK -> safe(entry.content());
            case MODEL_DIFFERS -> MessageCatalogue.format(locale, "plan.activity.model_differs",
                                Map.of("served", safe(entry.servedModel()), "launched", safe(entry.launchModel())));
        };
        var padding = " ".repeat(Math.max(1, KIND_COLUMN - TuiLayout.displayWidth(kindWord)));
        return INDENT + timestamp + KEY_SEPARATOR + PlanViewFormatting.clean(kindWord) + padding + body;
    }

    /**
     * Renders a link event as what the link does and the target's title, never the relation word
     * followed by the raw id. The id stands in for a target without a title, and tells two targets
     * of the same title apart in brackets.
     *
     * @param locale       the interface locale
     * @param entry        the link entry
     * @param sharedTitles titles two different targets share
     * @return the entry's body
     */
    private static String linkEvent(String locale, ActivityEntry entry, Set<String> sharedTitles) {
        var raw = safe(entry.toolTarget());
        var colon = raw.indexOf(':');
        var relation = colon > 0 ? raw.substring(0, colon) : raw;
        var targetId = colon >= 0 && colon + 1 < raw.length() ? raw.substring(colon + 1) : "";
        var key = "plan.activity.link." + relation;
        var action = MessageCatalogue.hasKey(locale, key)
                            ? MessageCatalogue.format(locale, key, Map.of())
                            : PlanViewFormatting.clean(relation);
        var title = safe(entry.targetTitle());
        if (title.isEmpty()) {
            title = PlanViewFormatting.clean(targetId);
        } else if (!targetId.isEmpty() && sharedTitles.contains(title)) {
            title = title + " [" + PlanViewFormatting.clean(targetId) + "]";
        }
        return title.isEmpty() ? action : action + " " + title;
    }

    private static String linkTargetId(ActivityEntry entry) {
        var raw = safe(entry.toolTarget());
        var colon = raw.indexOf(':');
        return colon >= 0 && colon + 1 < raw.length() ? raw.substring(colon + 1) : raw;
    }

    private static String toolCall(String locale, ActivityEntry entry) {
        var name = safe(entry.toolName());
        var target = safe(entry.toolTarget());
        var call = target.isEmpty() ? name : name + " " + target;
        if (!entry.toolFailed()) {
            return call;
        }
        var failed = MessageCatalogue.format(locale, "plan.activity.kind.tool_failed",
                            Map.of("size", safe(entry.size())));
        return call + INDENT + failed;
    }

    private static String asked(ActivityEntry entry) {
        var text = entry.content() != null && !entry.content().isBlank()
                            ? entry.content()
                            : String.join(Glyphs.SEP, entry.questions());
        return safe(text);
    }

    private static String safe(@Nullable String text) {
        return PlanViewFormatting.clean(text);
    }
}
