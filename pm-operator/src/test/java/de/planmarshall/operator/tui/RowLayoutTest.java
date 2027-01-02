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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The composition rules of {@link RowLayout}: the grid's columns, the facts giving way first, the
 * title keeping its text, the id never cut, and the roles each cell carries. The row's content is
 * input and comes from {@link Generators}; the expected wording and the widths are the contract
 * and stay literal.
 */
@DisplayName("RowLayout")
@EnableGeneratorController
class RowLayoutTest {

    private static String text(List<TuiSegment> segments) {
        var text = new StringBuilder();
        for (var segment : segments) {
            text.append(segment.text());
        }
        return text.toString();
    }

    private static Style.@Nullable Role roleOf(List<TuiSegment> segments, String part) {
        for (var segment : segments) {
            if (segment.text().contains(part)) {
                return segment.role();
            }
        }
        return null;
    }

    private static RowLayout row(String need, String title, String facts) {
        return RowLayout.builder()
                            .need(need)
                            .state("✓ done", Style.Role.DONE)
                            .title(title)
                            .facts(facts)
                            .build();
    }

    private static String word() {
        return Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
    }

    @Test
    @DisplayName("the grid pads the fixed cells and keeps the title and the facts")
    void gridPadsTheCells() {
        var need = "! " + word();
        var title = word() + " " + word();
        var facts = word() + " · " + Generators.integers(1, 9).next();
        var drawn = text(row(need, title, facts).compose(120, true));
        assertAll(
                            () -> assertTrue(drawn.startsWith(need), drawn),
                            () -> assertTrue(drawn.contains("✓ done"), drawn),
                            () -> assertTrue(drawn.contains(title), drawn),
                            () -> assertTrue(drawn.contains(facts), drawn),
                            () -> assertTrue(drawn.indexOf(title) >= 25, drawn));
    }

    @Test
    @DisplayName("the facts give way first, the title keeps its text")
    void factsGiveWayFirst() {
        var title = word() + " " + word();
        var facts = word() + " · " + word() + " · " + word() + " · " + word() + " · " + word();
        var drawn = text(RowLayout.builder().title(title).facts(facts).build().compose(60, true));
        assertAll(
                            () -> assertTrue(drawn.contains(title), drawn),
                            () -> assertTrue(drawn.contains("\u2026"), "the facts are cut: " + drawn),
                            () -> assertFalse(drawn.contains(facts), drawn));
    }

    @Test
    @DisplayName("searchable keeps the full cells while the line fits the fixed columns")
    void searchableKeepsFullCells() {
        var planName = Generators.letterStrings(30, 40).next().toLowerCase(Locale.ROOT);
        var subject = "ended: " + Generators.letterStrings(60, 80).next().toLowerCase(Locale.ROOT) + " tail";
        var row = TuiRow.laidOut("report:rep-1",
                            RowLayout.builder()
                                                .id(planName)
                                                .title(subject)
                                                .idColumns(24)
                                                .titleColumns(44)
                                                .facts("today 11:20")
                                                .build(),
                            null);

        assertAll(
                            () -> assertTrue(row.line().contains(planName.substring(0, 20)), row.line()),
                            () -> assertFalse(row.line().contains(" tail"), row.line()),
                            () -> assertTrue(row.searchable().contains(planName), row.searchable()),
                            () -> assertTrue(row.searchable().contains(subject), row.searchable()),
                            () -> assertTrue(row.searchable().contains("today 11:20"), row.searchable()));
    }

    @Test
    @DisplayName("an indented row reserves the indent before composing")
    void indentedRowStaysWithinItsColumns() {
        var title = String.join(" ", word(), word(), word(), word(), word(), word(), word(), word());
        var layout = RowLayout.builder()
                            .label("implementer")
                            .title(title)
                            .facts("FACTS " + word())
                            .indent(8)
                            .build();
        var drawn = text(layout.compose(71, true));

        assertAll(
                            () -> assertTrue(drawn.startsWith("        "), drawn),
                            () -> assertTrue(TuiLayout.displayWidth(drawn) <= 71, drawn));
    }

