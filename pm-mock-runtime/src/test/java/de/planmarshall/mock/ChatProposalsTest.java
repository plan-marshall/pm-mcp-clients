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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.parallel.ResourceLock;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.cuioss.test.juli.LogAsserts;
import de.cuioss.test.juli.TestLogLevel;
import de.cuioss.test.juli.junit5.EnableTestLogger;
import de.planmarshall.api.chat.ChatOrigin;
import de.planmarshall.api.chat.ChatProposal;
import de.planmarshall.api.chat.ChatProposalEvent;
import de.planmarshall.api.chat.ChatResource;
import de.planmarshall.api.chat.ChatRoutes;
import de.planmarshall.api.chat.ChatScopeKind;
import de.planmarshall.api.chat.ChatStatus;
import de.planmarshall.api.chat.ChatTurnAccepted;
import de.planmarshall.api.chat.ChatTurnCompletedEvent;
import de.planmarshall.api.chat.ChatTurnRequest;
import de.planmarshall.api.chat.MessageText;
import de.planmarshall.api.chat.ProposalAnswerRequest;
import de.planmarshall.api.chat.ProposalKind;
import de.planmarshall.api.chat.ProposalState;
import de.planmarshall.api.chat.RefKind;
import de.planmarshall.api.chat.TurnFormat;
import de.planmarshall.api.chat.TurnKind;
import de.planmarshall.api.chat.TurnRef;
import de.planmarshall.api.chat.TurnStatus;
import de.planmarshall.api.decomposition.EpicDecomposition;
import de.planmarshall.api.decomposition.StagedPlanRecord;
import de.planmarshall.api.decomposition.WorkstreamRecord;
import de.planmarshall.api.http.HttpExchange;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.SseReader;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceResource;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.mock.junit5.MockRuntimeLogMessages;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.ScenarioRegistry;
import de.planmarshall.mock.scenario.StateDefinition;

/**
 * The scripted conversations of the mock's chats and the proposals that act: per proposal kind, the
 * role's second reply proposes it, accept changes what the design says it changes and a second answer is
 * refused, and reject changes nothing. In an epic's chat the third reply proposes a change to the draft,
 * which replaces the rows proposal still open. A follow-up plan opens a start for work that ended while
 * the runtime ran too, an applied proposal its subject cannot take is logged, and an answer while a reply
 * is written keeps the chat in {@code chat.reply}.
 */
@DisplayName("ChatProposals")
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@EnableGeneratorController
@EnableTestLogger
@ResourceLock("jul-root-logger")
class ChatProposalsTest {

    private static final String AUTH_HEADER = "Authorization";
    private static final String CHAT_STATE = StandardScenarios.RUNNING_WORK + "#control.chat";
    private static final String START_CHAT_STATE = StandardScenarios.PROJECTS_AND_START + "#start.chat";
    private static final String FOLLOW_UP_STATE = StandardScenarios.PROJECTS_AND_START + "#start.follow-up";
    private static final String ENTRY_ID = "ent-3f9a2c41";
    private static final String ENTRIES = "/api/v1/entries/";
    private static final String ENDED_PLAN = "codeberg-issues";
    private static final String ENDED_PLAN_EVENTS = "/api/v1/plans/" + ENDED_PLAN + "/events";
    /** The id the start opened next after the seeded entry receives. */
    private static final String FOLLOW_UP_ENTRY = "ent-3f9a2c42";
    private static final String SECOND_FOLLOW_UP_ENTRY = "ent-3f9a2c43";
    private static final String EPIC_ID = "relay-hardening";
    private static final String DECOMPOSITION = "/api/v1/projects/pm-mcp-clients/epics/" + EPIC_ID
            + "/decomposition";
    private static final String ERROR = "error";
    private static final String ACT_NOT_AVAILABLE = "act_not_available";
    private static final String APPLIED_DESCRIPTION = "Fix the relay's reconnect: keep the cursor across a restart.";
    private static final String PROJECT = "pm-mcp-clients";
    /** The plan whose seeded chat holds an open proposal. */
    private static final String SEEDED_PROPOSAL_PLAN = "fix-relay";
    private static final String KEY_PLAN_ID = "plan_id";
    private static final String KEY_OUTCOME = "outcome";
    private static final String KEY_SCOPE = "scope";
    private static final String KEY_KIND = "kind";
    private static final String KEY_ID = "id";
    private static final String KEY_PROJECT_ID = "project_id";

    @Nested
    @DisplayName("The scripted conversation")
    class Script {

        @Test
        @DisplayName("the first reply holds a list, a code block, a table, a Mermaid block, a step and four references")
        void richFirstReply() throws Exception {
            var routes = ChatRoutes.plan(id());
            try (var runtime = ordered(CHAT_STATE)) {
                openChat(runtime, routes);

                send(runtime, routes);

                var reply = read(runtime, routes).turns().getLast();
                assertAll("the first reply",
                        () -> assertEquals(TurnFormat.MARKDOWN, reply.format()),
                        () -> assertFalse(reply.untrusted()),
                        () -> assertTrue(reply.text().contains("- TASK-4 has no test"), reply.text()),
                        () -> assertTrue(reply.text().contains("```java"), reply.text()),
                        () -> assertTrue(reply.text().contains("|------|-------|"), reply.text()),
                        () -> assertTrue(reply.text().contains("```mermaid"), reply.text()),
                        () -> assertEquals(List.of("chat.step.read"),
                                reply.steps().stream().map(MessageText::key).toList()),
                        () -> assertEquals(List.of(RefKind.TASK, RefKind.FILE, RefKind.DECISION, RefKind.PLAN),
                                reply.refs().stream().map(TurnRef::kind).toList()),
                        () -> assertTrue(Objects.requireNonNull(reply.refs().get(1).id()).contains(":"),
                                "a file is referenced with its line"));
            }
        }

