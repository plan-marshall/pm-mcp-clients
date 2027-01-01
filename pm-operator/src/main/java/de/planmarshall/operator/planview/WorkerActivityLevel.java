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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.ActivityEntry;
import de.planmarshall.api.process.TaskActivity;
import de.planmarshall.api.report.TokenFormat;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

/**
 * The live level of one worker at work: the task's head and the activity stream as plain text
 * ({@code doc/design/terminal-client/16-plan-view.adoc#activity}).
 *
 * <p>The entries are drawn by {@link ActivityLines}, as the scrollback draws them. Nothing of an
 * entry is markup or a terminal sequence: the harness writes untrusted text, so every text, tool
 * target, path, destination and id is stripped of control sequences before it becomes a row.
 */
public final class WorkerActivityLevel {

    /** The row id of the task's head. */
    public static final String SUBHEADER_ROW_ID = "activity:subheader";

    /** The row id of the off-track banner. */
    private static final String OFF_TRACK_ROW_ID = "activity:off_track";
    private static final String ENTRY_PREFIX = "activity:entry:";
    private static final int WRAP_MARGIN = 6;
    private static final int MIN_WRAP = 20;
    /** The cells of a line an entry cannot use: the cursor before it and the last column. */
    private static final int ROW_MARGIN = 3;

    private TaskActivity activity;
    private final String planId;
    private final String path;
    private String taskState;
    private final Clock clock;
    private final boolean ascii;
    /** The name of each entry the level holds, in the order of the entries; a name is given once. */
    private final List<Long> names = new ArrayList<>();
    private final Set<Long> openedEntries = new HashSet<>();
    private long nextName;

    /**
     * What identifies an entry across two reads: its content and its occurrence counted from the
     * journal's tail, so that a journal that gave up its oldest entries keeps the name of the
     * occurrence that survived, while two equal occurrences still have a name each.
     */
    private record EntryKey(ActivityEntry entry, int reverseOccurrence) {
    }

    /** What an entry of the live stream is to the list the level holds. */
    public enum Arrival {
        /** The entry was added below the last one. */
        ADDED,
        /** The list holds an entry of that position already; nothing changed. */
        KNOWN,
        /**
         * The entry's position lies more than one above the highest one held: entries between them
         * were lost, the entry was not added, and the activity is to be read again.
         */
        GAP
    }

    /**
     * @param planId   the plan id
     * @param path     the path to the step the task belongs to
     * @param activity the task's activity
     */
    public WorkerActivityLevel(String planId, String path, TaskActivity activity) {
        this(planId, path, activity, null, Clock.systemDefaultZone(), false);
    }

