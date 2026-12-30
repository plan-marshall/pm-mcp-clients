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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The German rule set of PLAN-11: the pinned glossary values, the retry wording, the headings
 * written as statements, and the glossary applied catalogue-wide outside the terminal's
 * {@code operator.} prefix.
 */
@DisplayName("PLAN-11 German catalogue rule set")
class GermanCatalogueTest {

    private static final Pattern FORBIDDEN_GLOSSARY_WORDS = Pattern.compile(
            "\\b(Task|Tasks|Finding|Findings|Role|Roles|Deliverable|Deliverables)\\b");

    private static String en(String key) {
        return MessageCatalogue.get("en", key);
    }

    private static String de(String key) {
        return MessageCatalogue.get("de", key);
    }

    @Test
    @DisplayName("Closed List A: retry buttons read the infinitive and retry sentences the du imperative")
    void retryWordingSortedByDrawingSite() {
        assertAll(
                () -> assertEquals("Erneut versuchen", de("common.action.retry")),
                () -> assertEquals("Erneut versuchen", de("dev.error.act")),
                () -> assertEquals("Erneut versuchen", de("project.repair.retry")),
                () -> assertEquals("Erneut versuchen", de("start.source.retry")),
                () -> assertEquals("Erneut versuchen", de("system.upgrade.try_again")),
                () -> assertEquals("Erneut versuchen", de("designer.place.retry")),
                () -> assertEquals("Jetzt erneut versuchen", de("control.hold.act.retry")),
                () -> assertEquals("Retry now", en("control.hold.act.retry"))
        );
        assertAll(
                () -> assertTrue(de("dev.error.message").contains("Versuche es erneut"),
                        de("dev.error.message")),
                () -> assertTrue(de("common.error.timeout.fix").contains("Versuche es erneut"),
                        de("common.error.timeout.fix")),
                () -> assertTrue(de("common.error.network_offline.fix").toLowerCase()
                        .contains("versuche es erneut"), de("common.error.network_offline.fix")),
                () -> assertTrue(de("common.error.invalid_response.fix").contains("Versuche es erneut"),
                        de("common.error.invalid_response.fix")),
                () -> assertTrue(de("common.field.store_failed").contains("Versuche es erneut"),
                        de("common.field.store_failed")),
                () -> assertTrue(de("control.epic.next_unreadable").contains("versuche es erneut"),
                        de("control.epic.next_unreadable")),
                () -> assertTrue(de("web.pair.page.offline").contains("versuche es erneut"),
                        de("web.pair.page.offline"))
        );
    }

    @Test
    @DisplayName("Closed List B: every heading is a statement in English and German, never a question")
    void headingsAreStatements() {
        Map<String, String[]> expected = Map.ofEntries(
                Map.entry("project.checkout.title",
                        new String[]{"The project's checkout", "Der Checkout des Projekts"}),
                Map.entry("project.identity.title",
                        new String[]{"The project's name", "Der Name des Projekts"}),
                Map.entry("start.choose.title",
                        new String[]{"The plan to start", "Der Plan, der gestartet wird"}),
                Map.entry("start.recipe.choose.title",
                        new String[]{"The recipe", "Das Rezept"}),
                Map.entry("start.sources.title",
                        new String[]{"What the {kind, select, plan {plan} other {epic}} starts from",
                                "Wovon {kind, select, plan {der Plan} other {das Epic}} ausgeht"}),
                Map.entry("web.settings.cleanup.title",
                        new String[]{"Retention of ended work", "Aufbewahrung beendeter Arbeit"}),
                Map.entry("onboard.store.choose.title",
                        new String[]{"Where this machine keeps its tokens",
                                "Wo diese Maschine ihre Tokens aufbewahrt"}),
                Map.entry("onboard.store.check.title",
                        new String[]{"Where this machine keeps its tokens",
                                "Wo diese Maschine ihre Tokens aufbewahrt"}),
                Map.entry("onboard.store.unavailable.title",
                        new String[]{"The {store} is not available now",
                                "{store} ist jetzt nicht verfügbar"}),
                Map.entry("onboard.defaults.review.title",
                        new String[]{"How plans run on this machine",
                                "Wie Pläne auf dieser Maschine laufen"}),
                Map.entry("onboard.defaults.validate.title",
                        new String[]{"How plans run on this machine",
                                "Wie Pläne auf dieser Maschine laufen"}),
                Map.entry("onboard.settings.documents.title",
                        new String[]{"How documents are taken into a plan",
                                "Wie Dokumente in einen Plan übernommen werden"}),
                Map.entry("onboard.settings.documents-mode.title",
                        new String[]{"How documents are taken into a plan",
                                "Wie Dokumente in einen Plan gelangen"}),
                Map.entry("onboard.settings.plan-defaults.title",
                        new String[]{"How plans run", "Wie Pläne laufen"}),
                Map.entry("onboard.settings.cleanup-durations.title",
                        new String[]{"How long work is kept", "Wie lange Arbeit aufbewahrt wird"}),
                Map.entry("lesson_source.choose.title",
                        new String[]{"The lesson the plan starts from",
                                "Die Lesson, von der der Plan ausgeht"}));
        var failures = new ArrayList<String>();
        for (var entry : expected.entrySet()) {
            var key = entry.getKey();
            var english = en(key);
            var german = de(key);
            if (!entry.getValue()[0].equals(english)) {
                failures.add(key + " en: " + english + " != " + entry.getValue()[0]);
            }
            if (!entry.getValue()[1].equals(german)) {
                failures.add(key + " de: " + german + " != " + entry.getValue()[1]);
            }
            if (english.endsWith("?") || german.endsWith("?")) {
                failures.add(key + " still ends in a question mark");
            }
        }
        assertEquals(List.of(), failures);
    }

