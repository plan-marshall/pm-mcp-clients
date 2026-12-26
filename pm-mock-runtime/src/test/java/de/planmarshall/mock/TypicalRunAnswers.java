/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;

/**
 * What the mock answers in the states of the scenario {@code typical-run}, and how its tests read an answer.
 */
@UtilityClass
class TypicalRunAnswers {

    static final String PLAN = "offline-queue";
    static final List<String> STATES = List.of("execute.early", "execute.build-running",
            "decision.while-build-runs", "finalize.concurrent-wait", "plan.paused", "plan.paused-with-question",
            "loop-back.third", "machine.slept", "plan.held", "merge.mutex", "ended.merged", "ended.handed-back",
            "time.unmeasured", "time.unmeasured-running");
    static final Set<String> ENDED = Set.of("ended.merged", "ended.handed-back", "time.unmeasured");

    static final String STATUS = "/api/v1/status";
    static final String MACHINE = "/api/v1/machine";
    static final String NEEDS_OPERATOR = MACHINE + "/needs-operator";
    static final String REPORTS = "/api/v1/reports";
    static final String PROJECTS = "/api/v1/projects";
    static final String PROJECT = PROJECTS + "/ferry-booking";
    static final String ENDED_WORK = PROJECT + "/ended";
    static final String EPIC = "/api/v1/epics/offline-bookings";
    static final String EPIC_PROCESS = EPIC + "/process";
    static final String TIMELINE = plan(PLAN) + "/timeline";

    static final String PLANS = "plans";
    static final String PLAN_ID = "plan_id";
    static final String NODE_ID = "node_id";
    static final String TIME = "time";
    static final String SPLIT = "split";
    static final String UNMEASURED = "unmeasured";

    /**
     * The answers of one state.
     *
     * @param byPath     each answer by the path it was asked at
     * @param unanswered the paths that were asked and gave no answer
     */
    record Answers(Map<String, Map<String, Object>> byPath, List<String> unanswered) {

        Map<String, Object> get(String path) {
            return Objects.requireNonNull(byPath.get(path), path);
        }

        /** The answer at a path, or an empty one where the mock gave none. */
        Map<String, Object> find(String path) {
            return byPath.getOrDefault(path, Map.of());
        }

        /** The same answers with a fault planted into one of them. */
        Answers with(String path, Consumer<Map<String, Object>> fault) {
            var answer = copy(get(path));
            fault.accept(answer);
            var changed = new LinkedHashMap<>(byPath);
            changed.put(path, answer);
            return new Answers(changed, unanswered);
        }

        /** The plans that have a time, those that ended among them; a deleted plan has none. */
        List<String> plans() {
            return planIds(byPath.get(PROJECT), byPath.get(ENDED_WORK), byPath.get(EPIC)).stream()
                    .filter(id -> find(plan(id)).containsKey(TIME)).toList();
        }

        /** The time of a plan. */
        Map<String, Object> time(String planId) {
            return child(get(plan(planId)), TIME);
        }

        /** The rows of running work, by the plan they stand for. */
        Map<String, Map<String, Object>> rows() {
            return children(get(PROJECT), PLANS).stream()
                    .collect(Collectors.toMap(row -> text(row, PLAN_ID), row -> row));
        }
    }

    static String plan(String planId) {
        return "/api/v1/plans/" + planId;
    }

    static String process(String planId) {
        return plan(planId) + "/process";
    }

    static String report(String planId) {
        return plan(planId) + "/completion";
    }

    static String actions(String planId) {
        return plan(planId) + "/actions";
    }

    /**
     * @return the answers of every state, in the order of {@link #STATES}
     * @throws Exception if the mock does not start or does not answer
     */
    static Map<String, Answers> readEveryState() throws Exception {
        var served = new LinkedHashMap<String, Answers>();
        try (var runtime = MockRuntime.start("typical-run")) {
            for (var state : STATES) {
                runtime.goToState(state);
                served.put(state, read(runtime));
            }
        }
        return served;
    }

    private static Answers read(MockRuntime runtime) throws Exception {
        var answers = new Answers(new LinkedHashMap<>(), new ArrayList<>());
        for (var path : List.of(STATUS, MACHINE, NEEDS_OPERATOR, REPORTS, PROJECTS, PROJECT, ENDED_WORK, EPIC,
                EPIC_PROCESS, TIMELINE)) {
            ask(runtime, path, answers);
        }
        for (var id : planIds(answers.get(PROJECT), answers.get(ENDED_WORK), answers.get(EPIC))) {
            ask(runtime, plan(id), answers);
            ask(runtime, process(id), answers);
            ask(runtime, answers.rows().containsKey(id) ? actions(id) : report(id), answers);
        }
        for (var link : links(answers)) {
            ask(runtime, link, answers);
        }
        return answers;
    }

