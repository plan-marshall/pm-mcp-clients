/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.decision;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorItem;

@DisplayName("Decision Records and Codecs (UC-PLN-2)")
@EnableGeneratorController
class DecisionRecordsTest {

    @Nested
    @DisplayName("DecisionEnvelope read leniently")
    class EnvelopeReading {

        @Test
        @DisplayName("should keep an unreadable delivery time unknown instead of inventing the moment of reading")
        void shouldKeepUnreadableDeliveryTimeUnknown() throws Exception {
            var id = "Q-" + Generators.integers(1, 999).next();

            var envelope = DecisionEnvelope.fromMap(Map.of("id", id, "scope", "plan", "delivered_at", "yesterday"));

            assertAll(
                    () -> assertNull(envelope.deliveredAt()),
                    () -> assertFalse(envelope.toMap().containsKey("delivered_at")));
        }

        @Test
        @DisplayName("should fill every absent member of an envelope that names only its id and plan")
        void shouldDefaultAbsentMembers() throws Exception {
            var id = "Q-" + Generators.integers(1, 999).next();
            var plan = Generators.nonBlankStrings().next();

            var envelope = DecisionEnvelope.fromMap(Map.of("id", id, "plan", plan));

            assertAll(
                    () -> assertEquals(id, envelope.id()),
                    () -> assertEquals(1, envelope.revision()),
                    () -> assertEquals("", envelope.title()),
                    () -> assertEquals("plan " + plan, envelope.subject()),
                    () -> assertEquals(DecisionScope.PLAN, envelope.scope()),
                    () -> assertEquals("other", envelope.blocks()),
                    () -> assertEquals(Reversibility.REVERSIBLE, envelope.reversibility()),
                    () -> assertNull(envelope.askingPhase()),
                    () -> assertNull(envelope.askingRole()),
                    () -> assertNull(envelope.evidence()),
                    () -> assertTrue(envelope.parts().isEmpty()),
                    () -> assertFalse(envelope.isWaiver()),
                    () -> assertFalse(envelope.toMap().containsKey("asking_phase")),
                    () -> assertFalse(envelope.toMap().containsKey("asking_role")));
        }

        @Test
        @DisplayName("should read a decision without blocks, and one with a blank blocks, as other, never as a plan claim")
        void shouldReadAbsentBlocksAsOther() throws Exception {
            var id = "Q-" + Generators.integers(1, 999).next();
            var blank = " ".repeat(Generators.integers(1, 3).next());

            var absent = DecisionEnvelope.fromMap(Map.of("id", id, "scope", "plan"));
            var blanked = DecisionEnvelope.fromMap(Map.of("id", id, "scope", "plan", "blocks", blank));

            assertAll(
                    () -> assertEquals(NeedsOperatorItem.BLOCKS_OTHER, absent.blocks()),
                    () -> assertEquals(NeedsOperatorItem.BLOCKS_OTHER, blanked.blocks()),
                    () -> assertNotEquals("plan", absent.blocks()));
        }

        @Test
        @DisplayName("should refuse an envelope without an id, or with a blank one, as a malformed message")
        void shouldRefuseAnEnvelopeWithoutId() {
            var plan = Generators.nonBlankStrings().next();
            var blank = " ".repeat(Generators.integers(0, 3).next());

            assertAll(
                    () -> assertThrows(JsonFormatException.class,
                            () -> DecisionEnvelope.fromMap(Map.of("plan", plan))),
                    () -> assertThrows(JsonFormatException.class,
                            () -> DecisionEnvelope.fromMap(Map.of("id", blank, "plan", plan))),
                    () -> assertThrows(JsonFormatException.class,
                            () -> DecisionOpenedEvent.fromJson(JsonTree.write(Map.of("decision",
                                    Map.of("plan", plan))))));
        }

