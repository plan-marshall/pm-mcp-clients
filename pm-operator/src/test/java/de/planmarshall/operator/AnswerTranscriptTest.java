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
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.regex.Pattern;
import org.jline.terminal.Size;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The transcripts of a decision and a waiver request
 * ({@code doc/design/terminal-client/14-transcripts-decisions.adoc}), one group per finding of the
 * terminal assessment of December 2026: what the dialogue prints when the decision changed or closed
 * meanwhile, how own words are read back, and what each result line says.
 */
@DisplayName("the decision dialogue prints the transcripts of the design")
@EnableGeneratorController
@Timeout(60)
class AnswerTranscriptTest {

    private static final String ID = "Q-007";
    private static final String GONE = "{\"error\":\"scope_not_found\"}";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private FakeRuntimeServer server;
    private StringWriter out;
    private StringWriter err;
    private StringWriter terminalText;
    private final List<String> posts = new CopyOnWriteArrayList<>();
    /** What the reads of the decision answer, in turn; the last one is served again and again. */
    private final Deque<String> envelopes = new ConcurrentLinkedDeque<>();
    /** What the interpretation answers, in turn; the last one is served again and again. */
    private final Deque<String> readings = new ArrayDeque<>();
    /** The revision the decision has at the runtime now, or 0 where the test does not change it. */
    private int current;
    /** The acts the runtime recorded; an act that names another revision than the current one records nothing. */
    private final List<String> recorded = new CopyOnWriteArrayList<>();
    /** What an answer is refused with, in turn; once it is empty every answer is accepted. */
    private final Deque<String> refusals = new ArrayDeque<>();
    private @Nullable String list;
    private @Nullable String chat;
    private String plan;
    private String first;
    private String second;
    private String asked;
    private String described;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        terminalText = new StringWriter();
        plan = "p-" + lower(9);
        // Upper against lower case: neither label can stand inside the other, whatever is generated.
        first = lower(9).toUpperCase(Locale.ROOT);
        second = lower(11);
        asked = lower(16);
        described = lower(15);
        list = "[" + listed("plan", plan + "/" + ID) + "]";
        server = fixture.start((request, response) -> {
            var target = request.target();
            if ("GET".equals(request.method())) {
                if (target.endsWith("/decisions/" + ID)) {
                    var body = envelopes.size() > 1 ? envelopes.poll() : envelopes.peek();
                    response.json(GONE.equals(body) ? 404 : 200, body);
                } else if ("/api/v1/decisions".equals(target) && list != null) {
                    response.json(200, list);
                } else if (target.endsWith("/chat") && chat != null) {
                    response.json(200, chat);
                } else {
                    response.send(404, null, "");
                }
                return;
            }
            posts.add(target + " " + request.bodyText());
            if (target.endsWith("/interpret")) {
                response.json(200, readings.size() > 1 ? readings.poll() : readings.peek());
            } else if (target.contains("/chat")) {
                response.json(200, chat);
            } else if (current != 0) {
                answerTheCurrentRevision(request.bodyText(), response);
            } else if (refusals.isEmpty()) {
                response.json(200, "{\"ok\":true}");
            } else {
                response.json(409, refusals.poll());
            }
        });
    }

    /** Records an act on the revision the decision has now, and refuses one on another or on none. */
    private void answerTheCurrentRevision(String body, FakeRuntimeServer.Response response) throws IOException {
        var act = JsonTree.asObject(JsonTree.parse(body));
        var revision = act == null ? null : JsonTree.integer(act, "revision");
        if (revision == null) {
            response.json(400, "{\"error\":\"invalid_arguments\"}");
        } else if (revision != current) {
            response.json(409, "{\"error\":\"conflict\",\"revision\":" + current + "}");
        } else {
            recorded.add(body);
            response.json(200, "{\"ok\":true}");
        }
    }

    /** One entry of the list of the open decisions, with the scope and the address it is served with. */
    private static String listed(String scope, String address) {
        return "{\"id\":\"%s\",\"scope\":\"%s\",\"address\":\"%s\",\"title\":\"%s\"}"
                            .formatted(ID, scope, address, lower(5));
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    @Nested
    @DisplayName("TE-163: input typed before the dialogue opened answers nothing")
    class TypedAhead {

        @Test
        @DisplayName("a stray Enter and an option typed ahead are discarded, what is typed at the prompt counts")
        void discardsWhatWasTypedAhead() throws Exception {
            envelopes.add(decision().json());
            try (var terminal = VirtualScreenTerminal.create(120, 30)) {
                terminal.type("\n1\n");
                var code = new AtomicReference<Integer>();
                var runner = start(terminal, "en", code, "answer", ID);
                assertTrue(terminal.awaitOutput("l) later", 1, 10_000), terminal.rawOutput());
                assertTrue(posts.isEmpty(), posts.toString());
                terminal.type("2\n");
                join(runner, terminal);

                assertAll(
                                    () -> assertEquals(0, code.get(), err.toString()),
                                    () -> assertEquals("2", answer(0).get("option"), posts.toString()));
            }
        }
    }

    @Nested
    @DisplayName("TE-164: a decision is addressed by its scope and its id")
    class Address {

        @Test
        @DisplayName("<scope>/<id> reads and answers the decision below its scope")
        void fullAddressAnswersBelowItsScope() {
            envelopes.add(decision().json());

            var code = run("en", "2\n", "answer", plan + "/" + ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(posts.get(0).startsWith("/api/v1/plans/" + plan + "/decisions/" + ID + "/answer"),
                                                    posts.toString()));
        }

        @Test
        @DisplayName("<scope>/<id> of an epic goes below the epic")
        void fullAddressOfAnEpic() {
            var epic = "e-" + lower(8);
            list = "[" + listed("epic", epic + "/" + ID) + "]";
            envelopes.add(decision().json());

            var code = run("en", "2\n", "answer", epic + "/" + ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(posts.get(0).startsWith("/api/v1/epics/" + epic + "/decisions/" + ID + "/answer"),
                                                    posts.toString()));
        }

        @Test
        @DisplayName("<scope>/<id> of a project's setup goes below the project, also where its name differs from its id")
        void fullAddressOfASetup() {
            var project = "s-" + lower(8);
            list = "[{\"id\":\"%s\",\"scope\":\"setup\",\"project\":\"%s\",\"subject\":\"setup of %s\",\"title\":\"%s\"}]"
                                .formatted(ID, project, lower(6), lower(5));
            envelopes.add(decision().json());

            var code = run("en", "2\n", "answer", project + "/" + ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(posts.get(0).startsWith("/api/v1/projects/" + project
                                                    + "/workspace/decisions/" + ID + "/answer"), posts.toString()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | Q-007 waits in several places. Answer one by its full address:",
                            "de | Q-007 wartet an mehreren Stellen. Beantworte eine mit ihrer vollen Adresse:"})
        @DisplayName("an ambiguous short id names its candidates and sends nothing")
        void ambiguousIdNamesItsCandidates(String locale, String line) {
            var other = "p-" + lower(7);
            list = """
                                [{"id":"Q-007","scope":"plan","subject":"plan %1$s","plan":"%1$s","title":"%3$s"},
                                 {"id":"Q-007","scope":"plan","subject":"plan %2$s","plan":"%2$s","title":"%4$s"},
                                 {"id":"Q-008","scope":"plan","subject":"plan %2$s","plan":"%2$s","title":"%5$s"}]
                                """.formatted(plan, other, lower(5), lower(5), lower(5));
            envelopes.add(decision().json());

            var code = run(locale, "2\n", "answer", ID);

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(err.toString().contains(line), err.toString()),
                                () -> assertTrue(err.toString().contains("  answer " + plan + "/Q-007"), err.toString()),
                                () -> assertTrue(err.toString().contains("  answer " + other + "/Q-007"), err.toString()),
                                () -> assertFalse(err.toString().contains("Q-008"), err.toString()),
                                () -> assertTrue(posts.isEmpty(), posts.toString()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | could not be read; nothing was sent.",
                            "de | lie\u00df sich nicht lesen; nichts wurde gesendet."})
        @DisplayName("a full address is not guessed at when the open decisions cannot be read")
        void unreadableListGuessesNoScope(String locale, String line) {
            list = null;
            envelopes.add(decision().json());

            var code = run(locale, "2\n", "answer", "e-" + lower(8) + "/" + ID);

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(err.toString().contains(ID + " " + line), err.toString()),
                                () -> assertTrue(posts.isEmpty(), posts.toString()));
        }

        @Test
        @DisplayName("neither is a short id")
        void unreadableListGuessesNoScopeForAShortId() {
            list = null;
            envelopes.add(decision().json());

            var code = run("en", "2\n", "answer", ID);

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(err.toString().contains(ID + " could not be read; nothing was sent."), err.toString()),
                                () -> assertTrue(posts.isEmpty(), posts.toString()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "plan    | %s/Q-007      | /api/v1/plans/%s/decisions/Q-007",
                            "epic    | %s/Q-007      | /api/v1/epics/%s/decisions/Q-007",
                            "entry   | %s/Q-007      | /api/v1/entries/%s/decisions/Q-007",
                            "setup   | %s/Q-007      | /api/v1/projects/%s/workspace/decisions/Q-007",
                            "machine | machine/Q-007 | /api/v1/machine/decisions/Q-007"})
        @DisplayName("a short id is interpreted and answered below the scope that asked, with the revision it was shown in")
        void shortIdGoesBelowItsScope(String scope, String address, String path) {
            var scopeId = lower(9);
            var revision = Generators.integers(2, 90).next();
            current = revision;
            list = "[" + listed(scope, address.formatted(scopeId)) + "]";
            envelopes.add(decision().revision(revision).json());
            readings.add(reading("option", second, lower(4)));

            var code = run("en", "w\n" + lower(9) + "\n\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(2, posts.size(), posts.toString()),
                                () -> assertTrue(posts.get(0).startsWith(path.formatted(scopeId) + "/interpret "), posts.toString()),
                                () -> assertTrue(posts.get(1).startsWith(path.formatted(scopeId) + "/answer "), posts.toString()),
                                () -> assertEquals(1, recorded.size(), posts.toString()));
        }

        @ParameterizedTest(name = "{0} {1}")
        @CsvSource(delimiter = '|', value = {
                            "en | Q-007 | Q-007 belongs to a scope this version does not know; nothing was sent. Update the client.",
                            "de | Q-007 | Q-007 gehört zu einem Bereich, den diese Version nicht kennt; nichts wurde gesendet. Aktualisiere den Client."})
        @DisplayName("a decision of an unknown scope is refused with a line and no request")
        void unknownScopeSendsNothing(String locale, String typed, String line) {
            list = "[" + listed("x" + lower(6), lower(9) + "/" + ID) + "]";
            envelopes.add(decision().json());
            var before = server.requests().size();

            var code = run(locale, "2\n", "answer", typed);

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(err.toString().contains(line), err.toString()),
                                () -> assertTrue(posts.isEmpty(), posts.toString()),
                                () -> assertTrue(server.requests().stream().skip(before)
                                                                        .noneMatch(request -> request.target().contains("/" + ID)),
                                                    server.requests().toString()));
        }

        @Test
        @DisplayName("a full address two scopes share names the plan's own form and sends nothing")
        void sharedScopeNameSendsNothing() {
            list = """
                                [{"id":"Q-007","scope":"epic","subject":"epic %1$s","address":"%1$s/Q-007","title":"%2$s"},
                                 {"id":"Q-007","scope":"plan","subject":"plan %1$s","plan":"%1$s","title":"%3$s"}]
                                """.formatted(plan, lower(5), lower(5));
            envelopes.add(decision().json());

            var code = run("en", "2\n", "answer", plan + "/" + ID);

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(err.toString().contains(plan + "/Q-007 names more than one decision; nothing was sent."),
                                                    err.toString()),
                                () -> assertTrue(err.toString().contains("  answer Q-007 --plan " + plan), err.toString()),
                                () -> assertTrue(posts.isEmpty(), posts.toString()));
        }

        @Test
        @DisplayName("a setup's scope is recognized by every name the contract accepts")
        void setupByItsOtherName() {
            var project = "s-" + lower(8);
            list = "[{\"id\":\"%s\",\"scope\":\"project_setup\",\"project\":\"%s\",\"subject\":\"setup of %s\",\"title\":\"%s\"}]"
                                .formatted(ID, project, lower(6), lower(5));
            envelopes.add(decision().json());

            var code = run("en", "2\n", "answer", project + "/" + ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(posts.get(0).startsWith("/api/v1/projects/" + project
                                                    + "/workspace/decisions/" + ID + "/answer"), posts.toString()));
        }
    }

    @Nested
    @DisplayName("TE-166 and TE-168: a refused answer says what happened")
    class Refused {

        @Test
        @DisplayName("a conflict whose decision cannot be read again ends the dialogue instead of asking the old one")
        void conflictWithoutARereadAsksNothing() {
            envelopes.add(decision().json());
            envelopes.add("{}");
            refusals.add("{\"error\":\"conflict\"}");

            var code = run("en", "2\n1\n", "answer", ID);

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(err.toString().contains("Q-007 could not be read; nothing was sent."), err.toString()),
                                () -> assertEquals(1, posts.size(), posts.toString()));
        }

        @ParameterizedTest(name = "{0}: {1}")
        @CsvSource(delimiter = '|', value = {
                            "en | iPad | Q-007 was answered in the web app (iPad): ",
                            "en |      | Q-007 was answered in the web app: ",
                            "de | iPad | Q-007 wurde in der Web-App (iPad) beantwortet: "})
        @DisplayName("already_answered names the channel, the device and the answer")
        void alreadyAnsweredSaysWhoWhereAndHow(String locale, @Nullable String device, String line) {
            envelopes.add(decision().json());
            refusals.add("{\"error\":\"already_answered\",\"channel\":\"web\",%s\"answer\":\"%s\"}"
                                .formatted(device == null ? "" : "\"device\":\"" + device + "\",", first));

            var code = run(locale, "2\n", "answer", ID);

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(out.toString().contains(line + " " + first), out.toString()),
                                () -> assertEquals(1, posts.size(), posts.toString()));
        }

        @Test
        @DisplayName("an answer over the console's channel is never said to come from elsewhere")
        void anotherConsoleKeepsThePlainLine() {
            envelopes.add(decision().json());
            refusals.add("{\"error\":\"already_answered\",\"channel\":\"cli\",\"answer\":\"%s\"}".formatted(first));

            run("en", "2\n", "answer", ID);

            assertAll(
                                () -> assertTrue(out.toString().contains("The question was already answered elsewhere."),
                                                    out.toString()),
                                () -> assertFalse(out.toString().contains("Nothing was sent from here"), out.toString()));
        }

        @Test
        @DisplayName("already_answered without a channel keeps the plain line")
        void alreadyAnsweredWithoutDetails() {
            envelopes.add(decision().json());
            refusals.add("{\"error\":\"already_answered\"}");

            var code = run("en", "2\n", "answer", ID);

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(out.toString().contains("The question was already answered elsewhere."),
                                                    out.toString()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | The decision changed: a new option: %s. Please answer again.",
                            "de | Die Entscheidung hat sich ge\u00e4ndert: eine neue Option: %s. Bitte antworte noch einmal."})
        @DisplayName("a conflict prints what changed, shows the decision as it stands and asks again")
        void conflictPrintsWhatChangedAndAsksAgain(String locale, String line) {
            var third = lower(13);
            envelopes.add(decision().json());
            envelopes.add(decision().revision(2).third(third).json());
            refusals.add("{\"error\":\"conflict\"}");

            var code = run(locale, "2\n3\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains(line.formatted(third)), out.toString()),
                                () -> assertTrue(out.toString().contains("3) " + third), out.toString()),
                                () -> assertEquals("3", answer(1).get("option"), posts.toString()));
        }

        @Test
        @DisplayName("a decision changed while its dialogue is open refuses the answer, is printed again and records nothing")
        void changedWhileOpen() throws Exception {
            var third = lower(13);
            current = 1;
            envelopes.add(decision().json());
            try (var terminal = VirtualScreenTerminal.create(120, 30)) {
                var code = new AtomicReference<Integer>();
                var runner = start(terminal, "en", code, "answer", ID);
                assertTrue(terminal.awaitOutput("l) later", 1, 10_000), terminal.rawOutput());
                envelopes.add(decision().revision(2).third(third).json());
                envelopes.poll();
                current = 2;

                terminal.type("2\n");
                assertTrue(terminal.awaitOutput("l) later", 2, 10_000), terminal.rawOutput());
                var recordedMeanwhile = List.copyOf(recorded);
                terminal.type("q\n");
                join(runner, terminal);

                var printed = out.toString().replaceAll("\u001b\\[[0-9;]*m", "");
                assertAll(
                                    () -> assertEquals(1, posts.size(), posts.toString()),
                                    () -> assertTrue(printed.contains("The decision changed: a new option: " + third
                                                        + ". Please answer again."), printed),
                                    () -> assertTrue(printed.contains("3) " + third), printed),
                                    () -> assertEquals(List.of(), recordedMeanwhile));
            }
        }

        @ParameterizedTest(name = "answer {0}")
        @ValueSource(strings = {"1", "later", "withdraw"})
        @DisplayName("the direct form answers the revision it read")
        void directFormNamesItsRevision(String act) {
            var revision = Generators.integers(2, 90).next();
            current = revision;
            envelopes.add(decision().revision(revision).json());

            var code = run("en", "", "answer", ID, act, "--no-input");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(1, recorded.size(), posts.toString()));
        }

        @ParameterizedTest(name = "typed {0}")
        @ValueSource(strings = {"1", "x|"})
        @DisplayName("every act of the dialogue names the revision that was shown")
        void everyActNamesItsRevision(String keys) {
            var revision = Generators.integers(2, 90).next();
            current = revision;
            envelopes.add(decision().revision(revision).json());

            var code = run("en", keys.replace('|', '\n') + "\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(1, recorded.size(), posts.toString()));
        }

        @Test
        @DisplayName("a conflict on a decision that is closed meanwhile ends the dialogue")
        void conflictOnAClosedDecision() {
            envelopes.add(decision().json());
            envelopes.add(GONE);
            refusals.add("{\"error\":\"conflict\"}");

            var code = run("en", "2\n1\n", "answer", ID);

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(out.toString().contains("Q-007 is closed. Nothing was sent."), out.toString()),
                                () -> assertEquals(1, posts.size(), posts.toString()));
        }
    }

    @Nested
    @DisplayName("TE-169, TE-170, TE-172, TE-176, TE-199: own words")
    class OwnWords {

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | interpret is reading your answer | your words: ",
                            "de | interpret liest deine Antwort    | deine Worte: "})
        @DisplayName("a working line, then the reading with the words and the passages it rests on")
        void workingLineAndMarkedWords(String locale, String working, String label) {
            var kept = lower(7);
            var skipped = lower(6);
            var last = lower(8);
            envelopes.add(decision().json());
            readings.add(reading("option", second, kept, last));

            var code = run(locale, "w\n" + kept + " " + skipped + " " + last + "\n\n", "answer", ID);

            var rows = out.toString().lines().toList();
            var row = "  " + label + " " + kept + " " + skipped + " " + last;
            var marks = " ".repeat(3 + label.length()) + "^".repeat(7) + " ".repeat(8) + "^".repeat(8);
            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(rows.stream().anyMatch(line -> line.contains(working)), out.toString()),
                                () -> assertTrue(rows.contains(row), out.toString()),
                                () -> assertEquals(marks, rows.get(rows.indexOf(row) + 1), out.toString()));
        }

        @Test
        @DisplayName("on a terminal the working line ends with the time it took")
        void workingLineCarriesTheTime() throws Exception {
            envelopes.add(decision().json());
            readings.add(reading("option", second, lower(4)));
            try (var terminal = VirtualScreenTerminal.create(120, 30)) {
                var code = new AtomicReference<Integer>();
                var runner = start(terminal, "en", code, "answer", ID);
                assertTrue(terminal.awaitOutput("l) later", 1, 10_000), terminal.rawOutput());
                terminal.type("w\n" + lower(9) + "\n\n");
                join(runner, terminal);

                assertTrue(out.toString().replaceAll("\u001b\\[[0-9;]*m", "").lines()
                                                        .anyMatch(line -> line.matches(".*interpret is reading your answer  \\d:\\d\\d")),
                                    out.toString());
            }
        }

        @Test
        @DisplayName("a reading that rests on no passage of the words draws no markers")
        void noPassageNoMarkers() {
            envelopes.add(decision().json());
            readings.add(reading("option", second, lower(5).toUpperCase(Locale.ROOT)));

            run("en", "w\n" + lower(9) + "\n\n", "answer", ID);

            assertAll(
                                () -> assertTrue(out.toString().contains("your words:"), out.toString()),
                                () -> assertFalse(out.toString().contains("^"), out.toString()));
        }

        @Test
        @DisplayName("the answer carries the words the operator typed, never the reading")
        void sendsTheTypedWords() {
            var words = lower(12);
            envelopes.add(decision().json());
            readings.add(reading("option", second, words));

            run("en", "w\n" + words + "\n\n", "answer", ID);

            assertAll(
                                () -> assertEquals(words, answer(1).get("words"), posts.toString()),
                                () -> assertTrue(out.toString().contains("\u2713 Q-007 answered: " + second), out.toString()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | \u2713 Q-007 answered in your own words.",
                            "de | \u2713 Q-007 in deinen eigenen Worten beantwortet."})
        @DisplayName("an option of the operator's own is answered in own words")
        void ownOptionResult(String locale, String line) {
            var words = lower(12);
            envelopes.add(decision().json());
            readings.add(reading("own_option", words, words));

            run(locale, "w\n" + words + "\n\n", "answer", ID);

            assertTrue(out.toString().lines().anyMatch(line::equals), out.toString());
        }

        @Test
        @DisplayName("clarify asks twice, then the options return with the reason")
        void clarifyAsksUpToItsBound() {
            var words = lower(5);
            var replies = List.of(lower(6), lower(7));
            envelopes.add(decision().json());
            readings.add(unclear());

            var code = run("en", "w\n" + words + "\n" + replies.get(0) + "\n" + replies.get(1) + "\n2\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(2, count(out.toString(), "interpret asks: "), out.toString()),
                                () -> assertTrue(out.toString().contains("could not be read clearly enough"), out.toString()),
                                () -> assertEquals(2, count(out.toString(), "2) " + second), "the options return: " + out),
                                () -> assertEquals(1, count(terminalText.toString(), "Your answer (Enter sends it)"),
                                                    terminalText.toString()),
                                () -> assertEquals("2", answer(posts.size() - 1).get("option"), posts.toString()));
        }

        @Test
        @DisplayName("choosing an option instead prints the options again")
        void chooseInsteadShowsTheOptions() {
            var words = lower(12);
            envelopes.add(decision().json());
            readings.add(reading("option", second, words));

            run("en", "w\n" + words + "\no\n1\n", "answer", ID);

            assertAll(
                                () -> assertEquals(2, count(out.toString(), "2) " + second), out.toString()),
                                () -> assertEquals("1", answer(1).get("option"), posts.toString()));
        }
    }

    @Nested
    @DisplayName("TE-158, TE-171, TE-180: a chat before the answer")
    class Chat {

        @BeforeEach
        void openChat() {
            chat = """
                                {"id":"C-1","subject":{"kind":"decision","id":"%s/Q-007"},
                                 "role":{"name":"implement","model":"sonnet"},"scope":"decision",
                                 "state":"chat.turn","context":{"knows":[],"as_of":"2026-10-19T10:00:05Z"},"turns":[]}
                                """.formatted(plan);
        }

        @Test
        @DisplayName("leaving the chat prints the decision again before its prompt")
        void leftChatPrintsTheDecisionAgain() {
            envelopes.add(decision().json());

            var code = run("en", "h\n\n2\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(2, count(out.toString(), "Question Q-007"), out.toString()),
                                () -> assertEquals(2, count(out.toString(), "1) " + first), out.toString()));
        }

        @Test
        @DisplayName("an option answered after a chat that was only left keeps its note and goes on")
        void onlyLeftIsNoAnswerAfterAChat() {
            var note = lower(9);
            envelopes.add(decision().votes(2, 1).json());

            run("en", "m\n" + note + "\nh\n\n1\n", "answer", ID);

            assertAll(
                                () -> assertTrue(out.toString().contains("\u2713 Q-007 answered: " + first
                                                    + " (with your note). The plan goes on."), out.toString()),
                                () -> assertFalse(out.toString().contains("after a chat"), out.toString()),
                                () -> assertEquals(note, answer(posts.size() - 2).get("note"), posts.toString()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | \u2013 Q-007 is closed; the chat has ended with it.",
                            "de | \u2013 Q-007 ist geschlossen; der Chat endet mit ihr."})
        @DisplayName("a decision that is gone after the chat ends the dialogue and asks nothing more")
        void closedDecisionEndsTheDialogue(String locale, String line) {
            envelopes.add(decision().json());
            envelopes.add(GONE);

            var code = run(locale, ("de".equals(locale) ? "t" : "h") + "\n\n2\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().lines().anyMatch(line::equals), out.toString()),
                                () -> assertTrue(posts.stream().noneMatch(post -> post.contains("/answer")), posts.toString()));
        }
    }

    @Nested
    @DisplayName("TE-173 and TE-174: a decision in parts")
    class Parts {

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | [part 2 of 2] | depends on part 1: ",
                            "de | [Teil 2 von 2] | h\u00e4ngt von Teil 1 ab: "})
        @DisplayName("the dependency is a text of the catalogue beside the question")
        void dependencyFromTheCatalogue(String locale, String position, String text) {
            envelopes.add(twoParts());

            run(locale, "1\n" + ("de".equals(locale) ? "v" : "q") + "\n", "answer", ID);

            assertTrue(out.toString().lines().anyMatch(line -> line.startsWith(position) && line.endsWith(text + " " + first)),
                                out.toString());
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | Part 2 was opened again, because part 1 changed.",
                            "de | Teil 2 ist wieder offen, weil sich Teil 1 ge\u00e4ndert hat."})
        @DisplayName("changing a part says which later part it opened again")
        void changedPartOpensTheLaterOne(String locale, String line) {
            envelopes.add(twoParts());

            var code = run(locale, "1\n1\n1\n2\n1\n\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(1, count(out.toString(), line), out.toString()));
        }

        @Test
        @DisplayName("back from an opened part to the one before, both as before: the later answers return")
        void backFromAnOpenedPartKeepsTheAnswers() {
            envelopes.add(threeParts());

            var code = run("en", "1\n1\n2\n2\nb\n1\n\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertFalse(out.toString().contains("was opened again"), out.toString()),
                                () -> assertEquals(1, posts.size(), posts.toString()));
        }

        @Test
        @DisplayName("back from an opened part to the one before, which changes: every later part opens again")
        void backFromAnOpenedPartToAChange() {
            envelopes.add(threeParts());

            var code = run("en", "1\n1\n1\n2\nb\n2\n1\n1\n\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(1, count(out.toString(), "Part 2 was opened again, because part 1 changed."),
                                                    out.toString()),
                                () -> assertEquals(1, count(out.toString(), "Part 3 was opened again, because part 1 changed."),
                                                    out.toString()),
                                () -> assertEquals(1, posts.size(), posts.toString()));
        }

        @Test
        @DisplayName("a part answered as before opens nothing again")
        void sameAnswerOpensNothing() {
            envelopes.add(twoParts());

            var code = run("en", "1\n1\n1\n1\n\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertFalse(out.toString().contains("was opened again"), out.toString()),
                                () -> assertEquals(1, posts.size(), posts.toString()));
        }
    }

    @Nested
    @DisplayName("TE-175, TE-181: none fits")
    class NoneFits {

        @Test
        @DisplayName("none fits keeps the note added before")
        void keepsTheNote() {
            var note = lower(14);
            envelopes.add(decision().json());

            run("en", "m\n" + note + "\nx\n\n", "answer", ID);

            assertAll(
                                () -> assertTrue(posts.get(0).startsWith("/api/v1/plans/" + plan + "/decisions/" + ID + "/withdraw"), posts.toString()),
                                () -> assertEquals(note, answer(0).get("note"), posts.toString()));
        }

        @Test
        @DisplayName("the direct form sends the note as well")
        void directFormSendsTheNote() {
            var note = lower(14);
            envelopes.add(decision().json());

            var code = run("en", "", "answer", ID, "--action", "withdraw", "--note", note, "--no-input");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(note, answer(0).get("note"), posts.toString()));
        }

        @Test
        @DisplayName("none fits for a decision closed meanwhile says so, and names no chat")
        void closedMeanwhile() {
            envelopes.add(decision().json());
            envelopes.add(GONE);
            refusals.add("{\"error\":\"conflict\"}");

            var code = run("en", "x\n\n", "answer", ID);

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(out.toString().contains("Q-007 is closed. Nothing was sent."), out.toString()),
                                () -> assertFalse(out.toString().contains("chat has ended"), out.toString()));
        }

        @Test
        @DisplayName("none fits refused as a conflict says that something changed and asks again")
        void conflictIsSaid() {
            envelopes.add(decision().json());
            refusals.add("{\"error\":\"conflict\"}");

            var code = run("en", "x\n\n2\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains("Something changed in the meantime"), out.toString()),
                                () -> assertEquals("2", answer(1).get("option"), posts.toString()));
        }

        @Test
        @DisplayName("a refused none fits prints the refusal and the decision stays answerable")
        void refusalIsPrintedAndAskedAgain() {
            envelopes.add(decision().json());
            refusals.add("{\"error\":\"act_not_available\"}");

            var code = run("en", "x\n\n2\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains("This act is not possible now"), out.toString()),
                                () -> assertEquals("2", answer(1).get("option"), posts.toString()));
        }
    }

    @Nested
    @DisplayName("TE-177, TE-181 and D9: a waiver request")
    class Waiver {

        @BeforeEach
        void serveWaiver() {
            envelopes.add("""
                                {"id":"Q-007","is_waiver":true,"subject":"plan %1$s","plan":"%1$s",
                                 "waiver_gate":"coverage:pm-api","waiver_reason":"%2$s"}
                                """.formatted(plan, lower(20)));
        }

        @ParameterizedTest(name = "{0}: {1}")
        @CsvSource(delimiter = '|', value = {
                            "en | d | \u2713 Declined Q-007: the gate stays failed, and the plan is handed back with a comment that names the declined request.",
                            "de | a | \u2713 Q-007 abgelehnt: Das Gate bleibt fehlgeschlagen, und der Plan geht mit einem Kommentar an dich zur\u00fcck, der die abgelehnte Anfrage nennt."})
        @DisplayName("a decline says what a decline does")
        void declineSaysWhatFollows(String locale, String key, String line) {
            run(locale, key + "\n" + lower(12) + "\n", "answer", ID);

            assertTrue(out.toString().lines().anyMatch(line::equals), out.toString());
        }

        @Test
        @DisplayName("a waived gate carries the check mark")
        void waivedCarriesTheMark() {
            run("en", "y\n" + lower(12) + "\n", "answer", ID);

            assertTrue(out.toString().lines().anyMatch(line -> line.startsWith("\u2713 Waived ")
                                && line.endsWith(" for " + plan + ".")), out.toString());
        }

        @Test
        @DisplayName("a refused waive is printed in the dialogue, which asks again")
        void refusedWaiveAsksAgain() {
            refusals.add("{\"error\":\"act_not_available\"}");
            var reason = lower(13);

            var code = run("en", "y\n" + lower(12) + "\nd\n" + reason + "\n", "answer", ID);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains("This act is not possible now"), out.toString()),
                                () -> assertTrue(err.toString().isEmpty(), err.toString()),
                                () -> assertEquals("decline", answer(1).get("action"), posts.toString()),
                                () -> assertEquals(reason, answer(1).get("reason"), posts.toString()));
        }

        @Test
        @DisplayName("a refused later of the direct form prints the server's refusal")
        void refusedLaterIsPrinted() {
            refusals.add("{\"error\":\"already_answered\"}");

            var code = run("en", "", "answer", ID, "later");

            assertAll(
                                () -> assertEquals(1, code),
                                () -> assertTrue(err.toString().contains("The question was already answered elsewhere."),
                                                    err.toString()));
        }
    }

    @Nested
    @DisplayName("TE-178, TE-198, TE-200: what stands beside the options")
    class Options {

        @Test
        @DisplayName("the band stands beside the option that has the majority alone")
        void bandOnTheMajorityAlone() {
            envelopes.add(decision().votes(2, 1).json());

            run("en", "q\n", "answer", ID);

            assertAll(
                                () -> assertEquals("       \u2190 recommended   2 of 3 votes \u00b7 2 models   clear majority", below(1)),
                                () -> assertEquals("       1 of 3 votes \u00b7 1 model", below(2)));
        }

        @Test
        @DisplayName("a majority the runtime calls split preselects nothing: the band is the runtime's")
        void splitBandOverridesTheCount() {
            envelopes.add(decision().votes(2, 1).band("split").json());

            run("en", "\nq\n", "answer", ID);

            assertAll(
                                () -> assertTrue(out.toString().contains("Enter does nothing here"), out.toString()),
                                () -> assertTrue(posts.isEmpty(), posts.toString()));
        }

        @Test
        @DisplayName("the arrow stands with its word in the column of the supports, never in the label (CR2-360)")
        void arrowStandsWithItsWord() {
            envelopes.add(decision().json());

            run("en", "q\n", "answer", ID);

            assertEquals("    1) %-29s\u2190 recommended".formatted(first), option(1), out.toString());
        }

        @Test
        @DisplayName("a support that does not fit beside its label stands below it, never past the width")
        void supportBelowALongLabel() {
            second = lower(48);
            envelopes.add(decision().votes(2, 1).json());

            run("en", "q\n", "answer", ID);

            var rows = out.toString().lines().toList();
            assertAll(
                                () -> assertTrue(rows.stream().allMatch(row -> row.length() <= 80), out.toString()),
                                () -> assertEquals("       1 of 3 votes \u00b7 1 model",
                                                    rows.get(rows.indexOf(option(2)) + 1), out.toString()));
        }

        @Test
        @DisplayName("an option nobody voted for does not say that it was not voted on")
        void noVoteIsNotNotVotedOn() {
            envelopes.add(decision().votes(3, 0).json());

            run("en", "q\n", "answer", ID);

            assertAll(
                                () -> assertEquals("    2) " + second, option(2), out.toString()),
                                () -> assertFalse(out.toString().contains("not voted on"), out.toString()));
        }

        @Test
        @DisplayName("a recommended option of a part without any vote does not say it either")
        void noVotesAtAll() {
            envelopes.add(decision().json());

            run("en", "q\n", "answer", ID);

            assertAll(
                                () -> assertTrue(option(1).endsWith("\u2190 recommended"), out.toString()),
                                () -> assertFalse(out.toString().contains("not voted on"), out.toString()));
        }

        @ParameterizedTest(name = "{0} for, {1} against")
        @CsvSource({"2, 1, true", "3, 0, true", "1, 1, false", "0, 0, false"})
        @DisplayName("the plan goes on is said only for more than half of the votes")
        void goesOnOnlyForTheMajority(int votesFor, int votesAgainst, boolean goesOn) {
            envelopes.add(decision().votes(votesFor, votesAgainst).json());

            run("en", "1\n", "answer", ID);

            assertAll(
                                () -> assertTrue(out.toString().contains("\u2713 Q-007 answered: " + first + "."), out.toString()),
                                () -> assertEquals(goesOn, out.toString().contains("The plan goes on."), out.toString()));
        }

        @Test
        @DisplayName("a question that equals the description is printed once")
        void questionPrintedOnce() {
            var question = lower(24);
            envelopes.add(decision().question(question, question).json());

            run("en", "q\n", "answer", ID);

            assertEquals(1, count(out.toString(), question), out.toString());
        }

        @Test
        @DisplayName("a question that differs from the description is printed beside it")
        void differentQuestionIsKept() {
            var question = lower(24);
            var description = lower(23);
            envelopes.add(decision().question(question, description).json());

            run("en", "q\n", "answer", ID);

            assertAll(
                                () -> assertEquals(1, count(out.toString(), question), out.toString()),
                                () -> assertEquals(1, count(out.toString(), description), out.toString()));
        }
    }

    @Nested
    @DisplayName("TE-188: weight, and colour on the glyph alone")
    class Weight {

        private static final String BOLD = "\u001b[1m";
        private static final String RED = "\u001b[31m";
        private static final String RESET = "\u001b[0m";

        @Test
        @DisplayName("the header, the question and the primary act are bold")
        void headerQuestionAndPrimaryActAreBold() throws Exception {
            var question = lower(18);
            envelopes.add(decision().question(question, lower(17)).json());

            var screen = coloured("q\n");

            assertAll(
                                () -> assertTrue(out.toString().contains(BOLD + "Question Q-007"), out.toString()),
                                () -> assertTrue(out.toString().contains(BOLD + "  " + question + RESET), out.toString()),
                                () -> assertTrue(screen.contains(BOLD + first + "? [Enter]"), screen));
        }

        @Test
        @DisplayName("cannot be undone carries a red glyph and plain text")
        void cannotBeUndoneCarriesAGlyph() throws Exception {
            envelopes.add(decision().reversibility("irreversible").json());

            coloured("1\n\n", 0);

            assertEquals(2, count(out.toString(), RED + "\u26a0" + RESET + " cannot be undone"), out.toString());
        }

        private String coloured(String input) throws Exception {
            return coloured(input, 3);
        }

        private String coloured(String input, int exit) throws Exception {
            try (var terminal = VirtualScreenTerminal.create(120, 30)) {
                var code = new AtomicReference<Integer>();
                var runner = start(terminal, "en", code, "answer", ID);
                assertTrue(terminal.awaitOutput("l) later", 1, 10_000), terminal.rawOutput());
                terminal.type(input);
                join(runner, terminal);
                assertEquals(exit, code.get(), err.toString());
                return terminal.rawOutput();
            }
        }
    }

    @Nested
    @DisplayName("TE-179 and TE-190: a setup question, and Ctrl+C")
    class Prompt {

        @Test
        @DisplayName("a setup question asks with the recommended label")
        void setupPromptNamesTheLabel() {
            envelopes.add("""
                                {"id":"Q-007","title":"%1$s","subject":"setup of %2$s","scope":"setup",
                                 "asking_phase":"descriptions","asking_role":"enrich","blocks":"setup",
                                 "reversibility":"reversible","project":"%2$s",
                                 "parts":[{"part_id":"1","question":"%1$s","recommendation":"1","recommending_role":"enrich",
                                   "options":[{"key":"1","label":"%3$s"},{"key":"2","label":"%4$s"}]}]}
                                """.formatted(lower(12), lower(6), first, second));

            run("en", "q\n", "answer", ID);

            assertTrue(terminalText.toString().contains(first + "? [Enter]"), terminalText.toString());
        }

        @ParameterizedTest
        @ValueSource(strings = {"en", "de"})
        @DisplayName("Ctrl+C says where the dialogue stopped and that nothing was sent")
        void interruptSaysNothingWasSent(String locale) throws Exception {
            envelopes.add(decision().json());
            try (var terminal = VirtualScreenTerminal.create(120, 30)) {
                var code = new AtomicReference<Integer>();
                var runner = start(terminal, locale, code, "answer", ID);
                assertTrue(terminal.awaitOutput("[Enter]", 1, 10_000), terminal.rawOutput());
                interrupt(terminal, runner);

                assertAll(
                                    () -> assertEquals(StartPrompt.EXIT_INTERRUPTED, code.get()),
                                    () -> assertEquals(1, count(out.toString(), "de".equals(locale)
                                                        ? "Verlassen: Q-007. Es wurde nichts gesendet."
                                                        : "Left Q-007. Nothing was sent."), out.toString()),
                                    () -> assertTrue(posts.isEmpty(), posts.toString()));
            }
        }
    }

    /** Raises the interrupt until the reader that reads it has installed its handler. */
    private static void interrupt(VirtualScreenTerminal terminal, Thread runner) throws InterruptedException {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (runner.isAlive() && System.nanoTime() < deadline) {
            terminal.terminal().raise(Terminal.Signal.INT);
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
        }
        runner.join(5_000);
        assertFalse(runner.isAlive(), "the dialogue did not leave: " + terminal.rawOutput());
    }

    private static void join(Thread runner, VirtualScreenTerminal terminal) throws InterruptedException {
        terminal.endOfInput();
        runner.join(10_000);
        assertFalse(runner.isAlive(), "the dialogue did not end: " + terminal.rawOutput());
    }

    private Thread start(VirtualScreenTerminal terminal, String locale, AtomicReference<Integer> code, String... args) {
        var environment = environment(locale);
        environment.put("TERM", "xterm-256color");
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                            terminal::terminal, null);
        return Thread.ofPlatform().start(() -> code.set(
                            PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args)));
    }

    private int run(String locale, String input, String... args) {
        var environment = environment(locale);
        var bytes = new ByteArrayOutputStream();
        var in = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment), () -> {
            var terminal = new DumbTerminal(in, bytes);
            terminal.setSize(Size.of(80, 24));
            return terminal;
        }, null);
        var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        terminalText.write(bytes.toString(StandardCharsets.UTF_8));
        // The transcripts are compared as text; the weight and the colours have their own group.
        var text = out.toString().replaceAll("\u001b\\[[0-9;]*m", "");
        out.getBuffer().setLength(0);
        out.write(text);
        return code;
    }

    private HashMap<String, String> environment(String locale) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de".equals(locale) ? "de_DE.UTF-8" : "en_US.UTF-8");
        return environment;
    }

    /** The row of the option as the list printed it last. */
    /** The row under an option, where its support stands when it does not fit beside the labels. */
    private String below(int key) {
        var rows = out.toString().lines().toList();
        return rows.get(rows.lastIndexOf(option(key)) + 1);
    }

    private String option(int key) {
        return out.toString().lines().filter(line -> line.startsWith("    " + key + ") ")).toList().getLast();
    }

    private Map<String, Object> answer(int index) {
        var post = posts.get(index);
        try {
            var body = JsonTree.asObject(JsonTree.parse(post.substring(post.indexOf(' ') + 1)));
            assertNotNull(body, post);
            return body;
        } catch (IOException e) {
            throw new AssertionError(post, e);
        }
    }

    private static int count(String text, String needle) {
        return text.split(Pattern.quote(needle), -1).length - 1;
    }

    private static String reading(String type, String text, String... passages) {
        return "{\"interpretation_type\":\"%s\",\"read_back_text\":\"%s\",\"underlying_passages\":[\"%s\"]}"
                            .formatted(type, text, String.join("\",\"", passages));
    }

    private static String unclear() {
        return "{\"interpretation_type\":\"unclear\",\"clarification_question\":\"%s?\"}".formatted(lower(12));
    }

    private static String lower(int length) {
        return Generators.letterStrings(length, length).next().toLowerCase(Locale.ROOT);
    }

    /** Three parts that stand on their own, so that only the dialogue decides which one is asked. */
    private String threeParts() {
        var part = """
                            {"part_id":"%d","question":"%s?","options":[{"key":"1","label":"%s"},{"key":"2","label":"%s"}]}""";
        return """
                            {"id":"Q-007","title":"%1$s","subject":"plan %2$s","scope":"plan","asking_role":"outline",
                             "blocks":"plan","reversibility":"reversible","plan":"%2$s","parts":[%3$s,%4$s,%5$s]}
                            """.formatted(lower(12), plan, part.formatted(1, lower(8), first, second),
                            part.formatted(2, lower(9), first, second), part.formatted(3, lower(10), first, second));
    }

    private String twoParts() {
        return """
                            {"id":"Q-007","title":"%1$s","subject":"plan %2$s","scope":"plan","asking_role":"outline",
                             "blocks":"plan","reversibility":"reversible","plan":"%2$s",
                             "parts":[
                               {"part_id":"1","question":"%3$s?","options":[{"key":"1","label":"%4$s"},{"key":"2","label":"%5$s"}]},
                               {"part_id":"2","question":"%6$s?","dependency":"depends on part 1: %4$s",
                                "options":[{"key":"1","label":"%7$s"},{"key":"2","label":"%8$s"}]}]}
                            """.formatted(lower(12), plan, lower(8), first, second, lower(9), lower(6), lower(5));
    }

    private Decision decision() {
        return new Decision();
    }

    /** A one-part decision of a plan: the first option is recommended, the texts are generated. */
    private final class Decision {

        private int revision = 1;
        private String reversibility = "reversible";
        private String question = asked;
        private String description = described;
        private @Nullable String third;
        private int votesFor;
        private int votesAgainst;
        private @Nullable String band;

        Decision band(String value) {
            band = value;
            return this;
        }

        Decision revision(int value) {
            revision = value;
            return this;
        }

        Decision reversibility(String value) {
            reversibility = value;
            return this;
        }

        Decision question(String asked, String described) {
            question = asked;
            description = described;
            return this;
        }

        Decision third(String label) {
            third = label;
            return this;
        }

        Decision votes(int forFirst, int forSecond) {
            votesFor = forFirst;
            votesAgainst = forSecond;
            return this;
        }

        String json() {
            return """
                                {"id":"Q-007","revision":%d,"title":"%s","description":"%s","subject":"plan %s","scope":"plan",
                                 "asking_role":"implement","blocks":"plan","reversibility":"%s","plan":"%s",
                                 "parts":[{"part_id":"1","question":"%s","recommendation":"1",
                                   "allow_own_words":true,"allow_note":true,
                                   "options":[{"key":"1","label":"%s"%s},{"key":"2","label":"%s"%s}%s]}]}
                                """.formatted(revision, lower(14), description, plan, reversibility, plan, question,
                                first, support(votesFor), second, support(votesAgainst),
                                third == null ? "" : ",{\"key\":\"3\",\"label\":\"" + third + "\"}");
        }

        private String support(int votes) {
            var total = votesFor + votesAgainst;
            if (votes == 0) {
                return "";
            }
            var counted = votesFor == votesAgainst ? "split" : votesAgainst == 0 ? "unanimous" : "clear_majority";
            return ",\"quorum_support\":{\"votes_count\":%d,\"total_votes\":%d,\"models_count\":%d,\"band\":\"%s\"}"
                                .formatted(votes, total, votes, band != null ? band : counted);
        }
    }
}
