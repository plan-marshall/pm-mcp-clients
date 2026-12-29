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
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.source.lesson.LessonPremiseCheckResult;
import de.planmarshall.api.source.lesson.LessonPremiseEvidence;
import de.planmarshall.api.source.lesson.PremiseEvidenceKind;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.transcript.TerminalTestDriver;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * {@code lesson check <lesson_id>}, the premise check of a lesson on its own, and the start of a
 * plan from a lesson, which is {@code plan add --lesson <lesson_id>} (UC-STA-8, 18-starting.adoc).
 */
@EnableGeneratorController
@DisplayName("LessonSourceCommand")
@EnabledOnOs({OS.MAC, OS.LINUX})
class LessonSourceCommandTest {

    private static final String PROJECT = "pm-mcp-clients";
    private static final String HOLDS = new LessonPremiseCheckResult("les-0007",
                        LessonPremiseCheckResult.STATUS_HOLDS, List.of(), null).toJson();
    private static final String BROKEN = new LessonPremiseCheckResult("les-0009",
                        LessonPremiseCheckResult.STATUS_BROKEN,
                        List.of(new LessonPremiseEvidence(PremiseEvidenceKind.FILE, "src/Old.java", "src/Old.java",
                                            null)),
                        null).toJson();

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private int run(String... args) {
        return runIn(fixture.base().getParent(), args);
    }

    private int runIn(Path directory, String... args) {
        var environment = fixture.environment();
        var context = new OperatorContext(environment, fixture.base().getParent(), true,
                            ClientEnvironment.capture(environment),
                            new OperatorContext.Seams(null, null, null, directory));
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private FakeRuntimeServer lessonServer() throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        return fixture.start((request, response) -> {
            var target = request.target();
            if (target.endsWith("les-0007/premise-check")) {
                response.json(200, HOLDS);
            } else if (target.endsWith("les-0009/premise-check")) {
                response.json(200, BROKEN);
            } else {
                response.send(404, null, "Not found: " + target);
            }
        });
    }

    @Test
    @DisplayName("lesson without subcommands is a usage error: its usage on stderr")
    void lessonUsage() {
        assertEquals(2, run("lesson"));
        assertTrue(TestText.plain(err.toString()).contains("Usage: pm-operator lesson"), err.toString());
        assertEquals("", out.toString());
    }

    @Test
    @DisplayName("lesson check without the lesson id refuses on stderr, nothing of it on stdout")
    void lessonCheckRequiresId() {
        var code = run("lesson", "check");
        assertAll(
                            () -> assertEquals(2, code),
                            () -> assertTrue(err.toString().contains("lesson check needs <lesson_id>."), err.toString()),
                            () -> assertEquals("", out.toString()));
    }

    @Test
    @DisplayName("lesson check reports a holding premise")
    void lessonCheckHolds() throws Exception {
        lessonServer();

        assertEquals(0, run("lesson", "check", "les-0007", "--project", PROJECT));
        assertTrue(out.toString().contains("the premise holds"), out.toString());
    }

    @Test
    @DisplayName("lesson check reports the missing files and symbols of a broken premise")
    void lessonCheckBroken() throws Exception {
        lessonServer();

        assertEquals(1, run("lesson", "check", "les-0009", "--project", PROJECT));
        var output = out.toString();
        assertTrue(output.contains("the premise is broken"), output);
        assertTrue(output.contains("src/Old.java"), output);
    }

