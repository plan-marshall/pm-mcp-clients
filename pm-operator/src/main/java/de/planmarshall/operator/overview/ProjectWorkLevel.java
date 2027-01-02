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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.ActiveEpicSummary;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.AlongsideLanding;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.operator.ChatRevisionText;
import de.planmarshall.operator.planview.PlanViewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiLink;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

/**
 * Level 2 of the full-screen overview: a project's active work by plan or by epic
 * ({@code doc/design/terminal-client/15-overview.adoc#full-screen-project}).
 * <p>
 * The class carried a class-wide {@code java:S2583} suppression for the key
 * {@code AaJMMrfQnXSA1tbH3ZNO}, whose condition Sonar reported without a line (PLAN-245). The null
 * flow the declared types hid here is the optional detail line of an epic's or a plan's row: the
 * local that holds it now declares that null, so the row still gets the absent detail, and the key
 * no longer rests on a class-wide suppression.
 */
public final class ProjectWorkLevel {

    /** Group header row ID for alongside landings. */
    public static final String GROUP_ALONGSIDE_ID = "__group_alongside__";

    /** Group header row ID for plans without an epic. */
    public static final String GROUP_WITHOUT_EPIC_ID = "__group_without_epic__";

    /** Empty project row ID. */
    public static final String EMPTY_PROJECT_ROW_ID = "__project_empty__";

    private static final String DOT_SEPARATOR = Glyphs.SEP;
    private static final String RUNNING = "running";
    private static final String KEY_DURATION = "duration";

    private final ProjectDetailResponse detail;
    private final boolean byEpic;
    private final boolean setupNeedsOperator;

    /**
     * @param detail             the project detail data
     * @param byEpic             {@code true} for {@code BY_EPIC} view, {@code false} for {@code BY_PLAN}
     * @param setupNeedsOperator whether project setup needs operator attention
     */
    public ProjectWorkLevel(ProjectDetailResponse detail, boolean byEpic, boolean setupNeedsOperator) {
        this.detail = Objects.requireNonNull(detail, "detail");
        this.byEpic = byEpic;
        this.setupNeedsOperator = setupNeedsOperator;
    }

    /**
     * @param detail the project detail data
     * @param byEpic {@code true} for {@code BY_EPIC} view, {@code false} for {@code BY_PLAN}
     */
    public ProjectWorkLevel(ProjectDetailResponse detail, boolean byEpic) {
        this(detail, byEpic, false);
    }

    /** @return the underlying project detail */
    public ProjectDetailResponse detail() {
        return detail;
    }

    /** @return {@code true} if displaying by epic */
    public boolean byEpic() {
        return byEpic;
    }

    /** @return {@code true} if setup needs operator */
    public boolean setupNeedsOperator() {
        return setupNeedsOperator;
    }

    /**
     * Creates the {@link TuiLevel} representation for Level 2.
     *
     * @param locale the target locale
     * @return the project work level
     */
    public TuiLevel level(String locale) {
        var kind = byEpic ? TuiLevel.Kind.PROJECT_BY_EPIC : TuiLevel.Kind.PROJECT_BY_PLAN;
        var viewName = MessageCatalogue.format(locale, byEpic ? "overview.view.by_epic" : "overview.view.by_plan", Map.of());
        var name = detail.displayName();
        var title = MessageCatalogue.format(locale, "overview.running.title", Map.of())
                            + DOT_SEPARATOR
                            + OverviewFormatting.marked(detail.mark(), OverviewFormatting.clean(name))
                            + DOT_SEPARATOR
                            + viewName;
        return TuiLevel.of(kind, detail.projectId(), title);
    }

    /**
     * Builds the visible {@link TuiRow} items for this project.
     *
     * @param locale      target locale
     * @param clock       reference clock
     * @param helpVisible whether the help overlay is active (to reveal plain PR URLs)
     * @return list of TUI rows
     */
    public List<TuiRow> rows(String locale, Clock clock, boolean helpVisible) {
        var rows = new ArrayList<TuiRow>();
        if (byEpic) {
            buildByEpicRows(rows, locale, clock, helpVisible);
        } else {
            buildByPlanRows(rows, locale, clock, helpVisible);
        }
        buildAlongsideRows(rows, locale);
        if (rows.isEmpty()) {
            // A project view with nothing to show says so (CR2-085).
            rows.addAll(noPlansRows(locale));
        }
        return rows;
    }

