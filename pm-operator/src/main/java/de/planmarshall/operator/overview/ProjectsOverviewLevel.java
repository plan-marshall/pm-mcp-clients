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
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
import de.planmarshall.operator.tui.TuiLevel;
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
 */
public record ProjectsOverviewLevel(List<ProjectSummary> projects, @Nullable NeedsOperatorPage needsOperator,
@Nullable LoadRefusal projectsRefusal, @Nullable LoadRefusal needsRefusal,
List<ProjectDetailResponse> details, List<EndedWorkPage> endedPages) {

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
        this(projects, null, null, null, List.of(), List.of());
    }

    /**
     * Convenience constructor without refusals, details or ended pages.
     *
     * @param projects      the list of project summaries
     * @param needsOperator the page of items needing operator attention, or {@code null}
     */
    public ProjectsOverviewLevel(List<ProjectSummary> projects, @Nullable NeedsOperatorPage needsOperator) {
        this(projects, needsOperator, null, null, List.of(), List.of());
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
        this(projects, needsOperator, null, null, details, endedPages);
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
                                needsOperator.total(), needs));
        }
        var running = runningPlans(locale, clock, columns);
        if (!running.isEmpty()) {
            bands.add(new Band(BAND_RUNS, Glyphs.RUNNING, Style.Role.RUNNING, "operator.overview.band.runs",
                                running.size(), running));
        }
        var paused = pausedPlans(locale);
        if (!paused.isEmpty()) {
            bands.add(new Band(BAND_WAITS, Glyphs.PAUSED, Style.Role.ATTENTION,
                                "operator.overview.band.waits", paused.size(), paused));
        }
        var ended = endedToday(locale, clock);
        if (!ended.isEmpty()) {
            bands.add(new Band(BAND_ENDED, Glyphs.CHECK, Style.Role.DONE, "operator.overview.band.ended",
                                ended.size(), ended));
        }
        if (bands.isEmpty()) {
            if (!rows.isEmpty()) {
                return rows;
            }
            if (projectsRefusal == null) {
                var emptyText = MessageCatalogue.format(locale, "operator.overview.empty", Map.of())
                                    + " " + MessageCatalogue.format(locale, "operator.overview.empty.fix",
                                    Map.of("command", "plan add --project <name>",
                                                        PROJECTS_WORD, PROJECTS_WORD,
                                                        "count", projects.size()));
                return List.of(TuiRow.leaf(EMPTY_ROW_ID, emptyText));
            }
            return rows;
        }
        rows.addAll(layoutBands(bands, locale, columns, height - rows.size()));
        return rows;
    }

    /**
     * Builds every row of one band for its full-screen list level.
     *
     * @param band    the band identifier
     * @param locale  the target locale
     * @param clock   the reference clock
     * @param columns the terminal width
     * @return the band's rows, without a heading or overflow row
     */
    public List<TuiRow> bandRows(@Nullable String band, String locale, Clock clock, int columns) {
        if (band == null) {
            return List.of();
        }
        return switch (band) {
            case BAND_NEEDS -> needsOperator == null ? List.of()
                                : NeedsBand.buildAll(this, locale, clock);
            case BAND_RUNS -> runningPlans(locale, clock, columns);
            case BAND_WAITS -> pausedPlans(locale);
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

    private record Band(String id, String glyph, Style.Role glyphRole, String nameKey, int count,
    List<TuiRow> rows) {
    }

    private List<TuiRow> layoutBands(List<Band> bands, String locale, int columns, int height) {
        int bodyHeight = Math.max(4, height - 4);
        int[] limits = bandLimits(bands, bodyHeight, columns);
        var result = new ArrayList<TuiRow>();
        for (int index = 0; index < bands.size(); index++) {
            var band = bands.get(index);
            result.add(bandHeading(band, locale));
            int limit = limits[index];
            if (limit <= 0) {
                continue;
            }
            int shown = Math.min(band.rows.size(), limit);
            result.addAll(band.rows.subList(0, shown));
            int hidden = hiddenCount(band, shown);
            if (hidden > 0) {
                result.add(moreRow(band, locale, hidden));
            }
        }
        return result;
    }

    private static int[] bandLimits(List<Band> bands, int bodyHeight, int columns) {
        int count = bands.size();
        int maxItems = Math.max(3, Math.max(0, bodyHeight - count) / count);
        var limits = new int[count];
        Arrays.fill(limits, maxItems);
        int needsIndex = -1;
        for (int index = 0; index < count; index++) {
            if (BAND_NEEDS.equals(bands.get(index).id())) {
                needsIndex = index;
                break;
            }
        }
        int budget = maxItems;
        while (totalLines(bands, limits) > bodyHeight && budget > 3) {
            budget--;
            capLimits(limits, budget);
        }
        if (columns < 120 && needsIndex >= 0 && totalLines(bands, limits) > bodyHeight) {
            limits[needsIndex] = 0;
        }
        while (totalLines(bands, limits) > bodyHeight && budget > 1) {
            budget--;
            capLimits(limits, budget);
        }
        if (totalLines(bands, limits) > bodyHeight) {
            Arrays.fill(limits, 0);
        }
        return limits;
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
            int limit = limits[index];
            if (limit <= 0) {
                continue;
            }
            int shown = Math.min(bands.get(index).rows().size(), limit);
            total += shown;
            if (hiddenCount(bands.get(index), shown) > 0) {
                total++;
            }
        }
        return total;
    }

    private static int hiddenCount(Band band, int shown) {
        int hidden = 0;
        for (int index = shown; index < band.rows().size(); index++) {
            if (!isHeading(band.rows().get(index).id())) {
                hidden++;
            }
        }
        return hidden;
    }

    private TuiRow bandHeading(Band band, String locale) {
        var name = MessageCatalogue.format(locale, band.nameKey(), Map.of());
        return new TuiRow(bandRowId(band.id()),
                            List.of(TuiSegment.styled(band.glyph() + " ", band.glyphRole()),
                                                TuiSegment.styled(name, Style.Role.PLACE),
                                                TuiSegment.plain(" " + band.count())),
                            null, false, true);
    }

    private TuiRow moreRow(Band band, String locale, int count) {
        var line = MessageCatalogue.format(locale, "operator.overview.band.more", Map.of("count", count));
        return new TuiRow(moreRowId(band.id()), List.of(TuiSegment.plain(line)), null, false, true);
    }

    private List<TuiRow> runningPlans(String locale, Clock clock, int columns) {
        var rows = new ArrayList<TuiRow>();
        for (var detail : details) {
            for (var plan : detail.plans()) {
                if (isRunningPlan(plan)) {
                    rows.add(runningPlanRow(plan, detail.mark(), locale, clock, columns));
                }
            }
        }
        return rows;
    }

    private static boolean isRunningPlan(ActivePlanSummary plan) {
        var state = plan.phaseState();
        return RUNNING.equalsIgnoreCase(state) || PAUSING.equalsIgnoreCase(state);
    }

    private static TuiRow runningPlanRow(ActivePlanSummary plan, @Nullable IdentityMark projectMark, String locale,
                        Clock clock, int columns) {
        var facts = new ArrayList<String>();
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
        if (columns >= 120 && plan.offTrackSignal() != null && !plan.offTrackSignal().isBlank()) {
            facts.add(MessageCatalogue.format(locale, "overview.plan.off_track",
                                Map.of("signal", PlanViewFormatting.signal(locale, plan.offTrackSignal()))));
        }
        return TuiRow.laidOut(plan.planId(),
                            RowLayout.builder()
                                                .title(OverviewFormatting.marked(projectMark,
                                                                    OverviewFormatting.clean(plan.title())))
                                                .facts(String.join(Glyphs.SEP, facts))
                                                .build(),
                            null, false, true);
    }

    private List<TuiRow> pausedPlans(String locale) {
        var rows = new ArrayList<TuiRow>();
        for (var detail : details) {
            for (var plan : detail.plans()) {
                if (!PAUSED.equalsIgnoreCase(plan.phaseState())) {
                    continue;
                }
                var reason = pausedReason(plan, locale);
                var text = MessageCatalogue.format(locale, "operator.overview.paused_at",
                                    Map.of("phase", OverviewFormatting.clean(plan.currentPhase()),
                                                        "reason", reason));
                rows.add(TuiRow.laidOut(plan.planId(),
                                    RowLayout.builder()
                                                        .title(OverviewFormatting.marked(detail.mark(),
                                                                            OverviewFormatting.clean(plan.title())))
                                                        .facts(text)
                                                        .build(),
                                    null, false, true));
            }
        }
        return rows;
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
                            null, false, true);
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
            if (row.openable()) {
                return row.id();
            }
        }
        return rows.isEmpty() ? null : rows.getFirst().id();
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
                        rows.add(needRow(item, numbers.get(rowIdOf(item)), sharedIds, locale, clock));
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

        private static void addAllRows(Map<OverviewGroup, List<NeedsOperatorItem>> grouped,
                            Map<String, Integer> numbers, Set<String> sharedIds, List<TuiRow> rows, String locale,
                            Clock clock) {
            for (var group : OverviewGroup.ordered()) {
                var items = grouped.get(group);
                if (items.isEmpty()) {
                    continue;
                }
                var label = MessageCatalogue.format(locale, group.labelKey(), Map.of());
                rows.add(new TuiRow(SUBHEAD_PREFIX + group.id() + "__",
                                    List.of(TuiSegment.styled(label + Glyphs.SEP + items.size(),
                                                        Style.Role.PLACE)),
                                    null, false, false));
                for (var item : items) {
                    rows.add(needRow(item, numbers.get(rowIdOf(item)), sharedIds, locale, clock));
                }
            }
        }

        private static Map<OverviewGroup, List<NeedsOperatorItem>> groupItems(List<NeedsOperatorItem> items) {
            var grouped = new EnumMap<OverviewGroup, List<NeedsOperatorItem>>(OverviewGroup.class);
            for (var group : OverviewGroup.ordered()) {
                grouped.put(group, new ArrayList<>());
            }
            for (var item : items) {
                grouped.get(groupOf(item.kind())).add(item);
            }
            return grouped;
        }

        private static Map<String, Integer> numbers(Map<OverviewGroup, List<NeedsOperatorItem>> grouped) {
            var numbers = new LinkedHashMap<String, Integer>();
            int number = 1;
            for (var group : OverviewGroup.ordered()) {
                for (var item : grouped.get(group)) {
                    numbers.put(rowIdOf(item), number++);
                }
            }
            return numbers;
        }

        private static NeedsOperatorItem oldest(List<NeedsOperatorItem> items) {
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

        private static TuiRow needRow(NeedsOperatorItem item, @Nullable Integer number, Set<String> sharedIds,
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

        private static TuiRow groupRow(int number, OverviewGroup group, int count,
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
            segments.add(TuiSegment.plain(numberPart));
            segments.add(TuiSegment.cell(label, labelWidth));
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
