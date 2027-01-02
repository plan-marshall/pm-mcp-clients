/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.runtime;

import java.io.IOException;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;


import org.jspecify.annotations.Nullable;

import de.planmarshall.api.designer.BuildingBlock;
import de.planmarshall.api.designer.UnitPlacingResult;
import de.planmarshall.api.designer.WorkflowCatalogue;
import de.planmarshall.api.designer.WorkflowFinding;
import de.planmarshall.api.designer.WorkflowUnit;
import de.planmarshall.api.designer.WorkflowValidationRequest;
import de.planmarshall.api.designer.WorkflowValidationResult;
import de.planmarshall.api.interaction.OperatorStateResource;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.process.ProcessNode;
import de.planmarshall.api.process.ProcessProjectRef;
import de.planmarshall.api.process.ProcessTokens;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.mock.scenario.Scenario;

/**
 * The process-designer state of the mock runtime (UC-PLN-3): the installed workflow units in the
 * machine and project scopes, the catalogues of building blocks, and the validation, placing, and
 * removing the runtime serves. Seeded from the {@code designer} fixtures of the active scenario.
 * <p>
 * The frontmatter is read in the grammar of core's {@code UnitFrontmatterReader}
 * ({@code pm-workflow/doc/developer/workflow-dsl.adoc} § Unit Frontmatter): a closed set of keys
 * at column 1 between two lines {@code ---}, the first of which is the first line of the unit.
 * Every refusal is a finding at its line and column, with the rule {@code FRONTMATTER}.
 */
final class DesignerRegistry {

    /** The machine target and catalogue scope. */
    static final String MACHINE = "machine";

    private static final String DEFAULT_VERSION = "0.0.0";
    private static final String BASE_STATE = "designer.ready";
    private static final String FIXTURE_RUNTIME = "runtime";
    private static final String FIXTURE_DESIGNER = "designer";
    private static final String KEY_UNITS = "units";
    private static final String KEY_BLOCKS = "blocks";
    private static final String KEY_VERSION = "version";
    private static final String KEY_PROJECTS = "projects";
    private static final String KEY_RUNTIME_VERSION = "runtime_version";
    private static final String KEY_MACHINE_UNITS = "machine_units";
    private static final String KEY_MACHINE_BLOCKS = "machine_blocks";
    private static final String KEY_PROJECT_UNITS = "project_units";
    private static final String KEY_PROJECT_BLOCKS = "project_blocks";
    private static final String KEY_NAME = "name";
    private static final String KEY_DESCRIPTION = "description";
    private static final String KEY_TYPE = "type";
    private static final String KEY_ICON = "icon";
    private static final String KEY_WORKFLOW = "workflow";
    private static final String KEY_INPUT = "input";
    private static final String KEY_INPUT_TYPE = "input_type";
    private static final String KEY_INPUT_DEFAULT = "input_default";
    private static final String KEY_INPUT_FALLBACK = "input_fallback";
    private static final String KEY_SLOT = "slot";
    private static final String KEY_SLOT_TYPE = "slot_type";
    private static final String KEY_SIGNATURE = "signature";
    private static final String KEY_MODIFICATION_DATE = "modification_date";
    private static final String KEY_AUTHOR = "author";
    /** The API's root path; the routes and segments below are spelled from it. */
    private static final String PATH_API_ROOT = "/api/v1";
    private static final String SEGMENT_CATALOGUE = "/catalogue";
    private static final String SEGMENT_WORKFLOWS = "/workflows";
    private static final String PATH_WORKFLOWS = PATH_API_ROOT + SEGMENT_WORKFLOWS;
    private static final String PREFIX_PROJECTS = PATH_API_ROOT + "/projects/";
    private static final String KEYWORD_ENTRY = "entry";
    private static final String KEYWORD_EXIT = "exit";
    private static final String PREFIX_STATE = "state ";
    private static final String PREFIX_CALL = "call ";
    private static final String FRONTMATTER_FENCE = "---";
    private static final String RULE_FRONTMATTER = "FRONTMATTER";
    private static final String RULE_HEADER = "Rule 1";
    private static final String RULE_GOTO = "Rule 6";
    private static final String RULE_AUTHOR = "frontmatter.author";
    private static final String STEPPED_OUT = "stepped_out";
    private static final String INDICATORS = "-?:,[]{}#&*!|>'\"%@`";
    private static final Pattern HEADER =
            Pattern.compile("^workflow\\s+\\S+\\s+version\\s+\\S+\\s+format\\s+\\S+$");
    private static final Pattern IDENTIFIER = Pattern.compile("[a-z][a-z0-9_-]{0,31}");
    private static final Pattern PARAM_NAME = Pattern.compile("[a-z][a-z0-9_]{0,31}");
    private static final Pattern ICON_ID = Pattern.compile("[a-z][a-z0-9._-]{0,63}");
    private static final Pattern RELEASE_VERSION = Pattern.compile("\\d+\\.\\d+\\.\\d+(-[A-Za-z0-9.-]+)?");
    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern ENUM_VALUE = Pattern.compile("[A-Za-z][A-Za-z0-9_-]*");
    private static final Pattern INTEGER = Pattern.compile("0|[1-9]\\d*");
    private static final Pattern RANGE_LOW = Pattern.compile("0|[1-9]\\d*");
    private static final Pattern RANGE_HIGH = Pattern.compile("[1-9]\\d*");
    private static final int TEXT_CAP = 2000;
    private static final int COMMIT_MESSAGE_CAP = 2000;
    private static final int PATH_LIST_CAP = 500;
    private static final String MESSAGE_DEFAULT_OUTSIDE_TYPE =
            "the input_default '%s' is outside the type of the input '%s'";
    private static final String MESSAGE_DEFAULT_LIST = "the input_default '%s' is no list of enum values";
    private static final String MESSAGE_TYPE_RANGE = "the input_type range '%s' is no '[<low>..<high>]'";
    private static final Set<String> RESERVED_KEYWORDS = Set.of(KEY_WORKFLOW, KEY_VERSION, "format", "derived_from",
            "scope", "param", "result", "declare", "start", "migrate", "state", "terminal",
            "skill", "facts", "auto", "job", "composite_job", "call", "question",
            "link", "guard", "depends_on_config", "do", "llm", "role", "each", "consult",
            "completes", "as", "and", "or", "not", "in_worktree", "has_open_findings", "all_tasks_completed",
            "predicate", "text", "int", "enum", "schema", "list",
            KEY_SLOT, "fills", "from");
    private static final Set<String> CONFIG_KEY_STEMS = Set.of("project", KEY_WORKFLOW, "local-config");
    private static final Set<String> UNIT_TYPES =
            Set.of(KEY_WORKFLOW, "recipe", "subworkflow", "system", "task", "instance");
    private static final Set<String> KEYS = Set.of(
            KEY_NAME, KEY_DESCRIPTION, KEY_TYPE, KEY_ICON, KEYWORD_ENTRY, "entry_description", KEYWORD_EXIT,
            "exit_description", "reads_config", "reads_fact", KEY_INPUT, KEY_INPUT_TYPE, KEY_INPUT_DEFAULT,
            KEY_INPUT_FALLBACK, "input_description", KEY_SLOT, KEY_SLOT_TYPE, "slot_description",
            KEY_MODIFICATION_DATE, KEY_VERSION, KEY_AUTHOR, KEY_SIGNATURE);
    private static final Set<String> SINGLE_KEYS = Set.of(
            KEY_NAME, KEY_DESCRIPTION, KEY_TYPE, KEY_ICON, KEY_MODIFICATION_DATE, KEY_VERSION, KEY_AUTHOR,
            KEY_SIGNATURE);
    private static final List<String> REQUIRED_KEYS = List.of(
            KEY_NAME, KEY_DESCRIPTION, KEY_TYPE, KEY_ICON, KEY_MODIFICATION_DATE, KEY_VERSION, KEY_AUTHOR);
    private static final Set<String> INPUT_KEYS =
            Set.of(KEY_INPUT_TYPE, KEY_INPUT_DEFAULT, KEY_INPUT_FALLBACK, "input_description");
    private static final Set<String> SLOT_KEYS = Set.of(KEY_SLOT_TYPE, "slot_description");
    private static final int MAX_READS = 32;
    private static final int MAX_INPUTS = 16;
    private static final int MAX_FRONTMATTER_LINES = 200;
    private static final List<String> STAGE_NAMES =
            List.of(WorkflowFinding.STAGE_PARSE, WorkflowFinding.STAGE_RULES,
                    WorkflowFinding.STAGE_INVARIANTS, WorkflowFinding.STAGE_COMPOSITION);
    private static final List<String> COMPOSED_PHASES = List.of(
            "phase-1-init", "phase-2-refine", "phase-3-outline", "phase-4-plan",
            "phase-5-execute", "phase-6-finalize");

