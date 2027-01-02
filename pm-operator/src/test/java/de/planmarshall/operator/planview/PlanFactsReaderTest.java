/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.planview;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.api.process.ProcessTree;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("PlanFactsReader")
@EnableGeneratorController
class PlanFactsReaderTest {

    private static final Instant NOW = Instant.parse("2026-10-20T12:00:00Z");

    private final String planId = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
    private final Map<String, String> answers = new HashMap<>();

    private static ProcessTree tree(String plan, String state) throws IOException {
        return ProcessTree.fromJson("{\"plan_id\":\"" + plan + "\",\"current_phase\":\"execute\",\"phase_state\":\"" + state
                            + "\",\"nodes\":[]}");
    }

    private void servePlan(String fields) {
        answers.put("/api/v1/plans/" + planId, "{\"plan_id\":\"" + planId + "\"" + fields + "}");
    }

    private void serveActions(String state, String point) {
        answers.put("/api/v1/plans/" + planId + "/actions", "{\"subject_kind\":\"plan\",\"subject_id\":\"" + planId + "\",\"state\":\"" + state
                            + "\",\"actions\":[]" + (point.isEmpty() ? "" : ",\"pausing_point\":\"" + point + "\"") + "}");
    }

    private PlanFacts read(String state, @Nullable HoldRecord hold, NeedsOperatorItem... needs) throws IOException {
        return readPlan(planId, state, hold, needs);
    }

    private PlanFacts readPlan(String plan, String state, @Nullable HoldRecord hold, NeedsOperatorItem... needs) throws IOException {
        return PlanFactsReader.read(request -> {
            var body = answers.get(request.target());
            return new HttpResponse(body == null ? 404 : 200, "application/json",
                                (body == null ? "{}" : body).getBytes(StandardCharsets.UTF_8));
        }, _ -> {
            if (hold == null) {
                throw new IOException("the hold could not be read");
            }
            return hold;
        }, tree(plan, state), new NeedsOperatorPage(1, 1, false, false, needs.length, List.of(needs)), "en", NOW);
    }

    private static String waiting(String reason, String subject) {
        return waiting(reason, subject, "");
    }

    private static String waiting(String reason, String subject, String further) {
        return ",\"time\":{\"started_at\":\"2026-10-20T08:00:00Z\",\"as_of\":\"2026-10-20T12:00:00Z\",\"total_seconds\":14400,"
                            + "\"now\":{\"node_id\":\"execute\",\"entered_at\":\"2026-10-20T11:00:00Z\",\"waits\":[{\"group\":\"operator\","
                            + "\"reason\":\"" + reason + "\",\"since\":\"2026-10-20T11:30:00Z\"" + subject + "}" + further + "]},"
                            + "\"split\":[],\"reasons\":[],\"phases\":[]}";
    }

    @ParameterizedTest(name = "process {0}, plan {1}, acts {2}: {4}")
    @CsvSource({"pausing, running, running, '', ''", "running, pausing, running, phase, phase",
                        "running, running, pausing, task, task", "running, running, running, task, "})
    @DisplayName("a plan is pausing as soon as one of the answers says so (CR2-108)")
    void pausing(String process, String plan, String acts, String point, @Nullable String expected) throws Exception {
        servePlan(",\"phase_state\":\"" + plan + "\"");
        serveActions(acts, point);

        assertEquals(expected, read(process, null).pausingPoint());
    }

    @Test
    @DisplayName("without the acts the plan's own answer still says that it is pausing")
    void pausingWithoutTheActs() {
        assertAll(
                            () -> assertEquals("", read("pausing", null).pausingPoint()),
                            () -> assertNull(read("running", null).pausingPoint()),
                            () -> assertNull(read("running", null).resource()));
    }

    @Test
    @DisplayName("a held plan names the file that changed, and the command with the acts of the hold")
    void held() throws Exception {
        var file = Generators.letterStrings(4, 9).next() + ".json";
        var hold = HoldRecord.fromMap(Map.of("hold_id", "H-0007", "subject_id", planId, "subject_kind", "plan",
                            "kind", "integrity_hold", "cause", "changed", "file_path", file, "acts", List.of("retry", "abort"),
                            "since", "2026-10-20T11:27:00Z"));
        servePlan(waiting("integrity_hold", ""));

        assertEquals(new PlanFacts.Asked(PlanFacts.Asked.What.HOLD, file + " changed outside plan-marshall",
                                                "plan resolve " + planId + " H-0007 --act retry | abort", Instant.parse("2026-10-20T11:27:00Z")),
                            read("running", hold).asked());
    }

