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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import de.planmarshall.api.control.ActionAvailability;
import de.planmarshall.api.control.HoldKind;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.control.WorkActions;
import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.project.ProjectReadiness;
import de.planmarshall.operator.projects.ProjectOpenEntry;
import de.planmarshall.operator.projects.ProjectsExplorerActions;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiKeyRegistry;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiMenuEntry;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * PLAN-22 D3: no menu of the terminal may silently drop an entry because two entries share a
 * mnemonic (TE-102, TE-106). Every realistic menu in both languages has unique triggers, drops
 * nothing, and never uses {@code a} (which closes the menu).
 */
@EnableGeneratorController
@DisplayName("MnemonicCollisionTest")
class MnemonicCollisionTest {

    private static final List<String> PLAN_RUNNING = List.of("pause", "cancel", "chat", "settings");
    private static final List<String> PLAN_PAUSING = List.of("start", "cancel", "chat", "settings");
    private static final List<String> PLAN_PAUSED = List.of("start", "abandon", "chat", "settings");
    private static final List<String> EPIC_ACTIONS = List.of("next", "auto", "common_files", "decompose",
                        "findings", "watches", "chat", "archive", "cancel");

    private static HoldRecord hold(String kind, List<String> acts) {
        return new HoldRecord("H-" + kind, name(), "plan", kind, name(), 1,
                            Instant.parse("2026-10-16T10:00:00Z"), null, null, null, null, null, acts, null, null,
                            null, null);
    }

    /** The holds of a plan, each with the acts the runtime names for its kind. */
    private static List<HoldRecord> planHolds() {
        return List.of(
                            hold("stalled", List.of("retry", "recycle", "end_plan")),
                            hold("overdue", List.of("observe_now", "cancel_run", "end_plan")),
                            hold("condition", List.of("retry", "grant", "add_credential", "raise_budget",
                                                "end_plan")),
                            hold("integrity_hold", List.of("retry", "accept", "abort")),
                            hold("landing_failed", List.of("retry", "show_pr", "give_up_removal", "end_plan")),
                            hold("held", List.of("retry"))
        );
    }

    /** The holds of an epic, one of every kind there is, each with the acts the design gives its kind. */
    private static List<HoldRecord> epicHolds() {
        return Arrays.stream(HoldKind.values()).map(kind -> hold(kind.value(), epicActs(kind))).toList();
    }

    private static List<String> epicActs(HoldKind kind) {
        return switch (kind) {
            case STALLED -> List.of("retry", "recycle", "cancel_epic");
            case OVERDUE -> List.of("observe_now", "cancel_run", "cancel_epic");
            case CONDITION -> List.of("retry", "grant", "add_credential", "raise_budget", "cancel_epic");
            case INTEGRITY_HOLD -> List.of("retry", "accept", "cancel_epic");
            case LANDING_FAILED -> List.of("retry", "show_pr", "cancel_epic");
            case HELD -> List.of("retry", "cancel_epic");
        };
    }

    private static WorkActions actions(String state, String holdKind, List<String> offered) {
        var list = new ArrayList<ActionAvailability>();
        for (var action : offered) {
            list.add(ActionAvailability.enabled(action));
        }
        return new WorkActions(name(), "plan", state, null, holdKind, null, list);
    }

    /** A free-form value of a fixture: an id, a cause or a label the menus only pass on. */
    private static String name() {
        return Generators.letterStrings(3, 12).next();
    }

    private static void assertClean(ActionsMenu menu, String context) {
        assertAll(context,
                            () -> assertEquals(new HashSet<>(triggers(menu.entries())).size(),
                                                menu.entries().size(),
                                                context + " repeats a mnemonic: " + triggers(menu.entries())),
                            () -> assertTrue(menu.entries().stream()
                                                                    .noneMatch(entry -> "a".equals(entry.trigger())),
                                                context + " uses a as a mnemonic: " + triggers(menu.entries())));
    }

    private static List<String> triggers(List<TuiMenuEntry> entries) {
        return entries.stream().map(TuiMenuEntry::trigger).toList();
    }

    @Test
    @DisplayName("every plan menu has unique mnemonics in en and de and drops nothing")
    void planMenusNeverDropOrCollide() {
        for (var locale : List.of("en", "de")) {
            assertClean(ActionMenus.plan(locale, actions("running", null, PLAN_RUNNING), null, null, null),
                                locale + " running plan");
            assertClean(ActionMenus.plan(locale, actions("pausing", null, PLAN_PAUSING), null, null, null),
                                locale + " pausing plan");
            assertClean(ActionMenus.plan(locale, actions("paused", null, PLAN_PAUSED), null, null, null),
                                locale + " paused plan");
            assertClean(ActionMenus.plan(locale, actions("waiting", null, PLAN_RUNNING), null, "Q-009", null),
                                locale + " waiting plan");
            for (var hold : planHolds()) {
                for (var offered : List.of(PLAN_RUNNING, PLAN_PAUSING, PLAN_PAUSED)) {
                    assertClean(ActionMenus.plan(locale, actions("held", hold.kind(), offered), hold, null, null),
                                        locale + " held plan " + hold.kind() + " " + offered);
                }
            }
        }
    }

