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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.config.ConfigOrigin;
import de.planmarshall.api.start.AdoptionFailureReason;
import de.planmarshall.api.start.CommitRefusal;
import de.planmarshall.api.start.CommitRefusalReason;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.EntryOpenRequest;
import de.planmarshall.api.start.RecipePlanId;
import de.planmarshall.api.start.ScreeningVerdict;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceKindOffer;
import de.planmarshall.api.start.SourceState;
import de.planmarshall.api.start.SourceTrust;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.mock.scenario.RouteDefinition;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.StateDefinition;

@DisplayName("StartRegistry")
@EnableGeneratorController
class StartRegistryTest {

    private static final String BASE_STATE = "running_work.active";
    private static final String START_STATE = "start.state";

    @Test
    @DisplayName("seeds the entry and the recipes from the start state merged over the base state")
    void seedsFromTheStateFixture() {
        var projectId = Generators.letterStrings(3, 8).next().toLowerCase();
        var entryId = "ent-" + Generators.letterStrings(4, 10).next().toLowerCase();
        var recipeKey = "recipe-" + Generators.letterStrings(3, 8).next().toLowerCase();
        var seeded = new StartRegistry(_ -> {
        });
        seeded.init(scenario(
                Map.of("start", Map.of("recipes", List.of(Map.of("key", recipeKey, "name", recipeKey)))),
                Map.of("start", Map.of("project_id", projectId, "kind", "plan", "state", "start.sources",
                        "entry_id", entryId, "sources", List.of()))), START_STATE);

        var entry = seeded.find(entryId);
        assertNotNull(entry);
        assertEquals(projectId, entry.entry().projectId());
        assertEquals(1, seeded.recipes(projectId).size());
        assertEquals(recipeKey, seeded.recipes(projectId).getFirst().key());
    }

    @ParameterizedTest(name = "{1} of a {0}: {2}")
    @CsvSource({"plan, start.committed, create", "plan, start.committed, abandon",
            "epic, start-epic.committed, create", "epic, start-epic.committed, abandon"})
    @DisplayName("an entry a fixture seeds as committed offers no act and stays")
    void seededCommittedEntryOffersNoAct(String kind, String state, String act) {
        var entryId = seedEntry(Map.of("kind", kind, "state", state));

        var refused = assertThrows(StartRegistry.ActRefused.class, () -> registry.act(entryId, act, Map.of()));

        var kept = registry.find(entryId);
        assertNotNull(kept);
        assertAll(
                () -> assertEquals("act_not_available", refused.error()),
                () -> assertEquals(state, kept.entry().state().wireValue()));
    }

    @Test
    @DisplayName("falls back to the GET /api/v1/recipes route when the state names no recipe")
    void seedsRecipesFromTheRoute() {
        var projectId = Generators.letterStrings(3, 8).next().toLowerCase();
        var entryId = "ent-" + Generators.letterStrings(4, 10).next().toLowerCase();
        var recipeKey = "recipe-" + Generators.letterStrings(3, 8).next().toLowerCase();
        var seeded = new StartRegistry(_ -> {
        });
        seeded.init(scenario(Map.of(),
                Map.of("start", Map.of("project_id", projectId, "kind", "plan", "state", "start.sources",
                        "entry_id", entryId)),
                Map.of("GET /api/v1/recipes", RouteDefinition.of(Map.of("recipes",
                        List.of(Map.of("key", recipeKey, "name", recipeKey)))))), START_STATE);

        assertNotNull(seeded.find(entryId));
        assertEquals(recipeKey, seeded.recipes(projectId).getFirst().key());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = SourceKind.class, names = {"ISSUE", "PULL_REQUEST", "LESSON", "LOCAL_CHANGES"})
    @DisplayName("adds a source the state scripts no outcome for as the kind's default source")
    void addsTheDefaultSource(SourceKind kind) throws Exception {
        var entryId = seedPlanEntry();

        var added = registry.act(entryId, "add_" + kind.wireValue(), Map.of());

        assertNotNull(added);
        var sources = added.entry().sources();
        assertEquals(1, sources.size());
        assertEquals(kind, sources.getFirst().kind());
        assertFalse(sources.getFirst().reference().isBlank(), "the default source names what it brings in");
    }

    @Test
    @DisplayName("refuses a source kind no start carries with act_not_available")
    void refusesAnUnknownSourceKind() {
        var entryId = seedPlanEntry();
        var unknownKind = Generators.letterStrings(4, 10).next().toLowerCase();

        var refused = assertThrows(StartRegistry.ActRefused.class,
                () -> registry.act(entryId, "add_" + unknownKind, Map.of()));

        assertEquals("act_not_available", refused.error());
        assertTrue(registry.find(entryId).entry().sources().isEmpty(), "a refused add adds nothing");
    }

    @Test
    @DisplayName("asks how documents are brought in, then moves them as the operator chooses")
    void documentsModeAskedThenMoved() throws Exception {
        var entryId = seedPlanEntry();

        var asked = registry.act(entryId, "pick", Map.of());
        assertNotNull(asked);
        assertEquals(SourceState.CHECKING, asked.entry().sources().getFirst().state());

        var moved = registry.act(entryId, "documents_mode:move", Map.of());

        assertNotNull(moved);
        assertEquals(SourceState.MOVED, moved.entry().sources().getFirst().state());
    }

    @Test
    @DisplayName("refuses a documents mode that is neither copy nor move with invalid_arguments")
    void refusesAnUnknownDocumentsMode() throws Exception {
        var entryId = seedPlanEntry();
        registry.act(entryId, "pick", Map.of());
        var unknownMode = Generators.letterStrings(4, 10).next().toLowerCase();

        var refused = assertThrows(StartRegistry.ActRefused.class,
                () -> registry.act(entryId, "documents_mode:" + unknownMode, Map.of()));

        assertEquals("invalid_arguments", refused.error());
        assertEquals(SourceState.CHECKING, registry.find(entryId).entry().sources().getFirst().state(),
                "a refused mode leaves the document waiting for the operator's choice");
    }