        @Test
        @DisplayName("should take the subject from the id and the asking members from their short names")
        void shouldReadShortMemberNames() throws Exception {
            var id = "Q-" + Generators.integers(1, 999).next();
            var phase = Generators.nonBlankStrings().next();
            var role = Generators.nonBlankStrings().next();
            var gate = Generators.nonBlankStrings().next();
            var result = Generators.nonBlankStrings().next();
            var reason = Generators.nonBlankStrings().next();

            var envelope = DecisionEnvelope.fromMap(Map.of("id", id, "scope", "plan", "phase", phase, "role", role, "kind", "waiver",
                    "gate", gate, "result", result, "reason", reason, "parts", List.of(id)));

            assertAll(
                    () -> assertEquals(id, envelope.subject()),
                    () -> assertEquals(phase, envelope.askingPhase()),
                    () -> assertEquals(role, envelope.askingRole()),
                    () -> assertTrue(envelope.isWaiver()),
                    () -> assertEquals(gate, envelope.waiverGate()),
                    () -> assertEquals(result, envelope.waiverResult()),
                    () -> assertEquals(reason, envelope.waiverReason()),
                    () -> assertTrue(envelope.parts().isEmpty()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"WR-", "Q-"})
        @DisplayName("should take a waiver request from the id prefix WR- alone")
        void shouldTakeWaiverFromIdPrefix(String prefix) throws Exception {
            var id = prefix + Generators.integers(1, 999).next();

            var envelope = DecisionEnvelope.fromMap(Map.of("id", id, "scope", "plan", "parts", "none"));

            assertEquals("WR-".equals(prefix), envelope.isWaiver());
        }

        @Test
        @DisplayName("should refuse JSON that is no object and replace absent parts of a constructed envelope")
        void shouldRefuseNoObjectAndReplaceAbsentParts() {
            var id = Generators.nonBlankStrings().next();
            var json = JsonTree.write(List.of(id));

            var envelope = new DecisionEnvelope(id, 1, id, null, id, DecisionScope.PLAN, null, null, "plan",
                    Reversibility.REVERSIBLE, null, null, null, null, false, null, null, null, null, null, null, null);

            assertAll(
                    () -> assertThrows(JsonFormatException.class, () -> DecisionEnvelope.fromJson(json)),
                    () -> assertTrue(envelope.parts().isEmpty()));
        }
    }

    @Test
    @DisplayName("DecisionScope resolves wire values and handles case-insensitivity")
    void scopeEnum() {
        assertEquals(DecisionScope.PLAN, DecisionScope.fromValue("plan"));
        assertEquals(DecisionScope.EPIC, DecisionScope.fromValue("epic"));
        assertEquals(DecisionScope.ENTRY, DecisionScope.fromValue("entry"));
        assertEquals(DecisionScope.PROJECT_SETUP, DecisionScope.fromValue("setup"));
        assertEquals(DecisionScope.PROJECT_SETUP, DecisionScope.fromValue("project_setup"));
        assertEquals(DecisionScope.MACHINE, DecisionScope.fromValue("machine"));
        assertThrows(IllegalArgumentException.class, () -> DecisionScope.fromValue("unknown"));
    }

    @Test
    @DisplayName("an answer that names no revision is refused: it is not known what it answers")
    void answerWithoutRevisionIsRefused() {
        var answer = JsonTree.write(Map.of("option", Generators.nonBlankStrings().next()));

        assertThrows(JsonFormatException.class, () -> DecisionAnswerRequest.fromJson(answer));
    }

    @Test
    @DisplayName("a decision of a scope this version does not know is refused, never read as a plan's")
    void unknownScopeIsRefused() {
        var decision = JsonTree.write(Map.of("id", "Q-007", "scope", "x-" + Generators.letterStrings(3, 9).next()));

        assertThrows(JsonFormatException.class, () -> DecisionEnvelope.fromJson(decision));
    }

    @Test
    @DisplayName("a decision that names neither a scope nor a plan is refused, never read as a plan's")
    void absentScopeIsRefused() throws IOException {
        var plan = Generators.letterStrings(3, 9).next();

        assertThrows(JsonFormatException.class, () -> DecisionEnvelope.fromJson("{\"id\":\"Q-007\"}"));
        assertEquals(DecisionScope.PLAN,
                DecisionEnvelope.fromJson(JsonTree.write(Map.of("id", "Q-007", "plan", plan))).scope());
    }

    @Test
    @DisplayName("Reversibility resolves wire values")
    void reversibilityEnum() {
        assertEquals(Reversibility.REVERSIBLE, Reversibility.fromValue("reversible"));
        assertEquals(Reversibility.COSTLY, Reversibility.fromValue("costly"));
        assertEquals(Reversibility.IRREVERSIBLE, Reversibility.fromValue("irreversible"));
        assertThrows(IllegalArgumentException.class, () -> Reversibility.fromValue("unknown"));
    }

