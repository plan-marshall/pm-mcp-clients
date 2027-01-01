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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import org.awaitility.Awaitility;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * PLAN-22 D6: the filter is drawn inside the view with Esc cancelling (TE-107), Ctrl+Z leaves and
 * restores the terminal and fg redraws (TE-105), Ctrl+C leaves the view the one way (TE-113),
 * Alt+letter is one key and never pops a level (TE-117), and PgUp/PgDn move a screen page (TE-118).
 */
@DisplayName("TuiInputTest")
class TuiInputTest {

    private static final String ACT_OUTPUT = "Open Questions of the act";

    private static TuiViewStack stack(int rows) {
        var stack = new TuiViewStack();
        var list = new ArrayList<TuiRow>();
        for (int index = 0; index < rows; index++) {
            list.add(new TuiRow("row-" + index, List.of(TuiSegment.plain("row number " + index)),
                                "details " + index, index == 0, true));
        }
        stack.replaceRoot(TuiLevel.root(TuiLevel.Kind.OVERVIEW, "Running work"), list, null);
        return stack;
    }

    private static TuiScreen screen(TuiViewStack stack) {
        return new TuiScreen("Running work", stack.level().kind(), stack.visibleRows(),
                            stack.selectedIndex(), stack.filter(), stack.helpVisible(), true, 0);
    }

    private static TuiScreenDriver.KeyHandler handler(TuiViewStack stack, List<TuiKeyAction> seen) {
        return new TuiScreenDriver.KeyHandler() {
            @Override
            public boolean handle(TuiKeyAction action) {
                seen.add(action);
                return switch (action) {
                    case MOVE_DOWN -> {
                        stack.move(1);
                        yield true;
                    }
                    case BACK -> {
                        stack.back();
                        yield true;
                    }
                    case LEAVE -> false;
                    default -> true;
                };
            }

            @Override
            public void filter(String text) {
                stack.filter(text);
            }
        };
    }

    private static void await(BooleanSupplier condition) {
        Awaitility.await().dontCatchUncaughtExceptions()
                            .atMost(Duration.ofSeconds(3))
                            .pollDelay(Duration.ZERO)
                            .pollInterval(Duration.ofMillis(20))
                            .untilAsserted(() -> assertTrue(condition.getAsBoolean(),
                                                "the view did not reach the expected state in time"));
    }

    private static void join(Thread thread) throws InterruptedException {
        thread.join(3_000L);
        assertFalse(thread.isAlive(), "the driver did not leave the view");
    }