    @Test
    @DisplayName("the worker columns role, harness, model, state and plan fit at 80 columns")
    void workerColumnsFitAtEighty() {
        var label = word();
        var harness = word();
        var model = word();
        var state = word();
        var plan = word();
        var layout = RowLayout.builder()
                            .label(label)
                            .subLabel(harness)
                            .state(state, Style.Role.RUNNING)
                            .title(model)
                            .facts(plan)
                            .order(RowLayout.Kind.LABEL, RowLayout.Kind.SUB_LABEL, RowLayout.Kind.TITLE,
                                                RowLayout.Kind.STATE, RowLayout.Kind.FACTS)
                            .build()
                            .indented(8);
        var drawn = text(layout.compose(77, true));

        assertAll(
                            () -> assertTrue(TuiLayout.displayWidth(drawn) <= 77, drawn),
                            () -> assertTrue(drawn.contains(label), drawn),
                            () -> assertTrue(drawn.contains(harness), drawn),
                            () -> assertTrue(drawn.contains(model), drawn),
                            () -> assertTrue(drawn.contains(state), drawn),
                            () -> assertTrue(drawn.contains(plan), drawn));
    }

    @Test
    @DisplayName("the worker state column does not move with the facts length")
    void workerStateColumnIsIndependentOfFactsLength() {
        var label = word();
        var harness = word();
        var model = word();
        var state = word();
        var shortRow = RowLayout.builder()
                            .label(label)
                            .subLabel(harness)
                            .state(state, Style.Role.RUNNING)
                            .title(model)
                            .facts(word())
                            .order(RowLayout.Kind.LABEL, RowLayout.Kind.SUB_LABEL, RowLayout.Kind.TITLE,
                                                RowLayout.Kind.STATE, RowLayout.Kind.FACTS)
                            .build()
                            .indented(8);
        var longRow = RowLayout.builder()
                            .label(label)
                            .subLabel(harness)
                            .state(state, Style.Role.RUNNING)
                            .title(model)
                            .facts(word() + "-" + word() + "-" + word())
                            .order(RowLayout.Kind.LABEL, RowLayout.Kind.SUB_LABEL, RowLayout.Kind.TITLE,
                                                RowLayout.Kind.STATE, RowLayout.Kind.FACTS)
                            .build()
                            .indented(8);
        var shortDrawn = text(shortRow.compose(77, true));
        var longDrawn = text(longRow.compose(77, true));

        assertAll(
                            () -> assertEquals(shortDrawn.indexOf(state), longDrawn.indexOf(state),
                                                shortDrawn + " / " + longDrawn),
                            () -> assertTrue(TuiLayout.displayWidth(shortDrawn) <= 77, shortDrawn),
                            () -> assertTrue(TuiLayout.displayWidth(longDrawn) <= 77, longDrawn));
    }

    @Test
    @DisplayName("the emitted indent is bounded by the column allowance")
    void indentIsBoundedByColumns() {
        var drawn = text(RowLayout.builder().title(word()).indent(8).build().compose(4, true));

        assertEquals("    ", drawn);
    }

    @Test
    @DisplayName("the worker state column stays aligned when a row has no facts at 81 columns")
    void workerStateColumnAlignedWithoutFacts() {
        var label = word();
        var harness = word();
        var model = word();
        var state = word();
        var withFacts = RowLayout.builder()
                            .label(label)
                            .subLabel(harness)
                            .state(state, Style.Role.RUNNING)
                            .title(model)
                            .facts(word())
                            .order(RowLayout.Kind.LABEL, RowLayout.Kind.SUB_LABEL, RowLayout.Kind.TITLE,
                                                RowLayout.Kind.STATE, RowLayout.Kind.FACTS)
                            .build()
                            .indented(8);
        var withoutFacts = RowLayout.builder()
                            .label(label)
                            .subLabel(harness)
                            .state(state, Style.Role.RUNNING)
                            .title(model)
                            .order(RowLayout.Kind.LABEL, RowLayout.Kind.SUB_LABEL, RowLayout.Kind.TITLE,
                                                RowLayout.Kind.STATE, RowLayout.Kind.FACTS)
                            .build()
                            .indented(8);
        var withFactsDrawn = text(withFacts.compose(78, true));
        var withoutFactsDrawn = text(withoutFacts.compose(78, true));

        assertAll(
                            () -> assertEquals(withFactsDrawn.indexOf(state), withoutFactsDrawn.indexOf(state),
                                                withFactsDrawn + " / " + withoutFactsDrawn),
                            () -> assertTrue(TuiLayout.displayWidth(withFactsDrawn) <= 78, withFactsDrawn),
                            () -> assertTrue(TuiLayout.displayWidth(withoutFactsDrawn) <= 78, withoutFactsDrawn));
    }

