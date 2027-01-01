/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.chat.MessageText;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.source.git.ChangedFile;
import de.planmarshall.api.source.git.LocalChangesPreview;
import de.planmarshall.api.start.AdoptableEpic;
import de.planmarshall.api.start.CommitRefusal;
import de.planmarshall.api.start.CommitRefusalReason;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.EntryResource;
import de.planmarshall.api.start.RecipeRef;
import de.planmarshall.api.start.ScreeningVerdict;
import de.planmarshall.api.start.SourceFailure;
import de.planmarshall.api.start.SourceFailureCause;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceKindOffer;
import de.planmarshall.api.start.SourceResource;
import de.planmarshall.api.start.SourceState;
import de.planmarshall.api.start.SourceTrust;
import de.planmarshall.api.start.StartReadyResource;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.transcript.TerminalTestDriver;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The starting dialogue against answers of the start contract the mock runtime does not stage: a
 * source whose cause allows no retry, an unscreened source with and without a cause, a recipe step
 * without recipes, and an answer to {@code create} that names no work. The runtime is a fake that
 * serves {@link StartStateResource} built from the contract's records.
 */
@EnableGeneratorController
@DisplayName("starting dialogue: answers of the start contract the mock does not stage")
class StartDialogueContractTest {

    private static final String ENTRY = "ent-1";
    private static final String ENTRY_TARGET = "/api/v1/entries/" + ENTRY;
    private static final String CREATE_TARGET = ENTRY_TARGET + "/links/create";
    private static final String NOT_UNDERSTOOD = "The runtime's answer to the start was not understood";
    private static final String ISSUE = "https://github.com/plan-marshall/pm-mcp-clients/issues/212";

