/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.control;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

@DisplayName("ControlRecordsTest")
@EnableGeneratorController
class ControlRecordsTest {

    @Test
    @DisplayName("validates the closed enumerations and their wire parsing")
    void closedEnumerations() {
        assertAll(
                () -> assertEquals(PlanAction.PAUSE, PlanAction.parse("pause")),
                () -> assertEquals(PlanAction.SETTINGS, PlanAction.parse("SETTINGS")),
                () -> assertNull(PlanAction.fromValue("unknown")),
                () -> assertNull(PlanAction.fromValue(null)),
                () -> assertEquals(HoldKind.STALLED, HoldKind.parse("stalled")),
                () -> assertEquals(HoldKind.INTEGRITY_HOLD, HoldKind.parse("integrity_hold")),
                () -> assertEquals(HoldKind.INTEGRITY_HOLD, HoldKind.parse("integrity_pause")),
                () -> assertEquals("integrity_hold", HoldKind.INTEGRITY_HOLD.value()),
                () -> assertNull(HoldKind.fromValue("nope")),
                () -> assertThrows(IllegalArgumentException.class, () -> PlanAction.parse("x")),
                () -> assertThrows(IllegalArgumentException.class, () -> HoldKind.parse("x"))
        );
    }

    @Test
    @DisplayName("reads the hold overdue, the sixth kind beside stalled")
    void overdueIsAHoldKind() {
        var kind = HoldKind.fromValue("overdue");

        assertNotNull(kind, "overdue is a hold kind of the specification");
        assertAll(
                () -> assertEquals("overdue", kind.value()),
                () -> assertEquals(kind, HoldKind.parse("OVERDUE")),
                () -> assertEquals(6, HoldKind.values().length, "stalled, overdue, condition, integrity_hold, "
                        + "held and landing_failed")
        );
    }

    @Test
    @DisplayName("every enumeration value round-trips through its wire value")
    void allEnumerationValues() {
        for (PlanAction action : PlanAction.values()) {
            assertNotNull(action.value());
            assertEquals(action, PlanAction.fromValue(action.value()));
            assertEquals(action, PlanAction.parse(action.value()));
        }
        for (HoldKind kind : HoldKind.values()) {
            assertNotNull(kind.value());
            assertEquals(kind, HoldKind.fromValue(kind.value()));
            assertEquals(kind, HoldKind.parse(kind.value()));
        }
    }

    @Test
    @DisplayName("round-trip serializes ActionAvailability and WorkActions")
    void workActions() throws Exception {
        var reason = Generators.nonBlankStrings().next();
        var availability = new ActionAvailability("pause", false, reason);
        var parsedAvailability = ActionAvailability.fromJson(availability.toJson());
        assertEquals("pause", parsedAvailability.action());
        assertFalse(parsedAvailability.available());
        assertEquals(reason, parsedAvailability.reason());

        var enabled = ActionAvailability.enabled("settings");
        assertTrue(enabled.available());
        assertNull(enabled.reason());

        var subjectId = Generators.nonBlankStrings().next();
        var epicId = Generators.nonBlankStrings().next();
        var actions = new WorkActions(subjectId, "plan", "paused", "task", null, epicId,
                List.of(ActionAvailability.enabled("start"), ActionAvailability.enabled("settings")));
        var parsedActions = WorkActions.fromJson(actions.toJson());
        assertEquals(subjectId, parsedActions.subjectId());
        assertEquals("plan", parsedActions.subjectKind());
        assertEquals("paused", parsedActions.state());
        assertEquals("task", parsedActions.pausingPoint());
        assertEquals(epicId, parsedActions.epicId());
        assertEquals(2, parsedActions.actions().size());
        assertNotNull(parsedActions.action("start"));
        assertNull(parsedActions.action("cancel"));
    }