    @Test
    @DisplayName("AnswerType and InterpretationType resolve wire values")
    void typesEnum() {
        assertEquals(AnswerType.ONE_OPTION, AnswerType.fromValue("one_option"));
        assertEquals(AnswerType.SEVERAL_OPTIONS, AnswerType.fromValue("several_options"));
        assertEquals(AnswerType.VALUE, AnswerType.fromValue("value"));

        assertEquals(InterpretationType.OPTION, InterpretationType.fromValue("option"));
        assertEquals(InterpretationType.OPTION_WITH_CONDITION, InterpretationType.fromValue("option_with_condition"));
        assertEquals(InterpretationType.OWN_OPTION, InterpretationType.fromValue("own_option"));
        assertEquals(InterpretationType.DELEGATION, InterpretationType.fromValue("delegation"));
        assertEquals(InterpretationType.UNCLEAR, InterpretationType.fromValue("unclear"));
    }

    @Test
    @DisplayName("QuorumBand resolves wire values")
    void quorumBandEnum() {
        assertEquals(QuorumBand.UNANIMOUS, QuorumBand.fromValue("unanimous"));
        assertEquals(QuorumBand.CLEAR_MAJORITY, QuorumBand.fromValue("clear_majority"));
        assertEquals(QuorumBand.SPLIT, QuorumBand.fromValue("split"));
        assertEquals(QuorumBand.NO_CONSENSUS, QuorumBand.fromValue("no_consensus"));
    }

    @Test
    @DisplayName("DecisionId parses coordinates and single IDs")
    void decisionIdCoordinates() {
        var id1 = DecisionId.parse("fix-relay/Q-007");
        assertEquals("fix-relay", id1.scopeId());
        assertEquals("Q-007", id1.questionId());
        assertEquals("fix-relay/Q-007", id1.asCoordinate());

        var id2 = DecisionId.parse("WR-2");
        assertEquals("", id2.scopeId());
        assertEquals("WR-2", id2.questionId());
        assertEquals("WR-2", id2.asCoordinate());
    }

    @Test
    @DisplayName("QuorumVote and QuorumSupport serialize and round-trip")
    void quorumSupportRoundTrip() {
        var role = Generators.nonBlankStrings().next();
        var model = Generators.nonBlankStrings().next();
        var confidence = Generators.integers(0, 100).next();
        var reason = Generators.nonBlankStrings().next();
        var dissentSummary = Generators.nonBlankStrings().next();

        var vote1 = new QuorumVote(role, model, confidence, reason);
        var vote2 = new QuorumVote("implement", "claude-3.7-sonnet", 90, null);
        var support = new QuorumSupport(2, 3, 2, QuorumBand.CLEAR_MAJORITY, dissentSummary,
                List.of(vote1, vote2));

        var map = support.toMap();
        var roundTrip = QuorumSupport.fromMap(map);

        assertAll(
                () -> assertEquals(2, roundTrip.votesCount()),
                () -> assertEquals(3, roundTrip.totalVotes()),
                () -> assertEquals(2, roundTrip.modelsCount()),
                () -> assertEquals(QuorumBand.CLEAR_MAJORITY, roundTrip.band()),
                () -> assertEquals(dissentSummary, roundTrip.dissentSummary()),
                () -> assertEquals(2, roundTrip.votes().size()),
                () -> assertEquals(role, roundTrip.votes().get(0).role()),
                () -> assertEquals(confidence, roundTrip.votes().get(0).confidencePercent()),
                () -> assertEquals(reason, roundTrip.votes().get(0).reason())
        );
    }