    private final List<WorkflowUnit> machineUnits = new ArrayList<>();
    private final Map<String, List<WorkflowUnit>> projectUnits = new LinkedHashMap<>();
    private final List<BuildingBlock> machineBlocks = new ArrayList<>();
    private final Map<String, List<BuildingBlock>> projectBlocks = new LinkedHashMap<>();
    private final Map<String, Integer> revisions = new LinkedHashMap<>();
    private final Set<String> enrolledProjects = new LinkedHashSet<>();
    private final Map<String, Integer> placementRevisions = new LinkedHashMap<>();

    private String runtimeVersion = DEFAULT_VERSION;

    /**
     * Resets and seeds this registry from the scenario's standard routes and states.
     * <p>
     * The installed units and catalogues are the representations of the designer's {@code GET}
     * routes, exactly as a client reads them: {@code GET /api/v1/workflows} and
     * {@code GET /api/v1/workflows/catalogue} for the machine scope, and
     * {@code GET /api/v1/projects/<id>/workflows} with its catalogue for every enrolled project.
     * The states contribute only what a route cannot: the enrolled project list and the runtime
     * version of a case, read from {@code facts.runtime.designer} of the scenario's base state
     * ({@code designer.ready}) merged over the active state.
     *
     * @param scenario the active scenario
     */
    synchronized void init(@Nullable Scenario scenario) {
        init(scenario, scenario != null ? scenario.start() : null);
    }

    /**
     * Resets and seeds this registry from the scenario's standard routes and the named state.
     *
     * @param scenario the active scenario
     * @param stateId  the state whose overrides apply over the base state, or {@code null} to use
     *                 the scenario's start state
     */
    synchronized void init(@Nullable Scenario scenario, @Nullable String stateId) {
        if (scenario == null) {
            clear();
            return;
        }
        var seed = buildSeed(scenario, stateId);
        clear();
        runtimeVersion = seed.runtimeVersion();
        machineUnits.addAll(seed.machineUnits());
        machineBlocks.addAll(seed.machineBlocks());
        projectUnits.putAll(seed.projectUnits());
        projectBlocks.putAll(seed.projectBlocks());
        enrolledProjects.addAll(seed.enrolledProjects());
        revisions.putAll(seed.revisions());
    }

    /**
     * Parses and validates the scenario's designer routes and state overrides without mutating the
     * active registry state, so a malformed override rejects before any live store changes.
     *
     * @param scenario the active scenario
     * @param stateId  the target state id, or {@code null} for the scenario start state
     */
    static void validateSeed(Scenario scenario, @Nullable String stateId) {
        buildSeed(scenario, stateId);
    }

    private static SeedData buildSeed(Scenario scenario, @Nullable String stateId) {
        var override = designerOverrideOf(scenario, stateId != null ? stateId : scenario.start());
        var machineCatalogue = routeRepresentation(scenario, "GET", PATH_WORKFLOWS + SEGMENT_CATALOGUE);
        var version = string(override, KEY_RUNTIME_VERSION, versionOf(machineCatalogue));
        var nextMachineUnits = new ArrayList<>(
                parseUnits(unitsOf(routeRepresentation(scenario, "GET", PATH_WORKFLOWS))));
        var nextMachineBlocks = new ArrayList<>(parseBlocks(blocksOf(machineCatalogue)));
        var projects = projectIdsOf(scenario);
        var nextProjectUnits = new LinkedHashMap<String, List<WorkflowUnit>>();
        var nextProjectBlocks = new LinkedHashMap<String, List<BuildingBlock>>();
        for (var project : projects) {
            nextProjectUnits.put(project, parseUnits(unitsOf(routeRepresentation(scenario, "GET",
                    projectPath(project)))));
            nextProjectBlocks.put(project, parseBlocks(blocksOf(routeRepresentation(scenario, "GET",
                    projectPath(project) + SEGMENT_CATALOGUE))));
        }
        applyUnitsOverride(override, KEY_MACHINE_UNITS, nextMachineUnits);
        applyBlocksOverride(override, KEY_MACHINE_BLOCKS, nextMachineBlocks);
        applyProjectUnitsOverride(override, KEY_PROJECT_UNITS, nextProjectUnits);
        applyProjectBlocksOverride(override, KEY_PROJECT_BLOCKS, nextProjectBlocks);
        var nextEnrolled = new LinkedHashSet<String>();
        addProjects(override.get(KEY_PROJECTS), projects, nextEnrolled);
        var nextRevisions = new LinkedHashMap<String, Integer>();
        nextRevisions.put(MACHINE, 1);
        nextProjectUnits.keySet().forEach(project -> nextRevisions.put(project, 1));
        return new SeedData(version, nextMachineUnits, nextMachineBlocks, nextProjectUnits, nextProjectBlocks,
                nextEnrolled, nextRevisions);
    }

    private record SeedData(
    String runtimeVersion,
    List<WorkflowUnit> machineUnits,
    List<BuildingBlock> machineBlocks,
    Map<String, List<WorkflowUnit>> projectUnits,
    Map<String, List<BuildingBlock>> projectBlocks,
    Set<String> enrolledProjects,
    Map<String, Integer> revisions) {
    }

    private static void applyUnitsOverride(Map<String, Object> override, String key, List<WorkflowUnit> target) {
        if (!override.containsKey(key)) {
            return;
        }
        target.clear();
        target.addAll(parseUnits(objectList(override.get(key))));
    }

    private static void applyBlocksOverride(Map<String, Object> override, String key, List<BuildingBlock> target) {
        if (!override.containsKey(key)) {
            return;
        }
        target.clear();
        target.addAll(parseBlocks(objectList(override.get(key))));
    }

    private static void applyProjectUnitsOverride(Map<String, Object> override, String key,
            Map<String, List<WorkflowUnit>> target) {
        if (!override.containsKey(key)) {
            return;
        }
        target.clear();
        var map = JsonTree.asObject(override.get(key));
        if (map != null) {
            map.forEach((project, value) -> target.put(project, parseUnits(objectList(value))));
        }
    }

    private static void applyProjectBlocksOverride(Map<String, Object> override, String key,
            Map<String, List<BuildingBlock>> target) {
        if (!override.containsKey(key)) {
            return;
        }
        target.clear();
        var map = JsonTree.asObject(override.get(key));
        if (map != null) {
            map.forEach((project, value) -> target.put(project, parseBlocks(objectList(value))));
        }
    }

    /**
     * @param scenario the active scenario
     * @param stateId  the active state id
     * @return the state-level designer overrides: the base state's fixture merged under the active
     *         state's, or an empty map when neither carries one
     */
    private static Map<String, Object> designerOverrideOf(Scenario scenario, String stateId) {
        var override = new LinkedHashMap<String, Object>();
        mergeDesignerOverride(scenario, BASE_STATE, override);
        mergeDesignerOverride(scenario, stateId, override);
        return override;
    }

