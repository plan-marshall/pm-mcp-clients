/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.actions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import de.planmarshall.api.control.ActionAvailability;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.control.WorkActions;
import de.planmarshall.operator.tui.TuiMenuEntry;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@EnableGeneratorController
@DisplayName("ActionMenus")
class ActionMenusTest {

    private static WorkActions actions(String kind, String state, String holdKind, String... offered) {
        var list = new ArrayList<ActionAvailability>();
        for (var action : offered) {
            list.add(ActionAvailability.enabled(action));
        }
        var subject = Generators.letterStrings(5, 10).next();
        var task = Generators.letterStrings(4, 8).next();
        var epic = Generators.letterStrings(4, 8).next();
        return new WorkActions(subject, kind, state, task, holdKind, epic, list);
    }

    private static HoldRecord hold(String... acts) {
        var id = "H-" + Generators.integers(1, 999).next();
        var subject = Generators.letterStrings(5, 10).next();
        var condition = Generators.letterStrings(5, 15).next();
        return new HoldRecord(id, subject, "plan", condition, "the plan reads cui-http", 3,
                            Instant.parse("2026-10-16T10:14:00Z"), null, null, null, null, null,
                            List.of(acts), null, null, null, null);
    }

    @Test
    @DisplayName("a running plan offers Pause, End the plan, Chat, and Plan settings, in that order")
    void runningPlan() {
        var menu = ActionMenus.plan("en", actions("plan", "running", null, "pause", "cancel", "chat",
                            "settings"), null, null, "row");
        var labels = menu.entries().stream().map(TuiMenuEntry::label).toList();
        assertEquals(4, labels.size());
        assertTrue(labels.get(0).startsWith("Pause"), labels.toString());
        assertEquals("\u2026", labels.get(0).substring(labels.get(0).length() - 1));
        assertTrue(labels.get(1).startsWith("End the plan"));
        assertTrue(labels.get(2).startsWith("Chat"));
        assertTrue(labels.get(3).startsWith("Plan settings"));
        assertEquals("p", menu.entries().get(0).trigger());
        assertEquals("x", menu.entries().get(1).trigger());
        assertEquals("h", menu.entries().get(2).trigger());
        assertEquals("o", menu.entries().get(3).trigger());
        assertEquals(ActionsMenu.Subject.PLAN, menu.subject());

        var menuDe = ActionMenus.plan("de", actions("plan", "running", null, "pause", "cancel", "chat",
                            "settings"), null, null, "row");
        assertTrue(menuDe.entries().get(3).label().startsWith("Plan-Einstellungen"), menuDe.entries().toString());
    }

    @Test
    @DisplayName("a paused plan offers Start, Abandon, Chat, and Plan settings")
    void pausedPlan() {
        var paused = ActionMenus.plan("en", actions("plan", "paused", null, "start", "abandon", "chat",
                            "settings"), null, null, null);
        var labels = paused.entries().stream().map(TuiMenuEntry::label).toList();
        assertEquals(4, labels.size(), labels.toString());
        assertEquals("s", paused.entries().get(0).trigger());
        assertTrue(labels.get(0).startsWith("Start"));
        assertEquals("x", paused.entries().get(1).trigger());
        assertEquals("Abandon the plan\u2026", labels.get(1));
        assertTrue(labels.get(2).startsWith("Chat"), labels.toString());
        assertTrue(labels.get(3).startsWith("Plan settings"), labels.toString());
    }

    @Test
    @DisplayName("a pausing plan offers Start and End the plan")
    void pausingPlan() {
        var pausing = ActionMenus.plan("en", actions("plan", "pausing", null, "start", "cancel", "chat"),
                            null, null, null);
        assertEquals("s", pausing.entries().get(0).trigger());
        assertTrue(pausing.entries().get(1).label().startsWith("End the plan"));
    }

    @Test
    @DisplayName("a waiting plan offers the decision it waits for first, then Pause, End the plan, Chat, Plan settings")
    void waitingPlan() {
        var decisionId = "Q-" + Generators.integers(100, 999).next();
        var menu = ActionMenus.plan("en", actions("plan", "waiting", null, "pause", "cancel", "chat",
                            "settings"), null, decisionId, "row");
        var labels = menu.entries().stream().map(TuiMenuEntry::label).toList();
        assertEquals(5, labels.size(), labels.toString());
        assertEquals("Decide " + decisionId + "\u2026", labels.get(0));
        assertEquals("!", menu.entries().get(0).trigger());
        assertEquals("decide", menu.entries().get(0).action());
        assertTrue(menu.entries().get(0).enabled());
        assertTrue(labels.get(1).startsWith("Pause"), labels.toString());
        assertEquals("p", menu.entries().get(1).trigger());
        assertTrue(labels.get(2).startsWith("End the plan"), labels.toString());
        assertTrue(labels.get(3).startsWith("Chat"), labels.toString());
        assertTrue(labels.get(4).startsWith("Plan settings"), labels.toString());
    }