    @Test
    @DisplayName("documents picked with by_others are third_party, without it trusted, with the same paths and state")
    void pickedDocumentsCarryTheMark() throws Exception {
        var path = Generators.nonBlankStrings().next();
        var entryId = seedPlanEntry();
        registry.act(entryId, "pick", Map.of("paths", List.of(path), "by_others", true));
        var marked = registry.act(entryId, "documents_mode:copy", Map.of()).entry().sources().getFirst();

        var unmarkedEntry = seedPlanEntry();
        registry.act(unmarkedEntry, "pick", Map.of("paths", List.of(path)));
        var unmarked = registry.act(unmarkedEntry, "documents_mode:copy", Map.of()).entry().sources().getFirst();

        assertAll(
                () -> assertEquals(SourceKind.DOCUMENTS, marked.kind()),
                () -> assertEquals(path, marked.reference()),
                () -> assertEquals("third_party", marked.trust().wireValue()),
                () -> assertEquals("trusted", unmarked.trust().wireValue()),
                () -> assertEquals(marked.reference(), unmarked.reference(),
                        "the marked and the unmarked pick carry the same paths"),
                () -> assertEquals(marked.state(), unmarked.state(),
                        "the marked and the unmarked pick carry the same state"));
    }

    @Test
    @DisplayName("a scripted documents outcome still carries the mark of documents written by others")
    void scriptedOutcomeCarriesTheMark() throws Exception {
        var path = Generators.nonBlankStrings().next();
        var entryId = seedEntry(Map.of("sources", List.of(), "add_outcomes",
                Map.of("documents", Map.of("source_id", "src-docs-1", "kind", "documents",
                        "reference", path, "state", "copied", "trust", "trusted"))));

        var marked = registry.act(entryId, "pick",
                Map.of("paths", List.of(path), "by_others", true)).entry().sources().getFirst();

        assertEquals("third_party", marked.trust().wireValue());
    }

    @Test
    @DisplayName("a repeated pick is refused as not offered and leaves the first document alone")
    void repeatedPickIsRefused() throws Exception {
        var path = Generators.nonBlankStrings().next();
        var entryId = seedPlanEntry();
        registry.act(entryId, "pick", Map.of("paths", List.of(path)));

        var refused = assertThrows(StartRegistry.ActRefused.class,
                () -> registry.act(entryId, "pick", Map.of("paths", List.of(path))));

        assertEquals("act_not_available", refused.error());
        assertEquals(1, registry.find(entryId).entry().sources().size(),
                "the second pick adds no duplicate source");
    }

    @Nested
    @DisplayName("Adopting an epic from elsewhere")
    class Adopting {

        @Test
        @DisplayName("adopts an offered epic: the start ends created and broadcasts scope.started")
        void adoptsTheEpic() throws Exception {
            var epicId = lowerLetters();
            var title = lowerLetters();
            var entryId = seedEpicEntry(epicId, title, null);

            var adopted = registry.act(entryId, "adopt:" + epicId, Map.of());

            assertNotNull(adopted);
            assertEquals(StartState.EPIC_COMMITTED, adopted.entry().state());
            assertEquals(epicId, adopted.entry().planId());
            assertEquals(title, adopted.entry().title());
            assertEquals(1, events.size());
            assertEquals("scope.started", events.getFirst().name());
            assertEquals("epic", events.getFirst().data().get("kind"));
            assertEquals(epicId, events.getFirst().data().get("id"));
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(AdoptionFailureReason.class)
        @DisplayName("a ledger that cannot be adopted answers the start in start-epic.adopt-failed with its cause")
        void showsTheFailedAdoption(AdoptionFailureReason reason) throws Exception {
            var epicId = lowerLetters();
            var file = lowerLetters() + ".json";
            var entryId = seedEpicEntry(epicId, lowerLetters(),
                    Map.of("epic_id", epicId, "reason", reason.wireValue(), "file", file));

            var failed = registry.act(entryId, "adopt:" + epicId, Map.of());

            assertNotNull(failed, "a failed adoption is the start's state, not a refused act");
            assertEquals(StartState.EPIC_ADOPT_FAILED, failed.entry().state());
            assertNotNull(failed.adoptionFailure());
            assertEquals(epicId, failed.adoptionFailure().epicId());
            assertEquals(reason, failed.adoptionFailure().reason());
            assertTrue(events.isEmpty(), "nothing is created, so no epic.started is broadcast");
        }

        @Test
        @DisplayName("Try again after a failed adoption offers the adoptable epics anew")
        void triesAgain() throws Exception {
            var epicId = lowerLetters();
            var entryId = seedEpicEntry(epicId, lowerLetters(),
                    Map.of("epic_id", epicId, "reason", AdoptionFailureReason.LEDGER_TERMINAL.wireValue()));
            registry.act(entryId, "adopt:" + epicId, Map.of());

            var again = registry.act(entryId, "retry", Map.of());

            assertNotNull(again);
            assertEquals(StartState.EPIC_ADOPT, again.entry().state());
            assertNull(again.adoptionFailure());
        }

        @Test
        @DisplayName("Back after a failed adoption offers the adoptable epics without the failure's cause")
        void goesBackFromTheFailedAdoption() throws Exception {
            var epicId = lowerLetters();
            var entryId = seedEpicEntry(epicId, lowerLetters(),
                    Map.of("epic_id", epicId, "reason", AdoptionFailureReason.LEDGER_INVALID.wireValue()));
            registry.act(entryId, "adopt:" + epicId, Map.of());

            var back = registry.act(entryId, "back", Map.of());

            assertNotNull(back);
            assertEquals(StartState.EPIC_ADOPT, back.entry().state());
            assertNull(back.entry().adoptionFailure(), "the entry no longer carries the failed adoption");
            assertNull(back.adoptionFailure());
            assertEquals(epicId, back.entry().adoptableEpics().getFirst().epicId());
        }

        @Test
        @DisplayName("refuses to adopt an epic the ledger does not offer with act_not_available")
        void refusesAnEpicNotOffered() {
            var entryId = seedEpicEntry(lowerLetters(), lowerLetters(), null);
            var other = lowerLetters() + "-other";

            var refused = assertThrows(StartRegistry.ActRefused.class,
                    () -> registry.act(entryId, "adopt:" + other, Map.of()));

            assertEquals("act_not_available", refused.error());
        }

        @Test
        @DisplayName("an epic that started offers no further adoption")
        void refusesAdoptionOnceStarted() throws Exception {
            var epicId = lowerLetters();
            var entryId = seedEpicEntry(epicId, lowerLetters(), null);
            registry.act(entryId, "adopt:" + epicId, Map.of());

            var refused = assertThrows(StartRegistry.ActRefused.class,
                    () -> registry.act(entryId, "adopt:" + epicId, Map.of()));

            assertEquals("act_not_available", refused.error());
            assertEquals(1, events.size(), "the epic started once");
        }

        @Test
        @DisplayName("Start a new epic leaves the adoption for the list of sources")
        void startsANewEpicInstead() throws Exception {
            var entryId = seedEpicEntry(lowerLetters(), lowerLetters(), null);

            var fresh = registry.act(entryId, "new", Map.of());

            assertNotNull(fresh);
            assertEquals(StartState.EPIC_SOURCES, fresh.entry().state());
            assertTrue(fresh.entry().adoptableEpics().isEmpty());
        }
    }

