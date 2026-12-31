/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.overview;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;

/**
 * The contract of what waits and of finding work by name: the closed list of kinds, the page of the
 * list, the page of the matches, the machine's summary, the paths, and the catalogue keys.
 */
@EnableGeneratorController
@DisplayName("NeedsAndFindContractTest")
class NeedsAndFindContractTest {

    private static final WorkLocation CLIENTS = new WorkLocation("pm-mcp-clients", "pm-mcp-clients", null);
    private static final WorkLocation HARDENING = new WorkLocation("relay-hardening", "Relay Hardening", null);
    private static final WorkLocation FIX_RELAY = new WorkLocation("fix-relay", "Fix Relay Transport", null);

    @Nested
    @DisplayName("The closed list")
    class TheClosedList {

        @Test
        @DisplayName("joins credential and cleanup_due after setup, in the specification's order, then the fallback")
        void order() {
            assertEquals(List.of(
                    NeedsOperatorKind.DECISION,
                    NeedsOperatorKind.WAIVER,
                    NeedsOperatorKind.WAITS_FOR_YOU,
                    NeedsOperatorKind.STALLED,
                    NeedsOperatorKind.OVERDUE,
                    NeedsOperatorKind.CONDITION,
                    NeedsOperatorKind.INTEGRITY_HOLD,
                    NeedsOperatorKind.HELD,
                    NeedsOperatorKind.LANDING_FAILED,
                    NeedsOperatorKind.FINDINGS,
                    NeedsOperatorKind.SETUP,
                    NeedsOperatorKind.CREDENTIAL,
                    NeedsOperatorKind.CLEANUP_DUE,
                    NeedsOperatorKind.DISK_SHORT,
                    NeedsOperatorKind.KIT_REFUSED,
                    // The client's fallback for a kind this version does not know; no runtime serves it.
                    NeedsOperatorKind.OTHER), List.of(NeedsOperatorKind.values()));
        }

        @Test
        @DisplayName("keeps the list rendering when a runtime serves a kind it does not know")
        void unknownKindKeepsTheList() {
            assertEquals(NeedsOperatorKind.OTHER, NeedsOperatorKind.fromWireOrOther("a_later_kind"));
            assertNull(NeedsOperatorKind.fromValue("a_later_kind"), "the strict reader still refuses it");
        }

        @Test
        @DisplayName("parses both new kinds from their wire strings")
        void wireValues() {
            assertEquals(NeedsOperatorKind.CREDENTIAL, NeedsOperatorKind.parse("credential"));
            assertEquals(NeedsOperatorKind.CLEANUP_DUE, NeedsOperatorKind.parse("cleanup_due"));
        }

        @Test
        @DisplayName("reads the hold overdue as a kind of its own, never as the fallback")
        void overdueIsAKind() {
            var kind = NeedsOperatorKind.fromValue("overdue");

            assertNotNull(kind, "overdue is a kind of the specification's closed list");
            assertAll(
                    () -> assertEquals("overdue", kind.value()),
                    () -> assertEquals(kind, NeedsOperatorKind.fromWireOrOther("overdue")),
                    () -> assertEquals(NeedsOperatorKind.STALLED.ordinal() + 1, kind.ordinal(),
                            "overdue follows stalled, as the specification lists the holds")
            );
        }

        @Test
        @DisplayName("accepts the specification's spellings of the two waits after a decision")
        void specificationSpellings() {
            assertEquals(NeedsOperatorKind.WAIVER, NeedsOperatorKind.parse("waiver_request"));
            assertEquals(NeedsOperatorKind.WAITS_FOR_YOU, NeedsOperatorKind.parse("operator_wait"));
        }

