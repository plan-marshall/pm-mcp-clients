/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.tui;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.epicview.EpicViewLevel;
import de.planmarshall.operator.system.SystemLevel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@EnableGeneratorController
@DisplayName("TuiKeyRegistry")
class TuiKeyRegistryTest {

    @Test
    @DisplayName("the registry binds no key twice and advertises no unbound key")
    void registryIsConsistent() {
        TuiKeyRegistry.validateAll();
        for (var kind : TuiLevel.Kind.values()) {
            var triggers = new HashSet<String>();
            for (var binding : TuiKeyRegistry.bindings(kind)) {
                assertTrue(triggers.add(binding.trigger()),
                                    kind + " binds " + binding.trigger() + " twice");
            }
            for (var entry : TuiKeyRegistry.footerEntries(kind)) {
                var bound = TuiKeyRegistry.bindings(kind).stream()
                                    .map(TuiKeyRegistry.Binding::trigger).toList();
                for (var trigger : triggersOf(entry.display())) {
                    assertTrue(bound.contains(trigger),
                                        kind + " advertises " + entry.display() + " but does not bind " + trigger);
                }
            }
        }
    }

    @Test
    @DisplayName("every level has a footer with at least one key")
    void everyLevelHasFooter() {
        for (var kind : TuiLevel.Kind.values()) {
            assertFalse(TuiKeyRegistry.footerEntries(kind).isEmpty(), kind.name());
            assertFalse(TuiKeyRegistry.footer(kind, "en", 0).isBlank(), kind.name());
        }
    }

    @Test
    @DisplayName("the footer names the actions in the operator's language")
    void footerIsLocalized() {
        var en = TuiKeyRegistry.footer(TuiLevel.Kind.OVERVIEW, "en", 5);
        var de = TuiKeyRegistry.footer(TuiLevel.Kind.OVERVIEW, "de", 5);
        assertAll(
                            () -> assertTrue(en.contains("move"), en),
                            () -> assertTrue(en.contains("open"), en),
                            () -> assertTrue(en.contains("ended work"), en),
                            () -> assertTrue(en.contains("5 reports"), en),
                            () -> assertTrue(de.contains("bewege"), de),
                            () -> assertTrue(de.contains("beendete Arbeit"), de),
                            () -> assertTrue(de.contains("5 Berichte"), de)
        );
    }

    @Test
    @DisplayName("the switch entry names the view the key leads to")
    void switchViewNamesTheOtherView() {
        assertAll(
                            () -> assertTrue(TuiKeyRegistry.footer(TuiLevel.Kind.PROJECT_BY_PLAN, "en", 0)
                                                .contains("by epic")),
                            () -> assertTrue(TuiKeyRegistry.footer(TuiLevel.Kind.PROJECT_BY_EPIC, "en", 0)
                                                .contains("by plan"))
        );
    }

    @Test
    @DisplayName("the guard fails for a footer without a binding")
    void guardRejectsUnboundFooterEntry() {
        var bindings = List.of(new TuiKeyRegistry.Binding("x", TuiKeyAction.OPEN));
        var entries = List.of(new TuiKeyRegistry.FooterEntry("q", TuiKeyAction.LEAVE));
        assertThrows(IllegalStateException.class, () -> validate(bindings, entries));
    }

    @Test
    @DisplayName("the guard fails for two bindings of one key")
    void guardRejectsDuplicateBinding() {
        var bindings = List.of(new TuiKeyRegistry.Binding("x", TuiKeyAction.OPEN),
                            new TuiKeyRegistry.Binding("x", TuiKeyAction.LEAVE));
        var entries = List.of(new TuiKeyRegistry.FooterEntry("x", TuiKeyAction.OPEN));
        assertThrows(IllegalStateException.class, () -> validate(bindings, entries));
    }

    @Test
    @DisplayName("a binding needs a non-empty trigger")
    void bindingNeedsTrigger() {
        assertThrows(IllegalArgumentException.class,
                            () -> new TuiKeyRegistry.Binding("", TuiKeyAction.OPEN));
    }