    @Test
    @DisplayName("the runtime's other spelling of the waiting state offers the decision first too")
    void waitingForYouPlan() {
        var decisionId = "Q-" + Generators.integers(100, 999).next();
        var menu = ActionMenus.plan("en", actions("plan", "waiting_for_you", null, "pause", "cancel",
                            "chat", "settings"), null, decisionId, null);
        assertEquals("decide", menu.entries().get(0).action(), menu.entries().toString());
        assertEquals("!", menu.entries().get(0).trigger());
    }

    @Test
    @DisplayName("a paused plan keeps its own order even while a decision stays open")
    void pausedPlanKeepsItsOrder() {
        var decisionId = "Q-" + Generators.integers(100, 999).next();
        var menu = ActionMenus.plan("en", actions("plan", "paused", null, "start", "abandon", "chat",
                            "settings"), null, decisionId, null);
        var labels = menu.entries().stream().map(TuiMenuEntry::label).toList();
        assertEquals(4, labels.size(), labels.toString());
        assertTrue(labels.get(0).startsWith("Start"), labels.toString());
        assertTrue(menu.entries().stream().noneMatch(entry -> "decide".equals(entry.action())),
                            menu.entries().toString());
    }

    @Test
    @DisplayName("a waiting plan with no open decision offers its actions alone")
    void waitingPlanWithoutDecision() {
        var menu = ActionMenus.plan("en", actions("plan", "waiting", null, "pause", "cancel", "chat",
                            "settings"), null, null, null);
        assertEquals(4, menu.entries().size(), menu.entries().toString());
        assertTrue(menu.entries().stream().noneMatch(entry -> "decide".equals(entry.action())),
                            menu.entries().toString());
    }

    @Test
    @DisplayName("a disabled action stays in the menu with the runtime's reason")
    void disabled() {
        var reason = Generators.letterStrings(10, 30).next();
        var offered = new ArrayList<ActionAvailability>();
        offered.add(ActionAvailability.disabled("chat", reason));
        var subject = Generators.letterStrings(5, 10).next();
        var menu = ActionMenus.plan("en", new WorkActions(subject, "plan", "running", null, null, null,
                            offered), null, null, null);
        assertFalse(menu.entries().getFirst().enabled());
        assertEquals(reason, menu.entries().getFirst().reason());
    }

    @Test
    @DisplayName("a held plan shows the acts of its hold first and drops its own End the plan")
    void held() {
        var menu = ActionMenus.plan("en", actions("plan", "held", "condition", "pause", "cancel", "chat",
                            "settings"), hold("retry", "grant", "end_plan"), null, null);
        var labels = menu.entries().stream().map(TuiMenuEntry::label).toList();
        assertTrue(labels.get(0).startsWith("Retry now"), labels.toString());
        assertTrue(labels.get(1).startsWith("Grant read access"), labels.toString());
        assertTrue(labels.get(2).startsWith("End the plan"), labels.toString());
        assertEquals(1, labels.stream().filter(label -> label.startsWith("End the plan")).count(), labels.toString());
        assertTrue(labels.stream().anyMatch(label -> label.startsWith("Pause")), labels.toString());
        assertEquals(labels.size(), new HashSet<>(labels).size());
        var triggers = menu.entries().stream().map(TuiMenuEntry::trigger).toList();
        assertEquals(triggers.size(), new HashSet<>(triggers).size(), triggers.toString());
    }

    @Test
    @DisplayName("an integrity hold offers Accept the change and Abort the plan")
    void integrityHold() {
        var menu = ActionMenus.plan("en", actions("plan", "held", "integrity_hold", "pause", "cancel"),
                            hold("retry", "accept", "abort"), null, null);
        var labels = menu.entries().stream().map(TuiMenuEntry::label).toList();
        assertTrue(labels.stream().anyMatch(label -> label.startsWith("Accept the change")), labels.toString());
        assertTrue(labels.stream().anyMatch(label -> label.startsWith("Abort the plan")), labels.toString());
        var triggers = menu.entries().stream().map(TuiMenuEntry::trigger).toList();
        assertTrue(triggers.contains("i"), triggers.toString());
        assertTrue(triggers.contains("x"), triggers.toString());
    }