    @Test
    @DisplayName("DecisionEnvelope round-trips through JSON")
    void decisionEnvelopeJsonRoundTrip() throws Exception {
        var vote1 = new QuorumVote("quorum-a", "model-1", 75, "Standard practice");
        var support = new QuorumSupport(2, 3, 2, QuorumBand.CLEAR_MAJORITY, "Rewrite hazard", List.of(vote1));
        var opt1 = new DecisionOption("1", "Merge main", "Preserves branch history", "Creates merge commit", null, null);
        var opt2 = new DecisionOption("2", "Rebase onto main", "Linear history", "Rewrites commits", "diff --git a/b", support);

        var part1 = new DecisionPart("1", "How to resolve conflict?", AnswerType.ONE_OPTION, List.of(opt1, opt2),
                "2", "Keeps history clean", "implement", null, true, true);

        var revision = Generators.integers(1, 100).next();
        var title = Generators.nonBlankStrings().next();
        var project = Generators.nonBlankStrings().next();
        var plan = Generators.nonBlankStrings().next();
        var subject = "plan " + Generators.nonBlankStrings().next();
        var now = Instant.ofEpochMilli(Generators.integers(0, 1_000_000).next());
        var envelope = new DecisionEnvelope(
                "Q-007", revision, title, "Conflict", subject,
                DecisionScope.PLAN, "execute", "implement", "plan", Reversibility.REVERSIBLE,
                "The change conflicts with main", Map.of("file", "RelayServer.java", "conflict_line", 42),
                List.of(part1), now, false, null, null, null, project, plan, null, plan + "/Q-007"
        );

        var json = envelope.toJson();
        assertNotNull(json);
        assertTrue(json.contains("Q-007"));
        assertTrue(json.contains("Rebase onto main"));

        var parsed = DecisionEnvelope.fromJson(json);
        assertEnvelope(parsed, revision, title, subject, now, project, plan);
        assertPart(parsed.parts().get(0));
    }

    private static void assertEnvelope(DecisionEnvelope parsed, int revision, String title,
                                       String subject, Instant now, String project, String plan) {
        assertAll(
                () -> assertEquals("Q-007", parsed.id()),
                () -> assertEquals(revision, parsed.revision()),
                () -> assertEquals(title, parsed.title()),
                () -> assertEquals(subject, parsed.subject()),
                () -> assertEquals(DecisionScope.PLAN, parsed.scope()),
                () -> assertEquals(project, parsed.project()),
                () -> assertEquals(plan, parsed.plan()),
                () -> assertEquals(plan + "/Q-007", parsed.address()),
                () -> assertEquals("execute", parsed.askingPhase()),
                () -> assertEquals("implement", parsed.askingRole()),
                () -> assertEquals("plan", parsed.blocks()),
                () -> assertEquals(Reversibility.REVERSIBLE, parsed.reversibility()),
                () -> assertEquals(now, parsed.deliveredAt()),
                () -> assertFalse(parsed.isWaiver()),
                () -> assertEquals(1, parsed.parts().size())
        );
    }

    private static void assertPart(DecisionPart parsedPart) {
        assertAll(
                () -> assertEquals("1", parsedPart.partId()),
                () -> assertEquals("2", parsedPart.recommendation()),
                () -> assertEquals("Keeps history clean", parsedPart.recommendationRationale()),
                () -> assertTrue(parsedPart.allowOwnWords()),
                () -> assertTrue(parsedPart.allowNote()),
                () -> assertEquals(2, parsedPart.options().size())
        );
        var parsedOpt2 = parsedPart.options().get(1);
        assertNotNull(parsedOpt2.quorumSupport());
        assertEquals(QuorumBand.CLEAR_MAJORITY, parsedOpt2.quorumSupport().band());
    }

    @Test
    @DisplayName("Waiver request envelope sets isWaiver and parses gate fields")
    void waiverRequestEnvelope() throws Exception {
        var waiverGate = "coverage:" + Generators.nonBlankStrings().next();
        var waiverResult = Generators.nonBlankStrings().next();
        var waiverReason = Generators.nonBlankStrings().next();
        var envelope = new DecisionEnvelope(
                "WR-2", 1, "Waiver for coverage gate", null, "plan fix-relay",
                DecisionScope.PLAN, "execute", "implement", "plan", Reversibility.COSTLY,
                "Coverage below 80%", null, List.of(), Instant.now(),
                true, waiverGate, waiverResult, waiverReason, null, null, null, null
        );

        var json = envelope.toJson();
        var parsed = DecisionEnvelope.fromJson(json);
        assertTrue(parsed.isWaiver());
        assertEquals(waiverGate, parsed.waiverGate());
        assertEquals(waiverResult, parsed.waiverResult());
        assertEquals(waiverReason, parsed.waiverReason());
    }