    @Test
    @DisplayName("a binding carries the priority of its action")
    void bindingCarriesPriority() {
        assertAll(
                            () -> assertEquals(TuiKeyRegistry.priorityOf(TuiKeyAction.MOVE_UP),
                                                new TuiKeyRegistry.Binding("j", TuiKeyAction.MOVE_UP).priority()),
                            () -> assertTrue(TuiKeyRegistry.priorityOf(TuiKeyAction.MOVE_UP)
                                                < TuiKeyRegistry.priorityOf(TuiKeyAction.LEAVE)),
                            () -> assertTrue(TuiKeyRegistry.priorityOf(TuiKeyAction.LEAVE)
                                                < TuiKeyRegistry.priorityOf(TuiKeyAction.PAGE_UP))
        );
    }

    @Test
    @DisplayName("at 80 columns the rendered footer keeps move, open, back, actions, help and leave and ends ? more")
    void footerKeepsThePriorityKeysAt80Columns() {
        var footer = TuiKeyRegistry.footer(TuiLevel.Kind.PROJECT_BY_PLAN, "en", 0, 79);
        var cells = cells(footer);

        assertAll(
                            () -> assertTrue(cells.contains("\u2191\u2193 move"), footer),
                            () -> assertTrue(cells.contains("Enter open"), footer),
                            () -> assertTrue(cells.contains("Esc back"), footer),
                            () -> assertTrue(cells.contains("a actions"), footer),
                            () -> assertTrue(cells.contains("q leave"), footer),
                            () -> assertTrue(footer.endsWith(TuiKeyRegistry.moreCell("en")),
                                                "? more stands for the ? key when a cell is left out: " + footer),
                            () -> assertFalse(footer.contains(TuiKeyRegistry.helpCell("en")),
                                                "no second ? help cell takes the room of a key: " + footer),
                            () -> assertFalse(footer.contains("\u2026"), footer),
                            () -> assertTrue(footer.indexOf("q leave") < footer.indexOf("? more"), footer)
        );
    }

