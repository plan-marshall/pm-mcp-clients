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
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.LeafTask;
import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.process.ProcessEnded;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.process.PruneReason;
import de.planmarshall.api.process.RouteFolds;
import de.planmarshall.api.process.RouteFolds.Line;
import de.planmarshall.api.time.OpenWait;
import de.planmarshall.api.time.PhaseTime;
import de.planmarshall.api.time.TimeGroup;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * The route of a plan: what happened, in its order, with the present at its end, and the template one
 * step away ({@code doc/design/shared/plan-route.adoc}). The full-screen view and {@code plan --print}
 * draw the same lines from here; what is open at first is the table {@link RouteFolds}, a file any
 * client can read, and who draws the lines decides what the person opened or folded since.
 *
 * <p>The rounds of a plan are in no answer of the runtime yet, so each phase stands once, with the number
 * of its runs, and neither a round nor a cause is derived.
 */
final class PlanRoute {

    /** The id of the line that opens the template. */
    static final String ALL_STEPS_ID = "route:all";
    /** The id of the line that says how the plan ended. */
    static final String END_ID = "route:end";
    /** The id of the planning phases that are over, one line together. */
    static final String PLANNING_ID = "route:planning";

    /** What is open and what is folded at first. */
    private static final RouteFolds FOLDS = RouteFolds.TABLE;
    private static final String LANDING = "finalize";
    private static final String COUNT = "count";

    /** What a line of the route is. */
    enum Kind {
        /** A phase, a step, or the planning phases together. */
        NODE,
        /** Steps or tasks of one state, one line together. */
        GROUP,
        /** A task, or a question the engine asks a model. */
        TASK,
        /** The role, the worker, the attempts and the tokens of a task. */
        DETAIL,
        /** One wait, or a job. */
        WAIT,
        /** How the plan ended. */
        END,
        /** The way to the template. */
        ALL_STEPS
    }

    /**
     * One line of the route and what it opens to.
     *
     * @param id    the id of its row
     * @param kind  what it is
     * @param sign  its sign and its word
     * @param name  its name
     * @param facts what stands behind the name, or an empty text
     * @param time  its time, or an empty text
     * @param parts the lines below it
     * @param open  whether it is open at first
     * @param here  whether the plan is in it, for a phase or a step
     */
    record Part(String id, Kind kind, RouteSign sign, String name, String facts, String time, List<Part> parts,
    boolean open, boolean here) {
        /**
         * @param id    the id of its row
         * @param kind  what it is
         * @param sign  its sign and its word
         * @param name  its name
         * @param facts what stands behind the name, or an empty text
         * @param time  its time, or an empty text
         * @param parts the lines below it
         * @param open  whether it is open at first
         * @param here  whether the plan is in it, for a phase or a step
         */
        Part {
            parts = List.copyOf(parts);
        }

        private Part elsewhere(boolean opens) {
            return new Part(id, kind, sign, name, facts, time, parts, opens, false);
        }

        /** @return whether it is at work, waits, or failed */
        boolean active() {
            return sign.role() != null && sign.role() != Style.Role.DONE;
        }

        /** @return whether it leads to what waits for the operator, or is that itself */
        boolean asks() {
            return sign.role() == Style.Role.ATTENTION;
        }

        /** @return whether the operator can fold and unfold it */
        boolean opens() {
            return !parts.isEmpty();
        }
    }

    private final ProcessTree tree;
    private final PlanFacts facts;
    private final Clock clock;
    private final Instant now;
    private final @Nullable ProcessEnded ended;
    private final String locale;
    private final boolean ascii;
    private final List<RouteNode> nodes;
    private final @Nullable RouteNode present;
    private final boolean needsOperator;
    private final boolean atRest;