    @Test
    @DisplayName("an epic offers its state's actions with the next plan and the counts")
    void epic() {
        var menu = ActionMenus.epic("en",
                            actions("epic", "running", null, "next", "auto", "common_files", "decompose",
                                                "findings", "watches", "chat", "archive", "cancel"), null,
                            new ActionMenus.EpicLabels("relay-token-store", List.of(), true, 2, 3, 5), "row");
        var labels = menu.entries().stream().map(TuiMenuEntry::label).toList();
        assertTrue(labels.get(0).contains("Next plan: relay-token-store"), labels.toString());
        assertTrue(labels.get(1).contains("Automatic: on"), labels.toString());
        assertTrue(labels.get(2).contains("Common files allowed: 2"), labels.toString());
        assertTrue(labels.get(3).startsWith("Decompose again"), labels.toString());
        assertTrue(labels.get(4).contains("Findings review (3)"), labels.toString());
        assertTrue(labels.get(5).contains("Watches review (5)"), labels.toString());
        assertEquals("n", menu.entries().get(0).trigger());
        assertEquals("u", menu.entries().get(1).trigger());
        assertEquals("m", menu.entries().get(2).trigger());
        assertEquals("d", menu.entries().get(3).trigger());
        assertEquals("f", menu.entries().get(4).trigger());
        assertEquals("w", menu.entries().get(5).trigger());
        assertEquals("A", menu.entries().get(7).trigger());
    }

    @Test
    @DisplayName("an epic with nothing launchable names why, and a landing's archive is disabled")
    void epicNothingAndArchiveDisabled() {
        var offered = new ArrayList<ActionAvailability>();
        offered.add(ActionAvailability.enabled("next"));
        offered.add(ActionAvailability.disabled("archive", "the ledger is landing"));
        var menu = ActionMenus.epic("en",
                            new WorkActions("subject", "epic", "landing", null, null, null, offered), null,
                            new ActionMenus.EpicLabels(null, List.of("relay-docs waits: overlap with relay-auth-v2"),
                                                false, 0, 0, 0), null);
        assertTrue(menu.entries().get(0).label().contains("No plan can start"), menu.entries().get(0).label());
        assertTrue(menu.entries().get(0).label().contains("overlap with relay-auth-v2"));
        assertFalse(menu.entries().get(1).enabled());
        assertEquals("the ledger is landing", menu.entries().get(1).reason());
        assertTrue(menu.entries().get(1).label().startsWith("Archive"));
    }

    @Test
    @DisplayName("an ended item offers the read-only chat alone")
    void ended() {
        var menu = ActionMenus.ended("en", "fix-relay", "fix-relay", "row");
        assertEquals(1, menu.entries().size());
        var label = menu.entries().getFirst().label();
        assertTrue(label.contains("fix-relay has ended: its view, and a chat about it"), label);
        assertEquals("h", menu.entries().getFirst().trigger());
        assertTrue(menu.ended());
    }

    @Test
    @DisplayName("the landing of a removal offers retry, its pull request, and giving up the removal")
    void landing() {
        var menu = ActionMenus.landing("en", "remediation", "removal", "landing:remediation");
        assertEquals(3, menu.entries().size());
        assertTrue(menu.entries().get(0).label().startsWith("Retry"));
        assertTrue(menu.entries().get(1).label().startsWith("Show the pull request"));
        assertTrue(menu.entries().get(2).label().startsWith("Give up the removal"));
        assertEquals(ActionsMenu.Subject.LANDING, menu.subject());
    }

    @Test
    @DisplayName("the landing of a unit offers retry and its pull request, never giving up a removal it does not have")
    void unitLanding() {
        var menu = ActionMenus.landing("en", "remediation", "unit", null);

        var actions = menu.entries().stream().map(TuiMenuEntry::action).toList();
        assertEquals(List.of("retry", HoldActs.SHOW_PR), actions);
        assertFalse(menu.ended());
    }

    @Test
    @DisplayName("an epic's menu offers the acts its hold names, in their order, and no others (CC-039)")
    void epicHoldActsComeFromTheRecord() {
        var menu = ActionMenus.epic("en", actions("epic", "held", "overdue", "chat", "cancel"),
                            hold(HoldActs.OBSERVE_NOW, HoldActs.CANCEL_EPIC),
                            new ActionMenus.EpicLabels(null, List.of(), false, 0, 0, 0), null);

        var actions = menu.entries().stream().map(TuiMenuEntry::action).toList();
        assertEquals(List.of(HoldActs.OBSERVE_NOW, HoldActs.CANCEL_EPIC, "chat"), actions);
    }

