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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.LeafTask;
import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.process.ProcessEnded;
import de.planmarshall.api.process.ProcessNode;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.process.RouteFolds;
import de.planmarshall.operator.ChatRevisionText;
import de.planmarshall.operator.planview.PlanRoute.Kind;
import de.planmarshall.operator.planview.PlanRoute.Part;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.TuiHead;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLink;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

/**
 * The view of one plan in the full-screen overview: its head, which stays, and below it its route or all
 * steps of its process ({@code 16-plan-view.adoc#full-screen}).
 *
 * <p>What is open at first says {@link PlanRoute}. What the operator opened or folded since stays as they
 * left it while the runtime goes on; a fold over the place where the plan is ends only when the plan moves
 * into another part. Every text of the runtime is sanitized before it becomes a row: the renderer draws
 * cells and never interprets what the runtime sent.
 */
public final class PlanViewLevel {

    /** Prefix of the row id of a process node. */
    public static final String NODE_PREFIX = "node:";
    /** Prefix of the row id of a leaf task. */
    public static final String TASK_PREFIX = "task:";
    /** The row that opens all steps of the process. */
    public static final String ALL_STEPS_ROW_ID = PlanRoute.ALL_STEPS_ID;

    private static final String TOKENS_PREFIX = "tokens:";
    private static final String EMPTY_ID = "plan:empty";
    private static final String CHILD_INDENT = "  ";
    private static final String DETAIL_INDENT = "      ";
    private static final String STATUS_FAILED = "failed";

