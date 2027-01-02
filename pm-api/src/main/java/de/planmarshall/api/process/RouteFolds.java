/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.process;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * What of a plan's route is open and what is folded ({@code doc/design/shared/plan-route.adoc#open}). The
 * table is the resource {@code /route/route-folds.json}, a plain file, so that a client in another language
 * reads the same rules and has none of its own.
 *
 * @param planningPhases  the phases that become one line together once they are over
 * @param oneLineFrom     from how many on planning phases, done steps, done tasks or further tasks are one line
 * @param shortStepSeconds up to which time a done step stays in the count of the line or the phase it belongs to
 * @param endsWhenMovedIn whether a fold the operator made is given up when the plan moves into that node
 * @param openAtFirst     for each line whether it is open before the operator did anything
 */
public record RouteFolds(List<String> planningPhases, int oneLineFrom, long shortStepSeconds, boolean endsWhenMovedIn,
                         Map<Line, Boolean> openAtFirst) {

    private static final String RESOURCE = "/route/route-folds.json";

    /** The table the clients follow. */
    public static final RouteFolds TABLE = load();

    /** A line of the route that can be open or folded. */
    public enum Line {
        /** The phase and the step the plan is in. */
        POSITION,
        /** The planning phases that are over, one line together. */
        PLANNING_DONE,
        /** A phase the plan is not in and that has run. */
        PHASE_OVER,
        /** A step that is over. */
        STEP_OVER,
        /** The steps that are done, one line together. */
        STEPS_DONE,
        /** The steps the plan has not reached, one line together. */
        STEPS_NOT_REACHED,
        /** The tasks that are done, one line together. */
        TASKS_DONE,
        /** The tasks behind the next one, one line together. */
        TASKS_MORE,
        /** A task, which opens to who works on it. */
        TASK,
        /** What is not in this plan, and each reason why. */
        NOT_IN_PLAN;

        /** @return the name of the line in the table */
        public String wire() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * @param planningPhases  the phases that become one line together once they are over
     * @param oneLineFrom     from how many on planning phases, done steps, done tasks or further tasks are one line
     * @param shortStepSeconds up to which time a done step stays in the count of the line or the phase it belongs to
     * @param endsWhenMovedIn whether a fold the operator made is given up when the plan moves into that node
     * @param openAtFirst     for each line whether it is open before the operator did anything
     */
    public RouteFolds {
        planningPhases = List.copyOf(planningPhases);
        openAtFirst = Map.copyOf(openAtFirst);
    }

    /**
     * @param line a line of the route
     * @return whether it is open before the operator did anything
     */
    public boolean opens(Line line) {
        return openAtFirst.get(line);
    }

    /**
     * @param json the table
     * @return the rules it holds
     * @throws IOException when it is no JSON, misses a rule, or names a line there is not
     */
    public static RouteFolds fromJson(String json) throws IOException {
        var table = JsonTree.asObject(JsonTree.parse(json));
        var phases = table == null ? null : JsonTree.asArray(table.get("planning_phases"));
        var oneLineFrom = JsonTree.positiveInteger(table, "one_line_from");
        var shortStep = JsonTree.positiveInteger(table, "short_step_seconds");
        var movedIn = JsonTree.bool(table, "fold_ends_when_the_plan_moves_in");
        var lines = table == null ? null : JsonTree.asObject(table.get("open_at_first"));
        if (phases == null || oneLineFrom == null || shortStep == null || movedIn == null || lines == null) {
            throw new JsonFormatException("The fold table of the route misses a rule");
        }
        var open = new EnumMap<Line, Boolean>(Line.class);
        for (var line : Line.values()) {
            var first = JsonTree.bool(lines, line.wire());
            if (first == null) {
                throw new JsonFormatException("The fold table of the route misses the line " + line.wire());
            }
            open.put(line, first);
        }
        var unknown = new TreeSet<>(lines.keySet());
        open.keySet().forEach(line -> unknown.remove(line.wire()));
        if (!unknown.isEmpty()) {
            throw new JsonFormatException("The fold table of the route names a line there is not: " + String.join(", ", unknown));
        }
        return new RouteFolds(phases.stream().map(String::valueOf).toList(), oneLineFrom, shortStep, movedIn, open);
    }

    private static RouteFolds load() {
        try (var input = Objects.requireNonNull(RouteFolds.class.getResourceAsStream(RESOURCE), RESOURCE)) {
            return fromJson(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