    /**
     * @param tree   the plan's process
     * @param facts  what is known beside it
     * @param ended  how the plan ended, or {@code null} while it has not
     * @param clock  the clock "now" means
     * @param locale the interface locale
     * @param ascii  whether the lines are written in the ASCII table
     */
    PlanRoute(ProcessTree tree, PlanFacts facts, @Nullable ProcessEnded ended, Clock clock, String locale, boolean ascii) {
        this.tree = Objects.requireNonNull(tree, "tree");
        this.facts = Objects.requireNonNull(facts, "facts");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.now = clock.instant();
        this.ended = ended;
        this.locale = Objects.requireNonNull(locale, "locale");
        this.ascii = ascii;
        this.nodes = RouteNode.of(tree.nodes());
        this.present = ended != null ? null : presentOf(nodes, tree);
        var state = tree.phaseState().toLowerCase(Locale.ROOT);
        this.needsOperator = Set.of("held", "waiting", "waiting_for_you", "waiting_for_operator").contains(state)
                            || facts.waits().stream().anyMatch(wait -> wait.knownGroup() == TimeGroup.OPERATOR)
                            || nodes.stream().anyMatch(node -> node.state() == NodeState.WAITING_FOR_OPERATOR);
        this.atRest = needsOperator || "paused".equals(state);
    }

    private static @Nullable RouteNode presentOf(List<RouteNode> nodes, ProcessTree tree) {
        var path = tree.currentPositionPath();
        return nodes.stream().filter(node -> !path.isEmpty() && node.holds(path.getFirst())).findFirst()
                            .or(() -> nodes.stream().filter(RouteNode::inPlan)
                                                .filter(node -> node.state() == NodeState.WAITING_FOR_OPERATOR
                                                                    || node.state() == NodeState.RUNNING)
                                                .findFirst())
                            .orElse(null);
    }

    /**
     * @param tasks tasks of a plan
     * @return how many of them are done
     */
    static long doneOf(List<LeafTask> tasks) {
        return tasks.stream().filter(PlanRoute::isDone).count();
    }

    /** @return the name of the phase the plan is in, as the route names it */
    String phaseName() {
        return present == null ? PlanViewFormatting.clean(tree.currentPhase()) : present.name();
    }

    /** @return the tasks of the phase the plan is in */
    List<LeafTask> phaseTasks() {
        return present == null ? List.of() : present.tasks();
    }

    /** @return the task that is at work, or {@code null} */
    @Nullable
    LeafTask runningTask() {
        return phaseTasks().stream().filter(task -> stateOf(task) == NodeState.RUNNING).findFirst().orElse(null);
    }

    /** @return whether the plan has builds to run and none of them has a slot yet */
    boolean buildWaitsForASlot() {
        var builds = new ArrayList<RouteNode.Job>();
        nodes.forEach(node -> addBuilds(builds, node));
        return !builds.isEmpty() && builds.stream().allMatch(entry -> entry.job().waitsSlot());
    }

    private void addBuilds(List<RouteNode.Job> builds, RouteNode node) {
        node.jobs().stream().filter(entry -> entry.job().waitsSlot() || stateOf(entry.job().status()) == NodeState.RUNNING)
                            .forEach(builds::add);
        node.steps().forEach(step -> addBuilds(builds, step));
    }

    /** @return the name of the step the plan stands in, or {@code null} where it stands in none */
    @Nullable
    String stepName() {
        var path = tree.currentPositionPath();
        for (int index = path.size() - 1; index > 0; index--) {
            var step = nodeOf(nodes, path.get(index));
            if (step != null && !step.phase() && !step.onlyTasks()) {
                return step.name();
            }
        }
        return null;
    }

    /**
     * Finds the line the plan stands on: down the open lines of its phase to the task, the question or the
     * wait that speaks for it.
     *
     * @param parts the lines of the route, or those of all steps
     * @return the lines from the phase down to where the plan is, empty where nothing of it goes on
     */
    List<Part> position(List<Part> parts) {
        var way = new ArrayList<Part>();
        var next = parts.stream().filter(Part::here).findFirst().orElse(null);
        while (next != null) {
            way.add(next);
            next = below(next);
        }
        return way;
    }

