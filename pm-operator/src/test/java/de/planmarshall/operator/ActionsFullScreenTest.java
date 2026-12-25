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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.concurrent.atomic.AtomicInteger;
import org.jline.keymap.KeyMap;
import org.jline.terminal.Terminal;
import org.jline.utils.InfoCmp;

import de.planmarshall.operator.overview.OverviewFullScreenApp;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

@DisplayName("ActionsFullScreenTest (VirtualScreenTerminal)")
@EnabledOnOs({OS.MAC, OS.LINUX})
class ActionsFullScreenTest {

    private ControlFixture control;

    @BeforeEach
    void setUp() throws Exception {
        control = ControlFixture.create();
    }

    @AfterEach
    void tearDown() throws Exception {
        control.close();
    }

    @Test
    @DisplayName("a below a plan row opens its actions; Esc closes them and the row's keys wait")
    void shouldOpenPlanActionsBelowRow() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var thread = openProject(context, virtual);
            select(virtual, "Fix Relay Transport");
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Pause\u2026")
                                && ControlFixture.shows(virtual, "Plan settings\u2026"));
            var screen = virtual.screen().lines();
            assertTrue(screen.stream().anyMatch(line -> line.startsWith("      p  Pause\u2026")), screen.toString());
            assertTrue(screen.stream().anyMatch(line -> line.contains("End the plan\u2026")), screen.toString());
            assertTrue(screen.stream().anyMatch(line -> line.contains("Chat\u2026")), screen.toString());
            assertTrue(screen.stream().anyMatch(line -> line.contains("Plan settings\u2026")), screen.toString());
            // While the menu is open the view's keys do not act: Esc closes the menu, not the level.
            virtual.type("\u001b");
            ControlFixture.await(() -> !ControlFixture.shows(virtual, "Pause\u2026"));
            assertTrue(ControlFixture.shows(virtual, "by plan"));

            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Pause\u2026"));
            virtual.type("a");
            ControlFixture.await(() -> !ControlFixture.shows(virtual, "Pause\u2026"));

            virtual.type("q");
            ControlFixture.join(thread);
        }
    }

    @Test
    @DisplayName("p pauses with its point, and the view says where the plan holds")
    void shouldPause() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var out = new StringWriter();
            var thread = openProject(context, virtual, out);
            select(virtual, "Fix Relay Transport");
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Pause\u2026"));
            virtual.type("p");
            virtual.type("2\r");
            ControlFixture.await(() -> out.toString().contains("fix-relay pausing after the task"));
            assertTrue(control.requests().stream().anyMatch(
                                                    request -> request.endsWith("/api/v1/plans/fix-relay/actions/pause")),
                                control.requests().toString());
            assertTrue(control.bodies().stream().anyMatch(body -> body.contains("\"point\":\"task\"")),
                                control.bodies().toString());
            ControlFixture.await(virtual::alternateScreenActive);
            virtual.type("q");
            ControlFixture.join(thread);
        }
    }

    @Test
    @DisplayName("s starts a paused plan in place, and the row follows")
    void shouldStartInPlace() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var out = new StringWriter();
            var thread = openProject(context, virtual, out);
            select(virtual, "Relay Metrics");
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Start"));
            virtual.type("s");
            ControlFixture.await(() -> out.toString().contains("relay-metrics started"));
            assertTrue(control.requests().stream().anyMatch(
                                                    request -> request.endsWith("/api/v1/plans/relay-metrics/actions/start")),
                                control.requests().toString());
            ControlFixture.await(virtual::alternateScreenActive);
            virtual.type("q");
            ControlFixture.join(thread);
        }
    }

    @Test
    @DisplayName("a held plan shows the acts of its hold first, and an act resolves it")
    void shouldResolveHold() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var out = new StringWriter();
            var thread = openProject(context, virtual, out);
            select(virtual, "Relay Cursor Order");
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Retry now")
                                && ControlFixture.shows(virtual, "Accept the change\u2026")
                                && ControlFixture.shows(virtual, "Abort the plan\u2026"));
            virtual.type("r");
            ControlFixture.await(() -> out.toString().contains("relay-cursor-order goes on"));
            assertTrue(control.requests().stream().anyMatch(
                                                    request -> request.endsWith(
                                                                        "/api/v1/plans/relay-cursor-order/holds/H-0001/resolve")),
                                control.requests().toString());
            assertTrue(control.bodies().stream().anyMatch(body -> body.contains("\"act\":\"retry\"")),
                                control.bodies().toString());
            ControlFixture.await(virtual::alternateScreenActive);
            virtual.type("q");
            ControlFixture.join(thread);
        }
    }

    @Test
    @DisplayName("a in the plan view opens the plan's actions below the header")
    void shouldOpenActionsInPlanView() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var thread = ControlFixture.start(control.app(context, virtual,
                                OverviewFullScreenApp.InitialSelection.plan("fix-relay")), new StringWriter());
            ControlFixture.await(() -> virtual.alternateScreenActive()
                                && ControlFixture.shows(virtual, "phase execute"));
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Pause\u2026"));
            assertTrue(ControlFixture.shows(virtual, "Pause\u2026"));
            virtual.type("\u001b");
            ControlFixture.await(() -> !ControlFixture.shows(virtual, "Pause\u2026"));
            assertFalse(ControlFixture.shows(virtual, "Pause\u2026"));
            virtual.type("q");
            ControlFixture.join(thread);
        }
    }

    @Test
    @DisplayName("a on ended work offers the read-only chat alone")
    void shouldOfferEndedChatAlone() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var thread = ControlFixture.start(control.app(context, virtual,
                                OverviewFullScreenApp.InitialSelection.DEFAULT), new StringWriter());
            ControlFixture.await(() -> virtual.alternateScreenActive()
                                && ControlFixture.shows(virtual, "What needs you"));
            virtual.type("E");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Fix Relay Transport")
                                && ControlFixture.shows(virtual, "merged"));
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "has ended: its view, and a chat about it"));
            var screen = virtual.screen().lines();
            assertTrue(screen.stream().anyMatch(line -> line.contains("Chat")), screen.toString());
            assertFalse(screen.stream().anyMatch(line -> line.contains("Pause\u2026")), screen.toString());
            virtual.type("\u001b");
            ControlFixture.await(() -> !ControlFixture.shows(virtual, "has ended: its view, and a chat about it"));
            virtual.type("q");
            ControlFixture.join(thread);
        }
    }

    @Test
    @DisplayName("a on an epic row in the project's by-epic view opens its actions below that row")
    void shouldOpenEpicActionsInProject() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var thread = ControlFixture.start(control.app(context, virtual,
                                                    new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", "epic", false)),
                                new StringWriter());
            ControlFixture.await(() -> virtual.alternateScreenActive()
                                && ControlFixture.shows(virtual, "by epic"));
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Next plan: relay-reconnect-metrics"));
            var screen = virtual.screen().lines();
            assertTrue(screen.stream().anyMatch(line -> line.startsWith("      n  Next plan:")),
                                screen.toString());
            virtual.type("\u001b");
            ControlFixture.await(() -> !ControlFixture.shows(virtual, "Next plan: relay-reconnect-metrics"));
            virtual.type("q");
            ControlFixture.join(thread);
        }
    }

    @Test
    @DisplayName("a refused action names the state and what the state allows")
    void shouldRefuseAnActionTheStateDoesNotOffer() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var out = new StringWriter();
            var thread = openProject(context, virtual, out);
            select(virtual, "Relay Metrics");
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Start"));
            // The paused plan offers no pause; the menu has no entry for it, so the key is inert.
            // The arrow typed after it is seen to act, so the view has read the letter before.
            var marked = virtual.invertedRows();
            virtual.type("p");
            virtual.type(KeyMap.key(virtual.terminal(), InfoCmp.Capability.key_down));
            ControlFixture.await(() -> !marked.equals(virtual.invertedRows()));
            assertTrue(ControlFixture.shows(virtual, "Start"));
            assertEquals("", out.toString(), "no dialogue was opened");
            assertFalse(control.requests().stream().anyMatch(
                                request -> request.endsWith("/api/v1/plans/relay-metrics/actions/pause")));
            virtual.type("\u001b");
            ControlFixture.await(() -> !ControlFixture.shows(virtual, "Start"));
            virtual.type("q");
            ControlFixture.join(thread);
        }
    }


    @Test
    @DisplayName("the arrows move the menu's own selection and Enter runs the selected entry")
    void shouldNavigateTheMenu() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var out = new StringWriter();
            var thread = openProject(context, virtual, out);
            select(virtual, "Relay Metrics");
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Start"));
            virtual.type(KeyMap.key(virtual.terminal(), InfoCmp.Capability.key_down));
            virtual.type("\r");
            ControlFixture.await(() -> out.toString().contains("Abandon relay-metrics?"));
            assertFalse(control.requests().stream().anyMatch(
                                                    request -> request.endsWith("/api/v1/plans/relay-metrics/actions/start")),
                                control.requests().toString());
            // The dialogue asked its reason; an empty one is refused and nothing is sent.
            virtual.type("\r");
            ControlFixture.await(() -> out.toString().contains("The reason is required."));
            ControlFixture.await(virtual::alternateScreenActive);
            virtual.type("q");
            ControlFixture.join(thread);
        }
    }


    @Test
    @DisplayName("a on a failed alongside landing offers its acts and retries it")
    void shouldRetryLanding() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var thread = openProject(context, virtual);
            select(virtual, "landing CI failure");
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Retry now"));
            virtual.type("r");
            ControlFixture.await(() -> control.requests().stream().anyMatch(
                                request -> request.contains("/landings/remediation.ci-failure/actions/retry")));
            assertTrue(control.requests().stream().anyMatch(
                                request -> request.contains("/landings/remediation.ci-failure/actions/retry")));
            virtual.type("q");
            ControlFixture.join(thread);
        }
    }

    @Test
    @DisplayName("h in the plan menu opens the chat and an empty line leaves it")
    void shouldChatFromTheMenu() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var out = new StringWriter();
            var thread = openProject(context, virtual, out);
            select(virtual, "Fix Relay Transport");
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Chat\u2026"));
            virtual.type("h");
            ControlFixture.await(() -> out.toString().contains("The cursor is written late."));
            virtual.type("\r");
            ControlFixture.await(() -> out.toString().contains("Left the chat; it stays with fix-relay."));
            assertTrue(out.toString().contains("Left the chat; it stays with fix-relay."), out.toString());
            ControlFixture.await(virtual::alternateScreenActive);
            virtual.type("q");
            ControlFixture.join(thread);
        }
    }

    @Test
    @DisplayName("an interrupt signal at a hold's prompt ends the view with the interrupt status")
    void shouldEndTheViewOnAnInterruptedDialogue() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var out = new StringWriter();
            var app = control.app(context, virtual,
                                new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", null, false));
            var thread = ControlFixture.start(app, out);
            ControlFixture.await(() -> virtual.alternateScreenActive()
                                && ControlFixture.shows(virtual, "by plan"));
            select(virtual, "Relay Cursor Order");
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Accept the change\u2026"));
            virtual.type("i");
            ControlFixture.await(() -> out.toString().contains("y) yes"));
            assertFalse(app.interrupted(), out.toString());

            // The reader installs its interrupt handler only once it reads, so the raise repeats.
            var deadline = System.nanoTime() + 5_000_000_000L;
            while (thread.isAlive() && System.nanoTime() < deadline) {
                virtual.terminal().raise(Terminal.Signal.INT);
                ControlFixture.delay(20L);
            }
            ControlFixture.join(thread);

            assertTrue(app.interrupted(), out.toString());
            assertFalse(control.requests().stream().anyMatch(
                                                    request -> request.endsWith(
                                                                        "/api/v1/plans/relay-cursor-order/holds/H-0001/resolve")),
                                control.requests().toString());
        }
    }

    @Test
    @DisplayName("the plans verb returns 130 when the dialogue it opened is interrupted")
    void shouldReturnTheInterruptStatusFromTheVerb() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var out = new StringWriter();
            var code = new AtomicInteger(-1);
            var thread = Thread.ofPlatform().start(() -> code.set(PmOperator.execute(context,
                                new PrintWriter(out), new PrintWriter(new StringWriter()),
                                "plans", "--project", "pm-mcp-clients")));
            ControlFixture.await(() -> virtual.alternateScreenActive()
                                && ControlFixture.shows(virtual, "by plan"));
            select(virtual, "Relay Cursor Order");
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Accept the change\u2026"));
            virtual.type("i");
            ControlFixture.await(() -> out.toString().contains("y) yes"));

            var deadline = System.nanoTime() + 5_000_000_000L;
            while (thread.isAlive() && System.nanoTime() < deadline) {
                virtual.terminal().raise(Terminal.Signal.INT);
                ControlFixture.delay(20L);
            }
            ControlFixture.join(thread);

            assertEquals(130, code.get(), out.toString());
            assertFalse(control.requests().stream().anyMatch(
                                                    request -> request.endsWith(
                                                                        "/api/v1/plans/relay-cursor-order/holds/H-0001/resolve")),
                                control.requests().toString());
        }
    }

    @Test
    @DisplayName("the plan view verb returns 130 when the dialogue it opened is interrupted")
    void shouldReturnTheInterruptStatusFromThePlanViewVerb() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var out = new StringWriter();
            var code = new AtomicInteger(-1);
            var thread = Thread.ofPlatform().start(() -> code.set(PmOperator.execute(context,
                                new PrintWriter(out), new PrintWriter(new StringWriter()),
                                "plan", "fix-relay")));
            ControlFixture.await(() -> virtual.alternateScreenActive()
                                && ControlFixture.shows(virtual, "phase execute"));
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Pause\u2026"));
            virtual.type("p");
            ControlFixture.await(() -> out.toString().contains("Where does fix-relay hold?"));

            var deadline = System.nanoTime() + 5_000_000_000L;
            while (thread.isAlive() && System.nanoTime() < deadline) {
                virtual.terminal().raise(Terminal.Signal.INT);
                ControlFixture.delay(20L);
            }
            ControlFixture.join(thread);

            assertEquals(130, code.get(), out.toString());
            assertFalse(control.requests().stream().anyMatch(
                                                    request -> request.endsWith("/api/v1/plans/fix-relay/actions/pause")),
                                control.requests().toString());
        }
    }

    @Test
    @DisplayName("an interrupted plan action ends the bare pm --tui run with 130 and restores the terminal")
    void pmTuiInterruptEndsTheVerb() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(160, 45)) {
            var context = control.context(virtual);
            var out = new StringWriter();
            var code = new AtomicInteger(-1);
            var thread = Thread.ofPlatform().start(() -> code.set(PmOperator.execute(context,
                                new PrintWriter(out), new PrintWriter(new StringWriter()), "--tui")));
            ControlFixture.await(() -> virtual.alternateScreenActive()
                                && ControlFixture.shows(virtual, "What needs you"));
            for (int step = 0; step < 30; step++) {
                var selected = virtual.screen().lines().stream()
                                    .filter(line -> line.startsWith("\u203a")).findFirst().orElse("");
                if (selected.contains("Fix Relay Transport") && selected.contains("execute")) {
                    break;
                }
                var before = selected;
                virtual.type("j");
                ControlFixture.await(() -> virtual.screen().lines().stream()
                                    .filter(line -> line.startsWith("\u203a")).findFirst()
                                    .map(line -> !line.equals(before)).orElse(false));
            }
            ControlFixture.await(() -> virtual.screen().lines().stream()
                                .anyMatch(line -> line.startsWith("\u203a")
                                                    && line.contains("Fix Relay Transport") && line.contains("execute")));
            virtual.type("\r");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "phase execute"));
            virtual.type("a");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Pause\u2026"));
            virtual.type("p");
            ControlFixture.await(() -> ControlFixture.shows(virtual, "Where does fix-relay hold?"));

            var deadline = System.nanoTime() + 5_000_000_000L;
            while (thread.isAlive() && System.nanoTime() < deadline) {
                virtual.terminal().raise(Terminal.Signal.INT);
                ControlFixture.delay(20L);
            }
            ControlFixture.join(thread);

            assertEquals(StartPrompt.EXIT_INTERRUPTED, code.get(), out.toString());
            assertFalse(virtual.alternateScreenActive());
            assertTrue(virtual.screen().cursorVisible(), "the cursor stays hidden");
            assertEquals(1, virtual.screen().alternation().exits(),
                                "exit_ca_mode is sent once, not again by the restore");
        }
    }

    private Thread openProject(OperatorContext context, VirtualScreenTerminal virtual) throws Exception {
        return openProject(context, virtual, new StringWriter());
    }

    private Thread openProject(OperatorContext context, VirtualScreenTerminal virtual, StringWriter out)
                        throws Exception {
        var thread = ControlFixture.start(control.app(context, virtual,
                            new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", null, false)), out);
        ControlFixture.await(() -> virtual.alternateScreenActive()
                            && ControlFixture.shows(virtual, "by plan"));
        return thread;
    }

    private static void select(VirtualScreenTerminal virtual, String title) throws Exception {
        ControlFixture.await(() -> virtual.screen().lines().stream()
                            .anyMatch(line -> line.startsWith("\u203a")));
        for (int step = 0; step < 12; step++) {
            var current = virtual.screen().lines().stream()
                                .filter(line -> line.startsWith("\u203a"))
                                .findFirst()
                                .orElse("");
            if (current.contains(title)) {
                return;
            }
            virtual.type("j");
            ControlFixture.await(() -> virtual.screen().lines().stream()
                                .filter(line -> line.startsWith("\u203a"))
                                .findFirst()
                                .map(line -> !line.equals(current))
                                .orElse(false));
        }
        fail("the row " + title + " was not reached: " + virtual.screen().lines());
    }
}
