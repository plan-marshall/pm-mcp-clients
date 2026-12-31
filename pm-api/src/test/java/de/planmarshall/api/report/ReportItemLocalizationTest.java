/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.report;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

/**
 * The catalogue-rendered times, subjects and channels of {@link ReportItem} (UC-PLN-6).
 */
@EnableGeneratorController
@DisplayName("ReportItem localization")
class ReportItemLocalizationTest {

    private static final Instant NOW = Instant.parse("2026-10-19T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    @DisplayName("localizedCreated formats recent and older creation times and keeps raw text")
    void localizedCreatedFormatsThroughCatalogue() {
        var project = "project-" + Generators.letterStrings(4, 8).next();
        var recent = item(project, ReportKind.PLAN_HOLD_RELEASED, "fallback", Map.of(),
                NOW.minus(Duration.ofHours(1)), null, null, null);
        var older = item(project, ReportKind.PLAN_HOLD_RELEASED, "fallback", Map.of(),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var raw = item(project, ReportKind.PLAN_HOLD_RELEASED, "fallback", Map.of(),
                NOW.minus(Duration.ofDays(3)), null, "today 07:05", null);

        assertAll(
                () -> assertEquals("today 09:00", recent.localizedCreated("en", CLOCK)),
                () -> assertEquals("heute 09:00", recent.localizedCreated("de", CLOCK)),
                () -> assertEquals("3 d ago", older.localizedCreated("en", CLOCK)),
                () -> assertEquals("vor 3 T", older.localizedCreated("de", CLOCK)),
                () -> assertEquals("today 07:05", raw.localizedCreated("en", CLOCK)));
    }

    @Test
    @DisplayName("localizedSent keeps raw sent text, formats a sent instant, or falls back to creation")
    void localizedSentFormatsThroughCatalogue() {
        var project = "project-" + Generators.letterStrings(4, 8).next();
        var sentAt = NOW.minus(Duration.ofHours(2));
        var sent = item(project, ReportKind.PLAN_HOLD_RELEASED, "fallback", Map.of(),
                NOW.minus(Duration.ofDays(2)), sentAt, null, null);
        var raw = item(project, ReportKind.PLAN_HOLD_RELEASED, "fallback", Map.of(),
                NOW.minus(Duration.ofDays(2)), null, null, "today 07:05");
        var fallback = item(project, ReportKind.PLAN_HOLD_RELEASED, "fallback", Map.of(),
                NOW.minus(Duration.ofDays(2)), null, null, null);

        assertAll(
                () -> assertEquals("08:00", sent.localizedSent("en", CLOCK)),
                () -> assertEquals("today 07:05", raw.localizedSent("en", CLOCK)),
                () -> assertEquals("2 d ago", fallback.localizedSent("en", CLOCK)));
    }

    @Test
    @DisplayName("localizedSubject renders the plan ended outcome, the epic end and the channel")
    void localizedSubjectRendersCatalogueTemplates() {
        var project = "project-" + Generators.letterStrings(4, 8).next();
        var plan = "plan-" + Generators.letterStrings(4, 8).next();
        var fallback = "subject-" + Generators.letterStrings(4, 8).next();
        var completed = item(project, ReportKind.PLAN_ENDED, fallback,
                Map.of("outcome", "completed", "channel", "web"),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var prefixed = item(project, ReportKind.PLAN_ENDED, fallback,
                Map.of("outcome", "handed back to the epic"),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var epicEnded = item(project, ReportKind.EPIC_ENDED, fallback,
                Map.of("end", "completed"), NOW.minus(Duration.ofDays(3)), null, null, null);
        var epicAborted = item(project, ReportKind.EPIC_ENDED, fallback,
                Map.of("end", "aborted"), NOW.minus(Duration.ofDays(3)), null, null, null);
        var hold = item(project, ReportKind.PLAN_HOLD_RELEASED, fallback,
                Map.of("plan", plan, "cause", "hold cleared"),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var decision = item(project, ReportKind.DECISION_CLOSED_ELSEWHERE, fallback,
                Map.of("id", "Q-1", "item", plan, "how", "answered", "channel", "web",
                        "device", "iPad"),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var unknownChannel = item(project, ReportKind.DECISION_CLOSED_ELSEWHERE, fallback,
                Map.of("id", "Q-1", "item", plan, "how", "answered", "channel", "carrier",
                        "device", "iPad"),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var missingOutcome = item(project, ReportKind.PLAN_ENDED, fallback, Map.of(),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var unknownOutcome = item(project, ReportKind.PLAN_ENDED, fallback,
                Map.of("outcome", "mystery"), NOW.minus(Duration.ofDays(3)), null, null, null);

        assertAll(
                () -> assertEquals("ended: mystery", unknownOutcome.localizedSubject("en")),
                () -> assertEquals("ended: completed", completed.localizedSubject("en")),
                () -> assertEquals("ist beendet: abgeschlossen", completed.localizedSubject("de")),
                () -> assertEquals("ended: handed back to the epic",
                        prefixed.localizedSubject("en")),
                () -> assertEquals("ended: completed", epicEnded.localizedSubject("en")),
                () -> assertEquals("ist beendet: abgeschlossen", epicEnded.localizedSubject("de")),
                () -> assertEquals("ended: ended", epicAborted.localizedSubject("en")),
                () -> assertEquals(plan + " goes on: hold cleared", hold.localizedSubject("en")),
                () -> assertEquals(plan + " läuft weiter: hold cleared", hold.localizedSubject("de")),
                () -> assertEquals("Q-1 of " + plan + " was answered in the web app (iPad)",
                        decision.localizedSubject("en")),
                () -> assertEquals("Q-1 of " + plan + " was answered in carrier (iPad)",
                        unknownChannel.localizedSubject("en")),
                () -> assertEquals(fallback, missingOutcome.localizedSubject("en")));
    }

    @Test
    @DisplayName("localizedSubject keeps the wire subject when an argument, count or selector is missing")
    void localizedSubjectRequiresCompleteArguments() {
        var project = "project-" + Generators.letterStrings(4, 8).next();
        var plan = "plan-" + Generators.letterStrings(4, 8).next();
        var wireRelease = project + " was released: 4 plans and 2 epics ended";
        var missingCounts = item(project, ReportKind.PROJECT_RELEASED, wireRelease,
                Map.of("project", project), NOW.minus(Duration.ofDays(3)), null, null, null);
        var completeRelease = item(project, ReportKind.PROJECT_RELEASED, "ignored",
                Map.of("project", project, "plans", 4, "epics", 2),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var missingProject = item(project, ReportKind.PROJECT_RELEASED, "project fallback",
                Map.of("plans", 4, "epics", 2), NOW.minus(Duration.ofDays(3)), null, null, null);
        var revisedWire = plan + " was revised: in a chat";
        var missingSelector = item(project, ReportKind.PLAN_REVISED, revisedWire,
                Map.of("plan", plan), NOW.minus(Duration.ofDays(3)), null, null, null);
        var completeSelector = item(project, ReportKind.PLAN_REVISED, "ignored",
                Map.of("plan", plan, "how", "replan", "trigger", "review"),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var completeBranch = item(project, ReportKind.PLAN_STARTED, "ignored",
                Map.of("plan", plan, "by", "operator"), NOW.minus(Duration.ofDays(3)), null, null, null);
        var missingBranchArg = item(project, ReportKind.PLAN_STARTED, "started fallback",
                Map.of("plan", plan, "by", "epic"), NOW.minus(Duration.ofDays(3)), null, null, null);
        var noChange = item(project, ReportKind.PLAN_ENDED, "ended: no change",
                Map.of("outcome", "no change"), NOW.minus(Duration.ofDays(3)), null, null, null);

        assertAll(
                () -> assertEquals(wireRelease, missingCounts.localizedSubject("en")),
                () -> assertEquals(wireRelease, missingCounts.localizedSubject("de")),
                () -> assertEquals(project + " was released: 4 plans and 2 epics ended",
                        completeRelease.localizedSubject("en")),
                () -> assertEquals(project + " wurde abgegeben: 4 Pl\u00e4ne und 2 Epics beendet",
                        completeRelease.localizedSubject("de")),
                () -> assertEquals("project fallback", missingProject.localizedSubject("en")),
                () -> assertEquals(revisedWire, missingSelector.localizedSubject("en")),
                () -> assertEquals(plan + " was revised: re-planned after review",
                        completeSelector.localizedSubject("en")),
                () -> assertEquals(plan + " started by you", completeBranch.localizedSubject("en")),
                () -> assertEquals("started fallback", missingBranchArg.localizedSubject("en")),
                () -> assertEquals("ist beendet: ohne \u00c4nderung", noChange.localizedSubject("de")));
    }

    @Test
    @DisplayName("localizedSubject writes what was updated or upgraded without a question, and a failed upgrade with its reason")
    void shouldWriteTheSubjectsOfUpdatesWithoutAQuestion() {
        var project = Generators.letterStrings(4, 8).next();
        var fallback = Generators.letterStrings(8, 12).next();
        var kitItem = Generators.letterStrings(4, 12).next();
        var release = Generators.integers(1, 9).next() + "." + Generators.integers(0, 99).next();
        var version = "0." + Generators.integers(1, 99).next() + ".0";
        var reason = Generators.letterStrings(6, 20).next();
        var kit = item(project, ReportKind.KIT_UPDATED, fallback, Map.of("item", kitItem, "release", release),
                Instant.EPOCH, null, null, null);
        var upgraded = item(project, ReportKind.SYSTEM_UPGRADED, fallback,
                Map.of("result", "upgraded", "version", version), Instant.EPOCH, null, null, null);
        var failed = item(project, ReportKind.SYSTEM_UPGRADED, fallback,
                Map.of("result", "failed", "version", version, "reason", reason),
                Instant.EPOCH, null, null, null);

        assertAll(
                () -> assertEquals(kitItem + " updated to " + release, kit.localizedSubject("en")),
                () -> assertEquals(kitItem + " auf " + release + " aktualisiert", kit.localizedSubject("de")),
                () -> assertEquals("PM-MCP upgraded to " + version, upgraded.localizedSubject("en")),
                () -> assertEquals("PM-MCP auf " + version + " aktualisiert", upgraded.localizedSubject("de")),
                () -> assertEquals("The upgrade to " + version + " failed: " + reason,
                        failed.localizedSubject("en")),
                () -> assertEquals("Das Upgrade auf " + version + " ist fehlgeschlagen: " + reason,
                        failed.localizedSubject("de")));
    }

    @Test
    @DisplayName("localizedSubject writes a decision closed elsewhere without brackets where no device is named")
    void localizedSubjectLeavesOutAMissingDevice() {
        var project = "project-" + Generators.letterStrings(4, 8).next();
        var plan = "plan-" + Generators.letterStrings(4, 8).next();
        var fallback = "subject-" + Generators.letterStrings(4, 8).next();
        var question = "Q-" + Generators.integers(1, 999).next();
        var noDevice = item(project, ReportKind.DECISION_CLOSED_ELSEWHERE, fallback,
                Map.of("id", question, "item", plan, "how", "answered", "channel", "web"),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var blankDevice = item(project, ReportKind.DECISION_CLOSED_ELSEWHERE, fallback,
                Map.of("id", question, "item", plan, "how", "answered", "channel", "cli", "device", " "),
                NOW.minus(Duration.ofDays(3)), null, null, null);
        var withdrawn = item(project, ReportKind.DECISION_CLOSED_ELSEWHERE, fallback,
                Map.of("id", question, "item", plan, "how", "withdrawn"),
                NOW.minus(Duration.ofDays(3)), null, null, null);

        assertAll(
                () -> assertEquals(question + " of " + plan + " was answered in the web app",
                        noDevice.localizedSubject("en")),
                () -> assertEquals(question + " von " + plan + " wurde \u00fcber die Web-App beantwortet",
                        noDevice.localizedSubject("de")),
                () -> assertEquals(question + " of " + plan + " was answered in the console",
                        blankDevice.localizedSubject("en")),
                () -> assertEquals(question + " of " + plan + " was withdrawn by a revision",
                        withdrawn.localizedSubject("en")));
    }

    @Test
    @DisplayName("localizedSubject writes what a cleanup can delete from its counts")
    void localizedSubjectCountsWhatACleanupCanDelete() {
        var project = "project-" + Generators.letterStrings(4, 8).next();
        var fallback = "subject-" + Generators.letterStrings(4, 8).next();
        // From two on every count takes the plural, which is the form the expectation writes.
        int plans = Generators.integers(2, 99).next();
        int epics = Generators.integers(2, 99).next();
        int logs = Generators.integers(2, 99).next();
        var counted = item(project, ReportKind.SYSTEM_CLEANUP_DUE, fallback,
                Map.of("plans", plans, "epics", epics, "logs", logs), NOW.minus(Duration.ofDays(3)), null, null, null);
        var logsOnly = item(project, ReportKind.SYSTEM_CLEANUP_DUE, fallback,
                Map.of("plans", 0, "logs", 1), NOW.minus(Duration.ofDays(3)), null, null, null);
        var served = item(project, ReportKind.SYSTEM_CLEANUP_DUE, fallback,
                Map.of("what", plans + " plans"), NOW.minus(Duration.ofDays(3)), null, null, null);
        var uncounted = item(project, ReportKind.SYSTEM_CLEANUP_DUE, fallback,
                Map.of(), NOW.minus(Duration.ofDays(3)), null, null, null);

        assertAll(
                () -> assertEquals(plans + " plans \u00b7 " + epics + " epics \u00b7 " + logs + " logs can be deleted",
                        counted.localizedSubject("en")),
                () -> assertEquals("L\u00f6schbar: " + plans + " Pl\u00e4ne \u00b7 " + epics + " Epics \u00b7 " + logs + " Protokolle",
                        counted.localizedSubject("de")),
                () -> assertEquals("1 log can be deleted", logsOnly.localizedSubject("en")),
                () -> assertEquals(plans + " plans can be deleted", served.localizedSubject("en")),
                () -> assertEquals(fallback, uncounted.localizedSubject("en")));
    }

    @Test
    @DisplayName("the counts of a cleanup are read from the catalogue text, so one added there is written")
    void countNamesComeFromTheText() {
        var first = Generators.letterStrings(4, 8).next();
        var added = first + Generators.letterStrings(2, 4).next();
        var template = "{" + first + ", plural, =0 {} one {# item} other {# items}}{" + added
                + ", plural, =0 {} one { \u00b7 # more} other { \u00b7 # more}} of {" + first + "}";
        int reports = Generators.integers(2, 99).next();
        int projects = Generators.integers(2, 99).next();
        var counted = item("project-" + first, ReportKind.SYSTEM_CLEANUP_DUE, "subject-" + first,
                Map.of("reports", reports, "projects", projects), NOW.minus(Duration.ofDays(3)), null, null, null);

        assertAll(
                () -> assertEquals(List.of(first, added), ReportItem.countNames(template)),
                () -> assertEquals(reports + " read reports \u00b7 " + projects + " unenrolled projects can be deleted",
                        counted.localizedSubject("en")),
                () -> assertEquals("L\u00f6schbar: " + reports + " gelesene Berichte \u00b7 " + projects
                        + " nicht mehr registrierte Projekte", counted.localizedSubject("de")));
    }

    private static ReportItem item(String project, ReportKind kind, String subject,
                                   Map<String, Object> subjectParams, Instant createdAt, Instant sentAt,
                                   String rawCreated, String rawSent) {
        return new ReportItem("rep-" + Generators.letterStrings(4, 8).next(),
                new ReportFrom(project, null, null), kind, subject, subjectParams, null,
                createdAt, sentAt, null, null, null, null, rawCreated, rawSent);
    }
}