    @Nested
    @DisplayName("Opening an entry")
    class Opening {

        @Test
        @DisplayName("opens nothing in a project the runtime does not know")
        void unknownProject() {
            seedProject(lowerLetters(), Map.of());

            assertNull(registry.open(lowerLetters() + "-unknown", EntryOpenRequest.of(EntryKind.PLAN)));
        }

        @Test
        @DisplayName("a plan from sources first chooses between sources and a recipe")
        void planChoosesFirst() {
            var projectId = lowerLetters();
            seedProject(projectId, Map.of());

            var opened = registry.open(projectId, EntryOpenRequest.of(EntryKind.PLAN));

            assertNotNull(opened);
            assertEquals(StartState.CHOOSE, opened.entry().state());
            assertEquals(projectId, opened.entry().projectId());
        }

        @Test
        @DisplayName("a plan opened with a recipe goes to its sources with the recipe and no chat")
        void planWithRecipe() {
            var projectId = lowerLetters();
            var recipeKey = "recipe-" + lowerLetters();
            seedProject(projectId, Map.of("recipes", List.of(Map.of("key", recipeKey, "name", recipeKey))));

            var opened = registry.open(projectId,
                    new EntryOpenRequest(EntryKind.PLAN, null, null, recipeKey, null));

            assertNotNull(opened);
            assertEquals(StartState.SOURCES, opened.entry().state());
            assertNotNull(opened.entry().recipe());
            assertEquals(recipeKey, opened.entry().recipe().key());
            assertFalse(opened.entry().chatAvailable(), "a recipe's start offers no chat");
        }

        @Test
        @DisplayName("an epic opens on the adoption where the ledger holds epics of elsewhere")
        void epicWithAdoptableEpics() {
            var projectId = lowerLetters();
            var epicId = lowerLetters();
            seedProject(projectId, Map.of("adoptable_epics", List.of(Map.of("epic_id", epicId, "title", epicId))));

            var opened = registry.open(projectId, EntryOpenRequest.of(EntryKind.EPIC));

            assertNotNull(opened);
            assertEquals(StartState.EPIC_ADOPT, opened.entry().state());
            assertEquals(epicId, opened.entry().adoptableEpics().getFirst().epicId());
        }

        @Test
        @DisplayName("an epic opens on its sources where no epic waits for adoption")
        void epicWithoutAdoptableEpics() {
            var projectId = lowerLetters();
            seedProject(projectId, Map.of());

            var opened = registry.open(projectId, EntryOpenRequest.of(EntryKind.EPIC));

            assertNotNull(opened);
            assertEquals("start-epic.sources", opened.operator().stateId());
        }
    }

    @Nested
    @DisplayName("Creating the work")
    class Creating {

        @Test
        @DisplayName("proposes a recipe's plan another id a recipe's plan can have when its id was taken")
        void proposesAnotherRecipePlanId() throws Exception {
            var recipeKey = "tidy-" + lowerLetters();
            var entryId = seedEntry(Map.of("state", "start.ready", "recipe_key", recipeKey,
                    "recipes", List.of(Map.of("key", recipeKey, "name", recipeKey)),
                    "create_refusal", Map.of("reason", "plan_id_taken")));
            var taken = registry.find(entryId).entry().planId();

            var refused = registry.act(entryId, "create", Map.of());

            assertNotNull(refused);
            var free = refused.entry().planId();
            assertAll(
                    () -> assertEquals(CommitRefusal.idTaken(taken, free), refused.commitRefused()),
                    () -> assertNotEquals(taken, free),
                    () -> assertTrue(RecipePlanId.isRecipePlanId(taken), taken),
                    () -> assertTrue(RecipePlanId.isRecipePlanId(free), free));
        }

        @Test
        @DisplayName("creates the plan under the id the operator set and broadcasts scope.started")
        void createsUnderTheOperatorsId() throws Exception {
            var entryId = seedPlanEntry();
            registry.act(entryId, "add_description", Map.of("text", lowerLetters()));
            var planId = lowerLetters();

            var created = registry.act(entryId, "create", Map.of("plan_slug", "  " + planId + " "));

            assertNotNull(created);
            assertEquals("start.committed", created.operator().stateId());
            assertEquals(List.of(), created.operator().links(), "a committed entry offers no act");
            assertEquals(planId, created.entry().planId());
            assertEquals("scope.started", events.getLast().name());
            assertEquals("plan", events.getLast().data().get("kind"));
            assertEquals(planId, events.getLast().data().get("id"));
        }