    @Test
    @DisplayName("DecisionAnswerRequest serializes and parses properly")
    void answerRequestJson() throws Exception {
        var ownWords = Generators.nonBlankStrings().next();
        var note = Generators.nonBlankStrings().next();
        var device = Generators.nonBlankStrings().next();
        var req = new DecisionAnswerRequest(Generators.integers(1, 100).next(), Map.of("1", "2"), "2", ownWords, note, "answer", null, "cli",
                device, null);
        var json = req.toJson();
        var parsed = DecisionAnswerRequest.fromJson(json);

        assertAll(
                () -> assertEquals(req.revision(), parsed.revision()),
                () -> assertEquals("2", parsed.option()),
                () -> assertEquals(ownWords, parsed.ownWords()),
                () -> assertEquals(note, parsed.note()),
                () -> assertEquals("cli", parsed.channel()),
                () -> assertEquals(device, parsed.device())
        );
    }

    @Test
    @DisplayName("DecisionInterpretation serializes and parses properly")
    void interpretationJson() throws Exception {
        var condition = Generators.nonBlankStrings().next();
        var passages = List.of(Generators.nonBlankStrings().next(), Generators.nonBlankStrings().next());
        var interp = new DecisionInterpretation(
                InterpretationType.OPTION_WITH_CONDITION, "2", condition,
                "Rebase onto main, provided release/0.9 stays as it is", null,
                passages
        );

        var json = interp.toJson();
        var parsed = DecisionInterpretation.fromJson(json);

        assertAll(
                () -> assertEquals(InterpretationType.OPTION_WITH_CONDITION, parsed.interpretationType()),
                () -> assertEquals("2", parsed.mappedOptionKey()),
                () -> assertEquals(condition, parsed.condition()),
                () -> assertEquals(passages.size(), parsed.underlyingPassages().size())
        );
    }

    @Test
    @DisplayName("Decision SSE events round trip through JSON")
    void eventRoundTrips() throws Exception {
        var changeSummary = Generators.nonBlankStrings().next();
        var answer = Generators.nonBlankStrings().next();
        var env = new DecisionEnvelope("Q-001", 1, "Title", null, "plan pln-1", DecisionScope.PLAN,
                "refine", "planner", "plan", Reversibility.REVERSIBLE, null, null, List.of(), Instant.now(),
                false, null, null, null, null, null, null, null);

        var opened = new DecisionOpenedEvent(env);
        assertEquals("decision.opened", DecisionOpenedEvent.EVENT_NAME);
        var openedParsed = DecisionOpenedEvent.fromJson(opened.toJson());
        assertEquals("Q-001", openedParsed.decision().id());

        var changed = new DecisionChangedEvent(env, changeSummary);
        assertEquals("decision.changed", DecisionChangedEvent.EVENT_NAME);
        var changedParsed = DecisionChangedEvent.fromJson(changed.toJson());
        assertEquals(changeSummary, changedParsed.changeSummary());

        var answered = new DecisionAnsweredEvent("Q-001", answer, "cli", "mbp-oliver", null);
        assertEquals("decision.answered", DecisionAnsweredEvent.EVENT_NAME);
        var answeredParsed = DecisionAnsweredEvent.fromJson(answered.toJson());
        assertEquals(answer, answeredParsed.answer());

        var closed = new DecisionClosedEvent("Q-001", "answered", null);
        assertEquals("decision.closed", DecisionClosedEvent.EVENT_NAME);
        var closedParsed = DecisionClosedEvent.fromJson(closed.toJson());
        assertEquals("answered", closedParsed.outcome());
    }

    @Test
    @DisplayName("DecisionPart handles dependency and id fallbacks")
    void decisionPartFallbacks() {
        var dependency = Generators.nonBlankStrings().next();
        var customId = Generators.nonBlankStrings().next();
        var part = new DecisionPart("part-1", "q", AnswerType.ONE_OPTION, List.of(), "rec", "rationale", "role",
                dependency, true, true);
        var map = part.toMap();
        assertEquals(dependency, map.get("dependency"));

        var fromId = DecisionPart.fromMap(Map.of("id", customId, "question", "q"));
        assertEquals(customId, fromId.partId());

        var fromDefault = DecisionPart.fromMap(Map.of("question", "q"));
        assertEquals("1", fromDefault.partId());
    }

    @Test
    @DisplayName("DecisionAnswerRequest serializes reason and parses option fallback")
    void decisionAnswerRequestReasonAndOptionFallback() throws Exception {
        var req = new DecisionAnswerRequest(Generators.integers(1, 100).next(), Map.of(), null, null, null, "waive", "build passed", "cli", null, null);
        var json = req.toJson();
        assertTrue(json.contains("\"reason\":\"build passed\""));

        var parsed = DecisionAnswerRequest.fromJson("{\"revision\":1,\"option\":\"opt1\"}");
        assertEquals("opt1", parsed.partAnswers().get("1"));
    }

