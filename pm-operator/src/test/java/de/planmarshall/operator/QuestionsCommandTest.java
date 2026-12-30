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
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("QuestionsCommand and AnswerCommand")
@EnableGeneratorController
class QuestionsCommandTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final List<String> answerBodies = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        answerBodies.clear();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private int execute(String... args) {
        return executeWithLocale(ClientEnvironment.DEFAULT_LOCALE, args);
    }

    private int executeWithLocale(String locale, String... args) {
        var inStream = new ByteArrayInputStream(new byte[0]);
        var outStream = new ByteArrayOutputStream();
        OperatorContext.TerminalProvider termProvider = () -> new DumbTerminal(inStream, outStream);
        var clientEnv = new ClientEnvironment(locale, false, List.of(), Map.of());
        var context = new OperatorContext(fixture.environment(), tempDir, true, clientEnv, termProvider, null);
        var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        plain(out);
        return code;
    }

    private int executeInteractive(String input, String... args) {
        var inStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();
        OperatorContext.TerminalProvider termProvider = () -> new DumbTerminal(inStream, outStream);
        var context = new OperatorContext(fixture.environment(), tempDir, true, ClientEnvironment.capture(fixture.environment()), termProvider, null);
        var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        plain(out);
        return code;
    }

    /** The outputs are compared as text; weight and colour have their own tests. */
    private static void plain(StringWriter written) {
        var text = written.toString().replaceAll("\u001b\\[[0-9;]*m", "");
        written.getBuffer().setLength(0);
        written.write(text);
    }

    private static boolean isGet(FakeRuntimeServer.Request request, String path) {
        return path.equals(request.target()) && "GET".equals(request.method());
    }

    /** Serves the waiver request {@code id}; the direct form reads it before it sends anything. */
    private void serveWaiver(String id) throws IOException {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if (isGet(request, "/api/v1/plans/fix-relay/decisions/" + id)) {
                response.json(200, "{\"scope\":\"plan\",\"id\":\"" + id + "\"}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/" + id));
    }

    @Test
    @DisplayName("questions lists open decisions")
    void questionsList() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/decisions".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    [
                                      {"id":"Q-007","plan":"fix-relay","title":"Resolve rebase conflict"}
                                    ]
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("questions");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.lines().anyMatch("Open questions · 1"::equals)),
                            () -> assertTrue(output.contains("Q-007")),
                            () -> assertTrue(output.contains("fix-relay")),
                            () -> assertTrue(output.contains("Resolve rebase conflict"))
        );
    }

    @Test
    @DisplayName("the title is in sentence case with the count alone, and the list ends with the command that answers one (CR2-344, CR2-087)")
    void questionsTitleAndAnswerHint() throws Exception {
        var id = "Q-" + Generators.integers(100, 999).next();
        var plan = "plan-" + Generators.letterStrings(4, 8).next();
        serveDecisions("[{\"id\":\"" + id + "\",\"scope\":\"plan\",\"plan\":\"" + plan
                            + "\",\"subject\":\"plan " + plan + "\",\"title\":\"" + words() + "\"}]");

        int code = execute("questions");
        var lines = out.toString().lines().toList();

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals("Open questions \u00b7 1", lines.getFirst(), out.toString()),
                            () -> assertEquals("Answer one: pm-operator answer <id>", lines.getLast(), out.toString()));
    }

    @Test
    @DisplayName("a waiver and a question stand in the same columns, and the phase in a column of its own (CR2-087, CR2-089)")
    void questionsAlignTheirColumns() throws Exception {
        var plan = "plan-" + Generators.letterStrings(14, 18).next();
        var shortPlan = "p" + Generators.letterStrings(1, 3).next();
        var waiverId = "WR-" + Generators.integers(1, 9).next();
        var questionId = "Q-" + Generators.integers(10000, 99999).next();
        var waiverTitle = "Waive " + Generators.letterStrings(5, 9).next();
        var questionTitle = "Decide " + Generators.letterStrings(5, 9).next();
        serveDecisions("[{\"id\":\"" + waiverId + "\",\"is_waiver\":true,\"scope\":\"plan\",\"plan\":\"" + shortPlan
                            + "\",\"subject\":\"plan " + shortPlan + "\","
                            + "\"waiver_gate\":\"coverage\",\"title\":\"" + waiverTitle + "\"},"
                            + "{\"id\":\"" + questionId + "\",\"scope\":\"plan\",\"plan\":\"" + plan + "\",\"subject\":\"plan " + plan
                            + "\",\"asking_phase\":\"finalize\",\"blocks\":\"plan\",\"reversibility\":\"costly\","
                            + "\"title\":\"" + questionTitle + "\"}]");

        int code = execute("questions");
        var lines = out.toString().lines().toList();
        var waiver = lines.stream().filter(line -> line.contains(waiverTitle)).findFirst().orElse("");
        var question = lines.stream().filter(line -> line.contains(questionTitle)).findFirst().orElse("");
        var row = lines.stream().filter(line -> line.contains(plan)).findFirst().orElse("");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(waiver.indexOf('"') > 0, "the waiver has its title row: " + out),
                            () -> assertTrue(question.indexOf('"') > 0, "the question has its title row: " + out),
                            () -> assertEquals(waiver.indexOf('"'), question.indexOf('"'), out.toString()),
                            () -> assertTrue(row.contains("plan " + plan + "  finalize"), out.toString()));
    }

    @Test
    @DisplayName("the scope is said in the interface language, not in the runtime's English subject (CR2-089)")
    void questionsScopeInGerman() throws Exception {
        var plan = "plan-" + Generators.letterStrings(4, 8).next();
        var project = "prj-" + Generators.letterStrings(4, 8).next();
        var machine = Generators.letterStrings(3, 8).next();
        serveDecisions("[{\"id\":\"Q-1\",\"scope\":\"plan\",\"plan\":\"" + plan + "\",\"subject\":\"plan " + plan
                            + "\",\"title\":\"" + words() + "\"},"
                            + "{\"id\":\"Q-2\",\"scope\":\"setup\",\"project\":\"" + project + "\",\"subject\":\"setup of "
                            + project + "\",\"title\":\"" + words() + "\"},"
                            + "{\"id\":\"Q-3\",\"scope\":\"machine\",\"subject\":\"machine " + machine + "\",\"title\":\""
                            + words() + "\"}]");

        int code = executeWithLocale("de", "questions");
        var text = out.toString();

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(text.contains("Plan " + plan), text),
                            () -> assertTrue(text.contains("Einrichtung von " + project), text),
                            () -> assertTrue(text.contains("Maschine " + machine), text),
                            () -> assertFalse(text.contains("setup of"), text),
                            () -> assertTrue(text.lines().toList().getLast().startsWith("Beantworte eine: "), text));
    }

    @Test
    @DisplayName("a question that waits since another day says the day, never a bare clock time (CR2-071)")
    void questionsWaitingSinceNamesTheDay() throws Exception {
        var delivered = Instant.now().minus(Duration.ofDays(20 + Generators.integers(0, 40).next()));
        var plan = "plan-" + Generators.letterStrings(4, 8).next();
        serveDecisions("[{\"id\":\"Q-1\",\"scope\":\"plan\",\"plan\":\"" + plan + "\",\"subject\":\"plan " + plan
                            + "\",\"title\":\"" + words() + "\",\"delivered_at\":\"" + delivered + "\"}]");

        int code = execute("questions");
        var waiting = out.toString().lines().filter(line -> line.contains("waiting since ")).findFirst().orElse("");
        var since = waiting.substring(waiting.indexOf("waiting since ") + "waiting since ".length());

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertFalse(since.matches("\\d\\d:\\d\\d"), "a bare clock time reads as today: " + waiting),
                            () -> assertEquals(Display.time("en", delivered, Display.TimeStyle.SHORT,
                                                Clock.systemDefaultZone()), since, waiting));
    }

    private void serveDecisions(String decisions) throws IOException {
        fixture.start((request, response) -> {
            if (isGet(request, "/api/v1/decisions")) {
                response.json(200, decisions);
            } else {
                response.send(404, null, "");
            }
        });
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({"en, reversible, recommended:, true", "de, reversible, empfohlen:, true",
                        "en, costly, recommended:, false", "en, irreversible, recommended:, false"})
    @DisplayName("questions lists the recommendation of a decision that can be undone (TE-165)")
    void questionsListTheRecommendation(String locale, String reversibility, String word, boolean shown)
                        throws Exception {
        var label = Generators.letterStrings(8, 20).next();
        serveDecisions("""
                            [{"id":"Q-007","subject":"plan fix-relay","plan":"fix-relay","title":"%s","blocks":"plan",
                              "reversibility":"%s","parts":[{"part_id":"1","question":"%s","recommendation":"2",
                              "options":[{"key":"1","label":"%s"},{"key":"2","label":"%s"}]}]}]
                            """.formatted(words(), reversibility, words(), words(), label));

        var code = executeWithLocale(locale, "questions");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(shown, out.toString().contains("         " + word + " " + label),
                                                out.toString()));
    }

    @Test
    @DisplayName("questions prints the full address where a short id is open in several scopes (TE-164)")
    void questionsPrintTheFullAddressOfASharedId() throws Exception {
        serveDecisions("""
                            [{"id":"Q-004","scope":"plan","subject":"plan fix-relay","plan":"fix-relay","title":"%s"},
                             {"id":"Q-004","scope":"epic","subject":"epic storage-v2","address":"storage-v2/Q-004","title":"%s"},
                             {"id":"Q-007","scope":"plan","subject":"plan fix-relay","plan":"fix-relay","title":"%s"}]
                            """.formatted(words(), words(), words()));

        execute("questions");

        assertAll(
                            () -> assertTrue(out.toString().contains("  fix-relay/Q-004 "), out.toString()),
                            () -> assertTrue(out.toString().contains("  storage-v2/Q-004 "), out.toString()),
                            () -> assertTrue(out.toString().contains("  Q-007 "), out.toString()),
                            () -> assertFalse(out.toString().contains("fix-relay/Q-007"), out.toString()));
    }

    @ParameterizedTest(name = "every open decision readable: {0}")
    @CsvSource({"true, Q-007", "false, fix-relay/Q-007"})
    @DisplayName("a filtered list prints the full address of an id that is open outside the filter too")
    void filteredQuestionsLookOutsideTheFilter(boolean readable, String unique) throws Exception {
        var filtered = """
                            [{"id":"Q-004","scope":"plan","subject":"plan fix-relay","plan":"fix-relay","title":"%s"},
                             {"id":"Q-007","scope":"plan","subject":"plan fix-relay","plan":"fix-relay","title":"%s"}]
                            """.formatted(words(), words());
        var all = filtered.replace("}]", "},{\"id\":\"Q-004\",\"scope\":\"epic\",\"subject\":\"epic storage-v2\"}]");
        fixture.start((request, response) -> {
            if ("/api/v1/decisions?plan=fix-relay".equals(request.target())) {
                response.json(200, filtered);
            } else if (readable && "/api/v1/decisions".equals(request.target())) {
                response.json(200, all);
            } else {
                response.send(500, null, "");
            }
        });

        var code = execute("questions", "--plan", "fix-relay");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("  fix-relay/Q-004 "), out.toString()),
                            () -> assertTrue(out.toString().contains("  " + unique + " "), out.toString()));
    }

    private static String words() {
        return Generators.letterStrings(5, 12).next();
    }

    @Test
    @DisplayName("a kind-only waiver payload is headed as waiver requests")
    void questionsWaiverByKindOnly() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/decisions".equals(request.target())) {
                response.json(200, """
                                    [
                                      {"id":"X-1","kind":"waiver","title":"Approve"}
                                    ]
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("questions");
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(out.toString().lines().anyMatch("Waiver requests · 1"::equals), out.toString())
        );
    }

    @Test
    @DisplayName("words nothing with the decision's own key and an outside value as unknown")
    void questionBlockWords() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/decisions".equals(request.target())) {
                response.json(200, """
                                    [
                                      {"id":"Q-1","blocks":"nothing","reversibility":"reversible","title":"Question"},
                                      {"id":"Q-2","blocks":"landing-train","reversibility":"reversible","title":"Other"}
                                    ]
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("questions");
        assertEquals(0, code);
        var text = out.toString();
        assertTrue(text.contains("blocks nothing"), text);
        assertTrue(text.contains("unknown"), text);
        assertFalse(text.contains("blocks the plan"), text);
    }

    @Test
    @DisplayName("words an absent blocks as unknown, never as a plan claim")
    void questionWithoutBlocks() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/decisions".equals(request.target())) {
                response.json(200, """
                                    [
                                      {"id":"Q-1","reversibility":"reversible","title":"Question"}
                                    ]
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("questions");
        assertEquals(0, code);
        var text = out.toString();
        assertTrue(text.contains("unknown"), text);
        assertFalse(text.contains("blocks the plan"), text);
    }

    @Test
    @DisplayName("questions reports no open questions when list is empty")
    void questionsEmpty() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/decisions".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("questions");
        assertEquals(0, code);
        assertTrue(out.toString().contains("No open questions."));
    }

    @Test
    @DisplayName("questions reports in German when empty, for waivers, and for unknown decision meta")
    void questionsGermanAndUnknownMeta() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/decisions".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        int codeEmpty = executeWithLocale("de", "questions");
        assertEquals(0, codeEmpty);
        assertTrue(out.toString().contains("Keine offenen Fragen."));

        // Waivers in German
        fixture.close();
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/decisions".equals(request.target())) {
                response.json(200, """
                                    [
                                      {"id":"WR-1","kind":"waiver","title":"Approve","gate":"coverage:pm-api","delivered_at":"2026-10-20T12:00:00Z"}
                                    ]
                                    """);
            } else {
                response.send(404, null, "");
            }
        });
        out = new StringWriter();
        int codeWaiver = executeWithLocale("de", "questions");
        assertEquals(0, codeWaiver);
        var waiverText = out.toString();
        assertTrue(waiverText.lines().anyMatch("Waiver-Anfragen · 1"::equals), waiverText);
        assertTrue(waiverText.contains("Waiver-Anfrage:"), waiverText);
        assertTrue(waiverText.contains("wartet seit"), waiverText);

        // Unknown blocks and reversibility in German
        fixture.close();
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/decisions".equals(request.target())) {
                response.json(200, """
                                    [
                                      {"id":"Q-1","blocks":"unknown_scope","reversibility":"unknown_rev","title":"Question"}
                                    ]
                                    """);
            } else {
                response.send(404, null, "");
            }
        });
        out = new StringWriter();
        int codeDec = executeWithLocale("de", "questions");
        assertEquals(0, codeDec);
        var decText = out.toString();
        assertFalse(decText.contains("decision.blocks"), decText);
        assertFalse(decText.contains("decision.reversibility"), decText);
        assertTrue(decText.contains("unbekannt"), decText);
    }

    @Test
    @DisplayName("questions reports error on 500")
    void questionsError() throws Exception {
        fixture.start((request, response) -> response.json(500, "{\"code\":\"error\"}"));

        int code = execute("questions");
        assertEquals(PmOperator.EXIT_FAILURE, code);
    }

    @Test
    @DisplayName("answer <id> <option> answers a decision")
    void answerWithOption() throws Exception {
        var first = "first-" + Generators.letterStrings(6, 10).next();
        var second = "second-" + Generators.letterStrings(6, 10).next();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-007/answer".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else if (isGet(request, "/api/v1/plans/fix-relay/decisions/Q-007")) {
                response.json(200, "{\"scope\":\"plan\",\"id\":\"Q-007\",\"parts\":[{\"part_id\":\"part-1\",\"options\":[{\"key\":\"1\",\"label\":\"" + first + "\"},"
                                    + "{\"key\":\"2\",\"label\":\"" + second + "\"}]}]}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-007"));

        int code = execute("answer", "Q-007", "2");
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(out.toString().contains("✓ Q-007 answered: " + second + "."), out.toString())
        );
    }

    @Test
    @DisplayName("answer <id> without option displays question details")
    void answerShowDetails() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-007".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "{\"scope\":\"plan\",\"id\":\"Q-007\",\"title\":\"Choose strategy\",\"options\":[\"rebase\",\"merge\"]}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-007"));

        int code = execute("answer", "Q-007");
        assertEquals(3, code, "the question is shown and stays unanswered");
        assertTrue(out.toString().contains("Choose strategy"));
    }

    @Test
    @DisplayName("answer <id> without option reports not found when 404")
    void answerNotFound() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> response.send(404, null, "")));

        int code = execute("answer", "Q-999");
        assertEquals(1, code);
        assertTrue(err.toString().contains("No decision or waiver request called Q-999"));
        assertFalse(out.toString().contains("No decision or waiver request called Q-999"));
    }

    @Test
    @DisplayName("answer <id> with --no-input and no option returns code 3")
    void answerNoInputWithoutOption() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-007".equals(request.target())) {
                response.json(200, "{\"scope\":\"plan\",\"id\":\"Q-007\",\"title\":\"Question\"}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-007"));

        int code = execute("answer", "Q-007", "--no-input");
        assertEquals(3, code);
        assertTrue(out.toString().contains("Needs a choice: "));
    }

    @Test
    @DisplayName("answer <id> reads a daemon answer that carries no decision id as unreadable and shows nothing")
    void answerRefusesADecisionWithoutId() throws Exception {
        var title = "Question " + Generators.letterStrings(4, 12).next();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-007".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, JsonTree.write(Map.of("title", title)));
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-007"));

        int code = execute("answer", "Q-007");

        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code),
                            () -> assertTrue(err.toString().contains("Q-007 could not be read, so it is not known whether it has parts;"),
                                                err.toString()),
                            () -> assertFalse(out.toString().contains("Q-007 could not be read"), out.toString()),
                            () -> assertFalse(out.toString().contains(title), out.toString()));
    }

    @Test
    @DisplayName("answer reports the refusal of the runtime")
    void answerRefused() throws Exception {
        fixture.start((request, response) -> response.send(500, null, ""));

        int code = execute("answer", "Q-008", "yes");
        assertEquals(PmOperator.EXIT_FAILURE, code);
    }

    @Test
    @DisplayName("answer waiver without reason returns code 3")
    void answerWaiverWithoutReason() throws Exception {
        serveWaiver("WR-2");
        int code = execute("answer", "WR-2", "waive");
        assertEquals(3, code);
        assertTrue(out.toString().contains("reason is required"));
    }

    @Test
    @DisplayName("answer waiver with reason succeeds")
    void answerWaiverWithReason() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/WR-2/answer".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else if (isGet(request, "/api/v1/plans/fix-relay/decisions/WR-2")) {
                response.json(200, "{\"scope\":\"plan\",\"id\":\"WR-2\"}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/WR-2"));

        int code = execute("answer", "WR-2", "waive", "--reason", "hotfix on prod");
        assertEquals(0, code);
        assertTrue(out.toString().contains("Waived Quality gate for Plan."), out.toString());
    }

    @Test
    @DisplayName("answer later checks the decision and leaves it open")
    void answerLater() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-007".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-007", "revision": 1, "title": "Resolve",
                                      "subject": "plan fix-relay", "scope": "plan", "blocks": "plan",
                                      "reversibility": "reversible", "plan": "fix-relay",
                                      "project": "pm-mcp-clients", "parts": []
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-007/answer".equals(target) && "POST".equals(request.method())) {
                response.json(200, "{\"status\":\"open\"}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-007"));

        int code = execute("answer", "Q-007", "later");
        assertEquals(0, code);
        assertTrue(out.toString().contains("stays open"));
    }

    @Test
    @DisplayName("answer withdraw invokes think-again endpoint")
    void answerWithdraw() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-007/withdraw".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else if (isGet(request, "/api/v1/plans/fix-relay/decisions/Q-007")) {
                response.json(200, "{\"scope\":\"plan\",\"id\":\"Q-007\",\"asking_role\":\"implement\"}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-007"));

        int code = execute("answer", "Q-007", "withdraw", "--no-input");
        assertEquals(0, code);
        assertTrue(out.toString().contains("you asked the plan to think again"), out.toString());
    }

    @Test
    @DisplayName("interactive decision answering takes recommended option on Enter")
    void answerInteractiveTakeRecommended() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "revision": 1,
                                      "title": "Select merge strategy",
                                      "subject": "fix-relay",
                                      "scope": "plan",
                                      "asking_phase": "refine",
                                      "asking_role": "outline",
                                      "blocks": "plan",
                                      "reversibility": "reversible",
                                      "description": "Preserve clean history",
                                      "evidence": {"diff": "+10 -2"},
                                      "parts": [
                                        {
                                          "part_id": "part-1",
                                          "question": "How should branch be updated?",
                                          "answer_type": "one_option",
                                          "recommendation": "rebase",
                                          "recommending_role": "outline",
                                          "recommendation_rationale": "Keeps clean git log",
                                          "options": [
                                            {
                                              "key": "rebase",
                                              "label": "Rebase onto main",
                                              "quorum_support": {
                                                "votes_count": 2,
                                                "total_votes": 3,
                                                "models_count": 2,
                                                "band": "clear_majority",
                                                "dissent_summary": "Merge keeps commits"
                                              }
                                            },
                                            {
                                              "key": "merge",
                                              "label": "Merge main into branch",
                                              "quorum_support": {
                                                "votes_count": 1,
                                                "total_votes": 3,
                                                "models_count": 1,
                                                "band": "clear_majority",
                                                "votes": [
                                                  {"role": "reviewer-b", "model": "gpt-4o", "confidence_percent": 70,
                                                   "reason": "Merge keeps commits"}
                                                ]
                                              }
                                            }
                                          ]
                                        }
                                      ]
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(target) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        int code = executeInteractive("\n", "answer", "Q-001", "-i");
        assertEquals(0, code);
        var output = out.toString();
        assertTrue(output.contains("Question Q-001"));
        assertTrue(output.contains("Rebase onto main"));
        assertTrue(output.contains("2 of 3 votes · 2 models"));
        assertTrue(output.contains("Against it (reviewer-b): Merge keeps commits"), output);
        assertTrue(output.contains("✓ Q-001 answered: Rebase onto main"));
    }

    @Test
    @DisplayName("an interactive answer whose terminal cannot be opened reports it on stderr and leaves with 1")
    void answerInteractiveTerminalFailure() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "revision": 1,
                                      "title": "Select merge strategy",
                                      "subject": "fix-relay",
                                      "scope": "plan",
                                      "asking_phase": "refine",
                                      "asking_role": "outline",
                                      "blocks": "plan",
                                      "reversibility": "reversible",
                                      "description": "Preserve clean history"
                                    }
                                    """);
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));
        OperatorContext.TerminalProvider failingTerminal = () -> {
            throw new IOException("terminal is gone");
        };
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()), failingTerminal, null);

        var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "answer", "Q-001", "-i");

        assertAll(
                            () -> assertEquals(1, code),
                            () -> assertTrue(err.toString().contains("Error reading interactive input: terminal is gone"),
                                                err.toString()),
                            () -> assertFalse(out.toString().contains("Error reading interactive input"),
                                                out.toString()));
    }

    @Test
    @DisplayName("an unchecked exception from opening the terminal is not treated as an input I/O error")
    void answerInteractiveUncheckedTerminalFailure() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "revision": 1,
                                      "title": "Select merge strategy",
                                      "subject": "fix-relay",
                                      "scope": "plan",
                                      "asking_phase": "refine",
                                      "asking_role": "outline",
                                      "blocks": "plan",
                                      "reversibility": "reversible",
                                      "description": "Preserve clean history"
                                    }
                                    """);
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));
        OperatorContext.TerminalProvider failingTerminal = () -> {
            throw new IllegalStateException("terminal cannot be created");
        };
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()), failingTerminal, null);

        var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "answer", "Q-001", "-i");

        assertAll(
                            () -> assertEquals(1, code),
                            () -> assertTrue(err.toString().contains("terminal cannot be created"), err.toString()),
                            () -> assertFalse(out.toString().contains("Error reading interactive input"), out.toString()));
    }

    @Test
    @DisplayName("interactive decision answering with note and other option")
    void answerInteractiveWithNoteAndChoice() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "revision": 1,
                                      "title": "Select merge strategy",
                                      "subject": "fix-relay",
                                      "scope": "plan",
                                      "asking_phase": "refine",
                                      "blocks": "plan",
                                      "reversibility": "costly",
                                      "parts": [
                                        {
                                          "part_id": "part-1",
                                          "question": "Choose strategy",
                                          "answer_type": "one_option",
                                          "allow_note": true,
                                          "options": [
                                            {"key": "rebase", "label": "Rebase"},
                                            {"key": "merge", "label": "Merge", "consequences": "Creates merge commit"}
                                          ]
                                        }
                                      ]
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(target) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        // m -> enter note -> merge -> confirm Enter
        int code = executeInteractive("m\nmy note text\nmerge\n\n", "answer", "Q-001", "-i");
        assertEquals(0, code);
        var output = out.toString();
        assertTrue(output.contains("costly to undo"), output);
        assertTrue(output.contains("✓ Q-001 answered: Merge (with your note)"), output);
    }

    @Test
    @DisplayName("interactive decision with none-fits and later")
    void answerInteractiveNoneFitsAndLater() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "revision": 1,
                                      "title": "Select merge strategy",
                                      "subject": "plan fix-relay",
                                      "scope": "plan",
                                      "asking_role": "implement",
                                      "blocks": "plan",
                                      "reversibility": "reversible",
                                      "parts": []
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/withdraw".equals(target)) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        int codeLater = executeInteractive("l\n", "answer", "Q-001", "-i");
        assertEquals(0, codeLater);
        assertTrue(out.toString().contains("stays open"));

        out = new StringWriter();
        int codeNoneFits = executeInteractive("x\n\n", "answer", "Q-001", "-i");
        assertEquals(0, codeNoneFits);
        assertTrue(out.toString().contains("you asked the plan to think again"));
    }

    @Test
    @DisplayName("interactive decision with own words interpretation and read-back")
    void answerInteractiveOwnWordsFlow() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "revision": 1,
                                      "title": "Select merge strategy",
                                      "subject": "fix-relay",
                                      "scope": "plan",
                                      "blocks": "plan",
                                      "reversibility": "reversible",
                                      "parts": [
                                        {
                                          "part_id": "part-1",
                                          "question": "How?",
                                          "answer_type": "one_option",
                                          "allow_own_words": true,
                                          "options": [{"key": "rebase", "label": "Rebase"}]
                                        }
                                      ]
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/interpret".equals(target)) {
                response.json(200, """
                                    {
                                      "words": "Use rebase please",
                                      "read_back_text": "Rebase onto main",
                                      "interpretation_type": "option",
                                      "option": "rebase",
                                      "understood": true
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(target)) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        // w -> words -> confirm Enter
        int code = executeInteractive("w\nUse rebase please\n\n", "answer", "Q-001", "-i");
        assertEquals(0, code);
        var output = out.toString();
        assertTrue(output.contains("I understood: Rebase onto main"));
        assertTrue(output.contains("✓ Q-001 answered: Rebase onto main"));
    }

    @Test
    @DisplayName("interactive own words with clarification question")
    void answerInteractiveOwnWordsClarification() throws Exception {
        var count = new int[]{0};
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "revision": 1,
                                      "title": "Select merge strategy",
                                      "subject": "fix-relay",
                                      "scope": "plan",
                                      "blocks": "plan",
                                      "reversibility": "reversible",
                                      "parts": []
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/interpret".equals(target)) {
                count[0]++;
                if (count[0] == 1) {
                    response.json(200, """
                                        {
                                          "words": "unclear words",
                                          "interpretation_type": "unclear",
                                          "clarification_question": "Which branch should be target?",
                                          "understood": false
                                        }
                                        """);
                } else {
                    response.json(200, """
                                        {
                                          "words": "unclear words. main branch",
                                          "read_back_text": "Rebase onto main branch",
                                          "interpretation_type": "option",
                                          "understood": true
                                        }
                                        """);
                }
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(target)) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        // w -> unclear words -> reply to question -> confirm
        int code = executeInteractive("w\nunclear words\nmain branch\n\n", "answer", "Q-001", "-i");
        assertEquals(0, code);
        var output = out.toString();
        assertTrue(output.contains("interpret asks: Which branch should be target?"));
        assertTrue(output.contains("I understood: Rebase onto main branch"));
    }

    @Test
    @DisplayName("interactive waiver answering: waive, decline, and later")
    void answerInteractiveWaiver() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/WR-1".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "WR-1",
                                      "revision": 1,
                                      "title": "Coverage waiver",
                                      "subject": "plan fix-relay",
                                      "scope": "plan",
                                      "plan": "fix-relay",
                                      "is_waiver": true,
                                      "waiver_gate": "coverage >= 80%",
                                      "waiver_reason": "generated files",
                                      "evidence": {"coverage": "76%"}
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/WR-1/answer".equals(target) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/WR-1"));

        // 1. Later
        int codeLater = executeInteractive("l\n", "answer", "WR-1", "-i");
        assertEquals(0, codeLater);
        assertTrue(out.toString().contains("stays open"));

        // 2. Waive with evidence check (? then empty reason loop then valid reason)
        out = new StringWriter();
        int codeWaive = executeInteractive("?\ny\n\nApproved temporary\n", "answer", "WR-1", "-i");
        assertEquals(0, codeWaive);
        var waiveOut = out.toString();
        assertTrue(waiveOut.contains("Evidence details:"), waiveOut);
        assertTrue(waiveOut.contains("Waived coverage >= 80% for fix-relay."), waiveOut);

        // 3. Decline
        out = new StringWriter();
        int codeDecline = executeInteractive("d\nNot allowed\n", "answer", "WR-1", "-i");
        assertEquals(0, codeDecline);
        assertTrue(out.toString().contains("Declined WR-1"), out.toString());
    }

    @Test
    @DisplayName("interactive decision options, note, rationale and quit")
    void answerInteractiveDecisionOptionsAndNote() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "revision": 1,
                                      "title": "Select merge strategy",
                                      "description": "Choose strategy",
                                      "subject": "plan fix-relay",
                                      "scope": "plan",
                                      "blocks": "plan",
                                      "asking_phase": "phase-5",
                                      "reversibility": "reversible",
                                      "evidence": {"file": "pom.xml", "lines": "12-15", "summary": "version mismatch"},
                                      "parts": [
                                        {
                                          "part_id": "part-1",
                                          "question": "Which strategy?",
                                          "recommendation": "1",
                                          "recommending_role": "implement",
                                          "recommendation_rationale": "Keeps linear history",
                                          "allow_note": true,
                                          "options": [
                                            {
                                              "key": "1",
                                              "label": "Rebase",
                                              "quorum_support": {
                                                "band": "clear_majority",
                                                "votes_count": 2,
                                                "total_votes": 3,
                                                "models_count": 2
                                              }
                                            },
                                            {
                                              "key": "2",
                                              "label": "Merge",
                                              "quorum_support": {
                                                "band": "split",
                                                "votes_count": 1,
                                                "total_votes": 3,
                                                "models_count": 1,
                                                "dissent_summary": "merge commit preferred",
                                                "votes": [{"role": "reviewer-a", "reason": "preserves context"}]
                                              }
                                            }
                                          ]
                                        }
                                      ]
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(target)) {
                answerBodies.add(request.bodyText());
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        // 1. ? then ?r then m (note) then pick 2
        int code = executeInteractive("?\n?r\nm\nurgent\n2\n", "answer", "Q-001", "-i");
        assertEquals(0, code);
        var output = out.toString();
        assertTrue(output.contains("Evidence details:"), output);
        assertTrue(output.contains("Recommended by implement: Rebase. Keeps linear history"), output);
        assertTrue(output.contains("Against it (reviewer-a): merge commit preferred"), output);
        assertTrue(output.contains("✓ Q-001 answered: Merge"), output);
        assertEquals(1, answerBodies.size(), answerBodies.toString());
        var sent = JsonTree.asObject(JsonTree.parse(answerBodies.get(0)));
        assertEquals("2", sent.get("option"), answerBodies.get(0));
        assertEquals("urgent", sent.get("note"), answerBodies.get(0));

        // 2. Quit
        out = new StringWriter();
        int codeQuit = executeInteractive("q\n", "answer", "Q-001", "-i");
        assertEquals(3, codeQuit);
        assertTrue(out.toString().contains("Q-001"));
    }

    @Test
    @DisplayName("interactive decision non-reversible confirmation")
    void answerInteractiveDecisionNonReversible() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-002".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-002",
                                      "revision": 1,
                                      "title": "Drop database table",
                                      "subject": "plan fix-relay",
                                      "scope": "plan",
                                      "blocks": "plan",
                                      "reversibility": "irreversible",
                                      "parts": [
                                        {
                                          "part_id": "part-1",
                                          "options": [
                                            {"key": "1", "label": "Drop table", "consequences": "Data will be lost"}
                                          ]
                                        }
                                      ]
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-002/answer".equals(target)) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-002"));

        // Pick 1 -> confirm Enter
        int code = executeInteractive("1\n\n", "answer", "Q-002", "-i");
        assertEquals(0, code);
        var output = out.toString();
        assertTrue(output.contains("cannot be undone"), output);
        assertTrue(output.contains("Follows: Data will be lost"), output);
        assertTrue(output.contains("✓ Q-002 answered: Drop table"));
    }

    @Test
    @DisplayName("what an irreversible decision does is on the terminal before the prompt that confirms it")
    void irreversibleDecisionIsShownBeforeItsPrompt() throws Exception {
        var title = Generators.letterStrings(4, 20).next();
        var option = Generators.letterStrings(4, 11).next();
        var consequence = Generators.letterStrings(12, 30).next();
        fixture.start(OpenDecisions.listing((request, response) -> {
            if (isGet(request, "/api/v1/plans/fix-relay/decisions/Q-002")) {
                response.json(200, """
                                    {"id": "Q-002", "revision": 1, "title": "%s", "subject": "plan fix-relay",
                                     "scope": "plan", "blocks": "plan", "reversibility": "irreversible",
                                     "parts": [{"part_id": "part-1", "options": [
                                       {"key": "1", "label": "%s", "consequences": "%s"}]}]}
                                    """.formatted(title, option, consequence));
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-002"));
        var input = new ByteArrayInputStream("1\nq\n".getBytes(StandardCharsets.UTF_8));
        var screen = new ByteArrayOutputStream();
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(input, screen), null);

        PmOperator.execute(context, new PrintWriter(screen, false, StandardCharsets.UTF_8), new PrintWriter(err),
                            "answer", "Q-002", "-i");

        var shown = screen.toString(StandardCharsets.UTF_8);
        var prompt = shown.indexOf(MessageCatalogue.format("en", "operator.decision.confirm_prompt", Map.of()).strip());
        assertAll(
                            () -> assertTrue(prompt > 0, shown),
                            () -> assertTrue(shown.contains(consequence), shown),
                            () -> assertTrue(shown.indexOf(consequence) < prompt, shown));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("evidenceCases")
    @DisplayName("formatEvidenceHint formats diverse evidence payloads")
    void formatEvidenceHintCoverage(Map<String, Object> evidence, String expected) {
        assertEquals("", AnswerCommand.formatEvidenceHint(null));
        assertEquals(expected, AnswerCommand.formatEvidenceHint(evidence));
    }

    static Stream<Arguments> evidenceCases() {
        var file = "src/" + Generators.letterStrings(4, 10).next() + ".java";
        var lines = String.valueOf(Generators.integers(1, 999).next());
        var summary = Generators.letterStrings(4, 20).next();
        var test = Generators.letterStrings(3, 10).next();
        var run = Generators.letterStrings(3, 10).next();
        var other = Generators.letterStrings(3, 10).next();
        return Stream.of(
                            Arguments.of(Map.of(), ""),
                            Arguments.of(Map.of("file", file, "lines", lines, "summary", summary),
                                                file + ":" + lines + " (" + summary + ")"),
                            Arguments.of(Map.of("file", file, "lines", lines), file + ":" + lines),
                            Arguments.of(Map.of("file", file, "summary", summary), file + " (" + summary + ")"),
                            Arguments.of(Map.of("file", file), file),
                            Arguments.of(Map.of("test", test, "run", run), test + " (" + run + ")"),
                            Arguments.of(Map.of("summary", summary), summary),
                            Arguments.of(Map.of("other", other), other)
        );
    }

    @Test
    @DisplayName("answer command with --no-input returns exit code 3")
    void answerNoInputChoiceRequired() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(request.target())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "title": "Select strategy",
                                      "subject": "plan fix-relay",
                                      "scope": "plan"
                                    }
                                    """);
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        int code = execute("answer", "Q-001", "--no-input");
        assertEquals(3, code);
        assertTrue(out.toString().contains("Needs a choice: "), out.toString());
    }

    @Test
    @DisplayName("interactive decision cancel and rejection flows")
    void answerInteractiveDecisionCancellationFlows() throws Exception {
        var answerPosts = new ArrayList<String>();
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("POST".equals(request.method()) && "/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(target)) {
                answerPosts.add(target);
            }
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "revision": 1,
                                      "title": "Select strategy",
                                      "subject": "plan fix-relay",
                                      "scope": "plan",
                                      "asking_role": "implement",
                                      "blocks": "plan",
                                      "reversibility": "reversible",
                                      "parts": [
                                        {
                                          "part_id": "part-1",
                                          "allow_own_words": true,
                                          "allow_note": true,
                                          "options": [{"key": "1", "label": "Opt 1"}]
                                        }
                                      ]
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/interpret".equals(target)) {
                response.json(200, "{\"words\": \"my words\", \"read_back_text\": \"my words\", \"understood\": true}");
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(target)) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        // 1. Own words with blank input -> cancels (exits 0)
        int codeOwnWordsBlank = executeInteractive("w\n\n", "answer", "Q-001", "-i");
        assertEquals(3, codeOwnWordsBlank);
        assertTrue(answerPosts.isEmpty(), "a cancelled own-words answer sent " + answerPosts);

        // 2. Own words with rejected confirm -> cancels (exits 0)
        out = new StringWriter();
        int codeOwnWordsReject = executeInteractive("w\nmy words\nn\n", "answer", "Q-001", "-i");
        assertEquals(3, codeOwnWordsReject);
        assertTrue(answerPosts.isEmpty(), "a rejected read-back sent " + answerPosts);

        // 3. None-fits reject confirm -> then later
        out = new StringWriter();
        int codeNoneFitsReject = executeInteractive("x\nb\nl\n", "answer", "Q-001", "-i");
        assertEquals(0, codeNoneFitsReject);
        // x opens the confirmation and b withdraws it: neither is answered as a key the prompt does not offer.
        assertFalse(out.toString().contains("is not offered here"), out.toString());
        assertTrue(out.toString().contains("stays open"), out.toString());
        assertTrue(answerPosts.isEmpty(), "a withdrawn or deferred answer sent " + answerPosts);

        // 4. Note prompt with blank input leaves note unchanged, then pick 1
        out = new StringWriter();
        int codeNoteBlank = executeInteractive("m\n\n1\n", "answer", "Q-001", "-i");
        assertEquals(0, codeNoteBlank);
        assertTrue(out.toString().contains("✓ Q-001 answered: Opt 1"));
        assertEquals(1, answerPosts.size(), "the submitted answer did not reach the runtime: " + answerPosts);
    }

    @Test
    @DisplayName("questions command with project and plan filter, waivers header, and non-map items")
    void questionsComprehensive() throws Exception {
        fixture.start((request, response) -> {
            var target = request.target();
            if (target.startsWith("/api/v1/decisions")) {
                if (target.contains("project=my-proj")) {
                    response.json(200, """
                                        [
                                          {"id": "WR-5", "is_waiver": true, "subject": "my-plan", "waiver_gate": "pitest", "title": "Pitest waiver"}
                                        ]
                                        """);
                } else {
                    response.json(200, """
                                        [
                                          "String item raw",
                                          {"id": "Q-009", "subject": "start in my-proj", "asking_phase": "entry", "title": "Allow network"}
                                        ]
                                        """);
                }
            } else {
                response.send(404, null, "");
            }
        });

        // Filtered project (only waivers)
        int codeWaivers = execute("questions", "--project", "my-proj", "--plan", "my-plan");
        assertEquals(0, codeWaivers);
        var wOut = out.toString();
        assertTrue(wOut.lines().anyMatch("Waiver requests · 1"::equals));
        assertTrue(wOut.contains("WR-5"));

        // Non-waiver and plain string item
        out = new StringWriter();
        int codeMix = execute("questions");
        assertEquals(0, codeMix);
        var mixOut = out.toString();
        assertTrue(mixOut.lines().anyMatch("Open questions · 2"::equals));
        assertTrue(mixOut.contains("String item raw"));
        assertTrue(mixOut.contains("Q-009"));
    }

    @Test
    @DisplayName("non-interactive answer command displays waiver details")
    void answerNonInteractiveWaiverDetails() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/WR-1".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "WR-1",
                                      "revision": 1,
                                      "title": "Coverage waiver",
                                      "subject": "plan fix-relay",
                                      "scope": "plan",
                                      "plan": "fix-relay",
                                      "is_waiver": true,
                                      "waiver_gate": "coverage >= 80%",
                                      "waiver_reason": "generated files"
                                    }
                                    """);
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/WR-1"));

        int code = execute("answer", "WR-1");
        assertEquals(3, code, "the request is shown and stays unanswered");
        var output = out.toString();
        assertTrue(output.contains("Waiver request WR-1"));
        assertTrue(output.contains("coverage >= 80%"));
        assertTrue(output.contains("generated files"));
    }

    @Test
    @DisplayName("interactive decision prompt handles evidence query and invalid option")
    void answerInteractivePromptEvidenceAndInvalid() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-001".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-001",
                                      "revision": 1,
                                      "title": "Select merge strategy",
                                      "subject": "fix-relay",
                                      "scope": "plan",
                                      "blocks": "plan",
                                      "reversibility": "reversible",
                                      "evidence": {"diff": "+10 -2"},
                                      "parts": [
                                        {
                                          "part_id": "part-1",
                                          "question": "How?",
                                          "answer_type": "one_option",
                                          "allow_own_words": true,
                                          "options": [{"key": "rebase", "label": "Rebase"}]
                                        }
                                      ]
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/answer".equals(target) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-001"));

        // ? -> invalid -> rebase
        int code = executeInteractive("?\ninvalid\nrebase\n", "answer", "Q-001", "-i");
        assertEquals(0, code);
        var output = out.toString();
        assertTrue(output.contains("Evidence details:"));
        assertTrue(output.contains("invalid is not offered here: rebase, w, h, l, ?, q"));
        assertTrue(output.contains("✓ Q-001 answered: Rebase"));
    }

    @Test
    @DisplayName("cli action flags decline and withdraw")
    void answerCliActionDeclineAndWithdraw() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/WR-1/answer".equals(target) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else if ("/api/v1/plans/fix-relay/decisions/Q-001/withdraw".equals(target) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else if (isGet(request, "/api/v1/plans/fix-relay/decisions/WR-1")) {
                response.json(200, "{\"scope\":\"plan\",\"id\":\"WR-1\",\"is_waiver\":true}");
            } else if (isGet(request, "/api/v1/plans/fix-relay/decisions/Q-001")) {
                response.json(200, "{\"scope\":\"plan\",\"id\":\"Q-001\",\"asking_role\":\"implement\"}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/WR-1", "/api/v1/plans/fix-relay/decisions/Q-001"));

        int codeDecline = execute("answer", "WR-1", "--action", "decline", "--reason", "Not approved");
        assertEquals(0, codeDecline);
        assertTrue(out.toString().contains("Declined WR-1"), out.toString());

        out = new StringWriter();
        int codeWithdraw = execute("answer", "Q-001", "--action", "withdraw", "--no-input");
        assertEquals(0, codeWithdraw);
        assertTrue(out.toString().contains("you asked the plan to think again"), out.toString());
    }

    @Test
    @DisplayName("interactive decision renders quorum support and dissent")
    void answerInteractiveQuorumSupportAndDissent() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-003".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-003",
                                      "revision": 1,
                                      "title": "Adopt cache layer",
                                      "subject": "plan fix-relay",
                                      "scope": "plan",
                                      "blocks": "plan",
                                      "reversibility": "reversible",
                                      "parts": [
                                        {
                                          "part_id": "part-1",
                                          "recommendation": "1",
                                          "recommending_role": "implement",
                                          "recommendation_rationale": "High read performance gain",
                                          "options": [
                                            {
                                              "key": "1",
                                              "label": "In-memory cache",
                                              "quorum_support": {
                                                "band": "clear_majority",
                                                "votes_count": 3,
                                                "total_votes": 4,
                                                "models_count": 3,
                                                "dissent_summary": "stale data risk",
                                                "votes": []
                                              }
                                            },
                                            {
                                              "key": "2",
                                              "label": "No cache",
                                              "quorum_support": {
                                                "band": "no_consensus",
                                                "votes_count": 1,
                                                "total_votes": 4,
                                                "models_count": 1,
                                                "votes": [
                                                  {"role": "reviewer-b", "reason": "stale data risk"}
                                                ]
                                              }
                                            }
                                          ]
                                        }
                                      ]
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-003/answer".equals(target)) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-003"));

        // 1. ?r shows rationale and dissent, then pick 1: a reversible decision is sent at once
        int code = executeInteractive("?r\n1\n", "answer", "Q-003", "-i");
        assertEquals(0, code, out + "\n" + err);
        var output = out.toString();
        assertTrue(output.contains("3 of 4 votes"), output);
        assertTrue(output.contains("Against it (reviewer-b): stale data risk"), output);
        assertTrue(output.contains("✓ Q-003 answered: In-memory cache"));
    }

    @Test
    @DisplayName("interactive own words with clarification question flow")
    void answerInteractiveOwnWordsClarificationFlow() throws Exception {
        var callCount = new int[]{0};
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/plans/fix-relay/decisions/Q-004".equals(target) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "id": "Q-004",
                                      "title": "Select database",
                                      "subject": "plan fix-relay",
                                      "scope": "plan",
                                      "blocks": "plan",
                                      "reversibility": "reversible",
                                      "parts": [
                                        {"part_id": "part-1", "allow_own_words": true, "options": [{"key": "1", "label": "Postgres"}]}
                                      ]
                                    }
                                    """);
            } else if ("/api/v1/plans/fix-relay/decisions/Q-004/interpret".equals(target)) {
                callCount[0]++;
                if (callCount[0] == 1) {
                    response.json(200, """
                                        {
                                          "words": "vague idea",
                                          "interpretation_type": "unclear",
                                          "clarification_question": "Which db engine?",
                                          "understood": false
                                        }
                                        """);
                } else {
                    response.json(200, """
                                        {
                                          "words": "vague idea. postgresql",
                                          "interpretation_type": "option",
                                          "read_back_text": "use PostgreSQL 17",
                                          "understood": true
                                        }
                                        """);
                }
            } else if ("/api/v1/plans/fix-relay/decisions/Q-004/answer".equals(target)) {
                answerBodies.add(request.bodyText());
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-004"));

        int code = executeInteractive("w\nvague idea\npostgresql\n\n", "answer", "Q-004", "-i");
        assertEquals(0, code);
        var output = out.toString();
        assertTrue(output.contains("Which db engine?"), output);
        assertTrue(output.contains("use PostgreSQL 17"), output);
        assertTrue(output.contains("✓ Q-004 answered: use PostgreSQL 17"), output);
        assertEquals(1, answerBodies.size(), answerBodies.toString());
        var sent = JsonTree.asObject(JsonTree.parse(answerBodies.get(0)));
        assertEquals("vague idea. postgresql", sent.get("words"), answerBodies.get(0));
    }

    @Test
    @DisplayName("direct answer actions waive and decline require reason")
    void answerDirectActionsRequireReason() throws Exception {
        serveWaiver("WR-1");
        int codeWaive = execute("answer", "WR-1", "--action", "waive");
        assertEquals(3, codeWaive);
        assertTrue(out.toString().contains("A reason is required."), out.toString());

        out = new StringWriter();
        int codeDecline = execute("answer", "WR-1", "--action", "decline");
        assertEquals(3, codeDecline);
        assertTrue(out.toString().contains("A reason is required."), out.toString());
    }

    @Test
    @DisplayName("direct answer with plan flag routes to plan endpoint")
    void answerDirectWithPlanFlag() throws Exception {
        var first = "first-" + Generators.letterStrings(6, 10).next();
        var second = "second-" + Generators.letterStrings(6, 10).next();
        fixture.start((request, response) -> {
            if ("/api/v1/plans/plan-99/decisions/Q-007/answer".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"ok\":true}");
            } else if (isGet(request, "/api/v1/plans/plan-99/decisions/Q-007")) {
                response.json(200, "{\"scope\":\"plan\",\"id\":\"Q-007\",\"parts\":[{\"part_id\":\"part-1\",\"options\":[{\"key\":\"1\",\"label\":\"" + first + "\"},"
                                    + "{\"key\":\"2\",\"label\":\"" + second + "\"}]}]}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("answer", "Q-007", "2", "--plan", "plan-99");
        assertEquals(0, code);
        assertTrue(out.toString().contains("✓ Q-007 answered: " + second + "."), out.toString());
    }

    @Test
    @DisplayName("direct answer server error returns failure exit code")
    void answerDirectServerError() throws Exception {
        fixture.start((request, response) -> response.send(500, null, "Internal server error"));

        int code = execute("answer", "Q-007", "1");
        assertEquals(1, code);
    }
}