        @Test
        @DisplayName("derives the id from the title where the operator set none")
        void derivesTheIdFromTheTitle() throws Exception {
            var entryId = seedPlanEntry();
            var first = lowerLetters();
            var second = lowerLetters();
            registry.act(entryId, "add_description", Map.of("text", lowerLetters()));

            var created = registry.act(entryId, "create",
                    Map.of("title", first + " " + second, "plan_slug", " "));

            assertNotNull(created);
            assertEquals(first + " " + second, created.entry().title());
            assertEquals(first + "-" + second, created.entry().planId());
        }

        @Test
        @DisplayName("creates an epic and broadcasts scope.started")
        void createsAnEpic() throws Exception {
            var entryId = seedEpicEntry(null, null, null);
            registry.act(entryId, "add_description", Map.of("text", lowerLetters()));
            var epicId = lowerLetters();

            var created = registry.act(entryId, "create", Map.of("epic_slug", epicId));

            assertNotNull(created);
            assertEquals("start-epic.committed", created.operator().stateId());
            assertEquals(epicId, created.entry().planId());
            assertEquals("scope.started", events.getLast().name());
            assertEquals("epic", events.getLast().data().get("kind"));
            assertEquals(epicId, events.getLast().data().get("id"));
        }

        @ParameterizedTest(name = "of a {0}")
        @CsvSource({"plan,plan_slug,start.ready,start.committed",
                "epic,epic_slug,start-epic.ready,start-epic.committed"})
        @DisplayName("refuses a creation once when the state says so, and creates under the free id after it")
        void refusesACreationTheStateSays(String kind, String argument, String ready, String committed)
                throws Exception {
            var taken = lowerLetters();
            var entryId = seedEntry(Map.of("kind", kind, "state", "start.ready", "title", lowerLetters(),
                    "create_refusal", Map.of("reason", "plan_id_taken")));
            var before = events.size();

            var refused = registry.act(entryId, "create", Map.of(argument, taken));

            assertNotNull(refused);
            assertEquals(ready, refused.operator().stateId());
            assertEquals(CommitRefusal.idTaken(taken, taken + "-2"), refused.commitRefused());
            assertEquals(taken + "-2", refused.ready().planId(), "the ready step proposes the free id");
            assertEquals(before, events.size(), "a refused creation starts nothing");

            var created = registry.act(entryId, "create", Map.of());

            assertNotNull(created);
            assertEquals(committed, created.operator().stateId());
            assertEquals(taken + "-2", created.entry().planId());
        }

        @ParameterizedTest(name = "of a {0}")
        @CsvSource({"plan,plan_slug", "epic,epic_slug"})
        @DisplayName("derives the id from a title changed after a taken id, never from the title before")
        void derivesTheIdFromTheTitleChangedAfterARefusal(String kind, String argument) throws Exception {
            var taken = lowerLetters();
            var first = lowerLetters();
            var second = lowerLetters();
            var entryId = seedEntry(Map.of("kind", kind, "state", "start.ready", "title", lowerLetters(),
                    "create_refusal", Map.of("reason", "plan_id_taken")));
            registry.act(entryId, "create", Map.of("title", lowerLetters(), argument, taken));

            var created = registry.act(entryId, "create", Map.of("title", first + " " + second));

            assertNotNull(created);
            assertEquals(first + " " + second, created.entry().title());
            assertEquals(first + "-" + second, created.entry().planId(),
                    "the free id belonged to the title that was refused");
        }

        @Test
        @DisplayName("keeps the free id of a refusal for the title it was refused under")
        void keepsTheFreeIdForTheSameTitle() throws Exception {
            var taken = lowerLetters();
            var title = lowerLetters() + " " + lowerLetters();
            var entryId = seedEntry(Map.of("kind", "plan", "state", "start.ready", "title", lowerLetters(),
                    "create_refusal", Map.of("reason", "plan_id_taken")));
            var refused = registry.act(entryId, "create", Map.of("title", title, "plan_slug", taken));

            var created = registry.act(entryId, "create", Map.of("title", " " + title + " "));

            assertNotNull(refused);
            assertNotNull(created);
            assertEquals(taken + "-2", refused.ready().planId());
            assertEquals(taken + "-2", created.entry().planId(), "the free id shown is the one the work gets");
        }

        @Test
        @DisplayName("a refusal for another reason keeps no typed id: the next creation without one follows the title")
        void refusalForAnotherReasonKeepsNoTypedId() throws Exception {
            var id = lowerLetters();
            var first = lowerLetters();
            var second = lowerLetters();
            var title = first + " " + second;
            var entryId = seedEntry(Map.of("kind", "plan", "state", "start.ready", "title", lowerLetters(),
                    "create_refusal", Map.of("reason", "config_dirty")));

            var refused = registry.act(entryId, "create", Map.of("title", title, "plan_slug", id));
            var created = registry.act(entryId, "create", Map.of("title", title));

            assertNotNull(refused);
            assertNotNull(created);
            assertEquals(CommitRefusal.of(CommitRefusalReason.CONFIG_DIRTY, Map.of()), refused.commitRefused());
            assertEquals(first + "-" + second, refused.ready().planId(),
                    "the step proposes the id of the title, and the client sends a typed one again itself");
            assertEquals(first + "-" + second, created.entry().planId());
        }

        @Test
        @DisplayName("any later act drops the cause of a refusal")
        void laterActDropsTheCause() throws Exception {
            var entryId = seedEntry(Map.of("kind", "plan", "state", "start.ready", "title", lowerLetters(),
                    "create_refusal", Map.of("reason", "config_dirty")));

            var refused = registry.act(entryId, "create", Map.of());

            assertNotNull(refused);
            assertNotNull(refused.commitRefused());
            assertNull(registry.act(entryId, "back", Map.of()).commitRefused());
        }
    }

    @Nested
    @DisplayName("An epic's entry seeded in a state by its own name")
    class EpicStates {