    @Test
    @DisplayName("the title is cut only when nothing else gives way")
    void titleCutLast() {
        var title = String.join(" ", word(), word(), word(), word(), word(), word(), word(), word(),
                            word(), word());
        var facts = "FACTS-" + word();
        var drawn = text(RowLayout.builder().title(title).facts(facts).build().compose(30, true));
        assertAll(
                            () -> assertTrue(drawn.startsWith(title.substring(0, 5)), drawn),
                            () -> assertTrue(drawn.contains("\u2026"), drawn),
                            () -> assertFalse(drawn.contains(facts), "the facts give way: " + drawn));
    }

    @Test
    @DisplayName("a fact wider than its reserved columns is cut, and the row keeps the width")
    void reservedFactWiderThanTheReserveIsCut() {
        // One fact, wider than the columns the row reserves for the facts: the reserved prefix can
        // keep nothing, so the facts are cut from their start rather than drawn whole past the row.
        var facts = Generators.letterStrings(40, 50).next();
        var drawn = text(RowLayout.builder()
                            .title(word())
                            .facts(facts)
                            .factsReserve(4)
                            .build()
                            .compose(80, true));
        assertAll(
                            () -> assertTrue(TuiLayout.displayWidth(drawn) <= 80, drawn),
                            () -> assertTrue(drawn.contains("\u2026"), "the facts are cut: " + drawn),
                            () -> assertFalse(drawn.contains(facts), drawn));
    }

    @Test
    @DisplayName("a leading fact that is longer in the ASCII table stays whole there (CR2-072)")
    void leadingFactStaysWholeInAscii() {
        var lead = "\u00e4\u00f6\u00fc" + Generators.letterStrings(8, 12).next();
        var row = RowLayout.builder()
                            .title(Generators.letterStrings(60, 70).next())
                            .factsLedBy(lead, lead + " \u00b7 " + Generators.letterStrings(40, 50).next())
                            .build();

        var drawn = row.composePieces(60, true, true).stream().map(RowLayout.Piece::text).collect(Collectors.joining());

        assertTrue(drawn.contains(Glyphs.ascii(lead)), drawn);
    }

    @Test
    @DisplayName("a leading fact as wide as the reserve stays whole where a plain cut would end it")
    void reservedLeadingFactsStayWholeWhileTailIsCut() {
        int reserve = 12;
        var lead = Generators.letterStrings(reserve, reserve).next().toLowerCase(Locale.ROOT);
        var tail = Generators.letterStrings(40, 50).next();
        var segments = RowLayout.builder()
                            .title(Generators.letterStrings(60, 70).next())
                            .facts(List.of(
                                                TuiSegment.styled(lead, Style.Role.ATTENTION),
                                                TuiSegment.plain(" · "),
                                                TuiSegment.plain(tail)))
                            .factsReserve(reserve)
                            .build()
                            .compose(50, true);
        var drawn = text(segments);
        // The title leaves the facts exactly the reserve, the width of the lead: a cut of the whole
        // facts would take the lead's last column for its suffix.
        assertAll(
                            () -> assertTrue(TuiLayout.displayWidth(drawn) <= 50, drawn),
                            () -> assertTrue(drawn.stripTrailing().endsWith(" " + lead), drawn),
                            () -> assertTrue(segments.contains(TuiSegment.styled(lead, Style.Role.ATTENTION)), drawn));
    }

    @Test
    @DisplayName("the columns the leading fact leaves of the reserve show the beginning of the tail")
    void reservedLeadingFactsAreFollowedByTheCutTail() {
        var lead = Generators.letterStrings(8, 8).next().toLowerCase(Locale.ROOT);
        var separator = " \u00b7 ";
        var tail = Generators.letterStrings(40, 50).next();
        var drawn = text(RowLayout.builder()
                            .title(Generators.letterStrings(60, 70).next())
                            .facts(List.of(
                                                TuiSegment.styled(lead, Style.Role.ATTENTION),
                                                TuiSegment.plain(separator),
                                                TuiSegment.plain(tail)))
                            .factsReserve(lead.length() + separator.length() + 4)
                            .build()
                            .compose(50, true));
        assertAll(
                            () -> assertTrue(TuiLayout.displayWidth(drawn) <= 50, drawn),
                            () -> assertTrue(drawn.stripTrailing().endsWith(lead + separator + tail.substring(0, 3) + "\u2026"),
                                                drawn));
    }

