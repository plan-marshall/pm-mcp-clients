/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jline.reader.History;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.operator.StartPrompt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The type {@code secret} of the link grammar and the types this client does not know (core,
 * {@code 02-link-grammar.adoc#secret-parameters}).
 *
 * <p>No failure text of this class carries the value: an assertion about it names what was expected
 * and never what was found.
 */
@EnableGeneratorController
@DisplayName("StateDialogue: a parameter of the type secret")
class StateDialogueSecretTest {

    /** What one dialogue left behind: the requests, the screen and the history of the line editor. */
    private record Trace(List<Map<String, Object>> bodies, String screen, List<String> history) {

        boolean shows(String value) {
            return screen.contains(value) || history.stream().anyMatch(line -> line.contains(value));
        }
    }

    private static final class RecordingSource implements StateDialogue.Source {

        private final StateDialogue.Frame form;
        private final List<Map<String, Object>> bodies = new ArrayList<>();

        RecordingSource(StateDialogue.Frame form) {
            this.form = form;
        }

        @Override
        public StateDialogue.Frame fetch() {
            return bodies.isEmpty() ? form
                                : new StateDialogue.Frame("onboard.completed", "completed", 7, 7, "This machine is ready",
                                Map.of(), List.of());
        }

        @Override
        public StateDialogue.Frame choose(String linkId) {
            return choose(linkId, Map.of());
        }

        @Override
        public StateDialogue.Frame choose(String linkId, Map<String, Object> values) {
            bodies.add(Map.copyOf(values));
            return fetch();
        }
    }

    /**
     * Runs one dialogue over a form whose link carries the parameters.
     *
     * @param locale the interface language
     * @param params the parameters of the link, as JSON members
     * @param typed  what the operator types; the first Enter takes the link
     * @return what the dialogue left behind, also when the operator left it or the input ended
     */
    private static Trace run(String locale, String params, String typed) throws IOException {
        return run(locale, params, true, typed);
    }

    /** As above; a link that is not preselected asks for every value behind its own key, {@code 1}. */
    private static Trace run(String locale, String params, boolean preselected, String typed) throws IOException {
        var source = new RecordingSource(StateDialogue.fromJson("""
                            {"state":"form.choose","operator":{"state":{"state_id":"form.choose","kind":"operator_wait"},
                              "facts":{"summary":"Form"},
                              "links":[{"id":"submit","rel":"submit","method":"POST","preselected":%s,
                                "params":{%s}}]}}
                            """.formatted(preselected, params), 7, false));
        var rendered = new ByteArrayOutputStream();
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var history = new ArrayList<String>();
        try (var terminal = new DumbTerminal(
                                 new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8)), rendered)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var dialogue = new StateDialogue(source, out, locale,
                                (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId));
            try {
                dialogue.run();
            } catch (StartPrompt.StartLeftException _) {
                // The input ended before a link was sent: what was sent and shown until then counts.
            }
            for (History.Entry entry : reader.getHistory()) {
                history.add(entry.line());
            }
        }
        return new Trace(source.bodies, writer + rendered.toString(StandardCharsets.UTF_8), history);
    }

    @ParameterizedTest(name = "value: {0}")
    @ValueSource(strings = {"secret[8..99999999999]", "secret[8..200]", "secret", "secret[8..200]?"})
    @DisplayName("is sent in the request and stands neither on the screen nor in the history")
    void secretIsSentAndNeverShown(String type) throws Exception {
        var secret = Generators.letterStrings(8, 40).next();

        var trace = run("en", "\"value\":\"" + type + "\"", "\n" + secret + "\n");

        assertAll(
                            () -> assertEquals(1, trace.bodies().size(), "one request"),
                            () -> assertTrue(trace.bodies().stream().anyMatch(body -> secret.equals(body.get("value"))),
                                                "the request carries the value"),
                            () -> assertFalse(trace.shows(secret), "the value is neither on the screen nor in the history"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "en|passphrase (not shown while you type): \u203a",
                        "de|passphrase (wird beim Tippen nicht angezeigt): \u203a"})
    @DisplayName("is asked with the name of its field, so that two secrets are told apart")
    void thePromptNamesTheField(String locale, String prompt) throws Exception {
        var secret = Generators.letterStrings(8, 40).next();

        var trace = run(locale, "\"passphrase\":\"secret\"", "\n" + secret + "\n");

        assertTrue(trace.shows(prompt), "the prompt names the field");
    }

    @Test
    @DisplayName("is asked again when nothing was typed, and is then sent")
    void anEmptySecretIsAskedAgain() throws Exception {
        var secret = Generators.letterStrings(8, 40).next();

        var trace = run("en", "\"value\":\"secret\"", "\n\n" + secret + "\n");

        assertAll(
                            () -> assertTrue(trace.shows("Type the value; an empty one is not sent."), "the client says why it asks again"),
                            () -> assertEquals(1, trace.bodies().size(), "one request"),
                            () -> assertTrue(trace.bodies().stream().anyMatch(body -> secret.equals(body.get("value"))),
                                                "the request carries the value"));
    }

    @Test
    @DisplayName("is left out of the request when it is optional and nothing was typed")
    void anOptionalSecretIsLeftOut() throws Exception {
        var trace = run("en", "\"value\":\"secret[8..200]?\"", "\n\n");

        assertAll(
                            () -> assertEquals(1, trace.bodies().size(), "one request"),
                            () -> assertFalse(trace.bodies().getFirst().containsKey("value"), "the request has no such field"));
    }

    @ParameterizedTest(name = "{0}: {1} characters")
    @CsvSource(delimiter = '|', value = {
                        "en|7|The value needs 8 to 20 characters. It was not sent.",
                        "de|7|Der Wert braucht 8 bis 20 Zeichen. Er wurde nicht gesendet.",
                        "en|21|The value needs 8 to 20 characters. It was not sent."})
    @DisplayName("outside its length range is refused without being shown, and asked again")
    void lengthIsRefusedWithoutShowingIt(String locale, int length, String refusal) throws Exception {
        var refused = Generators.letterStrings(length, length).next();
        var accepted = Generators.letterStrings(8, 20).next();

        var trace = run(locale, "\"value\":\"secret[8..20]\"", "\n" + refused + "\n" + accepted + "\n");

        assertAll(
                            () -> assertTrue(trace.screen().contains(refusal), "the refusal names the range"),
                            () -> assertFalse(trace.shows(refused), "the refused value is not shown"),
                            () -> assertEquals(1, trace.bodies().size(), "one request"),
                            () -> assertTrue(trace.bodies().stream().anyMatch(body -> accepted.equals(body.get("value"))),
                                                "the request carries the second value"));
    }

    @Test
    @DisplayName("counts a character outside the basic plane once, as the runtime does")
    void lengthCountsCodePoints() throws Exception {
        var secret = Generators.letterStrings(6, 6).next() + "\uD83D\uDD11";

        var trace = run("en", "\"value\":\"secret[8..20]\"", "\n" + secret + "\n");

        assertAll(
                            () -> assertTrue(trace.bodies().isEmpty(), "seven characters are too few"),
                            () -> assertTrue(trace.screen().contains("The value needs 8 to 20 characters."),
                                                "the refusal names the range"));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', value = {
                        "en|bytes|value cannot be entered here: this version does not know its type. Nothing was sent.",
                        "de|bytes|value kann hier nicht eingegeben werden: Diese Version kennt den Typ nicht. Es wurde nichts gesendet.",
                        "en|list<secret>|value cannot be entered here: this version does not know its type. Nothing was sent.",
                        "en|list<secret[8..200]>|value cannot be entered here: this version does not know its type. Nothing was sent.",
                        "en|secret[8..]|value cannot be entered here: this version does not know its type. Nothing was sent.",
                        "en|secret[9..8]|value cannot be entered here: this version does not know its type. Nothing was sent.",
                        "en|secrets|value cannot be entered here: this version does not know its type. Nothing was sent.",
                        "en|enum[]|value cannot be entered here: this version does not know its type. Nothing was sent.",
                        "en|list<list<text>>|value cannot be entered here: this version does not know its type. Nothing was sent."})
    @DisplayName("of a type the client does not know refuses the link before any of its values is asked")
    void unknownTypeRefusesTheLink(String locale, String type, String refusal) throws Exception {
        var typed = Generators.letterStrings(8, 20).next();

        var trace = run(locale, "\"name\":\"text\",\"value\":\"" + type + "\"",
                            "\n" + typed + "\n" + typed + "\n");

        assertAll(
                            () -> assertTrue(trace.bodies().isEmpty(), "nothing is sent"),
                            () -> assertTrue(trace.screen().contains(refusal), "the refusal names the field"),
                            () -> assertFalse(trace.screen().contains("Name:"), "no value of the link is asked"));
    }

    @ParameterizedTest(name = "values: {0}")
    @ValueSource(strings = {"a||b", "a|", "|a"})
    @DisplayName("an enum with an empty value refuses the link")
    void enumWithAnEmptyValueRefusesTheLink(String values) throws Exception {
        var trace = run("en", "\"value\":\"enum[" + values + "]\"", "\n");

        assertAll(
                            () -> assertTrue(trace.bodies().isEmpty(), "nothing is sent"),
                            () -> assertTrue(trace.screen().contains("value cannot be entered here"), trace.screen()));
    }

    @Test
    @DisplayName("an enum of very many values that is malformed at its end is refused, and does not end the client")
    void aVeryLongMalformedEnumIsRefused() throws Exception {
        var value = Generators.letterStrings(1, 3).next();

        var trace = run("en", "\"value\":\"enum[" + (value + "|").repeat(20_000) + "]\"", "\n");

        assertAll(
                            () -> assertTrue(trace.bodies().isEmpty(), "nothing is sent"),
                            () -> assertTrue(trace.screen().contains("value cannot be entered here"), "the link is refused"));
    }

    @Test
    @DisplayName("a parameter that names no type at all refuses the link too")
    void parameterWithoutATypeRefusesTheLink() throws Exception {
        var trace = run("en", "\"value\":{\"type\":\"text\"}", "\n");

        assertAll(
                            () -> assertTrue(trace.bodies().isEmpty(), "nothing is sent"),
                            () -> assertTrue(trace.screen().contains("value cannot be entered here"), trace.screen()));
    }

    @Test
    @DisplayName("is not repeated where the next question refuses what was typed")
    void refusedInputAfterASecretIsNotRepeated() throws Exception {
        var secret = Generators.letterStrings(8, 40).next();
        var pastedAgain = Generators.letterStrings(8, 40).next();

        var trace = run("en", "\"value\":\"secret\",\"mode\":\"enum[fast|slow]\"", false, "1\n" + secret + "\n" + pastedAgain + "\n1\n");

        assertAll(
                            () -> assertFalse(trace.shows(pastedAgain + " is not offered"), "the refusal repeats the input"),
                            () -> assertTrue(trace.shows("That is not offered here: "), "the refusal says what is offered"),
                            () -> assertEquals(1, trace.bodies().size(), "one request"));
    }
}