    @Test
    @DisplayName("an epic keeps its own end when its hold does not offer one (CC-039)")
    void epicKeepsItsEndBesideAHoldWithoutOne() {
        var menu = ActionMenus.epic("en", actions("epic", "held", "stalled", "cancel"), hold("retry"),
                            new ActionMenus.EpicLabels(null, List.of(), false, 0, 0, 0), null);

        var actions = menu.entries().stream().map(TuiMenuEntry::action).toList();
        assertEquals(List.of("retry", "cancel"), actions);
        var end = menu.entries().stream().filter(entry -> "cancel".equals(entry.action())).findFirst().orElseThrow();
        assertEquals("End the epic\u2026", end.label());
    }

    @Test
    @DisplayName("an act or an action the client has no words for is left out, never shown by its wire name (CC-130)")
    void unknownActsAreLeftOut() {
        var unknown = "rewind_" + Generators.letterStrings(3, 8).next();
        var menu = ActionMenus.plan("en", actions("plan", "held", "condition", unknown, "pause"), hold(unknown, "retry"),
                            null, null);

        var actions = menu.entries().stream().map(TuiMenuEntry::action).toList();
        assertEquals(List.of("retry", "pause"), actions);
    }

    @Test
    @DisplayName("two entries with one key both stay, the second with a free letter of its label (CC-130)")
    void aTakenKeyGivesWay() {
        var menu = ActionMenus.plan("en", actions("plan", "held", "condition", "pause"),
                            hold(HoldActs.END_PLAN, HoldActs.ABORT), null, null);

        var triggers = menu.entries().stream().map(TuiMenuEntry::trigger).toList();
        assertEquals(List.of("x", "b", "p"), triggers);
    }

    @Test
    @DisplayName("a blank open decision adds no decide entry")
    void blankDecision() {
        var menu = ActionMenus.plan("en", actions("plan", "waiting", null, "pause"), null, " ", null);

        assertTrue(menu.entries().stream().noneMatch(entry -> "decide".equals(entry.action())),
                            menu.entries().toString());
    }

    @Test
    @DisplayName("the review entries of an epic without new findings or open watches carry no count")
    void reviewsWithoutCounts() {
        var menu = ActionMenus.epic("en", actions("epic", "running", null, "findings", "watches"), null,
                            new ActionMenus.EpicLabels("next-plan", List.of(), false, 0, 0, 0), null);

        var labels = menu.entries().stream().map(TuiMenuEntry::label).toList();
        assertTrue(labels.stream().noneMatch(label -> label.contains("(")), labels.toString());
    }

    @Test
    @DisplayName("the menu's own selection stops at its first and its last entry")
    void selectionStopsAtTheEdges() {
        var menu = ActionMenus.plan("en", actions("plan", "running", null, "pause", "cancel"), null, null, null);

        menu.move(-1);
        assertEquals("pause", menu.selected().action());
        menu.move(5);
        assertEquals("cancel", menu.selected().action());
        assertEquals(1, menu.selectedIndex());
    }

    @Test
    @DisplayName("a menu without an entry is refused")
    void emptyMenu() {
        List<TuiMenuEntry> none = List.of();

        assertThrows(IllegalArgumentException.class,
                            () -> new ActionsMenu("subject", ActionsMenu.Subject.PLAN, null, none));
    }

    @Test
    @DisplayName("the mnemonics are the catalogue's: German differs from English, and none is a")
    void germanMnemonics() {
        var en = ActionMenus.plan("en", actions("plan", "running", null, "pause", "cancel", "chat",
                            "settings"), null, null, null);
        var de = ActionMenus.plan("de", actions("plan", "running", null, "pause", "cancel", "chat",
                            "settings"), null, null, null);
        assertEquals("p", en.entries().get(0).trigger());
        assertEquals("h", de.entries().get(0).trigger());
        assertEquals("o", en.entries().get(3).trigger());
        assertEquals("e", de.entries().get(3).trigger());
        assertEquals("h", en.entries().get(2).trigger());
        assertEquals("t", de.entries().get(2).trigger());
        for (var menu : List.of(en, de)) {
            assertTrue(menu.entries().stream().noneMatch(entry -> "a".equals(entry.trigger())),
                                menu.entries().toString());
        }
        assertNotNull(de.selected());
    }
}