    @Test
    @DisplayName("the acts of an overdue hold have a text and a one-letter key in en and de (TE-160)")
    void overdueActsHaveTextsAndKeys() {
        var hold = hold("overdue", List.of("observe_now", "cancel_run", "end_plan"));
        var english = ActionMenus.plan("en", actions("held", "overdue", PLAN_RUNNING), hold, null, null).entries();
        var german = ActionMenus.plan("de", actions("held", "overdue", PLAN_RUNNING), hold, null, null).entries();
        assertAll(
                            () -> assertEquals(List.of("c", "i", "x"), triggers(english).subList(0, 3)),
                            () -> assertEquals(List.of("Check again now", "Cancel the CI run…", "End the plan…"),
                                                english.stream().map(TuiMenuEntry::label).toList().subList(0, 3)),
                            () -> assertEquals(List.of("j", "l", "x"), triggers(german).subList(0, 3)),
                            () -> assertEquals(List.of("Prüfe jetzt erneut", "Brich den CI-Lauf ab…",
                                                                    "Beende den Plan…"),
                                                german.stream().map(TuiMenuEntry::label).toList().subList(0, 3)));
    }

    @Test
    @DisplayName("an overdue epic offers the two acts of its wait beside its cancel")
    void overdueEpicOffersItsActs() {
        var labels = new ActionMenus.EpicLabels(name(), List.of(), true, 0, 1, 2);
        var menu = ActionMenus.epic("en", actions("held", "overdue", EPIC_ACTIONS),
                            hold("overdue", List.of("observe_now", "cancel_run", "cancel_epic")), labels, null);
        assertEquals(List.of("observe_now", "cancel_run", "cancel_epic"),
                            menu.entries().stream().map(TuiMenuEntry::action).toList().subList(0, 3));
    }

    @Test
    @DisplayName("every epic menu has unique mnemonics in en and de and drops nothing")
    void epicMenusNeverDropOrCollide() {
        var labels = new ActionMenus.EpicLabels("next", List.of(), true, 0, 1, 2);
        for (var locale : List.of("en", "de")) {
            assertClean(ActionMenus.epic(locale, actions("running", null, EPIC_ACTIONS), null, labels, null),
                                locale + " running epic");
            for (var hold : epicHolds()) {
                assertClean(ActionMenus.epic(locale, actions("held", hold.kind(), EPIC_ACTIONS), hold, labels, null),
                                    locale + " epic hold " + hold.kind());
            }
            assertClean(ActionMenus.ended(locale, "p", "p", null), locale + " ended");
            assertClean(ActionMenus.landing(locale, "l", "removal", null), locale + " landing");
        }
    }

    @Test
    @DisplayName("every explorer menu has unique mnemonics, never uses a, and enrol again is not a")
    void explorerMenusNeverUseA() {
        for (var locale : List.of("en", "de")) {
            for (var readiness : ProjectReadiness.values()) {
                var project = new EnrolledProject("p", "p", null, readiness,
                                    readiness == ProjectReadiness.SETUP_NEEDS ? "credential sonar" : null,
                                    0, 0, 0, null, false, readiness == ProjectReadiness.RELEASED, null);
                for (var open : List.of(List.<ProjectOpenEntry>of(),
                                    List.of(new ProjectOpenEntry("ent-1", "plan", 2)))) {
                    var entries = ProjectsExplorerActions.forProject(locale, project, open);
                    var seen = new HashSet<String>();
                    for (var entry : entries) {
                        assertTrue(seen.add(entry.trigger()), locale + " " + readiness + " repeats "
                                            + entry.trigger() + " in " + triggers(entries));
                        assertNotEquals("a", entry.trigger(), locale + " " + readiness + " uses a");
                    }
                }
            }
            var added = ProjectsExplorerActions.forBeingAdded(locale);
            assertTrue(added.stream().noneMatch(entry -> "a".equals(entry.trigger())), locale + " being added uses a");
        }
        assertTrue(TuiKeyRegistry.bindings(TuiLevel.Kind.PROJECTS).stream()
                                                .noneMatch(binding -> binding.action() == TuiKeyAction.ENROL_AGAIN
                                                                    && "a".equals(binding.trigger())),
                            "the explorer binds enrol again to a");
    }
}