    @Test
    @DisplayName("a plan that waits for a decision names it from the list of needs, and only its own")
    void decisionOfTheNeeds() {
        var question = Generators.letterStrings(8, 16).next();
        var other = need(planId + "-2", "Q-1", question);

        assertAll(
                            () -> assertEquals(new PlanFacts.Asked(PlanFacts.Asked.What.DECISION, "Q-014 " + question, "answer Q-014",
                                                NOW), read("waiting_for_you", null, other, need(planId, "Q-014", question)).asked()),
                            () -> assertNull(read("waiting_for_you", null, other).asked()));
    }

    @Test
    @DisplayName("a question whose id another plan's has too is answered by its address, and keeps the short id in its text")
    void decisionOfASharedId() throws Exception {
        var question = Generators.letterStrings(8, 16).next();

        var asked = read("waiting_for_you", null, need(planId + "-2", "Q-014", question), need(planId, "Q-014", question)).asked();

        assertAll(
                            () -> assertEquals("Q-014 " + question, asked.text()),
                            () -> assertEquals("answer " + planId + "/Q-014", asked.command()));
    }

    @ParameterizedTest
    @CsvSource({"INTEGRITY_HOLD, integrity hold", "CONDITION, needs a fix", "STALLED, stalled", "HELD, held",
                        "LANDING_FAILED, landing failed"})
    @DisplayName("a held plan whose hold cannot be read names its item of the needs list, also behind a decision")
    void heldByAnItemOfTheNeeds(NeedsOperatorKind kind, String text) throws Exception {
        var question = Generators.letterStrings(8, 16).next();
        var since = NOW.minusSeconds(Generators.integers(60, 600).next());
        var item = new NeedsOperatorItem(kind, "/api/v1/plans/" + planId, null, null, new WorkLocation(planId, planId, null), since,
                            "plan", null, null);

        var asked = read("held", null, need(planId, "Q-014", question), item).asked();

        assertEquals(new PlanFacts.Asked(PlanFacts.Asked.What.HOLD, text, "plan resolve " + planId, since), asked);
    }

    @Test
    @DisplayName("the age of a decision is never the time of a hold")
    void decisionBesideAnUnreadHold() throws Exception {
        var question = Generators.letterStrings(8, 16).next();

        var asked = read("held", null, need(planId, "Q-014", question)).asked();

        assertEquals(new PlanFacts.Asked(PlanFacts.Asked.What.DECISION, "Q-014 " + question, "answer Q-014", null), asked);
    }

    @ParameterizedTest(name = "plan {0}, hold {1}: {2}")
    @CsvSource(delimiter = ';', value = {"-x; H-7; plan resolve --act retry | abort -- -x H-7",
                        "x; -7; plan resolve --act retry | abort -- x -7", "x; H-7; plan resolve x H-7 --act retry | abort"})
    @DisplayName("an id that begins with a dash stands behind the options of plan resolve")
    void resolvingAnIdLikeAnOption(String plan, String holdId, String command) throws Exception {
        var hold = HoldRecord.fromMap(Map.of("hold_id", holdId, "subject_id", plan, "subject_kind", "plan", "kind", "held",
                            "acts", List.of("retry", "abort"), "since", "2026-10-20T11:27:00Z"));

        assertEquals(command, readPlan(plan, "held", hold).asked().command());
    }

    @Test
    @DisplayName("a hold that only the needs list names is resolved the same way for a plan that begins with a dash")
    void resolvingWithoutTheHold() throws Exception {
        var item = new NeedsOperatorItem(NeedsOperatorKind.HELD, "/api/v1/plans/-x", null, null, new WorkLocation("-x", "-x", null), NOW,
                            "plan", null, null);

        assertEquals("plan resolve -- -x", readPlan("-x", "held", null, item).asked().command());
    }

    @Test
    @DisplayName("an address that begins with a dash stands behind the end of the options")
    void addressLikeAnOption() throws Exception {
        var question = Generators.letterStrings(8, 16).next();

        var asked = read("waiting_for_you", null, need(planId + "-2", "Q-014", question), need(planId, "-" + planId, "Q-014", question))
                            .asked();

        assertEquals("answer -- -" + planId + "/Q-014", asked.command());
    }

