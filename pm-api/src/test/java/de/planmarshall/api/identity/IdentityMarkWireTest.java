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
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.decision.DecisionEnvelope;
import de.planmarshall.api.json.JsonFormatException;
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
import de.planmarshall.api.start.StartEpicRequest;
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
                recordCase("ProjectSummary", Map.of("project_id", "p"), "mark",
                        map -> ProjectSummary.fromMap(map).toMap()),
                recordCase("ProjectDetailResponse", Map.of("project_id", "p"), "mark",
                        map -> ProjectDetailResponse.fromMap(map).toMap()),
                recordCase("EnrolledProject", Map.of("project_id", "p"), "mark",
                        map -> EnrolledProject.fromMap(map).toMap()),
                recordCase("BeingAddedProject", Map.of("checkout_path", "~/git/p"), "mark",
                        map -> BeingAddedProject.fromMap(map).toMap()),
                recordCase("ActiveEpicSummary", Map.of("epic_id", "e"), "mark",
                        map -> ActiveEpicSummary.fromMap(map).toMap()),
                recordCase("ActivePlanSummary", Map.of("plan_id", "n", "epic_id", "e"), "epic_mark",
                        map -> ActivePlanSummary.fromMap(map).toMap()),
                recordCase("EndedWorkItem", Map.of("id", "e", "kind", "epic", "ended_at", "2026-12-01T00:00:00Z"), "mark",
                        map -> EndedWorkItem.fromMap(map).toMap()),
                recordCase("WorkLocation", Map.of("id", "p"), "mark",
                        map -> WorkLocation.fromJson(JsonTree.write(map)).toMap()),
                recordCase("EpicResource epic", Map.of("epic_id", "e", "project_id", "p"), "mark",
                        map -> EpicResource.fromMap(map).toMap()),
                recordCase("EpicResource project", Map.of("epic_id", "e", "project_id", "p"), "project_mark",
                        map -> EpicResource.fromMap(map).toMap()),
                recordCase("EpicProcess epic", Map.of("epic_id", "e"), "mark",
                        map -> EpicProcess.fromMap(map).toMap()),
                recordCase("EpicProcess project", Map.of("epic_id", "e"), "project_mark",
                        map -> EpicProcess.fromMap(map).toMap()),
                recordCase("ProcessProjectRef", Map.of("project_id", "p"), "mark",
                        map -> ProcessProjectRef.fromMap(map).toMap()),
                recordCase("ProcessEpicRef", Map.of("epic_id", "e"), "mark",
                        map -> ProcessEpicRef.fromMap(map).toMap()),
                recordCase("ReportFrom project", Map.of("project_id", "p"), "project_mark",
                        map -> ReportFrom.fromMap(map).toMap()),
                recordCase("ReportFrom epic", Map.of("project_id", "p", "epic_id", "e"), "epic_mark",
                        map -> ReportFrom.fromMap(map).toMap()),
                recordCase("DecisionEnvelope", Map.of("id", "Q-007", "scope", "plan", "project", "p"), "project_mark",
                        map -> DecisionEnvelope.fromMap(map).toMap()),
                recordCase("CleanupProjectItem", Map.of("project_id", "p"), "mark",
                        map -> CleanupProjectItem.fromMap(map).toMap()),
                recordCase("EndedWorkPage", Map.of("project_id", "p"), "mark",
                        map -> EndedWorkPage.fromMap(map).toMap()));
    }

    private static Arguments recordCase(String name, Map<String, Object> base, String member, RoundTrip roundTrip) {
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
            throws Exception {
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
            throws Exception {
        var written = roundTrip.apply(new LinkedHashMap<>(base));

        assertFalse(written.containsKey(member), name);
    }

    @Test
    @DisplayName("a start request with a glyph that is no text is refused, not read without its glyph")
    void startRequestRefusesAGlyphThatIsNoText() {
        var named = mark(letters());
        named.put("glyph", Generators.fixedValues("feather", "anchor", "kite").next());
        var numbered = mark(letters());
        numbered.put("glyph", Generators.integers(1, 99).next());
        var title = Generators.letterStrings(4, 12).next();
        var accepted = Map.<String, Object>of("project_id", "p", "title", title, "objective", title, "mark", named);
        var refused = Map.<String, Object>of("project_id", "p", "title", title, "objective", title, "mark", numbered);

        assertAll(
                () -> assertDoesNotThrow(() -> StartEpicRequest.fromMap(accepted)),
                () -> assertThrows(JsonFormatException.class, () -> StartEpicRequest.fromMap(refused)));
    }

    @ParameterizedTest(name = "letters {0}")
    @ValueSource(strings = {"cl", "C", "CLX", "1C", ""})
    @DisplayName("letters outside the grammar read as no mark, so no client prints them")
    void malformedLettersReadAsNoMark(String letters) throws Exception {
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