        @Test
        @DisplayName("start-epic.ready serves the ready step, and Back leads to its sources")
        void seededReady() throws Exception {
            var entryId = seedEntry(Map.of("kind", "epic", "state", "start-epic.ready", "title", lowerLetters(),
                    "sources", List.of(Map.of("source_id", "src-" + lowerLetters(), "kind", "description",
                            "state", "stored", "reference", lowerLetters()))));

            var ready = registry.find(entryId);
            var back = registry.act(entryId, "back", Map.of());

            assertNotNull(back);
            assertAll(
                    () -> assertEquals(StartState.EPIC_READY, ready.entry().state()),
                    () -> assertNotNull(ready.ready(), "the ready step carries what it creates"),
                    () -> assertEquals(StartState.EPIC_SOURCES, back.entry().state()));
        }

        @Test
        @DisplayName("start-epic.sources takes Continue to the ready step")
        void seededSources() throws Exception {
            var entryId = seedEntry(Map.of("kind", "epic", "state", "start-epic.sources", "title", lowerLetters(),
                    "sources", List.of(Map.of("source_id", "src-" + lowerLetters(), "kind", "description",
                            "state", "stored", "reference", lowerLetters()))));

            var ready = registry.act(entryId, StartStateResource.LINK_START, Map.of());
            var back = registry.act(entryId, "back", Map.of());

            assertNotNull(ready);
            assertNotNull(back);
            assertEquals(StartState.EPIC_READY, ready.entry().state());
            assertEquals(StartState.EPIC_SOURCES, back.entry().state());
        }

        @Test
        @DisplayName("start-epic.refused serves why the gate refused")
        void seededRefused() {
            var entryId = seedEntry(Map.of("kind", "epic", "state", "start-epic.refused"));

            var refused = registry.find(entryId);

            assertEquals(StartState.EPIC_REFUSED, refused.entry().state());
            assertNotNull(refused.refusal(), "the refusal is said");
        }
    }

    @Nested
    @DisplayName("An epic's ready step")
    class EpicReady {

        @Test
        @DisplayName("shows the project's values in force as the state names them")
        void showsTheProjectsValues() {
            var scope = Generators.integers(2, 9).next();
            var overlap = Generators.integers(1, 20).next();
            var entryId = seedEntry(Map.of("kind", "epic", "state", "start.ready", "title", lowerLetters(),
                    "epic_auto_start", false, "epic_auto_start_origin", ConfigOrigin.PROJECT.wire(),
                    "parallelization_scope", scope, "overlap_max_files", overlap));

            var ready = registry.find(entryId).ready();

            assertNotNull(ready);
            assertEquals(Boolean.FALSE, ready.epicAutoStart());
            assertEquals(ConfigOrigin.PROJECT, ready.epicAutoStartOrigin());
            assertEquals(scope, ready.parallelizationScope());
            assertEquals(overlap, ready.overlapMaxFiles());
        }

        @Test
        @DisplayName("falls back to the machine's defaults for values out of their range")
        void fallsBackToTheDefaults() {
            var entryId = seedEntry(Map.of("kind", "epic", "state", "start.ready", "title", lowerLetters(),
                    "epic_auto_start_origin", "origin-" + lowerLetters(),
                    "parallelization_scope", 0, "overlap_max_files", -1));

            var ready = registry.find(entryId).ready();

            assertNotNull(ready);
            assertEquals(Boolean.TRUE, ready.epicAutoStart(), "epic.auto_start defaults to on");
            assertEquals(ConfigOrigin.MACHINE, ready.epicAutoStartOrigin());
            assertEquals(1, ready.parallelizationScope(), "a scope below one is the machine default 1");
            assertEquals(0, ready.overlapMaxFiles(), "a negative overlap is the default 0");
        }
    }

    @Nested
    @DisplayName("Trying a failed source again")
    class Retrying {

        @Test
        @DisplayName("Try again on a rate-limited issue fetches and screens it")
        void retriesARateLimitedIssue() throws Exception {
            var sourceId = "src-" + lowerLetters();
            var entryId = seedPlanEntryWith(List.of(Map.of("source_id", sourceId, "kind", "issue",
                    "state", "failed", "failure", Map.of("cause", "rate_limited", "forge", "Codeberg"))));

            var retried = registry.act(entryId, "retry:" + sourceId, Map.of());

            assertNotNull(retried);
            var source = retried.entry().sources().getFirst();
            assertEquals(SourceState.STORED, source.state());
            assertEquals(SourceTrust.TRUSTED, source.trust());
            assertEquals(ScreeningVerdict.CLEAN, source.verdict());
            assertNull(source.failure());
        }

        @Test
        @DisplayName("local changes that are gone offer no Try again")
        void refusesANonRetryableFailure() {
            var sourceId = "src-" + lowerLetters();
            var entryId = seedPlanEntryWith(List.of(Map.of("source_id", sourceId, "kind", "local_changes",
                    "state", "failed", "failure", Map.of("cause", "no_local_changes"))));

            var refused = assertThrows(StartRegistry.ActRefused.class,
                    () -> registry.act(entryId, "retry:" + sourceId, Map.of()));

            assertEquals("act_not_available", refused.error());
            assertEquals(SourceState.FAILED, registry.find(entryId).entry().sources().getFirst().state());
        }

        @ParameterizedTest(name = "{0} after {1}")
        @CsvSource({"lesson, lesson_store_damaged, STORED", "documents, not_readable, COPIED"})
        @DisplayName("Try again on a source of this machine stores it in the state of its kind")
        void retriesALocalSource(String kind, String cause, SourceState expected) throws Exception {
            var sourceId = "src-" + lowerLetters();
            var entryId = seedPlanEntryWith(List.of(Map.of("source_id", sourceId, "kind", kind,
                    "state", "failed", "failure", Map.of("cause", cause))));

            var retried = registry.act(entryId, "retry:" + sourceId, Map.of());

            assertNotNull(retried);
            var source = retried.entry().sources().getFirst();
            assertEquals(expected, source.state(), "only documents are copied; a lesson is stored");
            assertNull(source.failure());
            assertNull(source.verdict(), "a source of this machine is never screened");
        }

