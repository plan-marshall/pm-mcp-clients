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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.tui.TuiLayout;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Proves {@code pm-operator needs} on the {@code running-work} scenario (PLAN-36 D1).
 */
@EnableGeneratorController
@DisplayName("NeedsCommand on running-work")
class NeedsCommandTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("needs prints every item across projects in runtime order on running-work")
    void needsOnRunningWork() throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0)
                                 .scenario(StandardScenarios.RUNNING_WORK)
                                 .timing(MockTiming.ORDERED)
                                 .build())) {
            var environment = Map.of(MachinePaths.ENV_BASE, runtime.base().toString());
            var context = new OperatorContext(
                                environment,
                                tempDir,
                                true,
                                ClientEnvironment.capture(environment),
                                () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                                null
            );

            var out = new StringWriter();
            var err = new StringWriter();
            int exitCode = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "needs");

            var output = TestText.plain(out.toString());
            var error = TestText.plain(err.toString());

            assertAll(
                                () -> assertEquals(0, exitCode, "needs should exit 0, err: " + error),
                                () -> assertTrue(output.contains(MessageCatalogue.format("en", "operator.needs.title",
                                                    Map.of("total", 18))), "expected header with 18 items: " + output),
                                () -> assertTrue(output.contains("Review"), "should contain findings act: " + output),
                                () -> assertTrue(output.contains("Retry"), "should contain landing failed act"),
                                () -> assertTrue(output.contains("Release"), "should contain held act"),
                                () -> assertTrue(output.contains("Fix"), "should contain condition act"),
                                () -> assertTrue(output.contains("Restart"), "should contain stalled act"),
                                () -> assertTrue(output.contains("Accept"), "should contain integrity hold act"),
                                () -> assertTrue(output.contains("Answer"), "should contain waits for you act"),
                                () -> assertTrue(output.contains("Waive"), "should contain waiver act"),
                                () -> assertTrue(output.contains("Decide"), "should contain decision act"),
                                () -> assertTrue(output.contains("Clean up"), "should contain cleanup due act"),
                                () -> assertTrue(output.contains("Renew"), "should contain credential act"),
                                () -> assertTrue(output.contains("Set up"), "should contain setup act"),
                                () -> assertTrue(output.contains("cleanup"), "should contain command cleanup"),
                                () -> assertTrue(output.contains("credentials"), "should contain command credentials"),
                                () -> assertTrue(output.contains("project setup"), "should contain command project setup")
            );
            // Every kind the scenario serves is named by the catalogue's own label of its row. The overdue hold
            // (control.overdue) and the short disk with the refused kit item (system.disk-short of
            // reports-and-system) are states of their own, so that the counts of this list stay.
            var elsewhere = EnumSet.of(NeedsOperatorKind.OTHER, NeedsOperatorKind.OVERDUE,
                                NeedsOperatorKind.DISK_SHORT, NeedsOperatorKind.KIT_REFUSED);
            for (var kind : EnumSet.complementOf(elsewhere)) {
                assertTrue(output.contains(rowLabel(kind)), "should contain the " + kind + " row: " + output);
            }

            // The same group order as the overview numbers its rows in (CR2-064)
            int idxDecision = output.indexOf(rowLabel(NeedsOperatorKind.DECISION));
            int idxFindings = output.indexOf(rowLabel(NeedsOperatorKind.FINDINGS));
            int idxLanding = output.indexOf(rowLabel(NeedsOperatorKind.LANDING_FAILED));
            int idxHeld = output.indexOf(rowLabel(NeedsOperatorKind.HELD));
            int idxSetup = output.indexOf(rowLabel(NeedsOperatorKind.SETUP));
            int idxCredential = output.indexOf(rowLabel(NeedsOperatorKind.CREDENTIAL));

            assertTrue(idxDecision < idxFindings, "Decide precedes Review");
            assertTrue(idxFindings < idxLanding, "findings should precede landing failed");
            assertTrue(idxLanding < idxHeld, "Review precedes Unblock");
            assertTrue(idxHeld < idxSetup, "Unblock precedes This machine");
            assertTrue(idxHeld < idxCredential, "Unblock precedes This machine's credential");
            assertTrue(!output.contains("acts on line"), "a shell run prints no console number hint: " + output);
        }
    }

    /**
     * @param kind the kind of a row
     * @return the start of the row as the list prints it: the mark and the catalogue's label
     */
    private static String rowLabel(NeedsOperatorKind kind) {
        return MessageCatalogue.format("en", "operator.overview.act." + kind.value(), Map.of());
    }

    @Test
    @DisplayName("needs --json outputs JSON payload of needs-operator page")
    void needsJson() throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0)
                                 .scenario(StandardScenarios.RUNNING_WORK)
                                 .timing(MockTiming.ORDERED)
                                 .build())) {
            var environment = Map.of(MachinePaths.ENV_BASE, runtime.base().toString());
            var context = new OperatorContext(
                                environment,
                                tempDir,
                                true,
                                ClientEnvironment.capture(environment),
                                () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                                null
            );

            var out = new StringWriter();
            var err = new StringWriter();
            int exitCode = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "needs", "--json");

            var output = out.toString();
            assertEquals(0, exitCode, "needs --json should exit 0");
            assertTrue(output.contains("\"total\":18") || output.contains("\"total\": 18"), "expected JSON with total 18");
            assertTrue(output.contains("\"items\":"), "expected items array in JSON");
        }
    }

    @Test
    @DisplayName("console alias ! dispatches to needs")
    void consoleAliasExclamation() throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0)
                                 .scenario(StandardScenarios.RUNNING_WORK)
                                 .timing(MockTiming.ORDERED)
                                 .build())) {
            var environment = Map.of(MachinePaths.ENV_BASE, runtime.base().toString());
            var inStream = new ByteArrayInputStream("!\nexit\n".getBytes(StandardCharsets.UTF_8));
            var outStream = new ByteArrayOutputStream();
            var context = new OperatorContext(
                                environment,
                                tempDir,
                                true,
                                ClientEnvironment.capture(environment),
                                () -> new DumbTerminal(inStream, outStream),
                                null
            );

            var out = new StringWriter();
            var err = new StringWriter();
            int exitCode = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err));

            var consoleOutput = outStream.toString(StandardCharsets.UTF_8);
            assertEquals(0, exitCode, "console should exit 0");
            assertTrue(consoleOutput.contains("Needs you · 18"), "console ! should execute needs: " + consoleOutput);
        }
    }

    @Test
    @DisplayName("needs prints empty message when nothing waits")
    void needsEmpty() throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0)
                                 .scenario(StandardScenarios.RUNNING_WORK + "#overview.empty")
                                 .timing(MockTiming.ORDERED)
                                 .build())) {
            var environment = Map.of(MachinePaths.ENV_BASE, runtime.base().toString());
            var context = new OperatorContext(
                                environment,
                                tempDir,
                                true,
                                ClientEnvironment.capture(environment),
                                () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                                null
            );

            var out = new StringWriter();
            var err = new StringWriter();
            int exitCode = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "needs");

            assertEquals(0, exitCode);
            var output = out.toString().strip();
            assertEquals(MessageCatalogue.format("en", "operator.needs.empty", Map.of()), output,
                                "an empty list says so, and nothing else: " + output);
        }
    }

    @Test
    @DisplayName("needs names the end of the loaded pages as Show more, never a silent cut")
    void needsShowsMoreWhenTheRuntimeHasMore() throws Exception {
        var context = new OperatorContext(
                            Map.of(),
                            tempDir,
                            true,
                            ClientEnvironment.capture(Map.of()),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                            null
        );
        var decisionId = "Q-" + Generators.integers(1, 99).next();
        var page = "{\"page\":1,\"total_pages\":2,\"has_newer\":false,\"has_older\":true,\"total\":3,"
                            + "\"items\":[{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/" + decisionId + "\",\"blocks\":\"plan\"}]}";
        NeedsCommand.RuntimeSender sender = req -> new HttpResponse(200, "application/json",
                            page.getBytes(StandardCharsets.UTF_8));

        var withMore = new StringWriter();
        assertEquals(0, new NeedsCommand(context).executeNeeds(sender, new PrintWriter(withMore), "en"));
        assertTrue(withMore.toString().contains("Show more"), withMore.toString());

        var lastPage = page.replace("\"has_older\":true", "\"has_older\":false");
        NeedsCommand.RuntimeSender single = req -> new HttpResponse(200, "application/json",
                            lastPage.getBytes(StandardCharsets.UTF_8));
        var withoutMore = new StringWriter();
        assertEquals(0, new NeedsCommand(context).executeNeeds(single, new PrintWriter(withoutMore), "en"));
        assertFalse(withoutMore.toString().contains("Show more"), withoutMore.toString());
    }

    @Test
    @DisplayName("shows a page that holds one item without blocks, that row with the unknown word, never a refused page")
    void needsShowsAnItemWithoutBlocks() throws Exception {
        var context = new OperatorContext(
                            Map.of(),
                            tempDir,
                            true,
                            ClientEnvironment.capture(Map.of()),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                            null
        );
        var decisionId = "Q-" + Generators.integers(1, 99).next();
        var json = ("{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,\"total\":1,"
                            + "\"items\":[{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/" + decisionId + "\"}]}")
                            .getBytes(StandardCharsets.UTF_8);
        NeedsCommand.RuntimeSender sender = req -> new HttpResponse(200, "application/json", json);
        var out = new StringWriter();

        assertEquals(0, new NeedsCommand(context).executeNeeds(sender, new PrintWriter(out), "en"));

        var text = out.toString();
        assertAll(
                            () -> assertTrue(text.contains("Decide"), text),
                            () -> assertTrue(text.contains("answer " + decisionId), text),
                            () -> assertFalse(text.contains("blocks the plan"), text));
    }

    @Test
    @DisplayName("a page past the last one names the page and what waits, never that nothing waits")
    void needsPageBeyondTheEnd() throws Exception {
        var context = new OperatorContext(
                            Map.of(),
                            tempDir,
                            true,
                            ClientEnvironment.capture(Map.of()),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                            null
        );
        var pageNum = Generators.integers(2, 9).next();
        var totalItems = Generators.integers(10, 50).next();
        var json = ("{\"page\":" + pageNum + ",\"total_pages\":1,\"has_newer\":true,\"has_older\":false,\"total\":" + totalItems
                            + ",\"items\":[]}").getBytes(StandardCharsets.UTF_8);
        var requested = new AtomicReference<String>();
        NeedsCommand.RuntimeSender sender = req -> {
            requested.set(req.target());
            return new HttpResponse(200, "application/json", json);
        };
        var command = new NeedsCommand(context);
        command.page = pageNum;

        var english = new StringWriter();
        var german = new StringWriter();
        assertEquals(0, command.executeNeeds(sender, new PrintWriter(english), "en"));
        assertEquals(0, command.executeNeeds(sender, new PrintWriter(german), "de"));

        assertAll(
                            () -> assertEquals("Page " + pageNum + " is past the end: " + totalItems + " items wait on 1 page; needs shows the first.",
                                                english.toString().strip()),
                            () -> assertEquals("Seite " + pageNum + " liegt hinter dem Ende: " + totalItems + " Einträge warten auf 1 Seite; needs zeigt die erste.",
                                                german.toString().strip()),
                            () -> assertFalse(english.toString().contains(
                                                                    MessageCatalogue.format("en", "operator.needs.empty", Map.of())),
                                                english.toString()),
                            () -> assertTrue(requested.get().endsWith("?page=" + pageNum), requested.get())
        );
    }

    @Test
    @DisplayName("executeNeeds throws OperatorRefusedException when status is not 200")
    void executeNeedsRefused() {
        var context = new OperatorContext(
                            Map.of(),
                            tempDir,
                            true,
                            ClientEnvironment.capture(Map.of()),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                            null
        );
        var cmd = new NeedsCommand(context);
        var writer = new PrintWriter(new StringWriter());
        NeedsCommand.RuntimeSender sender = req -> new HttpResponse(500, null, new byte[0]);
        assertThrows(OperatorRefusedException.class,
                            () -> cmd.executeNeeds(sender, writer, "en"));
    }

    @Test
    @DisplayName("needs renders the title of the operator's language, never another one")
    void needsTitleInTheOperatorLanguage() throws Exception {
        var context = new OperatorContext(
                            Map.of(),
                            tempDir,
                            true,
                            ClientEnvironment.capture(Map.of()),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                            null
        );
        var json = ("{\"page\":1,\"total_pages\":1,\"has_older\":false,\"total\":1,"
                            + "\"items\":[{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/Q-1\","
                            + "\"blocks\":\"plan\"}]}").getBytes(StandardCharsets.UTF_8);
        NeedsCommand.RuntimeSender sender = req -> new HttpResponse(200, "application/json", json);

        var english = new StringWriter();
        assertEquals(0, new NeedsCommand(context).executeNeeds(sender, new PrintWriter(english), "en"));
        assertTrue(english.toString().contains(MessageCatalogue.format("en", "operator.needs.title",
                            Map.of("total", 1))), english.toString());

        var german = new StringWriter();
        assertEquals(0, new NeedsCommand(context).executeNeeds(sender, new PrintWriter(german), "de"));
        assertTrue(german.toString().contains(MessageCatalogue.format("de", "operator.needs.title",
                            Map.of("total", 1))), german.toString());
        assertFalse(german.toString().contains("Needs you"), german.toString());
    }

    @Test
    @DisplayName("needs --all prints every page of the list and has its option description in both languages")
    void needsAllPrintsEveryPage() throws Exception {
        var context = new OperatorContext(
                            Map.of(),
                            tempDir,
                            true,
                            ClientEnvironment.capture(Map.of()),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                            null
        );
        var pageOne = "{\"page\":1,\"total_pages\":2,\"has_newer\":false,\"has_older\":true,\"total\":2,"
                            + "\"items\":[{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/Q-1\",\"blocks\":\"plan\"}]}";
        var pageTwo = "{\"page\":2,\"total_pages\":2,\"has_newer\":true,\"has_older\":false,\"total\":2,"
                            + "\"items\":[{\"kind\":\"cleanup_due\",\"blocks\":\"nothing\"}]}";
        var requested = new ArrayList<String>();
        NeedsCommand.RuntimeSender sender = request -> {
            requested.add(request.target());
            return new HttpResponse(200, "application/json",
                                (request.target().contains("page=2") ? pageTwo : pageOne).getBytes(StandardCharsets.UTF_8));
        };
        var command = new NeedsCommand(context);
        command.all = true;
        var output = new StringWriter();

        assertEquals(0, command.executeNeeds(sender, new PrintWriter(output), "en"));

        assertAll(
                            () -> assertTrue(output.toString().contains("answer Q-1"), output.toString()),
                            () -> assertTrue(output.toString().contains("cleanup"), output.toString()),
                            () -> assertTrue(requested.stream().anyMatch(target -> target.contains("page=2")), requested.toString()),
                            () -> assertTrue(MessageCatalogue.hasKey("en", "operator.needs.option.all")),
                            () -> assertTrue(MessageCatalogue.hasKey("de", "operator.needs.option.all"))
        );
    }

    @Test
    @DisplayName("the needs rows fit 80 columns: one long subject moves its own row only, and nothing is cut")
    void needsRowsFit80Columns() throws Exception {
        var context = new OperatorContext(
                            Map.of(),
                            tempDir,
                            true,
                            ClientEnvironment.capture(Map.of()),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                            null
        );
        var longPlan = "plan-" + Generators.letterStrings(6, 10).next().toLowerCase();
        var longTitle = IntStream.range(0, 7)
                            .mapToObj(_ -> Generators.letterStrings(6, 6).next())
                            .collect(Collectors.joining(" "));
        var json = ("{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,\"total\":3,\"items\":["
                            + "{\"kind\":\"condition\",\"plan\":{\"id\":\"" + longPlan + "\",\"title\":\"" + longTitle + "\"},"
                            + "\"since\":\"2026-10-20T11:00:00Z\",\"blocks\":\"plan\"},"
                            + "{\"kind\":\"cleanup_due\",\"since\":\"2026-10-20T10:00:00Z\",\"blocks\":\"nothing\"},"
                            + "{\"kind\":\"credential\",\"since\":\"2026-10-20T09:00:00Z\",\"blocks\":\"nothing\"}]}")
                            .getBytes(StandardCharsets.UTF_8);
        NeedsCommand.RuntimeSender sender = request -> new HttpResponse(200, "application/json", json);
        var output = new StringWriter();

        var printed = AsciiOutput.of(new PrintWriter(output), Map.of("COLUMNS", "80"));
        assertEquals(0, new NeedsCommand(context).executeNeeds(sender, printed, "de"));
        printed.flush();

        var lines = output.toString().lines().toList();
        assertAll(
                            () -> assertEquals(0, lines.stream().filter(line ->
                                                                    TuiLayout.displayWidth(line) > 80).count(),
                                                "a line passed 80 columns: " + output),
                            // The rows of the short subjects stay whole on their line, command and all.
                            () -> assertTrue(lines.stream().anyMatch(line -> line.stripLeading().startsWith("2 ")
                                                && line.contains("cleanup")), output.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.stripLeading().startsWith("3 ")
                                                && line.contains("credentials")), output.toString()),
                            () -> assertTrue(TestText.unwrapped(output.toString()).contains(longTitle), output.toString()),
                            () -> assertFalse(output.toString().contains("\u2026"), "nothing is cut: " + output),
                            () -> assertTrue(output.toString().contains("plan " + longPlan), output.toString()),
                            () -> assertTrue(output.toString().contains("cleanup"), output.toString()),
                            () -> assertTrue(output.toString().contains("credentials"), output.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.stripLeading().startsWith("1 "))),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.stripLeading().startsWith("2 "))),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.stripLeading().startsWith("3 ")))
        );
    }
}
