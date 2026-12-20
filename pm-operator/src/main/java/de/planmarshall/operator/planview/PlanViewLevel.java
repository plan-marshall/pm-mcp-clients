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
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.LeafJob;
import de.planmarshall.api.process.LeafTask;
import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.process.ProcessNode;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.report.TokenFormat;
import de.planmarshall.operator.ChatRevisionText;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiKeyRegistry;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiRow;

/**
 * Level 3 of the full-screen view: one plan's process as a tree that opens and closes
 * ({@code doc/design/terminal-client/16-plan-view.adoc#full-screen-tree}).
 *
 * <p>The tree opens down to the plan's current position and keeps the selection anchored on its
 * node id while the runtime advances. Every text of the runtime is sanitized here, before it
 * becomes a row: the renderer draws cells and never interprets what the runtime sent.
 */
public final class PlanViewLevel {

    /** Prefix of the row id of a process node. */
    public static final String NODE_PREFIX = "node:";
    /** Prefix of the row id of a leaf task. */
    public static final String TASK_PREFIX = "task:";
    /** The row id of the plan's line. */
    public static final String SUMMARY_ROW_ID = "summary:plan";
    /** The row id of the tokens-so-far line. */
    public static final String TOKENS_ROW_ID = "summary:tokens";
    /** The row id of the change-so-far line. */
    public static final String CHANGE_ROW_ID = "summary:change";
    /** The row id of the queued revision's line. */
    public static final String REVISION_ROW_ID = "summary:revision";

    private static final String DETAIL_PREFIX = "detail:";
    private static final String TOKENS_PREFIX = "tokens:";
    private static final String EXPANDED_MARKER = Glyphs.EXPANDED + " ";
    private static final String COLLAPSED = Glyphs.PLAN + " ";
    private static final String NO_CHILDREN = "  ";
    private static final String KIND_PHASE = "phase";
    private static final String KIND_SUB_WORKFLOW = "sub_workflow";
    private static final String ARG_TOTAL = "total";
    private static final String ARG_DONE = "done";
    private static final String ARG_PHASE = "phase";
    private static final String STATUS_DONE = "done";
    private static final String STATUS_SUBMITTED = "submitted";
    private static final String STATUS_FAILED = "failed";
    private static final String OUTCOME_SUCCESS = "success";
    private static final String OUTCOME_FAILURE = "failure";
    private static final String DETAIL_INDENT = "    ";
    private static final String CHILD_INDENT = "  ";