        @Test
        @DisplayName("the second reply proposes as a turn of its own, the third is an untrusted plain turn")
        void proposalAndUntrustedTurn() throws Exception {
            var routes = ChatRoutes.plan(id());
            try (var runtime = ordered(CHAT_STATE)) {
                openChat(runtime, routes);

                send(runtime, routes);
                send(runtime, routes);
                var proposed = read(runtime, routes);
                var proposal = Objects.requireNonNull(proposed.proposal());
                var proposalTurn = proposed.turns().getLast();
                var reply = proposed.turns().get(proposed.turns().size() - 2);
                assertAll("the proposal",
                        () -> assertEquals(ChatStatus.READ_BACK, proposed.state()),
                        () -> assertEquals(TurnKind.PROPOSAL, proposalTurn.kind()),
                        () -> assertEquals(proposalTurn.turnId(), proposal.turnId()),
                        () -> assertEquals(reply.turnId(), proposal.replyTurnId()),
                        () -> assertEquals(List.of("chat.step.search", "chat.step.check"),
                                reply.steps().stream().map(MessageText::key).toList()),
                        () -> assertEquals(ProposalState.OPEN, proposal.state()));

                send(runtime, routes);
                var untrusted = read(runtime, routes).turns().getLast();
                assertAll("the untrusted turn",
                        () -> assertTrue(untrusted.untrusted()),
                        () -> assertEquals(TurnFormat.PLAIN, untrusted.format()),
                        () -> assertFalse(untrusted.isOperator()));
            }
        }
    }

    @Nested
    @DisplayName("Accept")
    class Accept {

        @Test
        @DisplayName("queues a plan's revision for its next task boundary, once")
        void revision() throws Exception {
            var routes = ChatRoutes.plan(id());
            try (var runtime = ordered(CHAT_STATE)) {
                openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.REVISION);
                assertEquals("chat.applies.after_task", Objects.requireNonNull(proposal.applies()).key());

                var accepted = answer(runtime, routes.accept(), proposal);

                assertEquals(ProposalState.ACCEPTED, Objects.requireNonNull(accepted.proposal()).state());
                assertEquals(ChatStatus.TURN, accepted.state());
                assertRefusedTwice(runtime, routes, proposal);
            }
        }

