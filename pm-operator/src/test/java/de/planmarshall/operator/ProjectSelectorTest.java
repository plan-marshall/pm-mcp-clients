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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.api.project.ProjectReadiness;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("ProjectSelector")
class ProjectSelectorTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("orders favourites first, then recent, then the rest without duplicates")
    void ordersFavouritesFirst() {
        var favId = Generators.letterStrings(4, 10).next() + "-fav";
        var recId = Generators.letterStrings(4, 10).next() + "-rec";
        var othId = Generators.letterStrings(4, 10).next() + "-oth";
        var favourite = project(favId);
        var recent = project(recId);
        var other = project(othId);
        var explorer = new ProjectExplorer(List.of(favourite), List.of(recent, favourite),
                            List.of(other, recent, favourite), List.of());

        var ordered = ProjectSelector.order(explorer);

        assertEquals(List.of(favId, recId, othId),
                            ordered.stream().map(EnrolledProject::projectId).toList());
    }

    @Test
    @DisplayName("accepts a number, an exact id, or leave")
    void parsesChoices() {
        var firstId = Generators.letterStrings(4, 10).next() + "-1";
        var secondId = Generators.letterStrings(4, 10).next() + "-2";
        var projects = List.of(project(firstId), project(secondId));

        assertEquals(firstId, ProjectSelector.parseChoice("en", "1", projects).projectId());
        assertEquals(secondId, ProjectSelector.parseChoice("en", " 2 ", projects).projectId());
        assertEquals(secondId, ProjectSelector.parseChoice("en", secondId, projects).projectId());
        assertNull(ProjectSelector.parseChoice("en", "q", projects));
        assertNull(ProjectSelector.parseChoice("en", "", projects));
        assertNull(ProjectSelector.parseChoice("en", "3", projects));
        assertNull(ProjectSelector.parseChoice("en", null, projects));
        var vId = project("v");
        assertAll(
                            () -> assertEquals(vId.projectId(), ProjectSelector.parseChoice("en", "v", List.of(vId))
                                                                    .projectId(),
                                                "v is a project id in English, not a leave key"),
                            () -> assertNull(ProjectSelector.parseChoice("de", "v", List.of(vId)),
                                                "v leaves in German and never selects the project id v"),
                            () -> assertNull(ProjectSelector.parseChoice("en", "q", List.of(vId)))
        );
    }

    @Test
    @DisplayName("leaves a verb without --project untouched")
    void leavesOtherVerbsUntouched() {
        var context = new OperatorContext(Map.of(), Path.of("."), false);
        var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()),
                            new PrintWriter(new StringWriter()), new String[]{"reports", "--all"});
        assertTrue(outcome.proceed());
        assertEquals(List.of("reports", "--all"), outcome.args());
    }

    @Test
    @DisplayName("detects --project without a value and --project=? and stops when input is not possible")
    void stopsWithoutAValueWhenNonInteractive() {
        var context = new OperatorContext(Map.of(), Path.of("."), false);
        for (var args : List.of(
                            new String[]{"reports", "--project"},
                            new String[]{"reports", "--project", "?"},
                            new String[]{"reports", "--project=?"})) {
            var err = new StringWriter();
            var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()),
                                new PrintWriter(err), args);
            assertFalse(outcome.proceed(), String.join(" ", args));
            assertEquals(3, outcome.exitCode());
            assertTrue(err.toString().contains("interactive terminal"), err.toString());
        }
    }

    @Test
    @DisplayName("a machine-readable run never opens the selector: it stops at the choice with exit 3")
    void machineReadableRunStopsAtTheChoice() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            PmOperatorTest.writeLiveRecord(fixture);
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true,
                                ClientEnvironment.capture(fixture.environment()), () -> {
                                    throw new IllegalStateException("a machine-readable run asks nothing");
                                }, null);
            var out = new StringWriter();
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(out), new PrintWriter(err),
                                new String[]{"reports", "--json", "--project", "?"});

            assertAll(
                                () -> assertFalse(outcome.proceed()),
                                () -> assertEquals(3, outcome.exitCode()),
                                () -> assertEquals("", out.toString(), "no document and no human list on stdout"),
                                () -> assertTrue(err.toString().contains("interactive terminal"), err.toString()));
        }
    }

    @Test
    @DisplayName("a refused projects read names its cause on stderr, never its status, and stops with exit 1")
    void refusedProjectsReadNamesItsCause() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> response.send(500, null, "{\"error\":\"internal_fault\"}"));
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true,
                                ClientEnvironment.capture(fixture.environment()), () -> {
                                    throw new IllegalStateException("a refused read asks nothing");
                                }, null);
            var out = new StringWriter();
            var err = new StringWriter();
            var verb = Generators.fixedValues("plans", "needs", "reports").next();
            var cause = ErrorTexts.title("en", ApiErrorCode.INTERNAL_FAULT);

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(out), new PrintWriter(err),
                                new String[]{verb, "--project", "?"});

            assertAll(
                                () -> assertFalse(outcome.proceed()),
                                () -> assertEquals(1, outcome.exitCode()),
                                () -> assertTrue(err.toString().contains(cause), err.toString()),
                                () -> assertFalse(err.toString().contains("500"), err.toString()),
                                () -> assertFalse(out.toString().contains(cause), out.toString()));
        }
    }

    @Test
    @DisplayName("an argument after -- is not treated as a project selector")
    void ignoresArgumentsAfterEndOfOptions() {
        var context = new OperatorContext(Map.of(), Path.of("."), false);
        for (var args : List.of(
                            new String[]{"project", "setup", "--entry", "--", "--project"},
                            new String[]{"project", "setup", "--entry", "--", "--project=?"})) {
            var err = new StringWriter();
            var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()),
                                new PrintWriter(err), args);
            assertTrue(outcome.proceed(), String.join(" ", args));
            assertEquals(List.of(args), outcome.args());
        }
    }

    @Test
    @DisplayName("a selector that runs on a borrowed terminal leaves it open")
    void borrowedTerminalStaysOpen() throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .scenario(StandardScenarios.FULLY_ONBOARDED).timing(MockTiming.ORDERED).build());
             var borrowed = VirtualScreenTerminal.create(120, 30)) {
            var self = ProcessHandle.current();
            Files.writeString(runtime.paths().runtimeRecord(), "{\"pid\":" + self.pid()
                                + ",\"start_instant\":\"" + self.info().startInstant().orElseThrow() + "\"}",
                                StandardCharsets.UTF_8);
            var environment = runtime.environment();
            var context = new OperatorContext(environment, runtime.base().getParent(), true,
                                ClientEnvironment.capture(environment), () -> {
                                    throw new IllegalStateException("a scoped terminal must be used");
                                }, null);
            context.useTerminal(borrowed.terminal());
            borrowed.type("1\n");

            var out = new StringWriter();
            var outcome = ProjectSelector.rewrite(context, new PrintWriter(out), new PrintWriter(out),
                                new String[]{"plans", "--project", "?"});

            assertTrue(outcome.proceed(), out.toString());
            assertFalse(borrowed.isClosed(), "the borrowed console terminal must stay open");
            assertEquals("plans", outcome.args().get(0));
            assertEquals("--project", outcome.args().get(1));
        }
    }

    @ParameterizedTest(name = "{0} --project . resolves to the enrolled project of the git top level")
    @ValueSource(strings = {"status", "system", "reports", "cleanup", "config"})
    @DisplayName("--project . resolves to the enrolled project that contains the working directory, found by its git top level")
    void projectDotResolvesByGitTopLevel(String verb) throws Exception {
        var top = tempDir.resolve("checkout").resolve("pm-mcp-clients");
        var nested = top.resolve("module").resolve("sub");
        Files.createDirectories(nested);
        Files.createDirectories(top.resolve(".git"));
        try (var fixture = RuntimeFixture.create()) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/projects".equals(request.target())) {
                    response.json(200, "{\"favourites\":[],\"recent\":[],\"all_projects\":["
                                        + "{\"project_id\":\"pm-mcp-clients\",\"display_name\":\"pm-mcp-clients\"}],"
                                        + "\"being_added\":[]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), false,
                                ClientEnvironment.capture(fixture.environment()),
                                new OperatorContext.Seams(null, null, null, nested));
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()),
                                new PrintWriter(err), new String[]{verb, "--project", "."});

            assertAll(
                                () -> assertTrue(outcome.proceed(), err.toString()),
                                () -> assertEquals(List.of(verb, "--project", "pm-mcp-clients"), outcome.args(),
                                                    err.toString()));
        }
    }

    @Test
    @DisplayName("a directory outside every enrolled project is refused with project_not_enrolled")
    void projectDotOutsideEveryEnrolledProjectIsRefused() throws Exception {
        var top = tempDir.resolve("elsewhere");
        Files.createDirectories(top.resolve(".git"));
        try (var fixture = RuntimeFixture.create()) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/projects".equals(request.target())) {
                    response.json(200, "{\"favourites\":[],\"recent\":[],\"all_projects\":["
                                        + "{\"project_id\":\"pm-mcp-clients\",\"display_name\":\"pm-mcp-clients\"}],"
                                        + "\"being_added\":[]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), false,
                                ClientEnvironment.capture(fixture.environment()),
                                new OperatorContext.Seams(null, null, null, top));
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()),
                                new PrintWriter(err), new String[]{"status", "--project", ".",
                                                    "--json"});

            assertAll(
                                () -> assertFalse(outcome.proceed(), err.toString()),
                                () -> assertEquals(1, outcome.exitCode(), err.toString()),
                                () -> assertTrue(err.toString().contains("project_not_enrolled"), err.toString()));
        }
    }

    @Test
    @DisplayName("--plan ? offers the live plans as a list and replaces the question with the chosen plan id")
    void planQuestionOffersTheLivePlans() throws Exception {
        try (var fixture = RuntimeFixture.create();
             var borrowed = VirtualScreenTerminal.create(120, 30)) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/plans".equals(request.target())) {
                    response.json(200, "{\"plans\":["
                                        + "{\"id\":\"fix-relay\",\"title\":\"Fix Relay\",\"project\":\"pm-mcp-clients\","
                                        + "\"phase\":\"execute\",\"state\":\"running\"},"
                                        + "{\"id\":\"session-log\",\"title\":\"Session Log\",\"project\":\"pm-mcp-core\","
                                        + "\"phase\":\"finalize\",\"state\":\"waiting_for_you\"}]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true,
                                ClientEnvironment.capture(fixture.environment()), () -> {
                                    throw new IllegalStateException("a scoped terminal must be used");
                                }, null);
            context.useTerminal(borrowed.terminal());
            borrowed.type("2\n");
            var out = new StringWriter();
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(out), new PrintWriter(err),
                                new String[]{"config", "roles", "--plan", "?"});

            assertAll(
                                () -> assertTrue(outcome.proceed(), err.toString()),
                                () -> assertEquals(List.of("config", "roles", "--plan", "session-log"),
                                                    outcome.args(), err.toString()),
                                () -> assertTrue(out.toString().contains("Which plan?"), out.toString()),
                                () -> assertTrue(out.toString().contains("fix-relay"), out.toString()),
                                () -> assertTrue(out.toString().contains("session-log"), out.toString()));
        }
    }

    @Test
    @DisplayName("the German project prompt's v leaves the selector instead of selecting or reading on")
    void germanProjectPromptLeavesOnV() throws Exception {
        try (var fixture = RuntimeFixture.create();
             var borrowed = VirtualScreenTerminal.create(120, 30)) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/projects".equals(request.target())) {
                    response.json(200, "{\"favourites\":[],\"recent\":[],\"all_projects\":["
                                        + "{\"project_id\":\"fix-relay\",\"display_name\":\"Fix Relay\"}],"
                                        + "\"being_added\":[]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var environment = fixture.environment();
            var context = new OperatorContext(environment, fixture.base().getParent(), true,
                                new ClientEnvironment("de", false, List.of(), Map.of()), () -> {
                                    throw new IllegalStateException("a scoped terminal must be used");
                                }, null);
            context.useTerminal(borrowed.terminal());
            borrowed.type("v\n2\n");
            var out = new StringWriter();
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(out), new PrintWriter(err),
                                new String[]{"config", "roles", "--project", "?"});

            assertAll(
                                () -> assertFalse(outcome.proceed(), err.toString()),
                                () -> assertEquals(3, outcome.exitCode(), err.toString()),
                                () -> assertFalse(err.toString().contains("Kein Projekt"), err.toString())
            );
        }
    }

    @Test
    @DisplayName("the German plan prompt's v leaves the selector instead of reading the next answer")
    void germanPlanPromptLeavesOnV() throws Exception {
        try (var fixture = RuntimeFixture.create();
             var borrowed = VirtualScreenTerminal.create(120, 30)) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/plans".equals(request.target())) {
                    response.json(200, "{\"plans\":["
                                        + "{\"id\":\"fix-relay\",\"title\":\"Fix Relay\",\"project\":\"pm-mcp-clients\","
                                        + "\"phase\":\"execute\",\"state\":\"running\"}]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var environment = fixture.environment();
            var context = new OperatorContext(environment, fixture.base().getParent(), true,
                                new ClientEnvironment("de", false, List.of(), Map.of()), () -> {
                                    throw new IllegalStateException("a scoped terminal must be used");
                                }, null);
            context.useTerminal(borrowed.terminal());
            borrowed.type("v\n2\n");
            var out = new StringWriter();
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(out), new PrintWriter(err),
                                new String[]{"config", "roles", "--plan", "?"});

            assertAll(
                                () -> assertFalse(outcome.proceed(), err.toString()),
                                () -> assertEquals(3, outcome.exitCode(), err.toString()),
                                () -> assertFalse(err.toString().contains("is not a plan"),
                                                    "v was refused as an answer: " + err)
            );
        }
    }

    @Test
    @DisplayName("--project . in a linked worktree resolves to the enrolled project of the main checkout")
    void projectDotResolvesFromLinkedWorktree() throws Exception {
        var main = tempDir.resolve("checkout").resolve("pm-mcp-clients");
        var worktreeGitDir = main.resolve(".git").resolve("worktrees").resolve("20-terminal-settings-consents-credentials");
        var worktree = tempDir.resolve("20-terminal-settings-consents-credentials");
        var nested = worktree.resolve("module").resolve("sub");
        Files.createDirectories(worktreeGitDir);
        Files.createDirectories(nested);
        Files.writeString(worktreeGitDir.resolve("commondir"), "../..\n", StandardCharsets.UTF_8);
        Files.writeString(worktree.resolve(".git"), "gitdir: " + worktreeGitDir + "\n", StandardCharsets.UTF_8);
        try (var fixture = RuntimeFixture.create()) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/projects".equals(request.target())) {
                    response.json(200, "{\"favourites\":[],\"recent\":[],\"all_projects\":["
                                        + "{\"project_id\":\"pm-mcp-clients\",\"display_name\":\"pm-mcp-clients\"}],"
                                        + "\"being_added\":[]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), false,
                                ClientEnvironment.capture(fixture.environment()),
                                new OperatorContext.Seams(null, null, null, nested));
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()),
                                new PrintWriter(err), new String[]{"status", "--project", "."});

            assertAll(
                                () -> assertTrue(outcome.proceed(), err.toString()),
                                () -> assertEquals(List.of("status", "--project", "pm-mcp-clients"), outcome.args(),
                                                    err.toString()));
        }
    }

    @Test
    @DisplayName("--project . matches a checkout directory named after the project's remote")
    void projectDotResolvesByRemoteName() throws Exception {
        var top = tempDir.resolve("local-folder");
        Files.createDirectories(top.resolve(".git"));
        try (var fixture = RuntimeFixture.create()) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/projects".equals(request.target())) {
                    response.json(200, "{\"favourites\":[],\"recent\":[],\"all_projects\":["
                                        + "{\"project_id\":\"other-id\",\"display_name\":\"Other\","
                                        + "\"remote_url\":\"https://github.com/plan-marshall/local-folder.git\"}],"
                                        + "\"being_added\":[]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), false,
                                ClientEnvironment.capture(fixture.environment()),
                                new OperatorContext.Seams(null, null, null, top));
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()),
                                new PrintWriter(err), new String[]{"status", "--project", "."});

            assertAll(
                                () -> assertTrue(outcome.proceed(), err.toString()),
                                () -> assertEquals(List.of("status", "--project", "other-id"), outcome.args(),
                                                    err.toString()));
        }
    }

    @Test
    @DisplayName("--plan ? lists only the plans of --project when one is named")
    void planQuestionOffersOnlyTheNamedProjectsPlans() throws Exception {
        try (var fixture = RuntimeFixture.create();
             var borrowed = VirtualScreenTerminal.create(120, 30)) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/plans".equals(request.target())) {
                    response.json(200, "{\"plans\":["
                                        + "{\"id\":\"fix-relay\",\"title\":\"Fix Relay\",\"project\":\"pm-mcp-clients\","
                                        + "\"phase\":\"execute\",\"state\":\"running\"},"
                                        + "{\"id\":\"session-log\",\"title\":\"Session Log\",\"project\":\"pm-mcp-core\","
                                        + "\"phase\":\"finalize\",\"state\":\"waiting_for_you\"}]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true,
                                ClientEnvironment.capture(fixture.environment()), () -> {
                                    throw new IllegalStateException("a scoped terminal must be used");
                                }, null);
            context.useTerminal(borrowed.terminal());
            borrowed.type("1\n");
            var out = new StringWriter();
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(out), new PrintWriter(err),
                                new String[]{"config", "roles", "--project", "pm-mcp-core", "--plan", "?"});

            assertAll(
                                () -> assertTrue(outcome.proceed(), err.toString()),
                                () -> assertEquals(List.of("config", "roles", "--project", "pm-mcp-core", "--plan",
                                                    "session-log"), outcome.args(), err.toString()),
                                () -> assertTrue(out.toString().contains("session-log"), out.toString()),
                                () -> assertFalse(out.toString().contains("fix-relay"), out.toString()));
        }
    }

    @Test
    @DisplayName("--project . and --plan ? together resolve the project first and then offer its plans")
    void projectDotAndPlanQuestionCombine() throws Exception {
        var top = tempDir.resolve("checkout").resolve("pm-mcp-clients");
        Files.createDirectories(top.resolve(".git"));
        try (var fixture = RuntimeFixture.create();
             var borrowed = VirtualScreenTerminal.create(120, 30)) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/projects".equals(request.target())) {
                    response.json(200, "{\"favourites\":[],\"recent\":[],\"all_projects\":["
                                        + "{\"project_id\":\"pm-mcp-clients\",\"display_name\":\"pm-mcp-clients\"}],"
                                        + "\"being_added\":[]}");
                } else if ("/api/v1/plans".equals(request.target())) {
                    response.json(200, "{\"plans\":["
                                        + "{\"id\":\"fix-relay\",\"title\":\"Fix Relay\",\"project\":\"pm-mcp-clients\","
                                        + "\"phase\":\"execute\",\"state\":\"running\"},"
                                        + "{\"id\":\"other\",\"title\":\"Other\",\"project\":\"pm-mcp-core\","
                                        + "\"phase\":\"execute\",\"state\":\"running\"}]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true,
                                ClientEnvironment.capture(fixture.environment()),
                                new OperatorContext.Seams(() -> {
                                    throw new IllegalStateException("a scoped terminal must be used");
                                }, null, null, top));
            context.useTerminal(borrowed.terminal());
            borrowed.type("1\n");
            var out = new StringWriter();
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(out), new PrintWriter(err),
                                new String[]{"config", "roles", "--project", ".", "--plan", "?"});

            assertAll(
                                () -> assertTrue(outcome.proceed(), err.toString()),
                                () -> assertEquals(List.of("config", "roles", "--project", "pm-mcp-clients", "--plan",
                                                    "fix-relay"), outcome.args(), err.toString()),
                                () -> assertTrue(out.toString().contains("fix-relay"), out.toString()),
                                () -> assertFalse(out.toString().contains("other"), out.toString()));
        }
    }

    @Test
    @DisplayName("--plan ? stops with exit 3 when the run is not interactive")
    void planQuestionStopsWithoutATerminal() {
        var context = new OperatorContext(Map.of(), Path.of("."), false);
        var err = new StringWriter();
        var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()),
                            new PrintWriter(err), new String[]{"config", "roles", "--plan", "?"});
        assertAll(
                            () -> assertFalse(outcome.proceed(), err.toString()),
                            () -> assertEquals(3, outcome.exitCode(), err.toString()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
                        "config --no-input=true roles --project",
                        "config --no-input=TRUE roles --project ?",
                        "config --no-input=true roles --plan ?",
                        "config roles --no-input=true --plan ?",
                        "config --no-input roles --plan ?"})
    @DisplayName("--no-input given with a value that is on opens no selector: nothing is read, exit 3")
    void noInputWithAValueThatIsOnOpensNoSelector(String line) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            PmOperatorTest.writeLiveRecord(fixture);
            var requests = new CopyOnWriteArrayList<String>();
            fixture.start((request, response) -> {
                requests.add(request.target());
                response.json(200, "{\"plans\":[],\"projects\":[]}");
            });
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true,
                                ClientEnvironment.capture(fixture.environment()), () -> {
                                    throw new IllegalStateException("no terminal may be opened");
                                }, null);
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()), new PrintWriter(err),
                                line.split(" "));

            assertAll(
                                () -> assertFalse(outcome.proceed(), err.toString()),
                                () -> assertEquals(3, outcome.exitCode(), err.toString()),
                                () -> assertTrue(err.toString().contains("needs an interactive terminal"), err.toString()),
                                () -> assertEquals(List.of(), requests));
        }
    }

    @Test
    @DisplayName("--no-input=false is not given: --plan ? still offers the plans and takes the chosen one")
    void noInputSetToFalseStillAsks() throws Exception {
        var first = "pln-" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var second = "pln-" + Generators.letterStrings(9, 12).next().toLowerCase(Locale.ROOT);
        try (var fixture = RuntimeFixture.create();
             var borrowed = VirtualScreenTerminal.create(120, 30)) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/plans".equals(request.target())) {
                    response.json(200, "{\"plans\":["
                                        + "{\"id\":\"" + first + "\",\"title\":\"One\",\"project\":\"p\","
                                        + "\"phase\":\"execute\",\"state\":\"running\"},"
                                        + "{\"id\":\"" + second + "\",\"title\":\"Two\",\"project\":\"p\","
                                        + "\"phase\":\"finalize\",\"state\":\"waiting_for_you\"}]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true,
                                ClientEnvironment.capture(fixture.environment()), () -> {
                                    throw new IllegalStateException("a scoped terminal must be used");
                                }, null);
            context.useTerminal(borrowed.terminal());
            borrowed.type("2\n");
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()), new PrintWriter(err),
                                new String[]{"config", "--no-input=false", "roles", "--plan", "?"});

            assertAll(
                                () -> assertTrue(outcome.proceed(), err.toString()),
                                () -> assertEquals(List.of("config", "--no-input=false", "roles", "--plan", second),
                                                    outcome.args(), err.toString()));
        }
    }

    @Test
    @DisplayName("what stands behind a lone -- is data: a value there that reads like --no-input=true still asks")
    void aTokenBehindTheBoundaryIsNoOption() throws Exception {
        var first = "pln-" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var second = "pln-" + Generators.letterStrings(9, 12).next().toLowerCase(Locale.ROOT);
        try (var fixture = RuntimeFixture.create();
             var borrowed = VirtualScreenTerminal.create(120, 30)) {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((request, response) -> {
                if ("/api/v1/plans".equals(request.target())) {
                    response.json(200, "{\"plans\":["
                                        + "{\"id\":\"" + first + "\",\"title\":\"One\",\"project\":\"p\","
                                        + "\"phase\":\"execute\",\"state\":\"running\"},"
                                        + "{\"id\":\"" + second + "\",\"title\":\"Two\",\"project\":\"p\","
                                        + "\"phase\":\"finalize\",\"state\":\"waiting_for_you\"}]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), fixture.base().getParent(), true,
                                ClientEnvironment.capture(fixture.environment()), () -> {
                                    throw new IllegalStateException("a scoped terminal must be used");
                                }, null);
            context.useTerminal(borrowed.terminal());
            borrowed.type("2\n");
            var err = new StringWriter();

            var outcome = ProjectSelector.rewrite(context, new PrintWriter(new StringWriter()), new PrintWriter(err),
                                new String[]{"config", "show", "--plan", "?", "--", "--no-input=true"});

            assertAll(
                                () -> assertTrue(outcome.proceed(), err.toString()),
                                () -> assertEquals(List.of("config", "show", "--plan", second, "--", "--no-input=true"),
                                                    outcome.args(), err.toString()));
        }
    }

    private static EnrolledProject project(String id) {
        return new EnrolledProject(id, id, null, ProjectReadiness.READY, null, 0, 0, 0, null, false, false, null);
    }
}