    /**
     * The facts of an ended plan that the process resource does not carry.
     *
     * @param outcome the terminal outcome ({@code merged}, {@code cancelled}, ...)
     * @param reason  the reason given for the end, or {@code null}
     * @param when    the rendered time of the end, or {@code null}
     */
    public record EndedInfo(String outcome, @Nullable String reason, @Nullable String when) {
        /**
         * @param outcome the terminal outcome
         * @param reason  the reason, or {@code null}
         * @param when    the rendered time, or {@code null}
         */
        public EndedInfo {
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    private ProcessTree tree;
    private final @Nullable EndedInfo ended;
    private final boolean ascii;
    private @Nullable String waitsFor;
    private @Nullable String holdText;
    private final Set<String> expandedNodes = new HashSet<>();
    private final Map<String, ProcessNode> nodesById = new LinkedHashMap<>();
    private final Map<String, LeafTask> tasksById = new LinkedHashMap<>();
    private final Map<String, String> parentNodeByNode = new LinkedHashMap<>();
    private final Map<String, String> ownerNodeByTask = new LinkedHashMap<>();
    private boolean showNonLane = true;
    private boolean tokensVisible;

    /**
     * @param tree  the plan's process
     * @param ended the ended plan's facts, or {@code null} while the plan runs
     */
    public PlanViewLevel(ProcessTree tree, @Nullable EndedInfo ended) {
        this(tree, ended, false);
    }

    /**
     * @param tree  the plan's process
     * @param ended the ended plan's facts, or {@code null} while the plan runs
     * @param ascii whether the locale is not UTF-8, so the state glyphs come from the ASCII table
     */
    public PlanViewLevel(ProcessTree tree, @Nullable EndedInfo ended, boolean ascii) {
        this(tree, ended, ascii, null, null);
    }

    /**
     * @param tree     the plan's process
     * @param waitsFor what the plan waits for, or {@code null}
     * @param holdText the rendered hold of a held plan, or {@code null}
     */
    public PlanViewLevel(ProcessTree tree, @Nullable String waitsFor, @Nullable String holdText) {
        this(tree, null, false, waitsFor, holdText);
    }

    /**
     * @param tree     the plan's process
     * @param ended    the ended plan's facts, or {@code null} while the plan runs
     * @param ascii    whether the locale is not UTF-8, so the state glyphs come from the ASCII table
     * @param waitsFor what the plan waits for, or {@code null}
     * @param holdText the rendered hold of a held plan, or {@code null}
     */
    public PlanViewLevel(ProcessTree tree, @Nullable EndedInfo ended, boolean ascii,
                        @Nullable String waitsFor, @Nullable String holdText) {
        this.tree = Objects.requireNonNull(tree, "tree");
        this.ended = ended;
        this.ascii = ascii;
        this.waitsFor = waitsFor;
        this.holdText = holdText;
        indexTree();
        expandCurrentPath();
    }

    /**
     * @param tree the plan's process
     */
    public PlanViewLevel(ProcessTree tree) {
        this(tree, null);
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
        return tree.title();
    }

    /** @return the project id */
    public String projectId() {
        return tree.project().projectId();
    }

    /** @return the epic id, or {@code null} when the plan belongs to no epic */
    public @Nullable String epicId() {
        return tree.epic() != null ? tree.epic().epicId() : null;
    }

    /** @return {@code true} when the plan has ended */
    public boolean isEnded() {
        return ended != null;
    }

    /** @return {@code true} while the token breakdown is shown */
    public boolean tokensVisible() {
        return tokensVisible;
    }

    /** @return {@code true} while the nodes not in the plan's lane are shown */
    public boolean showNonLane() {
        return showNonLane;
    }

    /** @return the row the view opens on: the plan's current position, else its first running node */
    public String initialRowId() {
        return activeRowId();
    }

    /**
     * Replaces the process after a live update, keeping the expansion and the selection anchor.
     *
     * @param fresh the fresh process
     */
    public void update(ProcessTree fresh) {
        update(fresh, waitsFor, holdText);
    }

    /**
     * Replaces the process and its summary wait and hold details after a live update.
     *
     * @param fresh    the fresh process
     * @param waitsFor what the plan currently waits for, or {@code null}
     * @param holdText the rendered hold currently in force, or {@code null}
     */
    public void update(ProcessTree fresh, @Nullable String waitsFor, @Nullable String holdText) {
        this.tree = Objects.requireNonNull(fresh, "fresh");
        this.waitsFor = waitsFor;
        this.holdText = holdText;
        indexTree();
        expandCurrentPath();
    }

    /**
     * @param taskId the leaf task id
     * @return the task's wire status, or {@code null} when the tree holds no such task
     */
    public @Nullable String taskStatusOf(String taskId) {
        var task = tasksById.get(taskId);
        return task != null ? task.status() : null;
    }

    /**
     * @param locale the interface locale
     * @param selectedRowId the row the selection is on, or {@code null}
     * @return the header path from the project through the plan to the selected node
     */
    public String breadcrumb(String locale, @Nullable String selectedRowId) {
        var project = PlanViewFormatting.clean(tree.project().displayName());
        var node = selectedLabel(selectedRowId, locale);
        var params = new LinkedHashMap<String, Object>();
        params.put("project", project);
        params.put("plan", PlanViewFormatting.planLabel(tree.title(), tree.planId(), false));
        params.put("node", node);
        if (tree.epic() != null) {
            params.put("epic", PlanViewFormatting.clean(tree.epic().title()));
            return MessageCatalogue.format(locale, "operator.plan.header.node_epic", params);
        }
        return MessageCatalogue.format(locale, "operator.plan.header.node", params);
    }

    /**
     * @param locale the interface locale
     * @return the footer of the plan view, with {@code e} only for a plan of an epic and {@code c}
     *         only for an ended plan
     */
    public String footer(String locale) {
        var parts = new ArrayList<String>();
        // Priority order: a narrower terminal drops the tail, never a key that matters more.
        parts.add(Glyphs.ARROW_UP + Glyphs.ARROW_DOWN + " " + TuiKeyRegistry.label(TuiKeyAction.MOVE_UP, TuiLevel.Kind.PLAN, locale, 0));
        parts.add("Enter " + MessageCatalogue.format(locale, "operator.plan.keys.details", Map.of()));
        parts.add(Glyphs.ARROW_RIGHT + " " + MessageCatalogue.format(locale, "operator.plan.keys.open", Map.of()));
        parts.add("Esc " + MessageCatalogue.format(locale, "operator.overview.keys.back", Map.of()));
        parts.add("a " + MessageCatalogue.format(locale, "operator.plan.keys.actions", Map.of()));
        parts.add("? " + MessageCatalogue.format(locale, "operator.overview.keys.help", Map.of()));
        parts.add("q " + MessageCatalogue.format(locale, "operator.overview.keys.leave", Map.of()));
        if (tree.epic() != null) {
            parts.add("e " + MessageCatalogue.format(locale, "operator.plan.keys.epic", Map.of()));
        }
        if (ended != null) {
            parts.add("c " + MessageCatalogue.format(locale, "operator.plan.keys.completion", Map.of()));
        }
        parts.add("p " + MessageCatalogue.format(locale, "operator.plan.keys.project", Map.of()));
        parts.add(Glyphs.ARROW_LEFT + " " + MessageCatalogue.format(locale, "operator.plan.keys.close", Map.of()));
        parts.add(". " + MessageCatalogue.format(locale, "operator.plan.keys.where", Map.of()));
        parts.add("* " + MessageCatalogue.format(locale, "operator.plan.keys.all", Map.of()));
        parts.add("n " + MessageCatalogue.format(locale, "operator.plan.keys.not_in_plan", Map.of()));
        parts.add("t " + MessageCatalogue.format(locale, "operator.plan.keys.tokens", Map.of()));
        parts.add("d " + MessageCatalogue.format(locale, "operator.plan.keys.changes", Map.of()));
        return String.join("   ", parts);
    }

    /**
     * @param locale the interface locale
     * @return the rows of the plan view, the plan's lines first and then the tree
     */
    public List<TuiRow> rows(String locale) {
        var rows = new ArrayList<TuiRow>();
        rows.add(summaryRow(locale));
        if (tree.queuedRevision() != null) {
            rows.add(revisionRow(locale));
        }
        rows.add(tokensRow(locale));
        if (tree.change() != null) {
            rows.add(changeRow(locale));
        }
        if (tokensVisible) {
            appendTokenRows(rows, locale);
        }
        if (tree.nodes().isEmpty()) {
            rows.add(TuiRow.leaf("plan:empty",
                                MessageCatalogue.format(locale, "plan.view.load_failed", Map.of())));
            return rows;
        }
        for (var node : tree.nodes()) {
            appendNode(rows, node, 0, locale);
        }
        return rows;
    }

    /**
     * Opens the selected node one level or, on a leaf, shows its tasks.
     *
     * @param rowId the selected row
     * @return {@code true} when the tree changed
     */
    public boolean openRow(@Nullable String rowId) {
        if (rowId == null || !rowId.startsWith(NODE_PREFIX)) {
            return false;
        }
        var node = nodesById.get(rowId.substring(NODE_PREFIX.length()));
        if (node == null || !hasChildren(node)) {
            return false;
        }
        if (expandedNodes.contains(node.nodeId())) {
            expandedNodes.remove(node.nodeId());
        } else {
            expandedNodes.add(node.nodeId());
        }
        return true;
    }

    /**
     * Closes the selected node or, when it is closed already, moves the selection to its parent.
     *
     * @param rowId the selected row
     * @return the row to select when the node was closed and its parent is known, else {@code null}
     */
    public @Nullable String closeRow(@Nullable String rowId) {
        if (rowId == null) {
            return null;
        }
        if (rowId.startsWith(NODE_PREFIX)) {
            var nodeId = rowId.substring(NODE_PREFIX.length());
            if (expandedNodes.remove(nodeId)) {
                return null;
            }
            var parent = parentNodeByNode.get(nodeId);
            return parent != null ? NODE_PREFIX + parent : null;
        }
        if (rowId.startsWith(TASK_PREFIX)) {
            var owner = ownerNodeByTask.get(rowId.substring(TASK_PREFIX.length()));
            return owner != null ? NODE_PREFIX + owner : null;
        }
        return null;
    }

    /**
     * Opens every level below the selected node; without a selected node it opens the whole tree.
     *
     * @param rowId the selected row, or {@code null}
     */
    public void expandAll(@Nullable String rowId) {
        if (rowId != null && rowId.startsWith(NODE_PREFIX)) {
            var node = nodesById.get(rowId.substring(NODE_PREFIX.length()));
            if (node != null) {
                expandRecursively(node);
                return;
            }
        }
        for (var node : tree.nodes()) {
            expandRecursively(node);
        }
    }

    /**
     * Expands the path to the plan's current position and returns the row of the active node.
     *
     * @return the row to select
     */
    public String jumpToActive() {
        expandCurrentPath();
        return activeRowId();
    }

    /** Shows or hides the nodes not in the plan's lane. */
    public void toggleNonLane() {
        showNonLane = !showNonLane;
    }

    /** Shows or hides the token breakdown by phase and by role. */
    public void toggleTokens() {
        tokensVisible = !tokensVisible;
    }

    /**
     * @param rowId the row
     * @return the task id when the row is a task, else {@code null}
     */
    public @Nullable String taskIdOf(@Nullable String rowId) {
        if (rowId == null || !rowId.startsWith(TASK_PREFIX)) {
            return null;
        }
        var taskId = rowId.substring(TASK_PREFIX.length());
        return tasksById.containsKey(taskId) ? taskId : null;
    }

    /**
     * @param taskId the task id
     * @return the id of the leaf node that owns the task, or {@code null}
     */
    public @Nullable String nodeIdOfTask(String taskId) {
        return ownerNodeByTask.get(taskId);
    }

    /**
     * @param rowId the row
     * @return the plan id when the node waits for the operator, else {@code null}
     */
    public @Nullable String waitingPlanOf(@Nullable String rowId) {
        if (rowId == null || !rowId.startsWith(NODE_PREFIX)) {
            return null;
        }
        var node = nodesById.get(rowId.substring(NODE_PREFIX.length()));
        if (node == null) {
            return null;
        }
        var state = NodeState.fromValue(node.state());
        boolean waits = state == NodeState.WAITING_FOR_OPERATOR
                            || (node.waitsFor() != null && !node.waitsFor().isBlank());
        return waits ? tree.planId() : null;
    }

    /**
     * @param rowId the row
     * @return the selected node's label for the header, or the plan id
     */
    private String selectedLabel(@Nullable String rowId, String locale) {
        if (rowId != null && rowId.startsWith(NODE_PREFIX)) {
            var node = nodesById.get(rowId.substring(NODE_PREFIX.length()));
            if (node != null) {
                return nodeTitle(node, locale);
            }
        }
        if (rowId != null && rowId.startsWith(TASK_PREFIX)) {
            return PlanViewFormatting.clean(rowId.substring(TASK_PREFIX.length()));
        }
        return PlanViewFormatting.planLabel(tree.title(), tree.planId(), false);
    }

    private void indexTree() {
        nodesById.clear();
        tasksById.clear();
        parentNodeByNode.clear();
        ownerNodeByTask.clear();
        for (var node : tree.nodes()) {
            indexNode(node, null);
        }
    }

    private void indexNode(ProcessNode node, @Nullable String parentId) {
        nodesById.put(node.nodeId(), node);
        if (parentId != null) {
            parentNodeByNode.put(node.nodeId(), parentId);
        }
        for (var task : node.leafTasks()) {
            tasksById.put(task.taskId(), task);
            ownerNodeByTask.put(task.taskId(), node.nodeId());
        }
        for (var sub : node.subNodes()) {
            indexNode(sub, node.nodeId());
        }
    }

    private void expandCurrentPath() {
        var path = tree.currentPositionPath();
        expandPathEntries(path);
        if (path.isEmpty()) {
            expandDefaultNodes();
        }
        expandActiveAncestors(activeRowId());
    }

    private void expandPathEntries(List<String> path) {
        for (var id : path) {
            if (nodesById.containsKey(id)) {
                expandedNodes.add(id);
            } else if (tasksById.containsKey(id)) {
                var owner = ownerNodeByTask.get(id);
                if (owner != null) {
                    expandedNodes.add(owner);
                }
            }
        }
    }

    private void expandDefaultNodes() {
        for (var node : tree.nodes()) {
            var state = NodeState.fromValue(node.state());
            if (state == NodeState.WAITING_FOR_OPERATOR || state == NodeState.RUNNING) {
                expandedNodes.add(node.nodeId());
            }
        }
    }

    private void expandActiveAncestors(String target) {
        if (target.startsWith(NODE_PREFIX)) {
            expandAncestors(target.substring(NODE_PREFIX.length()));
        } else if (target.startsWith(TASK_PREFIX)) {
            var owner = ownerNodeByTask.get(target.substring(TASK_PREFIX.length()));
            if (owner != null) {
                expandedNodes.add(owner);
                expandAncestors(owner);
            }
        }
    }

    private void expandAncestors(String nodeId) {
        var parent = parentNodeByNode.get(nodeId);
        while (parent != null) {
            expandedNodes.add(parent);
            parent = parentNodeByNode.get(parent);
        }
    }

    private String activeRowId() {
        var path = tree.currentPositionPath();
        for (int index = path.size() - 1; index >= 0; index--) {
            var id = path.get(index);
            if (tasksById.containsKey(id)) {
                return TASK_PREFIX + id;
            }
            if (nodesById.containsKey(id)) {
                return NODE_PREFIX + id;
            }
        }
        var waiting = firstNodeInState(NodeState.WAITING_FOR_OPERATOR);
        if (waiting != null) {
            return NODE_PREFIX + waiting.nodeId();
        }
        var running = firstNodeInState(NodeState.RUNNING);
        if (running != null) {
            return NODE_PREFIX + running.nodeId();
        }
        return tree.nodes().isEmpty() ? SUMMARY_ROW_ID : NODE_PREFIX + tree.nodes().getFirst().nodeId();
    }

    private @Nullable ProcessNode firstNodeInState(NodeState state) {
        for (var node : tree.nodes()) {
            if (NodeState.fromValue(node.state()) == state) {
                return node;
            }
            var nested = firstNodeInState(node, state);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }

    private static @Nullable ProcessNode firstNodeInState(ProcessNode node, NodeState state) {
        if (NodeState.fromValue(node.state()) == state) {
            return node;
        }
        for (var sub : node.subNodes()) {
            var nested = firstNodeInState(sub, state);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }

    private void expandRecursively(ProcessNode node) {
        if (!hasChildren(node)) {
            return;
        }
        expandedNodes.add(node.nodeId());
        for (var sub : node.subNodes()) {
            expandRecursively(sub);
        }
    }

    private TuiRow summaryRow(String locale) {
        var state = MessageCatalogue.format(locale, "plan.view.state", Map.of(
                            ARG_PHASE, PlanViewFormatting.clean(tree.currentPhase()),
                            "state", PlanViewFormatting.phaseState(locale, tree.phaseState())));
        var parts = new ArrayList<String>();
        parts.add(PlanViewFormatting.planLabel(tree.title(), tree.planId(), false));
        parts.add(state);
        if (tree.durationSeconds() > 0) {
            parts.add(Display.duration(locale, tree.durationSeconds()));
        }
        if (tree.pullRequestNumber() != null) {
            parts.add(MessageCatalogue.format(locale, "plan.view.pull_request",
                                Map.of("number", tree.pullRequestNumber())));
        }
        if (waitsFor != null && !waitsFor.isBlank()) {
            parts.add(MessageCatalogue.format(locale, "plan.view.waits_for",
                                Map.of("what", PlanViewFormatting.clean(waitsFor))));
        }
        if (holdText != null && !holdText.isBlank()) {
            parts.add(PlanViewFormatting.clean(holdText));
        }
        if (ended != null) {
            var endedParts = new ArrayList<String>();
            endedParts.add(PlanViewFormatting.clean(ended.outcome()));
            if (ended.when() != null && !ended.when().isBlank()) {
                endedParts.add(PlanViewFormatting.clean(ended.when()));
            }
            if (ended.reason() != null && !ended.reason().isBlank()) {
                endedParts.add(PlanViewFormatting.clean(ended.reason()));
            }
            parts.add(String.join(PlanViewFormatting.DOT_SEPARATOR, endedParts));
        }
        return TuiRow.leaf(SUMMARY_ROW_ID, String.join(PlanViewFormatting.DOT_SEPARATOR, parts));
    }

    private TuiRow revisionRow(String locale) {
        var revision = tree.queuedRevision();
        return TuiRow.leaf(REVISION_ROW_ID, revision == null ? ""
                            : ChatRevisionText.line(locale, revision, tree.planId()));
    }

    private TuiRow tokensRow(String locale) {
        return TuiRow.leaf(TOKENS_ROW_ID, MessageCatalogue.format(locale, "plan.view.tokens", Map.of())
                            + "   " + PlanViewFormatting.tokens(locale, tree.tokensSoFar()));
    }

    private TuiRow changeRow(String locale) {
        return TuiRow.leaf(CHANGE_ROW_ID, MessageCatalogue.format(locale, "plan.change.so_far", Map.of())
                            + "   " + MessageCatalogue.format(locale, "plan.change.size", tree.change().toMap()));
    }

    private void appendTokenRows(List<TuiRow> rows, String locale) {
        rows.add(TuiRow.leaf(TOKENS_PREFIX + "title",
                            MessageCatalogue.format(locale, "plan.view.tokens_detail", Map.of())));
        var byPhase = new LinkedHashMap<String, Long>();
        for (var node : tree.nodes()) {
            long tokens = sumTokens(node);
            if (tokens > 0) {
                byPhase.put(nodeTitle(node, locale), tokens);
            }
        }
        rows.add(TuiRow.leaf(TOKENS_PREFIX + "by_phase_header",
                            MessageCatalogue.format(locale, "operator.plan.tokens.by_phase", Map.of())));
        for (var entry : byPhase.entrySet()) {
            rows.add(TuiRow.leaf(TOKENS_PREFIX + "phase:" + entry.getKey(),
                                DETAIL_INDENT + entry.getKey() + "  "
                                                    + TokenFormat.formatTokens(entry.getValue(), tree.tokensSoFar().floor(), locale)));
        }
        var byRole = new LinkedHashMap<String, Long>();
        for (var task : tasksById.values()) {
            byRole.merge(PlanViewFormatting.clean(task.role()), task.tokensSoFar(), Long::sum);
        }
        rows.add(TuiRow.leaf(TOKENS_PREFIX + "by_role_header",
                            MessageCatalogue.format(locale, "operator.plan.tokens.by_role", Map.of())));
        byRole.entrySet().stream()
                            .sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
                            .forEach(entry -> rows.add(TuiRow.leaf(TOKENS_PREFIX + "role:" + entry.getKey(),
                                                DETAIL_INDENT + entry.getKey() + "  "
                                                                    + TokenFormat.formatTokens(entry.getValue(),
                                                                    tree.tokensSoFar().floor(), locale))));
        var tokens = tree.tokensSoFar();
        var unmeasured = Math.max(0, tokens.tasksTotal() - tokens.tasksMeasured());
        rows.add(TuiRow.leaf(TOKENS_PREFIX + "coverage",
                            MessageCatalogue.format(locale, "operator.plan.tokens.coverage", Map.of(
                                                "unmeasured", unmeasured,
                                                ARG_TOTAL, tokens.tasksTotal()))));
        rows.add(TuiRow.leaf(TOKENS_PREFIX + "components",
                            MessageCatalogue.format(locale, "operator.plan.tokens.components", Map.of(
                                                "input", TokenFormat.formatTokens(tokens.input(), tokens.floor(), locale),
                                                "output", TokenFormat.formatTokens(tokens.output(), tokens.floor(), locale)))));
    }

    private long sumTokens(ProcessNode node) {
        long total = 0;
        for (var task : node.leafTasks()) {
            total += task.tokensSoFar();
        }
        for (var sub : node.subNodes()) {
            total += sumTokens(sub);
        }
        return total;
    }

    private void appendNode(List<TuiRow> rows, ProcessNode node, int depth, String locale) {
        var state = NodeState.fromValue(node.state());
        if (state == NodeState.NOT_IN_PLAN) {
            if (showNonLane) {
                rows.add(TuiRow.laidOut(NODE_PREFIX + node.nodeId(), notInPlanLine(node, depth, locale), null));
            }
            return;
        }
        boolean children = hasChildren(node);
        boolean open = expandedNodes.contains(node.nodeId());
        var layout = nodeLine(node, depth, children, open, locale);
        rows.add(TuiRow.laidOut(NODE_PREFIX + node.nodeId(), layout, null,
                            state == NodeState.WAITING_FOR_OPERATOR, children));
        if (!open) {
            return;
        }
        var childIndent = CHILD_INDENT.repeat(depth + 1);
        if (!node.leafTasks().isEmpty()) {
            long done = node.leafTasks().stream()
                                .filter(task -> STATUS_DONE.equalsIgnoreCase(task.status())
                                                    || STATUS_SUBMITTED.equalsIgnoreCase(task.status()))
                                .count();
            rows.add(TuiRow.leaf(DETAIL_PREFIX + node.nodeId() + ":tasks",
                                childIndent + MessageCatalogue.format(locale, "plan.leaf.tasks_done",
                                                    Map.of(ARG_DONE, done, ARG_TOTAL, node.leafTasks().size()))));
            for (var task : node.leafTasks()) {
                var taskState = taskGlyph(task.status(), ascii) + " "
                                    + PlanViewFormatting.shortTaskState(locale, task.status());
                rows.add(TuiRow.laidOut(TASK_PREFIX + task.taskId(),
                                    RowLayout.builder()
                                                        .state(taskState, taskRole(task.status()))
                                                        .title(childIndent + PlanViewFormatting.taskLine(locale, task))
                                                        .facts(taskFacts(locale, task))
                                                        .build(),
                                    null));
            }
        }
        var job = node.leafJob();
        if (job != null) {
            var jobState = taskGlyph(job.status(), ascii) + " "
                                + PlanViewFormatting.shortTaskState(locale, job.status());
            rows.add(TuiRow.laidOut(DETAIL_PREFIX + node.nodeId() + ":job",
                                RowLayout.builder()
                                                    .state(jobState, taskRole(job.status()))
                                                    .title(childIndent + jobLine(locale, job))
                                                    .facts(jobFacts(locale, job))
                                                    .build(),
                                null));
        }
        for (var sub : node.subNodes()) {
            appendNode(rows, sub, depth + 1, locale);
        }
    }

    /**
     * @param status the task's or job's status as the runtime sent it, or {@code null}
     * @return the role the design gives the state cell, or {@code null} for a neutral status
     */
    private static Style.@Nullable Role taskRole(@Nullable String status) {
        if (status == null) {
            return null;
        }
        return switch (status.toLowerCase(Locale.ROOT)) {
            case STATUS_DONE, STATUS_SUBMITTED, OUTCOME_SUCCESS -> Style.Role.DONE;
            case "running", "executing" -> Style.Role.RUNNING;
            case "waiting", "waiting_for_you" -> Style.Role.ATTENTION;
            case STATUS_FAILED, OUTCOME_FAILURE -> Style.Role.DANGER;
            default -> null;
        };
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
    public static boolean outcomeImpliedByState(@Nullable String status, @Nullable String outcome) {
        if (status == null || outcome == null) {
            return false;
        }
        var state = status.trim().toLowerCase(Locale.ROOT);
        var word = outcome.trim().toLowerCase(Locale.ROOT);
        return ((STATUS_DONE.equals(state) || STATUS_SUBMITTED.equals(state)) && OUTCOME_SUCCESS.equals(word))
                            || (STATUS_FAILED.equals(state) && OUTCOME_FAILURE.equals(word));
    }

    private static String taskFacts(String locale, LeafTask task) {
        var parts = new ArrayList<String>(3);
        if (task.durationSeconds() > 0) {
            parts.add(Display.duration(locale, task.durationSeconds()));
        }
        if (task.outcome() != null && !task.outcome().isBlank()
                            && !outcomeImpliedByState(task.status(), task.outcome())) {
            parts.add(PlanViewFormatting.taskOutcome(locale, task.outcome()));
        }
        if (task.offTrack() != null) {
            parts.add(MessageCatalogue.format(locale, "operator.plan.tree.off_track",
                                Map.of("signal", PlanViewFormatting.signal(locale, task.offTrack().signal()))));
        }
        return String.join(PlanViewFormatting.DOT_SEPARATOR, parts);
    }

    private static String jobFacts(String locale, LeafJob job) {
        var parts = new ArrayList<String>(3);
        if (job.durationSeconds() > 0) {
            parts.add(Display.duration(locale, job.durationSeconds()));
        }
        if (job.waitsSlot()) {
            parts.add(MessageCatalogue.format(locale, "plan.leaf.job_waits_slot", Map.of()));
        }
        if (job.outcome() != null && !job.outcome().isBlank()
                            && !outcomeImpliedByState(job.status(), job.outcome())) {
            parts.add(PlanViewFormatting.jobOutcome(locale, job.outcome()));
        }
        return String.join(PlanViewFormatting.DOT_SEPARATOR, parts);
    }

    private RowLayout nodeLine(ProcessNode node, int depth, boolean children, boolean open, String locale) {
        var state = NodeState.fromValue(node.state());
        var indent = CHILD_INDENT.repeat(depth);
        var expand = expandMarker(children, open);
        var stateCell = Glyphs.stateGlyph(state, ascii) + " " + PlanViewFormatting.shortState(locale, state);
        var title = indent + expand + nodeTitle(node, locale);
        return RowLayout.builder()
                            .state(stateCell, roleOf(state))
                            .title(title)
                            .facts(nodeInfo(node, state, locale))
                            .build();
    }

    /**
     * @param state the state of a node
     * @return the role the design gives the state cell, or {@code null} for a state the design does
     *         not colour
     */
    private static Style.@Nullable Role roleOf(NodeState state) {
        return switch (state) {
            case DONE -> Style.Role.DONE;
            case FAILED -> Style.Role.DANGER;
            case RUNNING -> Style.Role.RUNNING;
            case WAITING_FOR_OPERATOR -> Style.Role.ATTENTION;
            default -> null;
        };
    }

    private RowLayout notInPlanLine(ProcessNode node, int depth, String locale) {
        var reason = node.pruneReason() != null && !node.pruneReason().isBlank()
                            ? " (" + PlanViewFormatting.clean(node.pruneReason()).replace('_', ' ') + ")"
                            : "";
        var state = Glyphs.stateGlyph(NodeState.NOT_IN_PLAN, ascii);
        return RowLayout.builder()
                            .state(state, null)
                            .title(CHILD_INDENT.repeat(depth)
                                                + MessageCatalogue.format(locale, "plan.node.state.not_in_plan", Map.of())
                                                + ": " + stripKindTitle(node) + reason)
                            .build();
    }

    private String nodeInfo(ProcessNode node, NodeState state, String locale) {
        var parts = new ArrayList<String>();
        if (state == NodeState.RUNNING && node.currentRun() > 1) {
            parts.add(MessageCatalogue.format(locale, "operator.plan.tree.run",
                                Map.of("run", node.currentRun())));
        }
        if (state == NodeState.DONE && node.runCount() > 1) {
            parts.add(MessageCatalogue.format(locale, "plan.node.state.times",
                                Map.of("count", node.runCount())));
        }
        if (node.durationSeconds() > 0) {
            parts.add(Display.duration(locale, node.durationSeconds()));
        }
        if (node.waitsFor() != null && !node.waitsFor().isBlank()) {
            parts.add(PlanViewFormatting.clean(node.waitsFor()));
        }
        return String.join(PlanViewFormatting.DOT_SEPARATOR, parts);
    }

    private static String expandMarker(boolean children, boolean open) {
        if (!children) {
            return NO_CHILDREN;
        }
        return open ? EXPANDED_MARKER : COLLAPSED;
    }

    private static String jobLine(String locale, LeafJob job) {
        return MessageCatalogue.format(locale, "plan.leaf.job", Map.of(
                            "kind", PlanViewFormatting.clean(job.kind())));
    }

    /**
     * The glyph of a leaf task's or leaf job's status, shared by the full-screen tree and the
     * scrollback of {@code plan <id> --print} so both draw one mapping.
     *
     * @param status the status as the runtime sent it, or {@code null}
     * @return the glyph of the status; the planned glyph for a status it does not know
     */
    public static String taskGlyph(@Nullable String status) {
        return taskGlyph(status, false);
    }

    /**
     * @param status the status as the runtime sent it, or {@code null}
     * @param ascii  whether the locale is not UTF-8, so the glyph comes from the ASCII table
     * @return the glyph of the status; the planned glyph for a status it does not know
     */
    public static String taskGlyph(@Nullable String status, boolean ascii) {
        if (status == null) {
            return Glyphs.stateGlyph(NodeState.PLANNED, ascii);
        }
        return switch (status.toLowerCase(Locale.ROOT)) {
            case STATUS_DONE, STATUS_SUBMITTED -> Glyphs.stateGlyph(NodeState.DONE, ascii);
            // A task at work is `executing` in the design's leaf (16-plan-view.adoc#full-screen-leaf).
            case "running", "executing" -> Glyphs.stateGlyph(NodeState.RUNNING, ascii);
            case "waiting", "waiting_for_you" -> Glyphs.stateGlyph(NodeState.WAITING_FOR_OPERATOR, ascii);
            case STATUS_FAILED -> Glyphs.stateGlyph(NodeState.FAILED, ascii);
            default -> Glyphs.stateGlyph(NodeState.PLANNED, ascii);
        };
    }

    private static String nodeTitle(ProcessNode node, String locale) {
        var title = stripKindTitle(node);
        if (KIND_PHASE.equals(node.kind())) {
            return MessageCatalogue.format(locale, "plan.node.kind.phase", Map.of()) + " " + title;
        }
        if (KIND_SUB_WORKFLOW.equals(node.kind())) {
            return Glyphs.CHILD + " " + MessageCatalogue.format(locale, "plan.node.kind.sub_workflow", Map.of()) + " " + title;
        }
        return title;
    }

    private static String stripKindTitle(ProcessNode node) {
        var title = PlanViewFormatting.clean(node.title());
        if (KIND_PHASE.equals(node.kind())) {
            return stripPrefix(title, KIND_PHASE);
        }
        if (KIND_SUB_WORKFLOW.equals(node.kind())) {
            return stripPrefix(title, "sub-workflow");
        }
        return title;
    }

    private static String stripPrefix(String title, String prefix) {
        return title.regionMatches(true, 0, prefix, 0, prefix.length())
                            ? title.substring(prefix.length()).strip()
                            : title;
    }

    private static boolean hasChildren(ProcessNode node) {
        return !node.subNodes().isEmpty() || !node.leafTasks().isEmpty() || node.leafJob() != null;
    }

}
