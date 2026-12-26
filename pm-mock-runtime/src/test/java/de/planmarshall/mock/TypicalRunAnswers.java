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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import lombok.With;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;

/**
 * What the mock answers in the states of the scenario {@code typical-run}, and how its tests read an answer.
 */
@UtilityClass
class TypicalRunAnswers {

    static final String PLAN = "offline-queue";
    static final String PLANS_PATH = "/api/v1/plans/";
    static final List<String> STATES = List.of("execute.early", "execute.build-running",
            "decision.while-build-runs", "finalize.concurrent-wait", "plan.paused", "plan.paused-with-question",
            "loop-back.third", "machine.slept", "plan.held", "merge.mutex", "ended.merged", "ended.handed-back",
            "time.unmeasured", "time.unmeasured-running");
    static final Set<String> ENDED = Set.of("ended.merged", "ended.handed-back", "time.unmeasured");

    private static final String PROJECT_PATH = "/api/v1/projects/ferry-booking";
    private static final String EPIC_PATH = "/api/v1/epics/offline-bookings";

    /**
     * The answers of one state.
     *
     * @param plans         the resource of every plan the project or its epic names, by its id; none for a deleted plan
     * @param process       the process of the large plan
     * @param timeline      the newest page of its timeline
     * @param needsOperator the list of what waits for the operator
     * @param project       the project with its running work
     * @param ended         the project's ended work
     * @param epicProcess   the process of the epic
     * @param epic          the epic
     * @param completions   the completion report of every ended plan that has one, by its id
     * @param activity      what the running task of the large plan has done so far; empty when no task runs
     */
    @With
    record Answers(Map<String, Map<String, Object>> plans, Map<String, Object> process, Map<String, Object> timeline,
    Map<String, Object> needsOperator, Map<String, Object> project, Map<String, Object> ended,
    Map<String, Object> epicProcess, Map<String, Object> epic, Map<String, Map<String, Object>> completions,
    List<Map<String, Object>> activity) {

        /** The resource of the large plan. */
        Map<String, Object> plan() {
            return Objects.requireNonNull(plans.get(PLAN), PLAN);
        }

        /** The time of the large plan. */
        Map<String, Object> time() {
            return child(plan(), "time");
        }

        /** The row of running work of the large plan. */
        Map<String, Object> row() {
            return children(project, "plans").stream().filter(plan -> PLAN.equals(text(plan, "plan_id"))).findFirst()
                    .orElseThrow();
        }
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
        var project = get(runtime, PROJECT_PATH);
        var ended = get(runtime, PROJECT_PATH + "/ended");
        var epic = get(runtime, EPIC_PATH);
        var ids = Stream.of(children(project, "plans").stream().map(plan -> text(plan, "plan_id")),
                children(ended, "items").stream().map(item -> text(item, "id")),
                children(epic, "workstreams").stream().flatMap(stream -> children(stream, "rows").stream())
                        .map(row -> text(row, "plan_id"))).flatMap(names -> names).collect(Collectors.toSet());
        var process = get(runtime, PLANS_PATH + PLAN + "/process");
        var activity = new ArrayList<Map<String, Object>>();
        for (var node : nodes(process)) {
            for (var task : children(node, "leaf_tasks")) {
                if (task.containsKey("activity_link")) {
                    activity.addAll(children(get(runtime, text(task, "activity_link")), "entries"));
                }
            }
        }
        return new Answers(whereServed(runtime, ids, ""), process, get(runtime, PLANS_PATH + PLAN + "/timeline"),
                get(runtime, "/api/v1/machine/needs-operator"), project, ended, get(runtime, EPIC_PATH + "/process"), epic,
                whereServed(runtime, ids, "/completion"), activity);
    }

    private static Map<String, Map<String, Object>> whereServed(MockRuntime runtime, Set<String> ids, String resource)
            throws Exception {
        var found = new LinkedHashMap<String, Map<String, Object>>();
        for (var id : ids) {
            var response = send(runtime, PLANS_PATH + id + resource);
            if (response.status() == 200) {
                found.put(id, object(JsonTree.parse(response.bodyText())));
            }
        }
        return found;
    }

    private static Map<String, Object> get(MockRuntime runtime, String path) throws Exception {
        var response = send(runtime, path);
        assertEquals(200, response.status(), path + " in " + runtime.currentStateName() + ": " + response.bodyText());
        return object(JsonTree.parse(response.bodyText()));
    }

    private static HttpResponse send(MockRuntime runtime, String path) throws Exception {
        return new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.get(path).withHeader("Authorization", "Bearer " + runtime.token()));
    }

    static Map<String, Object> copy(Map<String, Object> tree) {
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

    /** The waits open now, the first of the counting order first. */
    static List<Map<String, Object>> openWaits(Map<String, Object> time) {
        return time.containsKey("now") ? children(child(time, "now"), "waits") : List.of();
    }

    /** The seconds of each part of a divided time, the unmeasured part among them. */
    static Map<String, Long> split(Map<String, Object> divided) {
        return children(divided, "split").stream()
                .collect(Collectors.toMap(part -> text(part, "group"), part -> seconds(part, "seconds")));
    }
}
