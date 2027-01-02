/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.message;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.planmarshall.api.process.JobOutcome;
import de.planmarshall.api.process.JobStatus;
import de.planmarshall.api.process.OffTrackAction;
import de.planmarshall.api.process.OffTrackSignal;
import de.planmarshall.api.process.PruneReason;
import de.planmarshall.api.process.TaskOutcome;
import de.planmarshall.api.process.TaskStatus;

@DisplayName("PlanViewCatalogueTest")
class PlanViewCatalogueTest {

    @Test
    @DisplayName("should load plan_view and epic_view areas in English and German with identical key sets")
    void shouldLoadPlanAndEpicViewAreas() {
        var planEn = MessageCatalogue.getMessages("en", "plan_view");
        var planDe = MessageCatalogue.getMessages("de", "plan_view");

        assertFalse(planEn.isEmpty(), "English plan_view messages must not be empty");
        assertFalse(planDe.isEmpty(), "German plan_view messages must not be empty");
        assertEquals(new TreeSet<>(planEn.keySet()), new TreeSet<>(planDe.keySet()),
                "Keys in English and German plan_view message packs must match exactly");

        var epicEn = MessageCatalogue.getMessages("en", "epic_view");
        var epicDe = MessageCatalogue.getMessages("de", "epic_view");

        assertFalse(epicEn.isEmpty(), "English epic_view messages must not be empty");
        assertFalse(epicDe.isEmpty(), "German epic_view messages must not be empty");
        assertEquals(new TreeSet<>(epicEn.keySet()), new TreeSet<>(epicDe.keySet()),
                "Keys in English and German epic_view message packs must match exactly");
    }

    @Test
    @DisplayName("the changes area carries its texts verbatim in English and German")
    void shouldCarryTheChangesTextsVerbatim() {
        var en = MessageCatalogue.getMessages("en", "plan_view");
        var de = MessageCatalogue.getMessages("de", "plan_view");

        // The catalogue is the source of the texts (ADR 002), so the contract expectation is stated
        // here as a literal rather than read from a design document at run time.
        assertAll(
                () -> assertEquals("changes \u00b7 at {head} \u00b7 {size}", en.get("plan.changes.title")),
                () -> assertEquals("\u00c4nderungen \u00b7 bei {head} \u00b7 {size}", de.get("plan.changes.title")),
                () -> assertEquals("unplanned", en.get("plan.changes.unplanned")),
                () -> assertEquals("ungeplant", de.get("plan.changes.unplanned")),
                () -> assertEquals("binary", en.get("plan.changes.binary")),
                () -> assertEquals("bin\u00e4r", de.get("plan.changes.binary")),
                () -> assertEquals("{lines, plural, one {# more line not shown} other {# more lines not shown}}",
                        en.get("plan.changes.truncated")),
                () -> assertEquals("{lines, plural, one {# weitere Zeile nicht gezeigt} "
                        + "other {# weitere Zeilen nicht gezeigt}}", de.get("plan.changes.truncated")),
                () -> assertEquals("No changes captured yet", en.get("plan.changes.not_captured")),
                () -> assertEquals("Noch keine \u00c4nderungen erfasst", de.get("plan.changes.not_captured")),
                () -> assertEquals("The changes are no longer in the repository",
                        en.get("plan.changes.unavailable")),
                () -> assertEquals("Die \u00c4nderungen sind nicht mehr im Repository",
                        de.get("plan.changes.unavailable")),
                () -> assertEquals("No such file in the plan's changes: {path}",
                        en.get("plan.changes.file_not_found")),
                () -> assertEquals("Keine solche Datei in den \u00c4nderungen des Plans: {path}",
                        de.get("plan.changes.file_not_found")),
                () -> assertEquals("{files, plural, one {# more file not shown} "
                        + "other {# more files not shown}}", en.get("plan.changes.list_truncated")),
                () -> assertEquals("{files, plural, one {# weitere Datei nicht gezeigt} "
                        + "other {# weitere Dateien nicht gezeigt}}", de.get("plan.changes.list_truncated")));
    }