    /**
     * @param planId    the plan id
     * @param path      the path to the step the task belongs to ({@link PlanPath})
     * @param activity  the task's activity
     * @param taskState the leaf task's wire status, or {@code null} when the caller has none
     * @param clock     the clock whose zone the times of the entries are shown in
     * @param ascii     whether the screen writes the rows in the ASCII table, which takes more cells
     */
    public WorkerActivityLevel(String planId, String path, TaskActivity activity, @Nullable String taskState,
                        Clock clock, boolean ascii) {
        this.ascii = ascii;
        this.clock = Objects.requireNonNull(clock, "clock");
        this.planId = Objects.requireNonNull(planId, "planId");
        this.path = Objects.requireNonNull(path, "path");
        this.activity = Objects.requireNonNull(activity, "activity");
        this.taskState = taskState != null && !taskState.isBlank() ? taskState : "running";
        nameEntries(Map.of());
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

    /**
     * Takes an entry of the live stream.
     *
     * <p>The first read and the stream can deliver the same entry, which its position in the
     * journal tells; an entry without a position is never taken for one already held. A list that
     * holds no position yet has nothing to measure a jump against.
     *
     * @param entry the entry the stream delivered
     * @return what the entry is to the list
     */
    public Arrival offer(ActivityEntry entry) {
        Objects.requireNonNull(entry, "entry");
        if (isKnown(entry)) {
            return Arrival.KNOWN;
        }
        long highest = activity.entries().stream().mapToLong(ActivityEntry::seq).max().orElse(0L);
        if (highest > 0 && entry.seq() > highest + 1) {
            return Arrival.GAP;
        }
        add(entry);
        return Arrival.ADDED;
    }

    /**
     * Adds an entry below the last one unless the list holds its position, without measuring the
     * position: for the entry that showed a jump, after the activity was read again.
     *
     * @param entry the entry
     * @return {@code true} when the entry was added
     */
    public boolean append(ActivityEntry entry) {
        Objects.requireNonNull(entry, "entry");
        if (isKnown(entry)) {
            return false;
        }
        add(entry);
        return true;
    }

    private boolean isKnown(ActivityEntry entry) {
        return entry.seq() > 0 && activity.entries().stream().anyMatch(held -> held.seq() == entry.seq());
    }

    private void add(ActivityEntry entry) {
        var entries = new ArrayList<>(activity.entries());
        entries.add(entry);
        names.add(nextName++);
        this.activity = withEntries(activity, entries);
    }

    /** @return the name of each entry held, by what identifies the entry across two reads */
    private Map<EntryKey, Long> namesByKey() {
        var held = new HashMap<EntryKey, Long>();
        var entries = activity.entries();
        for (int index = 0; index < entries.size(); index++) {
            held.put(entryKey(entries, index), names.get(index));
        }
        return held;
    }

    /**
     * Names the entries the level holds now: an entry held before keeps its name, and a new one gets
     * a name no entry had. Entries without a position that are equal in every member are told apart by
     * their place from the end alone, so among those a name can pass to an equal one.
     *
     * @param held the names of the entries held before
     */
    private void nameEntries(Map<EntryKey, Long> held) {
        names.clear();
        var entries = activity.entries();
        for (int index = 0; index < entries.size(); index++) {
            var name = held.get(entryKey(entries, index));
            names.add(name != null ? name : nextName++);
        }
    }

    private static TaskActivity withEntries(TaskActivity activity, List<ActivityEntry> entries) {
        return new TaskActivity(activity.taskId(), activity.role(), activity.harness(), activity.model(),
                            activity.attempt(), activity.durationSeconds(), activity.tokensSoFar(), entries,
                            activity.offTrack(), activity.serverOnly(), activity.nextCursor(), activity.hasMore());
    }

    private void replaceActivity(TaskActivity fresh) {
        Objects.requireNonNull(fresh, "fresh");
        // A read can be answered before an entry the stream delivered meanwhile: an entry held whose
        // position lies above every position of the answer is not lost by the answer.
        // The answer of an empty journal has the highest position 0, below every held one. The
        // entries are put back as they stood: none of them is new, so no opened entry moves.
        var held = namesByKey();
        long answered = fresh.entries().stream().mapToLong(ActivityEntry::seq).max().orElse(0L);
        var newer = activity.entries().stream().filter(entry -> entry.seq() > answered).toList();
        if (newer.isEmpty()) {
            this.activity = fresh;
        } else {
            var entries = new ArrayList<>(fresh.entries());
            entries.addAll(newer);
            this.activity = withEntries(fresh, entries);
        }
        nameEntries(held);
        openedEntries.retainAll(names);
    }

    /**
     * @return the path of the plan view, on to the task
     */
    public String breadcrumb() {
        return path + PlanViewFormatting.PATH_SEPARATOR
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
     * Opens an activity entry so that its full text is drawn below the row; an entry is opened once and never
     * toggled closed. An entry its row shows whole opens nothing, and neither does a row that is no entry.
     *
     * @param rowId   the selected row
     * @param locale  the interface locale
     * @param columns the terminal's width in columns
     * @return {@code true} when the entry became open
     */
    public boolean openRow(@Nullable String rowId, String locale, int columns) {
        var name = nameOf(rowId);
        return name != null && opens(rowId, locale, columns) && openedEntries.add(name);
    }

    /**
     * Finds the entry the selection goes to when its own entry is gone after a new read.
     *
     * @param before the rows before the read, with the selected one
     * @param goneId the id of the selected row
     * @param after  the rows after the read
     * @return the id of the entry that stood nearest and is left, the later one of two as near; the
     *         oldest entry of the new read when none is left; {@code null} when there is no entry, or
     *         when the row was no entry or is still there
     */
    public static @Nullable String nearestEntryLeft(List<TuiRow> before, String goneId, List<TuiRow> after) {
        var left = after.stream().map(TuiRow::id).filter(WorkerActivityLevel::isEntryRowId).toList();
        if (!isEntryRowId(goneId) || left.contains(goneId) || left.isEmpty()) {
            return null;
        }
        var ids = before.stream().map(TuiRow::id).toList();
        int gone = ids.indexOf(goneId);
        for (int distance = 1; distance < ids.size(); distance++) {
            for (int index : new int[]{gone + distance, gone - distance}) {
                if (index >= 0 && index < ids.size() && left.contains(ids.get(index))) {
                    return ids.get(index);
                }
            }
        }
        return left.getFirst();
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
     * @param banner the off-track banner, which starts with the warning sign
     * @return the row with the sign in the attention role and its text in the default foreground
     *         (03-dialogues.adoc, colour roles: the colour is on the glyph)
     */
    private static TuiRow offTrackRow(String banner) {
        var sign = Glyphs.WARN + " ";
        if (!banner.startsWith(sign)) {
            return TuiRow.message(OFF_TRACK_ROW_ID, banner);
        }
        return TuiRow.message(OFF_TRACK_ROW_ID, List.of(TuiSegment.styled(sign, Style.Role.ATTENTION),
                            TuiSegment.plain(banner.substring(sign.length()))));
    }

    /**
     * @param locale  the interface locale
     * @param columns the terminal's width in columns
     * @return the head, the off-track banner, the gap, the server-only note, and the entries
     */
    public List<TuiRow> rows(String locale, int columns) {
        var rows = new ArrayList<TuiRow>();
        rows.add(TuiRow.heading(SUBHEADER_ROW_ID, List.of(TuiSegment.plain(head(locale))),
                            false, true));
        var offTrack = activity.offTrack();
        if (offTrack != null) {
            rows.add(offTrackRow(PlanViewFormatting.offTrack(locale, offTrack.signal(), offTrack.action(),
                                offTrack.value(), offTrack.threshold())));
        }
        long gap = ActivityPages.gap(activity);
        if (gap > 0) {
            rows.add(TuiRow.message("activity:gap", MessageCatalogue.format(locale, "plan.activity.gap",
                                Map.of("count", gap))));
        }
        if (activity.serverOnly()) {
            rows.add(TuiRow.message("activity:server_only",
                                MessageCatalogue.format(locale, "plan.activity.server_only", Map.of())));
        }
        var entries = activity.entries();
        var lines = ActivityLines.of(locale, clock, entries);
        if (lines.isEmpty()) {
            var emptyKey = isEndedTask() ? "plan.activity.empty_ended" : "plan.activity.empty";
            rows.add(TuiRow.message("activity:empty",
                                MessageCatalogue.format(locale, emptyKey, Map.of())));
        }
        for (var line : lines) {
            var text = line.text();
            var name = names.get(line.entryIndex());
            // Below the row stands what it says and nothing that makes it a row, so nobody takes it for
            // another entry.
            var details = openedEntries.contains(name) && !fits(text, columns) ? opened(line, columns) : null;
            rows.add(new TuiRow(ENTRY_PREFIX + name, List.of(TuiSegment.plain(text)), details,
                                false, false));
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

    /** What an entry says, under where its row says it; a narrow terminal leaves less room before it. */
    private String opened(ActivityLines.Line line, int columns) {
        int room = Math.max(MIN_WRAP, columns - WRAP_MARGIN);
        int before = TuiLayout.displayWidth(written(line.text())) - TuiLayout.displayWidth(written(line.says()));
        var indent = " ".repeat(Math.clamp((long) before - 2, 0, room - MIN_WRAP));
        return indent + String.join("\n" + indent, wrap(written(line.says()), room - indent.length()));
    }

    /** Whether the row of an entry already shows all of it. */
    private boolean fits(String text, int columns) {
        return TuiLayout.displayWidth(written(text)) <= columns - ROW_MARGIN;
    }

    private String written(String text) {
        return ascii ? Glyphs.ascii(text) : text;
    }

    /**
     * @param rowId   the selected row, or {@code null}
     * @param locale  the interface locale
     * @param columns the terminal's width in columns
     * @return whether the row is an entry that holds more than its row shows and is not open yet
     */
    public boolean opens(@Nullable String rowId, String locale, int columns) {
        var name = nameOf(rowId);
        return name != null && names.contains(name) && !openedEntries.contains(name)
                            && ActivityLines.of(locale, clock, activity.entries()).stream()
                            .filter(line -> names.get(line.entryIndex()).equals(name))
                            .anyMatch(line -> !fits(line.text(), columns));
    }

    private static @Nullable Long nameOf(@Nullable String rowId) {
        if (rowId == null || !isEntryRowId(rowId)) {
            return null;
        }
        try {
            return Long.valueOf(rowId.substring(ENTRY_PREFIX.length()));
        } catch (NumberFormatException _) {
            return null;
        }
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
     * @return the row a live update should keep at the bottom
     */
    public String lastRowId() {
        var rows = rows("en");
        return rows.isEmpty() ? SUBHEADER_ROW_ID : rows.getLast().id();
    }

    /**
     * @return whether the task has ended, so an empty journal says no activity was recorded rather
     *         than that none is recorded yet
     */
    private boolean isEndedTask() {
        return switch (taskState.toLowerCase(Locale.ROOT)) {
            case "done", "submitted", "failed", "cancelled", "ended" -> true;
            default -> false;
        };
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
}