    private @Nullable Part below(Part part) {
        var path = tree.currentPositionPath();
        var onPath = part.parts().stream().filter(below -> below.kind() == Kind.TASK
                            && path.contains(below.id().substring(PlanViewLevel.TASK_PREFIX.length()))).findFirst();
        return onPath.or(() -> part.parts().stream().filter(Part::here).findFirst())
                            .or(() -> part.parts().stream().filter(below -> below.kind() == Kind.WAIT).findFirst())
                            .or(() -> part.parts().stream().filter(below -> below.kind() == Kind.TASK && below.active()).findFirst())
                            .orElse(null);
    }

    private static @Nullable RouteNode nodeOf(List<RouteNode> nodes, String nodeId) {
        for (var node : nodes) {
            if (node.is(nodeId)) {
                return node;
            }
            var below = nodeOf(node.steps(), nodeId);
            if (below != null) {
                return below;
            }
        }
        return null;
    }

    /** @return the lines of the route, the last of them the way to the template */
    List<Part> route() {
        var parts = new ArrayList<Part>();
        var phases = nodes.stream().filter(this::onTheRoute).toList();
        int planned = 0;
        while (planned < phases.size() && isPlanningDone(phases.get(planned))) {
            planned++;
        }
        if (planned >= FOLDS.oneLineFrom()) {
            parts.add(planning(phases.subList(0, planned)));
        } else {
            planned = 0;
        }
        int at = present == null ? phases.size() : phases.indexOf(present);
        for (int index = planned; index < phases.size(); index++) {
            parts.add(phase(phases.get(index), index > at));
        }
        if (ended != null) {
            parts.add(end(ended.outcome(), ended.reason(), ended.endedAt()));
        }
        parts.add(new Part(ALL_STEPS_ID, Kind.ALL_STEPS, RouteSign.fold(ascii), text("plan.route.all_steps", Map.of()),
                            "", "", List.of(), false, false));
        return parts;
    }

    /** A plan that is over shows what happened; what it never came to stands with all steps. */
    private boolean onTheRoute(RouteNode node) {
        if (!node.inPlan()) {
            return false;
        }
        if (!node.phase()) {
            return node == present || node.state() == NodeState.FAILED;
        }
        return ended == null || node.begun();
    }

    private boolean isPlanningDone(RouteNode node) {
        return node != present && node.state() == NodeState.DONE && FOLDS.planningPhases().contains(node.name());
    }

    private Part planning(List<RouteNode> phases) {
        var names = phases.stream().map(RouteNode::name).toList();
        var name = text("plan.route.names", Map.of("first", String.join(", ", names.subList(0, names.size() - 1)),
                            "last", names.getLast()));
        long seconds = phases.stream().mapToLong(this::secondsOf).sum();
        return new Part(PLANNING_ID, Kind.NODE, RouteSign.of(NodeState.DONE, ascii), name, "", duration(seconds),
                            phases.stream().map(node -> phase(node, false)).toList(),
                            FOLDS.opens(Line.PLANNING_DONE), false);
    }

    private Part phase(RouteNode node, boolean afterThePresent) {
        if (node == present) {
            return presentPhase(node);
        }
        var told = new ArrayList<String>();
        if (node.runs() > 1) {
            told.add(runs(node.runs()));
        }
        if (afterThePresent && node.begun() && !node.active()) {
            told.add(text("plan.route.again", Map.of()));
            return new Part(rowId(node), Kind.NODE, RouteSign.toCome(ascii), node.name(), joined(told),
                                duration(secondsOf(node)), over(node, true), FOLDS.opens(Line.PHASE_OVER), false);
        }
        int tasks = node.tasks().size();
        if (tasks > 0 && node.begun()) {
            told.add(text("plan.node.tasks_count", Map.of(COUNT, tasks)));
        }
        var sign = node.state() == NodeState.PLANNED ? RouteSign.toCome(ascii) : RouteSign.of(node.state(), ascii);
        return new Part(rowId(node), Kind.NODE, sign, node.name(), joined(told), duration(secondsOf(node)),
                            node.begun() ? over(node, true) : List.of(), FOLDS.opens(Line.PHASE_OVER), false);
    }