    static Stream<Arguments> pendingSources() {
        return Stream.of(
                            Arguments.of("a failed source whose cause allows no retry offers only its removal",
                                                new SourceResource("src-1", SourceKind.LOCAL_CHANGES, "2 files changed",
                                                                    null, SourceState.FAILED, SourceTrust.TRUSTED, null,
                                                                    SourceFailure.of(SourceFailureCause.NO_LOCAL_CHANGES),
                                                                    List.of(), null, null, List.of(), null),
                                                "u", "r, q"),
                            Arguments.of("an unscreened source without a cause is not tried again",
                                                unscreened(null), "t", "a, r, q"),
                            Arguments.of("an unscreened source whose cause allows it is tried again",
                                                unscreened(SourceFailure.of(SourceFailureCause.NO_SCREENER)), "u",
                                                "t, a, r, q"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pendingSources")
    @DisplayName("a source waiting for the operator offers only the acts the runtime takes")
    void pendingSourceOffersWhatTheRuntimeTakes(String name, SourceResource source, String typed, String offered)
                        throws Exception {
        var sources = state(entry(StartState.SOURCES, null, List.of(source)), null, List.of());
        var outcome = run((request, response) -> response.json(200, sources.toJson()),
                            typed + "\nq\n", "plan", "add", "--project", project(), "--entry", ENTRY);
        assertAll(
                            () -> assertEquals(3, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains(typed + " is not offered here: " + offered),
                                                outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("Left the start"), outcome.rendered()));
    }

    @Test
    @DisplayName("a refused preview of the local changes is said, and the sources prompt stays")
    void refusedPreviewKeepsTheSources() throws Exception {
        var offering = new EntryResource(ENTRY, EntryKind.PLAN, "project", StartState.SOURCES, null, null,
                            List.of(described()), List.of(SourceKindOffer.available(SourceKind.LOCAL_CHANGES)), false, false,
                            "start.chat.waits", null, List.of(), null);
        var sources = state(offering, null, List.of());
        var outcome = run((request, response) -> {
            if (request.target().endsWith("/sources/local-changes/preview")) {
                response.json(409, "{\"error\":\"act_not_available\"}");
            } else {
                response.json(200, sources.toJson());
            }
        }, "c\nq\n", "plan", "add", "--project", project(), "--entry", ENTRY);
        assertAll(
                            () -> assertEquals(3, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("This act is not possible now"), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("Left the start"), outcome.rendered()));
    }

    @Test
    @DisplayName("a recipe step without recipes says the project offers none and never offers the machine's")
    void recipeStepWithoutRecipesOffersNone() throws Exception {
        var project = project();
        var machineRecipe = Generators.letterStrings(4, 12).next();
        var machineAsked = new AtomicBoolean();
        var choose = state(entry(StartState.RECIPE_CHOOSE, null, List.of()), null, List.of());
        var outcome = run((request, response) -> {
            if ("/api/v1/recipes".equals(request.target())) {
                machineAsked.set(true);
                response.json(200, "{\"recipes\":[{\"key\":\"" + machineRecipe + "\"}]}");
            } else {
                response.json(200, choose.toJson());
            }
        }, "1\nq\n", "recipe", "run", "--project", project, "--entry", ENTRY);
        assertAll(
                            () -> assertEquals(3, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("No recipe is offered in " + project),
                                                outcome.rendered()),
                            () -> assertFalse(machineAsked.get(), "the machine's recipes must not be asked"),
                            () -> assertFalse(outcome.rendered().contains(machineRecipe), outcome.rendered()));
    }

    @ParameterizedTest(name = "an answer to create with the id \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    @DisplayName("an answer to create that names no work, or a blank one, is refused, never announced under a guessed name")
    void createAnswerWithoutAnIdIsRefused(@Nullable String answeredId) throws Exception {
        var requested = Generators.letterStrings(4, 12).next();
        var title = Generators.letterStrings(4, 12).next();
        var ready = state(entry(StartState.READY, requested, List.of(described())),
                            StartReadyResource.ofPlan(title, requested, null), List.of());
        var nameless = state(entry(StartState.COMMITTED, answeredId, List.of(described())), null, List.of());
        var outcome = run((request, response) -> response.json(200,
                                                (ENTRY_TARGET + "/links/create").equals(request.target())
                                                                    ? nameless.toJson() : ready.toJson()),
                            null, "plan", "add", "--project", project(), "--entry", ENTRY, "--id", requested,
                            "--no-input");
        assertAll(
                            () -> assertNotEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains(NOT_UNDERSTOOD), outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains("has started"), outcome.rendered()));
    }

    @ParameterizedTest(name = "in {0}")
    @CsvSource(delimiter = '|', textBlock = """
                        en_US.UTF-8 | e | the id %s was taken meanwhile; %s-2 is free | has started
                        de_DE.UTF-8 | i | die Id %s wurde inzwischen vergeben; %s-2 ist frei | ist gestartet
                        """)
    @DisplayName("a plan whose edited id is taken is told as refused at the ready step, and starts under the free id")
    void takenIdReturnsToTheReadyStep(String lang, String edit, String cause, String started) throws Exception {
        var proposed = lowerLetters();
        var edited = lowerLetters();
        var creations = new ArrayList<Map<String, Object>>();

        var outcome = run(lang, refusingOnce(EntryKind.PLAN, proposed, edited, creations),
                            edit + "\n\n" + edited + "\n\n\n", "plan", "add", "--project", project(), "--entry", ENTRY);

        var rendered = outcome.rendered();
        var said = "✗  " + cause.replace("%s", edited);
        assertAll(
                            () -> assertTrue(rendered.contains(said), rendered),
                            () -> assertTrue(rendered.indexOf("[2/2]", rendered.indexOf(said)) > 0,
                                                "the ready step is shown again: " + rendered),
                            () -> assertFalse(rendered.contains(edited + " " + started), rendered),
                            () -> assertTrue(rendered.contains(edited + "-2 " + started), rendered),
                            () -> assertEquals(List.of(Map.of("plan_slug", edited),
                                                                    Map.of("plan_slug", edited + "-2")), creations,
                                                "the free id shown after the refusal is sent as the id"),
                            () -> assertEquals(0, outcome.code(), rendered));
    }

    @Test
    @DisplayName("an epic whose creation is refused is not announced and opens no decomposition")
    void refusedEpicOpensNoDecomposition() throws Exception {
        var proposed = lowerLetters();
        var creations = new ArrayList<Map<String, Object>>();
        var asked = new ArrayList<String>();
        var answers = refusingOnce(EntryKind.EPIC, proposed, proposed, creations);

        var outcome = run((request, response) -> {
            asked.add(request.target());
            answers.handle(request, response);
        }, "\nq\n", "epic", "add", "--project", project(), "--entry", ENTRY, "--id", proposed);

        var rendered = outcome.rendered();
        assertAll(
                            () -> assertTrue(rendered.contains("the id " + proposed + " was taken meanwhile"), rendered),
                            () -> assertFalse(rendered.contains("has started"), rendered),
                            () -> assertEquals(List.of(Map.of("epic_slug", proposed)), creations),
                            () -> assertTrue(asked.stream().noneMatch(target -> target.contains("decomposition")),
                                                "no decomposition is asked: " + asked));
    }

    @Test
    @DisplayName("a refused creation without a dialogue prints the cause, fails, and is not sent again")
    void refusedCreationWithoutInputFails() throws Exception {
        var proposed = lowerLetters();
        var creations = new ArrayList<Map<String, Object>>();

        var outcome = run(refusingOnce(EntryKind.PLAN, proposed, proposed, creations), null,
                            "plan", "add", "--project", project(), "--entry", ENTRY, "--no-input");

        assertAll(
                            () -> assertEquals(1, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("the id " + proposed + " was taken meanwhile"),
                                                outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains("has started"), outcome.rendered()),
                            () -> assertEquals(1, creations.size()));
    }

    @Test
    @DisplayName("a refusal for a reason that is not of the closed list is told as a refusal, without the reason")
    void unknownReasonIsToldAsRefused() throws Exception {
        var id = lowerLetters();
        var reason = "zq_" + lowerLetters();
        var refused = refused(EntryKind.PLAN, id, CommitRefusal.of(CommitRefusalReason.CONFIG_DIRTY, Map.of()))
                            .toJson().replace("config_dirty", reason);
        var ready = refused(EntryKind.PLAN, id, null);

        var outcome = run((request, response) -> response.json(200,
                                                CREATE_TARGET.equals(request.target()) ? refused : ready.toJson()),
                            null, "plan", "add", "--project", project(), "--entry", ENTRY, "--no-input");

        assertAll(
                            () -> assertEquals(1, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("what the start needs has changed meanwhile"),
                                                outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains(reason), outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains(NOT_UNDERSTOOD), outcome.rendered()));
    }

    @Test
    @DisplayName("a refusal that carries no ready step still names its cause")
    void refusalWithoutAReadyStepNamesItsCause() throws Exception {
        var id = lowerLetters();
        var bare = StartStateResource.of(entry(EntryKind.PLAN, StartState.READY, id), null, null, null, List.of())
                            .withCommitRefused(CommitRefusal.idTaken(id, id + "-2"));
        var ready = refused(EntryKind.PLAN, id, null);

        var outcome = run((request, response) -> response.json(200,
                                                (CREATE_TARGET.equals(request.target()) ? bare : ready).toJson()),
                            null, "plan", "add", "--project", project(), "--entry", ENTRY, "--no-input");

        assertAll(
                            () -> assertEquals(1, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains(
                                                                    id + " could not be created: the id " + id + " was taken meanwhile"),
                                                outcome.rendered()));
    }

    @Test
    @DisplayName("a refusal that is not about the id keeps what was typed: the ready step shows it and sends it again")
    void otherRefusalKeepsTheTypedValues() throws Exception {
        var proposed = lowerLetters();
        var title = lowerLetters();
        var id = lowerLetters();
        var creations = new ArrayList<Map<String, Object>>();
        var ready = refused(EntryKind.PLAN, proposed, null);
        var refused = refused(EntryKind.PLAN, proposed,
                            CommitRefusal.of(CommitRefusalReason.CONFIG_DIRTY, Map.of()));
        var committed = state(entry(EntryKind.PLAN, StartState.COMMITTED, id), null, List.of());

        var outcome = run((request, response) -> {
            if (!CREATE_TARGET.equals(request.target())) {
                response.json(200, ready.toJson());
                return;
            }
            creations.add(JsonTree.asObject(JsonTree.parse(request.bodyText())));
            response.json(200, (creations.size() == 1 ? refused : committed).toJson());
        }, "e\n" + title + "\n" + id + "\n\n\n", "plan", "add", "--project", project(), "--entry", ENTRY);

        var rendered = outcome.rendered();
        var step = rendered.substring(rendered.lastIndexOf("[2/2]"));
        var typed = Map.<String, Object>of("title", title, "plan_slug", id);
        assertAll(
                            () -> assertEquals(List.of(typed, typed), creations),
                            () -> assertTrue(step.contains("[" + title + "]"), step),
                            () -> assertTrue(step.contains("[" + id + "]"), step),
                            () -> assertFalse(step.contains("[" + proposed + "]"), step));
    }

    @ParameterizedTest(name = "{0} with the detail {1}")
    @CsvSource(delimiter = '|', textBlock = """
                        plan_id_taken | start.commit_refused.plan_id_taken | what the start needs has changed meanwhile
                        config_dirty  | start.zq.unknown                   | a file of the project's configuration (.marshall/config/) is changed and not committed; commit or restore it
                        """)
    @DisplayName("a detail that cannot be rendered is replaced by a sentence, never by a key or a gap")
    void unrenderableDetailIsReplaced(String reason, String key, String sentence) throws Exception {
        var ready = refused(EntryKind.PLAN, lowerLetters(),
                            new CommitRefusal(CommitRefusalReason.fromWire(reason), MessageText.of(key)));

        var outcome = run((request, response) -> response.json(200, ready.toJson()), null,
                            "plan", "add", "--project", project(), "--entry", ENTRY, "--no-input");

        assertAll(
                            () -> assertTrue(outcome.rendered().contains(sentence), outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains(key), outcome.rendered()));
    }

    @ParameterizedTest(name = "a {0} answered with {1}")
    @CsvSource({"PLAN,READY", "PLAN,SOURCES", "PLAN,EPIC_COMMITTED", "EPIC,COMMITTED", "EPIC,READY"})
    @DisplayName("an answer to create in any other state is told as not understood, never as a start")
    void anyOtherStateIsNoStart(EntryKind entryKind, StartState answered) throws Exception {
        var id = lowerLetters();
        var ready = refused(entryKind, id, null);
        var other = state(entry(entryKind, answered, id), null, List.of());

        var outcome = run((request, response) -> response.json(200,
                                                (CREATE_TARGET.equals(request.target()) ? other : ready).toJson()),
                            null, entryKind.wireValue(), "add", "--project", project(), "--entry", ENTRY, "--no-input");

        assertAll(
                            () -> assertEquals(1, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains(NOT_UNDERSTOOD), outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains("has started"), outcome.rendered()));
    }

    @Test
    @DisplayName("an adoption the runtime refuses ends a run that may not ask with 1, not with a missing choice")
    void refusedAdoptionUnderNoInput() throws Exception {
        var epic = lowerLetters();
        var offered = new EntryResource(ENTRY, EntryKind.EPIC, "project", StartState.EPIC_ADOPT, null, null, List.of(),
                            List.of(SourceKindOffer.available(SourceKind.DESCRIPTION)), false, false,
                            "start.chat.waits", null, List.of(new AdoptableEpic(epic, lowerLetters())), null);

        var outcome = run((request, response) -> {
            if (request.target().startsWith(ENTRY_TARGET + "/links/")) {
                response.json(409, "{\"error\":\"conflict\"}");
            } else {
                response.json(200, state(offered, null, List.of()).toJson());
            }
        }, null, "epic", "add", "--project", project(), "--entry", ENTRY, "--adopt", epic, "--no-input");

        assertAll(
                            () -> assertEquals(1, outcome.code(), outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains("Needs a choice"), outcome.rendered()));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"EPIC_READY", "EPIC_SOURCES", "EPIC_ADOPT"})
    @DisplayName("an answer to an adoption that is no end of one is not understood and creates nothing")
    void anyOtherAnswerToAnAdoptionCreatesNothing(StartState answered) throws Exception {
        var epic = lowerLetters();
        var offered = new EntryResource(ENTRY, EntryKind.EPIC, "project", StartState.EPIC_ADOPT, null, null, List.of(),
                            List.of(SourceKindOffer.available(SourceKind.DESCRIPTION)), false, false,
                            "start.chat.waits", null, List.of(new AdoptableEpic(epic, lowerLetters())), null);
        var ready = answered == StartState.EPIC_READY ? refused(EntryKind.EPIC, epic, null).ready() : null;
        var other = state(entry(EntryKind.EPIC, answered, epic), ready, List.of());
        var started = state(entry(EntryKind.EPIC, StartState.EPIC_COMMITTED, epic), null, List.of());
        var acts = new CopyOnWriteArrayList<String>();

        var outcome = run((request, response) -> {
            var acted = request.target().startsWith(ENTRY_TARGET + "/links/");
            if (acted) {
                acts.add(request.target().substring((ENTRY_TARGET + "/links/").length()));
            }
            if (acts.size() > 1) {
                // A client that goes on acting on the answer is stopped here, so that the test ends.
                response.json(200, started.toJson());
                return;
            }
            response.json(200, (acted ? other : state(offered, null, List.of())).toJson());
        }, null, "epic", "add", "--project", project(), "--entry", ENTRY, "--adopt", epic, "--no-input");

        assertAll(
                            () -> assertEquals(1, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains(NOT_UNDERSTOOD), outcome.rendered()),
                            () -> assertEquals(List.of("adopt:" + epic), acts));
    }

    @ParameterizedTest(name = "{0} in {1}")
    @CsvSource({"answered to create, state_id", "answered to the opening, state_id",
                        "answered to create, state", "answered to the opening, state"})
    @DisplayName("a state this client does not know is told as not understood, never as a start and never as a crash")
    void unknownStateIsNoStart(String when, String member) throws Exception {
        var id = lowerLetters();
        var ready = refused(EntryKind.PLAN, id, null).toJson();
        var unknown = state(entry(EntryKind.PLAN, StartState.COMMITTED, id), null, List.of()).toJson()
                            .replace("\"" + member + "\":\"start.committed\"",
                                                "\"" + member + "\":\"start." + lowerLetters() + "\"");
        var opening = when.endsWith("create") ? ready : unknown;

        var outcome = run((request, response) -> response.json(200,
                                                CREATE_TARGET.equals(request.target()) ? unknown : opening),
                            null, "plan", "add", "--project", project(), "--entry", ENTRY, "--no-input");

        assertAll(
                            () -> assertEquals(1, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains(NOT_UNDERSTOOD), outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains("has started"), outcome.rendered()));
    }

    @ParameterizedTest(name = "in {0} the reason {1} reads \"{2}\"")
    @CsvSource(delimiter = '|', textBlock = """
                        en_US.UTF-8 | role_undefined   | Chat is not available yet: the role the chat goes to does not exist or is invalid; check the roles in the setup
                        en_US.UTF-8 | role_unqualified | Chat is not available yet: no configuration of the role the chat goes to qualifies yet; qualify one in the setup
                        en_US.UTF-8 | no_planning_role | Chat is not available yet: this start has no planning role to chat with
                        en_US.UTF-8 | tool_set_advisory | Chat is not available yet: the platform confines no job, and the harness of the role the chat goes to takes its read-only tool set as advice only, so a chat could write
                        en_US.UTF-8 | start.chat.waits | Chat is not available yet: available once a source is stored and every source from outside the machine is screened
                        de_DE.UTF-8 | role_undefined   | Chat ist noch nicht verfügbar: die Rolle, an die der Chat geht, gibt es nicht oder sie ist ungültig; prüfe die Rollen in der Einrichtung
                        de_DE.UTF-8 | role_unqualified | Chat ist noch nicht verfügbar: noch keine Konfiguration der Rolle, an die der Chat geht, ist qualifiziert; qualifiziere eine in der Einrichtung
                        de_DE.UTF-8 | no_planning_role | Chat ist noch nicht verfügbar: dieser Start hat keine planende Rolle für einen Chat
                        de_DE.UTF-8 | tool_set_advisory | Chat ist noch nicht verfügbar: die Plattform sperrt keinen Job ein, und das Harness der Rolle, an die der Chat geht, nimmt seinen nur lesenden Werkzeugsatz nur als Empfehlung, sodass ein Chat schreiben könnte
                        """)
    @DisplayName("a closed reason of the disabled chat is said in a sentence of the interface language (PLAN-24 D8)")
    void chatReasonIsSaidInWords(String lang, String code, String sentence) throws Exception {
        var sources = state(entry(EntryKind.PLAN, code, List.of(described())), null, List.of());
        var leave = lang.startsWith("de") ? "v" : "q";
        var chat = lang.startsWith("de") ? "t" : "h";

        var outcome = run(lang, (request, response) -> response.json(200, sources.toJson()), chat + "\n" + leave + "\n",
                            "plan", "add", "--project", project(), "--entry", ENTRY);

        assertAll(
                            () -> assertTrue(outcome.rendered().contains(sentence), outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains(": " + code), outcome.rendered()));
    }

    @Test
    @DisplayName("a reason this client does not know is answered with a neutral sentence, never with the raw code")
    void unknownChatReasonIsNeverPrintedRaw() throws Exception {
        var code = "zq_" + Generators.letterStrings(8, 12).next();
        var sources = state(entry(EntryKind.PLAN, code, List.of(described())), null, List.of());

        var outcome = run((request, response) -> response.json(200, sources.toJson()), "h\nq\n",
                            "plan", "add", "--project", project(), "--entry", ENTRY);

        assertAll(
                            () -> assertTrue(outcome.rendered().contains("Chat is not available yet: the runtime names a "
                                                + "reason this version does not know"), outcome.rendered()),
                            () -> assertFalse(outcome.rendered().contains(code), outcome.rendered()));
    }

    @Test
    @DisplayName("the sources of a plan without a source offer back, and the key follows the entry's link (PLAN-24 D8)")
    void backIsOfferedAndFollowedWhereTheEntryCarriesIt() throws Exception {
        var sources = state(entry(EntryKind.PLAN, "start.chat.waits", List.of()), null, List.of());
        var followed = new ArrayList<String>();

        var outcome = run((request, response) -> {
            if ("POST".equals(request.method())) {
                followed.add(request.target());
            }
            response.json(200, sources.toJson());
        }, "b\nq\n", "plan", "add", "--project", project(), "--entry", ENTRY);

        assertAll(
                            () -> assertTrue(outcome.rendered().contains("b) back"), outcome.rendered()),
                            () -> assertEquals(List.of(ENTRY_TARGET + "/links/back"), followed, outcome.rendered()));
    }

    @ParameterizedTest(name = "an entry of kind {0} with {1} stored source(s)")
    @CsvSource({"PLAN,1", "EPIC,0", "EPIC,1"})
    @DisplayName("back is neither offered nor taken where the entry's links do not carry it")
    void backIsAbsentWhereTheEntryDoesNotCarryIt(EntryKind entryKind, int stored) throws Exception {
        var sources = state(entry(entryKind, "start.chat.waits", stored == 0 ? List.of() : List.of(described())),
                            null, List.of());
        var followed = new ArrayList<String>();

        var outcome = run((request, response) -> {
            if ("POST".equals(request.method())) {
                followed.add(request.target());
            }
            response.json(200, sources.toJson());
        }, "b\nq\n", entryKind == EntryKind.EPIC ? "epic" : "plan", "add", "--project", project(), "--entry", ENTRY);

        assertAll(
                            () -> assertFalse(outcome.rendered().contains("b) back"), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("b is not offered here"), outcome.rendered()),
                            () -> assertEquals(List.of(), followed, outcome.rendered()));
    }

    @Test
    @DisplayName("the lesson list is read for the project the resumed entry belongs to, not for the one the call names")
    void lessonsComeFromTheEntrysProject() throws Exception {
        var owner = "own" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var lessonEntry = new EntryResource(ENTRY, EntryKind.PLAN, owner, StartState.SOURCES, null, null, List.of(),
                            List.of(SourceKindOffer.available(SourceKind.LESSON)), false, false, "start.chat.waits",
                            null, List.of(), null);
        var sources = state(lessonEntry, null, List.of());
        var read = new ArrayList<String>();

        var outcome = run((request, response) -> {
            if (request.target().endsWith("/sources/lessons")) {
                read.add(request.target());
                response.json(200, "{\"lessons\":[]}");
            } else {
                response.json(200, sources.toJson());
            }
        }, "l\nq\n", "plan", "add", "--project", project(), "--entry", ENTRY);

        assertEquals(List.of("/api/v1/projects/" + owner + "/sources/lessons"), read, outcome.rendered());
    }

    @Test
    @DisplayName("the local changes are previewed for the project the resumed entry belongs to")
    void previewComesFromTheEntrysProject() throws Exception {
        var owner = "own" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var sources = state(new EntryResource(ENTRY, EntryKind.PLAN, owner, StartState.SOURCES, null, null, List.of(),
                            List.of(SourceKindOffer.available(SourceKind.LOCAL_CHANGES)), false, false,
                            "start.chat.waits", null, List.of(), null), null, List.of());
        var read = new ArrayList<String>();

        var outcome = run((request, response) -> {
            if (request.target().endsWith(PREVIEW)) {
                read.add(request.target());
                response.json(200, preview());
            } else {
                response.json(200, sources.toJson());
            }
        }, "c\nn\nq\n", "plan", "add", "--project", project(), "--entry", ENTRY);

        assertAll(
                            () -> assertEquals(List.of("/api/v1/projects/" + owner + PREVIEW), read, outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("Local changes of " + owner + " against "),
                                                outcome.rendered()));
    }

    @Test
    @DisplayName("--local-changes on an entry that is ready prints the preview before it adds them")
    void readyEntryPrintsThePreview() throws Exception {
        var ready = state(changesOffered(StartState.READY), null, List.of());
        var asked = new ArrayList<String>();

        var outcome = run((request, response) -> {
            asked.add(request.target());
            response.json(200, request.target().endsWith(PREVIEW) ? preview() : ready.toJson());
        }, "q\n", "plan", "add", "--project", project(), "--entry", ENTRY, "--local-changes");

        var preview = asked.stream().filter(target -> target.endsWith(PREVIEW)).findFirst().orElse("");
        var added = asked.stream().filter(target -> target.endsWith("/links/add_local_changes")).findFirst().orElse("");
        assertAll(
                            () -> assertTrue(asked.contains(preview), asked + outcome.rendered()),
                            () -> assertTrue(asked.indexOf(preview) < asked.indexOf(added), asked.toString()),
                            () -> assertTrue(outcome.rendered().contains("Local changes of "), outcome.rendered()));
    }

    @Test
    @DisplayName("a preview that cannot be understood does not stop --local-changes: the runtime decides about the source")
    void brokenPreviewStillAddsTheChanges() throws Exception {
        var sources = state(changesOffered(StartState.SOURCES), null, List.of());
        var asked = new ArrayList<String>();

        var outcome = run((request, response) -> {
            asked.add(request.target());
            response.json(200, request.target().endsWith(PREVIEW) ? "[" : sources.toJson());
        }, "q\n", "plan", "add", "--project", project(), "--entry", ENTRY, "--local-changes");

        assertTrue(asked.stream().anyMatch(target -> target.endsWith("/links/add_local_changes")),
                            asked + outcome.rendered());
    }

    private static final String PREVIEW = "/sources/local-changes/preview";

    private static EntryResource changesOffered(StartState state) {
        return new EntryResource(ENTRY, EntryKind.PLAN, "project", state, null, null, List.of(described()),
                            List.of(SourceKindOffer.available(SourceKind.LOCAL_CHANGES)), true, false,
                            "start.chat.waits", null, List.of(), null);
    }

    private static String preview() {
        return new LocalChangesPreview(LocalChangesPreview.STATUS_PREVIEWED, "p-1", Generators.letterStrings(4, 8).next(),
                            List.of(new ChangedFile(Generators.letterStrings(4, 8).next(), 1, 0, false, true)),
                            "landing.main", true, true, null).toJson();
    }

    /**
     * The runtime of an entry at its ready step that refuses the first creation, because the id is
     * taken, and creates under the free id after it.
     */
    private static FakeRuntimeServer.Handler refusingOnce(EntryKind entryKind, String proposed, String taken,
                        List<Map<String, Object>> creations) {
        var free = taken + "-2";
        var ready = refused(entryKind, proposed, null);
        var refused = refused(entryKind, free, CommitRefusal.idTaken(taken, free));
        var committed = state(entry(entryKind, StartState.committedOf(entryKind), free), null, List.of());
        return (request, response) -> {
            if (!CREATE_TARGET.equals(request.target())) {
                response.json(200, ready.toJson());
                return;
            }
            creations.add(JsonTree.asObject(JsonTree.parse(request.bodyText())));
            response.json(200, (creations.size() == 1 ? refused : committed).toJson());
        };
    }

    private static StartStateResource refused(EntryKind entryKind, String id, @Nullable CommitRefusal refusal) {
        var ready = new StartReadyResource(null, id, true, false, null, List.of(), null, false, null, null, null, null);
        var readyState = StartState.fromWire(entryKind.epic() ? "start-epic.ready" : "start.ready");
        var state = StartStateResource.of(entry(entryKind, readyState, id), ready, null, null, List.of());
        return refusal == null ? state : state.withCommitRefused(refusal);
    }

    private static EntryResource entry(EntryKind entryKind, StartState state, String id) {
        return new EntryResource(ENTRY, entryKind, "project", state, null, id, List.of(described()),
                            List.of(SourceKindOffer.available(SourceKind.DESCRIPTION)), true, false,
                            "start.chat.waits", null, List.of(), null);
    }

    private static String lowerLetters() {
        return Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
    }

    private static String project() {
        return Generators.letterStrings(4, 12).next();
    }

    private static SourceResource unscreened(@Nullable SourceFailure cause) {
        return new SourceResource("src-1", SourceKind.ISSUE, ISSUE, null, SourceState.UNSCREENED,
                            SourceTrust.UNTRUSTED, ScreeningVerdict.UNSCREENED, cause, List.of(), null, null, List.of(),
                            null);
    }

    private static SourceResource described() {
        return SourceResource.local("src-1", SourceKind.DESCRIPTION, Generators.letterStrings(4, 12).next());
    }

    private static EntryResource entry(StartState state, @Nullable String planId, List<SourceResource> sources) {
        return new EntryResource(ENTRY, EntryKind.PLAN, "project", state, null, planId, sources,
                            List.of(SourceKindOffer.available(SourceKind.DESCRIPTION)), false, false,
                            "start.chat.waits", null, List.of(), null);
    }

    private static EntryResource entry(EntryKind entryKind, String chatReason, List<SourceResource> sources) {
        return new EntryResource(ENTRY, entryKind, "project", StartState.SOURCES, null, null, sources,
                            List.of(SourceKindOffer.available(SourceKind.DESCRIPTION)), !sources.isEmpty(), false,
                            chatReason, null, List.of(), null);
    }

    private static StartStateResource state(EntryResource entry, @Nullable StartReadyResource ready,
                        List<RecipeRef> recipes) {
        return StartStateResource.of(entry, ready, null, null, recipes);
    }

    private static StartTestSupport.Outcome run(FakeRuntimeServer.Handler handler, @Nullable String input,
                        String... args)
                        throws Exception {
        return run("en_US.UTF-8", handler, input, args);
    }

    private static StartTestSupport.Outcome run(String lang, FakeRuntimeServer.Handler handler,
                        @Nullable String input, String... args)
                        throws Exception {
        try (var fixture = RuntimeFixture.create(); var driver = TerminalTestDriver.create()) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start(handler);
            var environment = new HashMap<>(fixture.environment());
            environment.put("LANG", lang);
            environment.put("USER", "operator");
            driver.project(environment, fixture.base().getParent());
            if (input != null) {
                driver.type(input);
            }
            driver.endOfInput();
            var code = TranscriptVerbRunner.run(driver.context(), driver.writer(), driver.writer(), args);
            return new StartTestSupport.Outcome(code, driver.render());
        }
    }
}
