/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.scenario;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;


import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.changes.PlanChangeCapturedEvent;
import de.planmarshall.api.changes.PlanChangeFile;
import de.planmarshall.api.changes.PlanChangeLineKind;
import de.planmarshall.api.changes.PlanChangedFile;
import de.planmarshall.api.changes.PlanChanges;
import de.planmarshall.api.changes.PlanChangesAnswer;
import de.planmarshall.api.changes.PlanChangesCaptured;
import de.planmarshall.api.changes.PlanChangesNotCaptured;
import de.planmarshall.api.changes.PlanChangesUnavailable;
import de.planmarshall.api.changes.PlanCommit;
import de.planmarshall.api.chat.ChatEndedEvent;
import de.planmarshall.api.chat.ChatMessageKeys;
import de.planmarshall.api.chat.ChatProposalEvent;
import de.planmarshall.api.chat.ChatTurnCompletedEvent;
import de.planmarshall.api.chat.ChatTurnDeltaEvent;
import de.planmarshall.api.chat.ChatTurnProgressEvent;
import de.planmarshall.api.chat.ChatTurnStartedEvent;
import de.planmarshall.api.chat.MessageText;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.designer.WorkflowCatalogue;
import de.planmarshall.api.designer.WorkflowUnit;
import de.planmarshall.api.event.EventEnvelope;
import de.planmarshall.api.event.EventName;
import de.planmarshall.api.intent.EpicIntentResource;
import de.planmarshall.api.intent.OutlineResource;
import de.planmarshall.api.intent.PlanIntentResource;
import de.planmarshall.api.interaction.OperatorLink;
import de.planmarshall.api.interaction.OperatorStateResource;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.ChangeSize;
import de.planmarshall.api.overview.PlanWaitChangedEvent;
import de.planmarshall.api.overview.ProjectOverviewResponse;
import de.planmarshall.api.process.EpicProcess;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.process.TaskActivity;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.api.report.PlanCompletionReport;
import de.planmarshall.api.report.ReportsPage;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.system.CleanupJob;
import de.planmarshall.api.system.SystemSnapshot;
import de.planmarshall.mock.runtime.MockRuntimeEngine;

/**
 * Loads and validates scenario files against the closed scenario format specification
 * ({@code 05-mock-runtime.adoc#scenario-files}).
 * <p>
 * The schema is closed: an unknown member at the root, state, route, link, event, or auto level is
 * refused with the file, the state or route, and the offending field. Every state's
 * {@code representation} must be a valid {@link OperatorStateResource}: a scenario cannot declare a
 * state the operator contract does not allow, and every member the specification names is validated
 * against the {@code pm-api} codecs. A chat event a state plays is checked against the closed
 * catalogue: its name is one of the {@code chat.*} events, its payload reads through the event's
 * {@code pm-api} record, and every message key it carries maps to a rendering key.
 */
@UtilityClass
public class ScenarioLoader {

    /** Default classpath directory for scenario files. */
    public static final String SCENARIOS_RESOURCE_DIR = "scenarios/";

    /** The member of a state and of a route that holds its representation. */
    private static final String FIELD_REPRESENTATION = "representation";
    /** The member of a route and of a link that holds its HTTP status. */
    private static final String FIELD_STATUS = "status";
    /** The member of the scenario, and of a state's runtime fixture, that holds routes. */
    private static final String FIELD_ROUTES = "routes";

    /** The member of an event and of an automatic transition that names its delay. */
    private static final String FIELD_AFTER_MS = "after_ms";
    /** The member of an event that holds what the mock needs of the event for itself. */
    private static final String FIELD_MOCK = "mock";

    /** How the key of a route that answers what one project holds starts. */
    public static final String PROJECT_ROUTE_PREFIX = "GET /api/v1/projects/";
    /** How the key of a route that answers a project's ended work ends. */
    public static final String SEGMENT_ENDED = "/ended";

    private static final Set<String> ROOT_FIELDS = Set.of(
            "format_version", "name", "description", "start", "pairing_code", FIELD_ROUTES, "states");
    private static final Set<String> STATE_FIELDS = Set.of(
            FIELD_REPRESENTATION, "links", "events", "auto", "chat_failures");
    private static final Set<String> ROUTE_FIELDS = Set.of(FIELD_STATUS, FIELD_REPRESENTATION, "headers");
    private static final Set<String> LINK_FIELDS = Set.of(
            "method", "href", FIELD_STATUS, "next", "delay_ms", "error");
    private static final Set<String> EVENT_FIELDS = Set.of(FIELD_AFTER_MS, "event", "data", FIELD_MOCK);
    /** What a scheduled event's {@code data} holds beside its payload: the envelope's own members. */
    private static final Set<String> ENVELOPE_MEMBERS = Set.of(
            EventEnvelope.FIELD_EVENT, EventEnvelope.FIELD_AT, EventEnvelope.FIELD_SCOPE);
    private static final Set<String> AUTO_FIELDS = Set.of(FIELD_AFTER_MS, "next");

    /** The engine-only fixture object a state's facts may carry. */
    private static final String RUNTIME_FIXTURE = "runtime";
    /** The engine-only fixtures a state's runtime fixture may carry. */
    private static final String FIXTURE_PLAN_CHANGES = "plan_changes";
    /** The member a fixture entry uses to name its plan. */
    private static final String FIELD_PLAN_ID = "plan_id";
    private static final String FIXTURE_CONTENTS = "contents";
    /** The member of a capture that holds, per commit, the files and the hunks its route answers. */
    private static final String FIXTURE_COMMIT_CHANGES = "commit_changes";
    private static final String FIELD_COMMIT = "commit";
    /** The runtime's bound on the files of one list answer ({@code plan_changes_files}). */
    private static final int PLAN_CHANGES_FILES_BOUND = 1000;
    /** The member a {@code plan.change_captured} payload uses to carry the capture it announces. */
    private static final String FIELD_CAPTURE = "capture";
    /** The suffix of an event's field path, so every error names its field the same way. */
    private static final String EVENT_DATA_SUFFIX = "].data";
    /** The prefix of every chat event's name. */
    private static final String CHAT_EVENT_PREFIX = "chat.";

    /**
     * Loads a scenario from a classpath resource or file system.
     *
     * @param nameOrPath scenario name (e.g. {@code onboarding-happy}) or file path
     * @return the parsed and validated scenario
     */
    public static Scenario load(String nameOrPath) {
        Objects.requireNonNull(nameOrPath, "nameOrPath");
        var path = Path.of(nameOrPath);
        if (Files.exists(path)) {
            return load(path);
        }
        var resourceName = nameOrPath.endsWith(".json") ? nameOrPath : nameOrPath + ".json";
        var fullResource = resourceName.startsWith(SCENARIOS_RESOURCE_DIR) ? resourceName : SCENARIOS_RESOURCE_DIR + resourceName;
        try (var in = ScenarioLoader.class.getClassLoader().getResourceAsStream(fullResource)) {
            if (in == null) {
                // Also try absolute resource without prefix
                try (var directIn = ScenarioLoader.class.getClassLoader().getResourceAsStream(resourceName)) {
                    if (directIn == null) {
                        throw new IllegalArgumentException("Scenario not found on classpath or filesystem: " + nameOrPath);
                    }
                    return load(directIn, nameOrPath);
                }
            }
            return load(in, nameOrPath);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read scenario resource: " + nameOrPath, e);
        }
    }

    /**
     * Loads a scenario from a filesystem path.
     *
     * @param path the scenario file path
     * @return the parsed and validated scenario
     */
    public static Scenario load(Path path) {
        Objects.requireNonNull(path, "path");
        try {
            var bytes = Files.readAllBytes(path);
            return load(new String(bytes, StandardCharsets.UTF_8), path.getFileName().toString());
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read scenario file: " + path, e);
        }
    }

    /**
     * Loads a scenario from an input stream.
     *
     * @param in                 the stream
     * @param scenarioIdentifier scenario identifier for error reporting
     * @return the parsed and validated scenario
     * @throws IOException on read failure
     */
    public static Scenario load(InputStream in, String scenarioIdentifier) throws IOException {
        var bytes = in.readAllBytes();
        return load(new String(bytes, StandardCharsets.UTF_8), scenarioIdentifier);
    }

    /**
     * Loads and validates a scenario from JSON text.
     *
     * @param json               the scenario JSON content
     * @param scenarioIdentifier scenario identifier for error reporting
     * @return the validated scenario
     */
    public static Scenario load(String json, @Nullable String scenarioIdentifier) {
        Objects.requireNonNull(json, "json");
        var identifier = scenarioIdentifier == null || scenarioIdentifier.isBlank() ? "unnamed" : scenarioIdentifier;

        Object parsed;
        try {
            parsed = JsonTree.parse(json);
        } catch (IOException e) {
            throw new ScenarioValidationException(identifier, null, null, "Malformed JSON: " + e.getMessage());
        }

        var root = JsonTree.asObject(parsed);
        if (root == null) {
            throw new ScenarioValidationException(identifier, null, null, "Root JSON value must be an object");
        }
        rejectUnknownFields(root, ROOT_FIELDS, identifier, null, "");

        // 1. format_version
        var formatVersionObj = root.get("format_version");
        if (formatVersionObj == null) {
            throw new ScenarioValidationException(identifier, null, "format_version", "missing format_version");
        }
        var formatVersion = asInt(formatVersionObj, -1);
        if (formatVersion != Scenario.SUPPORTED_FORMAT_VERSION) {
            throw new ScenarioValidationException(identifier, null, "format_version",
                    "unsupported format_version " + formatVersion + ", expected " + Scenario.SUPPORTED_FORMAT_VERSION);
        }

        // 2. name
        var name = JsonTree.string(root, "name");
        if (name == null || name.isBlank()) {
            throw new ScenarioValidationException(identifier, null, "name", "missing or blank name");
        }

        // 3. description
        var description = JsonTree.string(root, "description");

        // 4. start state
        var start = JsonTree.string(root, "start");
        if (start == null || start.isBlank()) {
            throw new ScenarioValidationException(identifier, null, "start", "missing or blank start state");
        }

        // 5. pairing code
        var pairingCode = JsonTree.string(root, "pairing_code");

        // 6. routes
        var routes = parseRoutes(root.get(FIELD_ROUTES), identifier);

        // 7. states
        var statesObj = root.get("states");
        if (!(statesObj instanceof Map<?, ?> statesMap) || statesMap.isEmpty()) {
            throw new ScenarioValidationException(identifier, null, "states", "states must be a non-empty object");
        }

        // Validate that start state exists before parsing the states, so a missing start is named
        // as such rather than reported through the first state's representation.
        if (!statesMap.containsKey(start)) {
            throw new ScenarioValidationException(identifier, null, "start",
                    "start state '" + start + "' does not exist in states");
        }

        var states = parseStates(statesMap, identifier);

        validateTransitions(states, identifier);

        validatePlanChanges(routes, states, identifier);

        validatePlanWaits(routes, states, identifier);

        return new Scenario(formatVersion, name, description, start,
                pairingCode != null && !pairingCode.isBlank() ? pairingCode : Scenario.DEFAULT_PAIRING_CODE,
                routes, states);
    }