    private Part presentPhase(RouteNode node) {
        var told = new ArrayList<String>();
        if (node.runs() > 1) {
            told.add(text("plan.node.state.running_run", Map.of("run", node.runs())));
        }
        var tasks = node.tasks();
        if (!tasks.isEmpty()) {
            told.add(text("overview.progress.tasks", Map.of("done", doneOf(tasks),
                                "total", tasks.size())));
        }
        addWaitsFor(told, node);
        var entered = facts.resource() == null ? null : facts.resource().phaseEnteredAt();
        // A phase cannot have begun after the moment its times were read: then the phase's own time counts.
        var time = entered == null || facts.time() == null || entered.isAfter(facts.time().asOf()) ? duration(node.seconds())
                            : PlanWaits.lasting(locale, facts.since(entered, now));
        var parts = new ArrayList<>(inside(node, true));
        if (!waitsHaveAPlace(node)) {
            parts.addAll(waits());
        }
        return new Part(rowId(node), Kind.NODE, onThePath(node), node.name(), joined(told), time, parts,
                            FOLDS.opens(Line.POSITION), true);
    }

    /** What the process itself says it waits for, where the plan's time does not name the waits. */
    private void addWaitsFor(List<String> told, RouteNode node) {
        if (node.waitsFor() != null && facts.waits().isEmpty()) {
            told.add(text("plan.view.waits_for", Map.of("what", node.waitsFor())));
        }
    }

    private RouteSign onThePath(RouteNode node) {
        if (node.state() == NodeState.FAILED) {
            return RouteSign.of(NodeState.FAILED, ascii);
        }
        return atRest ? RouteSign.here(needsOperator, ascii) : RouteSign.of(NodeState.RUNNING, ascii);
    }

    /** What a phase that is over opens to: its steps of more than five seconds, and its tasks, those of its steps too. */
    private List<Part> over(RouteNode node, boolean withTasks) {
        var parts = new ArrayList<Part>();
        for (var step : node.steps()) {
            if (step.inPlan() && step.begun() && !step.onlyTasks()
                                && (step.seconds() > FOLDS.shortStepSeconds() || step.state() == NodeState.FAILED)) {
                parts.add(step(step, over(step, false), false));
            }
        }
        if (withTasks) {
            node.tasks().forEach(task -> parts.add(task(task)));
        }
        return parts;
    }

    /** What stands in the phase or the step the plan is in, what is done and what is open each on one line. */
    private List<Part> inside(RouteNode node, boolean withTasks) {
        var steps = node.steps().stream().filter(RouteNode::inPlan).filter(step -> !step.onlyTasks()).toList();
        var done = steps.stream().filter(step -> step.state() == NodeState.DONE && !isOnThePath(step)).toList();
        var active = steps.stream().filter(step -> step.active() || isOnThePath(step)).toList();
        var open = steps.stream().filter(step -> !done.contains(step) && !active.contains(step)).toList();
        var parts = new ArrayList<Part>();
        if (done.size() >= FOLDS.oneLineFrom()) {
            parts.add(stepsDone(node, done));
        } else {
            done.forEach(step -> parts.add(step(step, over(step, false), false)));
        }
        var tasks = withTasks ? node.tasks() : List.<LeafTask>of();
        addTasksDone(parts, node, tasks);
        var at = at(active);
        active.forEach(step -> parts.add(activeStep(step, at.contains(step))));
        // A question the engine asks a model is a step, and stands on a line while it is asked.
        node.leaves().stream().filter(leaf -> !RouteNode.isTask(leaf) && isActive(leaf)).forEach(leaf -> parts.add(task(leaf)));
        node.jobs().stream().filter(entry -> entry.job().waitsSlot() || isActive(stateOf(entry.job().status())))
                            .forEach(entry -> parts.add(job(entry)));
        addTasksOpen(parts, node, tasks);
        if (!open.isEmpty()) {
            parts.add(stepsOpen(node, open));
        }
        return parts;
    }

    /** Where among the steps at work the plan is: on its path, else what goes on, else what failed. */
    private List<RouteNode> at(List<RouteNode> active) {
        var onPath = active.stream().filter(this::isOnThePath).toList();
        if (!onPath.isEmpty()) {
            return onPath;
        }
        var going = active.stream().filter(step -> step.state() != NodeState.FAILED).toList();
        return going.isEmpty() ? active : going;
    }

