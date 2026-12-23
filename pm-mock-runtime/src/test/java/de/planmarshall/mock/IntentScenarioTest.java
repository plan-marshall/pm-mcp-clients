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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.intent.BuilderCheckResource;
import de.planmarshall.api.intent.CriterionStatus;
import de.planmarshall.api.intent.DeliverableRecord;
import de.planmarshall.api.intent.DoneWhenCheck;
import de.planmarshall.api.intent.EpicIntentResource;
import de.planmarshall.api.intent.IntentDecider;
import de.planmarshall.api.intent.OutlineResource;
import de.planmarshall.api.intent.PlanIntentResource;
import de.planmarshall.api.interaction.OperatorStateResource;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.mock.scenario.ScenarioLoader;
import de.planmarshall.mock.scenario.ScenarioRegistry;

@DisplayName("Intent scenarios")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class IntentScenarioTest {

    private static final String AUTH_HEADER = "Authorization";
    private static final String STATE = StandardScenarios.RUNNING_WORK + "#intent.ready";

    @Nested
    @DisplayName("The plan's intent record")
    class PlanIntent {

        @Test
        @DisplayName("serves the intent record with its criteria and their verdicts")
        void servesIntentRecord() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                assertEquals(StandardScenarios.RUNNING_WORK, runtime.currentScenarioName());
                assertEquals("intent.ready", runtime.currentStateName());

                var response = get(runtime, "/api/v1/plans/fix-relay/intent");
                assertEquals(200, response.status(), response.bodyText());

                var intent = PlanIntentResource.fromJson(response.bodyText());
                assertEquals("fix-relay", intent.planId());
                assertEquals(3, intent.revision());
                assertEquals(4, intent.criteria().size());
                assertEquals(1, intent.notVerifiedCount());
                assertTrue(intent.hasNotVerified());
                assertEquals(1, intent.notMetCount());
                assertEquals(2, intent.metCount());

                var notVerified = intent.criterion("AC-003");
                assertEquals(CriterionStatus.NOT_VERIFIED, notVerified.status());
                assertEquals("The mock harness does not expose the reconnect counter.",
                        notVerified.statusReason());
            }
        }

        @Test
        @DisplayName("serves the non-goals as items and the decisions with the role decider")
        void servesGrownIntentShapes() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var intent = PlanIntentResource.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/intent").bodyText());

                assertEquals(2, intent.nonGoals().size());
                assertEquals("NG-1", intent.nonGoals().getFirst().id());
                assertEquals("Change the on-disk queue format.", intent.nonGoals().getFirst().text());
                assertEquals(List.of("NG-1", "NG-2"),
                        intent.nonGoals().stream().map(PlanIntentResource.NonGoal::id).toList());
                assertEquals(3, intent.operatorDecisions().size());
                assertEquals(1, intent.roleCalls().size());

                var fact = intent.decisions().stream()
                        .filter(decision -> decision.decider() == IntentDecider.FACT).findFirst().orElseThrow();
                assertEquals("pm-relay/src/main/java/de/planmarshall/relay/EventQueue.java", fact.evidence());
                assertEquals(PlanIntentResource.AdrRelation.FOLLOWS,
                        intent.decisions().getFirst().adr().relation());
                assertEquals("ADR-0001", intent.decisions().getFirst().adr().adrId());
                assertEquals(PlanIntentResource.AdrRelation.CONTRADICTS,
                        intent.decisions().getLast().adr().relation());
                assertEquals("ADR-0002", intent.decisions().getLast().adr().adrId());
            }
        }

        @Test
        @DisplayName("serves the pending builder check with its questions")
        void servesBuilderCheck() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var intent = PlanIntentResource.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/intent").bodyText());

                var check = intent.builderCheck();
                assertNotNull(check);
                assertEquals(BuilderCheckResource.Resolution.PENDING, check.resolution());
                assertEquals(1, check.operatorQuestions().size());
                assertEquals(1, check.recommendedQuestions().size());
                assertEquals("BQ-001", check.operatorQuestions().getFirst().id());
                assertTrue(check.operatorQuestions().getFirst().needsOperator());
                assertEquals("BQ-003", check.questions().get(2).id());
                assertEquals("AC-002", check.questions().get(2).answer());
            }
        }

        @Test
        @DisplayName("serves the fully onboarded scenario's grown intent fixtures")
        void servesFullyOnboardedIntent() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.FULLY_ONBOARDED)) {
                var intent = PlanIntentResource.fromJson(
                        get(runtime, "/api/v1/plans/fix-relay/intent").bodyText());

                assertEquals("fix-relay", intent.planId());
                assertEquals(1, intent.roleCalls().size());
                assertEquals("NG-1", intent.nonGoals().getFirst().id());
                var check = intent.builderCheck();
                assertNotNull(check);
                assertEquals(BuilderCheckResource.Resolution.NOT_RUN, check.resolution());
                assertEquals("The builder check task was lost before it could start.", check.reason());
                assertTrue(check.questions().isEmpty());
            }
        }

        @Test
        @DisplayName("answers another plan id from the same fixture")
        void servesAnotherPlanId() throws Exception {
            var otherPlan = Generators.letterStrings(4, 10).next().toLowerCase();
            try (var runtime = MockRuntime.start(STATE)) {
                var response = get(runtime, "/api/v1/plans/" + otherPlan + "/intent");
                assertEquals(200, response.status(), response.bodyText());
                assertEquals(otherPlan, PlanIntentResource.fromJson(response.bodyText()).planId());
            }
        }

        @Test
        @DisplayName("serves the light lane's record, which carries no non-goal")
        void servesLightLaneRecord() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var response = get(runtime, "/api/v1/plans/relay-auth-v2/intent");
                assertEquals(200, response.status(), response.bodyText());

                var intent = PlanIntentResource.fromJson(response.bodyText());
                assertEquals("relay-auth-v2", intent.planId());
                assertTrue(intent.nonGoals().isEmpty());
                assertEquals(1, intent.criteria().size());
            }
        }

        @Test
        @DisplayName("serves a builder check that never ran, and an absent record as 404")
        void servesNotRunAndAbsentRecords() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var notRun = PlanIntentResource.fromJson(
                        get(runtime, "/api/v1/plans/relay-metrics/intent").bodyText());
                assertNotNull(notRun.builderCheck());
                assertEquals(BuilderCheckResource.Resolution.NOT_RUN, notRun.builderCheck().resolution());
                assertEquals("The builder check task was lost before it could start.",
                        notRun.builderCheck().reason());

                var absent = get(runtime, "/api/v1/plans/profile-loader/intent");
                assertEquals(404, absent.status(), absent.bodyText());
                var body = JsonTree.asObject(JsonTree.parse(absent.bodyText()));
                assertNotNull(body);
                assertEquals("intent_not_found", JsonTree.string(body, "error"));
            }
        }

        @Test
        @DisplayName("a path without an id is answered mock_no_route")
        void pathWithoutId() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                assertEquals(404, get(runtime, "/api/v1/plans/intent").status());
                assertEquals(404, get(runtime, "/api/v1/plans/outline").status());
                assertEquals(404, get(runtime, "/api/v1/epics/intent").status());
            }
        }
    }

    @Nested
    @DisplayName("The plan's outline record")
    class Outline {

        @Test
        @DisplayName("serves the deliverables, affected files, dependencies, and missing key link")
        void servesOutlineRecord() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var response = get(runtime, "/api/v1/plans/fix-relay/outline");
                assertEquals(200, response.status(), response.bodyText());

                var outline = OutlineResource.fromJson(response.bodyText());
                assertEquals("fix-relay", outline.planId());
                assertEquals(2, outline.revision());
                assertEquals(3, outline.deliverables().size());
                assertEquals(1, outline.satisfying("AC-001").size());

                var second = outline.deliverable(2);
                assertNotNull(second);
                assertEquals(1, second.dependsOn().size());
                assertEquals(DeliverableRecord.FileIntent.WRITE_NEW,
                        second.affectedFiles().getFirst().intent());
                assertNull(outline.deliverable(3).verification());
            }
        }

        @Test
        @DisplayName("both scenarios serve the outline without added_dependencies and decode cleanly")
        void outlineFixturesHaveNoAddedDependencies() throws Exception {
            for (var scenario : List.of(StandardScenarios.RUNNING_WORK, StandardScenarios.FULLY_ONBOARDED)) {
                try (var runtime = MockRuntime.start(scenario)) {
                    var response = get(runtime, "/api/v1/plans/fix-relay/outline");
                    assertEquals(200, response.status(), scenario + ": " + response.bodyText());
                    var raw = JsonTree.asObject(JsonTree.parse(response.bodyText()));
                    assertNotNull(raw);
                    assertFalse(raw.containsKey("added_dependencies"),
                            scenario + " outline must carry no added_dependencies");
                    assertNotNull(OutlineResource.fromJson(response.bodyText()));
                }
            }
        }
    }

    @Nested
    @DisplayName("The epic's intent")
    class EpicIntent {

        @Test
        @DisplayName("serves the done-when checks with their evidence and each plan's criterion")
        void servesEpicIntent() throws Exception {
            try (var runtime = MockRuntime.start(STATE)) {
                var response = get(runtime, "/api/v1/epics/relay-hardening/intent");
                assertEquals(200, response.status(), response.bodyText());

                var intent = EpicIntentResource.fromJson(response.bodyText());
                assertEquals("relay-hardening", intent.epicId());
                assertEquals(4, intent.doneWhen().size());
                assertEquals(3, intent.decidedCount());
                assertEquals(1, intent.pendingChecks().size());
                assertFalse(intent.allMet());
                assertEquals(2, intent.nonGoals().size());
                assertEquals(2, intent.notYetSpecified().size());
                assertEquals(2, intent.plans().size());

                var met = intent.doneWhen().getFirst();
                assertEquals(DoneWhenCheck.Verdict.MET, met.verdict());
                assertTrue(met.met());
                assertFalse(met.evidence().isEmpty());
                assertEquals(DoneWhenCheck.Verdict.NOT_MET, intent.doneWhen().get(2).verdict());

                var plan = intent.plan("fix-relay");
                assertNotNull(plan);
                assertEquals(2, plan.doneWhen().size());
                assertNull(intent.plan(Generators.letterStrings(4, 10).next().toLowerCase()));
            }
        }
    }

    @Test
    @DisplayName("every intent fixture is the contract's shape before it is served")
    void fixturesAreContractShaped() {
        var scenario = ScenarioLoader.load(StandardScenarios.RUNNING_WORK);
        var planIntent = scenario.route("GET", "/api/v1/plans/fix-relay/intent");
        var outline = scenario.route("GET", "/api/v1/plans/fix-relay/outline");
        var epicIntent = scenario.route("GET", "/api/v1/epics/relay-hardening/intent");

        assertAll(
                () -> assertNotNull(planIntent),
                () -> assertNotNull(outline),
                () -> assertNotNull(epicIntent),
                () -> assertNotNull(PlanIntentResource.fromMap(
                        JsonTree.asObject(planIntent.representation()))),
                () -> assertNotNull(OutlineResource.fromMap(
                        JsonTree.asObject(outline.representation()))),
                () -> assertNotNull(EpicIntentResource.fromMap(
                        JsonTree.asObject(epicIntent.representation()))));
    }

    @Test
    @DisplayName("every state of the consolidated scenario decodes as an operator state")
    void everyStateDecodes() throws Exception {
        var scenario = ScenarioLoader.load(StandardScenarios.RUNNING_WORK);
        assertEquals(48, scenario.states().size());
        for (var entry : scenario.states().entrySet()) {
            var representation = JsonTree.asObject(entry.getValue().representation());
            assertNotNull(representation, entry.getKey());
            assertEquals(entry.getKey(),
                    JsonTree.string(JsonTree.object(representation, "state"), "state_id"), entry.getKey());
            assertNotNull(OperatorStateResource.fromMap(representation),
                    entry.getKey());
        }
        assertTrue(scenario.states().keySet().containsAll(List.of(
                "overview.running", "overview.empty", "overview.setup-only", "overview.plan-ending",
                "process.running", "process.loopback", "process.nested-3-deep", "process.pruned-lane",
                "process.new-version", "process.failed-tool", "process.off-track",
                "process.tokens-partial", "process.tokens-none", "process.tokens-not-measured",
                "intent.ready", "decisions.open", "decisions.answered-elsewhere", "decisions.withdrawn",
                "control.ready", "control.pause", "control.holds", "control.overdue", "control.overdue-clears",
                "control.settings", "control.epic",
                "control.decomposition", "control.chat", "control.review", "control.tokens",
                "explorer.long-id", "work.long-list", "work.twenty-running")));
    }

    @Test
    @DisplayName("does not serve the retired metrics/oversize route or resolve intent-oversize")
    void retiredOverSizeIsAbsent() throws Exception {
        for (var scenario : List.of(StandardScenarios.RUNNING_WORK, StandardScenarios.FULLY_ONBOARDED)) {
            try (var runtime = MockRuntime.start(scenario)) {
                var response = get(runtime, "/api/v1/projects/pm-mcp-clients/metrics/oversize");
                assertEquals(404, response.status(), scenario + ": " + response.bodyText());
                var body = JsonTree.asObject(JsonTree.parse(response.bodyText()));
                assertNotNull(body);
                assertEquals("mock_no_route", JsonTree.string(body, "error"));
            }
        }
        var registry = new ScenarioRegistry();
        assertTrue(registry.find("intent-oversize").isEmpty());
        assertNull(registry.legacyAliases().get("intent-oversize"));
    }

    private static HttpResponse get(MockRuntime runtime, String path) throws Exception {
        return new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.get(path).withHeader(AUTH_HEADER, "Bearer " + runtime.token()));
    }
}
