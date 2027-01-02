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
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.process.LeafJob;
import de.planmarshall.api.process.LeafTask;
import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.process.ProcessNode;

/**
 * A phase or a step of a plan as its route shows it: once, also where the plan calls it by several
 * entries ({@code execute} and its re-entry). The figures of all entries are one figure
 * ({@code shared/plan-route.adoc#steps}).
 */
final class RouteNode {

    /** What a task of the plan begins with; a question the engine asks a model has no such number. */
    private static final String TASK_ID = "TASK-";
    private static final String KIND_PHASE = "phase";
    private static final String KIND_SUB_WORKFLOW = "sub_workflow";

    private final String id;
    private final String name;
    private final boolean phase;
    private final List<String> ids = new ArrayList<>();
    private final List<RouteNode> steps = new ArrayList<>();
    private final List<LeafTask> leaves = new ArrayList<>();
    private final List<Job> jobs = new ArrayList<>();
    /** Whether it had tasks before those that stand in another step were dropped. */
    private boolean heldTasks;
    private NodeState state;
    private int runs;
    private long seconds;
    private @Nullable String waitsFor;
    private final @Nullable String pruneReason;

    /**
     * A job and the entry it ran in, of which a step called several times has one each.
     *
     * @param nodeId the id of the entry
     * @param job    the job
     */
    record Job(String nodeId, LeafJob job) {
    }

    private RouteNode(ProcessNode node) {
        id = node.nodeId();
        name = nameOf(node);
        phase = KIND_PHASE.equals(node.kind());
        state = NodeState.fromValue(node.state());
        pruneReason = node.pruneReason();
        add(node);
    }

    /**
     * @param nodes the nodes of a process, as the runtime serves them
     * @return the phases, one each in the order they first stand there, and the other parts between them
     */
    static List<RouteNode> of(List<ProcessNode> nodes) {
        var merged = new ArrayList<RouteNode>();
        for (var node : nodes) {
            var known = KIND_PHASE.equals(node.kind()) && NodeState.fromValue(node.state()) != NodeState.NOT_IN_PLAN
                                ? find(merged, entry -> entry.phase && entry.inPlan() && entry.name.equals(nameOf(node)))
                                : null;
            if (known == null) {
                merged.add(new RouteNode(node));
            } else {
                known.join(node);
            }
        }
        merged.forEach(node -> node.dropRepeated(new HashSet<>()));
        return merged;
    }

    /**
     * A task that several entries hold stands once: in the step at work, else in one that failed, else in the first one
     * that holds it, and in the phase itself only where no step does.
     */
    private void dropRepeated(Set<String> seen) {
        heldTasks = !leaves.isEmpty();
        // A step that failed is over where another one is at work, which is where the plan is.
        steps.stream().filter(RouteNode::inPlan)
                            .sorted(Comparator.comparingInt(step -> Math.clamp(rank(step.state), rank(NodeState.RUNNING), rank(NodeState.DONE))))
                            .forEach(step -> step.dropRepeated(seen));
        leaves.removeIf(task -> isTask(task) && !seen.add(task.taskId()));
    }

    private static @Nullable RouteNode find(List<RouteNode> nodes, Predicate<RouteNode> wanted) {
        return nodes.stream().filter(wanted).findFirst().orElse(null);
    }

    private void join(ProcessNode node) {
        var other = NodeState.fromValue(node.state());
        if (rank(other) < rank(state)) {
            state = other;
        }
        add(node);
    }

    private void add(ProcessNode node) {
        ids.add(node.nodeId());
        runs += hasRun(node) ? node.runCount() : 0;
        seconds += node.durationSeconds();
        if (node.waitsFor() != null && !node.waitsFor().isBlank()) {
            waitsFor = PlanViewFormatting.clean(node.waitsFor());
        }
        for (var task : node.leafTasks()) {
            if (leaves.stream().noneMatch(known -> known.taskId().equals(task.taskId()))) {
                leaves.add(task);
            }
        }
        var job = node.leafJob();
        if (job != null) {
            jobs.add(new Job(node.nodeId(), job));
        }
        // Two steps of one entry that share a name are two steps; a step of another entry is the same one.
        var before = List.copyOf(steps);
        for (var sub : node.subNodes()) {
            var known = find(before, step -> step.name.equals(nameOf(sub)));
            if (known == null) {
                steps.add(new RouteNode(sub));
            } else {
                known.join(sub);
            }
        }
    }