    private List<TuiRow> noPlansRows(String locale) {
        var project = OverviewFormatting.clean(detail.displayName());
        return List.of(
                            TuiRow.message(EMPTY_PROJECT_ROW_ID, MessageCatalogue.format(locale,
                                                "operator.overview.project.no_plans", Map.of("project", project))),
                            TuiRow.message(EMPTY_PROJECT_ROW_ID + ".fix", MessageCatalogue.format(locale,
                                                "operator.overview.project.no_plans.fix", Map.of())));
    }

    private void buildByPlanRows(List<TuiRow> rows, String locale, Clock clock, boolean helpVisible) {
        for (var plan : OverviewFormatting.sortPlans(plansOf(detail))) {
            rows.add(formatPlanRow(plan, locale, clock, helpVisible, null, false));
        }
    }

    /**
     * @param detail the project
     * @return the project's plans and those the runtime serves inside an epic alone, each once
     */
    static List<ActivePlanSummary> plansOf(ProjectDetailResponse detail) {
        var all = new LinkedHashMap<String, ActivePlanSummary>();
        Stream.concat(detail.plans().stream(), detail.epics().stream().flatMap(epic -> epic.plans().stream()))
                            .forEach(plan -> all.putIfAbsent(plan.planId(), plan));
        return List.copyOf(all.values());
    }

    private void buildByEpicRows(List<TuiRow> rows, String locale, Clock clock, boolean helpVisible) {
        var planMap = new HashMap<String, ActivePlanSummary>();
        for (var p : detail.plans()) {
            planMap.put(p.planId(), p);
        }

        var sortedEpics = OverviewFormatting.sortEpics(detail.epics());
        for (var epic : sortedEpics) {
            rows.add(formatEpicRow(epic, locale, clock));

            var childSummaries = epic.plans();
            for (int i = 0; i < childSummaries.size(); i++) {
                var child = childSummaries.get(i);
                var fullPlan = planMap.getOrDefault(child.planId(), child);
                boolean lastChild = i == childSummaries.size() - 1;
                var prefix = lastChild ? Glyphs.TREE_LAST : Glyphs.TREE_BRANCH;
                rows.add(formatPlanRow(fullPlan, locale, clock, helpVisible, prefix, true));
            }
        }

        appendWithoutEpicRows(rows, locale, clock, helpVisible);
    }

    private void appendWithoutEpicRows(List<TuiRow> rows, String locale, Clock clock, boolean helpVisible) {
        var epicIds = detail.epics().stream().map(ActiveEpicSummary::epicId).collect(Collectors.toSet());
        var withoutEpic = detail.plans().stream()
                            .filter(p -> p.epicId() == null || p.epicId().isBlank() || !epicIds.contains(p.epicId()))
                            .toList();
        if (!withoutEpic.isEmpty()) {
            var header = MessageCatalogue.format(locale, "overview.group.without_epic", Map.of());
            rows.add(TuiRow.heading(GROUP_WITHOUT_EPIC_ID,
                                List.of(TuiSegment.styled(header, Style.Role.PLACE)), false, true));
            for (var plan : OverviewFormatting.sortPlans(withoutEpic)) {
                rows.add(formatPlanRow(plan, locale, clock, helpVisible, null, false));
            }
        }
    }

    private TuiRow formatEpicRow(ActiveEpicSummary epic, String locale, Clock clock) {
        boolean needs = OverviewFormatting.needsOperator(epic);
        var markerText = OverviewFormatting.formatAttentionMarker(locale, epic.needsOperatorKind(), epic.needsOperatorCount());

        var kindText = OverviewFormatting.EPIC_GLYPH + " " + MessageCatalogue.format(locale, "common.kind.epic", Map.of());
        var title = OverviewFormatting.clean(epic.title());
        var progress = MessageCatalogue.format(locale, "overview.epic.plans",
                            Map.of(RUNNING, OverviewFormatting.runningPlanCount(epic), "staged", epic.stagedPlansCount()));

        var detailsParts = new ArrayList<String>();
        if (epic.runningSince() != null) {
            var dur = OverviewFormatting.clean(Display.duration(locale, epic.runningSince(), clock));
            if (!dur.isEmpty()) {
                detailsParts.add(MessageCatalogue.format(locale, "overview.time.running", Map.of(KEY_DURATION, dur)));
            }
        }
        if (epic.plansTotal() > 0) {
            detailsParts.add(MessageCatalogue.format(locale, "overview.progress.plans",
                                Map.of("done", epic.plansDone(), "total", epic.plansTotal())));
        }
        @Nullable String details = detailsParts.isEmpty() ? null : String.join(DOT_SEPARATOR, detailsParts);

        return TuiRow.laidOut(epic.epicId(),
                            RowLayout.builder()
                                                .need(OverviewFormatting.needText(locale, epic.needsOperatorKind(),
                                                                                        epic.needsOperatorCount()),
                                                                    labelRole(markerText))
                                                .state("", null)
                                                .title(OverviewFormatting.marked(epic.mark(), kindText + "  " + title))
                                                .facts(progress)
                                                .build(),
                            details, needs, true);
    }