    private Part activeStep(RouteNode node, boolean here) {
        var parts = new ArrayList<>(inside(node, false));
        if (waitsStandAt(node)) {
            parts.addAll(waits());
        }
        var step = step(node, parts, true);
        // A step that failed while the plan goes on beside it is no place of the plan, and is folded as one that is over.
        var opens = node.state() == NodeState.FAILED ? FOLDS.opens(Line.STEP_OVER) : step.open();
        return here ? step : step.elsewhere(opens);
    }

    private Part step(RouteNode node, List<Part> parts, boolean active) {
        var told = new ArrayList<String>();
        if (node.runs() > 1) {
            told.add(Glyphs.TIMES + node.runs());
        }
        if (active) {
            addWaitsFor(told, node);
        }
        var onPath = active && isOnThePath(node);
        var here = facts.time() == null || facts.time().now() == null ? null : facts.time().now();
        var time = here != null && node.is(here.nodeId()) ? facts.since(here.enteredAt(), now).toSeconds() : node.seconds();
        return new Part(rowId(node), Kind.NODE, onPath ? onThePath(node) : RouteSign.of(node.state(), ascii), node.name(),
                            joined(told), duration(time), parts, FOLDS.opens(lineOf(node, active)), active);
    }

    private static Line lineOf(RouteNode node, boolean active) {
        if (active) {
            return Line.POSITION;
        }
        return node.phase() ? Line.PHASE_OVER : Line.STEP_OVER;
    }

    private Part stepsDone(RouteNode node, List<RouteNode> done) {
        var longest = done.stream().max(Comparator.comparingLong(RouteNode::seconds)).orElseThrow();
        var name = text("plan.route.steps_done", Map.of(COUNT, done.size(), "name", longest.name(),
                            "duration", Display.duration(locale, longest.seconds())));
        long seconds = done.stream().mapToLong(RouteNode::seconds).sum();
        return new Part("done:" + node.id(), Kind.GROUP, RouteSign.of(NodeState.DONE, ascii), name, "", duration(seconds),
                            done.stream().filter(step -> step.seconds() > FOLDS.shortStepSeconds())
                                                .map(step -> step(step, over(step, false), false)).toList(),
                            FOLDS.opens(Line.STEPS_DONE), false);
    }

    private Part stepsOpen(RouteNode node, List<RouteNode> open) {
        var name = text("plan.route.steps_open", Map.of(COUNT, open.size(),
                            "landing", LANDING.equals(node.name()) ? "yes" : "no"));
        return new Part("open:" + node.id(), Kind.GROUP, RouteSign.of(NodeState.PLANNED, ascii), name, "", "",
                            open.stream().map(step -> notRun(step, List.of())).toList(), FOLDS.opens(Line.STEPS_NOT_REACHED), false);
    }

    private Part notRun(RouteNode node, List<Part> parts) {
        var sign = RouteSign.of(node.state(), ascii);
        return new Part(rowId(node), Kind.NODE, sign, node.name(), word(sign), "", parts, false, false);
    }

    private void addTasksDone(List<Part> parts, RouteNode node, List<LeafTask> tasks) {
        var done = tasks.stream().filter(PlanRoute::isDone).toList();
        if (done.size() < FOLDS.oneLineFrom()) {
            done.forEach(task -> parts.add(task(task)));
            return;
        }
        long seconds = done.stream().mapToLong(LeafTask::durationSeconds).sum();
        parts.add(new Part("tasks:" + node.id(), Kind.GROUP, RouteSign.of(NodeState.DONE, ascii),
                            text("plan.route.tasks_done", Map.of(COUNT, done.size())), "", duration(seconds),
                            done.stream().map(this::task).toList(), FOLDS.opens(Line.TASKS_DONE), false));
    }