    @Test
    @DisplayName("round-trip serializes HoldRecord and its resolution request and result")
    void holds() throws Exception {
        var holdId = Generators.nonBlankStrings().next();
        var cause = Generators.nonBlankStrings().next();
        var recordedSize = (long) Generators.integers(0, 1_000_000).next();
        var previousDigest = Generators.nonBlankStrings().next();
        var currentDigest = Generators.nonBlankStrings().next();
        var hold = new HoldRecord(
                holdId, "relay-cursor-order", "plan", "integrity_hold",
                cause, 0, null,
                "references.json", recordedSize, previousDigest, 5034L, currentDigest,
                List.of("retry", "accept", "abort"), null, null, null, null);
        var parsedHold = HoldRecord.fromJson(hold.toJson());
        assertEquals(holdId, parsedHold.holdId());
        assertEquals("integrity_hold", parsedHold.kind());
        assertEquals(recordedSize, parsedHold.recordedSize());
        assertEquals(currentDigest, parsedHold.currentDigest());
        assertTrue(parsedHold.offers("accept"));
        assertFalse(parsedHold.offers("cancel"));

        var requestReason = Generators.nonBlankStrings().next();
        var request = new HoldResolutionRequest("accept", requestReason, Map.of("force", true));
        var parsedRequest = HoldResolutionRequest.fromJson(request.toJson());
        assertEquals("accept", parsedRequest.act());
        assertEquals(requestReason, parsedRequest.reason());
        assertEquals(Boolean.TRUE, parsedRequest.params().get("force"));

        var released = new HoldResolutionResult(holdId, true, null, "relay-cursor-order");
        var parsedReleased = HoldResolutionResult.fromJson(released.toJson());
        assertTrue(parsedReleased.released());
        assertNull(parsedReleased.cause());

        var stillHeldCause = Generators.nonBlankStrings().next();
        var stillHeld = new HoldResolutionResult(holdId, false, stillHeldCause, "fix-relay");
        var parsedStillHeld = HoldResolutionResult.fromJson(stillHeld.toJson());
        assertFalse(parsedStillHeld.released());
        assertEquals(stillHeldCause, parsedStillHeld.cause());
    }

    @Test
    @DisplayName("round-trip serializes plan settings records")
    void planSettings() throws Exception {
        var planId = Generators.nonBlankStrings().next();
        var revision = Generators.integers(0, 100).next();
        var value = new PlanSettingsValue("landing", "landing.pull-request", "project",
                List.of("landing.pull-request", "landing.main", "landing.files"));
        var settingsRecord = new PlanSettingsRecord(planId, revision, List.of(value,
                new PlanSettingsValue("role.implement", "Claude Code \u00b7 sonnet-5.5", "plan", List.of())));
        var parsedRecord = PlanSettingsRecord.fromJson(settingsRecord.toJson());
        assertEquals(planId, parsedRecord.planId());
        assertEquals(revision, parsedRecord.revision());
        assertEquals("project", parsedRecord.value("landing").origin());
        assertEquals(2, parsedRecord.values().size());

        var updateRevision = Generators.integers(0, 100).next();
        var update = new PlanSettingsUpdateRequest("landing", "landing.main", updateRevision);
        var parsedUpdate = PlanSettingsUpdateRequest.fromJson(update.toJson());
        assertEquals("landing", parsedUpdate.aspect());
        assertEquals("landing.main", parsedUpdate.value());
        assertEquals(updateRevision, parsedUpdate.revision());

        var appliedRevision = Generators.integers(0, 100).next();
        var applied = PlanSettingsUpdateResult.applied(appliedRevision);
        var parsedApplied = PlanSettingsUpdateResult.fromJson(applied.toJson());
        assertTrue(parsedApplied.applied());
        assertFalse(parsedApplied.conflict());
        assertEquals(appliedRevision, parsedApplied.revision());

        var conflictRevision = Generators.integers(0, 100).next();
        var conflict = PlanSettingsUpdateResult.conflict(conflictRevision, "landing.main");
        var parsedConflict = PlanSettingsUpdateResult.fromJson(conflict.toJson());
        assertTrue(parsedConflict.conflict());
        assertEquals("landing.main", parsedConflict.currentValue());

        var tooLate = PlanSettingsUpdateResult.tooLate("landing");
        assertEquals("landing", PlanSettingsUpdateResult.fromJson(tooLate.toJson()).restoreState());
    }

