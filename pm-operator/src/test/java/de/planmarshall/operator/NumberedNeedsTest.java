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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("numbered needs in the console")
class NumberedNeedsTest {

    @TempDir
    Path tempDir;

    private static NeedsOperatorItem decision(String id) {
        return new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/fix-relay/decisions/" + id, null, null,
                            new WorkLocation("fix-relay", "Fix relay", null), null, "plan");
    }

    private static String page(int total, int extra) {
        var sb = new StringBuilder("{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,\"total\":"
                            + total + ",\"items\":[");
        for (int i = 0; i < total; i++) {
            if (i > 0) {
                sb.append(',');
            }
            var id = i == 5 ? "Q-007" : "Q-10" + i;
            sb.append("{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/").append(id)
                                .append("\",\"plan\":{\"id\":\"fix-relay\",\"title\":\"Fix relay\"},\"blocks\":\"plan\"}");
        }
        for (int i = 0; i < extra; i++) {
            sb.append(",{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/Q-999\",\"blocks\":\"plan\"}");
        }
        return sb.append("]}").toString();
    }

    private record Fixture(RuntimeFixture runtime, Terminal terminal, ByteArrayOutputStream rendered,
    OperatorContext context, PmConsole console) {
    }

    private Fixture fixture(AtomicBoolean changed) throws Exception {
        var runtime = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(runtime);
        runtime.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"needs_operator\":{\"decision\":7},\"web\":{\"enabled\":false}}");
            } else if ("/api/v1/machine/needs-operator".equals(request.target())) {
                response.json(200, page(changed.get() ? 7 : 6, 0));
            } else if ("/api/v1/reports".equals(request.target())) {
                response.json(200, "{\"unread_count\":0}");
            } else {
                response.send(404, null, "");
            }
        });
        var rendered = new ByteArrayOutputStream();
        var terminal = new DumbTerminal("xterm", "xterm-256color", new ByteArrayInputStream(new byte[0]), rendered,
                            StandardCharsets.UTF_8);
        var context = new OperatorContext(runtime.environment(), tempDir, true,
                            ClientEnvironment.capture(runtime.environment()), () -> terminal, null);
        return new Fixture(runtime, terminal, rendered, context, new PmConsole(context));
    }

    @Test
    @DisplayName("answer 6 acts on line 6 of the last printed list and ids always work")
    void answerSixActsOnTheLastList() throws Exception {
        var changed = new AtomicBoolean(false);
        var fx = fixture(changed);
        var runtime = fx.runtime();
        try (runtime) {
            var items = List.of(decision("Q-100"), decision("Q-101"), decision("Q-102"), decision("Q-103"),
                                decision("Q-104"), decision("Q-007"));
            fx.context.needsListSession().remember(items, LocalTime.of(14, 3), 1, false);

            var rewritten = fx.console.resolveNumberedArgument("answer 6", new PrintWriter(fx.rendered, true),
                                fx.terminal);

            assertEquals("answer fix-relay/Q-007", rewritten);
            assertEquals("answer Q-007", fx.console.resolveNumberedArgument("answer Q-007",
                                                    new PrintWriter(fx.rendered, true), fx.terminal),
                                "an id is always accepted");
            var words = "answer --words " + Generators.integers(100, 999).next() + " fix-relay/Q-007";
            assertEquals(words, fx.console.resolveNumberedArgument(words, new PrintWriter(fx.rendered, true),
                                fx.terminal), "the value of --words is no line of the list");
        }
    }

    /** A page whose first item asks for the setup of a project, the second for an act on an epic. */
    private static String pageWithoutPlans(String project, String epic, String question) {
        return """
                            {"page":1,"total_pages":1,"has_newer":false,"has_older":false,"total":2,"items":[
                              {"kind":"decision","link":"/api/v1/projects/%s/workspace/decisions/%s","project":{"id":"%s","title":"%s"},"blocks":"setup"},
                              {"kind":"held","link":"/api/v1/epics/%s","epic":{"id":"%s","title":"%s"},"blocks":"epic"}]}
                            """.formatted(project, question, project, project, epic, epic, epic);
    }

    @Test
    @DisplayName("a refused number names its command on one line, without a control sequence of a served id")
    void refusalIsOneCleanLine() throws Exception {
        var project = Generators.letterStrings(5, 9).next();
        var forged = Generators.letterStrings(6, 10).next().toUpperCase(Locale.ROOT);
        var runtime = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(runtime);
        // The id decodes to a line feed, a forged line and a sequence that clears the screen.
        var link = "/api/v1/projects/" + project + "/workspace/decisions/Q-1%0A" + forged + "%1B%5B2J";
        runtime.start((request, response) -> {
            if ("/api/v1/machine/needs-operator".equals(request.target())) {
                response.json(200, """
                                    {"page":1,"total_pages":1,"has_newer":false,"has_older":false,"total":1,"items":[
                                      {"kind":"decision","link":"%s","project":{"id":"%s","title":"%s"},"blocks":"setup"}]}
                                    """.formatted(link, project, project));
            } else {
                response.send(404, null, "");
            }
        });
        try (runtime) {
            var rendered = new ByteArrayOutputStream();
            var terminal = new DumbTerminal("xterm", "xterm-256color", new ByteArrayInputStream(new byte[0]),
                                rendered, StandardCharsets.UTF_8);
            var context = new OperatorContext(runtime.environment(), tempDir, true,
                                ClientEnvironment.capture(runtime.environment()), () -> terminal, null);
            context.needsListSession().remember(List.of(new NeedsOperatorItem(NeedsOperatorKind.DECISION, link,
                                                    new WorkLocation(project, project, null), null, null, null, "setup")),
                                LocalTime.of(14, 3), 1, false);

            var resolved = new PmConsole(context).resolveNumberedArgument("plan 1", new PrintWriter(rendered, true),
                                terminal);

            var text = rendered.toString(StandardCharsets.UTF_8);
            assertAll(
                                () -> assertNull(resolved, "a decision's id is no plan"),
                                () -> assertTrue(text.contains("Line 1 asks for something else."), text),
                                () -> assertTrue(text.lines().noneMatch(line -> line.strip().startsWith(forged)), text),
                                () -> assertFalse(text.contains("\u001b[2J"), text));
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"plan", "plan resolve"})
    @DisplayName("CR2-293: a line that names no plan is no plan: the refusal names the line's own command")
    void lineWithoutAPlan(String verb) throws Exception {
        var project = Generators.letterStrings(5, 9).next();
        var epic = Generators.letterStrings(10, 14).next();
        var question = "Q-" + Generators.integers(100, 999).next();
        var runtime = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(runtime);
        runtime.start((request, response) -> {
            if ("/api/v1/machine/needs-operator".equals(request.target())) {
                response.json(200, pageWithoutPlans(project, epic, question));
            } else {
                response.send(404, null, "");
            }
        });
        try (runtime) {
            var rendered = new ByteArrayOutputStream();
            var terminal = new DumbTerminal("xterm", "xterm-256color", new ByteArrayInputStream(new byte[0]),
                                rendered, StandardCharsets.UTF_8);
            var context = new OperatorContext(runtime.environment(), tempDir, true,
                                ClientEnvironment.capture(runtime.environment()), () -> terminal, null);
            var items = List.of(
                                new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/projects/" + project + "/workspace/decisions/" + question,
                                                    new WorkLocation(project, project, null), null, null, null, "setup"),
                                new NeedsOperatorItem(NeedsOperatorKind.HELD, "/api/v1/epics/" + epic, null,
                                                    new WorkLocation(epic, epic, null), null, null, "epic"));
            context.needsListSession().remember(items, LocalTime.of(14, 3), 1, false);
            var console = new PmConsole(context);
            var out = new PrintWriter(rendered, true);

            var decision = console.resolveNumberedArgument(verb + " 1", out, terminal);
            var held = console.resolveNumberedArgument(verb + " 2", out, terminal);
            var beyond = console.resolveNumberedArgument(verb + " 3", out, terminal);

            var text = TestText.plain(rendered.toString(StandardCharsets.UTF_8));
            assertAll(
                                () -> assertNull(decision, "a decision's id is no plan"),
                                () -> assertNull(held, "an epic is no plan"),
                                () -> assertNull(beyond, "the list has two lines"),
                                () -> assertTrue(text.contains("Line 1 asks for something else. Its command is: answer "
                                                    + project + "/" + question), text),
                                () -> assertTrue(text.contains("Line 2 asks for something else. Its command is: epic " + epic), text),
                                () -> assertTrue(text.contains("The list has no line 3; it ends at 2. Nothing was sent."), text));
        }
    }

    @Test
    @DisplayName("a changed list is refused with the three texts and printed again")
    void changedListIsRefusedAndReprinted() throws Exception {
        var changed = new AtomicBoolean(false);
        var fx = fixture(changed);
        var runtime = fx.runtime();
        try (runtime) {
            var items = List.of(decision("Q-100"), decision("Q-101"), decision("Q-102"), decision("Q-103"),
                                decision("Q-104"), decision("Q-007"));
            fx.context.needsListSession().remember(items, LocalTime.of(14, 3), 1, false);
            changed.set(true);

            var rewritten = fx.console.resolveNumberedArgument("answer 6", new PrintWriter(fx.rendered, true),
                                fx.terminal);

            var text = TestText.plain(fx.rendered.toString(StandardCharsets.UTF_8));
            assertNull(rewritten, "the stale number is refused");
            assertTrue(text.contains("The numbers of the list are out of date"), text);
            assertTrue(text.contains("1 item changed since the list was printed at 14:03"), text);
            assertTrue(text.contains("The list above is current: use its number, or the id Q-007."), text);
            assertTrue(text.contains("Needs you \u00b7 7"), "the fresh list is printed: " + text);
            assertNotNull(fx.context.needsListSession().snapshot());
            assertEquals(7, fx.context.needsListSession().snapshot().entries().size());
        }
    }

    @Test
    @DisplayName("a stalled needs read refuses the numbered command within the refresh bound")
    void stalledValidationIsRefusedWithinBound() throws Exception {
        var release = new CountDownLatch(1);
        var runtime = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(runtime);
        runtime.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"needs_operator\":{},\"web\":{\"enabled\":false}}");
            } else if ("/api/v1/machine/needs-operator".equals(request.target())) {
                try {
                    release.await();
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                }
                response.json(200, page(6, 0));
            } else if ("/api/v1/reports".equals(request.target())) {
                response.json(200, "{\"unread_count\":0}");
            } else {
                response.send(404, null, "");
            }
        });
        try (runtime) {
            var rendered = new ByteArrayOutputStream();
            var terminal = new DumbTerminal("xterm", "xterm-256color", new ByteArrayInputStream(new byte[0]),
                                rendered, StandardCharsets.UTF_8);
            var context = new OperatorContext(runtime.environment(), tempDir, true,
                                ClientEnvironment.capture(runtime.environment()), () -> terminal, null);
            context.needsListSession().remember(List.of(decision("Q-100")), LocalTime.of(14, 3), 1, false);
            var console = new PmConsole(context, new EntryFlow(context), Duration.ofMillis(250));
            var started = System.nanoTime();
            var rewritten = assertTimeoutPreemptively(Duration.ofSeconds(3),
                                () -> console.resolveNumberedArgument("answer 1",
                                                    new PrintWriter(rendered, true), terminal));
            var elapsed = Duration.ofNanos(System.nanoTime() - started);

            var text = TestText.plain(rendered.toString(StandardCharsets.UTF_8));
            assertAll(
                                () -> assertNull(rewritten, "the timed-out validation is refused"),
                                () -> assertTrue(text.contains("The numbers of the list are out of date"), text),
                                () -> assertTrue(text.contains("could not be read now"), text),
                                () -> assertTrue(elapsed.compareTo(Duration.ofSeconds(2)) < 0, elapsed.toString())
            );
        } finally {
            release.countDown();
        }
    }

    @Test
    @DisplayName("an empty printed needs list replaces the list remembered in the session")
    void emptyNeedsListReplacesTheSnapshot() throws Exception {
        var runtime = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(runtime);
        runtime.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"needs_operator\":{},\"web\":{\"enabled\":false}}");
            } else if ("/api/v1/machine/needs-operator".equals(request.target())) {
                response.json(200, "{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,"
                                    + "\"total\":0,\"items\":[]}");
            } else if ("/api/v1/reports".equals(request.target())) {
                response.json(200, "{\"unread_count\":0}");
            } else {
                response.send(404, null, "");
            }
        });
        try (runtime) {
            var rendered = new ByteArrayOutputStream();
            var terminal = new DumbTerminal("xterm", "xterm-256color", new ByteArrayInputStream(new byte[0]),
                                rendered, StandardCharsets.UTF_8);
            var context = new OperatorContext(runtime.environment(), tempDir, true,
                                ClientEnvironment.capture(runtime.environment()), () -> terminal, null);
            context.needsListSession().remember(List.of(decision("Q-100")), LocalTime.of(14, 3), 1, false);
            var out = new StringWriter();
            var err = new StringWriter();

            var exitCode = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "needs");

            assertAll(
                                () -> assertEquals(0, exitCode, err.toString()),
                                () -> assertNotNull(context.needsListSession().snapshot(),
                                                    "the printed empty list is remembered"),
                                () -> assertTrue(context.needsListSession().snapshot().entries().isEmpty(),
                                                    "the previous snapshot is replaced by the empty list"));
        }
    }

    @Test
    @DisplayName("a number with no list printed in this session is refused and the list is printed")
    void numberWithoutListIsRefused() throws Exception {
        var changed = new AtomicBoolean(false);
        var fx = fixture(changed);
        var runtime = fx.runtime();
        try (runtime) {
            var rewritten = fx.console.resolveNumberedArgument("answer 6", new PrintWriter(fx.rendered, true),
                                fx.terminal);

            var text = TestText.plain(fx.rendered.toString(StandardCharsets.UTF_8));
            assertNull(rewritten);
            assertTrue(text.contains("No numbered list was printed yet"), text);
            assertTrue(text.contains("A number refers to the list printed last. Nothing was sent."), text);
            assertTrue(text.contains("Needs you \u00b7 6"), text);
        }
    }

    @Test
    @DisplayName("plan numbers resolve after options, accounting for option values")
    void planNumberAfterOptionsResolves() throws Exception {
        var changed = new AtomicBoolean(false);
        var fx = fixture(changed);
        var runtime = fx.runtime();
        try (runtime) {
            var items = List.of(decision("Q-100"), decision("Q-101"), decision("Q-102"), decision("Q-103"),
                                decision("Q-104"), decision("Q-007"));
            fx.context.needsListSession().remember(items, LocalTime.of(14, 3), 1, false);

            var json = fx.console.resolveNumberedArgument("plan --json 6", new PrintWriter(fx.rendered, true),
                                fx.terminal);
            var depth = fx.console.resolveNumberedArgument("plan --depth 2 6", new PrintWriter(fx.rendered, true),
                                fx.terminal);

            assertAll(
                                () -> assertEquals("plan --json fix-relay", json),
                                () -> assertEquals("plan --depth 2 fix-relay", depth)
            );
        }
    }

    @Test
    @DisplayName("a stalled reprint keeps the numbered command refused within the refresh bound")
    void stalledReprintIsRefusedWithinBound() throws Exception {
        var release = new CountDownLatch(1);
        var runtime = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(runtime);
        runtime.start((request, response) -> {
            if ("/api/v1/machine/needs-operator".equals(request.target())) {
                try {
                    release.await();
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                }
                response.json(200, page(6, 0));
            } else {
                response.send(404, null, "");
            }
        });
        try (runtime) {
            var rendered = new ByteArrayOutputStream();
            var terminal = new DumbTerminal("xterm", "xterm-256color", new ByteArrayInputStream(new byte[0]),
                                rendered, StandardCharsets.UTF_8);
            var context = new OperatorContext(runtime.environment(), tempDir, true,
                                ClientEnvironment.capture(runtime.environment()), () -> terminal, null);
            var console = new PmConsole(context, new EntryFlow(context), Duration.ofMillis(250));
            var started = System.nanoTime();
            var rewritten = assertTimeoutPreemptively(Duration.ofSeconds(3),
                                () -> console.resolveNumberedArgument("answer 1",
                                                    new PrintWriter(rendered, true), terminal));
            var elapsed = Duration.ofNanos(System.nanoTime() - started);

            var text = TestText.plain(rendered.toString(StandardCharsets.UTF_8));
            assertAll(
                                () -> assertNull(rewritten),
                                () -> assertTrue(text.contains("No numbered list was printed yet"), text),
                                () -> assertTrue(text.contains("could not be read now"), text),
                                () -> assertTrue(elapsed.compareTo(Duration.ofSeconds(2)) < 0, elapsed.toString())
            );
        } finally {
            release.countDown();
        }
    }
}