    private void addTasksOpen(List<Part> parts, RouteNode node, List<LeafTask> tasks) {
        tasks.stream().filter(PlanRoute::isActive).forEach(task -> parts.add(task(task)));
        var open = tasks.stream().filter(task -> !isDone(task) && !isActive(task)).toList();
        if (open.isEmpty()) {
            return;
        }
        parts.add(task(open.getFirst()));
        var more = open.subList(1, open.size());
        if (more.size() < FOLDS.oneLineFrom()) {
            more.forEach(task -> parts.add(task(task)));
            return;
        }
        parts.add(new Part("more:" + node.id(), Kind.GROUP, RouteSign.toDo(ascii),
                            text("plan.route.tasks_more", Map.of(COUNT, more.size())), "", "",
                            more.stream().map(this::task).toList(), FOLDS.opens(Line.TASKS_MORE), false));
    }

    private Part task(LeafTask task) {
        var state = stateOf(task);
        var sign = state == NodeState.PLANNED ? RouteSign.toDo(ascii) : RouteSign.of(state, ascii);
        if (state == NodeState.WAITING_FOR_OPERATOR) {
            sign = sign.saying("plan.route.word.waits");
        }
        // The off-track signal stands first behind the name, so a narrow row cuts it last (CR2-074).
        var told = new ArrayList<String>();
        if (task.offTrack() != null) {
            told.add(text("operator.plan.tree.off_track",
                                Map.of("signal", PlanViewFormatting.signal(locale, task.offTrack().signal()))));
        }
        if (task.outcome() != null && !task.outcome().isBlank()
                            && !PlanViewLevel.outcomeImpliedByState(task.status(), task.outcome())) {
            told.add(PlanViewFormatting.taskOutcome(locale, task.outcome()));
        }
        var id = PlanViewLevel.TASK_PREFIX + task.taskId();
        var detail = new Part("detail:" + id, Kind.DETAIL, sign.saying(""), taskDetail(task), "", "", List.of(), false, false);
        return new Part(id, Kind.TASK, sign, PlanViewFormatting.clean(task.taskId()) + " "
                            + PlanViewFormatting.clean(task.role()), joined(told), duration(taskSeconds(task)), List.of(detail),
                            FOLDS.opens(Line.TASK), false);
    }

    private long taskSeconds(LeafTask task) {
        if (stateOf(task) != NodeState.RUNNING) {
            return task.durationSeconds();
        }
        return facts.waits().stream().filter(wait -> wait.knownGroup() == TimeGroup.MODELS && names(wait, task.taskId()))
                            .findFirst().map(wait -> facts.since(wait.since(), now).toSeconds()).orElse(task.durationSeconds());
    }

    private static boolean names(OpenWait wait, String taskId) {
        var subject = wait.subject();
        return subject != null && subject.address() != null && (subject.address() + "/").contains("/tasks/" + taskId + "/");
    }

    private String taskDetail(LeafTask task) {
        var line = text("plan.leaf.task", Map.of("role", PlanViewFormatting.clean(task.role()),
                            "harness", PlanViewFormatting.clean(task.harness()), "model", PlanViewFormatting.clean(task.model()),
                            "attempt", task.attempt()));
        return task.tokensSoFar() > 0
                            ? joined(List.of(line, text("common.tokens.total",
                            Map.of("figure", PlanViewFormatting.figure(locale, task.tokensSoFar())))))
                            : line;
    }

    private Part job(RouteNode.Job entry) {
        var job = entry.job();
        var told = new ArrayList<String>();
        if (job.waitsSlot()) {
            told.add(text("plan.leaf.job_waits_slot", Map.of()));
        }
        if (job.outcome() != null && !job.outcome().isBlank()
                            && !PlanViewLevel.outcomeImpliedByState(job.status(), job.outcome())) {
            told.add(PlanViewFormatting.jobOutcome(locale, job.outcome()));
        }
        var state = stateOf(job.status());
        return new Part("job:" + entry.nodeId(), Kind.WAIT,
                            state == NodeState.PLANNED ? RouteSign.toDo(ascii) : RouteSign.of(state, ascii),
                            text("plan.leaf.job", Map.of("kind", PlanViewFormatting.clean(job.kind()))), joined(told),
                            duration(job.durationSeconds()), List.of(), false, false);
    }