    private TuiRow formatPlanRow(ActivePlanSummary plan, String locale, Clock clock, boolean helpVisible,
                        @Nullable String treeBranch, boolean insideEpic) {
        boolean needs = OverviewFormatting.needsOperator(plan);
        var markerText = OverviewFormatting.formatAttentionMarker(locale, plan.needsOperatorKind(), plan.needsOperatorCount());

        var kind = OverviewFormatting.PLAN_KIND_CELL + " " + MessageCatalogue.format(locale, "common.kind.plan", Map.of());
        var title = OverviewFormatting.clean(plan.title());
        var stateText = OverviewFormatting.stateGlyph(plan.phaseState()) + " "
                            + OverviewFormatting.shortPhaseState(locale, plan.phaseState());
        var stateRole = OverviewFormatting.stateRole(plan.phaseState());

        var detailParts = buildPlanDetailParts(plan, locale, clock, helpVisible, insideEpic);
        @Nullable String details = detailParts.isEmpty() ? null : String.join(DOT_SEPARATOR, detailParts);
        var factsParts = new ArrayList<String>();
        factsParts.add(OverviewFormatting.clean(plan.currentPhase()));
        var longState = OverviewFormatting.formatPhaseState(locale, plan.phaseState(), plan.pausingPoint());
        var shortState = OverviewFormatting.shortPhaseState(locale, plan.phaseState());
        if (!longState.equalsIgnoreCase(shortState)) {
            factsParts.add(longState);
        }
        var facts = String.join(DOT_SEPARATOR, factsParts);
        var planKind = treeBranch == null ? kind : "    " + treeBranch + " " + kind;
        return TuiRow.laidOut(plan.planId(),
                            RowLayout.builder()
                                                .need(OverviewFormatting.needText(locale, plan.needsOperatorKind(),
                                                                                        plan.needsOperatorCount()),
                                                                    labelRole(markerText))
                                                .state(stateText, stateRole)
                                                .title(planKind + "  " + title)
                                                .facts(facts)
                                                .build(),
                            details, needs, true).linked(TuiLink.of("#" + plan.pullRequestNumber(), plan.pullRequestUrl()));
    }

    private static Style.@Nullable Role labelRole(String markerText) {
        return markerText.isEmpty() ? null : Style.Role.ATTENTION;
    }

    private static List<String> buildPlanDetailParts(ActivePlanSummary plan, String locale, Clock clock,
                        boolean helpVisible, boolean insideEpic) {
        var detailParts = new ArrayList<String>();
        if (plan.tasksTotal() > 0 || "refine".equalsIgnoreCase(plan.currentPhase())) {
            detailParts.add(MessageCatalogue.format(locale, "overview.progress.tasks",
                                Map.of("done", plan.tasksDone(), "total", plan.tasksTotal())));
        }
        // The pull request stands before the times so a narrow details line keeps it (CR2-338).
        appendPrDetails(detailParts, plan, locale, helpVisible);
        appendTimeDetails(detailParts, plan, locale, clock);
        if (!insideEpic && plan.epicTitle() != null && !plan.epicTitle().isBlank()) {
            detailParts.add(MessageCatalogue.format(locale, "overview.plan.belongs_to",
                                Map.of("epic", OverviewFormatting.marked(plan.epicMark(),
                                                    OverviewFormatting.EPIC_GLYPH + " "
                                                                        + OverviewFormatting.clean(plan.epicTitle())))));
        }
        if (plan.offTrackSignal() != null && !plan.offTrackSignal().isBlank()) {
            detailParts.add(MessageCatalogue.format(locale, "overview.plan.off_track",
                                Map.of("signal", PlanViewFormatting.signal(locale, plan.offTrackSignal()))));
        }
        var queuedRevision = plan.queuedRevision();
        if (queuedRevision != null) {
            detailParts.add(ChatRevisionText.line(locale, queuedRevision, plan.planId()));
        }
        return detailParts;
    }