@EnableGeneratorController
@DisplayName("NeedsListSession")
class NeedsListSessionTest {

    private static NeedsOperatorItem decision(String id) {
        return new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/fix-relay/decisions/" + id, null, null,
                            new WorkLocation("fix-relay", "Fix relay", null), null, "plan");
    }

    @Test
    @DisplayName("starts empty and exposes no entry before a list was printed")
    void emptyStart() {
        var session = new NeedsListSession();

        assertAll(
                            () -> assertNull(session.snapshot()),
                            () -> assertTrue(session.isStale(List.of())),
                            () -> assertEquals(0, session.changedCount(List.of()))
        );
    }

    @Test
    @DisplayName("numbers the printed list from 1 and keeps it until a new one replaces it")
    void recordsAndReplaces() {
        var session = new NeedsListSession();
        var first = decision("Q-001");
        var second = decision("Q-002");
        session.remember(List.of(first, second), LocalTime.of(14, 3), 1, false);

        var snapshot = session.snapshot();
        assertAll(
                            () -> assertNotNull(snapshot),
                            () -> assertEquals(1, snapshot.entry(1).number()),
                            () -> assertEquals("Q-002", NeedsListSession.idOf(snapshot.entry(2).item())),
                            () -> assertNull(snapshot.entry(3)),
                            () -> assertEquals(LocalTime.of(14, 3), snapshot.printedAt()),
                            () -> assertFalse(session.isStale(List.of(first, second)))
        );

        session.remember(List.of(second), LocalTime.of(14, 4), 1, false);
        assertEquals("Q-002", NeedsListSession.idOf(session.snapshot().entry(1).item()));
        assertTrue(session.isStale(List.of(first, second)));
    }

    @Test
    @DisplayName("counts the items that changed between the printed list and the live list")
    void countsChanges() {
        var session = new NeedsListSession();
        var first = decision("Q-001");
        var second = decision("Q-002");
        session.remember(List.of(first, second), LocalTime.of(14, 3), 1, false);

        assertAll(
                            () -> assertEquals(1, session.changedCount(List.of(first, second, decision("Q-003")))),
                            () -> assertEquals(1, session.changedCount(List.of(first))),
                            () -> assertEquals(4, session.changedCount(List.of(decision("Q-003"), decision("Q-004"))))
        );
    }

    @Test
    @DisplayName("a number of a list that was printed in groups is taken while nothing changed (CR2-002)")
    void numberOfAGroupedList() throws Exception {
        var project = Generators.letterStrings(5, 9).next();
        var epic = Generators.letterStrings(10, 14).next();
        var question = "Q-" + Generators.integers(100, 999).next();
        var runtime = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(runtime);
        // The runtime serves the hold first, the printed list puts what is to decide first.
        var served = """
                            {"page":1,"total_pages":1,"has_newer":false,"has_older":false,"total":2,"items":[
                              {"kind":"held","link":"/api/v1/epics/%s","epic":{"id":"%s","title":"%s"},"blocks":"epic"},
                              {"kind":"decision","link":"/api/v1/projects/%s/workspace/decisions/%s","project":{"id":"%s","title":"%s"},"blocks":"setup"}]}
                            """.formatted(epic, epic, epic, project, question, project, project);
        runtime.start((request, response) -> {
            if ("/api/v1/machine/needs-operator".equals(request.target())) {
                response.json(200, served);
            } else {
                response.send(404, null, "");
            }
        });
        try (runtime) {
            var rendered = new ByteArrayOutputStream();
            var terminal = new DumbTerminal("xterm", "xterm-256color", new ByteArrayInputStream(new byte[0]),
                                rendered, StandardCharsets.UTF_8);
            var context = new OperatorContext(runtime.environment(), tempDir, true,
                                ClientEnvironment.capture(runtime.environment()), () -> terminal, null);
            var out = new PrintWriter(rendered, true);
            assertEquals(0, PmOperator.execute(context, out, out, "needs"));

            var resolved = new PmConsole(context).resolveNumberedArgument("answer 1", out, terminal);

            assertEquals("answer " + project + "/" + question, resolved, rendered.toString(StandardCharsets.UTF_8));
        }
    }
}