        @Test
        @DisplayName("has a word in both languages for every kind")
        void catalogueWords() {
            for (var kind : NeedsOperatorKind.values()) {
                var key = "overview.needs." + kind.value();
                assertTrue(MessageCatalogue.hasKey("en", key), "Missing English key " + key);
                assertTrue(MessageCatalogue.hasKey("de", key), "Missing German key " + key);
            }
            assertEquals("credential", MessageCatalogue.format("en", "overview.needs.credential", Map.of()));
            assertEquals("Zugangsdaten", MessageCatalogue.format("de", "overview.needs.credential", Map.of()));
            assertEquals("cleanup due", MessageCatalogue.format("en", "overview.needs.cleanup_due", Map.of()));
            assertEquals("Aufräumen fällig", MessageCatalogue.format("de", "overview.needs.cleanup_due", Map.of()));
        }
    }

    @Nested
    @DisplayName("The list of what waits")
    class TheList {

        @Test
        @DisplayName("round-trips an item with its kind, link, place, since, and what it blocks")
        void itemRoundTrip() throws Exception {
            var item = new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/fix-relay",
                    CLIENTS, HARDENING, FIX_RELAY, Instant.parse("2026-10-16T15:05:00Z"), "plan");

            var again = NeedsOperatorItem.fromJson(item.toJson());

            assertEquals(item, again);
            var map = item.toMap();
            assertEquals("decision", map.get("kind"));
            assertEquals("plan", map.get("blocks"));
            assertEquals("relay-hardening", JsonTree.string(JsonTree.asObject(map.get("epic")), "id"));
        }

        @Test
        @DisplayName("leaves the place out where the item has none, and keeps what it blocks")
        void itemWithoutPlace() throws Exception {
            var item = new NeedsOperatorItem(NeedsOperatorKind.CREDENTIAL, "/api/v1/credentials/github",
                    null, null, null, null, "nothing");

            var map = item.toMap();
            assertFalse(map.containsKey("project"));
            assertFalse(map.containsKey("epic"));
            assertFalse(map.containsKey("plan"));
            assertFalse(map.containsKey("since"));
            assertEquals("nothing", map.get("blocks"));
            assertEquals(item, NeedsOperatorItem.fromJson(item.toJson()));
        }

        @Test
        @DisplayName("a short disk is named by the store or its projects, with its free space and the jobs that wait")
        void shortDisk() throws Exception {
            var disk = new DiskState(false, List.of(CLIENTS), Generators.longs(1, Long.MAX_VALUE).next(), true,
                    Generators.integers(0, 40).next());
            var item = new NeedsOperatorItem(NeedsOperatorKind.DISK_SHORT, "/api/v1/system", null, null, null, null,
                    "task", null, disk);

            var again = NeedsOperatorItem.fromJson(item.toJson());

            assertEquals(item, again);
            assertEquals(disk, again.disk());
            assertEquals(Set.of("machine_store", "projects", "free_bytes", "short", "jobs_waiting"),
                    JsonTree.asObject(item.toMap().get("disk")).keySet());
        }

        @Test
        @DisplayName("only a short disk carries a disk, and a runtime that names none still serves the row")
        void diskOfAnotherKind() throws Exception {
            var disk = new DiskState(true, List.of(), 1L, true, 0);

            assertNull(new NeedsOperatorItem(NeedsOperatorKind.CREDENTIAL, null, null, null, null, null, "nothing",
                    null, disk).disk());
            assertNull(NeedsOperatorItem.fromJson("{\"kind\":\"disk_short\",\"blocks\":\"task\"}").disk());
            assertThrows(JsonFormatException.class, () -> DiskState.fromMap(Map.of("short", true)),
                    "a disk without its free space says nothing");
        }