    /** Where the answers lead besides: to what waits, to a report, to the work of a task and to what a wait awaits. */
    static Set<String> links(Answers answers) {
        var items = children(answers.get(NEEDS_OPERATOR), "items").stream().map(item -> item.get("link"));
        var reports = children(answers.get(REPORTS), "items").stream().map(report -> report.get("detail_link"));
        var tasks = answers.plans().stream().flatMap(id -> nodes(answers.get(process(id))).stream())
                .flatMap(node -> children(node, "leaf_tasks").stream()).map(task -> task.get("activity_link"));
        var awaited = answers.plans().stream().flatMap(id -> openWaits(answers.time(id)).stream())
                .filter(wait -> wait.containsKey("subject")).map(wait -> child(wait, "subject").get("link"));
        return Stream.of(items, reports, tasks, awaited).flatMap(links -> links).filter(Objects::nonNull)
                .map(Object::toString).filter(link -> link.startsWith("/api/"))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static void ask(MockRuntime runtime, String path, Answers answers) throws Exception {
        if (answers.byPath().containsKey(path) || answers.unanswered().contains(path)) {
            return;
        }
        var response = new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.get(path).withHeader("Authorization", "Bearer " + runtime.token()));
        if (response.status() == 200) {
            var answer = JsonTree.parse(response.bodyText());
            // The holds of a plan are answered as a list: it stands in the answers as the items of an object.
            answers.byPath().put(path, answer instanceof List<?> ? Map.of("items", answer) : object(answer));
        } else {
            answers.unanswered().add(path);
        }
    }

    /** The plans a client can reach from the project, its ended work and its epic; a staged one has no address yet. */
    private static Set<String> planIds(@Nullable Map<String, Object> project, @Nullable Map<String, Object> ended,
            @Nullable Map<String, Object> epic) {
        var running = children(object(project), PLANS).stream().map(row -> text(row, PLAN_ID));
        var over = children(object(ended), "items").stream().map(item -> text(item, "id"));
        var ofTheEpic = children(object(epic), "workstreams").stream()
                .flatMap(stream -> children(stream, "rows").stream())
                .filter(row -> !"staged".equals(text(row, "status"))).map(row -> text(row, PLAN_ID));
        return Stream.of(running, over, ofTheEpic).flatMap(ids -> ids)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static Map<String, Object> copy(Map<String, Object> tree) {
        try {
            return object(JsonTree.parse(JsonTree.write(tree)));
        } catch (IOException e) {
            throw new AssertionError("a served answer is no JSON", e);
        }
    }

    static Map<String, Object> child(Map<String, Object> parent, String name) {
        return object(parent.get(name));
    }

    static List<Map<String, Object>> children(Map<String, Object> parent, String name) {
        return parent.get(name) instanceof List<?> list
                ? list.stream().map(TypicalRunAnswers::object).toList()
                : List.of();
    }

    @SuppressWarnings("unchecked") // a JSON object has text keys, and the tests change a copy in place
    private static Map<String, Object> object(@Nullable Object tree) {
        return (Map<String, Object>) Objects.requireNonNull(tree, "a JSON object");
    }

    static String text(Map<String, Object> object, String name) {
        return Objects.requireNonNull(JsonTree.string(object, name), name);
    }

    static long seconds(Map<String, Object> object, String name) {
        return Objects.requireNonNull(JsonTree.number(object, name), name).longValue();
    }

    /** A figure in seconds, which the wire gives with up to three decimals. */
    static Duration duration(Map<String, Object> object, String name) {
        var figure = Objects.requireNonNull(JsonTree.number(object, name), name);
        return Duration.ofMillis(new BigDecimal(figure.toString()).movePointRight(3).longValueExact());
    }

    static Duration sum(Stream<Duration> durations) {
        return durations.reduce(Duration.ZERO, Duration::plus);
    }

    /** Every node of a process, each before the ones below it. */
    static List<Map<String, Object>> nodes(Map<String, Object> process) {
        var found = new ArrayList<Map<String, Object>>();
        collect(children(process, "nodes"), found);
        return found;
    }

    private static void collect(List<Map<String, Object>> level, List<Map<String, Object>> found) {
        for (var node : level) {
            found.add(node);
            collect(children(node, "sub_nodes"), found);
        }
    }

    /** The node with an id, wherever it stands in a process. */
    static Map<String, Object> node(Map<String, Object> process, String nodeId) {
        return nodes(process).stream().filter(node -> nodeId.equals(text(node, NODE_ID))).findFirst().orElseThrow();
    }

    /** The tasks of the plan and of its repairs, without the queue tasks the engine gives a model on its own. */
    static List<Map<String, Object>> tasksOfThePlan(Map<String, Object> process) {
        return nodes(process).stream().flatMap(node -> children(node, "leaf_tasks").stream())
                .filter(task -> text(task, "task_id").startsWith("TASK-")).toList();
    }

    /** The waits open now, the first of the counting order first. */
    static List<Map<String, Object>> openWaits(Map<String, Object> time) {
        return time.containsKey("now") ? children(child(time, "now"), "waits") : List.of();
    }

    /** The parts a time is divided into: what each group took, and beside the groups what nobody recorded. */
    static Map<String, Duration> split(Map<String, Object> divided) {
        var parts = new LinkedHashMap<String, Duration>();
        children(divided, SPLIT).forEach(part -> parts.put(text(part, "group"), duration(part, "seconds")));
        if (divided.containsKey(UNMEASURED)) {
            parts.put(UNMEASURED, duration(child(divided, UNMEASURED), "seconds"));
        }
        return parts;
    }
}