    @Test
    @DisplayName("a 409 answer is read as its settings result, or as none when the body is a refusal")
    void settingsAnswerIsReadOrRefused() {
        var conflictRevision = Generators.integers(0, 100).next();
        var conflict = PlanSettingsUpdateResult.conflict(conflictRevision, "landing.main");
        var tooLate = PlanSettingsUpdateResult.tooLate("landing");

        assertAll(
                () -> assertEquals(conflictRevision,
                        Objects.requireNonNull(
                                PlanSettingsUpdateResult.resultOrNull(conflict.toJson()))
                                .revision()),
                () -> assertEquals("landing",
                        Objects.requireNonNull(
                                PlanSettingsUpdateResult.resultOrNull(tooLate.toJson()))
                                .restoreState()),
                // an applied result carries neither a conflict nor a too-late state
                () -> assertNull(PlanSettingsUpdateResult.resultOrNull(
                        PlanSettingsUpdateResult.applied(conflictRevision).toJson())),
                // a coded refusal is no settings result, whatever else the body carries
                () -> assertNull(PlanSettingsUpdateResult.resultOrNull(
                        "{\"error\":\"team_owned\",\"state\":\"ended\"}")),
                // a flat code with a state is still a refusal: it carries no result
                () -> assertNull(PlanSettingsUpdateResult.resultOrNull(
                        "{\"code\":\"team_owned\",\"state\":\"ended\"}")),
                () -> assertNull(PlanSettingsUpdateResult.resultOrNull("{\"values\":[")),
                () -> assertNull(PlanSettingsUpdateResult.resultOrNull("not json")));
    }

    @Test
    @DisplayName("round-trip serializes PlanActionRequest and its factory methods")
    void planActionRequest() throws Exception {
        var pause = PlanActionRequest.pauseAt("phase");
        assertEquals("phase", pause.point());
        assertNull(pause.reason());

        var reason = Generators.nonBlankStrings().next();
        var ending = PlanActionRequest.ending(reason, true);
        var parsedEnding = PlanActionRequest.fromJson(ending.toJson());
        assertEquals(reason, parsedEnding.reason());
        assertEquals(Boolean.TRUE, parsedEnding.closePr());

        var empty = PlanActionRequest.empty();
        assertEquals(0, empty.toMap().size());

        var epicRequest = PlanActionRequest.fromJson("{\"over_scope\":true,\"with_plans\":false,\"custom\":7}");
        assertEquals(Set.of("custom"), epicRequest.extra().keySet(), "over_scope is a member of the act");
        assertEquals(Boolean.TRUE, epicRequest.overScope());
        assertEquals(Boolean.FALSE, epicRequest.withPlans());
        assertEquals(7L, JsonTree.number(epicRequest.extra(), "custom").longValue());
    }

    @Test
    @DisplayName("parses aliased field names and rejects malformed input")
    void aliasesAndErrors() throws Exception {
        var subjectId = Generators.nonBlankStrings().next();
        var actions = WorkActions.fromMap(Map.of(
                "plan_id", subjectId,
                "state", "running",
                "actions", List.of(Map.of("name", "pause", "available", true))));
        assertEquals(subjectId, actions.subjectId());
        assertEquals("pause", actions.actions().getFirst().action());

        var holdId = Generators.nonBlankStrings().next();
        var holdSubjectId = Generators.nonBlankStrings().next();
        var holdCause = Generators.nonBlankStrings().next();
        var hold = HoldRecord.fromMap(Map.of(
                "id", holdId,
                "plan_id", holdSubjectId,
                "kind", "stalled",
                "cause", holdCause,
                "acts", List.of("retry")));
        assertEquals(holdId, hold.holdId());
        assertEquals(holdSubjectId, hold.subjectId());
        assertEquals(List.of("retry"), hold.acts());

        var settingsPlanId = Generators.nonBlankStrings().next();
        var settings = PlanSettingsRecord.fromMap(Map.of(
                "id", settingsPlanId,
                "revision", 2,
                "values", List.of(Map.of("key", "method", "value", "method.test-first", "origin", "machine"))));
        assertEquals(settingsPlanId, settings.planId());
        assertEquals("machine", settings.value("method").origin());

        assertThrows(NullPointerException.class,
                () -> new ActionAvailability(null, true, null));
        assertThrows(NullPointerException.class,
                () -> new HoldRecord(null, "p", "plan", "stalled", "c", 0, null, null, null, null, null, null, null, null,
                        null, null, null));
        assertThrows(NullPointerException.class,
                () -> new PlanSettingsRecord(null, 0, null));
        assertThrows(JsonFormatException.class, () -> WorkActions.fromJson("[]"));
        assertThrows(JsonFormatException.class, () -> HoldRecord.fromJson("[]"));
        assertThrows(JsonFormatException.class, () -> PlanSettingsRecord.fromJson("[]"));
        assertThrows(JsonFormatException.class, () -> PlanSettingsUpdateRequest.fromJson("{}"));
        assertThrows(NullPointerException.class, () -> HoldResolutionResult.fromMap(null));
    }