    private static void mergeDesignerOverride(Scenario scenario, String stateId, Map<String, Object> target) {
        var state = scenario.state(stateId);
        if (state == null) {
            return;
        }
        var representation = JsonTree.asObject(state.representation());
        if (representation == null) {
            return;
        }
        var facts = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        var runtime = facts != null ? JsonTree.asObject(facts.get(FIXTURE_RUNTIME)) : null;
        var designer = runtime != null ? JsonTree.asObject(runtime.get(FIXTURE_DESIGNER)) : null;
        if (designer != null) {
            target.putAll(designer);
        }
    }

    private static @Nullable Object routeRepresentation(Scenario scenario, String method, String path) {
        var route = scenario.route(method, path);
        return route != null ? route.representation() : null;
    }

    private static String versionOf(@Nullable Object catalogue) {
        var map = catalogue != null ? JsonTree.asObject(catalogue) : null;
        var version = map != null ? JsonTree.string(map, KEY_VERSION) : null;
        return version != null && !version.isBlank() ? version : DEFAULT_VERSION;
    }

    private static List<Map<String, Object>> unitsOf(@Nullable Object representation) {
        if (representation instanceof List<?> units) {
            return objectList(units);
        }
        var map = JsonTree.asObject(representation);
        return map != null ? objectList(map.get(KEY_UNITS)) : List.of();
    }

    private static List<Map<String, Object>> blocksOf(@Nullable Object representation) {
        var map = JsonTree.asObject(representation);
        return map != null ? objectList(map.get(KEY_BLOCKS)) : List.of();
    }

    private static List<String> projectIdsOf(Scenario scenario) {
        var prefix = PREFIX_PROJECTS;
        var suffix = SEGMENT_WORKFLOWS;
        return scenario.routes().keySet().stream()
                .filter(key -> key.startsWith("GET " + prefix) && key.endsWith(suffix))
                .map(key -> key.substring(("GET " + prefix).length(), key.length() - suffix.length()))
                .filter(id -> !id.isEmpty() && !id.contains("/"))
                .distinct()
                .toList();
    }

    private static String projectPath(String projectId) {
        return PREFIX_PROJECTS + projectId + SEGMENT_WORKFLOWS;
    }

    private static void addProjects(@Nullable Object declared, List<String> routeProjects, Set<String> target) {
        if (declared instanceof List<?> projects) {
            projects.stream().filter(Objects::nonNull).map(String::valueOf).forEach(target::add);
            return;
        }
        target.addAll(routeProjects);
    }

    private void clear() {
        machineUnits.clear();
        projectUnits.clear();
        machineBlocks.clear();
        projectBlocks.clear();
        revisions.clear();
        enrolledProjects.clear();
        placementRevisions.clear();
        runtimeVersion = DEFAULT_VERSION;
    }