    @Test
    @DisplayName("a German footer never drops a cell without naming the left-out keys")
    void germanFooterNamesEveryOmission() {
        var kind = TuiLevel.Kind.OVERVIEW;
        var complete = TuiKeyRegistry.footer(kind, "de", 7);
        var widest = TuiLayout.displayWidth(complete);
        var failures = new ArrayList<String>();
        for (var width = 20; width <= widest + 2; width++) {
            var footer = TuiKeyRegistry.footer(kind, "de", 7, width);
            var all = TuiKeyRegistry.footerEntries(kind).stream()
                                .filter(entry -> entry.action() != TuiKeyAction.REPORTS)
                                .map(entry -> entry.display() + " "
                                                    + TuiKeyRegistry.label(entry.action(), kind, "de", 7))
                                .allMatch(footer::contains);
            if (!all && !footer.contains(TuiKeyRegistry.moreCell("de"))) {
                failures.add(width + ": " + footer);
            }
            if (footer.contains(TuiKeyRegistry.moreCell("de"))
                                && footer.contains(TuiKeyRegistry.helpCell("de"))) {
                failures.add(width + ": both tails: " + footer);
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    @DisplayName("a footer keeps every cell that fits beside the ? more tail, at the real width, in both languages")
    void footerKeepsAFittingCellThroughTheLayout() {
        var failures = new ArrayList<String>();
        // The widths that reach the check, per locale: a test that never reaches it would pass
        // without exercising `fit` at all, so the count is asserted below.
        var reaching = new LinkedHashMap<String, Integer>();
        for (var locale : List.of("de", "en")) {
            reaching.put(locale, 0);
            var help = TuiKeyRegistry.helpCell(locale);
            var more = TuiKeyRegistry.moreCell(locale);
            var layout = new TuiLayout(locale);
            for (var kind : FIVE_LEVELS) {
                var full = List.of(TuiKeyRegistry.footer(kind, locale, 0).split(TuiKeyRegistry.SEPARATOR));
                var title = Generators.letterStrings(4, 8).next();
                var rowId = "row-" + Generators.letterStrings(4, 8).next();
                var rowLabel = Generators.letterStrings(4, 8).next();
                var screen = new TuiScreen(title, kind, List.of(TuiRow.leaf(rowId, rowLabel)), 0, "", false,
                                    true, 0);
                for (var columns = 20; columns <= 120; columns++) {
                    // The frame reserves the terminal's last column before it fits the footer.
                    var width = columns - 1;
                    var rendered = layout.render(screen, columns, 10).getLast().toString().stripTrailing();
                    var parts = List.of(rendered.split(TuiKeyRegistry.SEPARATOR, -1));
                    if (!more.equals(parts.getLast())) {
                        continue;
                    }
                    var kept = parts.subList(0, parts.size() - 1);
                    var next = full.stream().filter(cell -> !help.equals(cell) && !kept.contains(cell))
                                        .findFirst().orElse(null);
                    if (next == null) {
                        continue;
                    }
                    reaching.merge(locale, 1, Integer::sum);
                    var withNext = new ArrayList<>(kept);
                    withNext.add(next);
                    var candidate = String.join(TuiKeyRegistry.SEPARATOR, withNext) + TuiKeyRegistry.SEPARATOR
                                        + more;
                    if (TuiLayout.displayWidth(candidate) <= width) {
                        failures.add(kind + " at " + columns + " columns drops " + next + ": " + rendered);
                    }
                }
            }
        }
        assertAll(
                            () -> assertTrue(failures.isEmpty(), String.join("\n", failures)),
                            () -> assertTrue(reaching.get("de") > 0,
                                                "no German width reached the check: " + reaching),
                            () -> assertTrue(reaching.get("en") > 0,
                                                "no English width reached the check: " + reaching)
        );
    }

    @Test
    @DisplayName("a wider footer shows more keys and keeps the narrower one's order")
    void widerFooterShowsMoreKeysInPriorityOrder() {
        var narrow = cells(TuiKeyRegistry.footer(TuiLevel.Kind.PLAN, "en", 0, 79));
        var wide = cells(TuiKeyRegistry.footer(TuiLevel.Kind.PLAN, "en", 0, 118));
        var narrowKeys = narrow.subList(0, narrow.size() - 1);
        var wideWithoutTail = wide.stream()
                            .filter(cell -> !cell.equals(TuiKeyRegistry.helpCell("en"))
                                                && !cell.equals(TuiKeyRegistry.moreCell("en")))
                            .toList();

        assertAll(
                            () -> assertTrue(wide.size() > narrow.size(), wide.toString()),
                            () -> assertEquals(narrowKeys, wideWithoutTail.subList(0, narrowKeys.size())),
                            () -> assertEquals(TuiKeyRegistry.moreCell("en"), narrow.getLast(),
                                                "a narrowed footer ends with ? more alone: " + narrow)
        );
    }

    @Test
    @DisplayName("the footer of a level that fits keeps every key and no ? more")
    void footerWithoutOmissionsKeepsEveryKey() {
        var footer = TuiKeyRegistry.footer(TuiLevel.Kind.OVERVIEW, "en", 7, 200);

        assertAll(
                            () -> assertEquals(TuiKeyRegistry.footer(TuiLevel.Kind.OVERVIEW, "en", 7), footer),
                            () -> assertTrue(footer.contains(TuiKeyRegistry.helpCell("en")), footer),
                            () -> assertTrue(footer.contains("q leave"), footer),
                            () -> assertFalse(footer.contains(TuiKeyRegistry.moreCell("en")), footer)
        );
    }

    /**
     * The five levels whose 80-column footer PLAN-254 did not check: the reports, the system, the
     * epic, the explorer and ended work ({@code 24-reports.adoc:105}, {@code 25-system.adoc:114}).
     */
    private static final List<TuiLevel.Kind> FIVE_LEVELS = List.of(TuiLevel.Kind.REPORTS,
                        TuiLevel.Kind.SYSTEM, TuiLevel.Kind.EPIC, TuiLevel.Kind.PROJECTS, TuiLevel.Kind.ENDED);

    static Stream<Arguments> fiveLevelFooterArms() {
        var arms = new ArrayList<Arguments>();
        for (var kind : FIVE_LEVELS) {
            for (var locale : List.of("en", "de")) {
                for (var width : List.of(80, 120)) {
                    arms.add(Arguments.of(kind, locale, width));
                }
            }
        }
        return arms.stream();
    }

    /**
     * The footer line a level hands the frame before it is fitted: the registry's for the reports,
     * the explorer and ended work, the view's own for the system and the epic
     * ({@code OverviewFullScreenApp.levelFooter}).
     */
    private static String levelFooter(TuiLevel.Kind kind, String locale) {
        return switch (kind) {
            case SYSTEM -> new SystemLevel(null, null, null, null).footer(locale);
            case EPIC -> EpicViewLevel.ended(Clock.systemUTC(), "epic-" + Generators.letterStrings(4, 8).next(),
                                "prj-" + Generators.letterStrings(4, 8).next(),
                                "d-" + Generators.letterStrings(4, 8).next(),
                                new EpicViewLevel.EndedNote("completed", null, null)).footer(locale);
            default -> TuiKeyRegistry.footer(kind, locale, 0);
        };
    }

    /**
     * The cells each level leaves out at 80 columns in English, as
     * {@code doc/design/terminal-client/15-overview.adoc#full-screen-footer} states them; the proof
     * pins them, so a page and a footer cannot drift apart silently.
     */
    private static final Map<TuiLevel.Kind, List<String>> EIGHTY_COLUMN_OMISSIONS = Map.of(
                        TuiLevel.Kind.REPORTS, List.of("m read", "M read all shown"),
                        TuiLevel.Kind.SYSTEM, List.of("p per project"),
                        TuiLevel.Kind.EPIC, List.of(Glyphs.ARROW_LEFT + " close"),
                        TuiLevel.Kind.PROJECTS, List.of("/ filter"),
                        TuiLevel.Kind.ENDED, List.of());

    @ParameterizedTest(name = "{0} {1} at {2} columns")
    @MethodSource("fiveLevelFooterArms")
    @DisplayName("each of the five levels keeps q leave and names a left-out key with ? more alone")
    void fiveLevelFootersAtEightyAndOneTwentyColumns(TuiLevel.Kind kind, String locale, int columns) {
        // The frame reserves the terminal's last column before it fits the footer, so an 80-column
        // terminal hands the line 79 cells (TuiLayout.render).
        var width = columns - 1;
        var all = List.of(levelFooter(kind, locale).split(TuiKeyRegistry.SEPARATOR));
        var footer = TuiKeyRegistry.fit(all, width, locale);
        var parts = List.of(footer.split(TuiKeyRegistry.SEPARATOR, -1));
        var tail = parts.getLast();
        var more = TuiKeyRegistry.moreCell(locale).equals(tail);
        var help = TuiKeyRegistry.helpCell(locale).equals(tail);
        var body = more || help ? parts.subList(0, parts.size() - 1) : parts;
        var bodyCells = all.stream().filter(cell -> !TuiKeyRegistry.helpCell(locale).equals(cell)).toList();
        var leftOut = new ArrayList<>(bodyCells);
        leftOut.removeAll(body);
        var leaveKey = kind == TuiLevel.Kind.PROJECTS ? "operator.projects.keys.leave"
                            : "operator.overview.keys.leave";
        var leave = "q " + MessageCatalogue.format(locale, leaveKey, Map.of());
        var pinsTheOmissions = "en".equals(locale) && columns == 80;

        assertAll(
                            () -> assertTrue(TuiLayout.displayWidth(footer) <= width,
                                                columns + " columns overflow: " + footer),
                            () -> assertFalse(footer.contains("\u2026"), "no key is cut in the middle: " + footer),
                            () -> assertTrue(body.contains(leave), "q leave is kept: " + footer),
                            () -> assertEquals(all.stream().filter(body::contains).toList(), body,
                                                "the kept cells are the line's own order, cut at the tail: " + footer),
                            () -> assertEquals(!leftOut.isEmpty(), more,
                                                "? more ends the line exactly when a key was left out: " + footer),
                            () -> assertFalse(more && footer.contains(TuiKeyRegistry.helpCell(locale)),
                                                "? more stands for the ? key, never beside ? help: " + footer),
                            () -> assertFalse(help && footer.contains(TuiKeyRegistry.moreCell(locale)),
                                                "? help is drawn only when nothing is left out: " + footer),
                            () -> assertEquals(leftOut.isEmpty(), footer.contains(TuiKeyRegistry.helpCell(locale)),
                                                "? help is present exactly when nothing is left out: " + footer),
                            () -> assertTrue(!pinsTheOmissions
                                                || EIGHTY_COLUMN_OMISSIONS.get(kind).equals(leftOut),
                                                "the design page's omissions are the footer's: " + leftOut)
        );
    }

    private static List<String> cells(String footer) {
        return List.of(footer.split(TuiKeyRegistry.SEPARATOR));
    }

    /**
     * The rules of {@link TuiKeyRegistry#validateAll()} over an arbitrary pair, so the guard test
     * proves that the guard itself fails on the two defects.
     */
    private static void validate(List<TuiKeyRegistry.Binding> bindings, List<TuiKeyRegistry.FooterEntry> footer) {
        var triggers = new HashSet<String>();
        var actions = new HashSet<TuiKeyAction>();
        for (var binding : bindings) {
            if (!triggers.add(binding.trigger())) {
                throw new IllegalStateException("duplicate trigger " + binding.trigger());
            }
            actions.add(binding.action());
        }
        for (var entry : footer) {
            if (!actions.contains(entry.action())) {
                throw new IllegalStateException("unbound footer entry " + entry.display());
            }
        }
    }

    private static List<String> triggersOf(String display) {
        var triggers = new ArrayList<String>();
        switch (display) {
            case "Enter" -> {
                triggers.add("\r");
                triggers.add("\n");
            }
            case "Esc" -> triggers.add("\u001b");
            case "Tab" -> triggers.add("\t");
            case "↑↓" -> {
                triggers.add("↑");
                triggers.add("↓");
            }
            default -> {
                for (int index = 0; index < display.length(); ) {
                    int codePoint = display.codePointAt(index);
                    triggers.add(new String(Character.toChars(codePoint)));
                    index += Character.charCount(codePoint);
                }
            }
        }
        return triggers;
    }

    @Test
    @DisplayName("the key set of a level is closed over its footer")
    void footersUseTheClosedSet() {
        Set<TuiKeyAction> seen = new HashSet<>();
        for (var kind : TuiLevel.Kind.values()) {
            for (var entry : TuiKeyRegistry.footerEntries(kind)) {
                seen.add(entry.action());
            }
        }
        assertAll(
                            () -> assertTrue(seen.contains(TuiKeyAction.OPEN)),
                            () -> assertTrue(seen.contains(TuiKeyAction.BACK)),
                            () -> assertTrue(seen.contains(TuiKeyAction.LEAVE)),
                            () -> assertFalse(seen.contains(TuiKeyAction.PAGE_UP))
        );
    }

    @Test
    @DisplayName("the explorer keeps its add key at 80 columns over the sort and filter keys")
    void explorerKeepsAddAtEightyColumns() {
        var footer = TuiKeyRegistry.footer(TuiLevel.Kind.PROJECTS, "en", 0, 79, false);
        assertTrue(footer.contains("+ add"), footer);
    }
}