    private static NeedsOperatorItem need(String plan, String id, String title) {
        return need(plan, plan, id, title);
    }

    private static NeedsOperatorItem need(String plan, String scope, String id, String title) {
        return new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/" + scope + "/decisions/" + id, null, null,
                            new WorkLocation(plan, plan, null), NOW, "plan", title, null);
    }

    @Test
    @DisplayName("the question the plan's own wait names stands where the list of needs does not have it")
    void decisionOfTheWait() throws Exception {
        var question = Generators.letterStrings(8, 16).next();
        servePlan(waiting("decision", ",\"subject\":{\"kind\":\"decision\",\"address\":\"/api/v1/plans/" + planId
                            + "/decisions/Q-014\",\"label\":\"" + question + "\"}"));

        assertEquals(new PlanFacts.Asked(PlanFacts.Asked.What.DECISION, "Q-014 " + question, "answer " + planId + "/Q-014",
                            Instant.parse("2026-10-20T11:30:00Z")), read("waiting_for_you", null).asked());
    }

    private String question(String id) {
        return ",\"subject\":{\"kind\":\"decision\",\"address\":\"/api/v1/plans/" + planId + "/decisions/" + id + "\"}";
    }

    private HoldRecord hold(String kind) throws IOException {
        return HoldRecord.fromMap(Map.of("hold_id", "H-0007", "subject_id", planId, "subject_kind", "plan", "kind", kind,
                            "acts", List.of("retry"), "since", "2026-10-20T11:27:00Z"));
    }

    @Test
    @DisplayName("a question that waits before a hold is what the plan asks")
    void questionBeforeAHold() throws Exception {
        servePlan(waiting("decision", question("Q-014"),
                            ",{\"group\":\"operator\",\"reason\":\"integrity_hold\",\"since\":\"2026-10-20T11:40:00Z\"}"));

        assertEquals(new PlanFacts.Asked(PlanFacts.Asked.What.DECISION, "Q-014", "answer " + planId + "/Q-014",
                            Instant.parse("2026-10-20T11:30:00Z")), read("paused", hold("integrity_hold")).asked());
    }

    @Test
    @DisplayName("the question the plan waits with speaks before an older one that still stands in the needs list")
    void presentQuestionBeforeAnAnsweredOne() throws Exception {
        servePlan(waiting("decision", question("Q-2")));
        var old = need(planId, "Q-1", Generators.letterStrings(8, 16).next());

        assertAll(
                            () -> assertEquals("answer " + planId + "/Q-2", read("waiting_for_you", null, old).asked().command()),
                            () -> assertEquals("answer Q-2", read("waiting_for_you", null, old, need(planId, "Q-2", "x")).asked().command()));
    }

    @Test
    @DisplayName("a wait that takes too long is never the hold of a plan, and is told for itself")
    void overdueHoldsNothing() throws Exception {
        var place = new WorkLocation(planId, planId, null);
        var overdue = new NeedsOperatorItem(NeedsOperatorKind.OVERDUE, "/api/v1/plans/" + planId, null, null, place, NOW, "plan", null, null);
        var held = new NeedsOperatorItem(NeedsOperatorKind.HELD, "/api/v1/plans/" + planId, null, null, place, NOW, "plan", null, null);

        var atWork = read("running", null, overdue);
        var stopped = read("held", hold("overdue"), overdue, held);

        assertAll(
                            () -> assertNull(atWork.asked()),
                            () -> assertTrue(atWork.overdue()),
                            () -> assertEquals("plan resolve " + planId, stopped.asked().command()),
                            () -> assertFalse(read("held", hold("held"), held).overdue()));
    }

    @Test
    @DisplayName("an id with a control sequence reaches neither the line nor the command")
    void idWithAControlSequence() throws Exception {
        var question = Generators.letterStrings(8, 16).next();

        var asked = read("waiting_for_you", null, need(planId, "%1B%5B31mQ-014", question)).asked();

        assertAll(
                            () -> assertEquals("Q-014 " + question, asked.text()),
                            () -> assertFalse(asked.command().contains("\u001b"), asked.command()));
    }

    @Test
    @DisplayName("a decision without a label is named by its id")
    void decisionWithoutALabel() throws Exception {
        servePlan(waiting("decision", ",\"subject\":{\"kind\":\"decision\",\"address\":\"/api/v1/plans/" + planId
                            + "/decisions/Q-014\"}"));

        assertEquals("Q-014", read("waiting_for_you", null).asked().text());
    }
}