    @Test
    @DisplayName("/ draws the filter inside the view and Esc cancels it without leaving the alternate screen")
    void filterInsideViewWithEscCancelling() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(5);
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            var driver = new TuiScreenDriver(virtual.terminal(), "en");
            var thread = new Thread(() -> {
                try {
                    driver.run(() -> screen(stack), handler(stack, seen));
                } catch (IOException exception) {
                    throw new IllegalStateException(exception);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive() && shows(virtual, "row number 4"));

            virtual.type("/row number 3");
            await(() -> virtual.screen().lines().stream().anyMatch(line -> line.startsWith("/ row number 3"))
                                && shows(virtual, "row number 3") && !shows(virtual, "row number 2"));
            assertAll(
                                () -> assertTrue(virtual.alternateScreenActive(), "the filter left the view"),
                                () -> assertEquals(1, virtual.alternation().entries(), virtual.alternation().toString()),
                                () -> assertEquals(0, virtual.alternation().exits(), virtual.alternation().toString())
            );

            virtual.type("\u001b");
            await(() -> !shows(virtual, "/ row number 3") && shows(virtual, "row number 2"));
            assertAll(
                                () -> assertTrue(virtual.alternateScreenActive()),
                                () -> assertEquals(1, virtual.alternation().entries()),
                                () -> assertEquals(0, virtual.alternation().exits())
            );
            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("/ shows the filter field at once and an Alt sequence inside it is ignored")
    void filterFieldIsShownWhileEditingAndAltIsIgnored() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(5);
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            var driver = new TuiScreenDriver(virtual.terminal(), "en");
            var thread = new Thread(() -> {
                try {
                    driver.run(() -> screen(stack), handler(stack, seen));
                } catch (IOException exception) {
                    throw new IllegalStateException(exception);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive() && shows(virtual, "row number 4"));
            virtual.type("/");
            await(() -> virtual.screen().lines().stream().anyMatch(line -> "/ \u258f".equals(line.strip())));
            virtual.type("\u001bq");
            virtual.type("x");
            await(() -> virtual.screen().lines().stream().anyMatch(line -> line.startsWith("/ x")));
            assertFalse(seen.contains(TuiKeyAction.LEAVE), seen.toString());
            virtual.type("\u001b");
            await(() -> virtual.screen().lines().stream().noneMatch(line -> line.startsWith("/ x")));
            virtual.type("q");
            join(thread);
        }
    }

    /** Runs a view whose {@code Enter} leaves it for an act that prints a line, and answers its result. */
    private static Thread viewWithAnAct(VirtualScreenTerminal virtual, TuiViewStack stack,
                        List<TuiKeyAction> seen, boolean printed, AtomicReference<TuiScreenDriver.Result> result) {
        var driver = new TuiScreenDriver(virtual.terminal(), "en");
        var keys = handler(stack, seen);
        var thread = new Thread(() -> {
            try {
                result.set(driver.run(() -> screen(stack), action -> {
                    if (action == TuiKeyAction.OPEN) {
                        seen.add(action);
                        driver.suspendFor(() -> {
                            virtual.terminal().writer().println(ACT_OUTPUT);
                            return printed;
                        });
                        return true;
                    }
                    return keys.handle(action);
                }));
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
        });
        thread.start();
        await(() -> virtual.alternateScreenActive() && shows(virtual, "row number 4"));
        return thread;
    }

    @Test
    @DisplayName("what an act printed stays until a key is pressed, and that key acts on nothing (CR2-004)")
    void printedActStaysUntilAKey() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            var result = new AtomicReference<TuiScreenDriver.Result>();
            var thread = viewWithAnAct(virtual, stack(5), seen, true, result);

            virtual.type("\r");
            await(() -> shows(virtual, "Press any key to return to the view."));

            assertAll(
                                () -> assertTrue(shows(virtual, ACT_OUTPUT), virtual.lines().toString()),
                                () -> assertFalse(virtual.alternateScreenActive(), "the view covers nothing yet"));
            virtual.type("\u001b[B");
            await(() -> virtual.alternateScreenActive() && shows(virtual, "row number 4"));
            virtual.type("q");
            join(thread);
            assertEquals(List.of(TuiKeyAction.OPEN, TuiKeyAction.LEAVE), seen, "the whole arrow key was the key");
        }
    }

    @ParameterizedTest
    @CsvSource({"[B,q,LEFT", "OP,q,LEFT", "[15~,q,LEFT", "[[E,q,LEFT", "'\u001b[5~',q,LEFT",
                        "[B,'\u0003',INTERRUPTED", "[,'\u0003',INTERRUPTED", "O,'\u0003',INTERRUPTED"})
    @DisplayName("a key pressed right after the arrow that closed the output is the view's (CR2-004)")
    void keyBehindTheArrowReachesTheView(String arrow, String next, TuiScreenDriver.Result expected) throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            var result = new AtomicReference<TuiScreenDriver.Result>();
            var thread = viewWithAnAct(virtual, stack(5), seen, true, result);
            virtual.type("\r");
            await(() -> shows(virtual, "Press any key to return to the view."));

            virtual.type("\u001b" + arrow + next);

            join(thread);
            assertEquals(expected, result.get());
            assertEquals(expected == TuiScreenDriver.Result.LEFT ? List.of(TuiKeyAction.OPEN, TuiKeyAction.LEAVE)
                                : List.of(TuiKeyAction.OPEN), seen, "no part of the first key reached the view");
        }
    }

    @Test
    @DisplayName("an act that printed nothing returns to the view without a key")
    void silentActReturnsAtOnce() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            var result = new AtomicReference<TuiScreenDriver.Result>();
            var thread = viewWithAnAct(virtual, stack(5), seen, false, result);

            virtual.type("\r");
            await(() -> seen.contains(TuiKeyAction.OPEN) && virtual.alternateScreenActive()
                                && shows(virtual, "row number 4"));
            virtual.type("q");

            join(thread);
            assertEquals(List.of(TuiKeyAction.OPEN, TuiKeyAction.LEAVE), seen);
        }
    }

    @Test
    @DisplayName("Ctrl+C while the output of an act stands ends the view as interrupted")
    void interruptAtTheOutputOfAnAct() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var result = new AtomicReference<TuiScreenDriver.Result>();
            var thread = viewWithAnAct(virtual, stack(5), new CopyOnWriteArrayList<>(), true, result);

            virtual.type("\r");
            await(() -> shows(virtual, "Press any key to return to the view."));
            virtual.type("\u0003");

            join(thread);
            assertEquals(TuiScreenDriver.Result.INTERRUPTED, result.get());
        }
    }

    @Test
    @DisplayName("Ctrl+Z restores the terminal while suspended and fg enters the view and redraws")
    void ctrlZSuspendsRestoresAndRedrawsOnResume() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(5);
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            var driver = new TuiScreenDriver(virtual.terminal(), "en");
            var suspenderCalled = new AtomicBoolean();
            var altWhileSuspended = new AtomicBoolean(true);
            var cursorWhileSuspended = new AtomicBoolean(false);
            driver.setSuspender(() -> {
                suspenderCalled.set(true);
                altWhileSuspended.set(virtual.screen().alternateScreenActive());
                cursorWhileSuspended.set(virtual.screen().cursorVisible());
            });
            var thread = new Thread(() -> {
                try {
                    driver.run(() -> screen(stack), handler(stack, seen));
                } catch (IOException exception) {
                    throw new IllegalStateException(exception);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive() && shows(virtual, "row number 4"));

            virtual.type("\u001a");
            await(() -> suspenderCalled.get() && virtual.alternateScreenActive() && shows(virtual, "row number 4"));
            assertAll(
                                () -> assertTrue(suspenderCalled.get(), "the suspender was not called"),
                                () -> assertFalse(altWhileSuspended.get(),
                                                    "the alternate screen stayed active while suspended"),
                                () -> assertTrue(cursorWhileSuspended.get(),
                                                    "the cursor stayed hidden while suspended"),
                                () -> assertTrue(virtual.alternateScreenActive(), "fg did not re-enter the view"),
                                () -> assertTrue(shows(virtual, "row number 4"), "fg did not redraw the view")
            );
            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("Ctrl+C leaves the view interrupted in the view and while the actions menu is open")
    void ctrlCLeavesViewTheSameWayInViewAndMenu() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var result = new AtomicReference<TuiScreenDriver.Result>();
            var stack = stack(5);
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            var thread = new Thread(() -> {
                try {
                    result.set(new TuiScreenDriver(virtual.terminal(), "en")
                                        .run(() -> screen(stack), handler(stack, seen)));
                } catch (IOException exception) {
                    throw new IllegalStateException(exception);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive() && shows(virtual, "row number 4"));
            virtual.type("\u0003");
            join(thread);
            assertEquals(TuiScreenDriver.Result.INTERRUPTED, result.get());
        }
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var result = new AtomicReference<TuiScreenDriver.Result>();
            var stack = stack(5);
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            var menu = TuiMenu.opening("row-0",
                                List.of(TuiMenuEntry.enabled("p", "pause", "Pause the work")));
            var thread = new Thread(() -> {
                try {
                    result.set(new TuiScreenDriver(virtual.terminal(), "en")
                                        .run(() -> new TuiScreen("Running work", stack.level().kind(),
                                                                                stack.visibleRows(), stack.selectedIndex(), "", false, true,
                                                                                0, null, menu, null),
                                                            handler(stack, seen)));
                } catch (IOException exception) {
                    throw new IllegalStateException(exception);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive() && shows(virtual, "Pause the work"));
            virtual.type("\u0003");
            join(thread);
            assertEquals(TuiScreenDriver.Result.INTERRUPTED, result.get());
        }
    }

    @Test
    @DisplayName("Alt+letter is read as one key and does not pop a level first")
    void altLetterIsOneKeyAndDoesNotPop() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(5);
            stack.push(TuiLevel.of(TuiLevel.Kind.BAND, "band", "Band"), stack.rows(), null);
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            var thread = new Thread(() -> {
                try {
                    new TuiScreenDriver(virtual.terminal(), "en")
                                        .run(() -> screen(stack), handler(stack, seen));
                } catch (IOException exception) {
                    throw new IllegalStateException(exception);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive() && shows(virtual, "row number 4"));
            virtual.type("\u001bjq");
            join(thread);
            assertAll(
                                () -> assertFalse(seen.contains(TuiKeyAction.BACK), seen.toString()),
                                () -> assertFalse(seen.contains(TuiKeyAction.MOVE_DOWN), seen.toString()),
                                () -> assertTrue(seen.contains(TuiKeyAction.LEAVE), seen.toString()),
                                () -> assertEquals(2, stack.depth(), "a level was popped")
            );
        }
    }

    @Test
    @DisplayName("PgUp and PgDn move a screen page, not a fixed ten rows")
    void pageMovesAScreenPage() {
        var page = TuiLayout.pageRows(30);
        assertEquals(26, page);
        var stack = stack(60);
        stack.page(1, page);
        assertEquals(26, stack.selectedIndex());
        stack.page(-1, page);
        assertEquals(0, stack.selectedIndex());
    }

    @Test
    @DisplayName("a page is the body's rows, one fewer under a banner")
    void pageRowsCountsTheBodyAndBanner() {
        assertAll(
                            () -> assertEquals(26, TuiLayout.pageRows(30)),
                            () -> assertEquals(25, TuiLayout.pageRows(30, "reconnecting")),
                            () -> assertEquals(20, TuiLayout.pageRows(24)),
                            () -> assertEquals(19, TuiLayout.pageRows(24, "reconnecting")));
    }

    @Test
    @DisplayName("backspace in the filter removes a supplementary character whole")
    void filterBackspaceRemovesSupplementaryCharacterWhole() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(5);
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            var filtered = new AtomicReference<String>("");
            var driver = new TuiScreenDriver(virtual.terminal(), "en");
            var base = handler(stack, seen);
            var handler = new TuiScreenDriver.KeyHandler() {
                @Override
                public boolean handle(TuiKeyAction action) {
                    return base.handle(action);
                }

                @Override
                public void filter(String text) {
                    filtered.set(text);
                    stack.filter(text);
                }
            };
            var thread = new Thread(() -> {
                try {
                    driver.run(() -> screen(stack), handler);
                } catch (IOException exception) {
                    throw new IllegalStateException(exception);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive() && shows(virtual, "row number 4"));
            virtual.type("/\ud83d\ude00");
            await(() -> "\ud83d\ude00".equals(filtered.get()));
            virtual.type("\u007f");
            await(() -> filtered.get().isEmpty());
            virtual.type("\u0003");
            join(thread);
            assertFalse(thread.isAlive());
        }
    }

    private static boolean shows(VirtualScreenTerminal virtual, String text) {
        return virtual.screen().lines().stream().anyMatch(line -> line.contains(text));
    }
}
