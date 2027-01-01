/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.overview;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.identity.IdentityMark;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.EndedWorkItem;
import de.planmarshall.api.overview.EndedWorkPage;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.operator.LoadRefusal;
import de.planmarshall.operator.planview.PlanViewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiLink;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

/**
 * The overview root level: the four bands Needs you, Runs now, Waits and Ended today
 * ({@code doc/design/terminal-client/15-overview.adoc#full-screen-layout}).
 *
 * @param projects        the list of project summaries
 * @param needsOperator   the page of items needing operator attention, or {@code null}
 * @param projectsRefusal the refusal of the projects read, or {@code null} when it succeeded
 * @param needsRefusal    the refusal of the needs read, or {@code null} when it succeeded
 * @param details         the project details the running and paused plans come from
 * @param endedPages      the first ended-work pages the ended-today band comes from
 * @param ascii           whether the view is drawn with the ASCII glyphs, in which a message can take more lines
 */
public record ProjectsOverviewLevel(List<ProjectSummary> projects, @Nullable NeedsOperatorPage needsOperator,
@Nullable LoadRefusal projectsRefusal, @Nullable LoadRefusal needsRefusal,
List<ProjectDetailResponse> details, List<EndedWorkPage> endedPages, boolean ascii) {

    /** Legacy group header row ID kept for callers that name the needs band. */
    public static final String GROUP_NEEDS_YOU_ID = "__group_needs_you__";

    /** Row ID prefix for items in the Needs you band. */
    public static final String NEEDS_ITEM_PREFIX = "needs:";

    /** Row ID prefix of a band heading. */
    public static final String BAND_PREFIX = "__band:";

    /** Row ID prefix of a band's {@code N more} row. */
    public static final String MORE_PREFIX = "__more:";

    /** Row ID prefix of a group's sub-heading from 120 columns. */
    public static final String SUBHEAD_PREFIX = "__subhead:";

    /** Row ID prefix of a folded group row below 120 columns. */
    public static final String GROUP_PREFIX = "group:";

    /** Row ID prefix of an ended-today row. */
    public static final String ENDED_PREFIX = "ended:";

    /** The identifier of the needs band. */
    public static final String BAND_NEEDS = "needs";
    /** The identifier of the runs-now band. */
    public static final String BAND_RUNS = "runs";
    /** The identifier of the waits band. */
    public static final String BAND_WAITS = "waits";
    /** The identifier of the ended-today band. */
    public static final String BAND_ENDED = "ended";

    /** Empty project list row ID. */
    public static final String EMPTY_ROW_ID = "__empty__";

    private static final String PROJECTS_WORD = "projects";
    private static final String RUNNING = "running";
    private static final String PAUSING = "pausing";
    private static final String PAUSED = "paused";
    private static final String WAITING_FOR_YOU = "waiting_for_you";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);

    /** The cells of the age at the end of a row of what waits. */
    private static final int GROUP_AGE_COLUMNS = 6;

    /**
     * Compact constructor guaranteeing immutable non-null lists.
     */
    public ProjectsOverviewLevel {
        projects = List.copyOf(Objects.requireNonNull(projects, PROJECTS_WORD));
        details = details == null ? List.of() : List.copyOf(details);
        endedPages = endedPages == null ? List.of() : List.copyOf(endedPages);
    }

    /**
     * Convenience constructor without needs-operator page, details and refusals.
     *
     * @param projects the list of project summaries
     */
    public ProjectsOverviewLevel(List<ProjectSummary> projects) {
        this(projects, null, null, null, List.of(), List.of(), false);
    }

    /**
     * Convenience constructor without refusals, details or ended pages.
     *
     * @param projects      the list of project summaries
     * @param needsOperator the page of items needing operator attention, or {@code null}
     */
    public ProjectsOverviewLevel(List<ProjectSummary> projects, @Nullable NeedsOperatorPage needsOperator) {
        this(projects, needsOperator, null, null, List.of(), List.of(), false);
    }

    /**
     * Convenience constructor without refusals.
     *
     * @param projects      the list of project summaries
     * @param needsOperator the page of items needing operator attention, or {@code null}
     * @param details       the project details
     * @param endedPages    the ended-work pages
     */
    public ProjectsOverviewLevel(List<ProjectSummary> projects, @Nullable NeedsOperatorPage needsOperator,
                        List<ProjectDetailResponse> details, List<EndedWorkPage> endedPages) {
        this(projects, needsOperator, null, null, details, endedPages, false);
    }

    /**
     * Convenience constructor for a view drawn with the Unicode glyphs.
     *
     * @param projects        the list of project summaries
     * @param needsOperator   the page of items needing operator attention, or {@code null}
     * @param projectsRefusal the refusal of the projects, or {@code null}
     * @param needsRefusal    the refusal of the needs, or {@code null}
     * @param details         the project details
     * @param endedPages      the ended-work pages
     */
    public ProjectsOverviewLevel(List<ProjectSummary> projects, @Nullable NeedsOperatorPage needsOperator,
                        @Nullable LoadRefusal projectsRefusal, @Nullable LoadRefusal needsRefusal,
                        List<ProjectDetailResponse> details, List<EndedWorkPage> endedPages) {
        this(projects, needsOperator, projectsRefusal, needsRefusal, details, endedPages, false);
    }

    /**
     * Creates the {@link TuiLevel} representation for the overview root.
     *
     * @param locale the target locale
     * @return the root overview level
     */
    public static TuiLevel level(String locale) {
        var title = MessageCatalogue.format(locale, "operator.overview.title", Map.of());
        return TuiLevel.root(TuiLevel.Kind.OVERVIEW, title);
    }

    /**
     * @param kind a needs-operator kind
     * @return the group that holds the kind
     */
    public static OverviewGroup groupOf(NeedsOperatorKind kind) {
        return OverviewGroup.of(kind);
    }

    /**
     * @param band one of {@link #BAND_NEEDS}, {@link #BAND_RUNS}, {@link #BAND_WAITS} or
     *             {@link #BAND_ENDED}
     * @return the heading row's id
     */
    public static String bandRowId(String band) {
        return BAND_PREFIX + band + "__";
    }

    /**
     * @param band a band identifier
     * @return the id of the band's {@code N more} row
     */
    public static String moreRowId(String band) {
        return MORE_PREFIX + band + "__";
    }

    /**
     * @param id a row id that may be a {@code N more} row
     * @return the band identifier, or {@code null} when the row is no {@code N more} row
     */
    public static @Nullable String bandOfMoreRow(@Nullable String id) {
        if (id == null || !id.startsWith(MORE_PREFIX)) {
            return null;
        }
        var band = id.substring(MORE_PREFIX.length());
        return band.endsWith("__") ? band.substring(0, band.length() - 2) : band;
    }

    /**
     * @param rowId a row id that may be a band heading
     * @return the band identifier, or {@code null} when the row is no band heading
     */
    public static @Nullable String bandOfRowId(@Nullable String rowId) {
        if (rowId == null || !rowId.startsWith(BAND_PREFIX) || !rowId.endsWith("__")) {
            return null;
        }
        return rowId.substring(BAND_PREFIX.length(), rowId.length() - 2);
    }

    /**
     * @param number the displayed need number, from 1
     * @return the numbered need in the stable group order, or {@code null} when there is none
     */
    public @Nullable NeedsOperatorItem needsItemByNumber(int number) {
        if (needsOperator == null || number < 1) {
            return null;
        }
        int index = 1;
        var grouped = NeedsBand.groupItems(needsOperator.items());
        for (var group : OverviewGroup.ordered()) {
            for (var item : grouped.get(group)) {
                if (index++ == number) {
                    return item;
                }
            }
        }
        return null;
    }

    /**
     * @param number the displayed group number, from 1
     * @return the non-empty group at that stable number, or {@code null} when there is none
     */
    public @Nullable OverviewGroup groupAtNumber(int number) {
        if (needsOperator == null || number < 1) {
            return null;
        }
        int index = 1;
        var grouped = NeedsBand.groupItems(needsOperator.items());
        for (var group : OverviewGroup.ordered()) {
            if (!grouped.get(group).isEmpty() && index++ == number) {
                return group;
            }
        }
        return null;
    }

    /**
     * @param group a group
     * @return the folded group row's id
     */
    public static String groupRowId(OverviewGroup group) {
        return GROUP_PREFIX + group.id();
    }

    /**
     * @param rowId a row id
     * @return the group of a folded group row, or {@code null} when the row is none
     */
    public static @Nullable OverviewGroup groupOfRowId(@Nullable String rowId) {
        if (rowId == null || !rowId.startsWith(GROUP_PREFIX)) {
            return null;
        }
        var id = rowId.substring(GROUP_PREFIX.length());
        for (var group : OverviewGroup.values()) {
            if (group.id().equals(id)) {
                return group;
            }
        }
        return null;
    }

    /**
     * @param rowId a row id
     * @return {@code true} when the row is a band heading or a group sub-heading
     */
    public static boolean isHeading(@Nullable String rowId) {
        return rowId != null && (rowId.startsWith(BAND_PREFIX) || rowId.startsWith(SUBHEAD_PREFIX));
    }

    /**
     * Builds the visible rows for the default wide terminal.
     *
     * @param locale the target locale
     * @param clock  the reference clock
     * @return the rows
     */
    public List<TuiRow> rows(String locale, Clock clock) {
        return rows(locale, clock, 120, 40, Set.of());
    }

    /**
     * @return whether two refused reads say the same, as when the runtime answers neither: the level
     *         then says it once ({@code 15-overview.adoc}, a view opened without a runtime)
     */
    private static boolean saysTheSame(LoadRefusal refusal, @Nullable LoadRefusal other) {
        return other != null && refusal.title().equals(other.title()) && refusal.cause().equals(other.cause())
                            && refusal.fix().equals(other.fix());
    }

    /**
     * Builds the visible rows for a terminal of the given size and the unfolded groups.
     *
     * @param locale   the target locale
     * @param clock    the reference clock
     * @param columns  the terminal width
     * @param height   the terminal height
     * @param unfolded the groups unfolded below 120 columns
     * @return the rows
     */
    public List<TuiRow> rows(String locale, Clock clock, int columns, int height,
                        Set<OverviewGroup> unfolded) {
        return rows(locale, clock, columns, height, unfolded, null);
    }

    /**
     * Builds the visible rows for a terminal of the given size, the unfolded groups and a filter.
     * A filter matches every need and plan of the view, also those a band would cut behind
     * {@code N more} or a folded group ({@code CR2-003}).
     *
     * @param locale   the target locale
     * @param clock    the reference clock
     * @param columns  the terminal width
     * @param height   the terminal height
     * @param unfolded the groups unfolded below 120 columns
     * @param filter   the filter text, or {@code null} or blank for none
     * @return the rows
     */
    public List<TuiRow> rows(String locale, Clock clock, int columns, int height,
                        Set<OverviewGroup> unfolded, @Nullable String filter) {
        if (filter != null && !filter.isBlank()) {
            return filteredRows(locale, clock, columns, filter);
        }
        var rows = new ArrayList<TuiRow>();
        if (projectsRefusal != null) {
            rows.addAll(projectsRefusal.rows());
        }
        if (needsRefusal != null && !saysTheSame(needsRefusal, projectsRefusal)) {
            rows.addAll(needsRefusal.rows());
        }
        var bands = new ArrayList<Band>();
        if (needsOperator != null && !needsOperator.items().isEmpty()) {
            var needs = NeedsBand.build(this, locale, clock, columns, unfolded);
            bands.add(new Band(BAND_NEEDS, Glyphs.NEEDS, Style.Role.ATTENTION, "operator.overview.band.needs",
                                needsOperator.total(), needs, needsPerRow(needsOperator.items(), columns, unfolded)));
        }
        var running = runningPlans(locale, clock);
        if (!running.isEmpty()) {
            bands.add(new Band(BAND_RUNS, Glyphs.RUNNING, Style.Role.RUNNING, "operator.overview.band.runs",
                                running.size(), running, Map.of()));
        }
        var paused = pausedPlans(locale, clock);
        if (!paused.isEmpty()) {
            bands.add(new Band(BAND_WAITS, Glyphs.PAUSED, Style.Role.ATTENTION,
                                "operator.overview.band.waits", paused.size(), paused, Map.of()));
        }
        var ended = endedToday(locale, clock);
        if (!ended.isEmpty()) {
            bands.add(new Band(BAND_ENDED, Glyphs.CHECK, Style.Role.DONE, "operator.overview.band.ended",
                                ended.size(), ended, Map.of()));
        }
        if (bands.isEmpty()) {
            if (!rows.isEmpty()) {
                return rows;
            }
            if (projectsRefusal == null) {
                return emptyRows(locale);
            }
            return rows;
        }
        rows.addAll(layoutBands(bands, locale, columns, height - TuiLayout.messageLineCount(rows, columns, ascii)));
        return rows;
    }

    /**
     * The rows a filter shows: every matching row of every band, under its heading and group name.
     *
     * @param locale  the target locale
     * @param clock   the reference clock
     * @param columns the terminal width
     * @param filter  the filter text
     * @return the matching rows with their headings
     */
    private List<TuiRow> filteredRows(String locale, Clock clock, int columns, String filter) {
        var needle = filter.strip().toLowerCase(Locale.ROOT);
        var rows = new ArrayList<TuiRow>();
        addFilteredNeeds(rows, needle, locale, clock, columns);
        addFilteredBand(rows, BAND_RUNS, Glyphs.RUNNING, Style.Role.RUNNING,
                            filterRows(runningPlans(locale, clock), needle), locale);
        addFilteredBand(rows, BAND_WAITS, Glyphs.PAUSED, Style.Role.ATTENTION,
                            filterRows(pausedPlans(locale, clock), needle), locale);
        addFilteredBand(rows, BAND_ENDED, Glyphs.CHECK, Style.Role.DONE,
                            filterRows(endedToday(locale, clock), needle), locale);
        return rows;
    }

    private void addFilteredNeeds(List<TuiRow> rows, String needle, String locale, Clock clock, int columns) {
        if (needsOperator == null || needsOperator.items().isEmpty()) {
            return;
        }
        var grouped = NeedsBand.groupItems(needsOperator.items());
        var numbers = NeedsBand.numbers(grouped);
        var sharedIds = OverviewFormatting.sharedDecisionIds(needsOperator.items());
        var matching = new ArrayList<TuiRow>();
        for (var group : OverviewGroup.ordered()) {
            var groupRows = new ArrayList<TuiRow>();
            for (var item : grouped.get(group)) {
                var number = columns >= 120 ? numbers.get(rowIdOf(item)) : null;
                groupRows.add(NeedsBand.needRow(item, number, sharedIds, locale, clock));
            }
            var found = filterRows(groupRows, needle);
            if (!found.isEmpty()) {
                // A heading at every width: the row of a folded group would have to match itself (CR2-059).
                matching.add(NeedsBand.groupHeading(group, found.size(), locale));
                matching.addAll(found);
            }
        }
        if (!matching.isEmpty()) {
            rows.add(bandHeading(new Band(BAND_NEEDS, Glyphs.NEEDS, Style.Role.ATTENTION,
                                "operator.overview.band.needs", needsOperator.total(), List.of(), Map.of()), locale));
            rows.addAll(matching);
        }
    }

    private void addFilteredBand(List<TuiRow> rows, String band, String glyph, Style.Role role,
                        List<TuiRow> matching, String locale) {
        if (!matching.isEmpty()) {
            rows.add(bandHeading(new Band(band, glyph, role, "operator.overview.band." + band, matching.size(),
                                List.of(), Map.of()), locale));
            rows.addAll(matching);
        }
    }

    private static List<TuiRow> filterRows(List<TuiRow> rows, String needle) {
        return rows.stream().filter(row -> row.searchable().toLowerCase(Locale.ROOT).contains(needle)).toList();
    }

    /**
     * The empty overview: two message rows, and without an enrolled project the command that enrols
     * one ({@code CR2-075}, {@code CR2-082}).
     *
     * @param locale the target locale
     * @return the message rows
     */
    private List<TuiRow> emptyRows(String locale) {
        long enrolled = projects.stream().filter(project -> !project.released()).count();
        if (enrolled == 0) {
            return List.of(
                                TuiRow.message(EMPTY_ROW_ID, MessageCatalogue.format(locale,
                                                    "operator.overview.empty.no_projects", Map.of())),
                                TuiRow.message(EMPTY_ROW_ID + ".fix", MessageCatalogue.format(locale,
                                                    "operator.overview.empty.no_projects.fix", Map.of())));
        }
        var emptyText = MessageCatalogue.format(locale, "operator.overview.empty", Map.of());
        var fixText = MessageCatalogue.format(locale, "operator.overview.empty.fix",
                            Map.of("command", "plan add --project <name>",
                                                PROJECTS_WORD, PROJECTS_WORD,
                                                "count", enrolled));
        return List.of(TuiRow.message(EMPTY_ROW_ID, emptyText), TuiRow.message(EMPTY_ROW_ID + ".fix", fixText));
    }

    /**
     * Builds every row of one band for its full-screen list level.
     *
     * @param band   the band identifier
     * @param locale the target locale
     * @param clock  the reference clock
     * @return the band's rows, without a heading or overflow row
     */
    public List<TuiRow> bandRows(@Nullable String band, String locale, Clock clock) {
        if (band == null) {
            return List.of();
        }
        return switch (band) {
            case BAND_NEEDS -> needsOperator == null ? List.of()
                                : NeedsBand.buildAll(this, locale, clock);
            case BAND_RUNS -> runningPlans(locale, clock);
            case BAND_WAITS -> pausedPlans(locale, clock);
            case BAND_ENDED -> endedToday(locale, clock);
            default -> List.of();
        };
    }

    /**
     * @param group a need group
     * @return the oldest item of that group, or {@code null} when the group is empty
     */
    public @Nullable NeedsOperatorItem oldestItem(OverviewGroup group) {
        if (needsOperator == null) {
            return null;
        }
        var items = new ArrayList<NeedsOperatorItem>();
        for (var item : needsOperator.items()) {
            if (OverviewGroup.of(item.kind()) == group) {
                items.add(item);
            }
        }
        return items.isEmpty() ? null : NeedsBand.oldest(items);
    }

    /**
     * @param band   a band identifier
     * @param locale the target locale
     * @return the localized name of the band
     */
    public static String bandName(String band, String locale) {
        return MessageCatalogue.format(locale, "operator.overview.band." + band, Map.of());
    }

    /**
     * @param needsPerRow the needs a row stands for, by the row's id; empty for a band whose rows are its items
     */
    private record Band(String id, String glyph, Style.Role glyphRole, String nameKey, int count,
    List<TuiRow> rows, Map<String, Integer> needsPerRow) {
    }

    /**
     * @param items    the needs
     * @param columns  the terminal width
     * @param unfolded the groups unfolded below 120 columns
     * @return the needs each row of the band stands for: one for a need, all of its group for the row of a
     *         folded group; a heading and the row of an unfolded group stand for none
     */
    private static Map<String, Integer> needsPerRow(List<NeedsOperatorItem> items, int columns,
                        Set<OverviewGroup> unfolded) {
        var needs = new HashMap<String, Integer>();
        for (var entry : NeedsBand.groupItems(items).entrySet()) {
            if (columns >= 120 || unfolded.contains(entry.getKey())) {
                entry.getValue().forEach(item -> needs.put(rowIdOf(item), 1));
            } else {
                needs.put(groupRowId(entry.getKey()), entry.getValue().size());
            }
        }
        return needs;
    }

    private List<TuiRow> layoutBands(List<Band> bands, String locale, int columns, int height) {
        int bodyHeight = Math.max(4, height - 4);
        int[] limits = bandLimits(bands, bodyHeight, columns);
        var result = new ArrayList<TuiRow>();
        for (int index = 0; index < bands.size(); index++) {
            var band = bands.get(index);
            if (limits[index] <= 0) {
                result.add(foldedBand(band, locale));
                continue;
            }
            result.add(bandHeading(band, locale));
            var shown = visibleRows(band, limits[index]);
            result.addAll(shown);
            int hidden = hiddenCount(band, shown);
            if (hidden > 0) {
                result.add(moreRow(band, locale, hidden));
            }
        }
        return result;
    }

    /**
     * Chooses the rows of one band that fit into its limit. The needs band keeps its headings and
     * group rows and cuts need rows first ({@code CR2-061}, {@code CR2-065}).
     *
     * @param band  the band
     * @param limit the rows the band may show
     * @return the rows shown
     */
    private static List<TuiRow> visibleRows(Band band, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        var rows = band.rows();
        if (rows.size() <= limit) {
            return rows;
        }
        if (!BAND_NEEDS.equals(band.id())) {
            return rows.subList(0, limit);
        }
        var named = rows.stream().filter(row -> !row.id().startsWith(NEEDS_ITEM_PREFIX)).toList();
        if (named.size() >= limit) {
            // Group rows stand for their needs, so an unfolded group hides no other. Below the subheadings of a
            // wide view nothing would stand for the needs: there the first rows stay as they are.
            return (rows.getFirst().id().startsWith(GROUP_PREFIX) ? named : rows).subList(0, limit);
        }
        int keepNeeds = limit - named.size();
        int needIndex = 0;
        var kept = new ArrayList<TuiRow>(limit);
        for (var row : rows) {
            if (row.id().startsWith(NEEDS_ITEM_PREFIX)) {
                if (needIndex++ < keepNeeds) {
                    kept.add(row);
                }
            } else {
                kept.add(row);
            }
        }
        return kept;
    }

    /**
     * @param bands      the bands
     * @param bodyHeight the lines of the view
     * @param columns    the terminal width
     * @return the rows each band may show; a band without any is folded to its heading
     */
    private static int[] bandLimits(List<Band> bands, int bodyHeight, int columns) {
        var limits = new int[bands.size()];
        for (int index = 0; index < limits.length; index++) {
            limits[index] = Math.min(bands.get(index).rows().size(), 3);
        }
        // The needs are the first band where there are any.
        if (columns < 120 && BAND_NEEDS.equals(bands.getFirst().id()) && totalLines(bands, limits) > bodyHeight) {
            limits[0] = 0;
        }
        for (int budget = 2; budget >= 1 && totalLines(bands, limits) > bodyHeight; budget--) {
            capLimits(limits, budget);
        }
        for (int index = limits.length - 1; index >= 0 && totalLines(bands, limits) > bodyHeight; index--) {
            limits[index] = 0;
        }
        fillWithCutRows(bands, limits, bodyHeight);
        return limits;
    }

    /**
     * Gives the rows that are left over to the bands that are cut ({@code CR2-061}): first to the needs, which
     * wait for the operator, then one by one to the others.
     *
     * @param bands      the bands
     * @param limits     the rows each band may show
     * @param bodyHeight the lines of the view
     */
    private static void fillWithCutRows(List<Band> bands, int[] limits, int bodyHeight) {
        if (BAND_NEEDS.equals(bands.getFirst().id())) {
            while (grows(bands, limits, 0, bodyHeight)) {
                // one row more for the needs
            }
        }
        boolean grew = true;
        while (grew) {
            grew = false;
            for (int index = 0; index < limits.length; index++) {
                grew |= grows(bands, limits, index, bodyHeight);
            }
        }
    }

    private static boolean grows(List<Band> bands, int[] limits, int index, int bodyHeight) {
        if (limits[index] >= bands.get(index).rows().size()) {
            return false;
        }
        limits[index]++;
        if (totalLines(bands, limits) <= bodyHeight) {
            return true;
        }
        limits[index]--;
        return false;
    }

    private static void capLimits(int[] limits, int budget) {
        for (int index = 0; index < limits.length; index++) {
            if (limits[index] > budget) {
                limits[index] = budget;
            }
        }
    }

    private static int totalLines(List<Band> bands, int[] limits) {
        int total = 0;
        for (int index = 0; index < bands.size(); index++) {
            total++;
            if (limits[index] <= 0) {
                continue;
            }
            var shown = visibleRows(bands.get(index), limits[index]);
            total += shown.size();
            if (hiddenCount(bands.get(index), shown) > 0) {
                total++;
            }
        }
        return total;
    }

    private static int hiddenCount(Band band, List<TuiRow> shown) {
        if (!band.needsPerRow().isEmpty()) {
            var left = new HashMap<>(band.needsPerRow());
            shown.forEach(row -> left.remove(row.id()));
            return left.values().stream().mapToInt(Integer::intValue).sum();
        }
        return band.rows().size() - shown.size();
    }

    private TuiRow bandHeading(Band band, String locale) {
        return TuiRow.heading(bandRowId(band.id()), headingSegments(band, locale), true, false);
    }

    /**
     * @param band   a band none of whose rows fits
     * @param locale the target locale
     * @return its heading as a row the arrows reach and {@code Enter} opens, because nothing below it leads there
     */
    private static TuiRow foldedBand(Band band, String locale) {
        return new TuiRow(bandRowId(band.id()), headingSegments(band, locale), null, false, true);
    }

    private static List<TuiSegment> headingSegments(Band band, String locale) {
        var name = MessageCatalogue.format(locale, band.nameKey(), Map.of());
        return List.of(TuiSegment.styled(band.glyph() + " ", band.glyphRole()),
                            TuiSegment.styled(name, Style.Role.PLACE), TuiSegment.plain(" " + band.count()));
    }

    private TuiRow moreRow(Band band, String locale, int count) {
        var line = MessageCatalogue.format(locale, "operator.overview.band.more", Map.of("count", count));
        return new TuiRow(moreRowId(band.id()), List.of(TuiSegment.plain(line)), null, false, true);
    }

    private record PlannedRow(ActivePlanSummary plan, @Nullable IdentityMark mark) {
    }

    /**
     * Every plan of the details, the plans inside an epic included ({@code CR2-073}); a plan twice
     * (flat and inside its epic) is shown once.
     *
     * @return the plans, in the runtime's order
     */
    private List<PlannedRow> allPlans() {
        var full = new LinkedHashMap<String, ActivePlanSummary>();
        for (var detail : details) {
            for (var plan : detail.plans()) {
                full.putIfAbsent(plan.planId(), plan);
            }
        }
        var all = new LinkedHashMap<String, PlannedRow>();
        for (var detail : details) {
            Stream.concat(detail.plans().stream(), detail.epics().stream().flatMap(epic -> epic.plans().stream()))
                                .forEach(plan -> all.putIfAbsent(plan.planId(), new PlannedRow(
                                                    full.getOrDefault(plan.planId(), plan), detail.mark())));
        }
        return List.copyOf(all.values());
    }

    private List<TuiRow> runningPlans(String locale, Clock clock) {
        var rows = new ArrayList<TuiRow>();
        for (var entry : allPlans()) {
            if (isRunningPlan(entry.plan())) {
                rows.add(runningPlanRow(entry.plan(), entry.mark(), locale, clock));
            }
        }
        return rows;
    }

    private static boolean isRunningPlan(ActivePlanSummary plan) {
        var state = plan.phaseState();
        return RUNNING.equalsIgnoreCase(state) || PAUSING.equalsIgnoreCase(state);
    }

    private static TuiRow runningPlanRow(ActivePlanSummary plan, @Nullable IdentityMark projectMark, String locale,
                        Clock clock) {
        var facts = new ArrayList<String>();
        var offTrack = "";
        if (plan.offTrackSignal() != null && !plan.offTrackSignal().isBlank()) {
            // It is the fact that asks for a look: it stands first and is never cut.
            offTrack = MessageCatalogue.format(locale, "overview.plan.off_track",
                                Map.of("signal", PlanViewFormatting.signal(locale, plan.offTrackSignal())));
            facts.add(offTrack);
        }
        var progress = OverviewFormatting.clean(plan.currentPhase());
        if (plan.tasksTotal() > 0) {
            progress += " " + plan.tasksDone() + "/" + plan.tasksTotal();
        }
        if (!progress.isBlank()) {
            facts.add(progress);
        }
        var duration = Display.duration(locale, plan.runningSince(), clock);
        if (!duration.isBlank()) {
            facts.add(duration);
        }
        return TuiRow.laidOut(plan.planId(),
                            RowLayout.builder()
                                                .title(OverviewFormatting.marked(projectMark,
                                                                    OverviewFormatting.clean(plan.title())))
                                                .factsLedBy(offTrack, String.join(Glyphs.SEP, facts))
                                                .build(),
                            null, false, true);
    }

    private boolean isWaitingPlan(ActivePlanSummary plan) {
        return PAUSED.equalsIgnoreCase(plan.phaseState())
                            || WAITING_FOR_YOU.equalsIgnoreCase(plan.phaseState()) && !inNeedsList(plan.planId());
    }

    /**
     * @return the plans of the band <em>Runs now</em>
     */
    int runsCount() {
        return (int) allPlans().stream().filter(entry -> isRunningPlan(entry.plan())).count();
    }

    /**
     * @return the plans of the band <em>Waits</em>
     */
    int waitsCount() {
        return (int) allPlans().stream().filter(entry -> isWaitingPlan(entry.plan())).count();
    }

    private List<TuiRow> pausedPlans(String locale, Clock clock) {
        var rows = new ArrayList<TuiRow>();
        for (var entry : allPlans()) {
            var plan = entry.plan();
            if (PAUSED.equalsIgnoreCase(plan.phaseState())) {
                var reason = pausedReason(plan, locale);
                var text = MessageCatalogue.format(locale, "operator.overview.paused_at",
                                    Map.of("phase", OverviewFormatting.clean(plan.currentPhase()),
                                                        "reason", reason));
                rows.add(TuiRow.laidOut(plan.planId(),
                                    RowLayout.builder()
                                                        .title(OverviewFormatting.marked(entry.mark(),
                                                                            OverviewFormatting.clean(plan.title())))
                                                        .facts(text)
                                                        .build(),
                                    null, false, true));
            } else if (isWaitingPlan(plan)) {
                // A plan that waits for the operator and is in no item of the list still has a band (CR2-215).
                var text = OverviewFormatting.stateGlyph(plan.phaseState()) + " "
                                    + OverviewFormatting.formatPhaseState(locale, plan.phaseState(),
                                    plan.pausingPoint());
                var duration = Display.duration(locale, plan.runningSince(), clock);
                if (!duration.isBlank()) {
                    text += Glyphs.SEP + duration;
                }
                rows.add(TuiRow.laidOut(plan.planId(),
                                    RowLayout.builder()
                                                        .title(OverviewFormatting.marked(entry.mark(),
                                                                            OverviewFormatting.clean(plan.title())))
                                                        .facts(text)
                                                        .build(),
                                    null, false, true));
            }
        }
        return rows;
    }

    private boolean inNeedsList(String planId) {
        if (needsOperator == null) {
            return false;
        }
        for (var item : needsOperator.items()) {
            if (item.plan() != null && planId.equals(item.plan().id())) {
                return true;
            }
        }
        return false;
    }

    private static String pausedReason(ActivePlanSummary plan, String locale) {
        var kind = plan.needsOperatorKind();
        if (kind != null && !kind.isBlank() && !PAUSED.equalsIgnoreCase(kind)) {
            var parsed = NeedsOperatorKind.fromValue(kind);
            if (parsed != null) {
                return OverviewFormatting.formatNeedsItemKind(parsed, locale);
            }
            return OverviewFormatting.clean(kind);
        }
        return MessageCatalogue.format(locale, "overview.state.paused", Map.of());
    }

    private List<TuiRow> endedToday(String locale, Clock clock) {
        var rows = new ArrayList<TuiRow>();
        var today = LocalDate.ofInstant(clock.instant(), clock.getZone());
        var zone = clock.getZone();
        for (var page : endedPages) {
            for (var item : page.items()) {
                if (isTodayEndedPlan(item, today, zone)) {
                    rows.add(endedRow(item, page.mark(), locale, clock));
                }
            }
        }
        return rows;
    }

    private static boolean isTodayEndedPlan(EndedWorkItem item, LocalDate today, ZoneId zone) {
        return "plan".equalsIgnoreCase(item.kind())
                            && today.equals(LocalDate.ofInstant(item.endedAt(), zone));
    }

    private static TuiRow endedRow(EndedWorkItem item, @Nullable IdentityMark projectMark, String locale,
                        Clock clock) {
        var time = TIME.format(item.endedAt().atZone(clock.getZone()));
        var shipped = isShipped(item.outcome());
        var status = MessageCatalogue.format(locale,
                            shipped ? "operator.overview.ended.shipped" : "operator.overview.ended.failed",
                            Map.of("time", time));
        if (shipped && item.pullRequestNumber() != null) {
            status += " #" + item.pullRequestNumber();
        }
        return TuiRow.laidOut(ENDED_PREFIX + item.id(),
                            RowLayout.builder()
                                                .title(OverviewFormatting.marked(projectMark,
                                                                    OverviewFormatting.clean(item.title())))
                                                .facts(status)
                                                .build(),
                            null, false, true).linked(TuiLink.of("#" + item.pullRequestNumber(), item.pullRequestUrl()));
    }

    private static boolean isShipped(@Nullable String outcome) {
        if (outcome == null) {
            return false;
        }
        return switch (outcome.toLowerCase(Locale.ROOT)) {
            case "merged", "completed", "shipped" -> true;
            default -> false;
        };
    }

    /**
     * Finds the {@link NeedsOperatorItem} corresponding to a given row ID.
     *
     * @param rowId the row ID
     * @return the needs item, or {@code null} if unmatched
     */
    public @Nullable NeedsOperatorItem needsItemOf(@Nullable String rowId) {
        if (needsOperator == null || rowId == null || !rowId.startsWith(NEEDS_ITEM_PREFIX)) {
            return null;
        }
        for (var item : needsOperator.items()) {
            if (rowIdOf(item).equals(rowId)) {
                return item;
            }
        }
        return null;
    }

    /**
     * The row ID of one item: its own identity, never its position.
     *
     * @param item the item
     * @return the row ID
     */
    public static String rowIdOf(NeedsOperatorItem item) {
        var id = new StringBuilder(NEEDS_ITEM_PREFIX).append(item.kind().value());
        if (item.link() != null && !item.link().isBlank()) {
            id.append('|').append(item.link());
        }
        if (item.project() != null) {
            id.append("@project:").append(item.project().id());
        }
        if (item.epic() != null) {
            id.append("@epic:").append(item.epic().id());
        }
        if (item.plan() != null) {
            id.append("@plan:").append(item.plan().id());
        }
        if (item.since() != null) {
            id.append("@since:").append(item.since());
        }
        return id.toString();
    }

    /**
     * Resolves the ID of the first selectable (openable) row in the given rows.
     *
     * @param rows the rows
     * @return first selectable row ID, or first row ID, or {@code null} if empty
     */
    public static @Nullable String firstSelectableId(List<TuiRow> rows) {
        for (var row : rows) {
            if (row.selectable() && row.openable()) {
                return row.id();
            }
        }
        for (var row : rows) {
            if (row.selectable()) {
                return row.id();
            }
        }
        return null;
    }

    private static final class NeedsBand {

        private NeedsBand() {
        }

        static List<TuiRow> build(ProjectsOverviewLevel level, String locale, Clock clock, int columns,
                            Set<OverviewGroup> unfolded) {
            var page = Objects.requireNonNull(level.needsOperator(), "needsOperator");
            var grouped = groupItems(page.items());
            var numbers = numbers(grouped);
            var sharedIds = OverviewFormatting.sharedDecisionIds(page.items());
            var rows = new ArrayList<TuiRow>();
            if (columns >= 120) {
                addAllRows(grouped, numbers, sharedIds, rows, locale, clock);
                return rows;
            }
            int groupNumber = 0;
            for (var group : OverviewGroup.ordered()) {
                var items = grouped.get(group);
                if (items.isEmpty()) {
                    continue;
                }
                groupNumber++;
                var oldest = oldest(items);
                rows.add(groupRow(groupNumber, group, items.size(), oldest, locale, clock, columns));
                if (unfolded.contains(group)) {
                    for (var item : items) {
                        // Below 120 columns digits select the group: a need row carries no number (CR2-066).
                        rows.add(needRow(item, null, sharedIds, locale, clock));
                    }
                }
            }
            return rows;
        }

        static List<TuiRow> buildAll(ProjectsOverviewLevel level, String locale, Clock clock) {
            var page = Objects.requireNonNull(level.needsOperator(), "needsOperator");
            var grouped = groupItems(page.items());
            var numbers = numbers(grouped);
            var sharedIds = OverviewFormatting.sharedDecisionIds(page.items());
            var rows = new ArrayList<TuiRow>();
            addAllRows(grouped, numbers, sharedIds, rows, locale, clock);
            return rows;
        }

        static TuiRow groupHeading(OverviewGroup group, int count, String locale) {
            var label = MessageCatalogue.format(locale, group.labelKey(), Map.of());
            return TuiRow.heading(SUBHEAD_PREFIX + group.id() + "__",
                                List.of(TuiSegment.styled(label + Glyphs.SEP + count, Style.Role.PLACE)), false, true);
        }

        private static void addAllRows(Map<OverviewGroup, List<NeedsOperatorItem>> grouped,
                            Map<String, Integer> numbers, Set<String> sharedIds, List<TuiRow> rows, String locale,
                            Clock clock) {
            for (var group : OverviewGroup.ordered()) {
                var items = grouped.get(group);
                if (items.isEmpty()) {
                    continue;
                }
                rows.add(groupHeading(group, items.size(), locale));
                for (var item : items) {
                    rows.add(needRow(item, numbers.get(rowIdOf(item)), sharedIds, locale, clock));
                }
            }
        }

        static Map<OverviewGroup, List<NeedsOperatorItem>> groupItems(List<NeedsOperatorItem> items) {
            var grouped = new EnumMap<OverviewGroup, List<NeedsOperatorItem>>(OverviewGroup.class);
            for (var group : OverviewGroup.ordered()) {
                grouped.put(group, new ArrayList<>());
            }
            for (var item : items) {
                grouped.get(groupOf(item.kind())).add(item);
            }
            return grouped;
        }

        static Map<String, Integer> numbers(Map<OverviewGroup, List<NeedsOperatorItem>> grouped) {
            var numbers = new LinkedHashMap<String, Integer>();
            int number = 1;
            for (var group : OverviewGroup.ordered()) {
                for (var item : grouped.get(group)) {
                    numbers.put(rowIdOf(item), number++);
                }
            }
            return numbers;
        }

        static NeedsOperatorItem oldest(List<NeedsOperatorItem> items) {
            var oldest = items.getFirst();
            for (var item : items) {
                var current = item.since();
                var best = oldest.since();
                if (current != null && (best == null || current.isBefore(best))) {
                    oldest = item;
                }
            }
            return oldest;
        }

        static TuiRow needRow(NeedsOperatorItem item, @Nullable Integer number, Set<String> sharedIds,
                            String locale, Clock clock) {
            var act = MessageCatalogue.format(locale, "operator.overview.act." + item.kind().value(), Map.of());
            var id = OverviewFormatting.printedId(item);
            var subject = OverviewFormatting.formatNeedsItemSubject(item, locale);
            var scope = scopeOf(item, locale);
            var age = item.since() == null ? "" : Display.duration(locale, item.since(), clock);
            var command = OverviewFormatting.formatNeedsItemCommand(item, sharedIds);
            var layout = RowLayout.builder()
                                .order(RowLayout.Kind.NUMBER, RowLayout.Kind.NEED, RowLayout.Kind.ID_FIELD,
                                                    RowLayout.Kind.TITLE, RowLayout.Kind.SCOPE, RowLayout.Kind.AGE,
                                                    RowLayout.Kind.COMMAND)
                                .number(number != null && number <= 9 ? String.valueOf(number) : "")
                                .need(act, Style.Role.PLACE)
                                .idField(id)
                                .title(subject)
                                .scope(scope)
                                .age(age)
                                .command(command)
                                .build();
            return TuiRow.laidOut(rowIdOf(item), layout, null, true, true);
        }

        private static String scopeOf(NeedsOperatorItem item, String locale) {
            if (nonBlank(item.plan())) {
                return MessageCatalogue.format(locale, "common.kind.plan", Map.of());
            }
            if (nonBlank(item.epic())) {
                return MessageCatalogue.format(locale, "common.kind.epic", Map.of());
            }
            if (nonBlank(item.project())) {
                return MessageCatalogue.format(locale, "common.kind.project", Map.of());
            }
            return MessageCatalogue.format(locale, "common.kind.machine", Map.of());
        }

        private static boolean nonBlank(@Nullable WorkLocation location) {
            return location != null && !location.id().isBlank();
        }

        static TuiRow groupRow(int number, OverviewGroup group, int count,
                            NeedsOperatorItem oldest, String locale, Clock clock, int columns) {
            var label = MessageCatalogue.format(locale, group.labelKey(), Map.of());
            var target = Math.max(20, columns - 3);
            var labelWidth = "de".equalsIgnoreCase(locale.substring(0, Math.min(2, locale.length()))) ? 14 : 12;
            var numberPart = String.format("%3d ", number);
            var countPart = String.format("%2d ", count);
            var age = oldest.since() == null ? "" : Display.duration(locale, oldest.since(), clock);
            var ageWidth = age.isBlank() ? 0 : 1 + GROUP_AGE_COLUMNS;
            var fixed = numberPart.length() + labelWidth + 1 + countPart.length() + ageWidth;
            var textWidth = Math.max(0, target - fixed);
            var act = MessageCatalogue.format(locale, "operator.overview.act." + oldest.kind().value(), Map.of());
            var parts = new ArrayList<String>();
            if (!act.equalsIgnoreCase(label)) {
                parts.add(act);
            }
            var id = OverviewFormatting.printedId(oldest);
            if (!id.isBlank()) {
                parts.add(id);
            }
            var subject = OverviewFormatting.formatNeedsItemSubject(oldest, locale);
            if (!subject.isBlank()) {
                parts.add(subject);
            }
            // Each column is a cell the layout cuts and pads as it is written: under LANG=C an umlaut
            // and the mark of a cut are wider, and a column padded here would shift the ones behind it.
            var segments = new ArrayList<TuiSegment>();
            segments.add(new TuiSegment(numberPart, Style.Role.PLACE));
            segments.add(new TuiSegment(label, Style.Role.PLACE, labelWidth, false));
            segments.add(TuiSegment.plain(" " + countPart));
            segments.add(TuiSegment.cell(String.join(" ", parts), textWidth));
            if (!age.isBlank()) {
                segments.add(TuiSegment.plain(" "));
                segments.add(TuiSegment.cellRight(age, GROUP_AGE_COLUMNS));
            }
            return new TuiRow(groupRowId(group), segments, null, true, true);
        }
    }
}