    /**
     * How a plan ended, as the list it was opened from knows it.
     *
     * @param outcome the terminal outcome ({@code merged}, {@code cancelled}, ...)
     * @param reason  the reason given for the end, or {@code null}
     * @param endedAt when it ended, or {@code null}
     */
    public record EndedInfo(String outcome, @Nullable String reason, @Nullable Instant endedAt) {
        /**
         * @param outcome the terminal outcome
         * @param reason  the reason, or {@code null}
         * @param endedAt when it ended, or {@code null}
         */
        public EndedInfo {
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    private final @Nullable EndedInfo endedInfo;
    private final Clock clock;
    private final boolean ascii;
    private ProcessTree tree;
    private PlanFacts facts;
    /** What the operator opened and folded, by row id: in the route, and in all steps. */
    private final Map<String, Boolean> routeFolds = new HashMap<>();
    private final Map<String, Boolean> stepFolds = new HashMap<>();
    private boolean allSteps;
    private boolean tokensVisible;

    /**
     * @param tree  the plan's process
     * @param ended how the plan ended, as its caller knows it, or {@code null}
     * @param facts what is known beside the process
     * @param clock the clock "now" means
     * @param ascii whether the locale is not UTF-8, so the signs come from the ASCII table
     */
    public PlanViewLevel(ProcessTree tree, @Nullable EndedInfo ended, PlanFacts facts, Clock clock, boolean ascii) {
        this.tree = Objects.requireNonNull(tree, "tree");
        this.endedInfo = ended;
        this.facts = Objects.requireNonNull(facts, "facts");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.ascii = ascii;
    }

    /** @return the plan's process as it was last read */
    public ProcessTree tree() {
        return tree;
    }

    /** @return the plan id */
    public String planId() {
        return tree.planId();
    }

    /** @return the plan's title, or the id when the process carries none */
    public String planTitle() {
        return PlanViewFormatting.planLabel(tree.title(), tree.planId(), false);
    }

    /** @return the project id */
    public String projectId() {
        return tree.project().projectId();
    }

    /** @return the epic id, or {@code null} when the plan belongs to no epic */
    public @Nullable String epicId() {
        return tree.epic() != null ? tree.epic().epicId() : null;
    }

    /** @return {@code true} when the plan has ended, whoever said so */
    public boolean isEnded() {
        return ended() != null;
    }

    private @Nullable ProcessEnded ended() {
        return PlanEnd.of(tree, endedInfo);
    }

    /** @return {@code true} while all steps of the process are shown in the place of the route */
    public boolean showsAllSteps() {
        return allSteps;
    }

    /**
     * Swaps the route for all steps of the process.
     *
     * @return the row to select
     */
    public String openAllSteps() {
        allSteps = true;
        return initialRowId();
    }

    /**
     * Goes back from all steps to the route.
     *
     * @return the row to select, the one that led to all steps
     */
    public String closeAllSteps() {
        allSteps = false;
        return PlanRoute.ALL_STEPS_ID;
    }

    /** @return the row the view opens on: the place where the plan is, in an ended plan how it ended */
    public String initialRowId() {
        if (tree.nodes().isEmpty()) {
            return EMPTY_ID;
        }
        if (isEnded() && !allSteps) {
            return PlanRoute.END_ID;
        }
        var route = route("en");
        var parts = parts(route);
        var way = route.position(parts);
        if (way.isEmpty()) {
            return parts.getFirst().id();
        }
        // What the operator folded hides what is below it, and a row nobody sees cannot be selected.
        return way.stream().filter(part -> !isOpen(part)).findFirst().orElse(way.getLast()).id();
    }

    /**
     * Replaces the process and what is known beside it after a live update. What the operator opened stays
     * open and what they folded stays folded, but where the plan moved into another part, whose way opens.
     *
     * @param fresh      the fresh process
     * @param freshFacts what is known beside it now
     */
    public void update(ProcessTree fresh, PlanFacts freshFacts) {
        var before = place();
        this.tree = Objects.requireNonNull(fresh, "fresh");
        this.facts = Objects.requireNonNull(freshFacts, "freshFacts");
        if (RouteFolds.TABLE.endsWhenMovedIn() && !before.equals(place())) {
            unfoldTheWay(routeFolds, false);
            unfoldTheWay(stepFolds, true);
        }
    }

    /** The parts of the process the plan stands in; the tasks that come and go in one are no other place. */
    private List<String> place() {
        return route("en").position(route("en").allSteps()).stream().filter(part -> part.kind() == Kind.NODE)
                            .map(Part::id).toList();
    }

    private void unfoldTheWay(Map<String, Boolean> folds, boolean steps) {
        var route = route("en");
        route.position(steps ? route.allSteps() : route.route()).forEach(part -> folds.remove(part.id(), false));
    }

    /**
     * @param taskId the leaf task id
     * @return the task's wire status, or {@code null} when the process holds no such task
     */
    public @Nullable String taskStatusOf(String taskId) {
        var task = taskOf(tree.nodes(), taskId);
        return task != null ? task.status() : null;
    }

    private static @Nullable LeafTask taskOf(List<ProcessNode> nodes, String taskId) {
        for (var node : nodes) {
            for (var task : node.leafTasks()) {
                if (task.taskId().equals(taskId)) {
                    return task;
                }
            }
            var below = taskOf(node.subNodes(), taskId);
            if (below != null) {
                return below;
            }
        }
        return null;
    }

    /**
     * @param locale        the interface locale
     * @param selectedRowId the row the selection is on, or {@code null}
     * @return the path from the project through the epic and the plan to the phase or the step selected; it
     *         ends at the plan where the selected row is none (CR2-351)
     */
    public String breadcrumb(String locale, @Nullable String selectedRowId) {
        var way = selectedRowId == null ? List.<String>of() : way(parts(route(locale)), selectedRowId);
        return PlanPath.of(tree, locale, way.isEmpty() ? null : way.getLast());
    }

    /**
     * @param locale the interface locale
     * @param taskId a task of the plan
     * @return the path to the phase the task belongs to, which the task's own level goes on from; it is the
     *         same wherever the task was opened (CR2-110)
     */
    public String pathOfTask(String locale, String taskId) {
        // All steps hold every task and every question of the engine, the route only what it has to say.
        var way = way(route(locale).allSteps(), TASK_PREFIX + taskId);
        return PlanPath.of(tree, locale, way.isEmpty() ? null : way.getFirst());
    }

    private static List<String> way(List<Part> parts, String rowId) {
        var names = new ArrayList<String>();
        return collectWay(parts, rowId, names) ? names : List.of();
    }

    /** Collects the names of the phases and steps from the top down to the row. */
    private static boolean collectWay(List<Part> parts, String rowId, List<String> names) {
        for (var part : parts) {
            int size = names.size();
            if (part.kind() == Kind.NODE) {
                names.add(part.name());
            }
            if (part.id().equals(rowId) || collectWay(part.parts(), rowId, names)) {
                return true;
            }
            while (names.size() > size) {
                names.removeLast();
            }
        }
        return false;
    }

    /**
     * @param locale  the interface locale
     * @param columns the terminal's width
     * @return the lines above the route, which never scroll
     */
    public TuiHead head(String locale, int columns) {
        var head = PlanHead.of(tree, facts, route(locale), ended(), locale, clock, ascii);
        var lines = new ArrayList<TuiHead.Line>();
        var command = facts.asked() != null && facts.asked().what() == PlanFacts.Asked.What.HOLD ? "" : head.command();
        lines.add(new TuiHead.Line(List.of(new TuiSegment(head.sign().glyph(), head.sign().role()),
                            TuiSegment.plain(" " + head.sentence())), command, null));
        head.told().forEach(told -> lines.add(new TuiHead.Line(CHILD_INDENT + told)));
        if (!head.facts().isEmpty() || tree.pullRequestNumber() != null) {
            lines.add(factsLine(head.facts(), columns - 1 - 2 * CHILD_INDENT.length()));
        }
        var revision = tree.queuedRevision();
        if (revision != null) {
            lines.add(new TuiHead.Line(CHILD_INDENT + ChatRevisionText.line(locale, revision, tree.planId())));
        }
        if (columns >= TuiLayout.DETAIL_COLUMNS) {
            spent(locale, columns - 1 - 2 * CHILD_INDENT.length()).forEach(line -> lines.add(new TuiHead.Line(CHILD_INDENT + line)));
        }
        return new TuiHead(lines);
    }

    /** The phase, the start, the whole duration and the pull request; what has no room gives way whole, the number first. */
    private TuiHead.Line factsLine(List<String> facts, int room) {
        var number = tree.pullRequestNumber() == null ? null : "#" + tree.pullRequestNumber();
        var shown = new ArrayList<>(facts);
        if (number != null) {
            shown.add(number);
        }
        var giveWay = new ArrayList<String>();
        if (number != null) {
            giveWay.add(number);
        }
        giveWay.addAll(facts.subList(Math.min(1, facts.size()), facts.size()));
        while (!giveWay.isEmpty() && !fits(joined(shown), room)) {
            shown.remove(giveWay.removeFirst());
        }
        var link = number != null && shown.contains(number) ? TuiLink.of(number, tree.pullRequestUrl()) : null;
        return new TuiHead.Line(List.of(TuiSegment.plain(CHILD_INDENT + joined(shown))), "", link);
    }

    /**
     * The tokens and the change so far. Where both have no room on one line the tokens leave their split to
     * {@code t}, and how many tasks were not measured never goes: then the change has a line of its own.
     */
    private List<String> spent(String locale, int room) {
        var tokens = tree.tokensSoFar();
        var label = MessageCatalogue.format(locale, isEnded() ? "plan.view.tokens_ended" : "plan.view.tokens", Map.of()) + " ";
        var whole = label + PlanViewFormatting.tokens(locale, tokens);
        var total = label + PlanViewFormatting.withCoverage(locale, tokens, PlanViewFormatting.total(locale, tokens));
        var alone = fits(whole, room) ? whole : total;
        if (tree.change() == null) {
            return List.of(alone);
        }
        var change = MessageCatalogue.format(locale, "plan.change.so_far", Map.of()) + " "
                            + MessageCatalogue.format(locale, "plan.change.size", tree.change().toMap());
        return Stream.of(whole, total).map(spent -> joined(List.of(spent, change)))
                            .filter(line -> fits(line, room)).findFirst().map(List::of)
                            .orElseGet(() -> List.of(alone, change));
    }

    /** The ASCII table writes some signs and letters as two. */
    private boolean fits(String line, int room) {
        return TuiLayout.displayWidth(ascii ? Glyphs.ascii(line) : line) <= room;
    }

    /**
     * @param locale the interface locale
     * @return the rows below the head: the tokens by phase and role while they are shown, then the route or
     *         all steps
     */
    public List<TuiRow> rows(String locale) {
        var rows = new ArrayList<TuiRow>();
        if (tokensVisible) {
            PlanTokens.lines(tree, locale, isEnded(), true).forEach(line -> rows.add(TuiRow.leaf(TOKENS_PREFIX + rows.size(), line)));
        }
        if (tree.nodes().isEmpty()) {
            rows.add(TuiRow.message(EMPTY_ID, MessageCatalogue.format(locale, "plan.view.load_failed", Map.of())));
            return rows;
        }
        for (var part : parts(route(locale))) {
            append(rows, part, 0);
        }
        return rows;
    }

    private void append(List<TuiRow> rows, Part part, int depth) {
        var indent = CHILD_INDENT.repeat(depth);
        if (part.kind() == Kind.DETAIL) {
            rows.add(TuiRow.message(part.id(), CHILD_INDENT.repeat(Math.max(0, depth - 1)) + DETAIL_INDENT + part.name()));
            return;
        }
        var open = isOpen(part);
        rows.add(TuiRow.laidOut(part.id(), RowLayout.builder()
                            .indent(indent.length())
                            .state(part.sign().glyph(), part.sign().role())
                            .title(marker(part, open) + part.name())
                            .facts(part.facts())
                            .time(part.time())
                            .build(), null, part.asks(), part.opens() || part.kind() == Kind.ALL_STEPS));
        if (open) {
            part.parts().forEach(below -> append(rows, below, depth + 1));
        }
    }

    /** In all steps a step that calls a unit is marked, because most of them hold nothing. */
    private String marker(Part part, boolean open) {
        if (!allSteps || part.kind() == Kind.TASK) {
            return "";
        }
        if (!part.opens()) {
            return CHILD_INDENT;
        }
        return (open ? Glyphs.EXPANDED : Glyphs.COLLAPSED) + " ";
    }

    private boolean isOpen(Part part) {
        return part.opens() && folds().getOrDefault(part.id(), part.open());
    }

    private Map<String, Boolean> folds() {
        return allSteps ? stepFolds : routeFolds;
    }

    private PlanRoute route(String locale) {
        return new PlanRoute(tree, facts, ended(), clock, locale, ascii);
    }

    private List<Part> parts(PlanRoute route) {
        return allSteps ? route.allSteps() : route.route();
    }

    private @Nullable Part partOf(@Nullable String rowId) {
        return rowId == null ? null : find(parts(route("en")), rowId);
    }

    private static @Nullable Part find(List<Part> parts, String rowId) {
        for (var part : parts) {
            if (part.id().equals(rowId)) {
                return part;
            }
            var below = find(part.parts(), rowId);
            if (below != null) {
                return below;
            }
        }
        return null;
    }

    /**
     * Opens the selected row one level; it never toggles an open one closed.
     *
     * @param rowId the selected row
     * @return {@code true} when the row was opened
     */
    public boolean openRow(@Nullable String rowId) {
        var part = partOf(rowId);
        if (part == null || !part.opens() || isOpen(part)) {
            return false;
        }
        folds().put(part.id(), true);
        return true;
    }

    /**
     * Folds or unfolds the selected row, the {@code Space} act of the plan view.
     *
     * @param rowId the selected row
     * @return {@code true} when a row was folded or unfolded
     */
    public boolean toggleFoldRow(@Nullable String rowId) {
        var part = partOf(rowId);
        if (part == null || !part.opens()) {
            return false;
        }
        folds().put(part.id(), !isOpen(part));
        return true;
    }

    /**
     * Opens every level below the selected row; without a selected row it opens all of them.
     *
     * @param rowId the selected row, or {@code null}
     */
    public void expandAll(@Nullable String rowId) {
        var part = partOf(rowId);
        if (part != null) {
            expandRecursively(part);
        } else {
            parts(route("en")).forEach(this::expandRecursively);
        }
    }

    private void expandRecursively(Part part) {
        if (part.opens() && part.kind() != Kind.TASK) {
            folds().put(part.id(), true);
            part.parts().forEach(this::expandRecursively);
        }
    }

    /**
     * Opens the way to the place where the plan is.
     *
     * @return the row to select
     */
    public String jumpToActive() {
        unfoldTheWay(folds(), allSteps);
        return initialRowId();
    }

    /**
     * Shows or hides the tokens by phase and by role.
     *
     * @param selectedRowId the row the selection is on, or {@code null}
     * @return the row to select: the first of them, once they are hidden the row selected before, or the
     *         place where the plan is when that was one of them
     */
    public String toggleTokens(@Nullable String selectedRowId) {
        tokensVisible = !tokensVisible;
        if (tokensVisible) {
            return TOKENS_PREFIX + 0;
        }
        return selectedRowId == null || selectedRowId.startsWith(TOKENS_PREFIX) ? initialRowId() : selectedRowId;
    }

    /**
     * @param rowId the row
     * @return the task id when the row is a task, else {@code null}
     */
    public @Nullable String taskIdOf(@Nullable String rowId) {
        var part = partOf(rowId);
        return part == null || part.kind() != Kind.TASK ? null : part.id().substring(TASK_PREFIX.length());
    }

    /**
     * @param rowId the row
     * @return the plan id when the row leads to what waits for the operator and holds nothing that is still
     *         folded, else {@code null}
     */
    public @Nullable String waitingPlanOf(@Nullable String rowId) {
        var part = partOf(rowId);
        return part != null && part.asks() && (!part.opens() || isOpen(part)) ? tree.planId() : null;
    }

    private static String joined(List<String> parts) {
        return String.join(PlanViewFormatting.DOT_SEPARATOR, parts);
    }

    /**
     * Tells whether a task's or a job's outcome is already carried by its state, so a row that
     * names both does not say the same fact twice. Only a {@code success} beside {@code done} or
     * {@code submitted} and a {@code failure} beside {@code failed} are implied; every other pair
     * (for example a {@code failure} beside {@code done}) keeps its own word.
     *
     * @param status  the task's or job's status as the runtime sent it, or {@code null}
     * @param outcome the outcome as the runtime sent it, or {@code null}
     * @return {@code true} when the state already says the outcome
     */
    static boolean outcomeImpliedByState(@Nullable String status, @Nullable String outcome) {
        if (status == null || outcome == null) {
            return false;
        }
        var state = PlanRoute.stateOf(status.trim());
        var word = outcome.trim();
        return state == NodeState.DONE && "success".equalsIgnoreCase(word)
                            || STATUS_FAILED.equalsIgnoreCase(status.trim()) && "failure".equalsIgnoreCase(word);
    }
}
