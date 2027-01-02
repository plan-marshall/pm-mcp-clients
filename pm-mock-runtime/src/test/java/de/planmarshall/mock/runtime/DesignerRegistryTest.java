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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.designer.UnitPlacingResult;
import de.planmarshall.api.designer.WorkflowFinding;
import de.planmarshall.api.designer.WorkflowUnit;
import de.planmarshall.api.designer.WorkflowValidationRequest;
import de.planmarshall.api.designer.WorkflowValidationResult;
import de.planmarshall.api.designer.WorkflowValidationResult.Stage;
import de.planmarshall.mock.scenario.RouteDefinition;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.StateDefinition;

@DisplayName("DesignerRegistry")
@EnableGeneratorController
class DesignerRegistryTest {

    private static final String BASE_STATE = "designer.ready";

    private final DesignerRegistry registry = new DesignerRegistry();

    private static String lowerLetters() {
        return Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
    }

    /** A unit in core's grammar with the required frontmatter keys and the given body lines. */
    private static String unit(String name, String... body) {
        var lines = new ArrayList<>(List.of(
                "---",
                "name: Unit " + name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1),
                "description: A unit of the test.",
                "type: subworkflow",
                "icon: workflow.default",
                "modification_date: 2026-10-14",
                "version: 1.0.0",
                "author: Oliver Wolff",
                "---",
                "workflow " + name + " version 1 format 1"));
        lines.addAll(List.of(body));
        return String.join("\n", lines) + "\n";
    }

    private static String headerOnly(String name) {
        return "workflow " + name + " version 1 format 1\n";
    }

    private static WorkflowValidationResult validate(String text, String project) {
        return new DesignerRegistry().validate(new WorkflowValidationRequest(text, null, null, project, null));
    }

    private static Scenario scenario(Map<String, RouteDefinition> routes, Map<String, Object> designer) {
        var representation = new LinkedHashMap<String, Object>();
        representation.put("scope", Map.of("kind", "machine"));
        representation.put("state", Map.of("state_id", BASE_STATE, "kind", "operator_wait"));
        representation.put("facts", Map.of("runtime", Map.of("designer", designer)));
        var states = new LinkedHashMap<String, StateDefinition>();
        states.put(BASE_STATE, new StateDefinition(representation, Map.of(), List.of(), null));
        return new Scenario(1, "designer-test", "DesignerRegistry test", BASE_STATE, "CODE", routes, states);
    }

    private static List<String> statuses(WorkflowValidationResult result) {
        return result.stages().stream().map(Stage::status).toList();
    }

    @Nested
    @DisplayName("Validating a unit")
    class Validating {

        @Test
        @DisplayName("refuses the old form, whose header stands before the frontmatter, at line 1")
        void refusesTheOldForm() {
            var text = String.join("\n",
                    headerOnly(lowerLetters()).strip(),
                    "---",
                    "name: Old Form",
                    "description: Written in the form before core's grammar.",
                    "type: subworkflow",
                    "icon: workflow.default",
                    "author: Oliver Wolff",
                    "release: 0.9.0",
                    "entry start",
                    "exit merged",
                    "---",
                    "state start",
                    "");

            var result = validate(text, null);

            assertFalse(result.valid());
            assertEquals(List.of(Stage.STATUS_FAILED, Stage.STATUS_NOT_RUN, Stage.STATUS_NOT_RUN, Stage.STATUS_NOT_RUN),
                    statuses(result));
            var finding = result.findings().getFirst();
            assertEquals("FRONTMATTER", finding.rule());
            assertEquals(1, finding.line());
            assertEquals(1, finding.column());
            assertEquals("the unit does not open with its frontmatter, a line '---'", finding.message());
        }

        @Test
        @DisplayName("refuses an unknown key and an indented line at the line and column core names")
        void refusesAnUnknownKeyAndAnIndentedLine() {
            var unknown = unit(lowerLetters()).replace("icon: workflow.default", "icon: workflow.default\ncustom: kept");
            var unknownFinding = validate(unknown, null).findings().getFirst();
            assertEquals("FRONTMATTER", unknownFinding.rule());
            assertEquals(6, unknownFinding.line());
            assertEquals("the unknown key 'custom' in the frontmatter", unknownFinding.message());

            var indented = unit(lowerLetters()).replace("icon: workflow.default", "icon: workflow.default\n  nested: x");
            var indentedFinding = validate(indented, null).findings().getFirst();
            assertEquals(6, indentedFinding.line());
            assertEquals("an indented line in the frontmatter", indentedFinding.message());
        }

        @Test
        @DisplayName("refuses a missing required key, a repeated key, and a description off its element")
        void refusesTheClosedShapeOfTheFrontmatter() {
            var withoutAuthor = unit(lowerLetters()).replace("author: Oliver Wolff\n", "");
            assertTrue(validate(withoutAuthor, null).findings().getFirst().message()
                    .contains("lacks the key 'author'"));

            var repeated = unit(lowerLetters()).replace("version: 1.0.0", "version: 1.0.0\nversion: 1.0.0");
            assertEquals("the key 'version' is repeated in the frontmatter",
                    validate(repeated, null).findings().getFirst().message());

            var misplaced = unit(lowerLetters()).replace("icon: workflow.default",
                    "icon: workflow.default\nexit: done\nentry_description: misplaced");
            assertEquals("the entry_description does not stand directly below its entry line",
                    validate(misplaced, null).findings().getFirst().message());
        }

        @Test
        @DisplayName("reads core's example and the fields the designer does not edit")
        void acceptsCoresExample() {
            var example = String.join("\n",
                    "---",
                    "name: Commit and Push",
                    "description: Commits the changes of the plan's worktree and pushes its branch as the push mode says.",
                    "type: subworkflow",
                    "icon: git.commit",
                    "entry: commit",
                    "entry_description: The worktree holds the changes to commit, or is clean.",
                    "exit: done",
                    "exit_description: Commit and push are settled; the result record says what was committed, pushed, or landed.",
                    "reads_config: project.review.currency",
                    "reads_fact: push_remote",
                    "input: push_mode",
                    "input_type: enum[push|no_push]",
                    "input_description: Whether the branch is pushed.",
                    "input: attempts",
                    "input_type: int[1..5]",
                    "input_default: 2",
                    "modification_date: 2026-10-14",
                    "version: 1.0.0",
                    "author: Oliver Wolff",
                    "---",
                    "workflow git.commit_and_push version 1 format 1",
                    "scope subworkflow",
                    "entry commit -> git.inspect-worktree",
                    "");

            var result = validate(example, null);

            assertTrue(result.valid(), () -> String.valueOf(result.findings()));
            assertEquals("Commit and Push", result.structure().displayName());
            assertEquals(List.of("commit"), result.structure().entries());
            assertEquals(List.of("done"), result.structure().exits());
        }

        @Test
        @DisplayName("fails the parse at the first body line when it is no header")
        void failsTheParseAtTheHeader() {
            var text = "---\nname: Unit x\ndescription: x\ntype: subworkflow\nicon: workflow.default\n"
                    + "modification_date: 2026-10-14\nversion: 1.0.0\nauthor: Oliver Wolff\n---\n"
                    + lowerLetters() + "\n";

            var result = validate(text, null);

            assertFalse(result.valid());
            assertEquals(List.of(Stage.STATUS_FAILED, Stage.STATUS_NOT_RUN, Stage.STATUS_NOT_RUN, Stage.STATUS_NOT_RUN),
                    statuses(result));
            assertEquals("Rule 1", result.findings().getFirst().rule());
            assertEquals(10, result.findings().getFirst().line());
        }

        @Test
        @DisplayName("fails the static rules for a plan-marshall author and a goto")
        void failsTheStaticRules() {
            var text = unit(lowerLetters(), "goto").replace("author: Oliver Wolff", "author: plan-marshall");

            var result = validate(text, null);

            assertFalse(result.valid());
            assertEquals(List.of(Stage.STATUS_PASSED, Stage.STATUS_FAILED, Stage.STATUS_NOT_RUN,
                    Stage.STATUS_NOT_RUN), statuses(result));
            assertEquals(List.of("frontmatter.author", "Rule 6"),
                    result.findings().stream().map(WorkflowFinding::rule).toList());
            assertEquals(8, result.findings().getFirst().line());
            assertEquals(11, result.findings().get(1).line());
        }

        @Test
        @DisplayName("checks the compiled invariants of the unit the header names")
        void failsTheInvariants() {
            var text = unit("phase-6-finalize", "state finalize.review");

            var result = new DesignerRegistry().validate(
                    new WorkflowValidationRequest(text, null, lowerLetters(), null, null));

            assertFalse(result.valid());
            assertEquals(Stage.STATUS_FAILED, result.stages().get(2).status());
            assertEquals("INV-FIN-1", result.findings().getFirst().rule());
            assertEquals(11, result.findings().getFirst().line());
        }

        @Test
        @DisplayName("accepts a valid unit and composes it only where a project is named or enrolled")
        void acceptsAUnit() {
            var name = lowerLetters();
            var displayName = "Unit " + name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
            var text = unit(name, "state a", "call x", "ok -> done");

            var machine = validate(text, null);
            var project = validate(text, lowerLetters());

            assertTrue(machine.valid(), () -> String.valueOf(machine.findings()));
            assertEquals(Stage.STATUS_NOT_RUN, machine.stages().getLast().status(),
                    "no project to compose for");
            assertNull(machine.composed());
            assertEquals(displayName, machine.structure().displayName());
            assertEquals(List.of(), machine.structure().entries());
            assertEquals(List.of(), machine.structure().exits());
            assertEquals(1, machine.structure().states().size());
            assertTrue(project.valid());
            assertEquals(List.of(Stage.STATUS_PASSED, Stage.STATUS_PASSED, Stage.STATUS_PASSED, Stage.STATUS_PASSED),
                    statuses(project));
            assertNotNull(project.composed());
        }

        @Test
        @DisplayName("reads a bracketed list default and refuses a default beside an optional input")
        void readsABracketedListDefaultAndRefusesDefaultBesideOptional() {
            var name = lowerLetters();
            var withList = unit(name).replace("icon: workflow.default",
                    String.join("\n",
                            "icon: workflow.default",
                            "input: modes",
                            "input_type: list<enum[a|b|stepped_out]>",
                            "input_default: [a, b]"));
            var accepted = validate(withList, null);
            assertTrue(accepted.valid(), () -> String.valueOf(accepted.findings()));

            var optionalWithDefault = unit(name).replace("icon: workflow.default",
                    "icon: workflow.default\ninput: maybe\ninput_type: int?\ninput_default: 1");
            var refused = validate(optionalWithDefault, null);
            assertFalse(refused.valid());
            assertEquals("FRONTMATTER", refused.findings().getFirst().rule());
            assertTrue(refused.findings().getFirst().message().contains("is optional and declares a input_default"),
                    refused.findings().getFirst().message());
        }

        @Test
        @DisplayName("reads every input type, optional input, slot and config stem core admits")
        void readsEveryInputTypeAndSlot() {
            var block = String.join("\n",
                    "reads_config: local-config.foo",
                    "input: mode",
                    "input_type: enum[a|b]",
                    "input_default: a",
                    "input: count",
                    "input_type: int[0..5]",
                    "input_default: 0",
                    "input: many",
                    "input_type: list<enum[a|b]>",
                    "input_default: [a, b]",
                    "input: maybe",
                    "input_type: int?",
                    "input: note",
                    "input_type: text[1..2000]",
                    "input: msg",
                    "input_type: commit_message[1..2000]",
                    "input: p",
                    "input_type: path",
                    "input: ps",
                    "input_type: list<path>[1..500]",
                    "slot: s",
                    "slot_type: enum[x|y]",
                    "slot_description: A slot.");
            var text = unit(lowerLetters()).replace("icon: workflow.default",
                    "icon: workflow.default\n" + block);
            var result = validate(text, null);
            assertTrue(result.valid(), () -> String.valueOf(result.findings()));
        }

        @Test
        @DisplayName("refuses defaults outside the input type, reserved names and reserved config words")
        void refusesInputDefaultsAndReservedNames() {
            var lines = List.of(
                    "input: n\ninput_type: int\ninput_default: [a, b]",
                    "input: n\ninput_type: int[1..5]\ninput_default: 6",
                    "input: n\ninput_type: enum[a|b]\ninput_default: c",
                    "input: n\ninput_type: enum[a|b]\ninput_default: [a]",
                    "input: n\ninput_type: enum[a|a]",
                    "input: n\ninput_type: list<enum[a|b]>\ninput_default: [a, a]",
                    "input: n\ninput_type: list<enum[a|b]>\ninput_default: [c]",
                    "input: n\ninput_type: list<enum[a|b]>\ninput_default: a",
                    "input: n\ninput_type: text[1..10]\ninput_default: a",
                    "input: n\ninput_type: text",
                    "input: n\ninput_type: commit_message",
                    "input: n\ninput_type: text[1..2001]",
                    "input: n\ninput_type: commit_message[1..2001]",
                    "input: n\ninput_type: list<path>",
                    "input: n\ninput_type: list<path>[1..501]",
                    "input: n\ninput_type: int[5..1]",
                    "input: n\ninput_type: int[01..5]",
                    "input: n\ninput_type: bool",
                    "input: n\ninput_type: int?\ninput_fallback: project.foo",
                    "input: state\ninput_type: int",
                    "slot: state\nslot_type: path",
                    "reads_config: state.foo",
                    "reads_config: workflow.state");
            for (var block : lines) {
                var text = unit(lowerLetters()).replace("icon: workflow.default",
                        "icon: workflow.default\n" + block);
                var result = validate(text, null);
                assertFalse(result.valid(), block);
                assertEquals("FRONTMATTER", result.findings().getFirst().rule(), block);
            }
        }

        @Test
        @DisplayName("reads entries and exits with their descriptions from the closed keys")
        void readsEntriesAndExitsWithDescriptions() {
            var text = unit(lowerLetters(), "state a")
                    .replace("icon: workflow.default",
                            "icon: workflow.default\nentry: start\nentry_description: Begins\nexit: done");

            var result = validate(text, null);

            assertTrue(result.valid(), () -> String.valueOf(result.findings()));
            assertEquals(List.of("start"), result.structure().entries());
            assertEquals(List.of("done"), result.structure().exits());
        }
    }

    @Nested
    @DisplayName("Placing and removing a unit")
    class Placing {

        @Test
        @DisplayName("places a unit at the machine level, replacing only the machine level of the same name")
        void placesAtTheMachineLevel() {
            var name = lowerLetters();
            var text = unit(name);

            registry.place(name, DesignerRegistry.MACHINE, text, lowerLetters(), "1.0");
            var placed = registry.place(name, DesignerRegistry.MACHINE, text, lowerLetters(), "1.0");

            assertEquals(List.of(UnitPlacingResult.STEP_WRITTEN), placed.steps());
            assertEquals("sha256:machine-r3", registry.digest(DesignerRegistry.MACHINE), "each placing is a revision");
            assertEquals(1, registry.machineUnits().size(), "the second placing replaced the first");
            assertNotNull(registry.machineUnits().getFirst().frontmatter());
            assertEquals(WorkflowUnit.LEVEL_MACHINE, registry.machineUnits().getFirst().levelInForce());
        }

        @Test
        @DisplayName("keeps the compiled default below a placed machine copy, and the removal puts it in force")
        void keepsTheDefaultBelowAPlacedCopy() {
            var name = lowerLetters();
            var defaultLevel = Map.<String, Object>of(
                    "level", "default", "revision", 1, "digest", "sha256:" + name + "-d1",
                    "text", headerOnly(name));
            var machineLevel = Map.<String, Object>of(
                    "level", "machine", "revision", 2, "digest", "sha256:" + name + "-m2",
                    "text", unit(name, "state old"));
            var routes = new LinkedHashMap<String, RouteDefinition>();
            routes.put("GET /api/v1/workflows", RouteDefinition.of(List.of(Map.of(
                    "name", name, "group", "project_owned", "level_in_force", "machine",
                    "levels", List.of(machineLevel, defaultLevel)))));
            registry.init(scenario(routes, Map.of()));

            registry.place(name, DesignerRegistry.MACHINE, unit(name, "state a"), lowerLetters(), "1.0");
            var placed = registry.findUnit(DesignerRegistry.MACHINE, name);
            assertEquals(2, placed.levels().size(), "the default stays below the placed copy");
            assertEquals("machine", placed.levelInForce());

            registry.remove(name, DesignerRegistry.MACHINE);
            var after = registry.findUnit(DesignerRegistry.MACHINE, name);

            assertNotNull(after, "the unit with its default level remains in the list");
            assertEquals(1, after.levels().size());
            assertEquals("default", after.levels().getFirst().level());
            assertEquals("default", after.levelInForce(), "the default stands in force after the removal");
        }

        @Test
        @DisplayName("places a unit in a project by a short landing")
        void placesInAProject() {
            var name = lowerLetters();
            var project = lowerLetters();
            var text = unit(name);

            var before = registry.digest(project);

            var placed = registry.place(name, project, text, lowerLetters(), "1.0");

            assertEquals(List.of(UnitPlacingResult.STEP_WRITTEN, UnitPlacingResult.STEP_COMMITTED,
                    UnitPlacingResult.STEP_LANDED), placed.steps());
            assertNotEquals(before, registry.digest(project), "placing in a project the scenario did not seed changes its digest, so the app reloads");
            assertEquals(registry.digest(project), registry.projectCatalogue(project).digest());
            assertNotNull(registry.findUnit(project, name));
            assertNotNull(registry.findUnit(project, name).frontmatter());
        }

        @Test
        @DisplayName("removes a unit, and a removal in a project without units changes nothing else")
        void removes() {
            var name = lowerLetters();
            registry.place(name, DesignerRegistry.MACHINE, headerOnly(name), lowerLetters(), "1.0");
            var unknownProject = lowerLetters();

            registry.remove(name, DesignerRegistry.MACHINE);
            var removed = registry.remove(name, unknownProject);

            assertTrue(registry.machineUnits().isEmpty());
            assertEquals(UnitPlacingResult.STATUS_LANDED, removed.status());
            assertNull(registry.findUnit(unknownProject, name));
        }
    }

    @Nested
    @DisplayName("Seeding from the scenario")
    class Seeding {

        @Test
        @DisplayName("holds nothing without a scenario")
        void withoutAScenario() {
            registry.init(null);

            assertTrue(registry.enrolledProjects().isEmpty());
            assertTrue(registry.machineUnits().isEmpty());
            assertEquals("0.0.0", registry.machineCatalogue().runtimeVersion());
        }

        @Test
        @DisplayName("seeds from the routes, and the state's designer fixture replaces what it names")
        void stateFixtureReplacesTheRoutes() {
            var routeProject = lowerLetters();
            var fixtureProject = lowerLetters() + "-fixture";
            var routeUnit = lowerLetters();
            var machineUnit = lowerLetters();
            var fixtureUnit = lowerLetters();
            var routes = new LinkedHashMap<String, RouteDefinition>();
            routes.put("GET /api/v1/workflows", RouteDefinition.of(List.of(Map.of("name", routeUnit))));
            routes.put("GET /api/v1/workflows/catalogue", RouteDefinition.of(Map.of("version", " ")));
            routes.put("GET /api/v1/projects/" + routeProject + "/workflows",
                    RouteDefinition.of(Map.of("units", List.of(Map.of("name", routeUnit)))));
            routes.put("GET /api/v1/projects/" + routeProject + "/nested/workflows",
                    RouteDefinition.of(Map.of("units", List.of())));
            var designer = Map.<String, Object>of(
                    "machine_units", List.of(Map.of("name", machineUnit)),
                    "machine_blocks", "no list",
                    "project_units", Map.of(fixtureProject, List.of(Map.of("name", fixtureUnit))),
                    "project_blocks", Map.of(fixtureProject, List.of(Map.of("kind", "keyword", "name", "state"))));

            registry.init(scenario(routes, designer));

            assertEquals("0.0.0", registry.machineCatalogue().runtimeVersion(), "a blank version is no version");
            assertEquals(List.of(machineUnit), registry.machineUnits().stream().map(WorkflowUnit::name).toList());
            assertTrue(registry.machineCatalogue().blocks().isEmpty(), "a block fixture that is no list holds none");
            assertEquals(List.of(fixtureUnit),
                    registry.projectUnits(fixtureProject).stream().map(WorkflowUnit::name).toList());
            assertEquals(1, registry.projectCatalogue(fixtureProject).blocks().size());
            assertTrue(registry.projectUnits(routeProject).isEmpty(), "the fixture's projects replace the routes'");
            assertEquals(Set.of(routeProject), registry.enrolledProjects(),
                    "the enrolled projects are those of the routes, a nested path names none");
        }

        @Test
        @DisplayName("seeds from the named state merged over base state, and falls back to start")
        void seedsFromNamedStateOverBase() {
            var project = lowerLetters();
            var startState = new LinkedHashMap<String, Object>();
            startState.put("scope", Map.of("kind", "machine"));
            startState.put("state", Map.of("state_id", BASE_STATE, "kind", "operator_wait"));
            startState.put("facts", Map.of("runtime", Map.of("designer", Map.of("projects", List.of(project)))));

            var gotoStateId = "designer.no-project";
            var gotoState = new LinkedHashMap<String, Object>();
            gotoState.put("scope", Map.of("kind", "workspace", "project_id", project));
            gotoState.put("state", Map.of("state_id", gotoStateId, "kind", "operator_wait"));
            gotoState.put("facts", Map.of("runtime", Map.of("designer", Map.of("projects", List.of()))));

            var states = new LinkedHashMap<String, StateDefinition>();
            states.put(BASE_STATE, new StateDefinition(startState, Map.of(), List.of(), null));
            states.put(gotoStateId, new StateDefinition(gotoState, Map.of(), List.of(), null));
            var scenario = new Scenario(1, "designer-goto-test", "DesignerRegistry goto test",
                    BASE_STATE, "CODE", Map.of(), states);

            registry.init(scenario, gotoStateId);
            assertTrue(registry.enrolledProjects().isEmpty(), "goto target clears projects over base state");

            registry.init(scenario);
            assertEquals(Set.of(project), registry.enrolledProjects(), "single-arg init seeds START state");
        }
    }
}
