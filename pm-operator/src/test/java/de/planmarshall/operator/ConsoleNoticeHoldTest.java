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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import de.planmarshall.api.decision.DecisionRoutes;
import de.planmarshall.api.decision.DecisionScope;
import de.planmarshall.operator.ConsoleNoticeHold.Held;
import de.planmarshall.operator.ConsoleNoticeHold.Item;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The hold of what the event stream prints while a line dialogue reads
 * ({@code 04-console.adoc}, <em>A Question During a Dialogue</em>).
 */
@EnableGeneratorController
@DisplayName("The hold of notices during a dialogue")
class ConsoleNoticeHoldTest {

    private ConsoleNoticeHold hold;
    private List<String> printed;

    @BeforeEach
    void setUp() {
        hold = new ConsoleNoticeHold();
        printed = new ArrayList<>();
    }

    @Test
    @DisplayName("outside a dialogue a line is printed at once and nothing is kept")
    void printsAtOnceOutsideADialogue() {
        var line = line();

        hold.offer(Held.notice(line, null), printed::add);
        hold.leave("en", printed::add);

        assertAll(
                            () -> assertFalse(hold.isActive()),
                            () -> assertEquals(List.of(line), printed)
        );
    }

    @Test
    @DisplayName("during a dialogue nothing is printed, and its end prints what was held in the order it arrived")
    void holdsUntilTheDialogueEnds() {
        var first = line();
        var second = line();
        var codeLines = List.of(line(), line());

        hold.enter();
        hold.offer(Held.notice(first, null), printed::add);
        hold.offer(Held.own(codeLines), printed::add);
        hold.offer(Held.notice(second, null), printed::add);
        var during = List.copyOf(printed);
        hold.leave("en", printed::add);

        assertAll(
                            () -> assertTrue(during.isEmpty(), during.toString()),
                            () -> assertEquals(List.of(first, codeLines.get(0), codeLines.get(1), second), printed),
                            () -> assertFalse(hold.isActive())
        );
    }

    @ParameterizedTest(name = "{0} held notices in {1}")
    @CsvSource(delimiter = '|', value = {
                        "7|en|2 more notices arrived during the dialogue and are not shown here. needs lists what waits for you.",
                        "6|en|1 more notice arrived during the dialogue and is not shown here. needs lists what waits for you.",
                        "7|de|2 weitere Hinweise kamen w\u00e4hrend des Dialogs und stehen hier nicht. needs listet, was auf dich wartet.",
                        "6|de|1 weiterer Hinweis kam w\u00e4hrend des Dialogs und steht hier nicht. needs listet, was auf dich wartet."})
    @DisplayName("the first five held notices are printed and one line names how many more were held")
    void printsFiveAndNamesTheRest(int count, String locale, String expectedLine) {
        var notices = IntStream.range(0, count).mapToObj(_ -> line()).toList();

        hold.enter();
        notices.forEach(notice -> hold.offer(Held.notice(notice, null), printed::add));
        hold.leave(locale, printed::add);

        var expected = new ArrayList<>(notices.subList(0, ConsoleNoticeHold.MAX_NOTICES));
        expected.add(expectedLine);
        assertEquals(expected, printed);
    }

    @Test
    @DisplayName("five held notices are printed with no further line")
    void fiveNoticesNeedNoFurtherLine() {
        var notices = IntStream.range(0, ConsoleNoticeHold.MAX_NOTICES).mapToObj(_ -> line()).toList();

        hold.enter();
        notices.forEach(notice -> hold.offer(Held.notice(notice, null), printed::add));
        hold.leave("en", printed::add);

        assertEquals(notices, printed);
    }

    @Test
    @DisplayName("the console's own lines are always printed and do not count as notices")
    void ownLinesAreNeverCounted() {
        var notices = IntStream.range(0, ConsoleNoticeHold.MAX_NOTICES + 1).mapToObj(_ -> line()).toList();
        var paired = line();
        var connection = line();

        hold.enter();
        hold.offer(Held.own(List.of(paired)), printed::add);
        notices.forEach(notice -> hold.offer(Held.notice(notice, null), printed::add));
        hold.offer(Held.own(List.of(connection)), printed::add);
        hold.leave("en", printed::add);

        assertAll(
                            () -> assertEquals(paired, printed.getFirst()),
                            () -> assertEquals(notices.subList(0, ConsoleNoticeHold.MAX_NOTICES),
                                                printed.subList(1, 1 + ConsoleNoticeHold.MAX_NOTICES)),
                            () -> assertEquals(connection, printed.get(1 + ConsoleNoticeHold.MAX_NOTICES)),
                            () -> assertTrue(printed.getLast().startsWith("1 more notice arrived"), printed.getLast()),
                            () -> assertFalse(printed.contains(notices.getLast()), "the sixth notice is named, not printed")
        );
    }

