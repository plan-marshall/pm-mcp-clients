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
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import org.jline.terminal.Size;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The decision prompt of the terminal assessment of December 2026 (TE-155, TE-156, TE-157, TE-159,
 * TE-187, TE-189): wrapped between its keys, {@code ?r} named where the recommendation is hidden,
 * none fits offered only where a role can ask anew or a quorum can vote again, the earlier answer on
 * {@code Enter} after back, an input that is not offered answered with the keys that are, and the
 * dialogue's own keys never taken as a waiver's reason.
 */
@DisplayName("the decision prompt names its keys, wraps between them and keeps what was answered")
@EnableGeneratorController
class AnswerDecisionPromptTest {

    private static final int COLUMNS = 80;
    /** What follows the label {@code Enter} answers with in the prompt. */
    private static final String ENTER_ANSWERS = "? [Enter]";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private StringWriter terminalText;
    private final List<String> acts = new CopyOnWriteArrayList<>();
    /** The first option of the two-part decision's first part, the one its role recommends. */
    private String recommendedLabel;
    /** The second option of that part, the one the tests answer with before they go back. */
    private String answeredLabel;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        terminalText = new StringWriter();
        // Upper against lower case: neither label can stand inside the other, whatever is generated.
        recommendedLabel = letters(6).toUpperCase(Locale.ROOT);
        answeredLabel = letters(10).toLowerCase(Locale.ROOT);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    @Nested
    @DisplayName("TE-187: the prompt is wrapped between keys")
    class Wrapped {

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | w) in my own words | m) add a note | x) none fits | l) later",
                            "de | w) in eigenen Worten | n) Notiz hinzufügen | x) nichts passt | s) später"})
        @DisplayName("at 80 columns no row is longer than the terminal and no key is broken")
        void wrappedBetweenKeysAtEighty(String locale, String ownWords, String note, String noneFits,
                            String later) throws Exception {
            serve("Q-007", asked("Q-007", "reversible", true));

            var code = run(locale, "1\n", "answer", "Q-007");

            var rows = terminalText.toString().lines().toList();
            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(rows.stream().allMatch(row -> row.codePointCount(0, row.length()) <= COLUMNS),
                                                    terminalText.toString()),
                                () -> assertTrue(rows.stream().anyMatch(row -> row.contains(ownWords)), terminalText.toString()),
                                () -> assertTrue(rows.stream().anyMatch(row -> row.contains(note)), terminalText.toString()),
                                () -> assertTrue(rows.stream().anyMatch(row -> row.contains(noneFits)), terminalText.toString()),
                                () -> assertTrue(rows.stream().anyMatch(row -> row.contains(later)), terminalText.toString()),
                                () -> assertTrue(rows.stream().noneMatch(row -> "›".equals(row.strip())),
                                                    terminalText.toString()));
        }
    }

    @Nested
    @DisplayName("TE-155: a hidden recommendation names its key")
    class HiddenRecommendation {

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | The recommendation is one step away, so that you weigh the options first: ?r | ?r) recommendation",
                            "de | Die Empfehlung ist einen Schritt entfernt, damit du zuerst die Optionen abwägst: ?r | ?r) Empfehlung"})
        @DisplayName("the line below the options and the prompt both name ?r")
        void recommendationKeyNamed(String locale, String line, String key) throws Exception {
            serve("Q-009", asked("Q-009", "irreversible", false));

            var code = run(locale, "?r\n" + leaveKey(locale) + "\n", "answer", "Q-009");

            assertAll(
                                () -> assertEquals(3, code, err.toString()),
                                () -> assertTrue(out.toString().contains(line), out.toString()),
                                () -> assertTrue(terminalText.toString().contains(key), terminalText.toString()),
                                () -> assertTrue(acts.isEmpty(), acts.toString()));
        }

        @Test
        @DisplayName("a decision whose recommendation is shown offers no ?r in its prompt")
        void shownRecommendationOffersNoKey() throws Exception {
            serve("Q-007", asked("Q-007", "reversible", false));

            run("en", "q\n", "answer", "Q-007");

            assertAll(
                                () -> assertTrue(terminalText.toString().contains("l) later"), terminalText.toString()),
                                () -> assertFalse(terminalText.toString().contains("?r)"), terminalText.toString()));
        }
    }

    @Nested
    @DisplayName("TE-156: none fits is offered only where someone can think again")
    class NoneFits {

        @Test
        @DisplayName("a setup question the workflow raised itself shows no x, and x is not offered")
        void setupDecisionOffersNoNoneFits() throws Exception {
            var project = letters(5);
            var question = letters(14);
            serve("Q-030", """
                                {"id": "Q-030", "title": "%s", "subject": "setup of %s", "scope": "project_setup",
                                 "blocks": "setup", "reversibility": "reversible", "project": "%s",
                                 "parts": [{"part_id": "1", "question": "%s",
                                   "options": [{"key": "1", "label": "%s"}, {"key": "2", "label": "%s"}]}]}
                                """.formatted(question, project, project, question, letters(14), letters(5)));

            var code = run("en", "x\nq\n", "answer", "Q-030");

            assertAll(
                                () -> assertEquals(3, code, err.toString()),
                                () -> assertFalse(terminalText.toString().contains("x) none fits"), terminalText.toString()),
                                () -> assertTrue(out.toString().contains("x is not offered here: 1-2, h, l, ?, q"),
                                                    out.toString()),
                                () -> assertTrue(acts.isEmpty(), acts.toString()));
        }

        @Test
        @DisplayName("a decision escalated with no quorum declared and no asking role shows no x")
        void escalatedWithoutQuorumOffersNoNoneFits() throws Exception {
            var plan = letters(9);
            var question = letters(8);
            serve("Q-031", """
                                {"id": "Q-031", "title": "%s", "subject": "plan %s", "scope": "plan",
                                 "blocks": "plan", "reversibility": "reversible", "plan": "%s",
                                 "parts": [{"part_id": "1", "question": "%s",
                                   "options": [{"key": "1", "label": "%s"}, {"key": "2", "label": "%s"}]}]}
                                """.formatted(question, plan, plan, question, letters(3), letters(2)));

            run("en", "q\n", "answer", "Q-031");

            assertAll(
                                () -> assertTrue(terminalText.toString().contains("l) later"), terminalText.toString()),
                                () -> assertFalse(terminalText.toString().contains("x) none fits"),
                                                    terminalText.toString()));
        }

        @Test
        @DisplayName("a declared quorum that can vote again offers x without an asking role")
        void declaredQuorumOffersNoneFits() throws Exception {
            var plan = letters(9);
            var question = letters(8);
            serve("Q-032", """
                                {"id": "Q-032", "title": "%s", "subject": "plan %s", "scope": "plan",
                                 "blocks": "plan", "reversibility": "reversible", "plan": "%s",
                                 "parts": [{"part_id": "1", "question": "%s",
                                   "options": [{"key": "1", "label": "%s",
                                     "quorum_support": {"band": "clear_majority", "votes_count": 2, "total_votes": 3,
                                       "models_count": 2}},
                                    {"key": "2", "label": "%s"}]}]}
                                """.formatted(question, plan, plan, question, letters(3), letters(2)));

            var code = run("en", "x\n\n", "answer", "Q-032");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(terminalText.toString().contains("x) none fits"), terminalText.toString()),
                                () -> assertEquals(1, acts.size(), acts.toString()),
                                () -> assertTrue(acts.get(0).startsWith("/api/v1/plans/fix-relay/decisions/Q-032/withdraw"), acts.toString()));
        }
    }

    @Nested
    @DisplayName("TE-157: after back, Enter keeps the earlier answer and the list marks it")
    class AfterBack {

        @Test
        @DisplayName("the prompt names the earlier answer on Enter and the option list marks it")
        void earlierAnswerNamedAndMarked() throws Exception {
            serve("Q-021", twoParts("reversible"));

            var code = run("en", "2\nb\n\n1\n\n", "answer", "Q-021");

            var marked = out.toString().lines().filter(line -> line.contains("2) " + answeredLabel)).toList();
            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(terminalText.toString().contains(answeredLabel + ENTER_ANSWERS),
                                                    terminalText.toString()),
                                () -> assertEquals(2, marked.size(), out.toString()),
                                () -> assertFalse(marked.get(0).contains("✎"), out.toString()),
                                () -> assertTrue(marked.get(1).contains("✎"), out.toString()),
                                () -> assertEquals("2", answers().get("1"), acts.toString()),
                                () -> assertEquals("1", answers().get("2"), acts.toString()));
        }

        @Test
        @DisplayName("an irreversible decision keeps its recommendation hidden after back")
        void irreversibleKeepsRecommendationHidden() throws Exception {
            serve("Q-021", twoParts("irreversible"));

            var code = run("en", "2\nb\n\n1\n\n", "answer", "Q-021");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(terminalText.toString().contains(answeredLabel + ENTER_ANSWERS),
                                                    terminalText.toString()),
                                () -> assertFalse(terminalText.toString().contains(recommendedLabel + ENTER_ANSWERS), terminalText.toString()),
                                () -> assertFalse(out.toString().contains("←"), out.toString()),
                                () -> assertFalse(out.toString().contains("Recommended by"), out.toString()),
                                () -> assertEquals("2", answers().get("1"), acts.toString()));
        }
    }

    @Nested
    @DisplayName("TE-189: an input that is not offered is answered with the keys that are")
    class NotOffered {

        @ParameterizedTest(name = "{0}: {1}")
        @CsvSource(delimiter = '|', value = {
                            "en | zz | zz is not offered here: Enter, 1-2, w, m, h, x, l, ?, q",
                            "de | h  | h wird hier nicht angeboten: Enter, 1-2, w, n, t, x, s, ?, v"})
        @DisplayName("the line names the input and every key of the prompt")
        void namesInputAndKeys(String locale, String input, String expected) throws Exception {
            serve("Q-007", asked("Q-007", "reversible", true));

            var code = run(locale, input + "\n" + leaveKey(locale) + "\n", "answer", "Q-007");

            assertAll(
                                () -> assertEquals(3, code, err.toString()),
                                () -> assertTrue(out.toString().contains(expected), out.toString()),
                                () -> assertFalse(out.toString().contains("Please choose a valid option"), out.toString()),
                                () -> assertFalse(out.toString().contains("Bitte wähle eine gültige Option"), out.toString()),
                                () -> assertTrue(acts.isEmpty(), acts.toString()));
        }

        @Test
        @DisplayName("Enter where nothing is preselected says that Enter does nothing here")
        void enterWithoutDefault() throws Exception {
            serve("Q-009", asked("Q-009", "irreversible", false));

            run("en", "\nq\n", "answer", "Q-009");

            assertTrue(out.toString().contains("Enter does nothing here; type one of the keys."), out.toString());
        }
    }

    @Nested
    @DisplayName("CR2-137: every confirmation of a decision names the way out and takes it")
    class ConfirmationNamesLeave {

        @ParameterizedTest(name = "{0}: {1} at {3}")
        @CsvSource(delimiter = '|', value = {
                            "en | Q-009 | irreversible | 2    | b) back   q) leave   ?      | zz is not offered here: Enter, b, q, ?",
                            "de | Q-009 | irreversible | 2    | z) zurück   v) verlassen   ? | zz wird hier nicht angeboten: Enter, z, v, ?",
                            "en | Q-007 | reversible   | x    | b) back   q) leave   ?      | zz is not offered here: Enter, b, q, ?",
                            "de | Q-007 | reversible   | x    | z) zurück   v) verlassen   ? | zz wird hier nicht angeboten: Enter, z, v, ?"})
        @DisplayName("a confirmation shows leave and ?, and leaving sends nothing")
        void confirmationNamesLeave(String locale, String id, String reversibility, String choice, String keys,
                            String refused) throws Exception {
            serve(id, asked(id, reversibility, true));

            // The Enter behind the leave key would decide, had the key not left: the end of the input ends with 3 too.
            var code = run(locale, choice + "\nzz\n?\n" + leaveKey(locale) + "\n\n", "answer", id);

            assertAll(
                                () -> assertEquals(3, code, err.toString()),
                                () -> assertTrue(unwrapped(terminalText.toString()).contains(keys), terminalText.toString()),
                                () -> assertTrue(out.toString().contains(refused), out.toString()),
                                () -> assertFalse(out.toString().contains("? is not offered"), out.toString()),
                                () -> assertFalse(out.toString().contains("? wird hier nicht"), out.toString()),
                                () -> assertTrue(acts.isEmpty(), acts.toString()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en | 1-2) change a part   q) leave   ?",
                            "de | 1-2) ändere einen Teil   v) verlassen   ?"})
        @DisplayName("the confirmation of several parts shows leave")
        void partsNameLeave(String locale, String keys) throws Exception {
            serve("Q-021", twoParts("reversible"));

            // As above: the Enter behind the leave key would decide, had the key not left.
            var code = run(locale, "2\n1\n" + leaveKey(locale) + "\n\n", "answer", "Q-021");

            assertAll(
                                () -> assertEquals(3, code, err.toString()),
                                () -> assertTrue(unwrapped(terminalText.toString()).contains(keys), terminalText.toString()),
                                () -> assertTrue(acts.isEmpty(), acts.toString()));
        }

        /** The prompt as one line: a narrow terminal breaks it between its keys. */
        private static String unwrapped(String shown) {
            return String.join("   ", shown.lines().map(String::strip).filter(row -> !row.isEmpty()).toList());
        }
    }

    @Nested
    @DisplayName("CR2-137: a line of the operator's own names leave and ?, and takes neither as its text")
    class FieldNamesLeave {

        @ParameterizedTest(name = "{0}: {1}")
        @CsvSource(delimiter = '|', value = {
                            "en | w | Your answer (Enter sends it)   q) leave   ?",
                            "de | w | Deine Antwort (Enter sendet sie)   v) verlassen   ?",
                            "en | m | Your note   q) leave   ?",
                            "de | n | Deine Notiz   v) verlassen   ?"})
        @DisplayName("? explains and asks again, the leave key ends the decision and sends nothing")
        void fieldNamesLeave(String locale, String key, String prompt) throws Exception {
            serve("Q-007", asked("Q-007", "reversible", true));

            var code = run(locale, key + "\n?\n" + leaveKey(locale) + "\n", "answer", "Q-007");

            assertAll(
                                () -> assertEquals(3, code, err.toString()),
                                () -> assertEquals(2, terminalText.toString().split(Pattern.quote(prompt), -1).length - 1,
                                                    terminalText.toString()),
                                () -> assertTrue(out.toString().contains(MessageCatalogue.format(locale,
                                                    "operator.dialogue.field_explain", Map.of())), out.toString()),
                                () -> assertTrue(acts.isEmpty(), acts.toString()));
        }
    }

    @Nested
    @DisplayName("TE-159: the waiver's reason prompt keeps the dialogue's own keys")
    class WaiverReason {

        private String reason;

        @BeforeEach
        void serveWaiver() throws IOException {
            reason = Generators.letterStrings(8, 24).next();
            var plan = letters(11);
            serve("WR-7", """
                                {"id": "WR-7", "is_waiver": true, "subject": "plan %s", "plan": "%s",
                                 "waiver_gate": "coverage:pm-api", "waiver_reason": "%s"}
                                """.formatted(plan, plan, letters(17)));
        }

        @ParameterizedTest(name = "{0}: {1} then {2}")
        @CsvSource({"en, y, q, Left WR-7. Nothing was sent.", "en, d, q, Left WR-7. Nothing was sent.",
                            "de, w, v, Verlassen: WR-7. Es wurde nichts gesendet.",
                            "de, a, v, Verlassen: WR-7. Es wurde nichts gesendet."})
        @DisplayName("the leave key at the reason leaves and sends nothing")
        void leaveKeyIsNoReason(String locale, String act, String leave, String expected) {
            var code = run(locale, act + "\n" + leave + "\n", "answer", "WR-7");

            assertAll(
                                () -> assertEquals(3, code, err.toString()),
                                () -> assertTrue(out.toString().contains(expected), out.toString()),
                                () -> assertTrue(acts.isEmpty(), acts.toString()));
        }

        @ParameterizedTest(name = "{0}: {1} then {2}")
        @CsvSource({"en, y, b, l, WR-7 stays open", "de, a, z, s, WR-7 bleibt offen"})
        @DisplayName("the back key at the reason returns to the waiver's prompt and sends nothing")
        void backKeyIsNoReason(String locale, String act, String back, String later, String expected) {
            var code = run(locale, act + "\n" + back + "\n" + later + "\n", "answer", "WR-7");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains(expected), out.toString()),
                                () -> assertTrue(acts.isEmpty(), acts.toString()));
        }

        @Test
        @DisplayName("CR2-130: ? at the reason explains it, asks again, and is never the reason")
        void explainIsNoReason() {
            var code = run("en", "y\n?\nq\n", "answer", "WR-7");

            assertAll(
                                () -> assertEquals(3, code, err.toString()),
                                () -> assertTrue(out.toString().contains("Type why; the reason is recorded with your answer."), out.toString()),
                                () -> assertTrue(acts.isEmpty(), acts.toString()));
        }

        @Test
        @DisplayName("nothing is sent until a real reason is typed, and the prompt names back and leave")
        void realReasonIsSent() {
            var code = run("en", "y\n\nb\ny\n" + reason + "\n", "answer", "WR-7");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(terminalText.toString().contains("Reason (required)   b) back   q) leave   ?"),
                                                    terminalText.toString()),
                                () -> assertTrue(out.toString().contains("A reason is required."), out.toString()),
                                () -> assertEquals(1, acts.size(), acts.toString()),
                                () -> assertEquals("waive", body(0).get("action"), acts.toString()),
                                () -> assertEquals(reason, body(0).get("reason"), acts.toString()));
        }
    }

    private static String leaveKey(String locale) {
        return "de".equals(locale) ? "v" : "q";
    }

    @Test
    @DisplayName("a percent sign in the recommended answer stands in the prompt as it was written")
    void percentIsNoPattern() throws Exception {
        var option = letters(6) + " 100%done";
        serve("Q-041", """
                            {"id": "Q-041", "title": "%s", "subject": "plan fix-relay", "scope": "plan", "plan": "fix-relay",
                             "blocks": "plan", "reversibility": "reversible",
                             "parts": [{"part_id": "1", "question": "%s", "recommendation": "1",
                               "recommending_role": "implement", "recommendation_rationale": "%s",
                               "options": [{"key": "1", "label": "%s"}, {"key": "2", "label": "%s"}]}]}
                            """.formatted(letters(8), letters(8), letters(9), option, letters(5)));

        run("en", "q\n", "answer", "Q-041");

        assertTrue(terminalText.toString().contains(option + "? [Enter]"), terminalText.toString());
    }

    private void serve(String id, String envelope) throws IOException {
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            var decision = "/api/v1/plans/fix-relay/decisions/" + id;
            if (decision.equals(target) && "GET".equals(request.method())) {
                response.json(200, envelope);
            } else if (target.startsWith(decision + "/") && "POST".equals(request.method())) {
                acts.add(target + " " + request.bodyText());
                response.json(200, "{\"ok\":true}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/" + id));
    }

    private Map<String, Object> body(int index) {
        var act = acts.get(index);
        try {
            var body = JsonTree.asObject(JsonTree.parse(act.substring(act.indexOf(' ') + 1)));
            assertNotNull(body, act);
            return body;
        } catch (IOException e) {
            throw new UncheckedIOException(act, e);
        }
    }

    private Map<String, Object> answers() {
        assertEquals(1, acts.size(), acts.toString());
        var parts = JsonTree.asObject(body(0).get("part_answers"));
        assertNotNull(parts, acts.toString());
        return parts;
    }

    /** A decision a role asked, with a recommendation, own words and, where asked for, a note. */
    private static String asked(String id, String reversibility, boolean note) {
        var plan = letters(9);
        // Every text is as long as the design's example, so the prompt wraps at 80 columns as it does there.
        return """
                            {"id": "%s", "title": "%s", "subject": "plan %s", "scope": "plan",
                             "asking_role": "implement", "blocks": "plan", "reversibility": "%s", "plan": "%s",
                             "parts": [{"part_id": "1", "question": "%s", "recommendation": "1",
                               "recommending_role": "implement", "recommendation_rationale": "%s",
                               "allow_own_words": true, "allow_note": %s,
                               "options": [{"key": "1", "label": "%s"},
                                           {"key": "2", "label": "%s"}]}]}
                            """.formatted(id, letters(15), plan, reversibility, plan, letters(15), letters(20), note,
                            letters(16), letters(26));
    }

    /** A decision of two parts; the first recommends {@link #recommendedLabel} beside {@link #answeredLabel}. */
    private String twoParts(String reversibility) {
        var plan = letters(10);
        return """
                            {"id": "Q-021", "title": "%s", "subject": "plan %s", "scope": "plan",
                             "asking_role": "outline", "blocks": "plan", "reversibility": "%s", "plan": "%s",
                             "parts": [
                               {"part_id": "1", "question": "%s", "recommendation": "1", "recommending_role": "outline",
                                "recommendation_rationale": "%s",
                                "options": [{"key": "1", "label": "%s"}, {"key": "2", "label": "%s"}]},
                               {"part_id": "2", "question": "%s",
                                "options": [{"key": "1", "label": "%s"}, {"key": "2", "label": "%s"}]}
                             ]}
                            """.formatted(lower(5), plan, reversibility, plan, lower(6), lower(17), recommendedLabel,
                            answeredLabel, lower(4), lower(8), lower(9));
    }

    /** Letters of exactly this length: a fixture text as wide as the one it stands for. */
    private static String letters(int length) {
        return Generators.letterStrings(length, length).next();
    }

    private static String lower(int length) {
        return letters(length).toLowerCase(Locale.ROOT);
    }

    private int run(String locale, String input, String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de".equals(locale) ? "de_DE.UTF-8" : "en_US.UTF-8");
        var terminalBytes = new ByteArrayOutputStream();
        var inStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                            () -> {
                                var terminal = new DumbTerminal(inStream, terminalBytes);
                                terminal.setSize(Size.of(COLUMNS, 24));
                                return terminal;
                            }, null);
        var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        terminalText.write(terminalBytes.toString(StandardCharsets.UTF_8));
        return code;
    }
}