    /**
     * Holds every captured plan's changes to the plan's size of change
     * ({@code 01-processes-and-transport.adoc#plan-changes}): a whole list's files, their lines added
     * and removed and their count beyond the footprint add up to every {@code change} the state serves
     * for that plan — the scenario's static routes and the state's own overrides. A cut list answers
     * the listed files only, so its listed files plus its {@code files_omitted} are the declared count,
     * and no listed figure stands above the declared one. The fixture is decoded with the
     * {@code pm-api} codecs either way, so a malformed changes fixture fails the load.
     * <p>
     * A scenario that models no captures at all ({@code reports-and-system} and the other case
     * scenarios) serves sizes without a changes fixture; its plans' changes are not part of what it
     * demonstrates, and the rule does not apply. Once a scenario declares one capture, every state of
     * it is held to the capture it serves.
     *
     * @param routes      the scenario's static routes, which carry the plans' sizes of change
     * @param states      the scenario's states, whose runtime fixtures may carry {@code plan_changes}
     * @param scenario    the scenario identifier for error reporting
     */
    private static void validatePlanChanges(Map<String, RouteDefinition> routes,
            Map<String, StateDefinition> states, String scenario) {
        // The engine merges the base fixture below a case state's own, so a state without a
        // plan_changes member serves the base state's captures.
        var baseEntries = planChangesOf(states.get(MockRuntimeEngine.BASE_FIXTURE_STATE), scenario);
        // Every size is a measurement, in every scenario, whether or not it models captures.
        var sizesByState = sizesOfEveryState(routes, states, scenario);
        // A scenario that models no captures at all serves sizes without a changes fixture: its
        // plans' changes are simply not part of what that scenario demonstrates. A scheduled capture
        // is still held to the captures of its state, which then has none.
        if (!modelsCaptures(baseEntries, states, scenario)) {
            states.forEach((stateId, state) -> requireScheduledCapturesApply(state, List.of(), Map.of(),
                    scenario, stateId));
            return;
        }
        states.forEach((stateId, state) -> validateCapturesOf(state, stateId, baseEntries, sizesByState, scenario));
    }

    /**
     * @param routes   the scenario's static routes
     * @param states   the scenario's states
     * @param scenario the scenario identifier for error reporting
     * @return every state's sizes of change, by state id
     */
    private static Map<String, Map<String, List<ChangeSize>>> sizesOfEveryState(
            Map<String, RouteDefinition> routes, Map<String, StateDefinition> states, String scenario) {
        var sizesByState = new LinkedHashMap<String, Map<String, List<ChangeSize>>>();
        for (var stateEntry : states.entrySet()) {
            try {
                sizesByState.put(stateEntry.getKey(), effectiveSizes(routes, stateEntry.getValue()));
            } catch (IllegalArgumentException e) {
                throw new ScenarioValidationException(scenario, null, "change",
                        "a plan's size of change is not a measurement: " + e.getMessage());
            }
        }
        return sizesByState;
    }

    /**
     * @param baseEntries the base state's captures, or {@code null} when it declares none
     * @param states      the scenario's states
     * @param scenario    the scenario identifier for error reporting
     * @return {@code true} when the scenario models captures at all
     */
    private static boolean modelsCaptures(@Nullable List<Map<String, Object>> baseEntries,
            Map<String, StateDefinition> states, String scenario) {
        return baseEntries != null
                || states.values().stream().anyMatch(state -> planChangesOf(state, scenario) != null);
    }

    /**
     * @param state        the state whose captures are validated
     * @param stateId      the state's id
     * @param baseEntries  the base state's captures, or {@code null}
     * @param sizesByState every state's sizes of change
     * @param scenario     the scenario identifier for error reporting
     */
    private static void validateCapturesOf(StateDefinition state, String stateId,
            @Nullable List<Map<String, Object>> baseEntries,
            Map<String, Map<String, List<ChangeSize>>> sizesByState, String scenario) {
        var ownEntries = planChangesOf(state, scenario);
        final List<Map<String, Object>> effective;
        if (ownEntries != null) {
            effective = ownEntries;
        } else if (baseEntries != null) {
            effective = baseEntries;
        } else {
            effective = List.of();
        }
        // A size belongs to the state that serves it: a plan captured in one state says nothing
        // about the same plan before its capture in another.
        final Map<String, List<ChangeSize>> sizes = sizesByState.get(stateId);
        requireEachPlanOnce(effective, scenario);
        effective.forEach(entry -> validateOnePlansChanges(entry, sizes, scenario));
        requireEverySizeHasACapture(effective, sizes, scenario);
        requireScheduledCapturesApply(state, effective, sizes, scenario, stateId);
    }

    /**
     * Holds every scheduled {@code plan.change_captured} to what the mock can play, in the order the
     * state plays them: an announcement that carries no capture may only move the head of a capture the
     * sequence serves at that point, at the size that capture adds up to, and a carried capture never
     * sends a plan the sequence serves back to its first capture. Each event moves the simulated
     * capture on, so the load sees the state the play will reach.
     *
     * @param state     the state whose events are validated
     * @param effective the capture entries the state serves
     * @param sizes     the sizes of change the state serves, by plan
     * @param scenario  the scenario identifier for error reporting
     * @param stateId   the state identifier
     */
    private static void requireScheduledCapturesApply(StateDefinition state,
            List<Map<String, Object>> effective, Map<String, List<ChangeSize>> sizes, String scenario,
            String stateId) {
        var served = capturesByPlan(effective, scenario);
        var retained = retainedSizes(sizes, served);
        for (var index = 0; index < state.events().size(); index++) {
            var event = state.events().get(index);
            if (PlanChangeCapturedEvent.EVENT_NAME.equals(event.event())) {
                applyScheduledCapture(knownOf(event), index, served, retained, scenario, stateId);
            }
        }
    }

    /**
     * The figures each plan keeps while the sequence runs: the size each captured answer stands for (a
     * whole list's totals, a cut list's declared count), and the size a state declares for a capture
     * that is already gone (the plan's last capture).
     *
     * @param sizes  the sizes of change the state serves, by plan
     * @param served the answers the sequence serves at its start, by plan
     * @return the figures by plan
     */
    private static Map<String, ChangeSize> retainedSizes(Map<String, List<ChangeSize>> sizes,
            Map<String, PlanChangesAnswer> served) {
        var retained = new LinkedHashMap<String, ChangeSize>();
        for (var entry : served.entrySet()) {
            if (entry.getValue() instanceof PlanChangesCaptured captured) {
                var declared = sizes.get(entry.getKey());
                retained.put(entry.getKey(), sizeOf(captured, declared != null ? declared.getFirst() : null));
            }
        }
        for (var entry : sizes.entrySet()) {
            retained.putIfAbsent(entry.getKey(), entry.getValue().getFirst());
        }
        return retained;
    }

    /**
     * The size of change a capture stands for. A whole list is its own measurement; a cut list
     * answers part of its files, so its plan's whole size is the declared one the caller holds.
     *
     * @param captured the capture
     * @param declared the size the plan declares, or {@code null} when it declares none
     * @return the plan's size of change
     */
    private static ChangeSize sizeOf(PlanChangesCaptured captured, @Nullable ChangeSize declared) {
        return captured.truncated() && declared != null ? declared : captured.totals();
    }

    /**
     * Whether a capture can stand for the declared size. A whole list is exactly the declared
     * measurement; a cut list answers the listed files and names the rest, so the listed files plus
     * the files left out are the declared count, and no listed figure exceeds the declared one.
     *
     * @param captured the capture
     * @param declared the size the plan declares, or the one an announcement names
     * @return whether the capture agrees with it
     */
    private static boolean agreesWith(PlanChangesCaptured captured, ChangeSize declared) {
        if (!captured.truncated()) {
            return captured.totals().equals(declared);
        }
        var listed = captured.totals();
        return (long) listed.files() + captured.filesOmitted() == declared.files()
                && listed.insertions() <= declared.insertions()
                && listed.deletions() <= declared.deletions()
                && listed.unplanned() <= declared.unplanned()
                && (long) listed.unplanned() + captured.filesOmitted() >= declared.unplanned();
    }

