/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.identity;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.decision.DecisionEnvelope;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.ActiveEpicSummary;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.EndedWorkItem;
import de.planmarshall.api.overview.EndedWorkPage;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.api.process.EpicProcess;
import de.planmarshall.api.process.ProcessEpicRef;
import de.planmarshall.api.process.ProcessProjectRef;
import de.planmarshall.api.project.BeingAddedProject;
import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.report.ReportFrom;
import de.planmarshall.api.system.CleanupProjectItem;

/**
 * Every contract record that names a project or an epic for display carries its identity mark as the
 * runtime sends it, and writes no mark member where the runtime sent none.
 */
@DisplayName("Identity mark on the wire")
@EnableGeneratorController
class IdentityMarkWireTest {

    /** Reads one record from its JSON object and writes it again. */
    @FunctionalInterface
    interface RoundTrip {
        Map<String, Object> apply(Map<String, Object> map) throws IOException;
    }

    static Stream<Arguments> records() {
        return Stream.of(
                record("ProjectSummary", Map.of("project_id", "p"), "mark",
                        map -> ProjectSummary.fromMap(map).toMap()),
                record("ProjectDetailResponse", Map.of("project_id", "p"), "mark",
                        map -> ProjectDetailResponse.fromMap(map).toMap()),
                record("EnrolledProject", Map.of("project_id", "p"), "mark",
                        map -> EnrolledProject.fromMap(map).toMap()),
                record("BeingAddedProject", Map.of("checkout_path", "~/git/p"), "mark",
                        map -> BeingAddedProject.fromMap(map).toMap()),
                record("ActiveEpicSummary", Map.of("epic_id", "e"), "mark",
                        map -> ActiveEpicSummary.fromMap(map).toMap()),
                record("ActivePlanSummary", Map.of("plan_id", "n", "epic_id", "e"), "epic_mark",
                        map -> ActivePlanSummary.fromMap(map).toMap()),
                record("EndedWorkItem", Map.of("id", "e", "kind", "epic", "ended_at", "2026-12-01T00:00:00Z"), "mark",
                        map -> EndedWorkItem.fromMap(map).toMap()),
                record("WorkLocation", Map.of("id", "p"), "mark",
                        map -> WorkLocation.fromJson(JsonTree.write(map)).toMap()),
                record("EpicResource epic", Map.of("epic_id", "e", "project_id", "p"), "mark",
                        map -> EpicResource.fromMap(map).toMap()),
                record("EpicResource project", Map.of("epic_id", "e", "project_id", "p"), "project_mark",
                        map -> EpicResource.fromMap(map).toMap()),
                record("EpicProcess epic", Map.of("epic_id", "e"), "mark",
                        map -> EpicProcess.fromMap(map).toMap()),
                record("EpicProcess project", Map.of("epic_id", "e"), "project_mark",
                        map -> EpicProcess.fromMap(map).toMap()),
                record("ProcessProjectRef", Map.of("project_id", "p"), "mark",
                        map -> ProcessProjectRef.fromMap(map).toMap()),
                record("ProcessEpicRef", Map.of("epic_id", "e"), "mark",
                        map -> ProcessEpicRef.fromMap(map).toMap()),
                record("ReportFrom project", Map.of("project_id", "p"), "project_mark",
                        map -> ReportFrom.fromMap(map).toMap()),
                record("ReportFrom epic", Map.of("project_id", "p", "epic_id", "e"), "epic_mark",
                        map -> ReportFrom.fromMap(map).toMap()),
                record("DecisionEnvelope", Map.of("id", "Q-007", "project", "p"), "project_mark",
                        map -> DecisionEnvelope.fromMap(map).toMap()),
                record("CleanupProjectItem", Map.of("project_id", "p"), "mark",
                        map -> CleanupProjectItem.fromMap(map).toMap()),
                record("EndedWorkPage", Map.of("project_id", "p"), "mark",
                        map -> EndedWorkPage.fromMap(map).toMap()));
    }

    private static Arguments record(String name, Map<String, Object> base, String member, RoundTrip roundTrip) {
        return Arguments.of(name, base, member, roundTrip);
    }

    private static String letters() {
        return Generators.fixedValues("A", "C", "P", "X").next() + Generators.fixedValues("B", "R", "2", "9").next();
    }

    private static Map<String, Object> mark(String letters) {
        var mark = new LinkedHashMap<String, Object>();
        mark.put("letters", letters);
        mark.put("colour", Generators.fixedValues("indigo", "slate", "tone:1", "tone:6").next());
        return mark;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("records")
    @DisplayName("a mark the runtime sends is read and written again")
    void markIsCarried(String name, Map<String, Object> base, String member, RoundTrip roundTrip)
            throws IOException {
        var sent = mark(letters());
        sent.put("glyph", Generators.fixedValues("feather", "anchor", "kite").next());
        var wire = new LinkedHashMap<String, Object>(base);
        wire.put(member, sent);

        var written = roundTrip.apply(wire);

        assertEquals(sent, written.get(member), name);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("records")
    @DisplayName("a record without a mark writes no mark member")
    void noMarkStaysAbsent(String name, Map<String, Object> base, String member, RoundTrip roundTrip)
            throws IOException {
        var written = roundTrip.apply(new LinkedHashMap<>(base));

        assertFalse(written.containsKey(member), name);
    }

    @ParameterizedTest(name = "letters {0}")
    @ValueSource(strings = {"cl", "C", "CLX", "1C", ""})
    @DisplayName("letters outside the grammar read as no mark, so no client prints them")
    void malformedLettersReadAsNoMark(String letters) throws IOException {
        var wire = new LinkedHashMap<String, Object>();
        wire.put("project_id", "p");
        wire.put("mark", mark(letters));
        var wellFormed = new LinkedHashMap<String, Object>(wire);
        var good = mark(letters());
        wellFormed.put("mark", good);

        var refused = ProjectSummary.fromMap(wire).toMap();
        var accepted = ProjectSummary.fromMap(wellFormed).toMap();

        assertAll(
                () -> assertFalse(refused.containsKey("mark")),
                () -> assertEquals(good, accepted.get("mark")),
                () -> assertEquals(List.of("letters", "colour"),
                        List.copyOf(JsonTree.asObject(accepted.get("mark")).keySet())));
    }
}
