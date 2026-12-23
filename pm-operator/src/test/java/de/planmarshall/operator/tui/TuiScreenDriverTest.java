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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import org.awaitility.Awaitility;
import org.jline.terminal.Attributes;
import org.jline.terminal.Size;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.operator.OperatorContext;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("TuiScreenDriver")
class TuiScreenDriverTest {

    @TempDir
    Path tempDir;

    private static TuiViewStack stack(int rows) {
        var stack = new TuiViewStack();
        stack.replaceRoot(TuiLevel.root(TuiLevel.Kind.OVERVIEW, "Running work"), viewRows(rows), null);
        return stack;
    }

    private static List<TuiRow> viewRows(int count) {
        var rows = new ArrayList<TuiRow>();
        for (int index = 0; index < count; index++) {
            rows.add(new TuiRow("row-" + index, List.of(TuiSegment.plain("row number " + index)),
                                "details of row " + index, index == 0, true));
        }
        return rows;
    }

    private static TuiScreen screen(TuiViewStack stack, boolean connected) {
        return new TuiScreen("Running work \u00b7 projects", stack.level().kind(), stack.visibleRows(),
                            stack.selectedIndex(), stack.filter(), stack.helpVisible(), connected, 4);
    }

    private static TuiScreenDriver.KeyHandler handler(TuiViewStack stack) {
        return action -> {
            switch (action) {
                case MOVE_UP -> stack.move(-1);
                case MOVE_DOWN -> stack.move(1);
                case PAGE_UP -> stack.page(-1, TuiLayout.pageRows(30));
                case PAGE_DOWN -> stack.page(1, TuiLayout.pageRows(30));
                case FIRST -> stack.first();
                case LAST -> stack.last();
                case HELP -> stack.toggleHelp();
                case BACK -> stack.back();
                case LEAVE -> {
                    return false;
                }
                default -> {
                    // Open, actions, reports, and the other levels belong to later plans.
                }
            }
            return true;
        };
    }

    private static TuiScreenDriver.KeyHandler filteringHandler(TuiViewStack stack) {
        return new TuiScreenDriver.KeyHandler() {
            @Override
            public boolean handle(TuiKeyAction action) {
                return handler(stack).handle(action);
            }

            @Override
            public void filter(String text) {
                stack.filter(text);
            }
        };
    }

    private static void await(BooleanSupplier condition) {
        Awaitility.await().dontCatchUncaughtExceptions()
                            .atMost(Duration.ofSeconds(5))
                            .pollDelay(Duration.ZERO)
                            .pollInterval(Duration.ofMillis(20))
                            .untilAsserted(() -> assertTrue(condition.getAsBoolean(),
                                                "the view did not reach the expected state in time"));
    }

    private static void join(Thread thread) throws InterruptedException {
        thread.join(5_000L);
        assertFalse(thread.isAlive(), "the driver did not leave the view");
    }