    /** An answer that leaves the count out reads as one run, which its time or its state has to confirm. */
    private static boolean hasRun(ProcessNode node) {
        return node.runCount() > 1 || node.durationSeconds() > 0 || switch (NodeState.fromValue(node.state())) {
            case DONE, RUNNING, WAITING_FOR_OPERATOR, FAILED -> true;
            case PLANNED, NOT_TAKEN, NOT_IN_PLAN -> false;
        };
    }

    /** The state of several entries is that of the one that says most about the present. */
    private static int rank(NodeState state) {
        return switch (state) {
            case WAITING_FOR_OPERATOR -> 0;
            case RUNNING -> 1;
            case FAILED -> 2;
            case DONE -> 3;
            case PLANNED -> 4;
            case NOT_TAKEN -> 5;
            case NOT_IN_PLAN -> 6;
        };
    }

    /**
     * A phase is named without the word for its kind, a step without the prefix of its unit:
     * {@code finalize.push-barrier} reads {@code push-barrier} below {@code finalize}.
     */
    private static String nameOf(ProcessNode node) {
        var title = PlanViewFormatting.clean(node.title());
        if (KIND_PHASE.equals(node.kind())) {
            return withoutPrefix(title, "phase ");
        }
        if (KIND_SUB_WORKFLOW.equals(node.kind())) {
            title = withoutPrefix(title, "sub-workflow ");
        }
        int dot = title.indexOf('.');
        boolean unit = dot > 0 && dot < title.length() - 1 && title.chars().noneMatch(Character::isWhitespace);
        return unit ? title.substring(dot + 1) : title;
    }

    private static String withoutPrefix(String title, String prefix) {
        return title.toLowerCase(Locale.ROOT).startsWith(prefix) ? title.substring(prefix.length()).strip() : title;
    }

    String id() {
        return id;
    }

    String name() {
        return name;
    }

    NodeState state() {
        return state;
    }

    int runs() {
        return runs;
    }

    long seconds() {
        return seconds;
    }

    @Nullable
    String waitsFor() {
        return waitsFor;
    }

    @Nullable
    String pruneReason() {
        return pruneReason;
    }

    List<RouteNode> steps() {
        return steps;
    }

    List<LeafTask> leaves() {
        return leaves;
    }

    List<Job> jobs() {
        return jobs;
    }

    boolean phase() {
        return phase;
    }

    boolean inPlan() {
        return state != NodeState.NOT_IN_PLAN;
    }

    /** @return whether the runtime has begun it, whatever became of it */
    boolean begun() {
        return runs > 0 || state == NodeState.DONE || active();
    }

    /** @return whether something of it is at work, waits, or failed */
    boolean active() {
        return state == NodeState.RUNNING || state == NodeState.WAITING_FOR_OPERATOR || state == NodeState.FAILED;
    }

    /** @return whether this is the node, or holds it */
    boolean holds(String nodeId) {
        return ids.contains(nodeId) || steps.stream().anyMatch(step -> step.holds(nodeId));
    }

    /** @return whether one of its entries has the id */
    boolean is(String nodeId) {
        return ids.contains(nodeId);
    }

    /** @return whether it only holds tasks of the plan, which then stand where it would stand */
    boolean onlyTasks() {
        return steps.isEmpty() && jobs.isEmpty() && (heldTasks || !leaves.isEmpty()) && leaves.stream().allMatch(RouteNode::isTask);
    }

    /** @return the tasks of the plan in it and below it, in their order */
    List<LeafTask> tasks() {
        var tasks = new ArrayList<>(leaves.stream().filter(RouteNode::isTask).toList());
        steps.stream().filter(RouteNode::inPlan).forEach(step -> tasks.addAll(step.tasks()));
        return tasks;
    }

    static boolean isTask(LeafTask task) {
        return task.taskId().startsWith(TASK_ID);
    }

    @Override
    public String toString() {
        return name + " " + state;
    }
}