    @Test
    @DisplayName("an overdue hold survives the round trip with since and with all of what it awaits")
    void holdWithSinceAndAwaited() throws Exception {
        var since = Instant.ofEpochSecond(Generators.integers(1, 1_000_000).next());
        var waitSince = since.minusSeconds(Generators.integers(1, 3_600).next());
        var lastChange = waitSince.plusSeconds(Generators.integers(1, 600).next());
        var expected = Duration.ofSeconds(Generators.integers(1, 3_600).next());
        var waitId = Generators.letterStrings(4, 12).next();
        var hold = new HoldRecord(someHoldId(), somePlanId(), "plan", "overdue", "no_change", 0, null,
                null, null, null, null, null, List.of("observe_now", "cancel_run", "end_plan"), null,
                since, new AwaitedRecord("wait", waitId, waitSince, expected, lastChange), null);

        var parsed = HoldRecord.fromJson(hold.toJson());

        assertEquals(hold, parsed);
        var awaited = Objects.requireNonNull(parsed.awaited());
        assertAll(
                () -> assertEquals(since, parsed.since()),
                () -> assertEquals("wait", awaited.kind()),
                () -> assertEquals(waitId, awaited.id()),
                () -> assertEquals(waitSince, awaited.since()),
                () -> assertEquals(expected, awaited.duration()),
                () -> assertEquals(lastChange, awaited.lastChange()),
                () -> assertEquals(expected.toSeconds(),
                        JsonTree.number(Objects.requireNonNull(JsonTree.object(hold.toMap(), "awaited")),
                                "duration").longValue(), "the duration travels in whole seconds")
        );
    }

    @Test
    @DisplayName("what a hold awaits leaves out the duration and the last change where none is known")
    void awaitedWithoutItsOptionalMembers() throws Exception {
        var waitSince = Instant.ofEpochSecond(Generators.integers(1, 1_000_000).next());
        var jobId = Generators.letterStrings(4, 12).next();
        var hold = new HoldRecord(someHoldId(), somePlanId(), "plan", "overdue", "long_running", 0, null,
                null, null, null, null, null, List.of("observe_now"), null, null,
                new AwaitedRecord("job", jobId, waitSince, null, null), null);

        var written = Objects.requireNonNull(JsonTree.object(hold.toMap(), "awaited"));
        var parsed = HoldRecord.fromJson(hold.toJson());

        assertAll(
                () -> assertEquals(List.of("kind", "id", "since"), List.copyOf(written.keySet())),
                () -> assertFalse(hold.toMap().containsKey("since"), "a hold without since writes none"),
                () -> assertEquals(hold, parsed),
                () -> assertNull(Objects.requireNonNull(parsed.awaited()).duration()),
                () -> assertNull(Objects.requireNonNull(parsed.awaited()).lastChange())
        );
    }

    @Test
    @DisplayName("an epic's hold carries the plan its end_plan ends, and a hold without one writes none")
    void holdNamesThePlanItsEndEnds() throws Exception {
        var plan = somePlanId();
        var epic = "e-" + somePlanId();
        var document = JsonTree.write(Map.of("hold_id", someHoldId(), "subject_id", epic, "subject_kind", "epic",
                "kind", "held", "cause", "plan_held", "attempts", 0, "acts", List.of("retry", "end_plan"),
                "plan_id", plan));
        var without = JsonTree.write(Map.of("hold_id", someHoldId(), "subject_id", epic, "subject_kind", "epic",
                "kind", "held", "cause", "plan_held", "attempts", 0, "acts", List.of("retry")));

        var parsed = HoldRecord.fromJson(document);

        assertAll(
                () -> assertEquals(epic, parsed.subjectId()),
                () -> assertEquals(plan, parsed.toMap().get("plan_id")),
                () -> assertEquals(parsed, HoldRecord.fromJson(parsed.toJson())),
                () -> assertFalse(HoldRecord.fromJson(without).toMap().containsKey("plan_id"))
        );
    }