    @Test
    @DisplayName("an answer without a channel reads back without one, never as cli")
    void answerRequestWithoutChannelStaysAbsent() throws Exception {
        var option = Generators.nonBlankStrings().next();
        var request = new DecisionAnswerRequest(Generators.integers(1, 100).next(), Map.of("1", option), option, null, null, "answer", null, null, null,
                null);

        var parsed = DecisionAnswerRequest.fromMap(Map.of("revision", 1, "option", option));

        assertAll(
                () -> assertNull(parsed.channel()),
                () -> assertFalse(request.toMap().containsKey("channel")),
                () -> assertNull(DecisionAnswerRequest.fromJson(request.toJson()).channel()));
    }

    @Test
    @DisplayName("a decision.answered event without a channel reads back without one, never as cli")
    void answeredEventWithoutChannelStaysAbsent() throws Exception {
        var id = Generators.nonBlankStrings().next();
        var answer = Generators.nonBlankStrings().next();
        var event = new DecisionAnsweredEvent(id, answer, null, null, null);

        var parsed = DecisionAnsweredEvent.fromMap(Map.of("id", id, "answer", answer));

        assertAll(
                () -> assertNull(parsed.channel()),
                () -> assertFalse(event.toMap().containsKey("channel")),
                () -> assertEquals(event, DecisionAnsweredEvent.fromJson(event.toJson())));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"web", "cli"})
    @DisplayName("a sent channel round-trips unchanged in the request and the event")
    void sentChannelRoundTrips(String channel) {
        var id = Generators.nonBlankStrings().next();
        var answer = Generators.nonBlankStrings().next();
        var device = Generators.nonBlankStrings().next();
        var request = new DecisionAnswerRequest(Generators.integers(1, 100).next(), Map.of("1", answer), answer, null, null, "answer", null, channel,
                device, null);
        var event = new DecisionAnsweredEvent(id, answer, channel, device, null);

        assertAll(
                () -> assertEquals(channel, DecisionAnswerRequest.fromJson(request.toJson()).channel()),
                () -> assertEquals(channel, DecisionAnswerRequest.fromMap(request.toMap()).channel()),
                () -> assertEquals(event, DecisionAnsweredEvent.fromJson(event.toJson())),
                () -> assertEquals(channel, DecisionAnsweredEvent.fromMap(event.toMap()).channel()));
    }

    @Test
    @DisplayName("a client request id round-trips and an absent one stays absent")
    void requestIdRoundTrips() {
        var requestId = Generators.nonBlankStrings().next();
        var id = Generators.nonBlankStrings().next();
        var answer = Generators.nonBlankStrings().next();
        var request = new DecisionAnswerRequest(Generators.integers(1, 100).next(), Map.of("1", answer), answer, null, null, "answer", null, "web",
                null, requestId);
        var event = new DecisionAnsweredEvent(id, answer, "web", null, requestId);
        var withoutRequestId = new DecisionAnsweredEvent(id, answer, "web", null, null);

        assertAll(
                () -> assertEquals(requestId, DecisionAnswerRequest.fromJson(request.toJson()).requestId()),
                () -> assertEquals(requestId, DecisionAnswerRequest.fromMap(request.toMap()).requestId()),
                () -> assertEquals(requestId, DecisionAnsweredEvent.fromJson(event.toJson()).requestId()),
                () -> assertEquals(requestId, DecisionAnsweredEvent.fromMap(event.toMap()).requestId()),
                () -> assertFalse(withoutRequestId.toMap().containsKey("request_id")),
                () -> assertNull(DecisionAnsweredEvent
                        .fromMap(Map.of("id", id, "answer", answer)).requestId()));
    }

    @Test
    @DisplayName("MessageCatalogue hasKey checks")
    void messageCatalogueHasKey() {
        assertTrue(MessageCatalogue.hasKey("decision.blocks.plan"));
        assertFalse(MessageCatalogue.hasKey("non.existent.key"));
        assertTrue(MessageCatalogue.hasKey(null, "decision.blocks.plan"));
        assertFalse(MessageCatalogue.hasKey("en", null));
    }
}