    @Test
    @DisplayName("a notice about the item the dialogue answered is dropped, the same id in another scope stays")
    void dropsOnlyTheAnsweredItem() {
        var id = "Q-" + Generators.integers(100, 999).next();
        var plan = Generators.letterStrings(4, 10).next();
        var otherPlan = plan + "-" + Generators.letterStrings(2, 4).next();
        var answered = line();
        var sameIdElsewhere = line();
        var unnamed = line();

        hold.enter();
        hold.offer(Held.notice(answered, item(plan, id)), printed::add);
        hold.offer(Held.notice(sameIdElsewhere, item(otherPlan, id)), printed::add);
        hold.offer(Held.notice(unnamed, null), printed::add);
        hold.answered(item(plan, id).path());
        hold.leave("en", printed::add);

        assertEquals(List.of(sameIdElsewhere, unnamed), printed);
    }

    @Test
    @DisplayName("a dropped notice does not count towards the five")
    void droppedNoticeIsNotCounted() {
        var item = item(Generators.letterStrings(4, 10).next(), "Q-" + Generators.integers(100, 999).next());
        var others = IntStream.range(0, ConsoleNoticeHold.MAX_NOTICES).mapToObj(_ -> line()).toList();

        hold.enter();
        hold.offer(Held.notice(line(), item), printed::add);
        others.forEach(notice -> hold.offer(Held.notice(notice, null), printed::add));
        hold.answered(item.path());
        hold.leave("en", printed::add);

        assertEquals(others, printed);
    }

    @Test
    @DisplayName("an answer recorded outside a dialogue, or in an earlier one, drops nothing later")
    void anAnswerHoldsForItsOwnDialogueOnly() {
        var item = item(Generators.letterStrings(4, 10).next(), "Q-" + Generators.integers(100, 999).next());
        var notice = line();

        hold.answered(item.path());
        hold.enter();
        hold.answered(item.path());
        hold.leave("en", printed::add);
        hold.enter();
        hold.offer(Held.notice(notice, item), printed::add);
        hold.leave("en", printed::add);

        assertEquals(List.of(notice), printed);
    }

    @Test
    @DisplayName("a dialogue inside a dialogue ends without printing; the outer end prints")
    void nestedDialoguesPrintAtTheOuterEnd() {
        var notice = line();

        hold.enter();
        hold.enter();
        hold.offer(Held.notice(notice, null), printed::add);
        hold.leave("en", printed::add);
        var afterInner = List.copyOf(printed);
        var stillActive = hold.isActive();
        hold.leave("en", printed::add);

        assertAll(
                            () -> assertTrue(afterInner.isEmpty(), afterInner.toString()),
                            () -> assertTrue(stillActive),
                            () -> assertEquals(List.of(notice), printed),
                            () -> assertFalse(hold.isActive())
        );
    }

    @Test
    @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    @DisplayName("a line that arrives while dialogues end is printed exactly once, never before an earlier one")
    void nothingIsLostOrPrintedTwiceWhileADialogueEnds() throws Exception {
        var offered = 2_000;
        var out = Collections.synchronizedList(new ArrayList<String>());
        var started = new CountDownLatch(1);
        var stream = Thread.ofPlatform().start(() -> {
            started.countDown();
            for (int index = 0; index < offered; index++) {
                hold.offer(Held.own(List.of(Integer.toString(index))), out::add);
            }
        });
        assertTrue(started.await(10, TimeUnit.SECONDS));

        // Dialogues open and end as fast as they can while the stream offers its lines, so that
        // ends race with arrivals; the console's own lines are used because every one is printed.
        while (stream.isAlive()) {
            hold.enter();
            hold.leave("en", out::add);
        }
        stream.join();

        assertEquals(IntStream.range(0, offered).mapToObj(Integer::toString).toList(), List.copyOf(out),
                            "every line once, in the order it arrived");
    }

    private static Item item(String plan, String id) {
        return new Item(DecisionRoutes.decision(DecisionScope.PLAN, plan, id));
    }

    private static String line() {
        return Generators.letterStrings(6, 16).next();
    }
}
