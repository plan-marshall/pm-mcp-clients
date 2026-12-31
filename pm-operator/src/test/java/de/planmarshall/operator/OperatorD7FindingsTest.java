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
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;

import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.TuiRow;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import picocli.CommandLine.Command;

/** Findings of the code audit in the refusals and the checks of single verbs (PLAN-UI3-15, deliverable 7). */
@EnableGeneratorController
@DisplayName("code audit: what single verbs check and refuse")
class OperatorD7FindingsTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final CopyOnWriteArrayList<String> requests = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<String> bodies = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private OperatorContext context() {
        return new OperatorContext(fixture.environment(), tempDir, true);
    }

    private int execute(String... args) {
        return PmOperator.execute(context(), new PrintWriter(out), new PrintWriter(err), args);
    }

    private String error() {
        return TestText.plain(err.toString()).replaceAll("\\s+", " ");
    }

    @Test
    @DisplayName("catalogue set sends confirmed false for a member the read did not list (CC-058)")
    void catalogueSetConfirmsOnlyWhatWasConfirmed() throws Exception {
        var key = Generators.letterStrings(4, 8).next();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method())) {
                response.json(200, "{\"catalogue\":\"domains\",\"records\":[]}");
            } else {
                bodies.add(request.bodyText());
                response.json(200, "{}");
            }
        });

        int code = execute("catalogue", "domains", "set", key, "implementation", "gradle");

        assertAll(
                            () -> assertEquals(0, code, error()),
                            () -> assertEquals(1, bodies.size(), requests.toString()),
                            () -> assertTrue(bodies.getFirst().contains("\"confirmed\":false"), bodies.toString()));
    }

    @Test
    @DisplayName("catalogue set --yes sends confirmed true (CC-058)")
    void catalogueSetWithYesConfirms() throws Exception {
        var key = Generators.letterStrings(4, 8).next();
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, "{\"catalogue\":\"domains\",\"records\":[]}");
            } else {
                bodies.add(request.bodyText());
                response.json(200, "{}");
            }
        });

        int code = execute("catalogue", "domains", "set", key, "implementation", "gradle", "--yes");

        assertAll(
                            () -> assertEquals(0, code, error()),
                            () -> assertTrue(bodies.getFirst().contains("\"confirmed\":true"), bodies.toString()));
    }

    @Test
    @DisplayName("cleanup --release of an item that is not kept is refused and writes nothing (CC-012)")
    void releaseOfAnUnknownItemWritesNothing() throws Exception {
        var unknown = "plan:" + Generators.letterStrings(5, 9).next();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method()) && "/api/v1/system/cleanup/kept".equals(request.target())) {
                response.json(200, """
                                    [{"id": "token-usage", "kind": "plan", "title": "t", "how": "exclude",
                                      "kept_at": "13 Oct", "who": "the console"}]
                                    """);
            } else {
                response.json(200, "{}");
            }
        });

        int code = execute("cleanup", "--release", unknown);

        assertAll(
                            () -> assertEquals(1, code, error() + out),
                            () -> assertTrue(error().contains(unknown + " is not in the list of kept items."
                                                + " pm-operator cleanup --kept shows it."), error()),
                            () -> assertTrue(requests.stream().noneMatch(request -> request.startsWith("PUT")),
                                                requests.toString()));
    }

    @Test
    @DisplayName("sweep says on stderr that the runtime reported no candidates (CC-190)")
    void sweepUnavailableIsARefusal() throws Exception {
        fixture.start((request, response) -> response.json(200, "{}"));

        int code = execute("sweep");

        assertAll(
                            () -> assertEquals(1, code, error()),
                            () -> assertTrue(error().contains("\u2717 The runtime did not report the sweep's candidates."),
                                                error()),
                            () -> assertFalse(out.toString().contains("did not report the sweep"), out.toString()));
    }

    @Test
    @DisplayName("epic takes no --all, which did nothing (CC-064)")
    void epicTakesNoAll() throws Exception {
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.send(404, null, "");
        });

        int code = execute("epic", "ep-" + Generators.letterStrings(3, 6).next(), "--all");

        assertAll(
                            () -> assertEquals(2, code, error()),
                            () -> assertTrue(error().contains("--all is not an option for epic"), error()));
    }

    /** A verb whose dialogue lets the missing input leave its call. */
    @Command(name = "probe")
    static final class LeavingCommand implements Callable<Integer> {

        private final String need;

        LeavingCommand(String need) {
            this.need = need;
        }

        @Override
        public Integer call() {
            throw new StartPrompt.MissingInputException("probe.state", need, null);
        }
    }

    @Test
    @DisplayName("a missing input that leaves a verb ends with 3 and the line that names it (CC-173)")
    void missingInputThatEscapesIsNotFinished() {
        var need = "--" + Generators.letterStrings(4, 8).next();
        var commandLine = PmOperator.commandLine(context(), new LeavingCommand(need), new PrintWriter(out),
                            new PrintWriter(err));

        int code = commandLine.execute();

        assertAll(
                            () -> assertEquals(StartPrompt.EXIT_NOT_FINISHED, code, error()),
                            () -> assertTrue(out.toString().contains("Needs a choice: " + need), out + error()));
    }

    @Test
    @DisplayName("--json is what the parser matched: the value of another option is no flag (CC-170)")
    void aValueIsNoFlag() {
        var id = Generators.letterStrings(4, 8).next();
        var context = context();

        assertAll(
                            () -> assertFalse(PmOperator.machineReadable(context, "answer", id, "--note", "--json")),
                            () -> assertTrue(PmOperator.machineReadable(context, "plans", "--json")),
                            () -> assertFalse(PmOperator.machineReadable(context, "plans", "--json=false")),
                            () -> assertTrue(PmOperator.machineReadable(context, "plan", id, "--json")),
                            () -> assertTrue(PmOperator.machineReadable(context, "no-such-verb", "--json"),
                                                "a line the parser refuses keeps the token scan"));
    }

    @Test
    @DisplayName("--no-input of a refused line is read as --json is: not behind --, and by its value (R2-N4)")
    void noInputIsReadAsJsonIs() {
        var context = context();
        var bogus = "--" + Generators.letterStrings(4, 8).next();

        assertAll(
                            () -> assertTrue(PmOperator.noInput(context, "plan", "add", bogus, "--no-input")),
                            () -> assertFalse(PmOperator.noInput(context, "plan", "add", bogus, "--", "--no-input"),
                                                "what stands behind -- is data"),
                            () -> assertFalse(PmOperator.noInput(context, "plan", "add", bogus, "--no-input=false")),
                            () -> assertFalse(PmOperator.noInput(context, "plan", "add", "--no-input=false")),
                            () -> assertTrue(PmOperator.noInput(context, "config", "--no-input", "documents", "--no-input=false"),
                                                "told never to ask before the sub-verb, the run asks nothing"),
                            () -> assertTrue(PmOperator.noInput(context, "config", "--no-input", "set", bogus.substring(2), bogus.substring(2),
                                                "--no-input=false", "--project"), "an open project changes nothing of it"),
                            () -> assertTrue(PmOperator.noInput(context, "plan", "add", "--no-input")));
    }

    @Test
    @DisplayName("the help request is read from the line the program runs, with --help on every verb (CC-169)")
    void helpIsReadFromTheRealLine() {
        var id = Generators.letterStrings(4, 8).next();
        var context = context();

        assertAll(
                            () -> assertTrue(PmOperator.helpOrVersionRequested(context, "answer", id, "--note", "--help"),
                                                "the real line refuses --help as a note, so the error is human text"),
                            () -> assertTrue(PmOperator.helpOrVersionRequested(context, "plan", "add", "--help")),
                            () -> assertTrue(PmOperator.helpOrVersionRequested(context, "status", "--help")),
                            () -> assertFalse(PmOperator.helpOrVersionRequested(context, "plans", "--json")));
    }

    @Nested
    @DisplayName("the refusal of a level")
    class Levels {

        private static HttpResponse refused(int status, String body) {
            return new HttpResponse(status, "application/json", body.getBytes(StandardCharsets.UTF_8));
        }

        @Test
        @DisplayName("names in its fix what the body carries (CC-083)")
        void fixCarriesTheBodysValues() {
            var project = Generators.letterStrings(5, 10).next();

            var refusal = LoadRefusal.of("en", refused(409,
                                "{\"error\":\"enrolment_tampered\",\"project_id\":\"" + project + "\"}"), "plan");

            assertEquals("Review the change, then accept it: pm-operator accept-edit enrolment " + project + ".",
                                refusal.fix());
        }

        @Test
        @DisplayName("reads the code in every shape the printed refusal reads (CC-084)")
        void readsTheNestedCode() {
            var refusal = LoadRefusal.of("en", refused(403, "{\"error\":{\"code\":\"project_not_enrolled\"}}"),
                                "plan");

            assertEquals("The project is not enrolled", refusal.title());
        }

        @Test
        @DisplayName("a refused start act reads the code where the printed refusal reads it (CC-084)")
        void startActReadsTheNestedCode() {
            var act = new StartApi.StartActException("add_issue",
                                refused(409, "{\"error\":{\"code\":\"project_not_enrolled\"}}"));

            assertEquals(ApiErrorCode.PROJECT_NOT_ENROLLED, act.code());
        }

        @Test
        @DisplayName("of an answer the client cannot read is the catalogue's own, never the failure's message (CC-093)")
        void unreadableAnswerHasItsOwnTexts() {
            var refusal = LoadRefusal.unreadable("en", "plan");

            assertAll(
                                () -> assertEquals("The runtime's answer cannot be read", refusal.title()),
                                () -> assertEquals(List.of("__refusal__.plan", "__refusal__.plan.cause",
                                                                        "__refusal__.plan.fix"),
                                                    refusal.rows().stream().map(TuiRow::id).toList()));
        }
    }
}