    @Test
    @DisplayName("an epic's hold without subject_id is the epic's, also where it carries the plan its end ends")
    void epicHoldWithoutSubjectIdIsTheEpics() throws Exception {
        var plan = somePlanId();
        var epic = "e-" + somePlanId();
        var document = JsonTree.write(Map.of("hold_id", someHoldId(), "epic_id", epic, "subject_kind", "epic",
                "kind", "held", "cause", "plan_held", "attempts", 0, "acts", List.of("end_plan"), "plan_id", plan));
        var ofAPlan = JsonTree.write(Map.of("hold_id", someHoldId(), "epic_id", epic, "subject_kind", "plan",
                "kind", "held", "cause", "plan_held", "attempts", 0, "acts", List.of("retry"), "plan_id", plan));

        assertAll(
                () -> assertEquals(epic, HoldRecord.fromJson(document).subjectId()),
                () -> assertEquals(plan, HoldRecord.fromJson(ofAPlan).subjectId())
        );
    }

    @Test
    @DisplayName("a hold written without since and awaited still reads, and writes neither")
    void holdWithoutSinceAndAwaited() throws Exception {
        var cause = Generators.nonBlankStrings().next();
        var document = JsonTree.write(Map.of("hold_id", someHoldId(), "subject_id", somePlanId(), "subject_kind", "plan",
                "kind", "stalled", "cause", cause, "attempts", 1, "acts", List.of("retry", "end_plan")));

        var parsed = HoldRecord.fromJson(document);

        assertAll(
                () -> assertNull(parsed.since()),
                () -> assertNull(parsed.awaited()),
                () -> assertEquals(cause, parsed.cause()),
                () -> assertFalse(parsed.toMap().containsKey("since")),
                () -> assertFalse(parsed.toMap().containsKey("awaited")),
                () -> assertEquals(parsed, HoldRecord.fromJson(parsed.toJson()))
        );
    }

    @ParameterizedTest(name = "without {0}")
    @ValueSource(strings = {"kind", "id", "since"})
    @DisplayName("what a hold awaits is refused without one of its required members")
    void awaitedRefusesAMissingMember(String missing) {
        var members = new HashMap<String, Object>(Map.of("kind", "wait", "id", Generators.letterStrings(4, 12).next(),
                "since", Instant.ofEpochSecond(Generators.integers(1, 1_000_000).next()).toString()));
        members.remove(missing);

        assertThrows(JsonFormatException.class, () -> AwaitedRecord.fromMap(members));
    }

    private static String someHoldId() {
        return "H-" + Generators.integers(1, 9999).next();
    }

    private static String somePlanId() {
        return Generators.letterStrings(4, 12).next();
    }

    @Test
    @DisplayName("what a hold awaits is refused with an instant that does not read, and a hold with such a since")
    void awaitedRefusesWhatItCannotRead() {
        var since = Instant.ofEpochSecond(Generators.integers(1, 1_000_000).next()).toString();
        var id = Generators.letterStrings(4, 12).next();
        assertAll(
                () -> assertThrows(JsonFormatException.class,
                        () -> AwaitedRecord.fromMap(Map.of("kind", "wait", "id", id, "since", "yesterday"))),
                () -> assertThrows(JsonFormatException.class,
                        () -> AwaitedRecord.fromMap(Map.of("kind", "wait", "id", id, "since", since,
                                "last_change", "earlier"))),
                () -> assertThrows(JsonFormatException.class, () -> HoldRecord.fromMap(Map.of(
                        "hold_id", someHoldId(), "since", "not an instant"))),
                () -> assertThrows(NullPointerException.class, () -> AwaitedRecord.fromMap(null))
        );
    }

    @Test
    @DisplayName("uses the recorded instant of a hold's last attempt")
    void holdLastTried() throws Exception {
        var at = Instant.ofEpochMilli(Generators.integers(0, 1_000_000).next());
        var attempts = Generators.integers(1, 10).next();
        var hold = new HoldRecord("H-1", "fix-relay", "plan", "condition", "reads cui-http", attempts, at,
                null, null, null, null, null, List.of("retry", "grant", "end_plan"), null, null, null, null);
        var parsed = HoldRecord.fromJson(hold.toJson());
        assertEquals(at, parsed.lastTriedAt());
        assertEquals(attempts, parsed.attempts());
    }
}