    private static void appendTimeDetails(List<String> detailParts, ActivePlanSummary plan, String locale, Clock clock) {
        if (plan.runningSince() != null) {
            var dur = OverviewFormatting.clean(Display.duration(locale, plan.runningSince(), clock));
            if (!dur.isEmpty()) {
                detailParts.add(MessageCatalogue.format(locale, "overview.time.running", Map.of(KEY_DURATION, dur)));
            }
        }
        if (plan.phaseEnteredAt() != null) {
            var phaseDur = OverviewFormatting.clean(Display.duration(locale, plan.phaseEnteredAt(), clock));
            if (!phaseDur.isEmpty()) {
                detailParts.add(MessageCatalogue.format(locale, "overview.time.in_phase_only",
                                    Map.of(KEY_DURATION, phaseDur)));
            }
        }
    }

    private static void appendPrDetails(List<String> detailParts, ActivePlanSummary plan, String locale, boolean helpVisible) {
        if (plan.pullRequestNumber() == null) {
            return;
        }
        var prNum = MessageCatalogue.format(locale, "overview.plan.pull_request",
                            Map.of("number", plan.pullRequestNumber()));
        if (helpVisible && plan.pullRequestUrl() != null && !plan.pullRequestUrl().isBlank()) {
            detailParts.add(prNum + " " + OverviewFormatting.clean(plan.pullRequestUrl()));
        } else {
            detailParts.add(prNum);
        }
    }

    private void buildAlongsideRows(List<TuiRow> rows, String locale) {
        var landings = detail.alongsideLandings();
        if (landings.isEmpty() && !setupNeedsOperator) {
            return;
        }

        var header = MessageCatalogue.format(locale, "overview.group.alongside", Map.of());
        rows.add(TuiRow.heading(GROUP_ALONGSIDE_ID, List.of(TuiSegment.styled(header, Style.Role.PLACE)),
                            false, true));

        for (var landing : landings) {
            rows.add(formatLandingRow(locale, landing));
        }

        if (setupNeedsOperator) {
            var marker = MessageCatalogue.format(locale, "overview.needs.setup", Map.of());
            var text = MessageCatalogue.format(locale, "overview.project.setup", Map.of());
            rows.add(TuiRow.laidOut("setup:" + detail.projectId(),
                                RowLayout.builder()
                                                    .need("! " + marker, Style.Role.ATTENTION)
                                                    .title(text)
                                                    .build(),
                                null, true, true));
        }
    }

    private static TuiRow formatLandingRow(String locale, AlongsideLanding landing) {
        boolean failed = "failed".equalsIgnoreCase(landing.state()) || landing.holdKind() != null;
        String rawState = landing.state();
        String state = Display.word(locale, "landing", rawState);
        String text;
        if ("removal".equalsIgnoreCase(landing.kind())) {
            int count = landing.count() != null ? landing.count() : 1;
            text = MessageCatalogue.format(locale, "overview.landing.removal",
                                Map.of("count", count, "state", state));
        } else {
            var unitTitle = OverviewFormatting.clean(Display.title(locale, null, landing.unit()));
            // The failed row's need cell already names the kind: never repeat it in the title (CR2-076).
            var key = failed ? "overview.landing.only" : "overview.landing.unit";
            text = MessageCatalogue.format(locale, key, Map.of("unit", unitTitle, "state", state));
        }

        var id = "landing:" + (landing.unit() != null ? landing.unit() : landing.kind());
        return TuiRow.laidOut(id,
                            RowLayout.builder()
                                                .need(failed
                                                                                        ? OverviewFormatting.needText(locale, "landing_failed", 1)
                                                                                        : "",
                                                                    failed ? Style.Role.DANGER : null)
                                                .title(text)
                                                .build(),
                            null, failed, false);
    }
}
