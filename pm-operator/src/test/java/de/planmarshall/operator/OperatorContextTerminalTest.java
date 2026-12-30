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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import picocli.CommandLine;

/**
 * The terminal ownership seam: a scoped terminal is returned while it is set, the provider is not
 * asked, and only a terminal the context created counts as owned.
 */
@DisplayName("OperatorContext terminal ownership")
@EnableGeneratorController
class OperatorContextTerminalTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("a non-interactive context builds a headless dumb terminal")
    void nonInteractiveContextBuildsHeadlessDumbTerminal() throws Exception {
        var context = new OperatorContext(Map.of(), tempDir, false);

        try (var terminal = context.createTerminal()) {
            assertAll(
                                () -> assertInstanceOf(DumbTerminal.class, terminal,
                                                    "a non-interactive context builds a DumbTerminal"),
                                () -> assertEquals(Terminal.TYPE_DUMB, terminal.getType(),
                                                    "the headless terminal is dumb"));
        }
    }

    @Test
    @DisplayName("the width of printed lines is measured without opening a terminal, whose reader would take the first key typed")
    void theWidthIsMeasuredWithoutATerminal() throws Exception {
        try (var provided = VirtualScreenTerminal.create(80, 24)) {
            var creations = new AtomicInteger();
            var named = Generators.integers(40, 90).next();
            var reported = Generators.integers(91, 200).next();
            var environment = Map.of("COLUMNS", String.valueOf(named));
            var context = new OperatorContext(environment, tempDir, true,
                                ClientEnvironment.capture(environment), () -> {
                                    creations.incrementAndGet();
                                    return provided.terminal();
                                }, null);

            context.measureTerminal();
            var withoutATerminal = context.printedColumns();
            context.measureTerminal(() -> reported);

            assertAll(
                                () -> assertEquals(0, creations.get(), "no terminal is opened to be measured"),
                                () -> assertEquals(named, withoutATerminal,
                                                    "a test run has no terminal behind its output: COLUMNS names the width"),
                                () -> assertEquals(reported, context.printedColumns(),
                                                    "the width the system reports wins over COLUMNS"));
        }
    }

    @Test
    @DisplayName("a scoped terminal wins over the provider until it is cleared")
    void scopedTerminalWinsUntilCleared() throws Exception {
        try (var borrowed = VirtualScreenTerminal.create(80, 24);
             var provided = VirtualScreenTerminal.create(80, 24)) {
            var creations = new AtomicInteger();
            var context = new OperatorContext(Map.of(), tempDir, true,
                                ClientEnvironment.capture(Map.of()), () -> {
                                    creations.incrementAndGet();
                                    return provided.terminal();
                                }, null);

            assertSame(provided.terminal(), context.createTerminal());
            assertEquals(1, creations.get());

            context.useTerminal(borrowed.terminal());
            assertSame(borrowed.terminal(), context.createTerminal());
            assertEquals(1, creations.get(), "the provider is not asked while a scope is set");

            context.clearTerminal(borrowed.terminal());
            assertSame(provided.terminal(), context.createTerminal());
            assertEquals(2, creations.get());
        }
    }

    @Test
    @DisplayName("a scoped terminal is borrowed, a provider terminal is owned")
    void borrowedAndOwned() throws Exception {
        try (var borrowed = VirtualScreenTerminal.create(80, 24);
             var provided = VirtualScreenTerminal.create(80, 24)) {
            var context = new OperatorContext(Map.of(), tempDir, true,
                                ClientEnvironment.capture(Map.of()), provided::terminal, null);

            context.useTerminal(borrowed.terminal());
            assertFalse(context.ownsTerminal(borrowed.terminal()));
            assertTrue(context.ownsTerminal(provided.terminal()));
            assertFalse(context.ownsTerminal(null));

            context.clearTerminal(borrowed.terminal());
            assertTrue(context.ownsTerminal(provided.terminal()));
        }
    }

    @Test
    @DisplayName("scopes nest, and clearing one returns the view's terminal to its outer scope")
    void scopesNest() throws Exception {
        try (var view = VirtualScreenTerminal.create(80, 24);
             var nested = VirtualScreenTerminal.create(80, 24);
             var provided = VirtualScreenTerminal.create(80, 24)) {
            var context = new OperatorContext(Map.of(), tempDir, true,
                                ClientEnvironment.capture(Map.of()), provided::terminal, null);

            context.useTerminal(view.terminal());
            context.useTerminal(nested.terminal());
            assertSame(nested.terminal(), context.createTerminal());
            assertFalse(context.ownsTerminal(view.terminal()),
                                "the outer scope's terminal is lent, not owned");

            context.clearTerminal(nested.terminal());
            assertSame(view.terminal(), context.createTerminal(),
                                "the view's scope is still set after the nested one is cleared");

            context.clearTerminal(view.terminal());
            assertSame(provided.terminal(), context.createTerminal(),
                                "the provider supplies the terminal again once every scope is cleared");
        }
    }

    @Test
    @DisplayName("clearing a terminal that is not the innermost scope is refused")
    void refusesToClearTheWrongScope() throws Exception {
        try (var view = VirtualScreenTerminal.create(80, 24);
             var nested = VirtualScreenTerminal.create(80, 24)) {
            var context = new OperatorContext(Map.of(), tempDir, true,
                                ClientEnvironment.capture(Map.of()), view::terminal, null);

            context.useTerminal(view.terminal());
            context.useTerminal(nested.terminal());
            var outer = view.terminal();

            assertThrows(IllegalStateException.class, () -> context.clearTerminal(outer),
                                "popping the outer scope would hand the nested one away");
            assertSame(nested.terminal(), context.createTerminal(), "the scopes are untouched");
        }
    }

    @Test
    @DisplayName("a lease closes the terminal only when the context owns it")
    void leaseClosesOnlyOwnedTerminals() throws Exception {
        try (var borrowed = VirtualScreenTerminal.create(80, 24);
             var provided = VirtualScreenTerminal.create(80, 24)) {
            var context = new OperatorContext(Map.of(), tempDir, true,
                                ClientEnvironment.capture(Map.of()), provided::terminal, null);

            context.useTerminal(borrowed.terminal());
            try (var lease = context.openTerminal()) {
                assertSame(borrowed.terminal(), lease.terminal());
            }
            assertFalse(borrowed.isClosed(), "a borrowed terminal is not the lease's to close");

            context.clearTerminal(borrowed.terminal());
            try (var lease = context.openTerminal()) {
                assertSame(provided.terminal(), lease.terminal());
            }
            assertTrue(provided.isClosed(), "a terminal the context created is closed with its lease");
        }
    }

    @Test
    @DisplayName("an exception in try is not masked by clearTerminal and owned terminal is closed")
    @SuppressWarnings({"java:S5778", "java:S108"})
    void clearTerminalFailureDoesNotMaskTryExceptionAndClosesOwnedTerminal() throws Exception {
        try (var outer = VirtualScreenTerminal.create(80, 24);
             var owned = VirtualScreenTerminal.create(20, 10)) {
            var context = new OperatorContext(Map.of(), tempDir, true,
                                ClientEnvironment.capture(Map.of()), owned::terminal, null);

            var cmd = new PlansCommand(context);
            var corruptingWriter = new PrintWriter(new StringWriter()) {
                @Override
                public void println(String s) {
                    context.useTerminal(outer.terminal());
                    throw new IllegalArgumentException("original error");
                }
            };
            var commandLine = new CommandLine(cmd);
            commandLine.setErr(corruptingWriter);

            var thrown = assertThrows(IllegalArgumentException.class, cmd::call);
            assertEquals("original error", thrown.getMessage());
            assertTrue(owned.isClosed(), "owned terminal is closed despite clearTerminal throwing");
        }
    }

    @Test
    @DisplayName("a lease closes the terminal it created and leaves a lent one open for its owner")
    void leaseClosesOnlyAnOwnedTerminal() throws Exception {
        try (var lent = VirtualScreenTerminal.create(80, 24);
             var owned = VirtualScreenTerminal.create(80, 24)) {
            var context = new OperatorContext(Map.of(), tempDir, true,
                                ClientEnvironment.capture(Map.of()), owned::terminal, null);

            context.useTerminal(lent.terminal());
            try (var lease = context.openTerminal()) {
                assertSame(lent.terminal(), lease.terminal());
            }
            context.clearTerminal(lent.terminal());
            assertFalse(lent.isClosed(), "the lent terminal belongs to whoever lent it");

            try (var lease = context.openTerminal()) {
                assertSame(owned.terminal(), lease.terminal());
                assertFalse(owned.isClosed(), "the terminal is open while it is leased");
            }
            assertTrue(owned.isClosed(), "the lease closes the terminal it created");
        }
    }
}