    /**
     * Holds one scheduled capture to the answers and the figures the sequence serves, and moves the
     * simulation on with it — a captured answer, a capture that is gone and a plan never captured all
     * state what a later event is held to.
     *
     * @param data     the event's payload
     * @param index    the event's position
     * @param served   the answers the sequence serves so far, by plan
     * @param retained the figures each plan keeps, by plan
     * @param scenario the scenario identifier for error reporting
     * @param stateId  the state identifier
     */
    private static void applyScheduledCapture(@Nullable Object data, int index,
            Map<String, PlanChangesAnswer> served, Map<String, ChangeSize> retained, String scenario,
            String stateId) {
        var payload = JsonTree.asObject(data);
        if (payload == null) {
            return;
        }
        var announced = announcedOf(payload, index, scenario, stateId);
        var carried = JsonTree.asObject(payload.get(FIELD_CAPTURE));
        if (carried != null) {
            applyCarriedScheduledCapture(carried, announced, served, retained, index, scenario, stateId);
            return;
        }
        if (!(served.get(announced.planId()) instanceof PlanChangesCaptured)) {
            throw new ScenarioValidationException(scenario, stateId, eventField(index),
                    "the plan " + announced.planId()
                            + " has no capture in the state for the announcement to move");
        }
        var kept = retained.get(announced.planId());
        if (kept == null || !kept.equals(announced.size())) {
            throw new ScenarioValidationException(scenario, stateId, eventField(index),
                    "the announced size of " + announced.planId() + " ("
                            + sizeText(announced.size()) + ") contradicts the size the state serves ("
                            + sizeText(kept) + ")");
        }
    }

    /**
     * @param size a size of change, or {@code null}
     * @return its four figures for a refusal message
     */
    private static String sizeText(@Nullable ChangeSize size) {
        if (size == null) {
            return "none";
        }
        return size.files() + " files, " + size.insertions() + " insertions, "
                + size.deletions() + " deletions, " + size.unplanned() + " unplanned";
    }

    /**
     * Holds a scheduled capture that carries its own answer to the one transition the contract names —
     * a capture moves on to a new capture or to a capture that is gone, never back to the plan's first
     * capture — and simulates its effect on what later events are held to. A gone capture stays in the
     * simulation, so a later `not_captured` is refused as the runtime refuses it.
     *
     * @param carry     the capture the announcement carries
     * @param announced the announcement
     * @param served    the answers the sequence serves so far, by plan
     * @param index     the event's position
     * @param scenario  the scenario identifier for error reporting
     * @param stateId   the state identifier
     */
    private static void applyCarriedScheduledCapture(Map<String, Object> carry,
            PlanChangeCapturedEvent announced, Map<String, PlanChangesAnswer> served,
            Map<String, ChangeSize> retained, int index, String scenario, String stateId) {
        final PlanChangesAnswer carried;
        try {
            carried = PlanChangesAnswer.fromMap(carry);
        } catch (IOException | IllegalArgumentException _) {
            // The capture itself is refused where the event's payload is validated.
            return;
        }
        if (carried instanceof PlanChangesNotCaptured && served.containsKey(announced.planId())) {
            throw new ScenarioValidationException(scenario, stateId, eventField(index),
                    "the capture of " + announced.planId() + " does not go back to "
                            + PlanChangesAnswer.NOT_CAPTURED);
        }
        if (carried instanceof PlanChangesUnavailable) {
            // The plan keeps the figures of its last successful capture while the capture is gone, so
            // the announcement names exactly those figures.
            var kept = retained.get(announced.planId());
            if (!announced.size().equals(kept)) {
                throw new ScenarioValidationException(scenario, stateId, eventField(index),
                        "the announcement of " + announced.planId() + " names the size "
                                + sizeText(announced.size()) + " beside "
                                + PlanChangesAnswer.UNAVAILABLE + ", its last capture " + sizeText(kept));
            }
        }
        served.put(announced.planId(), carried);
        if (carried instanceof PlanChangesCaptured captured) {
            retained.put(announced.planId(), sizeOf(captured, announced.size()));
        } else if (carried instanceof PlanChangesNotCaptured) {
            retained.remove(announced.planId());
        }
    }

    /**
     * @param effective the capture entries the state serves
     * @param scenario  the scenario identifier for error reporting
     * @return the answers by plan
     */
    private static Map<String, PlanChangesAnswer> capturesByPlan(List<Map<String, Object>> effective,
            String scenario) {
        var served = new LinkedHashMap<String, PlanChangesAnswer>();
        for (var entry : effective) {
            var answer = readCapture(entry, scenario).answer();
            served.put(answer.planId(), answer);
        }
        return served;
    }

    /**
     * @param payload  the event's payload
     * @param index    the event's position
     * @param scenario the scenario identifier for error reporting
     * @param stateId  the state identifier
     * @return the payload read through its {@code pm-api} record
     * @throws ScenarioValidationException when the payload is no {@code plan.change_captured}
     */
    private static PlanChangeCapturedEvent announcedOf(Map<String, Object> payload, int index,
            String scenario, String stateId) {
        try {
            return PlanChangeCapturedEvent.fromMap(payload);
        } catch (IOException | IllegalArgumentException e) {
            throw new ScenarioValidationException(scenario, stateId, eventField(index),
                    "the payload does not read as " + PlanChangeCapturedEvent.EVENT_NAME + ": " + e.getMessage());
        }
    }

    /**
     * @param index the event's position in its state
     * @return the field path the event's payload errors are reported under
     */
    private static String eventField(int index) {
        return "events[" + index + EVENT_DATA_SUFFIX;
    }