    @Test
    @DisplayName("the alongside heading is sentence case and the last-used note reads last used at")
    void sentenceCaseAndLastUsedAt() {
        assertAll(
                () -> assertEquals("Alongside", en("overview.group.alongside")),
                () -> assertEquals("Nebenher", de("overview.group.alongside")),
                () -> assertEquals("last used at {time}", en("devices.list.last_used_at")),
                () -> assertEquals("zuletzt verwendet um {time}", de("devices.list.last_used_at")),
                () -> assertEquals("last used {time}", en("devices.list.last_used")),
                () -> assertEquals("zuletzt verwendet {time}", de("devices.list.last_used"))
        );
    }

    @Test
    @DisplayName("Closed List C: the pinned German glossary values are literal")
    void pinnedGermanValues() {
        var failures = new ArrayList<String>();
        for (var entry : pinnedGermanValues.entrySet()) {
            var actual = de(entry.getKey());
            if (!entry.getValue().equals(actual)) {
                failures.add(entry.getKey() + ": " + actual + " != " + entry.getValue());
            }
        }
        assertEquals(List.of(), failures);
    }

    @Test
    @DisplayName("the glossary applies to every German value outside the operator. prefix")
    void germanGlossaryAppliesCatalogueWide() {
        var violations = new ArrayList<String>();
        for (var entry : MessageCatalogue.getMessages("de", "all").entrySet()) {
            if (entry.getKey().startsWith("operator.")) {
                continue;
            }
            var matcher = FORBIDDEN_GLOSSARY_WORDS.matcher(entry.getValue());
            if (matcher.find()) {
                violations.add(entry.getKey() + " (" + matcher.group() + "): " + entry.getValue());
            }
        }
        assertTrue(violations.isEmpty(), "German glossary violations: " + violations);
    }