    @Test
    @DisplayName("an empty need cell keeps its column")
    void emptyNeedKeepsItsColumn() {
        var title = word() + " " + word();
        var withNeed = text(row("! " + word(), title, "").compose(120, true));
        var withoutNeed = text(row("", title, "").compose(120, true));
        assertEquals(withNeed.indexOf(title), withoutNeed.indexOf(title), withNeed + " / " + withoutNeed);
    }

    @Test
    @DisplayName("the id is never cut for the title's sake")
    void idIsNeverCut() {
        var id = word();
        var title = word() + " " + word() + " " + word() + " " + word() + " " + word();
        var layout = RowLayout.builder()
                            .need("")
                            .state("✓ done", Style.Role.DONE)
                            .id(id)
                            .title(title)
                            .facts(word())
                            .build();
        var drawn = text(layout.compose(50, true));
        assertTrue(drawn.contains(id), drawn);
    }

    @Test
    @DisplayName("below the grid the cells are joined, not padded")
    void belowTheGridNoPadding() {
        var need = "! " + word();
        var title = word() + " " + word();
        var facts = word();
        var drawn = text(row(need, title, facts).compose(120, false));
        assertFalse(drawn.contains("  "), "no grid padding: " + drawn);
        assertTrue(drawn.startsWith(need + " ✓ done " + title + " " + facts), drawn);
    }

    @Test
    @DisplayName("two layouts with the same cells, order and reserve are equal")
    void valueEquality() {
        var title = word();
        var facts = word();
        var first = RowLayout.builder().title(title).facts(facts).build();
        var second = RowLayout.builder().title(title).facts(facts).build();
        var third = RowLayout.builder().title(title).facts(facts).factsReserve(4).build();
        assertAll(
                            () -> assertEquals(first, first),
                            () -> assertEquals(first, second),
                            () -> assertEquals(first.hashCode(), second.hashCode()),
                            () -> assertNotEquals(first, third),
                            () -> assertNotNull(first),
                            () -> assertNotEquals(first, title)
        );
    }

    @Test
    @DisplayName("the ASCII cut suffix never exceeds a tiny act or title allocation beside a whole command")
    void asciiCommandSuffixStaysWithinTheRow() {
        var command = "plan " + "p".repeat(64);
        var layout = RowLayout.builder()
                            .number("1")
                            .need("Review", Style.Role.PLACE)
                            .idField("WR-1")
                            .scope("plan")
                            .age("2 d")
                            .title("A title that yields to the whole command")
                            .command(command)
                            .build();
        var drawn = text(layout.compose(80, true, true));

        assertAll(
                            () -> assertTrue(TuiLayout.displayWidth(drawn) <= 80, drawn),
                            () -> assertTrue(drawn.endsWith(command), drawn),
                            () -> assertTrue(drawn.codePoints().noneMatch(codePoint -> codePoint > 0x7F), drawn)
        );
    }

    @Test
    @DisplayName("every cell carries its role")
    void rolesPerCell() {
        var need = "! " + word();
        var id = word();
        var title = word() + " " + word();
        var facts = word();
        var layout = RowLayout.builder()
                            .need(need)
                            .state("✓ done", Style.Role.DONE)
                            .id(id)
                            .title(title)
                            .facts(facts)
                            .build();
        var drawn = layout.compose(120, true);
        assertAll(
                            () -> assertEquals(Style.Role.ATTENTION, roleOf(drawn, need)),
                            () -> assertEquals(Style.Role.DONE, roleOf(drawn, "✓ done")),
                            () -> assertEquals(Style.Role.PLACE, roleOf(drawn, id)),
                            () -> assertEquals(Style.Role.MUTED, roleOf(drawn, facts)));
    }

    @Test
    @DisplayName("the time of a row of the route stands at the right end and is never cut; the text gives way")
    void timeStandsAtTheRightEnd() {
        var title = Generators.letterStrings(70, 90).next();
        var time = Generators.integers(1, 59).next() + " min";
        var cut = RowLayout.builder().title(title).time(time).build().compose(60, false).stream()
                            .map(TuiSegment::text).collect(Collectors.joining());
        var whole = RowLayout.builder().title("init").facts("2 of 3 tasks").time("").build().compose(60, false).stream()
                            .map(TuiSegment::text).collect(Collectors.joining());

        assertAll(
                            () -> assertEquals(60, TuiLayout.displayWidth(cut), cut),
                            () -> assertTrue(cut.endsWith("\u2026  " + time), cut),
                            () -> assertEquals("init  2 of 3 tasks", whole.stripTrailing()));
    }
}
