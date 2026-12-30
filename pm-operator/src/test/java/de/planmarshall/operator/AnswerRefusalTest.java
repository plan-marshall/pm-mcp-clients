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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Every response is checked before the dialogue prints success, and the nouns of the result lines
 * come from the envelope's scope, blocks, project and plan, never from its subject text.
 */
@DisplayName("AnswerCommand checks responses and takes its nouns from the envelope")
@EnableGeneratorController
class AnswerRefusalTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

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

    @Test
    @DisplayName("a withdraw the runtime refuses exits non-zero with the refusal")
    void refusedWithdraw() throws Exception {
        var failure = text();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, planEnvelope());
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/withdraw".equals(request.target())) {
                response.json(500, errorBody(failure));
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var code = run("en", "x\n\n".getBytes(StandardCharsets.UTF_8), "answer", "Q-001", "-i");

        assertNotEquals(0, code);
        assertTrue(err.toString().contains("The runtime refused"), err.toString());
    }

    @Test
    @DisplayName("an own-words answer the runtime refuses exits non-zero with the refusal")
    void refusedOwnWordsAnswer() throws Exception {
        var words = text();
        var failure = text();
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(target) && "GET".equals(request.method())) {
                response.json(200, ownWordsEnvelope());
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/interpret".equals(target)) {
                response.json(200, """
                                    {"interpretation_type":"option","read_back_text":"%s","understood":true}
                                    """.formatted(words));
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(target)) {
                response.json(500, errorBody(failure));
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var code = run("en", ("w\n" + words + "\n\n").getBytes(StandardCharsets.UTF_8), "answer", "Q-001", "-i");

        assertNotEquals(0, code);
        assertTrue(err.toString().contains("The runtime refused"), err.toString());
    }

    @Test
    @DisplayName("answer Q-999 later checks that the decision exists")
    void laterOnUnknownDecision() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> response.send(404, null, "{\"error\":\"scope_not_found\"}")));

        var code = run("en", new byte[0], "answer", "Q-999", "later");

        assertEquals(1, code);
        assertTrue(err.toString().contains("No decision or waiver request called Q-999"), err.toString());
    }

    @Test
    @DisplayName("the German result lines select the noun of a plan, an epic and an entry")
    void germanNouns() throws Exception {
        var project = text();
        fixture.start(OpenDecisions.listing((request, response) -> {
                                var target = request.target();
                                if ("/api/v1/plans/fix-relay/decisions/Q-PLAN".equals(target)) {
                                    response.json(200, envelope("Q-PLAN", "plan", "plan", "plan " + text(), project));
                                } else if ("/api/v1/epics/relay-hardening/decisions/Q-EPIC".equals(target)) {
                                    response.json(200, envelope("Q-EPIC", "epic", "epic", "epic " + text(), project));
                                } else if ("/api/v1/entries/ent-41/decisions/Q-ENTRY".equals(target)) {
                                    response.json(200, envelope("Q-ENTRY", "plan", "entry", "start in " + project, project));
                                } else if (target.endsWith("/answer") || target.endsWith("/withdraw")) {
                                    response.json(200, "{\"ok\":true}");
                                } else {
                                    response.send(404, null, "");
                                }
                            }, "/api/v1/plans/fix-relay/decisions/Q-PLAN", "/api/v1/epics/relay-hardening/decisions/Q-EPIC",
                            "/api/v1/entries/ent-41/decisions/Q-ENTRY"));

        assertGerman("der Plan wartet darauf.", "answer", "Q-PLAN", "later");
        assertGerman("du hast den Plan gebeten, neu zu \u00fcberlegen.", "answer", "Q-PLAN", "withdraw", "--no-input");
        assertGerman("das Epic wartet darauf.", "answer", "Q-EPIC", "later");
        assertGerman("du hast das Epic gebeten, neu zu \u00fcberlegen.", "answer", "Q-EPIC", "withdraw", "--no-input");
        assertGerman("der Start in " + project + " wartet darauf.", "answer", "Q-ENTRY", "later");
        assertGerman("du hast den Start in " + project + " gebeten, neu zu \u00fcberlegen.", "answer", "Q-ENTRY", "withdraw", "--no-input");
    }

    @Test
    @DisplayName("the dissent names the voter whose reason is the summary, not the first voter")
    void dissentByMatchingSummary() throws Exception {
        var firstVoter = text();
        var dissenter = text();
        var firstReason = text();
        var summary = text();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target())) {
                response.json(200, dissentEnvelope(firstVoter, firstReason, dissenter, summary));
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var code = run("en", new byte[0], "answer", "Q-001", "--no-input");

        assertEquals(3, code);
        assertTrue(out.toString().contains("Against it (" + dissenter + "): " + summary), out.toString());
        assertFalse(out.toString().contains("Against it (" + firstVoter + ")"), out.toString());
    }

    @Test
    @DisplayName("a supporting vote with the summary's reason is never named as the dissenter")
    void dissentNeverNamesSupporter() throws Exception {
        var supporter = text();
        var dissenter = text();
        var summary = text();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target())) {
                response.json(200, sharedReasonEnvelope(supporter, dissenter, summary));
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var code = run("en", new byte[0], "answer", "Q-001", "--no-input");

        assertEquals(3, code);
        assertTrue(out.toString().contains("Against it (" + dissenter + "): " + summary), out.toString());
        assertFalse(out.toString().contains("Against it (" + supporter + ")"), out.toString());
    }

    @Test
    @DisplayName("with --plan a 404 on the answer asks no other path")
    void scopedNotFoundStaysScoped() throws Exception {
        var planId = text();
        var targets = new ArrayList<String>();
        fixture.start((request, response) -> {
            var target = request.target();
            targets.add(request.method() + " " + target);
            if (("/api/v1/plans/" + planId + "/decisions/Q-001").equals(target) && "GET".equals(request.method())) {
                response.json(200, planEnvelope());
            } else {
                response.send(404, null, "{\"error\":\"scope_not_found\"}");
            }
        });

        var code = run("en", new byte[0], "answer", "Q-001", "1", "--plan", planId);

        assertEquals(1, code);
        assertTrue(err.toString().contains("Q-001 is closed. Nothing was sent."), err.toString());
        assertTrue(targets.stream().allMatch(t -> t.contains(" /api/v1/plans/" + planId + "/decisions/Q-001")), targets.toString());
    }

    @ParameterizedTest(name = "of the plan --plan names: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("an address beside --plan names the decision of that plan, and nothing where it names another scope")
    void addressBesideThePlan(boolean ofThatPlan) throws Exception {
        var planId = text();
        var address = (ofThatPlan ? planId : planId + "-" + text()) + "/Q-001";
        var targets = new ArrayList<String>();
        fixture.start((request, response) -> {
            targets.add(request.target());
            if ("GET".equals(request.method())) {
                response.json(200, planEnvelope());
            } else {
                response.json(200, "{\"ok\":true}");
            }
        });

        run("en", new byte[0], "answer", address, "1", "--plan", planId);

        var path = "/api/v1/plans/" + planId + "/decisions/Q-001";
        assertAll(
                            () -> assertEquals(ofThatPlan, targets.contains(path), targets.toString()),
                            () -> assertTrue(targets.stream().allMatch(target -> target.startsWith(path)), targets.toString()),
                            () -> assertEquals(!ofThatPlan, err.toString().contains(address), err.toString()));
    }

    private static final String UNREADABLE = "Q-001 could not be read, so it is not known whether it has parts;"
                        + " nothing was sent. Answer it in the dialogue.";

    @ParameterizedTest(name = "a {0} on the first read of {1} is a failed read, not a decision")
    @CsvSource({"500, answer Q-001 --no-input", "503, answer Q-001 --no-input", "500, answer Q-001 1",
                        "502, answer Q-001 later"})
    @DisplayName("a failed first read prints the unreadable line on stderr and exits 1, with no status on screen")
    void failedFirstReadIsUnreadable(int status, String command) throws Exception {
        var failure = text();
        var posted = new ArrayList<String>();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(status, errorBody(failure));
            } else {
                posted.add(request.target());
                response.json(200, "{\"ok\":true}");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var code = run("en", new byte[0], command.split(" "));

        assertAll(
                            () -> assertEquals(1, code),
                            () -> assertTrue(err.toString().contains(UNREADABLE), err.toString()),
                            () -> assertFalse(out.toString().contains(UNREADABLE), out.toString()),
                            () -> assertFalse((out.toString() + err).contains("HTTP " + status), out + " " + err),
                            () -> assertTrue(posted.isEmpty(), posted.toString()));
    }

    @ParameterizedTest(name = "a first read that never reaches an answer, for {0}")
    @ValueSource(strings = {"answer Q-001 --no-input", "answer Q-001 1", "answer Q-001 later"})
    @DisplayName("a transport failure on the first read is as unreadable as a refused one: the line on stderr, exit 1, nothing sent")
    void transportFailureOnTheFirstReadIsUnreadable(String command) throws Exception {
        var posted = new ArrayList<String>();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("GET".equals(request.method())) {
                response.raw("this is no http response\r\n\r\n");
            } else {
                posted.add(request.target());
                response.json(200, "{\"ok\":true}");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var code = run("en", new byte[0], command.split(" "));

        assertAll(
                            () -> assertEquals(1, code, err.toString()),
                            () -> assertTrue(err.toString().contains(UNREADABLE), err.toString()),
                            () -> assertFalse(out.toString().contains(UNREADABLE), out.toString()),
                            () -> assertTrue(posted.isEmpty(), posted.toString()));
    }

    @ParameterizedTest(name = "{0} is no decision of Q-001: {2}")
    @CsvSource(delimiter = '|', value = {
                        "another id | --no-input | OTHER",
                        "another id | 1 | OTHER",
                        "a body without an id | --no-input | NOID",
                        "a body that is no JSON | 1 | NOJSON"})
    @DisplayName("a first read that returns no decision of the id asked for prints the unreadable line on stderr and exits 1")
    void mismatchedFirstReadIsUnreadable(String name, String argument, String kind) throws Exception {
        var other = "Q-" + Generators.integers(100, 999).next();
        var body = switch (kind) {
            case "OTHER" -> envelope(other, "plan", "plan", "plan " + text(), text());
            case "NOID" -> envelope("Q-001", "plan", "plan", "plan " + text(), text()).replace("\"id\": \"Q-001\",", "");
            default -> "not json " + text();
        };
        var posted = new ArrayList<String>();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, body);
            } else {
                posted.add(request.target());
                response.json(200, "{\"ok\":true}");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var code = run("en", new byte[0], "answer", "Q-001", argument);

        assertAll(
                            () -> assertEquals(1, code, name),
                            () -> assertTrue(err.toString().contains(UNREADABLE), err.toString()),
                            () -> assertFalse(out.toString().contains(UNREADABLE), out.toString()),
                            () -> assertFalse(out.toString().contains(other + " for"), out.toString()),
                            () -> assertTrue(posted.isEmpty(), posted.toString()));
    }

    @Test
    @DisplayName("an option key of ten digits is shown, never parsed into an exception")
    void tenDigitOptionKey() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target())) {
                response.json(200, envelope("Q-001", "plan", "plan", "plan storage-v2", "pm-mcp-clients")
                                    .replace("{\"key\": \"1\", \"label\": \"Yes\"}",
                                                        "{\"key\": \"9999999999\", \"label\": \"Yes\"}, {\"key\": \"2\", \"label\": \"No\"}"));
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var code = run("en", new byte[0], "answer", "Q-001", "--no-input");

        assertEquals(3, code, err.toString());
        assertTrue(out.toString().contains("Needs a choice: answer Q-001 9999999999|2|later|withdraw"), out.toString());
    }

    @ParameterizedTest(name = "{0} refused as {1}")
    @CsvSource(delimiter = '|', value = {
                        "later    | conflict         | Something changed in the meantime: the decision was updated.",
                        "later    | already_answered | The question was already answered elsewhere.",
                        "withdraw | conflict         | Something changed in the meantime: the decision was updated.",
                        "withdraw | already_answered | The question was already answered elsewhere."})
    @DisplayName("a decision refusal of later and withdraw prints the decision and exits 1, never the console's error pattern")
    void decisionRefusalOfLaterAndWithdraw(String act, String code, String text) throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, planEnvelope());
            } else if (request.target().startsWith("/api/v1/plans/fix-relay/decisions/Q-001/")) {
                response.json(409, "{\"error\":\"%s\"}".formatted(code));
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var exit = run("en", new byte[0], "answer", "Q-001", act, "--no-input");

        assertAll(
                            () -> assertEquals(1, exit, err.toString()),
                            () -> assertTrue(err.toString().contains(text), err.toString()),
                            () -> assertFalse(out.toString().contains(text), out.toString()));
    }

    @Test
    @DisplayName("a direct answer refused as a conflict prints the decision as it stands and exits 1")
    void directAnswerConflictPrintsTheDecision() throws Exception {
        var refused = new AtomicBoolean();
        var before = Generators.letterStrings(12, 16).next();
        var now = Generators.letterStrings(17, 20).next();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, titled(planEnvelope(), refused.get() ? now : before));
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(request.target())) {
                refused.set(true);
                response.json(409, "{\"error\":\"conflict\"}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var exit = run("en", new byte[0], "answer", "Q-001", "1");

        assertAll(
                            () -> assertEquals(1, exit, err.toString()),
                            () -> assertTrue(err.toString().contains("Something changed in the meantime"), err.toString()),
                            () -> assertTrue(out.toString().contains(now), out.toString()),
                            () -> assertFalse(out.toString().contains(before), out.toString()));
    }

    /** The envelope with another title. */
    private static String titled(String envelope, String title) {
        return envelope.replaceFirst("\"title\": *\"[^\"]*\"", "\"title\": \"" + title + "\"");
    }

    @Test
    @DisplayName("an interactive answer refused as invalid prints the refusal and asks the part again")
    void interactiveInvalidAnswerAsksAgain() throws Exception {
        var posts = new AtomicInteger();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, planEnvelope());
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(request.target())) {
                if (posts.incrementAndGet() == 1) {
                    response.json(422, "{\"error\":\"invalid_answer\",\"message\":\"no such option\"}");
                } else {
                    response.json(200, "{\"ok\":true}");
                }
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var exit = run("en", "1\n1\n".getBytes(StandardCharsets.UTF_8), "answer", "Q-001", "-i");

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertTrue(out.toString().contains(
                                                "This answer does not fit the part: no such option"), out.toString()),
                            () -> assertTrue(out.toString().split("Which\\?", -1).length - 1 >= 2,
                                                "the part is asked again: " + out),
                            () -> assertEquals(2, posts.get(), "the answer is sent again, after the part is asked again"));
    }

    @Test
    @DisplayName("an interactive answer refused as a conflict prints the decision and exits 1")
    void interactiveConflictExitsOne() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, planEnvelope());
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(request.target())) {
                response.json(409, "{\"error\":\"already_answered\"}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var exit = run("en", "1\n".getBytes(StandardCharsets.UTF_8), "answer", "Q-001", "-i");

        assertAll(
                            () -> assertEquals(1, exit, err.toString()),
                            () -> assertTrue(out.toString().contains("already answered elsewhere"), out.toString()));
    }

    @Test
    @DisplayName("an interactive answer refused as dependency_unanswered names the part and asks again")
    void interactiveDependencyUnansweredAsksAgain() throws Exception {
        var posts = new AtomicInteger();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, planEnvelope());
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(request.target())) {
                if (posts.incrementAndGet() == 1) {
                    response.json(422, "{\"error\":\"dependency_unanswered\"}");
                } else {
                    response.json(200, "{\"ok\":true}");
                }
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var exit = run("en", "1\n1\n".getBytes(StandardCharsets.UTF_8), "answer", "Q-001", "-i");

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertTrue(out.toString().contains(
                                                                    "Answer the parts in order; one of them is still unanswered."),
                                                out.toString()),
                            () -> assertEquals(2, posts.get(), "the answer is sent again after the part is asked again"));
    }

    @ParameterizedTest(name = "in {0}: {1}")
    @CsvSource(delimiter = '|', value = {
                        "en | The connection broke: it is not known whether the answer to Q-001 was taken.",
                        "de | Die Verbindung ist abgebrochen: Es ist nicht bekannt, ob die Antwort auf Q-001 angenommen wurde."})
    @DisplayName("an answer without a readable reply is not known to be taken: its line on stderr, never on stdout, exit 1")
    void unknownActOnStderr(String language, String text) throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, planEnvelope());
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(request.target())) {
                response.raw("this is no http response\r\n\r\n");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var exit = run(language, "1\n".getBytes(StandardCharsets.UTF_8), "answer", "Q-001", "-i");

        assertAll(
                            () -> assertEquals(1, exit, err.toString()),
                            () -> assertTrue(err.toString().contains(text), err.toString()),
                            () -> assertFalse(out.toString().contains(text), out.toString()));
    }

    @ParameterizedTest(name = "{0} refused as {1} in German")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
                        "later    | conflict              | NULL           | In der Zwischenzeit hat sich etwas geändert: Die Entscheidung wurde aktualisiert.",
                        "withdraw | already_answered      | NULL           | Die Frage wurde bereits an anderer Stelle beantwortet.",
                        "later    | invalid_answer        | no such option | Diese Antwort passt nicht zu dem Teil: no such option",
                        "withdraw | dependency_unanswered | NULL           | Beantworte die Teile der Reihe nach; einer davon ist noch offen."})
    @DisplayName("the decision refusals read German in German, with the decision's own exit 1")
    void decisionRefusalInGerman(String act, String code, @Nullable String message, String text) throws Exception {
        var body = message == null || message.isBlank() ? "{\"error\":\"%s\"}".formatted(code)
                            : "{\"error\":\"%s\",\"message\":\"%s\"}".formatted(code, message);
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, planEnvelope());
            } else if (request.target().startsWith("/api/v1/plans/fix-relay/decisions/Q-001/")) {
                response.json(409, body);
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        var exit = run("de", new byte[0], "answer", "Q-001", act, "--no-input");

        assertAll(
                            () -> assertEquals(1, exit, err.toString()),
                            () -> assertTrue(err.toString().contains(text), err.toString()));
    }

    private void assertGerman(String expected, String... args) {
        out = new StringWriter();
        err = new StringWriter();
        var code = run("de", new byte[0], args);
        assertEquals(0, code, "exit " + code + ": " + err);
        assertTrue(out.toString().contains(expected), out.toString());
    }

    private int run(String language, byte[] input, String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de".equals(language) ? "de_DE.UTF-8" : "en_US.UTF-8");
        var terminalBytes = new ByteArrayOutputStream();
        InputStream inStream = new ByteArrayInputStream(input);
        var termProvider = (OperatorContext.TerminalProvider) () -> new DumbTerminal(inStream, terminalBytes);
        var context = new OperatorContext(environment, tempDir, true,
                            ClientEnvironment.capture(environment), termProvider, null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    /** A word of letters only: it is safe in a path segment, a JSON string and a catalogue argument. */
    private static String text() {
        return Generators.letterStrings(4, 12).next();
    }

    private static String errorBody(String failure) {
        return "{\"error\":\"%s\"}".formatted(failure);
    }

    private static String dissentEnvelope(String firstVoter, String firstReason, String dissenter, String summary) {
        return """
                            {
                              "id": "Q-001", "revision": 1, "title": "Pick a strategy", "subject": "plan fix-relay",
                              "scope": "plan", "blocks": "plan", "reversibility": "reversible",
                              "parts": [{
                                "part_id": "1", "question": "Which strategy?", "recommendation": "1",
                                "recommending_role": "implement", "recommendation_rationale": "Keeps history linear",
                                "options": [
                                  {"key": "1", "label": "Rebase",
                                   "quorum_support": {"band": "clear_majority", "votes_count": 2, "total_votes": 4,
                                     "models_count": 2, "dissent_summary": "%s"}},
                                  {"key": "2", "label": "Merge",
                                   "quorum_support": {"band": "clear_majority", "votes_count": 2, "total_votes": 4,
                                     "models_count": 2,
                                     "votes": [{"role": "%s", "model": "gpt-4o", "reason": "%s"},
                                               {"role": "%s", "model": "gpt-4o", "reason": "%s"}]}}
                                ]
                              }]
                            }
                            """.formatted(summary, firstVoter, firstReason, dissenter, summary);
    }

    /**
     * The recommended option carries the summary and a supporting vote whose reason is the summary,
     * listed before the dissenting vote of the other option, which gives the same reason.
     */
    private static String sharedReasonEnvelope(String supporter, String dissenter, String summary) {
        return """
                            {
                              "id": "Q-001", "revision": 1, "title": "Pick a strategy", "subject": "plan fix-relay",
                              "scope": "plan", "blocks": "plan", "reversibility": "reversible",
                              "parts": [{
                                "part_id": "1", "question": "Which strategy?", "recommendation": "1",
                                "recommending_role": "implement", "recommendation_rationale": "Keeps history linear",
                                "options": [
                                  {"key": "1", "label": "Rebase",
                                   "quorum_support": {"band": "clear_majority", "votes_count": 2, "total_votes": 3,
                                     "models_count": 2, "dissent_summary": "%s",
                                     "votes": [{"role": "%s", "model": "gpt-4o", "reason": "%s"}]}},
                                  {"key": "2", "label": "Merge",
                                   "quorum_support": {"band": "clear_majority", "votes_count": 1, "total_votes": 3,
                                     "models_count": 1,
                                     "votes": [{"role": "%s", "model": "gpt-4o", "reason": "%s"}]}}
                                ]
                              }]
                            }
                            """.formatted(summary, supporter, summary, dissenter, summary);
    }

    private static String planEnvelope() {
        return envelope("Q-001", "plan", "plan", "plan storage-v2", "pm-mcp-clients");
    }

    private static String ownWordsEnvelope() {
        return """
                            {
                              "id": "Q-001", "revision": 1, "title": "Pick", "subject": "plan fix-relay",
                              "scope": "plan", "blocks": "plan", "reversibility": "reversible",
                              "plan": "fix-relay", "project": "pm-mcp-clients",
                              "parts": [{
                                "part_id": "1", "question": "Which?", "allow_own_words": true,
                                "options": [{"key": "1", "label": "Rebase"}]
                              }]
                            }
                            """;
    }

    private static String envelope(String id, String scope, String blocks, String subject, String project) {
        return """
                            {
                              "id": "%s", "revision": 1, "title": "Pick", "subject": "%s",
                              "scope": "%s", "blocks": "%s", "reversibility": "reversible",
                              "asking_role": "outline", "plan": "storage-v2", "project": "%s",
                              "parts": [{"part_id": "1", "question": "Which?", "options": [{"key": "1", "label": "Yes"}]}]
                            }
                            """.formatted(id, subject, scope, blocks, project);
    }
}