    private static final Map<String, String> pinnedGermanValues = Map.ofEntries(
            Map.entry("report.completion.deliverables", "Liefergegenstände"),
            Map.entry("report.completion.deliverables_none",
                    "noch keine Liefergegenstände: er endete in {phase}"),
            Map.entry("report.completion.deliverables_none_no_phase",
                    "noch keine Liefergegenstände"),
            Map.entry("report.tokens.all_measured",
                    "{total} von {total} Aufgaben gemessen"),
            Map.entry("report.tokens.waste_tasks",
                    "{count, plural, one {# Aufgabe} other {# Aufgaben}}"),
            Map.entry("intent.criteria.no_deliverable", "noch kein Liefergegenstand"),
            Map.entry("intent.outline.missing_deliverable",
                    "fehlender Liefergegenstand {number}"),
            Map.entry("overview.progress.tasks",
                    "{done} von {total, plural, one {# Aufgabe} other {# Aufgaben}}"),
            Map.entry("overview.state.pausing",
                    "hält {point, select, task {nach der Aufgabe} other {nach der Phase}} an"),
            Map.entry("control.plan.state.pausing",
                    "hält {point, select, task {nach der Aufgabe} other {nach der Phase}} an"),
            Map.entry("overview.needs.short.findings", "Befunde"),
            Map.entry("overview.needs.findings", "neue Befunde"),
            Map.entry("overview.epic.findings", "Befunde"),
            Map.entry("overview.epic.findings_counts",
                    "{new, plural, one {# neuer} other {# neue}} · {open, plural, one {# offener} other {# offene}} · {kept, plural, one {# behaltener} other {# behaltene}}"),
            Map.entry("overview.epic.new_findings",
                    "{count, plural, one {# neuer Befund} other {# neue Befunde}}"),
            Map.entry("overview.epic.tokens_scope",
                    "{plans, plural, one {# Plan} other {# Pläne}} und die eigenen Aufgaben des Epics"),
            Map.entry("overview.epic.tokens_own", "die eigenen Aufgaben des Epics"),
            Map.entry("epic.views.tokens_own", "die eigenen Aufgaben des Epics"),
            Map.entry("epic.views.not_measured",
                    "{count, plural, one {# Aufgabe nicht gemessen} other {# Aufgaben nicht gemessen}}"),
            Map.entry("control.epic.findings_review", "Prüfe die Befunde"),
            Map.entry("control.archive.review_findings", "Prüfe die Befunde"),
            Map.entry("control.epic.findings_review.title",
                    "Lies die Befunde des Epics und entscheide jeden einzelnen"),
            Map.entry("control.archive.open_findings",
                    "offene, noch nicht entschiedene Befunde"),
            Map.entry("control.archive.carried",
                    "kommen mit ins Archiv: {findings, plural, one {# behaltener Befund} other {# behaltene Befunde}} · {watches, plural, one {# Beobachtung} other {# Beobachtungen}}"),
            Map.entry("control.review.title",
                    "{epic} · {register, select, findings {Prüfung der Befunde} other {Prüfung der Beobachtungen}}"),
            Map.entry("control.review.keep_finding",
                    "{register, select, findings {Behalte es als Befund} other {Verschiebe es zu den Befunden}}"),
            Map.entry("control.pause.after_task", "Nach der laufenden Aufgabe"),
            Map.entry("control.chat.at_boundary", "gilt nach der laufenden Aufgabe"),
            Map.entry("control.end.what_ends",
                    "die laufende Arbeit: {jobs, plural, one {# Job} other {# Jobs}}, {tasks, plural, one {# Aufgabe} other {# Aufgaben}}"),
            Map.entry("control.chat.starter.plan",
                    "{n, select, 1 {Welche offene Aufgabe ist am riskantesten?} 2 {Schlag einen zusätzlichen Test vor.} other {Warum ist er in dieser Phase?}}"),
            Map.entry("control.chat.knows.item",
                    "{item, select, description {die Beschreibung} tasks {{count} Aufgaben} phase {Phase {phase}} version {Version {version}} sources {{count} Quellen} rows {{count} Pläne} items {{count} Einträge} decision {Entscheidung {id}} other {seinen archivierten Verlauf, {outcome}}}"),
            Map.entry("control.chat.line.decision_opened",
                    "{id} gestellt{blocks, select, plan {: blockiert den Plan} epic {: blockiert das Epic} setup {: blockiert die Einrichtung des Projekts} entry {: blockiert den Start} task {: blockiert eine Aufgabe} other {}}"),
            Map.entry("decision.blocks.task",
                    "blockiert eine Aufgabe; der Plan läuft weiter"),
            Map.entry("designer.validate.findings",
                    "{count, plural, one {# Befund} other {# Befunde}}: Sie kann nicht platziert werden."),
            Map.entry("designer.place.project_findings",
                    "{project}: {count, plural, one {# Befund} other {# Befunde}}"),
            Map.entry("error.unit_invalid.cause",
                    "Die Prüfung hat Befunde gefunden, die behoben werden müssen."),
            Map.entry("error.unit_invalid.fix",
                    "Öffne die Befunde, behebe sie und prüfe die Einheit erneut."),
            Map.entry("common.tokens.coverage",
                    "{unmeasured} von {total, plural, one {# Aufgabe} other {# Aufgaben}} nicht gemessen{reason, select, none {} other {: {reason}}}"),
            Map.entry("common.consent.kind.model_cost",
                    "die Tokens einer Aufgabe einer Rolle freigeben"),
            Map.entry("plan.node.kind.tasks", "Aufgaben"),
            Map.entry("plan.node.child_tasks", "Aufgaben in diesem Teil"),
            Map.entry("plan.node.no_activity",
                    "Dieser Teil hat keine Aktivität auf Aufgabenebene. Zustand und Dauer stehen oben."),
            Map.entry("plan.leaf.tasks_done",
                    "{done} von {total, plural, one {# Aufgabe} other {# Aufgaben}} fertig"),
            Map.entry("plan.activity.loading", "Aufgabenaktivität wird geladen…"),
            Map.entry("project.step.roles", "Rollen"),
            Map.entry("project.setup.operator_files",
                    "die Operator-Datei und das Rollen-Set sind gültig"),
            Map.entry("project.qualify.consent.title",
                    "Die Rollen für {project} qualifizieren?"),
            Map.entry("project.qualify.consent.runs",
                    "eine Qualifizierungsaufgabe pro Rolle auf ihrem zugewiesenen Modell: {count, plural, one {# Aufgabe} other {# Aufgaben}}"),
            Map.entry("project.qualify.consent.never",
                    "ändert die Zuweisung der Rollen"),
            Map.entry("project.qualify.consent.if_not",
                    "die Rollen bleiben unqualifiziert und ihre Aufgaben nehmen ihren vorsichtigen Fallback; ein späterer Lauf der Einrichtung bietet es wieder an"),
            Map.entry("project.qualify.progress",
                    "Die Rollen werden qualifiziert: {done} von {total} fertig"),
            Map.entry("project.enrich.consent.runs",
                    "eine Aufgabe der Rolle enrich pro Modul: {count, plural, one {# Aufgabe} other {# Aufgaben}}"),
            Map.entry("project.chat.waiting", "Die Rolle antwortet…"),
            Map.entry("project.chat.disabled.no_role",
                    "Für diese Fragen ist keine Planungsrolle eingerichtet."),
            Map.entry("onboard.roles.review.title",
                    "Gib jeder Rolle ein Harness und ein Modell"),
            Map.entry("onboard.roles.validate.title",
                    "Gib jeder Rolle ein Harness und ein Modell"),
            Map.entry("system.work.tasks_console",
                    "Aufgaben  {running} laufen · {queued} in der Warteschlange"),
            Map.entry("system.confirm.what",
                    "{plans, plural, =0 {} one {# Plan} other {# Pläne}}{epics, plural, =0 {} one { · # Epic} other { · # Epics}}{tasks, plural, =0 {} one { · # Aufgabe} other { · # Aufgaben}}{jobs, plural, =0 {} one { · # Job} other { · # Jobs}}{workers, plural, =0 {} one { · # Worker} other { · # Worker}}"),
            Map.entry("system.confirm.drain_explain",
                    "Nichts Neues startet. Jede laufende Aufgabe und jeder Job wird fertig, dann stoppt die Runtime."),
            Map.entry("system.confirm.now_explain",
                    "Laufende Aufgaben werden zurückgezogen und Jobs gestoppt. Alles geht beim nächsten Start vom letzten gespeicherten Stand weiter."),
            Map.entry("system.cleanup.residue.step",
                    "{step, select, temp {temporäre Dateien} workers {Worker-Verzeichnisse beendeter Jobs} locks {veraltete Locks und Leases, abgegrenzte Generationen} tasks {Einträge beendeter Aufgaben} rows {alte Zeilen des Arbeitsbereichs} lessons {Inhalte zurückgezogener Lessons} audit {rotierte Audit-Dateien} caches {Caches} other {{step}}}"),
            Map.entry("project.adding.step", "Schritt {step} von {total}: {name}"));
}