    @Test
    @DisplayName("draws the view on the alternate screen and restores the terminal on q")
    void drawsAndRestores() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(5);
            virtual.type("j");
            var result = new AtomicReference<TuiScreenDriver.Result>();
            var thread = new Thread(() -> {
                try {
                    result.set(new TuiScreenDriver(virtual.terminal(), "en")
                                        .run(() -> screen(stack, true), handler(stack)));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("\u203a row number 1")));
            var active = virtual.screen();
            var text = String.join("\n", active.lines());

            assertAll(
                                () -> assertTrue(active.alternateScreenActive()),
                                () -> assertFalse(active.lines().getFirst().contains("connected"),
                                                    active.lines().getFirst()),
                                () -> assertTrue(text.contains("row number 1"), text),
                                () -> assertTrue(text.contains("details of row 1"), text),
                                () -> assertTrue(active.lines().getLast().contains("move"),
                                                    active.lines().getLast())
            );
            var selectedLine = indexOf(active.lines(), "row number 1");
            assertAll(
                                () -> assertTrue(active.lines().get(selectedLine).contains("\u203a"),
                                                    active.lines().get(selectedLine)),
                                () -> assertTrue(active.invertedRows().contains(selectedLine))
            );

            virtual.type("q");
            join(thread);
            var after = virtual.screen();
            assertAll(
                                () -> assertEquals(TuiScreenDriver.Result.LEFT, result.get()),
                                () -> assertFalse(after.alternateScreenActive()),
                                () -> assertEquals(after.alternation().entries(), after.alternation().exits()),
                                () -> assertTrue(after.cursorVisible())
            );
        }
    }

    @Test
    @DisplayName("leaves the details line out at 80 columns")
    void compactAt80Columns() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(80, 24)) {
            var stack = stack(3);
            var thread = new Thread(() -> {
                try {
                    new TuiScreenDriver(virtual.terminal(), "en")
                                        .run(() -> screen(stack, true), handler(stack));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("row number 0")));
            var text = String.join("\n", virtual.screen().lines());
            assertAll(
                                () -> assertTrue(text.contains("row number 0"), text),
                                () -> assertFalse(text.contains("details of row 0"), text)
            );
            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("the filter is drawn inside the view and Enter accepts it without leaving the alternate screen")
    void filterStaysInsideTheView() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(3);
            var thread = new Thread(() -> {
                try {
                    new TuiScreenDriver(virtual.terminal(), "en")
                                        .run(() -> screen(stack, true), filteringHandler(stack));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("row number 0")));

            virtual.type("/number 1");
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.startsWith("/ number 1"))
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("row number 1"))
                                && virtual.screen().lines().stream().noneMatch(line -> line.contains("row number 0")));
            virtual.type("\n");
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().noneMatch(line -> line.contains("row number 0"))
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("row number 1")));

            virtual.type("q");
            join(thread);
            assertEquals("number 1", stack.filter());
        }
    }

    @Test
    @DisplayName("complete escape sequences in the filter are consumed, and a lone Esc cancels the filter")
    void filterConsumesEscapeSequencesAndLoneEscCancels() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(3);
            var driver = new TuiScreenDriver(virtual.terminal(), "en");
            var thread = new Thread(() -> {
                try {
                    driver.run(() -> screen(stack, true), filteringHandler(stack));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("row number 0")));

            virtual.type("/");
            await(() -> virtual.screen().lines().stream().anyMatch(line -> line.startsWith("/")));
            virtual.type("\u001b[A");
            virtual.type("\u001bOA");
            virtual.type("\u001bq");
            virtual.type("a");
            await(() -> "a".equals(stack.filter()));
            assertAll(
                                () -> assertEquals("a", stack.filter(), "no sequence byte leaked into the filter"),
                                () -> assertTrue(stack.visibleRowCount() <= 3)
            );

            virtual.type("\u001b");
            await(() -> "".equals(stack.filter())
                                && virtual.screen().lines().stream().noneMatch(line -> line.startsWith("/")));
            virtual.type("q");
            join(thread);
            assertEquals("", stack.filter());
        }
    }

    @Test
    @DisplayName("Ctrl+Z in the filter leaves the filter, suspends the process and resumes the view")
    void filterCtrlZSuspendsAndClearsTheFilter() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(3);
            var driver = new TuiScreenDriver(virtual.terminal(), "en");
            var suspensions = new AtomicInteger();
            driver.setSuspender(suspensions::incrementAndGet);
            var thread = new Thread(() -> {
                try {
                    driver.run(() -> screen(stack, true), filteringHandler(stack));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("row number 0")));

            virtual.type("/number 1");
            await(() -> "number 1".equals(stack.filter()));
            virtual.type("\u001a");
            await(() -> "".equals(stack.filter()) && suspensions.get() == 1);
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("row number 0")));

            virtual.type("q");
            join(thread);
            assertEquals(1, suspensions.get());
        }
    }

    @Test
    @DisplayName("a key the level does not bind never reaches the handler")
    void unboundKeyIsDropped() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(3);
            var seen = new CopyOnWriteArrayList<TuiKeyAction>();
            virtual.type("eq");
            new TuiScreenDriver(virtual.terminal(), "en").run(() -> screen(stack, true), action -> {
                seen.add(action);
                return action != TuiKeyAction.LEAVE;
            });
            assertAll(
                                () -> assertFalse(seen.contains(TuiKeyAction.EPIC), seen.toString()),
                                () -> assertTrue(seen.contains(TuiKeyAction.LEAVE), seen.toString())
            );
        }
    }

    @Test
    @DisplayName("a lone Esc is resolved after a short ambiguity wait")
    void escapeHasShortAmbiguityTimeout() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var driver = new TuiScreenDriver(virtual.terminal(), "en");
            assertEquals(TuiScreenDriver.AMBIGUOUS_TIMEOUT_MILLIS, driver.keyMap(TuiLevel.Kind.OVERVIEW).getAmbiguousTimeout());
        }
    }

    /**
     * {@code doc/design/terminal-client/16-plan-view.adoc#full-screen-keys}: the keys of the
     * overview hold on the plan view too. {@code !}, {@code E}, {@code S} and {@code R} apply on
     * the plan view ({@code 15-overview.adoc#full-screen-key-registry}); {@code Tab} belongs to the
     * projects root and the project levels only and stays unbound there.
     */
    @Test
    @DisplayName("the plan view reaches what waits, ended work, the system and the reports with the overview's keys")
    void planViewHoldsTheOverviewsKeys() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var map = new TuiScreenDriver(virtual.terminal(), "en").keyMap(TuiLevel.Kind.PLAN);
            assertAll(
                                () -> assertEquals(TuiKeyAction.WAITS, map.getBound("!")),
                                () -> assertEquals(TuiKeyAction.SYSTEM, map.getBound("S")),
                                () -> assertEquals(TuiKeyAction.REPORTS, map.getBound("R")),
                                () -> assertEquals(TuiKeyAction.ENDED, map.getBound("E")),
                                () -> assertNull(map.getBound("\t"))
            );
        }
    }

    @Test
    @DisplayName("a terminal below 60 columns does not open and prints the too-narrow text")
    void tooNarrowFallsBack() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(50, 20)) {
            var stack = stack(3);
            var result = new TuiScreenDriver(virtual.terminal(), "en")
                                .run(() -> screen(stack, true), handler(stack));
            assertAll(
                                () -> assertEquals(TuiScreenDriver.Result.TOO_NARROW, result),
                                () -> assertTrue(virtual.rawOutput().contains("needs 60 columns, this terminal has 50"),
                                                    virtual.rawOutput()),
                                () -> assertFalse(virtual.alternateScreenActive()),
                                () -> assertEquals(0, virtual.alternation().entries())
            );
        }
    }

    @Test
    @DisplayName("a terminal below 20 rows does not open and prints the too-small text")
    void tooSmallFallsBack() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(80, 19)) {
            var stack = stack(3);
            var result = new TuiScreenDriver(virtual.terminal(), "en")
                                .run(() -> screen(stack, true), handler(stack));
            assertAll(
                                () -> assertEquals(TuiScreenDriver.Result.TOO_SMALL, result),
                                () -> assertTrue(virtual.rawOutput().contains("too small"), virtual.rawOutput()),
                                () -> assertFalse(virtual.alternateScreenActive()),
                                () -> assertEquals(0, virtual.alternation().entries())
            );
        }
    }

    @Test
    @DisplayName("a terminal of exactly 20 rows still draws")
    void twentyRowsDraws() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(80, 20)) {
            var stack = stack(3);
            var thread = new Thread(() -> {
                try {
                    new TuiScreenDriver(virtual.terminal(), "en")
                                        .run(() -> screen(stack, true), handler(stack));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("row number 0")));
            virtual.type("q");
            join(thread);
            assertFalse(virtual.alternateScreenActive());
        }
    }

    @Test
    @DisplayName("restores the terminal when the renderer throws")
    void restoresOnException() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var driver = new TuiScreenDriver(virtual.terminal(), "en");
            var keyHandler = handler(stack(2));
            TuiScreenDriver.Renderer failingRenderer = () -> {
                throw new IllegalStateException("rendering failed");
            };
            assertThrows(IllegalStateException.class, () -> driver.run(failingRenderer, keyHandler));
            var after = virtual.screen();
            assertAll(
                                () -> assertFalse(after.alternateScreenActive()),
                                () -> assertEquals(1, after.alternation().entries()),
                                () -> assertEquals(1, after.alternation().exits()),
                                () -> assertTrue(after.cursorVisible())
            );
        }
    }

    @Test
    @DisplayName("registers the terminal-restore hook while the view is open and removes it on a clean exit")
    void registersAndRemovesShutdownHook() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(3);
            var driver = new TuiScreenDriver(virtual.terminal(), "en");
            var thread = new Thread(() -> {
                try {
                    driver.run(() -> screen(stack, true), handler(stack));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("row number 0")));
            assertTrue(driver.shutdownHookRegistered(), "an open view must register its restore hook");

            virtual.type("q");
            join(thread);
            assertFalse(driver.shutdownHookRegistered(), "a clean exit must remove the restore hook");
        }
    }

    @Test
    @DisplayName("the shutdown hook restores the terminal once and the normal exit writes nothing more")
    void shutdownHookRestoresOnce() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(3);
            var driver = new TuiScreenDriver(virtual.terminal(), "en");
            boolean echoBefore = virtual.terminal().getAttributes().getLocalFlag(Attributes.LocalFlag.ECHO);
            var thread = new Thread(() -> {
                try {
                    driver.run(() -> screen(stack, true), handler(stack));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("row number 0")));
            assertFalse(virtual.terminal().getAttributes().getLocalFlag(Attributes.LocalFlag.ECHO),
                                "the view runs in raw mode");

            driver.restoreImmediately();
            var afterHook = virtual.screen();
            assertAll(
                                () -> assertFalse(afterHook.alternateScreenActive()),
                                () -> assertTrue(afterHook.cursorVisible()),
                                () -> assertEquals(echoBefore,
                                                    virtual.terminal().getAttributes()
                                                                        .getLocalFlag(Attributes.LocalFlag.ECHO),
                                                    "the hook restores the attributes of the terminal"),
                                () -> assertEquals(1, afterHook.alternation().entries()),
                                () -> assertEquals(1, afterHook.alternation().exits())
            );

            join(thread);
            var afterExit = virtual.screen();
            assertAll(
                                () -> assertFalse(afterExit.alternateScreenActive()),
                                () -> assertEquals(1, afterExit.alternation().exits(),
                                                    "the finally must not restore a terminal the hook restored"),
                                () -> assertFalse(driver.shutdownHookRegistered())
            );
        }
    }

    @Test
    @DisplayName("a restore before the view opened writes nothing")
    void restoreBeforeOpeningWritesNothing() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var driver = new TuiScreenDriver(virtual.terminal(), "en");

            driver.restoreImmediately();

            assertEquals("", virtual.rawOutput());
        }
    }

    @Test
    @DisplayName("a resize redraws at the new width")
    void resizeRedraws() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var stack = stack(4);
            var thread = new Thread(() -> {
                try {
                    new TuiScreenDriver(virtual.terminal(), "en")
                                        .run(() -> screen(stack, false), handler(stack));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("details of row 0")));

            int before = virtual.rawOutput().length();
            virtual.resize(80, 24);
            await(() -> virtual.rawOutput().length() > before);
            await(() -> {
                var current = virtual.screen();
                return current.lines().stream().anyMatch(line -> line.contains("row number 0"))
                                    && current.lines().stream().noneMatch(line -> line.contains("details of row 0"));
            });
            var resized = virtual.screen();
            assertAll(
                                () -> assertTrue(resized.lines().stream().noneMatch(line -> line.contains("details"))),
                                () -> assertTrue(resized.lines().stream()
                                                    .allMatch(line -> TuiLayout.displayWidth(line) <= 80)),
                                () -> assertTrue(resized.lines().getFirst().contains("reconnecting"),
                                                    resized.lines().getFirst())
            );
            virtual.type("q");
            join(thread);
        }
    }

    @Nested
    @DisplayName("canOpenFullScreen")
    class Gate {

        private OperatorContext context(boolean interactive, Map<String, String> extra) {
            var environment = new HashMap<String, String>();
            environment.put("PM_MCP_BASE", tempDir.resolve("machine").toString());
            environment.putAll(extra);
            return new OperatorContext(environment, tempDir, interactive);
        }

        private void writeMachineConfig(String json) throws IOException {
            var base = tempDir.resolve("machine");
            Files.createDirectories(base);
            Files.writeString(base.resolve("machine-config.json"), json, StandardCharsets.UTF_8);
        }

        @Test
        @DisplayName("opens on an interactive xterm that is wide enough")
        void opensOnWideInteractiveTerminal() throws Exception {
            try (var virtual = VirtualScreenTerminal.create(120, 30)) {
                assertTrue(TuiScreenDriver.canOpenFullScreen(context(true, Map.of()), virtual.terminal(),
                                    TuiLayout.MIN_COLUMNS));
            }
        }

        @Test
        @DisplayName("does not open below the minimum width")
        void refusesNarrowTerminal() throws Exception {
            try (var virtual = VirtualScreenTerminal.create(50, 20)) {
                assertFalse(TuiScreenDriver.canOpenFullScreen(context(true, Map.of()), virtual.terminal(),
                                    TuiLayout.MIN_COLUMNS));
            }
        }

        @Test
        @DisplayName("does not open below the minimum height")
        void refusesShortTerminal() throws Exception {
            try (var virtual = VirtualScreenTerminal.create(80, 19)) {
                assertFalse(TuiScreenDriver.canOpenFullScreen(context(true, Map.of()), virtual.terminal(),
                                    TuiLayout.MIN_COLUMNS));
                assertEquals(FullScreenAvailability.Reason.TOO_SMALL,
                                    TuiScreenDriver.availability(context(true, Map.of()), virtual.terminal(),
                                                        TuiLayout.MIN_COLUMNS).reason());
            }
        }

        @Test
        @DisplayName("does not open on a non-interactive process")
        void refusesNonInteractive() throws Exception {
            try (var virtual = VirtualScreenTerminal.create(120, 30)) {
                assertFalse(TuiScreenDriver.canOpenFullScreen(context(false, Map.of()), virtual.terminal(),
                                    TuiLayout.MIN_COLUMNS));
            }
        }

        @Test
        @DisplayName("does not open on a dumb terminal")
        void refusesDumbTerminal() throws Exception {
            try (var dumb = new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream())) {
                assertFalse(TuiScreenDriver.canOpenFullScreen(context(true, Map.of()), dumb,
                                    TuiLayout.MIN_COLUMNS));
            }
        }

        @Test
        @DisplayName("honours console.full_screen false and the default true")
        void honoursMachineConfiguration() throws Exception {
            try (var virtual = VirtualScreenTerminal.create(120, 30)) {
                var context = context(true, Map.of());
                assertTrue(TuiScreenDriver.canOpenFullScreen(context, virtual.terminal(), TuiLayout.MIN_COLUMNS));
                writeMachineConfig("{\"format_version\":1,\"console\":{\"full_screen\":false}}");
                assertFalse(TuiScreenDriver.canOpenFullScreen(context, virtual.terminal(), TuiLayout.MIN_COLUMNS));
                writeMachineConfig("{\"format_version\":1,\"console\":{\"full_screen\":true}}");
                assertTrue(TuiScreenDriver.canOpenFullScreen(context, virtual.terminal(), TuiLayout.MIN_COLUMNS));
                writeMachineConfig("{not json");
                assertTrue(TuiScreenDriver.canOpenFullScreen(context, virtual.terminal(), TuiLayout.MIN_COLUMNS));
                writeMachineConfig("{\"console\":\"not an object\"}");
                assertTrue(TuiScreenDriver.canOpenFullScreen(context, virtual.terminal(), TuiLayout.MIN_COLUMNS));
            }
        }

        @Test
        @DisplayName("NO_COLOR does not keep the view closed")
        void noColorStillOpens() throws Exception {
            try (var virtual = VirtualScreenTerminal.create(120, 30)) {
                assertTrue(TuiScreenDriver.canOpenFullScreen(context(true, Map.of("NO_COLOR", "1")),
                                    virtual.terminal(), TuiLayout.MIN_COLUMNS));
            }
        }

        @Test
        @DisplayName("names the first applicable reason for every refusal")
        void namesTheReason() throws Exception {
            try (var wide = VirtualScreenTerminal.create(120, 30);
                 var narrow = VirtualScreenTerminal.create(50, 20);
                 var shortTerminal = VirtualScreenTerminal.create(80, 19);
                 var dumb = new DumbTerminal(new ByteArrayInputStream(new byte[0]),
                                     new ByteArrayOutputStream())) {
                writeMachineConfig("{\"format_version\":1,\"console\":{\"full_screen\":true}}");
                assertAll(
                                    () -> assertEquals(FullScreenAvailability.open(),
                                                        TuiScreenDriver.availability(context(true, Map.of()),
                                                                            wide.terminal(), TuiLayout.MIN_COLUMNS)),
                                    () -> assertEquals(FullScreenAvailability.Reason.NON_INTERACTIVE,
                                                        TuiScreenDriver.availability(context(false, Map.of()),
                                                                            wide.terminal(), TuiLayout.MIN_COLUMNS)
                                                                            .reason()),
                                    () -> assertEquals(FullScreenAvailability.Reason.NON_INTERACTIVE,
                                                        TuiScreenDriver.availability(context(false, Map.of()),
                                                                            narrow.terminal(), TuiLayout.MIN_COLUMNS)
                                                                            .reason(),
                                                        "the terminal attachment is checked first"),
                                    () -> assertEquals(FullScreenAvailability.Reason.DUMB_TERMINAL,
                                                        TuiScreenDriver.availability(context(true, Map.of()),
                                                                            dumb, TuiLayout.MIN_COLUMNS).reason()),
                                    () -> assertEquals(FullScreenAvailability.Reason.TOO_NARROW,
                                                        TuiScreenDriver.availability(context(true, Map.of()),
                                                                            narrow.terminal(), TuiLayout.MIN_COLUMNS)
                                                                            .reason()),
                                    () -> assertEquals(FullScreenAvailability.Reason.TOO_SMALL,
                                                        TuiScreenDriver.availability(context(true, Map.of()),
                                                                            shortTerminal.terminal(),
                                                                            TuiLayout.MIN_COLUMNS).reason())
                );

                writeMachineConfig("{\"format_version\":1,\"console\":{\"full_screen\":false}}");
                assertAll(
                                    () -> assertEquals(FullScreenAvailability.Reason.CONFIGURED_OFF,
                                                        TuiScreenDriver.availability(context(true, Map.of()),
                                                                            wide.terminal(), TuiLayout.MIN_COLUMNS)
                                                                            .reason()),
                                    () -> assertEquals(FullScreenAvailability.Reason.CONFIGURED_OFF,
                                                        TuiScreenDriver.availability(context(true, Map.of()),
                                                                            narrow.terminal(), TuiLayout.MIN_COLUMNS)
                                                                            .reason(),
                                                        "the configuration is checked before the width")
                );
            }
        }
    }

    @Test
    @DisplayName("too_narrow message converts non-ASCII characters when driver is in ASCII mode")
    void tooNarrowPrintsAsciiInAsciiMode() throws Exception {
        var narrowOut = new ByteArrayOutputStream();
        try (var narrow = new DumbTerminal("narrow", "dumb",
                                 new ByteArrayInputStream(new byte[0]), narrowOut, StandardCharsets.UTF_8)) {
            narrow.setSize(Size.of(40, 24));
            var stack = stack(1);
            var driver = new TuiScreenDriver(narrow, "de", true);

            var result = driver.run(() -> screen(stack, true), handler(stack));

            assertEquals(TuiScreenDriver.Result.TOO_NARROW, result);
        }
        var bytes = narrowOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        for (int index = 0; index < bytes.length; index++) {
            int value = bytes[index] & 0xFF;
            int offset = index;
            assertTrue(value < 0x80,
                                () -> "too_narrow emitted non-ASCII byte 0x%02X at %d: %s"
                                                    .formatted(value, offset, text));
        }
    }

    private static int indexOf(List<String> lines, String needle) {
        for (int index = 0; index < lines.size(); index++) {
            if (lines.get(index).contains(needle)) {
                return index;
            }
        }
        fail("no line contains " + needle);
        return -1;
    }
}
