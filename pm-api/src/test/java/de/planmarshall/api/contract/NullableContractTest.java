/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.contract;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.control.ReviewDisposition;
import de.planmarshall.api.control.ReviewItemResource;
import de.planmarshall.api.designer.UnitPlacingResult;
import de.planmarshall.api.designer.WorkflowFinding;
import de.planmarshall.api.interaction.OperatorLink;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.process.ProcessProjectRef;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.resource.RoleSummaryResource;
import de.planmarshall.api.source.lesson.PremiseEvidenceKind;
import de.planmarshall.api.start.RecipePlanId;
import de.planmarshall.api.system.CleanupJobState;
import de.planmarshall.api.system.PostStopAction;
import de.planmarshall.api.system.RuntimeLifecycleState;
import de.planmarshall.api.system.StopAction;

/**
 * The null contract of the members PLAN-247 re-typed: every parameter or component this class
 * covers that now declares {@code @Nullable} accepts an absent value and answers the documented
 * result, and every lookup that refuses absence keeps its exception type. A change that handles the
 * null case the other way (a defaulted component, a silent lookup) fails one of these assertions.
 * {@code Display.word} is covered by {@code DisplayTest}; {@code Scenario.description} by
 * {@code ScenarioNullContractTest} in {@code pm-mock-runtime}.
 */
@DisplayName("NullableContractTest")
@EnableGeneratorController
class NullableContractTest {

    @Nested
    @DisplayName("lookups that declare their parameter nullable")
    class NullableLookups {

        @Test
        @DisplayName("should refuse a null link id without raising")
        void shouldRefuseNullLinkId() {
            assertFalse(OperatorLink.matchesIdGrammar(null));
        }

        @Test
        @DisplayName("should answer false for a null recipe plan id and a null key")
        void shouldAnswerFalseForNullIds() {
            var derived = RecipePlanId.derive("lesson-cleanup", LocalDateTime.of(2026, 12, 8, 10, 0, 0));
            assertAll(
                    () -> assertTrue(RecipePlanId.isRecipePlanId(derived), "a derived id is one"),
                    () -> assertFalse(RecipePlanId.isRecipePlanId(null), "absence is no recipe plan id"),
                    () -> assertFalse(RecipePlanId.matchesKey(null), "absence is no recipe key"));
        }

        @Test
        @DisplayName("should refuse a null premise evidence kind")
        void shouldRefuseNullPremiseEvidenceKind() {
            assertThrows(IllegalArgumentException.class, () -> PremiseEvidenceKind.fromWire(null));
        }

        @Test
        @DisplayName("should answer the documented state for an absent value")
        void shouldAnswerDocumentedState() {
            assertAll(
                    () -> assertSame(RuntimeLifecycleState.RUNNING, RuntimeLifecycleState.fromValue(null)),
                    () -> assertSame(RuntimeLifecycleState.RUNNING, RuntimeLifecycleState.fromValue("")),
                    () -> assertSame(CleanupJobState.OPEN, CleanupJobState.fromValue(null)),
                    () -> assertSame(PostStopAction.EXIT, PostStopAction.fromValue(null)),
                    () -> assertSame(StopAction.DRAIN, StopAction.fromValue(null)));
        }

        @Test
        @DisplayName("should refuse a null role list tree")
        void shouldRefuseNullRoleList() {
            assertThrows(JsonFormatException.class, () -> RoleSummaryResource.listFromTree(null));
        }

        @Test
        @DisplayName("should refuse a generated non-list role tree")
        void shouldRefuseNonListRoleTree() {
            var tree = Generators.nonEmptyStrings().next();
            assertThrows(JsonFormatException.class, () -> RoleSummaryResource.listFromTree(tree));
        }
    }

    @Nested
    @DisplayName("records that declare an optional component nullable")
    class NullableComponents {

        @Test
        @DisplayName("should keep a hold's absent kind null")
        void shouldKeepAbsentHoldKindNull() throws Exception {
            var hold = HoldRecord.fromJson("{\"hold_id\":\"hold-1\"}");
            assertAll(
                    () -> assertNull(hold.kind(), "an absent kind stays absent"),
                    () -> assertEquals("plan", hold.subjectKind(), "the subject kind keeps its default"),
                    () -> assertEquals("", hold.cause(), "the cause keeps its default"));
        }

        @Test
        @DisplayName("should keep an absent review origin null")
        void shouldKeepAbsentReviewOriginNull() throws Exception {
            var item = ReviewItemResource.fromJson("{\"item_id\":\"item-1\"}");
            assertAll(
                    () -> assertNull(item.origin(), "an absent origin stays absent"),
                    () -> assertEquals("findings", item.register(), "the register keeps its default"),
                    () -> assertEquals(ReviewDisposition.OPEN, item.disposition(),
                            "the disposition keeps its default"));
        }

        @Test
        @DisplayName("should keep a unit placement's optional members null")
        void shouldKeepUnitPlacementMembersNull() {
            var result = new UnitPlacingResult("unit", "target", null, List.of(), null, null, null, null, null);
            assertAll(
                    () -> assertEquals(UnitPlacingResult.STATUS_WRITTEN, result.status(), "status defaults"),
                    () -> assertNull(result.catalogueDigest()),
                    () -> assertNull(result.author()),
                    () -> assertNull(result.release()),
                    () -> assertNull(result.digest()),
                    () -> assertNull(result.reason()));
        }

        @Test
        @DisplayName("should keep a workflow finding's absent project null")
        void shouldKeepAbsentFindingProjectNull() {
            var finding = new WorkflowFinding("rules", "naming", 1, 2, "error", "message", null);
            assertNull(finding.project());
        }

        @Test
        @DisplayName("should supply the default tokens for a tree built without them")
        void shouldSupplyDefaultTokens() {
            var tree = new ProcessTree("plan-1", "title", new ProcessProjectRef("project", "project", null, null),
                    null, "execute", "running", null, false, 1, null, List.of(), List.of(), null, null, 0L,
                    null, null);
            assertNotNull(tree.tokensSoFar());
        }
    }
}