    @Test
    @DisplayName("lesson release prints the issue body for the operator to file and says that nothing was sent")
    void lessonReleasePrintsTheIssueBody() throws Exception {
        var id = Generators.letterStrings(4, 12).next();
        var heading = Generators.letterStrings(8, 20).next();
        var text = Generators.letterStrings(8, 20).next();
        var server = releaseServer(200, "{\"lesson_id\":\"" + id + "\",\"status\":\"released\","
                            + "\"issue_body\":\"" + heading + "\\n\\n\\u001b[31m" + text + "\"}");

        var code = run("lesson", "release", "--lesson", id, "--project", PROJECT);
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(output.startsWith("The issue for " + id + ". Read it before you file it."), output),
                            () -> assertTrue(output.contains(heading + "\n\n" + text), output),
                            () -> assertFalse(output.contains("\u001b[31m"), output),
                            () -> assertTrue(output.contains("Nothing was sent. Copy this text into a new issue at "
                                                + "https://github.com/plan-marshall/plan-marshall-mcp/issues; plan-marshall files none itself."), output),
                            () -> assertTrue(output.contains("That ends your part: " + id
                                                + " stays on this machine, and no further command is needed."), output),
                            () -> assertEquals(List.of("/api/v1/projects/" + PROJECT
                                                                    + "/actions/lesson_release {\"lesson_id\":\"" + id + "\"}"),
                                                releases(server)));
    }

    private static List<String> releases(FakeRuntimeServer server) {
        return server.requests().stream().filter(request -> "POST".equals(request.method()))
                            .map(request -> request.target() + " " + request.bodyText()).toList();
    }

    @Test
    @DisplayName("lesson release without --project takes the enrolled project of the working directory")
    void lessonReleaseOfTheWorkingDirectory() throws Exception {
        var id = Generators.letterStrings(4, 12).next();
        var checkout = Files.createDirectories(fixture.base().resolve(PROJECT));
        Files.createDirectories(checkout.resolve(".git"));
        var server = releaseServer(200, "{\"lesson_id\":\"" + id + "\",\"status\":\"already_promoted\"}");

        var code = runIn(checkout, "lesson", "release", "--lesson", id);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(List.of("/api/v1/projects/" + PROJECT
                                                                    + "/actions/lesson_release {\"lesson_id\":\"" + id + "\"}"),
                                                releases(server)));
    }

    @ParameterizedTest(name = "lesson {0} {1}")
    @CsvSource({"release, --lesson", "check, "})
    @DisplayName("without --project outside an enrolled checkout the verb is refused and asks for no lesson")
    void lessonVerbOutsideACheckout(String verb, @Nullable String option) throws Exception {
        var id = Generators.letterStrings(4, 12).next();
        var other = Files.createDirectories(fixture.base().resolve("dir-" + Generators.letterStrings(4, 8).next()));
        Files.createDirectories(other.resolve(".git"));
        var server = releaseServer(200, "{}");

        var code = option == null ? runIn(other, "lesson", verb, id) : runIn(other, "lesson", verb, option, id);

        assertAll(
                            () -> assertEquals(1, code),
                            () -> assertFalse(err.toString().isBlank(), "the refusal is said"),
                            () -> assertEquals(List.of(), releases(server)),
                            () -> assertTrue(server.requests().stream().noneMatch(request -> request.target().contains(id)),
                                                server.requests().toString()));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
                        audience_mismatch | it is about this project, not about plan-marshall.
                        duplicate         | another lesson already states the same: %s. Release that one.
                        unavailable       | it is retired, or its file cannot be read.
                        later_reason      | the runtime gave a reason this client does not know. Update the client.
                        """)
    @DisplayName("a refused lesson release names its reason on stderr and exits 1")
    void lessonReleaseRefused(String reason, String text) throws Exception {
        var id = Generators.letterStrings(4, 12).next();
        var duplicate = Generators.letterStrings(4, 12).next();
        releaseServer(409, "{\"error\":\"act_not_available\",\"lesson_id\":\"" + id
                            + "\",\"status\":\"refused\",\"reason\":\"" + reason + "\",\"duplicates\":[\"" + duplicate + "\"]}");

        var code = run("lesson", "release", "--lesson", id, "--project", PROJECT);
        assertAll(
                            () -> assertEquals(1, code),
                            () -> assertTrue(err.toString().contains(id + " was not released: " + text.formatted(duplicate)),
                                                err.toString()),
                            () -> assertEquals("", out.toString()));
    }

    @ParameterizedTest(name = "with its text: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("lesson release says when the text was handed over before, and prints it again where the runtime sends it")
    void lessonReleaseAlready(boolean sent) throws Exception {
        var id = Generators.letterStrings(4, 12).next();
        var text = Generators.letterStrings(13, 20).next();
        releaseServer(200, "{\"lesson_id\":\"" + id + "\",\"status\":\"already_promoted\""
                            + (sent ? ",\"issue_body\":\"" + text + "\"" : "") + "}");

        assertEquals(0, run("lesson", "release", "--lesson", id, "--project", PROJECT), err.toString());
        assertTrue(out.toString().contains("The text for " + id + " was already handed to you once. Nothing changed."),
                            out.toString());
        assertEquals(sent, out.toString().contains(text), out.toString());
    }

    private FakeRuntimeServer releaseServer(int status, String body) throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        return fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, "{\"projects\":[{\"project_id\":\"" + PROJECT + "\"}]}");
            } else {
                response.json(status, body);
            }
        });
    }

    @Test
    @DisplayName("lesson check claims nothing and starts nothing")
    void lessonCheckStartsNothing() throws Exception {
        var server = lessonServer();

        run("lesson", "check", "les-0009", "--project", PROJECT);

        var targets = server.requests().stream().map(FakeRuntimeServer.Request::target).toList();
        assertAll(
                            () -> assertTrue(targets.stream().anyMatch(target -> target.endsWith("les-0009/premise-check")),
                                                targets.toString()),
                            () -> assertTrue(targets.stream().noneMatch(target -> target.endsWith("/claim")
                                                                    || target.endsWith("/retire") || target.endsWith("/start")),
                                                targets.toString()));
    }

    @Test
    @DisplayName("plan add --lesson starts a plan from the lesson")
    void planAddFromALesson() throws Exception {
        var lesson = "L-" + Generators.integers(1, 999).next();

        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .scenario(StandardScenarios.START_SOURCES).timing(MockTiming.ORDERED).build());
             var driver = TerminalTestDriver.create()) {
            var self = ProcessHandle.current();
            Files.createDirectories(runtime.paths().stateDir());
            Files.writeString(runtime.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                                + self.info().startInstant().orElseThrow() + "\"}", StandardCharsets.UTF_8);
            var environment = new HashMap<>(runtime.environment());
            environment.put("LANG", "en_US.UTF-8");
            driver.project(environment, runtime.base().getParent());
            driver.endOfInput();

            var code = TranscriptVerbRunner.run(driver.context(), driver.writer(), driver.writer(),
                                "plan", "add", "--project", PROJECT, "--lesson", lesson, "--no-input");

            var rendered = driver.render();
            assertAll(
                                () -> assertEquals(0, code, rendered),
                                () -> assertTrue(rendered.contains("Lesson"), rendered),
                                () -> assertTrue(rendered.contains("has started"), rendered));
        }
    }

    @Test
    @DisplayName("start plan --lesson is no verb: it is reported with the usage exit code")
    void startPlanLessonIsUnknown() {
        assertEquals(2, run("start", "plan", PROJECT, "--lesson", "les-0007"));
    }
}