    /** One line for each thing the plan waits for, but for the model whose task stands there already. */
    private List<Part> waits() {
        var parts = new ArrayList<Part>();
        for (var wait : facts.waits()) {
            var group = wait.knownGroup();
            if (group != null && Set.of(TimeGroup.OPERATOR, TimeGroup.BUILD, TimeGroup.EXTERNAL, TimeGroup.OTHER_WORK)
                                .contains(group)) {
                var told = new ArrayList<String>();
                if (wait.expected() != null) {
                    told.add(text("common.time.expected", Map.of("duration",
                                        Display.duration(locale, wait.expected().toSeconds()))));
                }
                var changed = wait.lastChange();
                if (changed != null) {
                    told.add(text("common.time.last_change", Map.of("time", ago(facts.since(changed, now)))));
                }
                parts.add(new Part("wait:" + parts.size(), Kind.WAIT, RouteSign.waits(group, ascii),
                                    PlanWaits.name(locale, wait, facts), joined(told),
                                    PlanWaits.lasting(locale, facts.since(wait.since(), now)), List.of(), false, false));
            }
        }
        return parts;
    }

    private String ago(Duration age) {
        long minutes = age.toMinutes();
        if (minutes < 1) {
            return text("common.time.just_now", Map.of());
        }
        return minutes < 60 ? text("common.time.minutes", Map.of(COUNT, minutes))
                            : text("common.time.hours", Map.of(COUNT, age.toHours()));
    }

    /** The waits stand below the step the runtime names, which a step that only holds tasks is not. */
    private boolean waitsStandAt(RouteNode node) {
        var time = facts.time();
        return time != null && time.now() != null && node.is(time.now().nodeId());
    }

    private boolean waitsHaveAPlace(RouteNode phase) {
        var time = facts.time();
        if (time == null || time.now() == null) {
            return true;
        }
        var node = nodeOf(phase.steps(), time.now().nodeId());
        return node != null && !node.onlyTasks() && node.inPlan() && reached(phase, node);
    }

    /** Whether every step above the node is one the route draws as at work. */
    private boolean reached(RouteNode above, RouteNode node) {
        return above.steps().stream().anyMatch(step -> (step.active() || isOnThePath(step))
                            && (step == node || reached(step, node)));
    }

    private boolean isOnThePath(RouteNode node) {
        return tree.currentPositionPath().stream().anyMatch(node::is);
    }

    private Part end(String outcome, @Nullable String reason, @Nullable Instant endedAt) {
        var sign = PlanEnd.sign(outcome, ascii);
        var when = endedAt == null ? "" : Display.time(locale, endedAt, Display.TimeStyle.SHORT, clock);
        return new Part(END_ID, Kind.END, sign, PlanEnd.word(locale, outcome),
                            reason == null ? "" : OverviewFormatting.clean(reason), when, List.of(), false, false);
    }

    /** @return every phase once in the order of the process, and the parts that are not in this plan at the end */
    List<Part> allSteps() {
        var parts = new ArrayList<Part>();
        nodes.stream().filter(RouteNode::inPlan).filter(RouteNode::phase).forEach(node -> parts.add(template(node)));
        nodes.stream().filter(RouteNode::inPlan).filter(node -> !node.phase()).forEach(node -> parts.add(template(node)));
        var left = new ArrayList<RouteNode>();
        collectLeftOut(nodes, left);
        if (!left.isEmpty()) {
            parts.add(leftOut(left));
        }
        return parts;
    }

    private Part template(RouteNode node) {
        var parts = new ArrayList<Part>();
        node.steps().stream().filter(RouteNode::inPlan).forEach(step -> parts.add(template(step)));
        node.leaves().forEach(task -> parts.add(task(task)));
        node.jobs().forEach(entry -> parts.add(job(entry)));
        if (!node.begun()) {
            return notRun(node, parts);
        }
        // Where the runtime names no path, a step that goes on is where the plan is, as on the route.
        var going = tree.currentPositionPath().isEmpty() && !node.phase() && !node.onlyTasks()
                            && node.active() && node.state() != NodeState.FAILED;
        var active = node == present || isOnThePath(node) || going;
        var step = step(node, parts, active);
        return node == present ? new Part(step.id(), step.kind(), step.sign(), step.name(), step.facts(),
                            duration(secondsOf(node)), step.parts(), step.open(), true) : step;
    }