        @Test
        @DisplayName("refuses Try again for a source the entry does not hold")
        void refusesAnUnknownSource() {
            var entryId = seedPlanEntry();

            var refused = assertThrows(StartRegistry.ActRefused.class,
                    () -> registry.act(entryId, "retry:src-" + lowerLetters(), Map.of()));

            assertEquals("act_not_available", refused.error());
        }
    }

    @Nested
    @DisplayName("The chat about the request")
    class Chat {

        @Test
        @DisplayName("an entry the state scripts no chat for derives the chat from its sources")
        void derivedFromTheSources() {
            var waitingId = seedPlanEntry();
            var waiting = registry.find(waitingId).entry();
            var storedId = seedEntry(Map.of("sources", List.of(storedDescription())));
            var stored = registry.find(storedId).entry();

            assertFalse(waiting.chatAvailable());
            assertEquals("start.chat.waits", waiting.chatDisabledReason(), "no source is stored yet");
            assertTrue(stored.chatAvailable(), "a stored source of this machine opens the chat");
            assertNull(stored.chatDisabledReason());
        }

        private static Map<String, Object> storedDescription() {
            return Map.of("source_id", "src-" + lowerLetters(), "kind", "description", "state", "stored",
                    "reference", lowerLetters());
        }
    }

    @Nested
    @DisplayName("The kinds a plan is not offered")
    class RefusedKinds {

        @Test
        @DisplayName("names the landing, the missing local changes and the missing lessons as the reasons")
        void namesTheReasons() {
            var entryId = seedEntry(Map.of("landing", "landing.files", "lessons_available", false,
                    "local_changes", false));

            var offers = registry.find(entryId).entry().kindOffers();

            assertEquals(SourceKindOffer.REASON_LOCAL_CHANGES_LANDING, reasonOf(offers, SourceKind.LOCAL_CHANGES));
            assertEquals("start.sources.no_lessons", reasonOf(offers, SourceKind.LESSON));
        }

        @Test
        @DisplayName("names missing local changes where the landing commits")
        void namesMissingLocalChanges() {
            var entryId = seedEntry(Map.of("local_changes", false));

            var offers = registry.find(entryId).entry().kindOffers();

            assertEquals("start.sources.no_local_changes", reasonOf(offers, SourceKind.LOCAL_CHANGES));
        }

        @Test
        @DisplayName("an issue in the list leaves the lesson, the local changes and the pull request alone")
        void issueLeavesTheOthersAlone() throws Exception {
            var entryId = seedPlanEntry();

            var withIssue = registry.act(entryId, "add_issue", Map.of());

            assertNotNull(withIssue);
            var offers = withIssue.entry().kindOffers();
            assertEquals(SourceKindOffer.REASON_ALONE, reasonOf(offers, SourceKind.LESSON));
            assertEquals(SourceKindOffer.REASON_ALONE, reasonOf(offers, SourceKind.PULL_REQUEST));
            assertEquals(SourceKindOffer.REASON_ALONE, reasonOf(offers, SourceKind.LOCAL_CHANGES));
        }

        private static String reasonOf(List<SourceKindOffer> offers, SourceKind kind) {
            return offers.stream().filter(offer -> offer.kind() == kind).findFirst().orElseThrow().reasonKey();
        }
    }

    @Nested
    @DisplayName("Continue")
    class Continuing {

        @ParameterizedTest(name = "a {1} {0}")
        @CsvSource({"issue, flagged", "pull_request, flagged", "issue, unscreened", "pull_request, unscreened"})
        @DisplayName("waits until a flagged or an unscreened source is accepted")
        void waitsForTheAcceptance(String kind, String state) throws Exception {
            var sourceId = "src-" + lowerLetters();
            var entryId = seedPlanEntryWith(List.of(Map.of("source_id", sourceId, "kind", kind, "state", state,
                    "verdict", state, "trust", "untrusted", "reference", lowerLetters())));

            var open = registry.find(entryId).entry();
            var accepted = registry.act(entryId, "accept:" + sourceId, Map.of("reason", lowerLetters()));

            assertNotNull(accepted);
            assertAll(
                    () -> assertFalse(open.canContinue(), "a source whose verdict is open holds Continue back"),
                    () -> assertTrue(accepted.entry().canContinue(), "the accepted source is stored"));
        }

        @ParameterizedTest(name = "a {1} {0}")
        @CsvSource({"issue, flagged", "pull_request, flagged", "issue, unscreened", "pull_request, unscreened"})
        @DisplayName("waits while the disposition of a flagged or an unscreened source is not its acceptance")
        void waitsOnAnotherDisposition(String kind, String state) {
            var entryId = seedPlanEntryWith(List.of(Map.of("source_id", "src-" + lowerLetters(), "kind", kind,
                    "state", state, "verdict", state, "trust", "untrusted", "reference", lowerLetters(),
                    "disposition", "try_again")));

            var open = registry.find(entryId).entry();

            assertAll(
                    () -> assertTrue(open.sources().getFirst().blocksContinue(), "the contract's rule"),
                    () -> assertFalse(open.canContinue(), "only the acceptance lets the source pass"));
        }

        @Test
        @DisplayName("refuses the act while a flagged source is not accepted")
        void refusesTheActOnAnOpenVerdict() {
            var entryId = seedPlanEntryWith(List.of(Map.of("source_id", "src-" + lowerLetters(),
                    "kind", "pull_request", "state", "flagged", "verdict", "flagged", "trust", "untrusted",
                    "reference", lowerLetters())));

            var refused = assertThrows(StartRegistry.ActRefused.class,
                    () -> registry.act(entryId, StartStateResource.LINK_START, Map.of()));

            assertEquals("act_not_available", refused.error());
        }
    }