        @Test
        @DisplayName("applies an entry's description: the entry's state shows it as its description")
        void description() throws Exception {
            var routes = ChatRoutes.entry(ENTRY_ID);
            try (var runtime = ordered(START_CHAT_STATE)) {
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.DESCRIPTION);
                assertEquals(APPLIED_DESCRIPTION, proposal.after());
                assertFalse(descriptions(runtime).contains(APPLIED_DESCRIPTION));

                var accepted = answer(runtime, routes.accept(), proposal);

                assertEquals(ProposalState.APPLIED, Objects.requireNonNull(accepted.proposal()).state());
                assertEquals(List.of(APPLIED_DESCRIPTION), descriptions(runtime));
                assertRefusedTwice(runtime, routes, proposal);
            }
        }

        @Test
        @DisplayName("applies a change to an epic's staged rows: applies after and moves the decomposition on")
        void rows() throws Exception {
            var routes = ChatRoutes.epic(EPIC_ID);
            try (var runtime = ordered(CHAT_STATE)) {
                var chat = openChat(runtime, routes);
                assertEquals(ChatScopeKind.EPIC, chat.scope());
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.ROWS);
                var before = decomposition(runtime);

                var accepted = answer(runtime, routes.accept(), proposal);

                var after = decomposition(runtime);
                var updatedPlans = after.workstreams().stream()
                        .filter(ws -> ws.stagedPlans().stream()
                                .anyMatch(plan -> "relay-cursor-order".equals(plan.planId())
                                        && ws.stagedPlans().stream()
                                        .anyMatch(other -> "relay-token-rotation".equals(other.planId()))))
                        .findFirst().orElse(null);
                assertAll("rows after is applied to the decomposition",
                        () -> assertEquals(ProposalState.APPLIED, Objects.requireNonNull(accepted.proposal()).state()),
                        () -> assertEquals(before.revision() + 1, after.revision()),
                        () -> assertNotNull(updatedPlans,
                                "relay-cursor-order and relay-token-rotation sit together in order"),
                        () -> assertTrue(indexOfPlan(Objects.requireNonNull(updatedPlans), "relay-cursor-order")
                                < indexOfPlan(Objects.requireNonNull(updatedPlans), "relay-token-rotation")),
                        () -> assertEquals(StagedPlanRecord.STATUS_CHANGED,
                                Objects.requireNonNull(after.plan("relay-token-rotation")).status()));
                assertAll("the rows the chat changed record the chat and the turn of the proposal, the others none",
                        () -> assertEquals(new ChatOrigin(chat.id(), proposal.turnId()),
                                Objects.requireNonNull(after.plan("relay-token-rotation")).origin()),
                        () -> assertEquals(new ChatOrigin(chat.id(), proposal.turnId()),
                                Objects.requireNonNull(after.plan("relay-cursor-order")).origin()),
                        () -> assertNull(Objects.requireNonNull(after.plan("relay-reconnect-backoff")).origin()));
                assertRefusedTwice(runtime, routes, proposal);
            }
        }

        @Test
        @DisplayName("replaces an open rows proposal by the draft proposal, and applies the draft's after")
        void draftReplacesRows() throws Exception {
            var routes = ChatRoutes.epic(EPIC_ID);
            try (var runtime = ordered(CHAT_STATE);
                 var stream = open(runtime, "/api/v1/epics/" + EPIC_ID + "/events")) {
                var chat = openChat(runtime, routes);
                var rows = proposeAt(runtime, routes, 2, ProposalKind.ROWS);
                var draft = proposeAt(runtime, routes, 3, ProposalKind.DRAFT);
                var events = stream.events();

                // A proposal the seeded chat held is replaced by the rows proposal first; only the rows and
                // the draft proposal are looked at.
                var announced = new ArrayList<ChatProposalEvent>();
                ChatProposalEvent next;
                do {
                    next = nextProposal(events, chat.id());
                    if (next.turnId().equals(rows.turnId()) || next.turnId().equals(draft.turnId())) {
                        announced.add(next);
                    }
                } while (!next.turnId().equals(draft.turnId()));
                assertAll("chat.proposal announces the open, the replaced and the new proposal",
                        () -> assertEquals(List.of(rows.turnId(), rows.turnId(), draft.turnId()),
                                announced.stream().map(ChatProposalEvent::turnId).toList()),
                        () -> assertEquals(List.of(ProposalState.OPEN, ProposalState.REPLACED, ProposalState.OPEN),
                                announced.stream().map(ChatProposalEvent::state).toList()));
                assertRefused(post(runtime, routes.accept(), new ProposalAnswerRequest(rows.turnId()).toJson()),
                        409, "conflict");
                var before = decomposition(runtime);

                var accepted = answer(runtime, routes.accept(), draft);

                var after = decomposition(runtime);
                assertAll("draft after is applied to the decomposition",
                        () -> assertEquals(ProposalState.APPLIED, Objects.requireNonNull(accepted.proposal()).state()),
                        () -> assertEquals(before.revision() + 1, after.revision()),
                        () -> assertEquals(before.workstreams().size() + 1, after.workstreams().size(),
                                "splitting the workstream adds a workstream"),
                        () -> assertEquals(List.of(new ChatOrigin(chat.id(), draft.turnId())),
                                after.workstreams().stream().flatMap(ws -> ws.stagedPlans().stream())
                                        .map(StagedPlanRecord::origin).filter(Objects::nonNull).distinct().toList(),
                                "the plans the split moved record the chat and the turn of the proposal"));
            }
        }

        @Test
        @DisplayName("carries an answer in a decision's chat to the decision, which ends the chat")
        void decisionAnswer() throws Exception {
            var routes = ChatRoutes.planDecision(id(), "Q-" + Generators.letterStrings(4, 8).next());
            try (var runtime = ordered(CHAT_STATE)) {
                openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.ANSWER);

                var accepted = answer(runtime, routes.accept(), proposal);

                assertEquals(ProposalState.APPLIED, Objects.requireNonNull(accepted.proposal()).state());
                assertEquals(ChatStatus.CARRIED, accepted.state());
                assertRefusedTwice(runtime, routes, proposal);
            }
        }

        @Test
        @DisplayName("applies a follow-up plan of ended work: a new plan starts in the project with it, once")
        void followUp() throws Exception {
            var routes = ChatRoutes.endedPlan(ENDED_PLAN);
            try (var runtime = ordered(FOLLOW_UP_STATE)) {
                assertEquals(ChatScopeKind.ARCHIVE, openChat(runtime, routes).scope());
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.FOLLOW_UP);
                assertEquals(404, get(runtime, ENTRIES + FOLLOW_UP_ENTRY).status(), "no start before the accept");

                var accepted = answer(runtime, routes.accept(), proposal);

                assertEquals(ProposalState.APPLIED, Objects.requireNonNull(accepted.proposal()).state());
                var started = startState(runtime, FOLLOW_UP_ENTRY).entry();
                assertAll("the new plan's start",
                        () -> assertEquals(EntryKind.PLAN, started.kind()),
                        () -> assertEquals(PROJECT, started.projectId()),
                        () -> assertEquals(StartState.SOURCES, started.state()),
                        () -> assertEquals(List.of(proposal.after() + " follows " + ENDED_PLAN),
                                started.sources().stream().filter(source -> source.kind() == SourceKind.DESCRIPTION)
                                        .map(SourceResource::reference).toList()));
                assertRefusedTwice(runtime, routes, proposal);
                assertEquals(404, get(runtime, ENTRIES + SECOND_FOLLOW_UP_ENTRY).status(),
                        "a second accept opens no second start");
            }
        }

        @Test
        @DisplayName("applies a follow-up plan of work that ended while the runtime ran")
        void followUpOfWorkEndedAtRunTime() throws Exception {
            var planId = id();
            var routes = ChatRoutes.endedPlan(planId);
            try (var runtime = ordered(FOLLOW_UP_STATE)) {
                endAtRunTime(runtime, Map.of(KEY_PLAN_ID, planId, KEY_OUTCOME, "merged", KEY_SCOPE,
                        Map.of(KEY_KIND, "plan", KEY_ID, planId, KEY_PROJECT_ID, PROJECT)));
                assertEquals(ChatScopeKind.ARCHIVE, openChat(runtime, routes).scope());
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.FOLLOW_UP);

                var accepted = answer(runtime, routes.accept(), proposal);

                assertEquals(ProposalState.APPLIED, Objects.requireNonNull(accepted.proposal()).state());
                var started = startState(runtime, FOLLOW_UP_ENTRY).entry();
                assertAll("the new plan's start",
                        () -> assertEquals(EntryKind.PLAN, started.kind()),
                        () -> assertEquals(PROJECT, started.projectId()),
                        () -> assertEquals(StartState.SOURCES, started.state()),
                        () -> assertTrue(started.sources().stream()
                                        .anyMatch(source -> source.kind() == SourceKind.DESCRIPTION
                                                && String.valueOf(source.reference()).contains(planId)),
                                "the start follows the plan"));
            }
            var scopedPlanId = id();
            var scopedRoutes = ChatRoutes.endedPlan(scopedPlanId);
            try (var runtime = ordered(FOLLOW_UP_STATE)) {
                endAtRunTime(runtime, Map.of(KEY_OUTCOME, "merged",
                        KEY_SCOPE, Map.of(KEY_KIND, "plan", KEY_ID, scopedPlanId, KEY_PROJECT_ID, PROJECT)));
                assertEquals(ChatScopeKind.ARCHIVE, openChat(runtime, scopedRoutes).scope());
                var proposal = proposeAt(runtime, scopedRoutes, 2, ProposalKind.FOLLOW_UP);

                var accepted = answer(runtime, scopedRoutes.accept(), proposal);

                assertEquals(ProposalState.APPLIED, Objects.requireNonNull(accepted.proposal()).state());
                var started = startState(runtime, FOLLOW_UP_ENTRY).entry();
                assertEquals(PROJECT, started.projectId());
            }
        }

        @Test
        @DisplayName("logs a follow-up plan it cannot open because the end of the work named no project")
        void followUpWithoutProject() throws Exception {
            var planId = id();
            var routes = ChatRoutes.endedPlan(planId);
            try (var runtime = ordered(FOLLOW_UP_STATE)) {
                endAtRunTime(runtime, Map.of(KEY_PLAN_ID, planId, KEY_OUTCOME, "merged"));
                openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.FOLLOW_UP);

                answer(runtime, routes.accept(), proposal);

                assertEquals(404, get(runtime, ENTRIES + FOLLOW_UP_ENTRY).status(), "no start was opened");
                LogAsserts.assertSingleLogMessagePresentContaining(TestLogLevel.WARN,
                        MockRuntimeLogMessages.WARN.CHAT_PROPOSAL_NOT_APPLIED.resolveIdentifierString());
            }
        }

        @Test
        @DisplayName("logs a follow-up plan it cannot open because the ended work's project is not seeded")
        void followUpInUnseededProject() throws Exception {
            var planId = id();
            var routes = ChatRoutes.endedPlan(planId);
            try (var runtime = ordered(FOLLOW_UP_STATE)) {
                endAtRunTime(runtime, Map.of(KEY_PLAN_ID, planId, KEY_OUTCOME, "merged", KEY_SCOPE,
                        Map.of(KEY_KIND, "plan", KEY_ID, planId, KEY_PROJECT_ID, "p-" + id())));
                openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.FOLLOW_UP);

                answer(runtime, routes.accept(), proposal);

                assertEquals(404, get(runtime, ENTRIES + FOLLOW_UP_ENTRY).status(), "no start was opened");
                LogAsserts.assertSingleLogMessagePresentContaining(TestLogLevel.WARN,
                        MockRuntimeLogMessages.WARN.CHAT_PROPOSAL_NOT_APPLIED.resolveIdentifierString());
            }
        }

        @Test
        @DisplayName("logs a change to the rows of an epic that has no decomposition")
        void rowsOfEpicWithoutDecomposition() throws Exception {
            var routes = ChatRoutes.epic(id());
            try (var runtime = ordered(CHAT_STATE)) {
                openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.ROWS);

                var accepted = answer(runtime, routes.accept(), proposal);

                assertEquals(ProposalState.APPLIED, Objects.requireNonNull(accepted.proposal()).state());
                LogAsserts.assertSingleLogMessagePresentContaining(TestLogLevel.WARN,
                        MockRuntimeLogMessages.WARN.CHAT_PROPOSAL_NOT_APPLIED.resolveIdentifierString());
            }
        }

        @Test
        @DisplayName("logs an entry's description it cannot apply because it is blank, and keeps the description")
        void blankDescription() throws Exception {
            var routes = ChatRoutes.entry(ENTRY_ID);
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                         .initialScenario(withBlankDescriptionProposal()).timing(MockTiming.ORDERED).build())) {
                var before = descriptions(runtime);
                var proposal = Objects.requireNonNull(read(runtime, routes).proposal(), "the seeded proposal");
                assertEquals(ProposalKind.DESCRIPTION, proposal.kind());

                answer(runtime, routes.accept(), proposal);

                assertEquals(before, descriptions(runtime), "the blank description replaced nothing");
                LogAsserts.assertSingleLogMessagePresentContaining(TestLogLevel.WARN,
                        MockRuntimeLogMessages.WARN.CHAT_PROPOSAL_NOT_APPLIED.resolveIdentifierString());
            }
        }

        @Test
        @DisplayName("logs an epic proposal it cannot apply when after is blank")
        void blankEpicRowsAfter() throws Exception {
            var routes = ChatRoutes.epic(EPIC_ID);
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                         .initialScenario(withEpicRowsProposal(" ", false)).timing(MockTiming.ORDERED).build())) {
                var before = decomposition(runtime);
                var proposal = Objects.requireNonNull(read(runtime, routes).proposal(), "the seeded rows proposal");

                answer(runtime, routes.accept(), proposal);

                assertEquals(before, decomposition(runtime), "the blank rows after changed nothing");
                LogAsserts.assertSingleLogMessagePresentContaining(TestLogLevel.WARN,
                        MockRuntimeLogMessages.WARN.CHAT_PROPOSAL_NOT_APPLIED.resolveIdentifierString());
            }
        }

        @Test
        @DisplayName("keeps locked rows untouched when named by a rows proposal")
        void lockedEpicRowsDoNotMutateDecomposition() throws Exception {
            var routes = ChatRoutes.epic(EPIC_ID);
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                         .initialScenario(withEpicRowsProposal("relay-cursor-order", true))
                         .timing(MockTiming.ORDERED).build())) {
                var before = decomposition(runtime);
                var proposal = Objects.requireNonNull(read(runtime, routes).proposal(), "the seeded rows proposal");

                answer(runtime, routes.accept(), proposal);

                assertEquals(before, decomposition(runtime), "locked row target changed nothing");
                LogAsserts.assertSingleLogMessagePresentContaining(TestLogLevel.WARN,
                        MockRuntimeLogMessages.WARN.CHAT_PROPOSAL_NOT_APPLIED.resolveIdentifierString());
            }
        }

        @Test
        @DisplayName("refuses unknown ID lists without rewriting open rows")
        void unknownEpicRowsIdListDoesNotRewriteOpenRow() throws Exception {
            var routes = ChatRoutes.epic(EPIC_ID);
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                         .initialScenario(withEpicRowsProposal("nonexistent-plan-1, nonexistent-plan-2", false))
                         .timing(MockTiming.ORDERED).build())) {
                var before = decomposition(runtime);
                var proposal = Objects.requireNonNull(read(runtime, routes).proposal(), "the seeded rows proposal");

                answer(runtime, routes.accept(), proposal);

                assertEquals(before, decomposition(runtime), "unknown plan ID list fell back to no open row");
                LogAsserts.assertSingleLogMessagePresentContaining(TestLogLevel.WARN,
                        MockRuntimeLogMessages.WARN.CHAT_PROPOSAL_NOT_APPLIED.resolveIdentifierString());
            }
            try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                         .initialScenario(withEpicRowsProposal("missing, unknown", false))
                         .timing(MockTiming.ORDERED).build())) {
                var before = decomposition(runtime);
                var proposal = Objects.requireNonNull(read(runtime, routes).proposal(), "the seeded rows proposal");

                answer(runtime, routes.accept(), proposal);

                assertEquals(before, decomposition(runtime), "comma-separated single-word unknown IDs fell back to no open row");
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Scenario withEpicRowsProposal(String after, boolean lockTarget) {
        var base = new ScenarioRegistry().resolve(StandardScenarios.RUNNING_WORK);
        var stateId = base.start();
        var state = Objects.requireNonNull(base.state(stateId));
        var representation = (Map<String, Object>) copy(state.representation());
        var runtimeNode = (Map<String, Object>) ((Map<String, Object>) representation.get("facts")).get("runtime");
        if (lockTarget) {
            var decompositions = (List<Object>) runtimeNode.get("decompositions");
            var firstCut = (Map<String, Object>) decompositions.getFirst();
            var workstreams = (List<Object>) firstCut.get("workstreams");
            var firstWs = (Map<String, Object>) workstreams.getFirst();
            var staged = (List<Object>) firstWs.get("staged_plans");
            for (var item : staged) {
                var plan = (Map<String, Object>) item;
                if ("relay-cursor-order".equals(plan.get("plan_id"))) {
                    plan.put("status", StagedPlanRecord.STATUS_LOCKED);
                }
            }
        }
        var control = (Map<String, Object>) runtimeNode.get("control");
        var chats = (List<Object>) control.get("chats");
        var epicChat = (Map<String, Object>) chats.get(1);
        var proposal = new LinkedHashMap<String, Object>();
        proposal.put("turn_id", "T-9203");
        proposal.put("reply_turn_id", "T-0005");
        proposal.put("kind", "rows");
        proposal.put("summary", "rows edit");
        proposal.put("after", after);
        proposal.put("state", "open");
        epicChat.put("state", "chat.read-back");
        epicChat.put("proposal", proposal);
        var turns = new ArrayList<>((List<Object>) epicChat.get("turns"));
        turns.add(Map.of("turn_id", "T-9203", "kind", "proposal", "author", "decompose", "status", "complete",
                "format", "plain", "untrusted", false, "text", "rows edit", "steps", List.of(), "refs", List.of(),
                "at", "2026-10-14T10:06:00Z"));
        epicChat.put("turns", turns);
        var states = new LinkedHashMap<>(base.states());
        states.put(stateId, new StateDefinition(representation, state.links(), state.events(), state.auto(),
                state.chatFailures()));
        return new Scenario(base.formatVersion(), base.name(), base.description(), stateId, base.pairingCode(),
                base.routes(), states);
    }

    /**
     * The state {@code start.chat} as the scenario's start, its seeded entry chat proposing a blank
     * description.
     */
    @SuppressWarnings("unchecked")
    private static Scenario withBlankDescriptionProposal() {
        var base = new ScenarioRegistry().resolve(StandardScenarios.PROJECTS_AND_START);
        var stateId = "start.chat";
        var state = Objects.requireNonNull(base.state(stateId));
        // The parsed representation is copied whole, so the registry's scenario stays as it was.
        var representation = (Map<String, Object>) copy(state.representation());
        var control = (Map<String, Object>) ((Map<String, Object>) ((Map<String, Object>) representation
                .get("facts")).get("runtime")).get("control");
        var chat = (Map<String, Object>) ((List<Object>) control.get("chats")).getFirst();
        ((Map<String, Object>) chat.get("proposal")).put(ChatProposal.FIELD_AFTER, " ");
        var states = new LinkedHashMap<>(base.states());
        states.put(stateId, new StateDefinition(representation, state.links(), state.events(), state.auto(),
                state.chatFailures()));
        return new Scenario(base.formatVersion(), base.name(), base.description(), stateId, base.pairingCode(),
                base.routes(), states);
    }

    private static Object copy(Object value) {
        if (value instanceof Map<?, ?> map) {
            var copy = new LinkedHashMap<String, Object>();
            map.forEach((key, member) -> copy.put(String.valueOf(key), copy(member)));
            return copy;
        }
        if (value instanceof List<?> list) {
            return new ArrayList<>(list.stream().map(ChatProposalsTest::copy).toList());
        }
        return value;
    }

    @Nested
    @DisplayName("The entry an applied proposal opened")
    class OpenedEntry {

        @Test
        @DisplayName("is named by an accepted follow-up in its answer, in the chat as read and in chat.proposal")
        void acceptedFollowUpNamesItsEntry() throws Exception {
            var routes = ChatRoutes.endedPlan(ENDED_PLAN);
            try (var runtime = ordered(FOLLOW_UP_STATE)) {
                var chat = openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.FOLLOW_UP);
                // The stream is opened once the replies are written, so the test does not have to drain them.
                try (var stream = open(runtime, ENDED_PLAN_EVENTS)) {

                    var answered = post(runtime, routes.accept(),
                            new ProposalAnswerRequest(proposal.turnId()).toJson());

                    var told = proposalData(stream.events(), chat.id(), "applied");
                    var read = get(runtime, routes.chat());
                    assertAll("the entry the follow-up opened",
                            () -> assertEquals(FOLLOW_UP_ENTRY, proposalMember(answered).get("entry_id")),
                            () -> assertEquals(FOLLOW_UP_ENTRY, proposalMember(read).get("entry_id")),
                            () -> assertEquals(FOLLOW_UP_ENTRY, told.get("entry_id")));
                }
            }
        }

        @Test
        @DisplayName("is named by a follow-up another device accepted")
        void broadcastFollowUpNamesItsEntry() throws Exception {
            var routes = ChatRoutes.endedPlan(ENDED_PLAN);
            try (var runtime = ordered(FOLLOW_UP_STATE)) {
                var chat = openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.FOLLOW_UP);
                var data = Map.of("chat_id", chat.id(), "turn_id", proposal.turnId(), "reply_turn_id",
                        proposal.replyTurnId(), "kind", "follow_up", "state", "applied");
                try (var stream = open(runtime, ENDED_PLAN_EVENTS)) {

                    var broadcast = new UnixSocketHttpClient(runtime.socketPath()).send(HttpRequest.json("POST",
                            "/mock/broadcast", Broadcasts.sorted(JsonTree.write(Map.of("event", "chat.proposal", "data", data)))));

                    assertEquals(200, broadcast.status(), broadcast.bodyText());
                    var told = proposalData(stream.events(), chat.id(), "applied");
                    var read = get(runtime, routes.chat());
                    assertAll("the entry the follow-up opened",
                            () -> assertEquals(FOLLOW_UP_ENTRY, proposalMember(read).get("entry_id")),
                            () -> assertEquals(FOLLOW_UP_ENTRY, told.get("entry_id")));
                }
            }
        }

        @Test
        @DisplayName("is not taken from another device's broadcast when the follow-up opened none")
        void broadcastCannotSupplyTheEntry() throws Exception {
            var planId = id();
            var routes = ChatRoutes.endedPlan(planId);
            try (var runtime = ordered(FOLLOW_UP_STATE)) {
                endAtRunTime(runtime, Map.of(KEY_PLAN_ID, planId, KEY_OUTCOME, "merged"));
                var chat = openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.FOLLOW_UP);
                var data = Map.of("chat_id", chat.id(), "turn_id", proposal.turnId(), "reply_turn_id",
                        proposal.replyTurnId(), "kind", "follow_up", "state", "applied", "entry_id", id());
                try (var stream = open(runtime, "/api/v1/plans/" + planId + "/events")) {

                    var broadcast = new UnixSocketHttpClient(runtime.socketPath()).send(HttpRequest.json("POST",
                            "/mock/broadcast", Broadcasts.sorted(JsonTree.write(Map.of("event", "chat.proposal", "data", data)))));

                    assertEquals(200, broadcast.status(), broadcast.bodyText());
                    var told = proposalData(stream.events(), chat.id(), "applied");
                    var read = get(runtime, routes.chat());
                    assertAll("no entry was opened",
                            () -> assertFalse(proposalMember(read).containsKey("entry_id")),
                            () -> assertFalse(told.containsKey("entry_id")));
                }
            }
        }

        @Test
        @DisplayName("is named by no proposal of another kind")
        void otherKindNamesNoEntry() throws Exception {
            var routes = ChatRoutes.entry(ENTRY_ID);
            try (var runtime = ordered(START_CHAT_STATE)) {
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.DESCRIPTION);
                var chatId = read(runtime, routes).id();
                try (var stream = open(runtime, "/api/v1/events")) {

                    var answered = post(runtime, routes.accept(),
                            new ProposalAnswerRequest(proposal.turnId()).toJson());

                    var told = proposalData(stream.events(), chatId, "applied");
                    var read = get(runtime, routes.chat());
                    assertAll("an applied description",
                            () -> assertEquals("applied", proposalMember(answered).get("state")),
                            () -> assertFalse(proposalMember(answered).containsKey("entry_id")),
                            () -> assertFalse(proposalMember(read).containsKey("entry_id")),
                            () -> assertFalse(told.containsKey("entry_id")));
                }
            }
        }

        @Test
        @DisplayName("is absent from a follow-up that opened none")
        void followUpThatOpenedNothingNamesNoEntry() throws Exception {
            var planId = id();
            var routes = ChatRoutes.endedPlan(planId);
            try (var runtime = ordered(FOLLOW_UP_STATE)) {
                endAtRunTime(runtime, Map.of(KEY_PLAN_ID, planId, KEY_OUTCOME, "merged"));
                openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.FOLLOW_UP);

                var answered = post(runtime, routes.accept(),
                        new ProposalAnswerRequest(proposal.turnId()).toJson());

                assertEquals("applied", proposalMember(answered).get("state"));
                assertFalse(proposalMember(answered).containsKey("entry_id"));
            }
        }

        @Test
        @DisplayName("is optional: a record and an event without it read unchanged")
        void recordsWithoutItReadUnchanged() {
            var proposal = Map.<String, Object>of("turn_id", id(), "reply_turn_id", id(), "kind", "follow_up",
                    "summary", id(), "state", "applied");
            var event = Map.<String, Object>of("chat_id", id(), "turn_id", id(), "reply_turn_id", id(),
                    "kind", "follow_up", "state", "applied");

            assertAll("without entry_id",
                    () -> assertEquals(proposal, ChatProposal.fromMap(proposal).toMap()),
                    () -> assertEquals(event, ChatProposalEvent.fromMap(event).toMap()));
        }

        private static Map<String, Object> proposalMember(HttpResponse response) throws IOException {
            assertEquals(200, response.status(), response.bodyText());
            return Objects.requireNonNull(JsonTree.asObject(
                    Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(response.body()))).get("proposal")));
        }

        /** The data of the chat's next {@code chat.proposal} that reports the state. */
        private static Map<String, Object> proposalData(SseReader events, String chatId, String state)
                throws IOException {
            while (true) {
                var event = events.next();
                assertNotNull(event, "the stream ended");
                if (!ChatProposalEvent.EVENT_NAME.equals(event.event())) {
                    continue;
                }
                var data = Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(event.data())));
                if (chatId.equals(data.get("chat_id")) && state.equals(data.get("state"))) {
                    return data;
                }
            }
        }
    }

    @Nested
    @DisplayName("While a reply is written")
    class WhileReplying {

        @Test
        @DisplayName("an answer keeps the chat in chat.reply, so no message cuts the reply short")
        void answerKeepsTheReply() throws Exception {
            var routes = ChatRoutes.plan(SEEDED_PROPOSAL_PLAN);
            try (var runtime = realistic(CHAT_STATE);
                 var stream = open(runtime, "/api/v1/plans/" + SEEDED_PROPOSAL_PLAN + "/events")) {
                var chat = read(runtime, routes);
                var proposal = Objects.requireNonNull(chat.proposal());
                send(runtime, routes);

                var accepted = answer(runtime, routes.accept(), proposal);

                assertEquals(ChatStatus.REPLY, accepted.state(), "the reply is still being written");
                assertRefused(post(runtime, routes.turns(), message().toJson()), 409, ACT_NOT_AVAILABLE);
                awaitCompleted(stream.events(), chat.id());
                var replied = read(runtime, routes);
                assertAll("the reply has ended",
                        () -> assertNotEquals(ChatStatus.REPLY, replied.state()),
                        () -> assertTrue(replied.turns().stream()
                                        .noneMatch(turn -> turn.status() == TurnStatus.STREAMING),
                                String.valueOf(replied.turns())));
                send(runtime, routes);
            }
        }
    }

    @Nested
    @DisplayName("Reject")
    class Reject {

        @Test
        @DisplayName("leaves an entry's description as it was")
        void description() throws Exception {
            var routes = ChatRoutes.entry(ENTRY_ID);
            try (var runtime = ordered(START_CHAT_STATE)) {
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.DESCRIPTION);
                var before = descriptions(runtime);

                var rejected = answer(runtime, routes.reject(), proposal);

                assertEquals(ProposalState.REJECTED, Objects.requireNonNull(rejected.proposal()).state());
                assertEquals(before, descriptions(runtime));
                assertRefusedTwice(runtime, routes, proposal);
            }
        }

        @Test
        @DisplayName("leaves an epic's decomposition at its revision")
        void rows() throws Exception {
            var routes = ChatRoutes.epic(EPIC_ID);
            try (var runtime = ordered(CHAT_STATE)) {
                openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.ROWS);
                var before = decompositionRevision(runtime);

                var rejected = answer(runtime, routes.reject(), proposal);

                assertEquals(ProposalState.REJECTED, Objects.requireNonNull(rejected.proposal()).state());
                assertEquals(ChatStatus.TURN, rejected.state());
                assertEquals(before, decompositionRevision(runtime));
            }
        }

        @Test
        @DisplayName("leaves a decision's chat open with nothing carried")
        void decisionAnswer() throws Exception {
            var routes = ChatRoutes.planDecision(id(), "Q-" + Generators.letterStrings(4, 8).next());
            try (var runtime = ordered(CHAT_STATE)) {
                openChat(runtime, routes);
                var proposal = proposeAt(runtime, routes, 2, ProposalKind.ANSWER);

                var rejected = answer(runtime, routes.reject(), proposal);

                assertEquals(ProposalState.REJECTED, Objects.requireNonNull(rejected.proposal()).state());
                assertEquals(ChatStatus.TURN, rejected.state());
            }
        }
    }

    /**
     * Sends messages until the role has written the reply of the given number (the second reply is
     * {@code 2}), counting the replies a seeded chat already holds, and returns the proposal it made.
     *
     * @return the open proposal
     */
    private static ChatProposal proposeAt(MockRuntime runtime, ChatRoutes routes, int reply, ProposalKind kind)
            throws Exception {
        var written = read(runtime, routes).turns().stream()
                .filter(turn -> turn.kind() == TurnKind.MESSAGE && !turn.isOperator()).count();
        for (var index = written; index < reply; index++) {
            send(runtime, routes);
        }
        var chat = read(runtime, routes);
        var proposal = Objects.requireNonNull(chat.proposal(), "the reply proposes");
        assertEquals(kind, proposal.kind());
        assertEquals(ProposalState.OPEN, proposal.state());
        return proposal;
    }

    private static ChatResource answer(MockRuntime runtime, String path, ChatProposal proposal) throws Exception {
        var answered = post(runtime, path, new ProposalAnswerRequest(proposal.turnId()).toJson());
        assertEquals(200, answered.status(), answered.bodyText());
        return ChatResource.fromJson(answered.bodyText());
    }

    private static void assertRefusedTwice(MockRuntime runtime, ChatRoutes routes, ChatProposal proposal)
            throws Exception {
        var answer = new ProposalAnswerRequest(proposal.turnId()).toJson();
        assertRefused(post(runtime, routes.accept(), answer), 409, ACT_NOT_AVAILABLE);
        assertRefused(post(runtime, routes.reject(), answer), 409, ACT_NOT_AVAILABLE);
    }

    private static void assertRefused(HttpResponse response, int status, String error) throws Exception {
        assertEquals(status, response.status(), response.bodyText());
        assertEquals(error, JsonTree.string(JsonTree.asObject(JsonTree.parse(response.body())), ERROR));
    }

    private static List<String> descriptions(MockRuntime runtime) throws Exception {
        return startState(runtime, ENTRY_ID).entry().sources().stream()
                .filter(source -> source.kind() == SourceKind.DESCRIPTION).map(SourceResource::reference)
                .toList();
    }

    private static StartStateResource startState(MockRuntime runtime, String entryId) throws Exception {
        var response = get(runtime, ENTRIES + entryId);
        assertEquals(200, response.status(), response.bodyText());
        return StartStateResource.fromJson(response.bodyText());
    }

    private static long decompositionRevision(MockRuntime runtime) throws Exception {
        return decomposition(runtime).revision();
    }

    private static EpicDecomposition decomposition(MockRuntime runtime) throws Exception {
        var response = get(runtime, DECOMPOSITION);
        assertEquals(200, response.status(), response.bodyText());
        return EpicDecomposition.fromJson(response.bodyText());
    }

    private static int indexOfPlan(WorkstreamRecord workstream, String planId) {
        var plans = workstream.stagedPlans();
        for (var i = 0; i < plans.size(); i++) {
            if (plans.get(i).planId().equals(planId)) {
                return i;
            }
        }
        return -1;
    }

    private static ChatProposalEvent nextProposal(SseReader events, String chatId) throws IOException {
        while (true) {
            var event = events.next();
            assertNotNull(event, "the stream ended");
            if (!ChatProposalEvent.EVENT_NAME.equals(event.event())) {
                continue;
            }
            var data = new LinkedHashMap<>(JsonTree.asObject(JsonTree.parse(event.data())));
            data.remove("event");
            data.remove("at");
            data.remove("scope");
            var proposal = ChatProposalEvent.fromMap(data);
            if (chatId.equals(proposal.chatId())) {
                return proposal;
            }
        }
    }

    /**
     * Plays {@code scope.ended} as an event of the running runtime, through {@code POST /mock/broadcast}.
     */
    private static void endAtRunTime(MockRuntime runtime, Map<String, Object> data) throws IOException {
        var response = new UnixSocketHttpClient(runtime.socketPath()).send(HttpRequest.json("POST",
                "/mock/broadcast", Broadcasts.sorted(JsonTree.write(Map.of("event", "scope.ended", "data", data)))));
        assertEquals(200, response.status(), response.bodyText());
    }

    /**
     * Reads the chat's events until a reply's {@code chat.turn.completed}.
     */
    private static void awaitCompleted(SseReader events, String chatId) throws IOException {
        while (true) {
            var event = events.next();
            assertNotNull(event, "the stream ended");
            if (ChatTurnCompletedEvent.EVENT_NAME.equals(event.event())
                    && chatId.equals(JsonTree.string(JsonTree.asObject(JsonTree.parse(event.data())), "chat_id"))) {
                return;
            }
        }
    }

    private static ChatTurnRequest message() {
        return new ChatTurnRequest(Generators.letterStrings(4, 40).next(), Generators.letterStrings(12, 16).next());
    }

    private static MockRuntime ordered(String state) throws IOException {
        return MockRuntime.start(MockRuntimeConfig.builder().scenario(state).timing(MockTiming.ORDERED).build());
    }

    /**
     * Starts the runtime with realistic timing, so a reply is still being written when its message's
     * {@code 202} arrives.
     */
    private static MockRuntime realistic(String state) throws IOException {
        return MockRuntime.start(MockRuntimeConfig.builder().scenario(state).timing(MockTiming.REALISTIC).build());
    }

    private static String id() {
        return Generators.letterStrings(4, 10).next().toLowerCase();
    }

    private static ChatResource openChat(MockRuntime runtime, ChatRoutes routes) throws Exception {
        var opened = post(runtime, routes.chat(), "");
        assertTrue(opened.status() == 200 || opened.status() == 201, opened.bodyText());
        return ChatResource.fromJson(opened.bodyText());
    }

    private static void send(MockRuntime runtime, ChatRoutes routes) throws Exception {
        var accepted = post(runtime, routes.turns(), message().toJson());
        assertEquals(ChatTurnAccepted.HTTP_STATUS, accepted.status(), accepted.bodyText());
    }

    private static ChatResource read(MockRuntime runtime, ChatRoutes routes) throws Exception {
        var response = get(runtime, routes.chat());
        assertEquals(200, response.status(), response.bodyText());
        return ChatResource.fromJson(response.bodyText());
    }

    private static HttpResponse get(MockRuntime runtime, String path) throws IOException {
        return new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.get(path).withHeader(AUTH_HEADER, "Bearer " + runtime.token()));
    }

    private static HttpResponse post(MockRuntime runtime, String path, String body) throws IOException {
        return new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.json("POST", path, body).withHeader(AUTH_HEADER, "Bearer " + runtime.token()));
    }

    private static HttpExchange open(MockRuntime runtime, String path) throws IOException {
        var exchange = new UnixSocketHttpClient(runtime.socketPath())
                .open(HttpRequest.get(path).withHeader(AUTH_HEADER, "Bearer " + runtime.token()));
        assertTrue(exchange.isEventStream(), path);
        return exchange;
    }
}