    @Test
    @DisplayName("should say the choice of a commit, its row and a commit a rebase replaced, in both languages")
    void shouldSayTheChangesByCommit() {
        var en = MessageCatalogue.getMessages("en", "plan_view");
        var de = MessageCatalogue.getMessages("de", "plan_view");

        assertAll(
                () -> assertEquals("All changes", en.get("plan.changes.commit.all")),
                () -> assertEquals("Alle \u00c4nderungen", de.get("plan.changes.commit.all")),
                () -> assertEquals("{title} \u00b7 {deliverable} \u00b7 {size}", en.get("plan.changes.commit.row")),
                () -> assertEquals("{title} \u00b7 {deliverable} \u00b7 {size}", de.get("plan.changes.commit.row")),
                () -> assertEquals("The commit {sha} is no longer in the plan's changes; showing all changes",
                        en.get("plan.changes.commit.gone")),
                () -> assertEquals("Der Commit {sha} ist nicht mehr in den \u00c4nderungen des Plans; "
                        + "alle \u00c4nderungen werden gezeigt", de.get("plan.changes.commit.gone")));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            plan.node.state.waiting     | waits for you                                | wartet auf dich
            plan.node.state.planned     | not reached                                  | nicht erreicht
            plan.node.state.not_taken   | not needed                                   | nicht gebraucht
            plan.node.state.running_run | run 7                                        | Lauf 7
            plan.node.run               | 2 runs                                       | 2 L\u00e4ufe
            plan.route.names            | init, refine and plan                        | init, refine und plan
            plan.route.again            | runs again after this                        | l\u00e4uft danach wieder
            plan.route.steps_done       | 2 steps done, the longest self-review 11 min | 2 Schritte fertig, am l\u00e4ngsten self-review 11 min
            plan.route.steps_open       | 2 steps not reached, many run only when something is found | 2 Schritte nicht erreicht, viele laufen nur, wenn etwas gefunden wird
            plan.route.tasks_done       | 2 tasks done                                 | 2 Aufgaben fertig
            plan.route.tasks_more       | 2 more tasks                                 | 2 weitere Aufgaben
            plan.route.all_steps        | All steps, in the order of the process       | Alle Schritte, in der Reihenfolge des Prozesses
            plan.route.word.here        | here                                         | hier
            plan.route.word.waits       | waits                                        | wartet
            plan.route.word.to_do       | to do                                        | offen
            plan.route.word.to_come     | to come                                      | kommt noch
            """)
    @DisplayName("should say the words of the route in both languages")
    void shouldSayTheWordsOfTheRoute(String key, String english, String german) {
        var values = Map.<String, Object>of("run", 7, "count", 2, "name", "self-review", "duration", "11 min",
                "landing", "yes", "first", "init, refine", "last", "plan");

        assertAll(
                () -> assertEquals(english, MessageCatalogue.format("en", key, values)),
                () -> assertEquals(german, MessageCatalogue.format("de", key, values)));
    }

    @Test
    @DisplayName("should contain the area's literal key set in the English pack")
    void shouldContainAllSpecificationKeys() {
        var en = MessageCatalogue.getMessages("en", "plan_view");

        String[] requiredKeys = {
                "plan.view.title",
                "plan.node.state.done",
                "plan.node.state.done_times",
                "plan.node.state.running",
                "plan.node.state.running_run",
                "plan.node.state.waiting",
                "plan.node.state.failed",
                "plan.node.state.planned",
                "plan.node.state.not_taken",
                "plan.node.state.not_in_plan",
                "plan.node.kind.phase",
                "plan.node.kind.tasks",
                "plan.node.kind.waits",
                "plan.node.select",
                "plan.node.narrative",
                "plan.node.child_tasks",
                "plan.node.child_nodes",
                "plan.node.waits_for",
                "plan.node.prune_reason",
                "plan.node.attempt",
                "plan.node.no_activity",
                "plan.node.has_activity",
                "plan.node.no_activity_link",
                "plan.node.run",
                "plan.not_in_plan.group",
                "plan.not_in_plan.reason",
                "plan.leaf.task",
                "plan.leaf.job",
                "plan.leaf.fired",
                "plan.leaf.entered",
                "plan.path.jump",
                "plan.view.changed",
                "plan.view.ended",
                "plan.view.state",
                "plan.view.holds",
                "plan.leaf.job_waits_slot",
                "plan.view.tokens",
                "plan.view.tokens_none",
                "plan.view.tokens_detail",
                "plan.activity.title",
                "plan.activity.kind.text",
                "plan.activity.kind.tool_call",
                "plan.activity.kind.tool_failed",
                "plan.activity.kind.file_changed",
                "plan.activity.kind.link",
                "plan.activity.kind.question",
                "plan.activity.kind.answer_ack",
                "plan.activity.kind.signal",
                "plan.activity.kind.egress",
                "plan.activity.kind.attempt_end",
                "plan.activity.kind.unknown",
                "plan.activity.text_cut",
                "plan.activity.signal",
                "plan.activity.egress",
                "plan.activity.attempt_end",
                "plan.activity.model_differs",
                "plan.activity.server_only",
                "plan.activity.gap",
                "plan.activity.off_track",
                "plan.activity.select_item",
                "plan.change.size"
        };

        for (String key : requiredKeys) {
            assertTrue(en.containsKey(key), "Key '" + key + "' must exist in plan_view.en.properties");
            assertNotNull(en.get(key), "Value for '" + key + "' must not be null");
            assertFalse(en.get(key).isBlank(), "Value for '" + key + "' must not be blank");
        }
    }

    @Test
    @DisplayName("should assert every closed list enum value has a key in both English and German packs")
    void shouldHaveKeysForEveryEnumValue() {
        for (var prune : PruneReason.values()) {
            var key = "plan.prune." + prune.value();
            assertTrue(MessageCatalogue.hasKey("en", key), "Missing English key for prune reason: " + key);
            assertTrue(MessageCatalogue.hasKey("de", key), "Missing German key for prune reason: " + key);
        }

        for (var status : JobStatus.values()) {
            var key = "plan.job.status." + status.value();
            assertTrue(MessageCatalogue.hasKey("en", key), "Missing English key for job status: " + key);
            assertTrue(MessageCatalogue.hasKey("de", key), "Missing German key for job status: " + key);
        }

        for (var outcome : JobOutcome.values()) {
            var key = "plan.job.outcome." + outcome.value();
            assertTrue(MessageCatalogue.hasKey("en", key), "Missing English key for job outcome: " + key);
            assertTrue(MessageCatalogue.hasKey("de", key), "Missing German key for job outcome: " + key);
        }

        for (var status : TaskStatus.values()) {
            var key = "plan.task.status." + status.value();
            assertTrue(MessageCatalogue.hasKey("en", key), "Missing English key for task status: " + key);
            assertTrue(MessageCatalogue.hasKey("de", key), "Missing German key for task status: " + key);
        }

        for (var outcome : TaskOutcome.values()) {
            var key = "plan.task.outcome." + outcome.value();
            assertTrue(MessageCatalogue.hasKey("en", key), "Missing English key for task outcome: " + key);
            assertTrue(MessageCatalogue.hasKey("de", key), "Missing German key for task outcome: " + key);
        }

        for (var signal : OffTrackSignal.values()) {
            var key = "plan.signal." + signal.value();
            assertTrue(MessageCatalogue.hasKey("en", key), "Missing English key for signal: " + key);
            assertTrue(MessageCatalogue.hasKey("de", key), "Missing German key for signal: " + key);
        }

        for (var action : OffTrackAction.values()) {
            var key = "plan.signal.action." + action.value();
            assertTrue(MessageCatalogue.hasKey("en", key), "Missing English key for action: " + key);
            assertTrue(MessageCatalogue.hasKey("de", key), "Missing German key for action: " + key);
        }
    }

    @Test
    @DisplayName("retires the old signal keys and carries failing_again, edit_churn and agent_started in both locales")
    void signalKeysReflectClosedSetOfFive() {
        var retired = List.of(
                "state.signal.over_size", "state.signal.outside_footprint",
                "plan.signal.over_size", "plan.signal.outside_footprint");
        var added = List.of("failing_again", "edit_churn", "agent_started");
        for (var locale : MessageCatalogue.SUPPORTED_LOCALES) {
            var common = MessageCatalogue.getMessages(locale, "common");
            var planView = MessageCatalogue.getMessages(locale, "plan_view");
            var all = MessageCatalogue.getMessages(locale, "all");
            for (var key : retired) {
                assertFalse(all.containsKey(key), "Retired key must be absent in " + locale + ": " + key);
            }
            for (var signal : added) {
                var stateKey = "state.signal." + signal;
                var planKey = "plan.signal." + signal;
                assertTrue(common.containsKey(stateKey), "Missing " + stateKey + " in " + locale);
                assertFalse(common.get(stateKey).isBlank(), "Blank " + stateKey + " in " + locale);
                assertTrue(planView.containsKey(planKey), "Missing " + planKey + " in " + locale);
                assertFalse(planView.get(planKey).isBlank(), "Blank " + planKey + " in " + locale);
            }
        }
    }

    @Test
    @DisplayName("should carry an action word for the six relations of an activity link, and for no other")
    void shouldCarryTheSixLinkRelations() {
        var prefix = "plan.activity.link.";
        for (var locale : MessageCatalogue.SUPPORTED_LOCALES) {
            var relations = new TreeSet<String>();
            for (var key : MessageCatalogue.getMessages(locale, "plan_view").keySet()) {
                if (key.startsWith(prefix)) {
                    relations.add(key.substring(prefix.length()));
                }
            }

            assertEquals(new TreeSet<>(List.of("ack", "submit", "ask", "consult", "yield", "infeasible")),
                    relations, "The link relations with a word in " + locale);
        }
        assertAll(
                () -> assertEquals("acknowledges", MessageCatalogue.format("en", prefix + "ack", Map.of())),
                () -> assertEquals("submits", MessageCatalogue.format("en", prefix + "submit", Map.of())),
                () -> assertEquals("asks", MessageCatalogue.format("en", prefix + "ask", Map.of())),
                () -> assertEquals("consults", MessageCatalogue.format("en", prefix + "consult", Map.of())),
                () -> assertEquals("yields", MessageCatalogue.format("en", prefix + "yield", Map.of())),
                () -> assertEquals("reports infeasible",
                        MessageCatalogue.format("en", prefix + "infeasible", Map.of())),
                () -> assertEquals("best\u00e4tigt", MessageCatalogue.format("de", prefix + "ack", Map.of())),
                () -> assertEquals("\u00fcbergibt", MessageCatalogue.format("de", prefix + "submit", Map.of())),
                () -> assertEquals("fragt", MessageCatalogue.format("de", prefix + "ask", Map.of())),
                () -> assertEquals("konsultiert", MessageCatalogue.format("de", prefix + "consult", Map.of())),
                () -> assertEquals("gibt ab", MessageCatalogue.format("de", prefix + "yield", Map.of())),
                () -> assertEquals("meldet undurchf\u00fchrbar",
                        MessageCatalogue.format("de", prefix + "infeasible", Map.of())));
    }

    @Test
    @DisplayName("should format parameterized plan and epic messages")
    void shouldFormatParameterizedMessages() {
        var offTrackEn = MessageCatalogue.format("en", "plan.activity.off_track", Map.of(
                "signal", "repeating",
                "value", 5,
                "threshold", 5,
                "action", "shown"
        ));
        assertEquals("off track: repeating (5 of 5): shown", offTrackEn);

        var offTrackDe = MessageCatalogue.format("de", "plan.activity.off_track", Map.of(
                "signal", "wiederholend",
                "value", 5,
                "threshold", 5,
                "action", "angezeigt"
        ));
        assertEquals("vom Weg ab: wiederholend (5 von 5): angezeigt", offTrackDe);

        var epicTitle = MessageCatalogue.format("en", "epic.view.title", Map.of("epic", "relay-hardening"));
        assertEquals("relay-hardening", epicTitle);
    }

    @Test
    @DisplayName("should format the size of a plan's change in both languages")
    void shouldFormatTheChangeSize() {
        assertTrue(MessageCatalogue.hasKey("en", "plan.change.size"), "Missing English key plan.change.size");
        assertTrue(MessageCatalogue.hasKey("de", "plan.change.size"), "Missing German key plan.change.size");

        var measured = Map.<String, Object>of("files", 12, "insertions", 340, "deletions", 27, "unplanned", 2);
        assertEquals("12 files \u00b7 +340 \u221227 \u00b7 2 unplanned",
                MessageCatalogue.format("en", "plan.change.size", measured));
        assertEquals("12 Dateien \u00b7 +340 \u221227 \u00b7 2 ungeplant",
                MessageCatalogue.format("de", "plan.change.size", measured));

        // Plural forms of the file count, in both languages.
        var oneFile = Map.<String, Object>of("files", 1, "insertions", 3, "deletions", 0, "unplanned", 1);
        assertEquals("1 file \u00b7 +3 \u22120 \u00b7 1 unplanned",
                MessageCatalogue.format("en", "plan.change.size", oneFile));
        assertEquals("1 Datei \u00b7 +3 \u22120 \u00b7 1 ungeplant",
                MessageCatalogue.format("de", "plan.change.size", oneFile));

        // A zero count of unplanned changes leaves the part out, in both languages.
        var noneUnplanned = Map.<String, Object>of("files", 2, "insertions", 8, "deletions", 1, "unplanned", 0);
        assertEquals("2 files \u00b7 +8 \u22121", MessageCatalogue.format("en", "plan.change.size", noneUnplanned));
        assertEquals("2 Dateien \u00b7 +8 \u22121", MessageCatalogue.format("de", "plan.change.size", noneUnplanned));
    }
}