        @Test
        @DisplayName("round-trips every value of the one vocabulary, never absent")
        void blocksVocabularyRoundTrip() throws Exception {
            for (var value : List.of("plan", "epic", "setup", "entry", "task", "nothing")) {
                var item = new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/fix-relay/decisions/Q-007",
                        null, null, null, null, value);

                var again = NeedsOperatorItem.fromJson(item.toJson());

                assertEquals(value, again.blocks());
                assertEquals(value,
                        JsonTree.string(JsonTree.asObject(JsonTree.parse(item.toJson())), "blocks"));
            }
        }

        @Test
        @DisplayName("reads an item without blocks, and one with a blank blocks, as other, never as one that blocks nothing")
        void absentBlocksIsOther() {
            var link = "/api/v1/credentials/" + Generators.nonBlankStrings().next();
            var project = new WorkLocation(Generators.nonBlankStrings().next(), Generators.nonBlankStrings().next(),
                    null);

            var absent = new LinkedHashMap<String, Object>();
            absent.put("kind", NeedsOperatorKind.CREDENTIAL.value());
            absent.put("link", link);
            absent.put("project", project.toMap());

            var blank = new LinkedHashMap<String, Object>(absent);
            blank.put("blocks", " ".repeat(Generators.integers(1, 3).next()));

            assertAll(
                    () -> assertEquals(NeedsOperatorItem.BLOCKS_OTHER, NeedsOperatorItem.fromMap(absent).blocks()),
                    () -> assertEquals(NeedsOperatorItem.BLOCKS_OTHER, NeedsOperatorItem.fromMap(blank).blocks()));
        }

        @Test
        @DisplayName("reads a value outside the vocabulary as other, never as blocking nothing")
        void unknownBlocks() throws Exception {
            var map = new LinkedHashMap<String, Object>();
            map.put("kind", "credential");
            map.put("blocks", "project");

            assertEquals("other", NeedsOperatorItem.fromMap(map).blocks());
        }

        @Test
        @DisplayName("no longer carries the retired words of what an item blocks")
        void retiredBlockKeysAreAbsent() {
            for (var locale : List.of("en", "de")) {
                assertFalse(MessageCatalogue.hasKey(locale, "overview.needs.blocks"));
                assertFalse(MessageCatalogue.hasKey(locale, "overview.needs.blocks_nothing"));
            }
        }

        @Test
        @DisplayName("round-trips a page of items")
        void pageRoundTrip() throws Exception {
            var item = new NeedsOperatorItem(NeedsOperatorKind.CONDITION, "/api/v1/plans/relay-metrics",
                    CLIENTS, HARDENING, new WorkLocation("relay-metrics", "Relay metrics", null), null, "plan");
            var page = new NeedsOperatorPage(1, 2, false, true, 3, List.of(item));

            var again = NeedsOperatorPage.fromJson(page.toJson());

            assertEquals(page, again);
            assertEquals(1, JsonTree.integer(JsonTree.asObject(JsonTree.parse(page.toJson())), "page"));
            assertEquals(3, again.total(), "the total counts every page, not the rows served");
        }

        @Test
        @DisplayName("serves an empty page when nothing waits")
        void emptyPage() throws Exception {
            var page = new NeedsOperatorPage(1, 1, false, false, 0, List.of());

            assertEquals(page, NeedsOperatorPage.fromJson(page.toJson()));
            assertTrue(page.items().isEmpty());
        }
    }

    @Nested
    @DisplayName("Finding work by name")
    class Finding {

        @Test
        @DisplayName("round-trips a match of running work")
        void runningMatch() throws Exception {
            var match = new FindMatch(FindKind.PLAN, "fix-relay", "Fix Relay Transport",
                    CLIENTS, HARDENING, FIX_RELAY, false, null);

            var again = FindMatch.fromJson(match.toJson());

            assertEquals(match, again);
            assertFalse(again.ended());
            assertNull(again.outcome());
        }

        @Test
        @DisplayName("marks ended work with its outcome")
        void endedMatch() throws Exception {
            var match = new FindMatch(FindKind.PLAN, "fix-relay-v1", "fix-relay-v1",
                    CLIENTS, HARDENING, null, true, "merged");

            var map = match.toMap();
            assertEquals(Boolean.TRUE, map.get("ended"));
            assertEquals("merged", map.get("outcome"));
            assertTrue(FindMatch.fromJson(match.toJson()).ended());
        }

        @Test
        @DisplayName("round-trips a page of matches with the text that was searched")
        void pageRoundTrip() throws Exception {
            var page = new FindPage(1, 1, false, false, "relay",
                    List.of(new FindMatch(FindKind.EPIC, "relay-hardening", "Relay Hardening",
                            CLIENTS, HARDENING, null, false, null)));

            var again = FindPage.fromJson(page.toJson());

            assertEquals(page, again);
            assertEquals("relay", again.query());
        }

        @Test
        @DisplayName("names the five kinds of a match")
        void kinds() {
            assertEquals(List.of(FindKind.PROJECT, FindKind.EPIC, FindKind.PLAN, FindKind.DECISION, FindKind.REPORT),
                    List.of(FindKind.values()));
            for (var kind : FindKind.values()) {
                assertEquals(kind, FindKind.fromValue(kind.value()));
            }
        }
    }

    @Nested
    @DisplayName("The machine")
    class TheMachine {

        @Test
        @DisplayName("carries a summary with its count and its items")
        void summary() throws Exception {
            var summary = new NeedsOperatorSummary(1, List.of(
                    new NeedsOperatorItemRef(NeedsOperatorKind.CREDENTIAL, "/api/v1/credentials/github")));

            var again = NeedsOperatorSummary.fromJson(summary.toJson());

            assertEquals(summary, again);
            assertEquals(1, again.count());
            assertEquals(NeedsOperatorKind.CREDENTIAL, again.items().getFirst().kind());
        }

        @Test
        @DisplayName("announces a change of the machine's summary with the event")
        void event() throws Exception {
            var summary = new NeedsOperatorSummary(1, List.of(
                    new NeedsOperatorItemRef(NeedsOperatorKind.CLEANUP_DUE, "/api/v1/system/cleanup")));
            var event = new NeedsOperatorChangedEvent("machine", null, summary);

            var again = NeedsOperatorChangedEvent.fromJson(event.toJson());

            assertEquals(event, again);
            assertEquals(NeedsOperatorKind.CLEANUP_DUE, again.summary().items().getFirst().kind());
        }

        @Test
        @DisplayName("carries the title of a decision, as plain text")
        void carriesTheTitleOfADecision() throws Exception {
            var title = Generators.nonBlankStrings().next();
            var json = JsonTree.write(Map.of("kind", "decision", "link", "/api/v1/decisions/d-1", "blocks", "plan",
                    "title", title));

            var item = NeedsOperatorItem.fromJson(json);

            assertEquals(title, item.title());
            assertEquals(title, item.toMap().get("title"));
            assertEquals(item, NeedsOperatorItem.fromJson(item.toJson()));
        }

        @Test
        @DisplayName("has no title for a decision that carries none and for every other kind")
        void hasNoTitleOtherwise() throws Exception {
            var decision = NeedsOperatorItem.fromJson("{\"kind\":\"decision\",\"blocks\":\"plan\"}");
            var hold = NeedsOperatorItem.fromJson(JsonTree.write(Map.of("kind", "held", "blocks", "plan",
                    "title", Generators.nonBlankStrings().next())));

            assertAll(() -> assertNull(decision.title()), () -> assertFalse(decision.toMap().containsKey("title")),
                    () -> assertNull(hold.title()), () -> assertFalse(hold.toMap().containsKey("title")));
        }

        @Test
        @DisplayName("reads a blank title as none")
        void readsABlankTitleAsNone() throws Exception {
            var item = NeedsOperatorItem.fromJson("{\"kind\":\"decision\",\"blocks\":\"plan\",\"title\":\" \"}");

            assertNull(item.title());
        }

        @Test
        @DisplayName("names the paths of its summary, its list, and find")
        void paths() {
            assertEquals("/api/v1/machine", MachineApiPaths.MACHINE);
            assertEquals("/api/v1/machine/needs-operator", MachineApiPaths.NEEDS_OPERATOR);
            assertEquals("/api/v1/find", MachineApiPaths.FIND);
            assertEquals("q", MachineApiPaths.QUERY_PARAM);
        }
    }
}