    @Nested
    @DisplayName("The title the ready step proposes")
    class ProposedTitle {

        @ParameterizedTest(name = "of a {0}")
        @ValueSource(strings = {"plan", "epic"})
        @DisplayName("comes from the first description, never from the name the entry was seeded with")
        void comesFromTheFirstDescription(String kind) {
            var described = lowerLetters();
            var entryId = seedEntry(Map.of("kind", kind, "state", "start.ready", "title", "name " + lowerLetters(),
                    "sources", List.of(source("issue", lowerLetters(), lowerLetters()),
                            source("description", described, null))));

            var ready = registry.find(entryId).ready();

            assertNotNull(ready);
            assertEquals(described, ready.title());
            assertEquals(described, ready.planId(), "the id is derived from the proposed title");
        }

        @Test
        @DisplayName("proposes the id the creation uses once the first source changed after a taken id")
        void followsTheFirstSourceAfterATakenId() throws Exception {
            var first = source("description", lowerLetters(), null);
            var second = lowerLetters();
            var taken = lowerLetters();
            var entryId = seedEntry(Map.of("state", "start.ready",
                    "sources", List.of(first, source("description", second, null)),
                    "create_refusal", Map.of("reason", "plan_id_taken")));
            var refused = registry.act(entryId, "create", Map.of("plan_slug", taken));

            var changed = registry.act(entryId, "remove:" + first.get("source_id"), Map.of());
            var created = registry.act(entryId, "create", Map.of());

            assertNotNull(refused);
            assertNotNull(changed);
            assertNotNull(created);
            assertEquals(taken + "-2", refused.ready().planId());
            assertEquals(second, changed.ready().title());
            assertEquals(second, changed.ready().planId(), "the free id belonged to the title before");
            assertEquals(second, created.entry().planId(), "the step showed the id the work gets");
        }

        @Test
        @DisplayName("comes from the first issue's title where no description is a source")
        void comesFromTheFirstIssue() {
            var issueTitle = lowerLetters();
            var entryId = seedEntry(Map.of("state", "start.ready", "title", "name " + lowerLetters(),
                    "sources", List.of(source("documents", lowerLetters(), null),
                            source("issue", lowerLetters(), issueTitle))));

            var ready = registry.find(entryId).ready();

            assertNotNull(ready);
            assertEquals(issueTitle, ready.title());
        }

        @Test
        @DisplayName("comes from the first lesson's title where neither a description nor an issue is a source")
        void comesFromTheFirstLesson() {
            var lessonTitle = lowerLetters();
            var entryId = seedEntry(Map.of("state", "start.ready", "title", "name " + lowerLetters(),
                    "sources", List.of(source("documents", lowerLetters(), null),
                            source("lesson", "les-" + lowerLetters(), lessonTitle))));

            var ready = registry.find(entryId).ready();

            assertNotNull(ready);
            assertEquals(lessonTitle, ready.title());
        }

        @Test
        @DisplayName("comes from the issue's title before a lesson's")
        void comesFromTheIssueBeforeALesson() {
            var issueTitle = lowerLetters();
            var entryId = seedEntry(Map.of("state", "start.ready", "title", "name " + lowerLetters(),
                    "sources", List.of(source("lesson", "les-" + lowerLetters(), lowerLetters()),
                            source("issue", lowerLetters(), issueTitle))));

            var ready = registry.find(entryId).ready();

            assertNotNull(ready);
            assertEquals(issueTitle, ready.title());
        }

        @Test
        @DisplayName("comes from the first document's name where neither a description nor an issue is a source")
        void comesFromTheFirstDocument() {
            var document = lowerLetters();
            var entryId = seedEntry(Map.of("state", "start.ready", "title", "name " + lowerLetters(),
                    "sources", List.of(source("documents", document, null))));

            var ready = registry.find(entryId).ready();

            assertNotNull(ready);
            assertEquals(document, ready.title());
        }

        @Test
        @DisplayName("comes from the first of several picked documents, also where its name holds a comma")
        void comesFromTheFirstOfSeveralDocuments() throws Exception {
            var first = lowerLetters() + ", " + lowerLetters() + ".adoc";
            var second = lowerLetters() + ".adoc";
            var entryId = seedPlanEntry();
            registry.act(entryId, "pick", Map.of("paths", List.of(first, second)));
            registry.act(entryId, "documents_mode:copy", Map.of());

            var ready = registry.act(entryId, "start", Map.of()).ready();

            assertNotNull(ready);
            assertEquals(first, ready.title());
        }

        @Test
        @DisplayName("stays proposed after a refused creation that typed none: another first source names the work")
        void staysProposedAfterARefusedCreation() throws Exception {
            var issueTitle = lowerLetters();
            var described = lowerLetters();
            var entryId = seedEntry(Map.of("sources", List.of(source("issue", lowerLetters(), issueTitle)),
                    "create_refusal", Map.of("reason", "config_dirty")));
            registry.act(entryId, "start", Map.of());

            var refused = registry.act(entryId, "create", Map.of());
            registry.act(entryId, "back", Map.of());
            registry.act(entryId, "add_description", Map.of("text", described));
            var ready = registry.act(entryId, "start", Map.of()).ready();

            assertNotNull(refused);
            assertNotNull(ready);
            assertAll(
                    () -> assertEquals(issueTitle, refused.ready().title(), "the refused step still proposes"),
                    () -> assertEquals(described, ready.title(),
                            "a title the ready step proposed is not the work's own after a refusal"),
                    () -> assertEquals(described, ready.planId(),
                            "the id nobody typed follows the proposed title"));
        }

        @Test
        @DisplayName("is none where no source gives one, and the work is then named by what the operator types")
        void isNoneForLocalChangesAlone() throws Exception {
            var typed = lowerLetters();
            var entryId = seedEntry(Map.of("state", "start.ready", "title", "name " + lowerLetters(),
                    "sources", List.of(source("local_changes", lowerLetters(), null))));

            var ready = registry.find(entryId).ready();
            var created = registry.act(entryId, "create", Map.of("title", typed));

            assertNotNull(ready);
            assertNotNull(created);
            assertNull(ready.title());
            assertEquals(typed, created.entry().title());
            assertEquals(typed, created.entry().planId());
        }