    private static List<WorkflowUnit> parseUnits(List<Map<String, Object>> maps) {
        return maps.stream().map(DesignerRegistry::toUnit)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private static List<BuildingBlock> parseBlocks(List<Map<String, Object>> maps) {
        return maps.stream().map(DesignerRegistry::toBlock)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    synchronized List<WorkflowUnit> machineUnits() {
        return List.copyOf(machineUnits);
    }

    synchronized List<WorkflowUnit> projectUnits(String projectId) {
        return List.copyOf(projectUnits.getOrDefault(projectId, List.of()));
    }

    synchronized WorkflowCatalogue machineCatalogue() {
        return new WorkflowCatalogue(MACHINE, runtimeVersion, digest(MACHINE), machineBlocks);
    }

    synchronized WorkflowCatalogue projectCatalogue(String projectId) {
        return new WorkflowCatalogue(projectId, runtimeVersion, digest(projectId),
                projectBlocks.getOrDefault(projectId, List.of()));
    }

    synchronized String digest(String scope) {
        return "sha256:" + scope + "-r" + revisions.getOrDefault(scope, 1);
    }

    synchronized Set<String> enrolledProjects() {
        return Set.copyOf(enrolledProjects);
    }

    synchronized @Nullable WorkflowUnit findUnit(String target, String name) {
        var list = MACHINE.equals(target) ? machineUnits : projectUnits.get(target);
        if (list == null) {
            return null;
        }
        return list.stream().filter(unit -> unit.name().equals(name)).findFirst().orElse(null);
    }

    /**
     * Validates a workflow unit as core's parser does: the frontmatter is read first, in core's
     * closed grammar, then the header below it and the static rules.
     *
     * @param request the validation request
     * @return the validation result
     */
    synchronized WorkflowValidationResult validate(WorkflowValidationRequest request) {
        var lines = rawLines(request.text());
        var read = readFrontmatter(lines);
        if (read instanceof FrontmatterRefused(var line, var column, var message)) {
            return rejected(WorkflowFinding.STAGE_PARSE, List.of(new WorkflowFinding(
                    WorkflowFinding.STAGE_PARSE, RULE_FRONTMATTER, line, column,
                    WorkflowFinding.SEVERITY_ERROR, message, request.project())), null);
        }
        var frontmatterRead = (FrontmatterRead) read;
        var frontmatter = frontmatterRead.data();
        var headerLine = frontmatterRead.bodyLine();
        while (headerLine < lines.size() && (lines.get(headerLine).isBlank()
                || lines.get(headerLine).stripLeading().startsWith("#"))) {
            headerLine++;
        }
        var header = headerLine < lines.size() ? lines.get(headerLine) : "";
        if (!HEADER.matcher(header).matches()) {
            return rejected(WorkflowFinding.STAGE_PARSE, List.of(new WorkflowFinding(
                    WorkflowFinding.STAGE_PARSE, RULE_HEADER, headerLine + 1, 1,
                    WorkflowFinding.SEVERITY_ERROR,
                    "the first line must be: workflow <name> version <n> format <n>",
                    request.project())), null);
        }

        var name = nameFrom(header);
        var structure = parseStructure(frontmatter, lines, headerLine);

        var ruleFindings = staticRules(frontmatter, lines, headerLine, request.project());
        if (!ruleFindings.isEmpty()) {
            return rejected(WorkflowFinding.STAGE_RULES, ruleFindings, structure);
        }
        var invariantFindings = compiledInvariants(name, lines, headerLine, request.project());
        if (!invariantFindings.isEmpty()) {
            return rejected(WorkflowFinding.STAGE_INVARIANTS, invariantFindings, structure);
        }
        if (request.project() == null && enrolledProjects.isEmpty()) {
            return new WorkflowValidationResult(true, stagesNoComposition(), List.of(), structure, null);
        }
        return new WorkflowValidationResult(true, stages(STAGE_NAMES.size()), List.of(), structure,
                compose(request.project()));
    }

    private static WorkflowValidationResult rejected(String stage, List<WorkflowFinding> findings,
            WorkflowValidationResult.@Nullable Structure structure) {
        return new WorkflowValidationResult(false, stages(STAGE_NAMES.indexOf(stage)), findings,
                structure, null);
    }

    /**
     * Places a unit at the machine level or in a project. Only the level of the target is replaced:
     * the levels below stay, so removing the placed copy puts the next level in force again.
     *
     * @param name    the unit's id
     * @param target  {@code machine} or the project's id
     * @param text    the unit's text
     * @param author  the operator's name, or {@code null}
     * @param release the runtime's release, or {@code null}
     * @return the placing result
     */
    synchronized UnitPlacingResult place(String name, String target, String text, @Nullable String author,
            @Nullable String release) {
        var isMachine = MACHINE.equals(target);
        var level = isMachine ? WorkflowUnit.LEVEL_MACHINE : WorkflowUnit.LEVEL_PROJECT;
        var list = isMachine ? machineUnits : projectUnits.computeIfAbsent(target, _ -> new ArrayList<>());
        var existing = findIn(list, name);
        var group = existing != null ? existing.group() : WorkflowUnit.GROUP_PROJECT_OWNED;
        var key = target + "\u0000" + name;
        var current = existing != null
                ? existing.levels().stream().filter(entry -> entry.level().equals(level))
                .mapToInt(WorkflowUnit.UnitLevel::revision).max().orElse(0)
                : 0;
        var revision = Math.max(current, placementRevisions.getOrDefault(key, 0)) + 1;
        placementRevisions.put(key, revision);
        var placedLevel = new WorkflowUnit.UnitLevel(level, text, revision,
                "sha256:placed-" + name + "-r" + revision);
        var levels = new ArrayList<WorkflowUnit.UnitLevel>();
        levels.add(placedLevel);
        if (existing != null) {
            existing.levels().stream().filter(entry -> !entry.level().equals(level)).forEach(levels::add);
        }
        var unit = new WorkflowUnit(name, group, level, frontmatterOf(text), levels);
        replaceOrAdd(list, unit);
        bump(target);
        var steps = isMachine
                ? List.of(UnitPlacingResult.STEP_WRITTEN)
                : List.of(UnitPlacingResult.STEP_WRITTEN, UnitPlacingResult.STEP_COMMITTED,
                UnitPlacingResult.STEP_LANDED);
        return new UnitPlacingResult(name, target, UnitPlacingResult.STATUS_LANDED, steps, digest(target),
                author, release, placedLevel.digest(), null);
    }

    /**
     * Removes the copy of one level only. Where a level below still has the unit, that level stands
     * in force; where none is left, the unit leaves the list.
     *
     * @param name   the unit's id
     * @param target {@code machine} or the project's id
     * @return the removal result
     */
    synchronized UnitPlacingResult remove(String name, String target) {
        var isMachine = MACHINE.equals(target);
        var level = isMachine ? WorkflowUnit.LEVEL_MACHINE : WorkflowUnit.LEVEL_PROJECT;
        var list = isMachine ? machineUnits : projectUnits.get(target);
        if (list != null) {
            var existing = findIn(list, name);
            if (existing != null) {
                var remaining = existing.levels().stream()
                        .filter(entry -> !entry.level().equals(level)).toList();
                if (remaining.isEmpty()) {
                    list.remove(existing);
                } else {
                    var inForce = firstInForce(remaining);
                    var text = remaining.stream().filter(entry -> entry.level().equals(inForce))
                            .map(WorkflowUnit.UnitLevel::text).findFirst().orElse("");
                    var replacement = new WorkflowUnit(name, existing.group(), inForce,
                            frontmatterOf(text), remaining);
                    list.set(list.indexOf(existing), replacement);
                }
            }
        }
        bump(target);
        var steps = isMachine
                ? List.of(UnitPlacingResult.STEP_WRITTEN)
                : List.of(UnitPlacingResult.STEP_WRITTEN, UnitPlacingResult.STEP_COMMITTED,
                UnitPlacingResult.STEP_LANDED);
        return new UnitPlacingResult(name, target, UnitPlacingResult.STATUS_LANDED, steps, digest(target),
                null, null, null, null);
    }

    /** @return the level in force of the levels that remain: project, then machine, then default */
    private static String firstInForce(List<WorkflowUnit.UnitLevel> levels) {
        for (var level : List.of(WorkflowUnit.LEVEL_PROJECT, WorkflowUnit.LEVEL_MACHINE,
                WorkflowUnit.LEVEL_DEFAULT)) {
            if (levels.stream().anyMatch(entry -> entry.level().equals(level))) {
                return level;
            }
        }
        return WorkflowUnit.LEVEL_DEFAULT;
    }

    /**
     * Moves a scope to its next revision, counting from the revision {@link #digest} names for a
     * scope that has none recorded yet, so every placing and removal changes the digest.
     */
    private void bump(String scope) {
        revisions.put(scope, revisions.getOrDefault(scope, 1) + 1);
    }

    private static @Nullable WorkflowUnit findIn(List<WorkflowUnit> list, String name) {
        return list.stream().filter(unit -> unit.name().equals(name)).findFirst().orElse(null);
    }

    private static void replaceOrAdd(List<WorkflowUnit> list, WorkflowUnit unit) {
        for (var i = 0; i < list.size(); i++) {
            if (list.get(i).name().equals(unit.name())) {
                list.set(i, unit);
                return;
            }
        }
        list.add(unit);
    }

    private static List<WorkflowValidationResult.Stage> stages(int failedIndex) {
        return IntStream.range(0, STAGE_NAMES.size())
                .mapToObj(index -> new WorkflowValidationResult.Stage(STAGE_NAMES.get(index),
                        stageStatus(index, failedIndex)))
                .toList();
    }

    private static String stageStatus(int index, int failedIndex) {
        if (index < failedIndex) {
            return WorkflowValidationResult.Stage.STATUS_PASSED;
        }
        return index == failedIndex
                ? WorkflowValidationResult.Stage.STATUS_FAILED
                : WorkflowValidationResult.Stage.STATUS_NOT_RUN;
    }

    private static List<WorkflowValidationResult.Stage> stagesNoComposition() {
        var stages = new ArrayList<>(stages(STAGE_NAMES.size()));
        stages.set(STAGE_NAMES.size() - 1, new WorkflowValidationResult.Stage(
                WorkflowFinding.STAGE_COMPOSITION, WorkflowValidationResult.Stage.STATUS_NOT_RUN));
        return stages;
    }

    /**
     * @param header a header {@link #HEADER} matched, so its second word is the unit's name
     * @return the unit's name
     */
    private static String nameFrom(String header) {
        return header.split("\\s+")[1];
    }

    private static List<WorkflowFinding> staticRules(FrontmatterData frontmatter, List<String> lines,
            int bodyLine, @Nullable String project) {
        var findings = new ArrayList<WorkflowFinding>();
        if (frontmatter.authorLine > 0 && isReservedAuthor(frontmatter.author)) {
            findings.add(new WorkflowFinding(WorkflowFinding.STAGE_RULES, RULE_AUTHOR,
                    frontmatter.authorLine, 1, WorkflowFinding.SEVERITY_ERROR,
                    "the author is still plan-marshall; name yourself", project));
        }
        for (var index = bodyLine; index < lines.size(); index++) {
            var stripped = lines.get(index).strip();
            if ("goto".equals(stripped) || stripped.startsWith("goto ")) {
                findings.add(new WorkflowFinding(WorkflowFinding.STAGE_RULES, RULE_GOTO, index + 1, 1,
                        WorkflowFinding.SEVERITY_ERROR, "'goto' is not a keyword of the language", project));
            }
        }
        return findings;
    }

    /** @return whether the author names the binary after NFKC, format-character removal, strip and case folding */
    private static boolean isReservedAuthor(String author) {
        var folded = Normalizer.normalize(author, Normalizer.Form.NFKC)
                .replaceAll("\\p{Cf}", "")
                .strip()
                .toLowerCase(Locale.ROOT);
        return "plan-marshall".equals(folded);
    }

    private static List<WorkflowFinding> compiledInvariants(String name, List<String> lines, int bodyLine,
            @Nullable String project) {
        if ("phase-6-finalize".equals(name) && !String.join("\n", lines).contains("finalize.archive-plan")) {
            return List.of(new WorkflowFinding(WorkflowFinding.STAGE_INVARIANTS, "INV-FIN-1",
                    lineOf(lines, "state finalize.review", bodyLine), 3, WorkflowFinding.SEVERITY_ERROR,
                    "a mandatory finalize step is missing", project));
        }
        return List.of();
    }

    private static int lineOf(List<String> lines, String needle, int bodyLine) {
        return IntStream.range(bodyLine, lines.size())
                .filter(index -> lines.get(index).contains(needle))
                .findFirst().orElse(bodyLine) + 1;
    }

    private static WorkflowValidationResult.Structure parseStructure(FrontmatterData frontmatter,
            List<String> lines, int bodyLine) {
        var stripped = lines.subList(bodyLine, lines.size()).stream().map(String::strip).toList();
        var stateIndices = IntStream.range(0, stripped.size())
                .filter(index -> stripped.get(index).startsWith(PREFIX_STATE))
                .boxed()
                .toList();
        var states = IntStream.range(0, stateIndices.size())
                .mapToObj(ordinal -> structureState(stripped, stateIndices, ordinal))
                .toList();
        return new WorkflowValidationResult.Structure(frontmatter.name, frontmatter.entries,
                frontmatter.exits, states);
    }

    private static WorkflowValidationResult.StructureState structureState(List<String> lines,
            List<Integer> stateIndices, int ordinal) {
        var start = stateIndices.get(ordinal);
        var end = ordinal + 1 < stateIndices.size() ? stateIndices.get(ordinal + 1) : lines.size();
        var body = lines.subList(start + 1, end);
        var id = lines.get(start).substring(PREFIX_STATE.length()).strip().split("\\s+")[0];
        var outcomes = body.stream().filter(line -> line.contains("->")).toList();
        var calls = body.stream().filter(line -> line.startsWith(PREFIX_CALL))
                .map(line -> line.substring(PREFIX_CALL.length()).strip()).toList();
        return new WorkflowValidationResult.StructureState(id, "state", outcomes, calls);
    }

    /** @param text a placed unit's text @return the frontmatter the list serves, or null */
    private static WorkflowUnit.@Nullable Frontmatter frontmatterOf(String text) {
        var read = readFrontmatter(rawLines(text));
        if (read instanceof FrontmatterRead present) {
            var data = present.data;
            return new WorkflowUnit.Frontmatter(data.name, data.description, data.type, data.icon,
                    data.entries, data.exits, data.author, data.version, !data.signature.isEmpty());
        }
        return null;
    }

    private static ProcessTree compose(@Nullable String project) {
        var projectId = project != null ? project : MACHINE;
        var nodes = COMPOSED_PHASES.stream()
                .map(phase -> new ProcessNode(phase, phase, "phase", "planned", 1, 1, 0L, null,
                        List.of(), List.of(), null, null, Map.of()))
                .toList();
        return new ProcessTree("plan", "If a plan started now",
                new ProcessProjectRef(projectId, projectId, null, null), null, "execute", "planned", null,
                false, 1, new ProcessTokens(0L, 0L, 0L, false, 0, 0, true, false), nodes, List.of(),
                null, null, 0L, null, null);
    }

    /**
     * @param text the unit's text @return its lines, each without the carriage return of CRLF
     */
    private static List<String> rawLines(String text) {
        return Arrays.stream(text.split("\n", -1))
                .map(line -> line.endsWith("\r") ? line.substring(0, line.length() - 1) : line)
                .toList();
    }

    private static WorkflowUnit toUnit(Map<String, Object> map) {
        try {
            return WorkflowUnit.fromMap(map);
        } catch (IOException e) {
            throw new IllegalStateException("Malformed designer unit fixture: " + e.getMessage(), e);
        }
    }

    private static BuildingBlock toBlock(Map<String, Object> map) {
        try {
            return BuildingBlock.fromMap(map);
        } catch (IOException e) {
            throw new IllegalStateException("Malformed designer block fixture: " + e.getMessage(), e);
        }
    }

    private static String string(Map<String, Object> map, String key, String fallback) {
        var value = JsonTree.string(map, key);
        return value != null ? value : fallback;
    }

    private static List<Map<String, Object>> objectList(@Nullable Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        return list.stream().map(JsonTree::asObject).filter(Objects::nonNull).toList();
    }

    // --- The frontmatter reader, in core's grammar (UnitFrontmatterReader) ---------------

    /** The outcome of reading a unit's frontmatter: the fields, or the first refusal. */
    private sealed interface FrontmatterOutcome permits FrontmatterRead, FrontmatterRefused {
    }

    private record FrontmatterRead(FrontmatterData data, int bodyLine) implements FrontmatterOutcome {
    }

    private record FrontmatterRefused(int line, int column, String message) implements FrontmatterOutcome {
    }

    private static final class FrontmatterData {
        private String name = "";
        private String description = "";
        private String type = "";
        private String icon = "";
        private final List<String> entries = new ArrayList<>();
        private final List<String> exits = new ArrayList<>();
        private String author = "";
        private String version = "";
        private String signature = "";
        private int authorLine = 0;
    }

    /**
     * Reads the frontmatter from the head of the lines and returns the fields with the index of the
     * first body line, or the first refusal, at its 1-based line and column.
     */
    private static FrontmatterOutcome readFrontmatter(List<String> lines) {
        var state = new Reader(lines);
        try {
            var data = state.read();
            return new FrontmatterRead(data, state.bodyLine);
        } catch (Refusal refusal) {
            return new FrontmatterRefused(refusal.line, refusal.column, refusal.getMessage());
        }
    }

    /** The first refusal of the frontmatter reader, carried out of it. */
    private static final class Refusal extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final int line;
        private final int column;

        private Refusal(int line, int column, String message) {
            super(message, null, false, false);
            this.line = line;
            this.column = column;
        }
    }

    private static final class Reader {
        private final List<String> lines;
        private final FrontmatterData data = new FrontmatterData();
        private final Set<String> seenSingles = new HashSet<>();
        private final Set<String> entryNames = new HashSet<>();
        private final Set<String> exitNames = new HashSet<>();
        private final Set<String> inputNames = new HashSet<>();
        private final Set<String> slotNames = new HashSet<>();
        private final Set<String> readsConfig = new HashSet<>();
        private final Set<String> readsFact = new HashSet<>();
        private int inputs;
        private int slots;
        private String previousKey = "";
        private boolean inputOpen;
        private boolean inputTypeSeen;
        private String inputName = "";
        private boolean inputOptional;
        private @Nullable InputTypeSpec inputType;
        private boolean slotOpen;
        private boolean slotTypeSeen;
        private String lastElement = "";
        private boolean lastDescribed;
        private int bodyLine;

        private Reader(List<String> lines) {
            this.lines = lines;
        }

        private FrontmatterData read() {
            if (lines.isEmpty() || !FRONTMATTER_FENCE.equals(lines.get(0))) {
                throw new Refusal(1, 1, "the unit does not open with its frontmatter, a line '---'");
            }
            var close = -1;
            for (var i = 1; i < lines.size(); i++) {
                if (FRONTMATTER_FENCE.equals(lines.get(i))) {
                    close = i;
                    break;
                }
            }
            if (close < 0) {
                throw new Refusal(lines.size(), 1, "the frontmatter is not closed by a line '---'");
            }
            if (close + 1 > MAX_FRONTMATTER_LINES) {
                throw new Refusal(MAX_FRONTMATTER_LINES + 1, 1,
                        "the frontmatter holds more than %d lines".formatted(MAX_FRONTMATTER_LINES));
            }
            for (var i = 1; i < close; i++) {
                line(lines.get(i), i + 1);
            }
            closeInput(close + 1);
            closeSlot(close + 1);
            for (var key : REQUIRED_KEYS) {
                if (!seenSingles.contains(key)) {
                    throw new Refusal(close + 1, 1, "the frontmatter lacks the key '%s'".formatted(key));
                }
            }
            bodyLine = close + 1;
            return data;
        }

        private void line(String text, int number) {
            rejectForbiddenCharacters(text, number);
            if (text.isEmpty()) {
                throw new Refusal(number, 1, "a blank line in the frontmatter");
            }
            if (text.charAt(0) == ' ') {
                throw new Refusal(number, 1, "an indented line in the frontmatter");
            }
            if (text.startsWith("<<")) {
                throw new Refusal(number, 1, "a merge key in the frontmatter");
            }
            rejectIndicator(text, number, 1);
            var colon = text.indexOf(':');
            if (colon < 0) {
                throw new Refusal(number, 1, "a line of the frontmatter that is not 'key: value'");
            }
            var key = text.substring(0, colon);
            if (!KEYS.contains(key)) {
                throw new Refusal(number, 1, "the unknown key '%s' in the frontmatter".formatted(key));
            }
            var rest = text.substring(colon + 1);
            String value;
            int column;
            if (rest.isEmpty()) {
                value = "";
                column = colon + 2;
            } else if (rest.charAt(0) != ' ') {
                throw new Refusal(number, colon + 2,
                        "the key '%s' is not followed by ': '".formatted(key));
            } else {
                column = colon + 3;
                var raw = rest.substring(1);
                value = KEY_INPUT_DEFAULT.equals(key) && raw.length() >= 2 && raw.startsWith("[")
                        && raw.endsWith("]") ? raw : value(raw, number, column);
            }
            field(key, value, number, column);
            previousKey = key;
        }

        private void field(String key, String value, int number, int column) {
            if (handleDeclarationKey(key, value, number, column)) {
                return;
            }
            closeSlot(number);
            closeInput(number);
            if (SINGLE_KEYS.contains(key) && !seenSingles.add(key)) {
                throw new Refusal(number, 1, "the key '%s' is repeated in the frontmatter".formatted(key));
            }
            applyField(key, value, number, column);
        }

        private boolean handleDeclarationKey(String key, String value, int number, int column) {
            if (KEY_INPUT.equals(key)) {
                closeInput(number);
                openInput(value, number, column);
                return true;
            }
            if (INPUT_KEYS.contains(key)) {
                inputField(key, value, number, column);
                return true;
            }
            if (KEY_SLOT.equals(key)) {
                closeSlot(number);
                closeInput(number);
                openSlot(value, number, column);
                return true;
            }
            if (SLOT_KEYS.contains(key)) {
                slotField(key, value, number, column);
                return true;
            }
            return false;
        }

        private void applyField(String key, String value, int number, int column) {
            switch (key) {
                case KEY_NAME -> {
                    checkLength(key, value, 3, 100, number, column);
                    data.name = value;
                }
                case KEY_DESCRIPTION -> {
                    checkLength(key, value, 1, 1000, number, column);
                    data.description = value;
                }
                case KEY_TYPE -> {
                    if (!UNIT_TYPES.contains(value)) {
                        throw new Refusal(number, column,
                                "the type '%s' is none of %s".formatted(value, String.join(", ",
                                        List.of(KEY_WORKFLOW, "recipe", "subworkflow", "system", "task",
                                                "instance"))));
                    }
                    data.type = value;
                }
                case KEY_ICON -> {
                    if (!ICON_ID.matcher(value).matches() || value.contains("..")) {
                        throw new Refusal(number, column, "the icon '%s' is no icon id such as phase.init"
                                .formatted(value));
                    }
                    data.icon = value;
                }
                case KEYWORD_ENTRY -> {
                    checkElement(KEYWORD_ENTRY, value, entryNames, number, column);
                    data.entries.add(value);
                    lastElement = KEYWORD_ENTRY;
                    lastDescribed = false;
                }
                case KEYWORD_EXIT -> {
                    if (STEPPED_OUT.equals(value)) {
                        throw new Refusal(number, column,
                                "'stepped_out' is the implicit control exit and is never declared");
                    }
                    checkElement(KEYWORD_EXIT, value, exitNames, number, column);
                    data.exits.add(value);
                    lastElement = KEYWORD_EXIT;
                    lastDescribed = false;
                }
                case "entry_description" -> describe(KEYWORD_ENTRY, value, number, column);
                case "exit_description" -> describe(KEYWORD_EXIT, value, number, column);
                case "reads_config" -> readConfig(value, number, column);
                case "reads_fact" -> readFact(value, number, column);
                case KEY_MODIFICATION_DATE -> checkDate(value, number, column);
                case KEY_VERSION -> checkVersion(value, number, column);
                case KEY_AUTHOR -> {
                    checkLength(key, value, 1, 100, number, column);
                    data.author = value;
                    data.authorLine = number;
                }
                case KEY_SIGNATURE -> data.signature = value;
                default -> {
                    // every admitted key is handled above
                }
            }
        }

        private void readConfig(String value, int number, int column) {
            checkConfigKey(value, number, column);
            if (readsConfig.size() >= MAX_READS || !readsConfig.add(value)) {
                throw new Refusal(number, column,
                        "the reads_config value '%s' is declared twice or past the bound".formatted(value));
            }
        }

        private void readFact(String value, int number, int column) {
            if (!IDENTIFIER.matcher(value).matches()) {
                throw new Refusal(number, column,
                        "the fact kind '%s' is no identifier of at most 32 characters".formatted(value));
            }
            if (readsFact.size() >= MAX_READS || !readsFact.add(value)) {
                throw new Refusal(number, column,
                        "the reads_fact value '%s' is declared twice or past the bound".formatted(value));
            }
        }

        private void checkVersion(String value, int number, int column) {
            if (value.length() > 64 || !RELEASE_VERSION.matcher(value).matches()) {
                throw new Refusal(number, column,
                        "the version '%s' is no release version such as 1.0.0".formatted(value));
            }
            data.version = value;
        }

        private void checkElement(String kind, String value, Set<String> names, int number, int column) {
            if (!IDENTIFIER.matcher(value).matches()) {
                throw new Refusal(number, column,
                        "the %s '%s' is no identifier of at most 32 characters".formatted(kind, value));
            }
            if (!names.add(value)) {
                throw new Refusal(number, column, "the %s '%s' is declared twice".formatted(kind, value));
            }
        }

        private void describe(String elementKey, String value, int number, int column) {
            var descriptionKey = elementKey + "_description";
            if (!elementKey.equals(previousKey) || !lastElement.equals(elementKey)) {
                throw new Refusal(number, 1,
                        "the %s does not stand directly below its %s line".formatted(descriptionKey,
                                elementKey));
            }
            if (lastDescribed) {
                throw new Refusal(number, 1, "a second description of the %s".formatted(elementKey));
            }
            checkLength(descriptionKey, value, 1, 500, number, column);
            lastDescribed = true;
        }

        private void checkConfigKey(String value, int number, int column) {
            var segments = value.split("\\.", -1);
            for (var index = 0; index < segments.length; index++) {
                var segment = segments[index];
                if (!IDENTIFIER.matcher(segment).matches()) {
                    throw new Refusal(number, column,
                            "the configuration key '%s' is no dotted key of identifier segments"
                                    .formatted(value));
                }
                if ((index > 0 || !CONFIG_KEY_STEMS.contains(segment)) && RESERVED_KEYWORDS.contains(segment)) {
                    throw new Refusal(number, column,
                            "the configuration key '%s' names the reserved keyword '%s'".formatted(value, segment));
                }
            }
        }

        private void checkDate(String value, int number, int column) {
            var invalid = "the modification_date '%s' is no valid calendar date YYYY-MM-DD".formatted(value);
            if (!DATE.matcher(value).matches()) {
                throw new Refusal(number, column, invalid);
            }
            LocalDate date;
            try {
                date = LocalDate.parse(value);
            } catch (DateTimeParseException _) {
                throw new Refusal(number, column, invalid);
            }
            if (date.isAfter(LocalDate.now(ZoneOffset.UTC))) {
                throw new Refusal(number, column,
                        "the modification_date '%s' lies after the day of the validation".formatted(value));
            }
        }

        private void checkLength(String key, String value, int min, int max, int number, int column) {
            var length = value.codePointCount(0, value.length());
            if (length < min || length > max) {
                throw new Refusal(number, column, "the %s has %d characters, not %d to %d".formatted(key,
                        length, min, max));
            }
        }

        private void openInput(String value, int number, int column) {
            if (inputs >= MAX_INPUTS) {
                throw new Refusal(number, column,
                        "the frontmatter declares more than %d inputs".formatted(MAX_INPUTS));
            }
            if (!PARAM_NAME.matcher(value).matches()) {
                throw new Refusal(number, column,
                        "the input '%s' is no name of lowercase letters, digits and underscores, at most 32"
                                .formatted(value));
            }
            if (RESERVED_KEYWORDS.contains(value)) {
                throw new Refusal(number, column, "the input '%s' is a reserved keyword".formatted(value));
            }
            if (slotNames.contains(value)) {
                throw new Refusal(number, column,
                        "the input '%s' is the name of a slot of this unit".formatted(value));
            }
            if (!inputNames.add(value)) {
                throw new Refusal(number, column, "the input '%s' is declared twice".formatted(value));
            }
            inputOpen = true;
            inputTypeSeen = false;
            inputName = value;
            inputOptional = false;
            inputType = null;
        }

        private void refuseBesideOptional(String key, int number, int column) {
            if (inputOptional) {
                throw new Refusal(number, column,
                        "the input '%s' is optional and declares a %s; two ways to say the same".formatted(
                                inputName, key));
            }
        }

        private void inputField(String key, String value, int number, int column) {
            if (!inputOpen) {
                throw new Refusal(number, 1, "the %s does not stand below an 'input' line".formatted(key));
            }
            switch (key) {
                case KEY_INPUT_TYPE -> {
                    if (!KEY_INPUT.equals(previousKey)) {
                        throw new Refusal(number, 1,
                                "the input_type stands out of the order of its input; it follows 'input'");
                    }
                    inputOptional = value.endsWith("?");
                    inputType = parseInputType(value, number, column);
                    inputTypeSeen = true;
                }
                case KEY_INPUT_DEFAULT -> {
                    if (!KEY_INPUT_TYPE.equals(previousKey)) {
                        throw new Refusal(number, 1,
                                "the input_default stands out of the order of its input; it follows 'input_type'");
                    }
                    refuseBesideOptional(key, number, column);
                    if (value.isEmpty()) {
                        throw new Refusal(number, column, "the input_default is empty");
                    }
                    validateInputDefault(value, number, column);
                }
                case KEY_INPUT_FALLBACK -> {
                    if (!KEY_INPUT_TYPE.equals(previousKey) && !KEY_INPUT_DEFAULT.equals(previousKey)) {
                        throw new Refusal(number, 1,
                                "the input_fallback stands out of the order of its input; it follows 'input_type'");
                    }
                    refuseBesideOptional(key, number, column);
                    checkConfigKey(value, number, column);
                }
                default -> {
                    if (!KEY_INPUT_TYPE.equals(previousKey) && !KEY_INPUT_DEFAULT.equals(previousKey)
                            && !KEY_INPUT_FALLBACK.equals(previousKey)) {
                        throw new Refusal(number, 1,
                                "the input_description stands out of the order of its input; it follows 'input_type'");
                    }
                    checkLength(key, value, 1, 500, number, column);
                }
            }
        }

        private InputTypeSpec parseInputType(String value, int number, int column) {
            var text = value.endsWith("?") ? value.substring(0, value.length() - 1) : value;
            if (text.startsWith("enum[") && text.endsWith("]")) {
                return enumType(text.substring("enum[".length(), text.length() - 1), number, column);
            }
            if ("int".equals(text)) {
                return new InputTypeSpec(InputKind.INT, List.of(), null, null);
            }
            if (text.startsWith("int[") && text.endsWith("]")) {
                var bounds = range(text.substring("int[".length(), text.length() - 1), number, column);
                return new InputTypeSpec(InputKind.INT, List.of(), bounds[0], bounds[1]);
            }
            if (text.startsWith("list<enum[") && text.endsWith("]>")) {
                return enumListType(text.substring("list<enum[".length(), text.length() - 2), number, column);
            }
            if ("path".equals(text)) {
                return new InputTypeSpec(InputKind.OTHER, List.of(), null, null);
            }
            var ranged = parseTextOrCommitRange(text, number, column);
            if (ranged != null) {
                return ranged;
            }
            if (text.startsWith("list<path")) {
                return parsePathListType(value, text, number, column);
            }
            throw new Refusal(number, column,
                    "the input_type '%s' is none of enum[...], int, text[...], commit_message[...], path and list<...>"
                            .formatted(value));
        }

        private static InputTypeSpec enumType(String inside, int number, int column) {
            return new InputTypeSpec(InputKind.ENUM, enumValues(inside, number, column), null, null);
        }

        private static InputTypeSpec enumListType(String inside, int number, int column) {
            return new InputTypeSpec(InputKind.ENUM_LIST, enumValues(inside, number, column), null, null);
        }

        private static @Nullable InputTypeSpec parseTextOrCommitRange(String text, int number, int column) {
            if ("text".equals(text) || "commit_message".equals(text)) {
                throw new Refusal(number, column,
                        "the input_type '%s' lacks its range; write %s[<low>..<high>]".formatted(text, text));
            }
            if (text.startsWith("text[") && text.endsWith("]")) {
                return cappedType(text, "text[".length(), TEXT_CAP, number, column);
            }
            if (text.startsWith("commit_message[") && text.endsWith("]")) {
                return cappedType(text, "commit_message[".length(), COMMIT_MESSAGE_CAP, number, column);
            }
            return null;
        }

        private static InputTypeSpec cappedType(String text, int prefixLength, int cap, int number, int column) {
            var bounds = range(text.substring(prefixLength, text.length() - 1), number, column);
            withinCap(bounds[1], cap, text, number, column);
            return new InputTypeSpec(InputKind.OTHER, List.of(), null, null);
        }

        private static InputTypeSpec parsePathListType(String value, String text, int number, int column) {
            var inner = text.substring("list<path".length()).trim();
            if (">".equals(inner)) {
                throw new Refusal(number, column,
                        "the input_type 'list<path>' lacks its range; write list<path>[<low>..<high>]");
            }
            if (!inner.startsWith(">[") || !inner.endsWith("]")) {
                throw new Refusal(number, column,
                        "the input_type '%s' is no list<path> or list<path>[<low>..<high>]".formatted(value));
            }
            var bounds = range(inner.substring(2, inner.length() - 1), number, column);
            withinCap(bounds[1], PATH_LIST_CAP, text, number, column);
            return new InputTypeSpec(InputKind.OTHER, List.of(), null, null);
        }

        private static List<String> enumValues(String text, int number, int column) {
            var values = new ArrayList<String>();
            for (var value : text.split("\\|", -1)) {
                if (!ENUM_VALUE.matcher(value).matches()) {
                    throw new Refusal(number, column,
                            "the enum value '%s' is no value of letters, digits, '-' and '_'".formatted(value));
                }
                if (values.contains(value)) {
                    throw new Refusal(number, column, "the enum value '%s' occurs twice".formatted(value));
                }
                values.add(value);
            }
            return values;
        }

        private static int[] range(String text, int number, int column) {
            var separator = text.indexOf("..");
            if (separator < 0) {
                throw new Refusal(number, column, MESSAGE_TYPE_RANGE.formatted(text));
            }
            var low = text.substring(0, separator);
            var high = text.substring(separator + 2);
            if (!RANGE_LOW.matcher(low).matches() || !RANGE_HIGH.matcher(high).matches()) {
                throw new Refusal(number, column, MESSAGE_TYPE_RANGE.formatted(text));
            }
            try {
                var min = Integer.parseInt(low);
                var max = Integer.parseInt(high);
                if (min > max) {
                    throw new Refusal(number, column,
                            "the input_type range '%s' has its low bound above its high bound".formatted(text));
                }
                return new int[]{min, max};
            }
            catch (NumberFormatException _) {
                throw new Refusal(number, column, "the input_type range '%s' is out of range".formatted(text));
            }
        }

        private static void withinCap(int high, int cap, String source, int number, int column) {
            if (high > cap) {
                throw new Refusal(number, column,
                        "the input_type '%s' widens beyond the compiled cap %d".formatted(source, cap));
            }
        }

        private void validateInputDefault(String value, int number, int column) {
            var type = inputType;
            if (type == null) {
                throw new Refusal(number, column, "the input_default stands beside no input_type");
            }
            switch (type.kind()) {
                case ENUM -> validateEnumDefault(type, value, number, column);
                case INT -> validateIntDefault(type, value, number, column);
                case ENUM_LIST -> validateEnumListDefault(type, value, number, column);
                case OTHER -> throw defaultOutside(value, number, column);
            }
        }

        private Refusal defaultOutside(String value, int number, int column) {
            return new Refusal(number, column, MESSAGE_DEFAULT_OUTSIDE_TYPE.formatted(value, inputName));
        }

        private void validateEnumDefault(InputTypeSpec type, String value, int number, int column) {
            if (!ENUM_VALUE.matcher(value).matches() || !type.values().contains(value)) {
                throw defaultOutside(value, number, column);
            }
        }

        private void validateIntDefault(InputTypeSpec type, String value, int number, int column) {
            if (!INTEGER.matcher(value).matches()) {
                throw new Refusal(number, column, "the input_default '%s' is no integer".formatted(value));
            }
            try {
                var parsed = Integer.parseInt(value);
                if ((type.low() != null && parsed < type.low())
                        || (type.high() != null && parsed > type.high())) {
                    throw defaultOutside(value, number, column);
                }
            }
            catch (NumberFormatException _) {
                throw new Refusal(number, column,
                        "the input_default '%s' is out of the range of an integer".formatted(value));
            }
        }

        private void validateEnumListDefault(InputTypeSpec type, String value, int number, int column) {
            if (!value.startsWith("[") || !value.endsWith("]")) {
                throw new Refusal(number, column, MESSAGE_DEFAULT_LIST.formatted(value));
            }
            var inner = value.substring(1, value.length() - 1);
            var items = inner.isEmpty() ? List.<String>of() : enumListDefault(inner, value, number, column);
            if (!type.values().containsAll(items)) {
                throw defaultOutside(value, number, column);
            }
        }

        private static List<String> enumListDefault(String inner, String value, int number, int column) {
            var values = new ArrayList<String>();
            for (var element : inner.split(",", -1)) {
                var trimmed = element.trim();
                if (!ENUM_VALUE.matcher(trimmed).matches()) {
                    throw new Refusal(number, column, MESSAGE_DEFAULT_LIST.formatted(value));
                }
                if (values.contains(trimmed)) {
                    throw new Refusal(number, column,
                            "the input_default '%s' repeats the value '%s'".formatted(value, trimmed));
                }
                values.add(trimmed);
            }
            return values;
        }

        private enum InputKind {
            ENUM, INT, ENUM_LIST, OTHER
        }

        private record InputTypeSpec(InputKind kind, List<String> values,
        @Nullable Integer low, @Nullable Integer high) {
        }

        private void closeInput(int number) {
            if (!inputOpen) {
                return;
            }
            if (!inputTypeSeen) {
                throw new Refusal(number, 1, "an input lacks its input_type");
            }
            inputs++;
            inputOpen = false;
        }

        private void openSlot(String value, int number, int column) {
            if (slots >= MAX_INPUTS) {
                throw new Refusal(number, column,
                        "the frontmatter declares more than %d slots".formatted(MAX_INPUTS));
            }
            if (!PARAM_NAME.matcher(value).matches()) {
                throw new Refusal(number, column,
                        "the slot '%s' is no name of lowercase letters, digits and underscores, at most 32"
                                .formatted(value));
            }
            if (RESERVED_KEYWORDS.contains(value)) {
                throw new Refusal(number, column, "the slot '%s' is a reserved keyword".formatted(value));
            }
            if (inputNames.contains(value)) {
                throw new Refusal(number, column,
                        "the slot '%s' is the name of an input of this unit".formatted(value));
            }
            if (!slotNames.add(value)) {
                throw new Refusal(number, column, "the slot '%s' is declared twice".formatted(value));
            }
            slotOpen = true;
            slotTypeSeen = false;
        }

        private void slotField(String key, String value, int number, int column) {
            if (!slotOpen) {
                throw new Refusal(number, 1, "the %s does not stand below a 'slot' line".formatted(key));
            }
            if (KEY_SLOT_TYPE.equals(key)) {
                if (!KEY_SLOT.equals(previousKey)) {
                    throw new Refusal(number, 1,
                            "the slot_type stands out of the order of its slot; it follows 'slot'");
                }
                parseInputType(value, number, column);
                if (value.endsWith("?")) {
                    throw new Refusal(number, column, "a slot_type must not be optional");
                }
                slotTypeSeen = true;
            } else {
                if (!KEY_SLOT_TYPE.equals(previousKey)) {
                    throw new Refusal(number, 1,
                            "the slot_description stands out of the order of its slot; it follows 'slot_type'");
                }
                checkLength(key, value, 1, 500, number, column);
            }
        }

        private void closeSlot(int number) {
            if (!slotOpen) {
                return;
            }
            if (!slotTypeSeen) {
                throw new Refusal(number, 1, "a slot lacks its slot_type");
            }
            slots++;
            slotOpen = false;
        }

        private static String value(String raw, int number, int column) {
            if (raw.isEmpty() || raw.charAt(0) == ' ') {
                throw new Refusal(number, column - 1, "a blank after ': ' that starts no value");
            }
            if (raw.charAt(0) == '"') {
                return quoted(raw, number, column);
            }
            rejectIndicator(raw, number, column);
            if (raw.endsWith(" ")) {
                throw new Refusal(number, column + raw.length() - 1, "a plain value with a trailing blank");
            }
            var comment = raw.indexOf(" #");
            if (comment >= 0) {
                throw new Refusal(number, column + comment + 1, "a comment in the frontmatter");
            }
            var mapping = raw.indexOf(": ");
            if (mapping >= 0) {
                throw new Refusal(number, column + mapping,
                        "a plain value that contains ': '; write the value double-quoted");
            }
            return raw;
        }

        private static String quoted(String raw, int number, int column) {
            var value = new StringBuilder();
            var index = 1;
            while (index < raw.length()) {
                var character = raw.charAt(index);
                if (character == '\\') {
                    if (index + 1 < raw.length()
                            && (raw.charAt(index + 1) == '"' || raw.charAt(index + 1) == '\\')) {
                        value.append(raw.charAt(index + 1));
                        index += 2;
                        continue;
                    }
                    throw new Refusal(number, column + index,
                            "a double-quoted value admits the escapes \\\" and \\\\ only");
                }
                if (character == '"') {
                    if (index != raw.length() - 1) {
                        throw new Refusal(number, column + index + 1,
                                "content after the closing quote of the value");
                    }
                    return value.toString();
                }
                value.append(character);
                index++;
            }
            throw new Refusal(number, column, "the double-quoted value is not closed");
        }

        private static void rejectIndicator(String text, int number, int column) {
            var first = text.charAt(0);
            var construct = switch (first) {
                case '!' -> "a tag";
                case '&' -> "an anchor";
                case '*' -> "an alias";
                case '{', '[' -> "a flow collection";
                case '|', '>' -> "a block scalar";
                case '#' -> "a comment";
                default -> INDICATORS.indexOf(first) >= 0
                        ? "the YAML indicator '%c', which opens neither a key nor a plain or double-quoted value"
                        .formatted(first)
                        : null;
            };
            if (construct != null) {
                throw new Refusal(number, column, construct + " in the frontmatter");
            }
        }

        private static void rejectForbiddenCharacters(String text, int number) {
            for (var index = 0; index < text.length(); index++) {
                var codePoint = text.codePointAt(index);
                if (Character.isISOControl(codePoint)) {
                    throw new Refusal(number, index + 1,
                            "the control character U+%04X in the frontmatter".formatted(codePoint));
                }
                int type = Character.getType(codePoint);
                if (type == Character.FORMAT || type == Character.LINE_SEPARATOR
                        || type == Character.PARAGRAPH_SEPARATOR) {
                    throw new Refusal(number, index + 1,
                            "the format character U+%04X in the frontmatter".formatted(codePoint));
                }
            }
        }
    }

}