    private static void collectLeftOut(List<RouteNode> nodes, List<RouteNode> left) {
        for (var node : nodes) {
            if (node.inPlan()) {
                collectLeftOut(node.steps(), left);
            } else {
                left.add(node);
            }
        }
    }

    /** The reason by its wire value, however the runtime spelled it; empty where it gave none. */
    private static String reasonOf(RouteNode node) {
        var raw = PlanViewFormatting.clean(node.pruneReason());
        var known = PruneReason.fromValue(raw);
        return known == null ? raw : known.value();
    }

    private Part leftOut(List<RouteNode> left) {
        // The id of a reason's line is the same in both languages, as the folds are kept by it.
        var byReason = left.stream().collect(Collectors.groupingBy(
                            PlanRoute::reasonOf, LinkedHashMap::new,
                            Collectors.toList()));
        var sign = RouteSign.of(NodeState.NOT_IN_PLAN, ascii).saying("plan.node.state.short.not_in_plan");
        var parts = new ArrayList<Part>();
        for (var entry : byReason.entrySet()) {
            var names = entry.getValue().stream().map(node -> new Part(rowId(node), Kind.NODE, sign, node.name(), "", "",
                                List.of(), false, false)).toList();
            var reason = PlanViewFormatting.pruneReason(locale, entry.getKey());
            if (reason.isEmpty()) {
                parts.addAll(names);
            } else {
                parts.add(new Part("left:reason:" + entry.getKey(), Kind.GROUP, sign, reason,
                                    Integer.toString(names.size()), "", names, FOLDS.opens(Line.NOT_IN_PLAN), false));
            }
        }
        return new Part("left:all", Kind.GROUP, sign, text("plan.not_in_plan.group", Map.of()),
                            Integer.toString(left.size()), "", parts, FOLDS.opens(Line.NOT_IN_PLAN), false);
    }

    /** The time of all runs of a phase, which the plan's time carries where the runtime serves it. */
    private long secondsOf(RouteNode node) {
        var time = facts.time();
        return time == null || !node.phase() ? node.seconds()
                            : time.phases().stream().filter(phase -> node.name().equals(phase.phase())).findFirst()
                            .map(PhaseTime::total).map(Duration::toSeconds).orElse(node.seconds());
    }

    private String runs(int count) {
        return text("plan.node.run", Map.of(COUNT, count));
    }

    private String duration(long seconds) {
        return seconds > 0 ? Display.duration(locale, seconds) : "";
    }

    private String word(RouteSign sign) {
        var key = sign.wordKey();
        return key == null || key.isEmpty() ? "" : text(key, Map.of());
    }

    private String text(String key, Map<String, Object> values) {
        return MessageCatalogue.format(locale, key, values);
    }

    private static String joined(List<String> parts) {
        return String.join(Glyphs.SEP, parts);
    }

    private static String rowId(RouteNode node) {
        return PlanViewLevel.NODE_PREFIX + node.id();
    }

    private static NodeState stateOf(LeafTask task) {
        return stateOf(task.status());
    }

    static NodeState stateOf(@Nullable String status) {
        return switch (status == null ? "" : status.toLowerCase(Locale.ROOT)) {
            case "done", "submitted", "success" -> NodeState.DONE;
            case "running", "executing", "waits_slot" -> NodeState.RUNNING;
            case "waiting", "waiting_for_you" -> NodeState.WAITING_FOR_OPERATOR;
            case "failed" -> NodeState.FAILED;
            case "not_taken" -> NodeState.NOT_TAKEN;
            default -> NodeState.PLANNED;
        };
    }

    private static boolean isDone(LeafTask task) {
        return stateOf(task) == NodeState.DONE;
    }

    private static boolean isActive(LeafTask task) {
        return isActive(stateOf(task));
    }

    private static boolean isActive(NodeState state) {
        return state == NodeState.RUNNING || state == NodeState.WAITING_FOR_OPERATOR || state == NodeState.FAILED;
    }
}