    /**
     * @param entries  a state's capture entries
     * @param scenario the scenario identifier for error reporting
     */
    private static void requireEachPlanOnce(List<Map<String, Object>> entries, String scenario) {
        var seen = new HashSet<String>();
        for (var entry : entries) {
            var planId = JsonTree.string(entry, FIELD_PLAN_ID);
            if (planId != null && !seen.add(planId)) {
                throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                        "the fixture names the capture of " + planId + " twice");
            }
        }
    }

    /**
     * The sizes of change a state serves: the static routes with the state's own overrides applied by
     * route key, as the engine serves them.
     *
     * @param routes the scenario's static routes
     * @param state  the state
     * @return the sizes by plan id
     */
    private static Map<String, List<ChangeSize>> effectiveSizes(Map<String, RouteDefinition> routes,
            StateDefinition state) {
        var effective = new LinkedHashMap<String, Object>();
        routes.forEach((key, route) -> effective.put(key, route.representation()));
        var overrides = stateRoutes(state);
        if (overrides != null) {
            // The engine replaces a route only with a map-valued override (activeRoute); a fixture
            // that spells anything else leaves the static route in force, so the sizes follow it.
            overrides.forEach((key, value) -> {
                if (value instanceof Map<?, ?>) {
                    effective.put(key, value);
                }
            });
        }
        var sizes = new LinkedHashMap<String, List<ChangeSize>>();
        effective.values().forEach(value -> collectPlanSizes(value, sizes));
        return sizes;
    }

    /**
     * Every size a state serves names a capture of that plan in the entries the state serves: a
     * capture, or the capture that is gone whose figures the size still states.
     *
     * @param effective the entries the state serves
     * @param sizes     the sizes the state serves
     * @param scenario  the scenario identifier for error reporting
     */
    private static void requireEverySizeHasACapture(List<Map<String, Object>> effective,
            Map<String, List<ChangeSize>> sizes, String scenario) {
        for (var planId : sizes.keySet()) {
            var state = effective.stream()
                    .filter(entry -> planId.equals(JsonTree.string(entry, FIELD_PLAN_ID)))
                    .map(entry -> JsonTree.string(entry, "state"))
                    .findFirst()
                    .orElse(null);
            var captured = PlanChangesAnswer.CAPTURED.equals(state)
                    || PlanChangesAnswer.UNAVAILABLE.equals(state);
            if (!captured) {
                throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                        "the plan " + planId + " carries a size of change and no capture in this state");
            }
        }
    }

    /**
     * @param state    the state, or {@code null} for a name the scenario does not hold
     * @param scenario the scenario identifier for error reporting
     * @return the state's own {@code plan_changes} entries, or {@code null} when it declares none
     */
    private static @Nullable List<Map<String, Object>> planChangesOf(@Nullable StateDefinition state,
            String scenario) {
        if (state == null) {
            return null;
        }
        var representation = JsonTree.asObject(state.representation());
        var facts = representation == null
                ? null
                : JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        var runtime = facts == null ? null : JsonTree.asObject(facts.get(RUNTIME_FIXTURE));
        if (runtime == null || !runtime.containsKey(FIXTURE_PLAN_CHANGES)) {
            return null;
        }
        return fixtureEntries(runtime.get(FIXTURE_PLAN_CHANGES), scenario);
    }

    /**
     * @param declared the {@code plan_changes} fixture member
     * @param scenario the scenario identifier for error reporting
     * @return the fixture's entries
     * @throws ScenarioValidationException if the member is not an array of objects
     */
    private static List<Map<String, Object>> fixtureEntries(@Nullable Object declared, String scenario) {
        var rows = JsonTree.asArray(declared);
        if (rows == null) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "plan_changes must be an array");
        }
        var entries = new ArrayList<Map<String, Object>>(rows.size());
        for (var row : rows) {
            var entry = JsonTree.asObject(row);
            if (entry == null) {
                throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                        "plan_changes must be an array of objects");
            }
            entries.add(entry);
        }
        return entries;
    }

    /**
     * One decoded capture of a plan: the answer the plan serves, and the hunks of each of its files
     * by path.
     *
     * @param answer   the plan's changes as the {@code pm-api} codec reads them
     * @param contents the answer's contents by path, empty for a refusal
     * @param commits  what the routes answer for {@code ?commit=<sha>}, by the id of the commit: the
     *                 list of that commit against its parent and the hunks of its files; empty for a
     *                 refusal, for a capture that names no commit, and for a commit's own answer
     */
    public record DecodedCapture(
    PlanChangesAnswer answer,
    Map<String, PlanChangeFile> contents,
    Map<String, DecodedCapture> commits
    ) {

        public DecodedCapture {
            Objects.requireNonNull(answer, "answer");
            contents = Map.copyOf(contents);
            commits = Map.copyOf(commits);
        }
    }

    /**
     * Decodes one plan's changes entry and holds its files and contents to the contract: the files
     * stand in path order, every content names a path of the list, and every file is answered by
     * contents whose lines match its counts. A capture's list and its file answers are therefore one
     * measurement, and a client never reads a row the file route cannot answer.
     *
     * @param entry    the entry, as a {@code plan_changes} fixture or as the {@code capture} member of
     *                 a {@code plan.change_captured} payload spells one
     * @param scenario the scenario identifier for error reporting
     * @return the decoded capture
     * @throws ScenarioValidationException when the entry, a hunk or the contents contradict the
     *                                     contract
     */
    public static DecodedCapture readCapture(Map<String, Object> entry, String scenario) {
        final PlanChangesAnswer answer;
        try {
            answer = PlanChangesAnswer.fromMap(entry);
        } catch (IOException | IllegalArgumentException e) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "the plan's changes do not decode with the pm-api codec: " + e.getMessage());
        }
        if (answer instanceof PlanChangesCaptured captured) {
            return new DecodedCapture(answer, readContents(entry, captured, scenario),
                    readCommitChanges(entry, captured, scenario));
        }
        return new DecodedCapture(answer, Map.of(), Map.of());
    }

    /**
     * Reads what the routes answer for each commit of a capture and holds it to the commit: every
     * commit the list names has its own files and hunks, they are a commit of the list, and they add
     * up to the size the list states for the commit. A client therefore never reads a row of the
     * commits whose route cannot answer, nor a size its files contradict.
     *
     * @param entry    the capture entry
     * @param captured the captured answer
     * @param scenario the scenario identifier for error reporting
     * @return each commit's own answer and contents, by the id of the commit
     */
    private static Map<String, DecodedCapture> readCommitChanges(Map<String, Object> entry,
            PlanChangesCaptured captured, String scenario) {
        var byCommit = new LinkedHashMap<String, DecodedCapture>();
        if (entry.containsKey(FIXTURE_COMMIT_CHANGES)) {
            for (var changes : fixtureEntries(entry.get(FIXTURE_COMMIT_CHANGES), scenario)) {
                var commit = commitOf(changes, captured, scenario);
                var answer = commitAnswer(changes, captured, commit, scenario);
                requireWithinTheBound(answer, "the commit " + commit.sha() + " of " + captured.planId() + " lists ",
                        scenario);
                requirePathOrder(answer, scenario);
                var contents = new LinkedHashMap<String, PlanChangeFile>();
                if (changes.containsKey(FIXTURE_CONTENTS)) {
                    addContents(changes.get(FIXTURE_CONTENTS), answer, contents, scenario);
                }
                requireContentsForEveryFile(answer, contents, scenario);
                if (byCommit.put(commit.sha(), new DecodedCapture(answer, contents, Map.of())) != null) {
                    throw new ScenarioValidationException(scenario, null,
                            "facts.runtime." + FIXTURE_PLAN_CHANGES,
                            changesOf(captured) + " name the commit " + commit.sha()
                                    + " twice");
                }
            }
        }
        for (var commit : captured.commits()) {
            if (!byCommit.containsKey(commit.sha())) {
                throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                        "the commit " + commit.sha() + " of " + captured.planId()
                                + " has no " + FIXTURE_COMMIT_CHANGES + " for its route to answer");
            }
        }
        return byCommit;
    }

    /**
     * @param changes  one entry of {@code commit_changes}
     * @param captured the captured answer
     * @param scenario the scenario identifier for error reporting
     * @return the commit of the list the entry names
     */
    private static PlanCommit commitOf(Map<String, Object> changes, PlanChangesCaptured captured,
            String scenario) {
        var sha = JsonTree.string(changes, FIELD_COMMIT);
        return captured.commits().stream()
                .filter(commit -> commit.sha().equals(sha))
                .findFirst()
                .orElseThrow(() -> new ScenarioValidationException(scenario, null,
                        "facts.runtime." + FIXTURE_PLAN_CHANGES,
                        changesOf(captured) + " name the commit " + sha
                                + ", which is none of the commits of its list"));
    }

    /**
     * @param changes  one entry of {@code commit_changes}
     * @param captured the captured answer
     * @param commit   the commit the entry names
     * @param scenario the scenario identifier for error reporting
     * @return the list the route answers for the commit: its files against its parent, whole, beside
     *         the commits of the plan
     */
    private static PlanChangesCaptured commitAnswer(Map<String, Object> changes, PlanChangesCaptured captured,
            PlanCommit commit, String scenario) {
        var wire = new LinkedHashMap<String, Object>();
        wire.put("head", captured.head());
        wire.put("base_ref", captured.baseRef());
        wire.put("files", changes.get("files"));
        final PlanChanges list;
        try {
            list = PlanChanges.fromMap(wire);
        } catch (IOException | IllegalArgumentException e) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "the files of the commit " + commit.sha() + " do not decode with the pm-api codec: "
                            + e.getMessage());
        }
        var totals = PlanChanges.totalsOf(list.files());
        if (totals.files() != commit.files() || totals.insertions() != commit.added()
                || totals.deletions() != commit.removed()) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "the files of the commit " + commit.sha() + " of " + captured.planId()
                            + " do not add up to the size its list states: files " + totals.files() + "/"
                            + commit.files() + ", added " + totals.insertions() + "/" + commit.added()
                            + ", removed " + totals.deletions() + "/" + commit.removed());
        }
        return new PlanChangesCaptured(captured.planId(), captured.head(), captured.baseRef(), list.files(),
                false, 0, captured.commits());
    }

    /**
     * Reads the contents of a captured answer and holds them, and the list, to the contract.
     *
     * @param entry    the capture entry
     * @param captured the captured answer
     * @param scenario the scenario identifier for error reporting
     * @return the file answers by path
     */
    private static Map<String, PlanChangeFile> readContents(Map<String, Object> entry,
            PlanChangesCaptured captured, String scenario) {
        requireWithinTheBound(captured, changesOf(captured) + " list ", scenario);
        requirePathOrder(captured, scenario);
        var contents = new LinkedHashMap<String, PlanChangeFile>();
        if (entry.containsKey(FIXTURE_CONTENTS)) {
            addContents(entry.get(FIXTURE_CONTENTS), captured, contents, scenario);
        }
        requireContentsForEveryFile(captured, contents, scenario);
        return contents;
    }

    /**
     * @param captured the captured answer of a plan
     * @return how a refusal about the plan's changes starts
     */
    private static String changesOf(PlanChangesCaptured captured) {
        return "the changes of " + captured.planId();
    }

    /**
     * @param captured the captured answer, of the whole plan or of one commit
     * @param subject  whose list it is, as the refusal starts
     * @param scenario the scenario identifier for error reporting
     */
    private static void requireWithinTheBound(PlanChangesCaptured captured, String subject, String scenario) {
        if (captured.files().size() > PLAN_CHANGES_FILES_BOUND) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    subject + captured.files().size()
                            + " files, more than the runtime's bound of " + PLAN_CHANGES_FILES_BOUND);
        }
    }

    /**
     * @param declared the {@code contents} member
     * @param captured the captured answer
     * @param contents the file answers being collected
     * @param scenario the scenario identifier for error reporting
     */
    private static void addContents(Object declared, PlanChangesCaptured captured,
            Map<String, PlanChangeFile> contents, String scenario) {
        try {
            for (var contentEntry : fixtureEntries(declared, scenario)) {
                var content = PlanChangeFile.fromMap(contentEntry);
                if (contents.put(content.path(), content) != null) {
                    throw new ScenarioValidationException(scenario, null,
                            "facts.runtime." + FIXTURE_PLAN_CHANGES,
                            "the contents of " + captured.planId() + " name " + content.path()
                                    + " twice");
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "a file's hunks do not decode with the pm-api codec: " + e.getMessage());
        }
    }

    private static void validateOnePlansChanges(Map<String, Object> entry,
            Map<String, List<ChangeSize>> sizes, String scenario) {
        var decoded = readCapture(entry, scenario);
        var answer = decoded.answer();
        var declared = sizes.get(answer.planId());
        if (!(answer instanceof PlanChangesCaptured captured)) {
            // Before the first capture the plan carries no size; a capture that is gone keeps the
            // figures of the plan's last capture, because its tab stays present and says so
            // (`plan-view.adoc`, The Changes: "the tab, which is present then").
            if (declared != null && !PlanChangesAnswer.UNAVAILABLE.equals(answer.state())) {
                throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                        "the plan " + answer.planId() + " answers " + answer.state()
                                + " and carries a size of change");
            }
            return;
        }
        if (declared == null) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "the plan " + captured.planId() + " carries no size of change for its list to agree with");
        }
        if (declared.stream().distinct().count() > 1) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "the plan " + captured.planId() + " declares more than one size of change");
        }
        for (var size : declared) {
            if (!agreesWith(captured, size)) {
                throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                        changeDisagreement(captured, size));
            }
        }
    }

    /**
     * @param captured the capture that disagrees with a size
     * @param declared the size it disagrees with
     * @return the refusal naming both sets of figures
     */
    private static String changeDisagreement(PlanChangesCaptured captured, ChangeSize declared) {
        var listed = captured.totals();
        if (!captured.truncated()) {
            return changesOf(captured) + " do not add up to the plan's size of change:"
                    + " files " + listed.files() + "/" + declared.files()
                    + ", insertions " + listed.insertions() + "/" + declared.insertions()
                    + ", deletions " + listed.deletions() + "/" + declared.deletions()
                    + ", unplanned " + listed.unplanned() + "/" + declared.unplanned();
        }
        return "the cut changes of " + captured.planId() + " do not add up to the plan's size of change:"
                + " listed files " + listed.files() + " plus " + captured.filesOmitted() + " omitted,"
                + " the plan names " + declared.files()
                + "; listed insertions " + listed.insertions() + "/" + declared.insertions()
                + ", deletions " + listed.deletions() + "/" + declared.deletions()
                + ", unplanned " + listed.unplanned() + "/" + declared.unplanned();
    }

    /**
     * Holds the list to the order the contract serves it in: the files in path order, each path
     * once.
     *
     * @param captured the decoded capture
     * @param scenario the scenario identifier for error reporting
     */
    private static void requirePathOrder(PlanChangesCaptured captured, String scenario) {
        var files = captured.files();
        for (int index = 1; index < files.size(); index++) {
            var previous = files.get(index - 1).path();
            var path = files.get(index).path();
            if (previous.compareTo(path) >= 0) {
                throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                        "the files of " + captured.planId() + " are not in path order: " + previous
                                + " then " + path);
            }
        }
    }

    /**
     * Holds every file of the list to its contents, so the file route can answer each row: a content
     * names a path of the list, and every non-binary file of the list has one. A cut file's hunks are
     * no more than its counts, because the runtime cut them.
     *
     * @param captured the decoded capture
     * @param contents the decoded contents by path
     * @param scenario the scenario identifier for error reporting
     */
    private static void requireContentsForEveryFile(PlanChangesCaptured captured,
            Map<String, PlanChangeFile> contents, String scenario) {
        contents.values().forEach(content -> requireNamedByTheList(captured, content, scenario));
        captured.files().forEach(file -> requireContentsOf(file, contents, captured, scenario));
    }

    /**
     * @param captured the decoded capture
     * @param content  one of its contents
     * @param scenario the scenario identifier for error reporting
     */
    private static void requireNamedByTheList(PlanChangesCaptured captured, PlanChangeFile content,
            String scenario) {
        var row = rowOf(captured, content.path());
        if (row == null) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "the contents of " + captured.planId() + " name a path the list does not: "
                            + content.path());
        }
        if (row.binary() != content.binary()) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "the contents of " + content.path() + " answer binary " + content.binary()
                            + ", the list says " + row.binary());
        }
    }

    /**
     * @param file     one file of the list
     * @param contents the decoded contents by path
     * @param captured the decoded capture
     * @param scenario the scenario identifier for error reporting
     */
    private static void requireContentsOf(PlanChangedFile file, Map<String, PlanChangeFile> contents,
            PlanChangesCaptured captured, String scenario) {
        var content = contents.get(file.path());
        if (content == null) {
            // Every row is answered by its contents, the binary ones included: their answer carries
            // no hunks (the record refuses that), and the file route needs an entry to serve them.
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "the file " + file.path() + " of " + captured.planId() + " has no contents");
        }
        if (file.binary()) {
            return;
        }
        var added = countLines(content, PlanChangeLineKind.ADDED);
        var removed = countLines(content, PlanChangeLineKind.REMOVED);
        // A cut file's hunks show a part of its lines; the count it names is at least every line the
        // hunks leave out (omitted hunks may also carry context lines, so this is a lower bound).
        var missing = (file.added() - added) + (file.removed() - removed);
        var agrees = content.truncated()
                ? added <= file.added() && removed <= file.removed()
                && content.linesOmitted() >= missing
                : added == file.added() && removed == file.removed();
        if (!agrees) {
            throw new ScenarioValidationException(scenario, null, "facts.runtime." + FIXTURE_PLAN_CHANGES,
                    "the hunks of " + file.path() + " add " + added + " and remove " + removed
                            + ", the list says " + file.added() + " and " + file.removed()
                            + (content.truncated() ? ", and it names " + content.linesOmitted()
                            + " omitted lines for " + missing + " missing edits" : ""));
        }
    }

    /**
     * @param captured the decoded capture
     * @param path     a path
     * @return the file the list serves for the path, or {@code null} when it names none
     */
    private static @Nullable PlanChangedFile rowOf(PlanChangesCaptured captured, String path) {
        return captured.files().stream()
                .filter(file -> file.path().equals(path))
                .findFirst()
                .orElse(null);
    }

    private static int countLines(PlanChangeFile file, PlanChangeLineKind kind) {
        var count = 0;
        for (var hunk : file.hunks()) {
            for (var line : hunk.lines()) {
                if (line.kind() == kind) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Collects every plan's size of change an object tree spells, keyed by plan id: an object that
     * names a {@code plan_id} and carries a {@code change} the size codec reads.
     *
     * @param value the tree value
     * @param sizes the collected sizes
     */
    private static void collectPlanSizes(@Nullable Object value, Map<String, List<ChangeSize>> sizes) {
        if (value instanceof Map<?, ?> raw) {
            var map = JsonTree.asObject(raw);
            var planId = JsonTree.string(map, FIELD_PLAN_ID);
            var size = ChangeSize.fromMap(JsonTree.asObject(map.get("change")));
            if (planId != null && size != null) {
                sizes.computeIfAbsent(planId, key -> new ArrayList<>()).add(size);
            }
            map.values().forEach(member -> collectPlanSizes(member, sizes));
        } else if (value instanceof List<?> list) {
            list.forEach(member -> collectPlanSizes(member, sizes));
        }
    }

    /**
     * @param state the state
     * @return the route overrides the state's runtime fixture carries ({@code facts.runtime.routes},
     *         which the engine serves in preference to the static routes), or {@code null}
     */
    private static @Nullable Map<String, Object> stateRoutes(StateDefinition state) {
        var representation = JsonTree.asObject(state.representation());
        var facts = representation == null
                ? null
                : JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        var runtime = facts == null ? null : JsonTree.asObject(facts.get(RUNTIME_FIXTURE));
        return runtime == null ? null : JsonTree.asObject(runtime.get(FIELD_ROUTES));
    }

    private static void validateTransitions(Map<String, StateDefinition> states, String identifier) {
        for (var entry : states.entrySet()) {
            var stateId = entry.getKey();
            var stateDef = entry.getValue();

            for (var linkEntry : stateDef.links().entrySet()) {
                var linkName = linkEntry.getKey();
                var linkDef = linkEntry.getValue();
                if (!states.containsKey(linkDef.next())) {
                    throw new ScenarioValidationException(identifier, stateId, "links." + linkName + ".next",
                            "dangling next: target state '" + linkDef.next() + "' does not exist");
                }
            }

            var autoDef = stateDef.auto();
            if (autoDef != null) {
                var autoNext = autoDef.next();
                if (!states.containsKey(autoNext)) {
                    throw new ScenarioValidationException(identifier, stateId, "auto.next",
                            "dangling next: target state '" + autoNext + "' does not exist");
                }
            }
        }
    }

    /**
     * @param routeKey the key of a route
     * @return whether the route answers what one project holds, its epics and plans in progress
     */
    public static boolean isProjectDetailRoute(String routeKey) {
        return routeKey.startsWith(PROJECT_ROUTE_PREFIX) && !routeKey.endsWith(SEGMENT_ENDED);
    }

    /**
     * Holds what every plan of a project waits for to what {@code plan.wait_changed} can carry: the mock
     * sends the event from these rows when it enters another state, in the middle of that change.
     */
    private static void validatePlanWaits(Map<String, RouteDefinition> routes, Map<String, StateDefinition> states,
            String scenario) {
        routes.forEach((key, route) -> requireWaitsToAnnounce(key, route, scenario, null, "routes." + key));
        states.forEach((stateId, state) -> {
            var own = stateRoutes(state);
            if (own != null) {
                own.forEach((key, answer) -> {
                    if (answer instanceof Map<?, ?> representation) {
                        requireWaitsToAnnounce(key, RouteDefinition.of(representation), scenario, stateId,
                                "representation.facts.runtime.routes." + key);
                    }
                });
            }
        });
    }

    private static void requireWaitsToAnnounce(String routeKey, RouteDefinition route, String scenario,
            @Nullable String stateId, String field) {
        if (!isProjectDetailRoute(routeKey)) {
            return;
        }
        try {
            for (var wait : PlanWaits.of(List.of(route)).values()) {
                var outside = CatalogueMembers.outside(EventName.PLAN_WAIT_CHANGED, wait.toMap());
                if (!outside.isEmpty()) {
                    throw new ScenarioValidationException(scenario, stateId, field, "the catalogue gives "
                            + PlanWaitChangedEvent.EVENT_NAME + " no member " + String.join(", ", outside));
                }
            }
        } catch (DateTimeParseException e) {
            throw new ScenarioValidationException(scenario, stateId, field,
                    "a plan's state_entered_at is no instant: " + e.getParsedString());
        }
    }

    private static Map<String, RouteDefinition> parseRoutes(@Nullable Object routesObj, String scenario) {
        if (!(routesObj instanceof Map<?, ?> map)) {
            return Map.of();
        }
        var result = new LinkedHashMap<String, RouteDefinition>();
        for (var entry : map.entrySet()) {
            var routeKey = String.valueOf(entry.getKey()).trim();
            if (!(entry.getValue() instanceof Map<?, ?> routeMap)) {
                throw new ScenarioValidationException(scenario, null, "routes." + routeKey,
                        "route definition must be an object");
            }
            @SuppressWarnings("unchecked")
            var typedRoute = (Map<String, Object>) routeMap;
            rejectUnknownFields(typedRoute, ROUTE_FIELDS, scenario, null, "routes." + routeKey);
            var rep = routeMap.get(FIELD_REPRESENTATION);
            if (!(rep instanceof Map<?, ?>) && !(rep instanceof List<?>)) {
                throw new ScenarioValidationException(scenario, null, "routes." + routeKey + "." + FIELD_REPRESENTATION,
                        "route representation must be a JSON object or a list");
            }
            var status = asInt(routeMap.get(FIELD_STATUS), 200);
            validateRouteRepresentation(routeKey, rep, status, scenario);
            result.put(routeKey, new RouteDefinition(rep, status));
        }
        return result;
    }

    private static Map<String, StateDefinition> parseStates(Map<?, ?> statesMap, String scenario) {
        var states = new LinkedHashMap<String, StateDefinition>();
        for (var entry : statesMap.entrySet()) {
            var stateId = String.valueOf(entry.getKey()).trim();
            if (stateId.isEmpty()) {
                throw new ScenarioValidationException(scenario, null, "states", "empty state id");
            }
            if (!(entry.getValue() instanceof Map<?, ?> stateMapRaw)) {
                throw new ScenarioValidationException(scenario, stateId, null, "state definition must be an object");
            }
            @SuppressWarnings("unchecked")
            var stateMap = (Map<String, Object>) stateMapRaw;
            rejectUnknownFields(stateMap, STATE_FIELDS, scenario, stateId, "");

            // representation
            if (!(stateMap.get(FIELD_REPRESENTATION) instanceof Map<?, ?> representationRaw)) {
                throw new ScenarioValidationException(scenario, stateId, FIELD_REPRESENTATION,
                        "state representation must be a JSON object");
            }
            @SuppressWarnings("unchecked")
            var representation = (Map<String, Object>) representationRaw;

            // links
            var links = parseLinks(stateMap.get("links"), scenario, stateId);

            // events
            var events = parseEvents(stateMap.get("events"), scenario, stateId);

            // auto
            var auto = parseAuto(stateMap.get("auto"), scenario, stateId);

            // chat failures
            var chatFailures = parseChatFailures(stateMap.get("chat_failures"), scenario, stateId);

            validateOperatorState(representation, links, events, scenario, stateId);

            states.put(stateId, new StateDefinition(representation, links, events, auto, chatFailures));
        }
        return states;
    }

    /**
     * Reads the chat failures a state arms, the same failures {@code POST /mock/inject} takes; a
     * failure of an unknown name, or with a member its kind does not take, fails the load.
     */
    private static List<StateDefinition.ChatFailure> parseChatFailures(@Nullable Object failuresObj, String scenario,
            String stateId) {
        if (failuresObj == null) {
            return List.of();
        }
        if (!(failuresObj instanceof List<?> list)) {
            throw new ScenarioValidationException(scenario, stateId, "chat_failures",
                    "chat_failures must be an array");
        }
        var failures = new ArrayList<StateDefinition.ChatFailure>();
        for (var i = 0; i < list.size(); i++) {
            var failure = JsonTree.asObject(list.get(i));
            if (failure == null) {
                throw new ScenarioValidationException(scenario, stateId, "chat_failures[" + i + "]",
                        "a chat failure must be an object");
            }
            try {
                failures.add(StateDefinition.ChatFailure.fromMap(failure));
            } catch (IllegalArgumentException e) {
                throw new ScenarioValidationException(scenario, stateId, "chat_failures[" + i + "]", e.getMessage());
            }
        }
        return failures;
    }

    /**
     * Validates a state's representation as an operator representation, decoded with the codecs of
     * {@code pm-api}: every representation, event, and link relation must be one the contract allows,
     * every scenario link must agree with the operator link the state's representation offers by its
     * id, and every advertised operator link must have a scenario link, so a client that sends what the
     * representation offers is answered.
     * <p>
     * The operator representation is mandatory: a state without a valid {@code state.state_id} fails
     * the load, so every state of every scenario is one both clients can render.
     *
     * @param representationMap the state representation, an object (parseStates refuses any other)
     * @param links          the scenario links keyed by operator link id
     * @param events         the timed events of the state
     * @param scenario       the scenario identifier for error reporting
     * @param stateId        the state identifier
     */
    private static void validateOperatorState(Map<String, Object> representationMap,
            Map<String, LinkDefinition> links, List<EventDefinition> events, String scenario, String stateId) {
        var stateMap = JsonTree.asObject(representationMap.get(OperatorStateResource.FIELD_STATE));
        if (stateMap == null || !stateMap.containsKey(OperatorStateResource.FIELD_STATE_ID)) {
            throw new ScenarioValidationException(scenario, stateId, "representation.state.state_id",
                    "every state representation must be an OperatorStateResource with a state_id");
        }

        OperatorStateResource state;
        try {
            state = OperatorStateResource.fromMap(representationMap);
        } catch (IOException e) {
            throw new ScenarioValidationException(scenario, stateId, FIELD_REPRESENTATION, e.getMessage());
        }

        var facts = JsonTree.asObject(representationMap.get(OperatorStateResource.FIELD_FACTS));
        if (facts != null && facts.containsKey(RUNTIME_FIXTURE)
                && !(facts.get(RUNTIME_FIXTURE) instanceof Map<?, ?>)) {
            throw new ScenarioValidationException(scenario, stateId, "representation.facts.runtime",
                    "runtime fixture must be an object");
        }

        var advertised = new LinkedHashMap<String, OperatorLink>();
        state.links().forEach(link -> advertised.put(link.id(), link));
        state.items().forEach(item -> item.links().forEach(link -> advertised.put(link.id(), link)));

        links.forEach((linkId, definition) -> {
            var offered = advertised.get(linkId);
            if (offered == null) {
                throw new ScenarioValidationException(scenario, stateId, "links." + linkId,
                        "no operator link with this id is offered in the representation");
            }
            if (!offered.method().equalsIgnoreCase(definition.method())) {
                throw new ScenarioValidationException(scenario, stateId, "links." + linkId + ".method",
                        "the scenario method " + definition.method() + " disagrees with the offered " + offered.method());
            }
            var expectedHref = definition.href();
            if (expectedHref != null ? !expectedHref.equals(offered.href()) : !offered.href().endsWith("/" + linkId)) {
                throw new ScenarioValidationException(scenario, stateId, "links." + linkId + ".href",
                        "the scenario href disagrees with the offered " + offered.href());
            }
        });

        var withoutRoute = advertised.keySet().stream().filter(linkId -> !links.containsKey(linkId)).findFirst();
        if (withoutRoute.isPresent()) {
            throw new ScenarioValidationException(scenario, stateId, "representation.links",
                    "the advertised operator link '" + withoutRoute.get() + "' has no scenario link");
        }

        for (var i = 0; i < events.size(); i++) {
            validateOperatorEvent(events.get(i), i, scenario, stateId);
        }
    }

    /**
     * A scheduled event is sent as its {@code data} stands, so the data holds only the members the
     * catalogue gives the event (`05-mock-runtime.adoc`, _Validation at load_); what the mock is to
     * know beside them stands in the definition's {@code mock} object. And it holds every member the
     * event's {@code pm-api} record requires: an event a client could not read is not scheduled.
     */
    private static void requireCatalogueMembers(EventDefinition event, int index, String scenario, String stateId) {
        if (!(event.data() instanceof Map<?, ?> data)) {
            throw new ScenarioValidationException(scenario, stateId, eventField(index),
                    CatalogueMembers.DATA_IS_NO_OBJECT);
        }
        var payload = new LinkedHashMap<String, Object>();
        data.forEach((key, value) -> {
            var member = String.valueOf(key);
            if (!ENVELOPE_MEMBERS.contains(member) && !EventDefinition.OWN_MEMBER.equals(member)) {
                payload.put(member, value);
            }
        });
        var outside = CatalogueMembers.outside(EventName.fromWire(event.event()), payload);
        if (!outside.isEmpty()) {
            throw new ScenarioValidationException(scenario, stateId, eventField(index),
                    "the catalogue gives " + event.event() + " no member " + String.join(", ", outside));
        }
        var unread = EventRecords.refusalOf(event.event(), payload);
        if (unread != null) {
            throw new ScenarioValidationException(scenario, stateId, eventField(index),
                    "the payload does not read as " + event.event() + ": " + unread);
        }
    }

    /**
     * @param event a scheduled event
     * @return the event as the mock reads it: its data, and the facts of its {@code mock} object beside
     *         them where the data has no member of that name
     */
    private static Object knownOf(EventDefinition event) {
        if (!(event.data() instanceof Map<?, ?> data)) {
            return event.data();
        }
        var known = new LinkedHashMap<String, Object>();
        data.forEach((key, value) -> known.put(String.valueOf(key), value));
        if (known.remove(EventDefinition.OWN_MEMBER) instanceof Map<?, ?> own) {
            own.forEach((key, value) -> known.putIfAbsent(String.valueOf(key), value));
        }
        return known;
    }

    private static void validateOperatorEvent(EventDefinition event, int index, String scenario, String stateId) {
        var name = event.event();
        if (!EventName.matchesGrammar(name) || !EventName.isCatalogueMember(name)) {
            throw new ScenarioValidationException(scenario, stateId, "events[" + index + "].event",
                    "unknown event name: " + name);
        }
        var known = knownOf(event);
        requireCatalogueMembers(event, index, scenario, stateId);
        var envelope = new LinkedHashMap<String, Object>();
        envelope.put(EventEnvelope.FIELD_EVENT, name);
        envelope.put(EventEnvelope.FIELD_ID, index + 1);
        envelope.put(EventEnvelope.FIELD_DATA, known);
        EventEnvelope read;
        try {
            read = EventEnvelope.fromMap(envelope);
        } catch (IOException e) {
            throw new ScenarioValidationException(scenario, stateId, eventField(index),
                    "the event is no envelope: " + e.getMessage());
        }
        if (name.startsWith(CHAT_EVENT_PREFIX)) {
            validateChatEvent(name, read.payload(), index, scenario, stateId);
        }
        if (PlanChangeCapturedEvent.EVENT_NAME.equals(name)) {
            validatePlanChangeCaptured(read.payload(), index, scenario, stateId);
        }
    }

    /**
     * Validates a scheduled {@code plan.change_captured}: the payload reads through its {@code pm-api}
     * record, and the capture it carries — its {@code capture} member — holds its files, contents and
     * size to the contract and agrees with the announced plan, head and size. A scheduled capture the
     * mock could not serve is refused at the load, never played into a list that contradicts it.
     *
     * @param payload  the event's payload
     * @param index    the event's position in the state's events
     * @param scenario the scenario identifier for error reporting
     * @param stateId  the state identifier
     */
    private static void validatePlanChangeCaptured(Map<String, Object> payload, int index, String scenario,
            String stateId) {
        var field = eventField(index);
        var announced = announcedOf(payload, index, scenario, stateId);
        var capture = JsonTree.asObject(payload.get(FIELD_CAPTURE));
        if (capture == null) {
            return;
        }
        var answer = readCapture(capture, scenario).answer();
        if (!announced.planId().equals(answer.planId())) {
            throw new ScenarioValidationException(scenario, stateId, field,
                    "the announcement of " + announced.planId() + " carries the capture of " + answer.planId());
        }
        if (answer instanceof PlanChangesCaptured captured) {
            if (!announced.head().equals(captured.head())) {
                throw new ScenarioValidationException(scenario, stateId, field,
                        "the announcement of " + announced.planId() + " names the head " + announced.head()
                                + ", its capture " + captured.head());
            }
            if (!agreesWith(captured, announced.size())) {
                var totals = captured.totals();
                throw new ScenarioValidationException(scenario, stateId, field,
                        changesOf(captured)
                                + " do not add up to the size the announcement names:"
                                + " files " + totals.files()
                                + (captured.truncated() ? " (+" + captured.filesOmitted() + " omitted)" : "")
                                + "/" + announced.filesTotal()
                                + ", insertions " + totals.insertions() + "/" + announced.insertionsTotal()
                                + ", deletions " + totals.deletions() + "/" + announced.deletionsTotal()
                                + ", unplanned " + totals.unplanned() + "/" + announced.unplannedTotal());
            }
            return;
        }
        if (answer instanceof PlanChangesNotCaptured
                && (announced.filesTotal() != 0 || announced.insertionsTotal() != 0
                || announced.deletionsTotal() != 0 || announced.unplannedTotal() != 0)) {
            throw new ScenarioValidationException(scenario, stateId, field,
                    "the announcement of " + announced.planId() + " names a size of change beside "
                            + answer.state());
        }
    }

    /**
     * Validates a chat event against the closed catalogue: the name is one of the {@code chat.*} names of
     * {@link EventName}, the payload reads through the event's {@code pm-api} record, and every message
     * key the payload carries is one {@link ChatMessageKeys} maps.
     *
     * @param name     the event's name
     * @param payload  the event's payload, the members of its data beside the envelope's own
     * @param index    the event's position in the state's events
     * @param scenario the scenario identifier for error reporting
     * @param stateId  the state identifier
     */
    private static void validateChatEvent(String name, Map<String, Object> payload, int index, String scenario,
            String stateId) {
        var field = eventField(index);
        Map<String, Object> read;
        try {
            read = readChatEvent(name, payload);
        } catch (IOException e) {
            throw new ScenarioValidationException(scenario, stateId, field,
                    "the payload does not read as " + name + ": " + e.getMessage());
        }
        var unmapped = new ArrayList<String>();
        collectUnmappedKeys(read, unmapped);
        if (!unmapped.isEmpty()) {
            throw new ScenarioValidationException(scenario, stateId, field,
                    "message keys that map to no rendering key: " + unmapped);
        }
    }

    /**
     * Reads a chat event through its {@code pm-api} record. The name is a catalogue member already, as
     * {@link #validateOperatorEvent} refuses every other name before the payload is read.
     *
     * @return the payload as the event's record writes it
     * @throws IOException if the payload does not read through the record, or no record reads the event
     */
    private static Map<String, Object> readChatEvent(String name, Map<String, Object> payload)
            throws IOException {
        return switch (EventName.fromWire(name)) {
            case CHAT_TURN_STARTED -> ChatTurnStartedEvent.fromMap(payload).toMap();
            case CHAT_TURN_DELTA -> ChatTurnDeltaEvent.fromMap(payload).toMap();
            case CHAT_TURN_PROGRESS -> ChatTurnProgressEvent.fromMap(payload).toMap();
            case CHAT_TURN_COMPLETED -> ChatTurnCompletedEvent.fromMap(payload).toMap();
            case CHAT_PROPOSAL -> ChatProposalEvent.fromMap(payload).toMap();
            case CHAT_ENDED -> ChatEndedEvent.fromMap(payload).toMap();
            default -> throw new IOException("no chat record reads " + name);
        };
    }

    /**
     * Collects every message key of a payload, the {@code key} member of a message text anywhere in it,
     * that {@link ChatMessageKeys} does not map. The arguments of a message text are values, not message
     * texts: an object among them with a member named {@code key} is not read as another message key.
     */
    private static void collectUnmappedKeys(@Nullable Object value, List<String> unmapped) {
        if (value instanceof Map<?, ?> map && map.get(MessageText.FIELD_KEY) instanceof String key) {
            if (!ChatMessageKeys.maps(key)) {
                unmapped.add(key);
            }
            map.forEach((name, member) -> {
                if (!MessageText.FIELD_ARGS.equals(name)) {
                    collectUnmappedKeys(member, unmapped);
                }
            });
        } else if (value instanceof Map<?, ?> map) {
            map.values().forEach(member -> collectUnmappedKeys(member, unmapped));
        } else if (value instanceof List<?> list) {
            list.forEach(member -> collectUnmappedKeys(member, unmapped));
        }
    }

    private static Map<String, LinkDefinition> parseLinks(Object linksObj, String scenario, String stateId) {
        if (!(linksObj instanceof Map<?, ?> linksMap)) {
            return Map.of();
        }
        var links = new LinkedHashMap<String, LinkDefinition>();
        for (var entry : linksMap.entrySet()) {
            var linkName = String.valueOf(entry.getKey()).trim();
            if (linkName.isEmpty()) {
                throw new ScenarioValidationException(scenario, stateId, "links", "empty link name");
            }
            if (!(entry.getValue() instanceof Map<?, ?> linkMapRaw)) {
                throw new ScenarioValidationException(scenario, stateId, "links." + linkName,
                        "link definition must be an object");
            }
            @SuppressWarnings("unchecked")
            var linkMap = (Map<String, Object>) linkMapRaw;
            links.put(linkName, parseLink(linkMap, scenario, stateId, linkName));
        }
        return links;
    }

    /** Reads one link definition; the caller has established that the entry is an object. */
    private static LinkDefinition parseLink(Map<String, Object> linkMap, String scenario, String stateId,
            String linkName) {
        rejectUnknownFields(linkMap, LINK_FIELDS, scenario, stateId, "links." + linkName);

        var next = JsonTree.string(linkMap, "next");
        if (next == null || next.isBlank()) {
            throw new ScenarioValidationException(scenario, stateId, "links." + linkName + ".next",
                    "missing or blank next state");
        }

        var declaredMethod = JsonTree.string(linkMap, "method");
        var method = declaredMethod != null && !declaredMethod.isBlank()
                ? declaredMethod : LinkDefinition.DEFAULT_METHOD;
        var href = JsonTree.string(linkMap, "href");
        var delayMs = asLong(linkMap.get("delay_ms"), 0);
        if (delayMs < 0) {
            throw new ScenarioValidationException(scenario, stateId, "links." + linkName + ".delay_ms",
                    "delay_ms cannot be negative");
        }
        var status = asInt(linkMap.get(FIELD_STATUS), 200);
        var error = JsonTree.string(linkMap, "error");
        if (error != null && ApiErrorCode.fromWireOrNull(error) == null) {
            throw new ScenarioValidationException(scenario, stateId, "links." + linkName + ".error",
                    "unknown API error code: " + error);
        }
        return new LinkDefinition(next, method, href, delayMs, status, error);
    }

    private static List<EventDefinition> parseEvents(Object eventsObj, String scenario, String stateId) {
        if (!(eventsObj instanceof List<?> list)) {
            return List.of();
        }
        var events = new ArrayList<EventDefinition>();
        var previousAfterMs = 0L;
        for (var i = 0; i < list.size(); i++) {
            var item = list.get(i);
            if (!(item instanceof Map<?, ?> eventMapRaw)) {
                throw new ScenarioValidationException(scenario, stateId, "events[" + i + "]",
                        "event definition must be an object");
            }
            @SuppressWarnings("unchecked")
            var eventMap = (Map<String, Object>) eventMapRaw;
            rejectUnknownFields(eventMap, EVENT_FIELDS, scenario, stateId, "events[" + i + "]");

            var afterMs = asLong(eventMap.get(FIELD_AFTER_MS), -1);
            if (afterMs < 0) {
                throw new ScenarioValidationException(scenario, stateId, "events[" + i + "].after_ms",
                        "missing or negative after_ms");
            }
            // A later event never plays before an earlier one: the list order is the order both timing
            // modes play, and a capture sequence is validated in it.
            if (afterMs < previousAfterMs) {
                throw new ScenarioValidationException(scenario, stateId, "events[" + i + "].after_ms",
                        "after_ms " + afterMs + " is earlier than the previous event's " + previousAfterMs);
            }
            previousAfterMs = afterMs;

            var event = JsonTree.string(eventMap, "event");
            if (event == null || event.isBlank()) {
                throw new ScenarioValidationException(scenario, stateId, "events[" + i + "].event",
                        "missing or blank event name");
            }

            var data = eventMap.get("data");
            if (data == null) {
                throw new ScenarioValidationException(scenario, stateId, eventField(i),
                        "missing event data");
            }

            events.add(new EventDefinition(afterMs, event, withOwn(data, eventMap.get(FIELD_MOCK), scenario, stateId, i)));
        }
        return events;
    }

    /**
     * @return the event's data with the definition's {@code mock} object as the member the mock keeps
     *         for itself; the data unchanged where the definition has none
     */
    private static Object withOwn(Object data, @Nullable Object own, String scenario, String stateId, int index) {
        if (own == null) {
            if (data instanceof Map<?, ?> said && said.containsKey(EventDefinition.OWN_MEMBER)) {
                throw new ScenarioValidationException(scenario, stateId, eventField(index),
                        "the member " + EventDefinition.OWN_MEMBER + " is the mock's own: use the definition's mock object");
            }
            return data;
        }
        if (!(own instanceof Map<?, ?> facts) || !(data instanceof Map<?, ?> said)) {
            throw new ScenarioValidationException(scenario, stateId, "events[" + index + "].mock",
                    "mock must be an object beside an object of data");
        }
        var event = new LinkedHashMap<String, Object>();
        said.forEach((key, value) -> event.put(String.valueOf(key), value));
        event.put(EventDefinition.OWN_MEMBER, facts);
        return event;
    }

    private static @Nullable AutoTransitionDefinition parseAuto(@Nullable Object autoObj, String scenario, String stateId) {
        if (autoObj == null) {
            return null;
        }
        if (!(autoObj instanceof Map<?, ?> autoMapRaw)) {
            throw new ScenarioValidationException(scenario, stateId, "auto", "auto definition must be an object");
        }
        @SuppressWarnings("unchecked")
        var autoMap = (Map<String, Object>) autoMapRaw;
        rejectUnknownFields(autoMap, AUTO_FIELDS, scenario, stateId, "auto");

        var afterMs = asLong(autoMap.get(FIELD_AFTER_MS), -1);
        if (afterMs < 0) {
            throw new ScenarioValidationException(scenario, stateId, "auto.after_ms", "missing or negative after_ms");
        }

        var next = JsonTree.string(autoMap, "next");
        if (next == null || next.isBlank()) {
            throw new ScenarioValidationException(scenario, stateId, "auto.next", "missing or blank next state");
        }

        return new AutoTransitionDefinition(afterMs, next);
    }

    /**
     * Refuses a member the closed schema does not define, naming the file, the state or route, and
     * the field.
     */
    private static void rejectUnknownFields(Map<String, Object> map, Set<String> allowed,
            String scenario, @Nullable String stateId, String path) {
        for (var key : map.keySet()) {
            if (!allowed.contains(key)) {
                var field = path.isEmpty() ? key : path + "." + key;
                throw new ScenarioValidationException(scenario, stateId, field,
                        "unknown field '" + key + "' in the closed scenario schema");
            }
        }
    }

    /**
     * Decodes a static route representation with the {@code pm-api} codec the endpoint's contract
     * names. A route the registry does not know is left to the callers; the known operator API
     * routes fail the load when their representation is not what the contract allows. A route that
     * answers with an error status carries the error's own body, not the success resource, so it is
     * not decoded.
     *
     * @param routeKey       the route key of the scenario
     * @param representation the route representation
     * @param status         the status the route answers with
     * @param scenario       the scenario identifier for error reporting
     */
    private static void validateRouteRepresentation(String routeKey, Object representation, int status,
            String scenario) {
        try {
            if (status < 200 || status >= 300) {
                return;
            }
            var resource = planOrEpicResource(routeKey);
            if (resource != null) {
                var map = JsonTree.asObject(representation);
                if (map == null) {
                    throw new IOException("the " + resource.label() + " resource is a JSON object, not a list");
                }
                decodePlanOrEpicResource(resource, map);
                return;
            }
            if (representation instanceof List<?> units) {
                if (routeKey.endsWith("/workflows")) {
                    validateUnitList(units);
                }
                return;
            }
            var map = JsonTree.asObject(representation);
            if (map == null) {
                return;
            }
            switch (routeKey) {
                case "GET /api/v1/projects" -> ProjectExplorer.fromMap(map);
                case "GET /api/v1/reports" -> ReportsPage.fromMap(map);
                case "GET /api/v1/overview" -> {
                    ProjectOverviewResponse.fromJson(JsonTree.write(map));
                    validateOverviewInstants(map);
                }
                case "GET /api/v1/system" -> SystemSnapshot.fromMap(map);
                case "GET /api/v1/workflows/catalogue" -> WorkflowCatalogue.fromMap(map);
                case "GET /api/v1/system/cleanup" -> CleanupJob.fromMap(map);
                default -> {
                    // No closed codec is registered for this endpoint.
                }
            }
            // every codec refusal, checked or unchecked, is a validation error of the scenario
            // cui-rewrite:disable InvalidExceptionUsageRecipe
        } catch (IOException | RuntimeException e) {
            throw new ScenarioValidationException(scenario, null, "routes." + routeKey + "." + FIELD_REPRESENTATION,
                    "representation does not decode with the pm-api codec: " + e.getMessage());
        }
    }

    /**
     * A scenario's overview instants are part of its contract: a malformed one fails the load even
     * though the client reads a malformed answer tolerantly.
     *
     * @param map the overview representation
     * @throws IOException when a time is no instant
     */
    private static void validateOverviewInstants(Map<String, Object> map) throws IOException {
        if (!(map.get("projects") instanceof List<?> projects)) {
            return;
        }
        for (var entry : projects) {
            var project = JsonTree.asObject(entry);
            if (project != null) {
                requireInstant(JsonTree.string(project, "last_activity_at"));
            }
        }
    }

    private static void requireInstant(@Nullable String raw) throws IOException {
        if (raw == null || raw.isBlank()) {
            return;
        }
        try {
            Instant.parse(raw);
        } catch (DateTimeParseException _) {
            throw new IOException("last_activity_at is no instant: " + raw);
        }
    }

    /** The operator resource a recognized parameterized plan or epic route decodes to. */
    private enum PlanEpicResource {
        EPIC_DETAIL("epic detail"),
        PLAN_PROCESS("plan process"),
        EPIC_PROCESS("epic process"),
        PLAN_INTENT("plan intent"),
        EPIC_INTENT("epic intent"),
        PLAN_OUTLINE("plan outline"),
        PLAN_COMPLETION("plan completion"),
        TASK_ACTIVITY("task activity");

        private final String label;

        PlanEpicResource(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }
    }

    /**
     * Resolves a route that names a plan or an epic by id to the codec of its resource. The
     * registry covers the detail, process, intent, outline, activity, and completion resources; a
     * route of another shape keeps the generic fallback.
     *
     * @param routeKey the route key of the scenario
     * @return the resource, or {@code null} when the route is not a registered one
     */
    private static @Nullable PlanEpicResource planOrEpicResource(String routeKey) {
        if (!routeKey.startsWith("GET ")) {
            return null;
        }
        var path = routeKey.substring("GET ".length());
        if (!path.startsWith("/api/v1/plans/") && !path.startsWith("/api/v1/epics/")) {
            return null;
        }
        var segments = path.substring(1).split("/", -1);
        var plans = "plans".equals(segments[2]);
        if (segments.length == 4) {
            // A plan's own detail has no codec of its own; its view is the process resource.
            return !plans && !segments[3].isBlank() ? PlanEpicResource.EPIC_DETAIL : null;
        }
        if (segments.length == 5 && !segments[3].isBlank()) {
            return plans ? planResource(segments[4]) : epicResource(segments[4]);
        }
        if (isTaskActivity(segments)) {
            return PlanEpicResource.TASK_ACTIVITY;
        }
        return null;
    }

    private static @Nullable PlanEpicResource planResource(String name) {
        return switch (name) {
            case "process" -> PlanEpicResource.PLAN_PROCESS;
            case "intent" -> PlanEpicResource.PLAN_INTENT;
            case "outline" -> PlanEpicResource.PLAN_OUTLINE;
            case "completion" -> PlanEpicResource.PLAN_COMPLETION;
            default -> null;
        };
    }

    private static @Nullable PlanEpicResource epicResource(String name) {
        return switch (name) {
            case "process" -> PlanEpicResource.EPIC_PROCESS;
            case "intent" -> PlanEpicResource.EPIC_INTENT;
            default -> null;
        };
    }

    private static boolean isTaskActivity(String[] segments) {
        return segments.length == 7 && "plans".equals(segments[2]) && "tasks".equals(segments[4])
                && "activity".equals(segments[6]) && !segments[3].isBlank()
                && !segments[5].isBlank();
    }

    private static void decodePlanOrEpicResource(PlanEpicResource resource, Map<String, Object> map)
            throws IOException {
        switch (resource) {
            case EPIC_DETAIL -> EpicResource.fromMap(map);
            case PLAN_PROCESS -> ProcessTree.fromMap(map);
            case EPIC_PROCESS -> EpicProcess.fromMap(map);
            case PLAN_INTENT -> PlanIntentResource.fromMap(map);
            case EPIC_INTENT -> EpicIntentResource.fromMap(map);
            case PLAN_OUTLINE -> OutlineResource.fromMap(map);
            case PLAN_COMPLETION -> PlanCompletionReport.fromMap(map);
            case TASK_ACTIVITY -> TaskActivity.fromMap(map);
        }
    }

    private static void validateUnitList(List<?> units) throws IOException {
        for (var unit : units) {
            var map = JsonTree.asObject(unit);
            if (map == null) {
                throw new IOException("a workflow unit must be a JSON object");
            }
            WorkflowUnit.fromMap(map);
        }
    }

    // JsonTree.parse reads every JSON number as a JsonNumber, the only number a scenario carries.
    private static int asInt(Object val, int defaultVal) {
        return val instanceof JsonNumber jn ? (int) jn.longValue() : defaultVal;
    }

    private static long asLong(Object val, long defaultVal) {
        return val instanceof JsonNumber jn ? jn.longValue() : defaultVal;
    }
}