        private static Map<String, Object> source(String kind, String reference, @Nullable String title) {
            var source = new LinkedHashMap<String, Object>();
            source.put("source_id", "src-" + lowerLetters());
            source.put("kind", kind);
            source.put("state", "stored");
            source.put("reference", reference);
            if ("issue".equals(kind)) {
                // A stored source from outside the machine names the verdict of its screening.
                source.put("verdict", "clean");
                source.put("trust", "trusted");
            }
            if (title != null) {
                source.put("title", title);
            }
            return source;
        }
    }

    @Nested
    @DisplayName("The follow-up plan of ended work")
    class FollowUp {

        @Test
        @DisplayName("names the entry it opened")
        void namesTheOpenedEntry() {
            var projectId = lowerLetters();
            var subjectId = lowerLetters();
            seedProject(projectId, Map.of("ended_work",
                    List.of(Map.of("subject_id", subjectId, "subject_kind", "plan"))));

            var opened = registry.openFollowUp(subjectId, lowerLetters());

            assertEquals("ent-3f9a2c42", opened);
            var entry = registry.find("ent-3f9a2c42");
            assertNotNull(entry, "the named entry is the one that was opened");
            assertEquals(projectId, entry.entry().projectId());
        }

        @Test
        @DisplayName("names no entry where it opens none")
        void namesNoEntryForUnknownWork() {
            seedProject(lowerLetters(), Map.of());

            var opened = registry.openFollowUp(lowerLetters(), lowerLetters());

            assertNull(opened);
            assertNull(registry.find("ent-3f9a2c42"), "no entry was opened");
        }
    }

    @Test
    @DisplayName("answers nothing for an entry it does not hold")
    void unknownEntry() {
        seedPlanEntry();
        var unknown = "ent-" + lowerLetters() + "-unknown";

        assertAll(
                () -> assertNull(registry.find(unknown)),
                () -> assertNull(registry.act(unknown, "abandon", Map.of())));
    }

    /** The registry the act tests drive, seeded by {@link #seedPlanEntry()}. */
    private StartRegistry registry;

    /** The events the registry broadcast since it was seeded. */
    private final List<StartRegistry.StartEvent> events = new ArrayList<>();

    private static String lowerLetters() {
        return Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
    }

    /**
     * Seeds an epic's entry in the sources step.
     *
     * @param epicId  the adoptable epic, or {@code null} for none
     * @param title   its title
     * @param failure the scripted adoption failure, or {@code null}
     * @return the entry's id
     */
    private String seedEpicEntry(@Nullable String epicId, @Nullable String title,
            @Nullable Map<String, Object> failure) {
        var fixture = new LinkedHashMap<String, Object>();
        fixture.put("kind", "epic");
        fixture.put("sources", List.of());
        if (epicId != null) {
            fixture.put("adoptable_epics", List.of(Map.of("epic_id", epicId, "title", title)));
        }
        if (failure != null) {
            fixture.put("adoption_failure", failure);
        }
        return seedEntry(fixture);
    }

    private String seedPlanEntryWith(List<Map<String, Object>> sources) {
        return seedEntry(Map.of("sources", sources));
    }

    /**
     * Seeds an entry in the sources step; the fixture's members override the plan defaults.
     *
     * @param members the members of the start fixture
     * @return the entry's id
     */
    private String seedEntry(Map<String, Object> members) {
        var entryId = "ent-" + lowerLetters();
        var fixture = new LinkedHashMap<String, Object>();
        fixture.put("project_id", lowerLetters());
        fixture.put("kind", "plan");
        fixture.put("state", "start.sources");
        fixture.put("entry_id", entryId);
        fixture.putAll(members);
        seedRegistry(fixture);
        return entryId;
    }

    /**
     * Seeds a project that holds no entry.
     *
     * @param projectId the project
     * @param members   further members of the start fixture
     */
    private void seedProject(String projectId, Map<String, Object> members) {
        var fixture = new LinkedHashMap<String, Object>();
        fixture.put("project_id", projectId);
        fixture.putAll(members);
        seedRegistry(fixture);
    }

    private void seedRegistry(Map<String, Object> fixture) {
        events.clear();
        registry = new StartRegistry(events::add);
        registry.init(scenario(Map.of(), Map.of("start", fixture)), START_STATE);
    }

    /**
     * Seeds a plan's entry in the sources step with no source and no scripted add outcome.
     *
     * @return the entry's id
     */
    private String seedPlanEntry() {
        return seedEntry(Map.of("sources", List.of()));
    }

    private static Scenario scenario(Map<String, Object> baseFixture, Map<String, Object> startFixture) {
        return scenario(baseFixture, startFixture, Map.of());
    }

    private static Scenario scenario(Map<String, Object> baseFixture, Map<String, Object> startFixture,
            Map<String, RouteDefinition> routes) {
        var states = new LinkedHashMap<String, StateDefinition>();
        if (!baseFixture.isEmpty()) {
            states.put(BASE_STATE, state(BASE_STATE, baseFixture));
        }
        if (!startFixture.isEmpty()) {
            states.put(START_STATE, state(START_STATE, startFixture));
        }
        return new Scenario(1, "registry-test", "StartRegistry test", START_STATE, "CODE", routes,
                states);
    }

    private static StateDefinition state(String stateId, Map<String, Object> fixture) {
        var representation = new LinkedHashMap<String, Object>();
        representation.put("scope", Map.of("kind", "workspace", "project_id", "p"));
        representation.put("state", Map.of("state_id", stateId, "kind", "operator_wait"));
        representation.put("facts", Map.of("runtime", fixture));
        return new StateDefinition(representation, Map.of(), List.of(), null);
    }
}
