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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.StartPrompt;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@EnableGeneratorController
@DisplayName("StateDialogue safety: secrets, consents and the working wait")
class DialogueSafetyTest {

    @TempDir
    Path tempDir;

    private static final class RecordingSource implements StateDialogue.Source {
        private final List<StateDialogue.Frame> frames;
        final List<String> sent = new ArrayList<>();
        final List<Map<String, Object>> bodies = new ArrayList<>();
        private int index;

        RecordingSource(StateDialogue.Frame... frames) {
            this.frames = List.of(frames);
        }

        @Override
        public StateDialogue.Frame fetch() {
            return frames.get(Math.min(index, frames.size() - 1));
        }

        @Override
        public StateDialogue.Frame choose(String linkId) {
            sent.add(linkId);
            bodies.add(new LinkedHashMap<>());
            index++;
            return fetch();
        }

        @Override
        public StateDialogue.Frame choose(String linkId, Map<String, Object> values) {
            sent.add(linkId);
            bodies.add(new LinkedHashMap<>(values));
            index++;
            return fetch();
        }
    }

    private static StateDialogue.Frame completed() {
        return new StateDialogue.Frame("onboard.completed", "completed", 7, 7, "This machine is ready",
                            Map.of(), List.of());
    }

    @ParameterizedTest(name = "a {0} of type {1} is read without echo")
    @CsvSource(delimiter = '|', value = {"credential|text", "api_key|text", "pat|text", "passphrase|text",
                        "tokens|list<text>"})
    @DisplayName("a secret field is never read through the echoing line reader")
    void secretFieldNamesAreReadWithoutEcho(String name, String type) throws Exception {
        var summary = Generators.letterStrings(4, 20).next();
        var frame = StateDialogue.fromJson("""
                            {"state":"form.choose","operator":{"state":{"state_id":"form.choose","kind":"operator_wait"},
                              "facts":{"summary":"%s"},
                              "links":[{"id":"submit","rel":"submit","method":"POST","preselected":true,
                                "params":{"%s":"%s"}}]}}
                            """.formatted(summary, name, type), 7, false);
        var source = new RecordingSource(frame, completed());
        var rendered = new ByteArrayOutputStream();
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        try (var terminal = new DumbTerminal(
                                 new ByteArrayInputStream("\ns3cret\n".getBytes(StandardCharsets.UTF_8)), rendered)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var dialogue = new StateDialogue(source, out, "en",
                                (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId));

            dialogue.run();

            var terminalText = rendered.toString(StandardCharsets.UTF_8);
            var value = source.bodies.getFirst().get(name);
            assertAll(
                                () -> assertTrue(type.startsWith("list") ? value instanceof List : value instanceof String,
                                                    String.valueOf(value)),
                                () -> assertTrue(String.valueOf(value).contains("s3cret"), String.valueOf(value)),
                                () -> assertFalse(writer.toString().contains("s3cret"), writer.toString()),
                                () -> assertFalse(terminalText.contains("s3cret"), terminalText));
        }
    }

    @ParameterizedTest(name = "a {0} of type {1} is read with the echo")
    @CsvSource(delimiter = '|', value = {"name|text", "path|text[1..40]", "patch|text", "pattern|text"})
    @DisplayName("the exception: a field whose type and name say no secret goes through the echoing line reader")
    void fieldThatIsNoSecretIsReadWithTheEcho(String name, String type) throws Exception {
        var summary = Generators.letterStrings(4, 20).next();
        var frame = StateDialogue.fromJson("""
                            {"state":"form.choose","operator":{"state":{"state_id":"form.choose","kind":"operator_wait"},
                              "facts":{"summary":"%s"},
                              "links":[{"id":"submit","rel":"submit","method":"POST","preselected":true,
                                "params":{"%s":"%s"}}]}}
                            """.formatted(summary, name, type), 7, false);
        var source = new RecordingSource(frame, completed());
        var typed = Generators.letterStrings(8, 20).next();
        var out = new PrintWriter(new StringWriter(), true);
        try (var terminal = new DumbTerminal(
                                 new ByteArrayInputStream(("\n" + typed + "\n").getBytes(StandardCharsets.UTF_8)),
                                 new ByteArrayOutputStream())) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();

            new StateDialogue(source, out, "en", (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId)).run();

            var history = new ArrayList<String>();
            reader.getHistory().forEach(entry -> history.add(entry.line()));
            assertAll(
                                () -> assertEquals(typed, source.bodies.getFirst().get(name)),
                                () -> assertTrue(history.contains(typed), "read by the line editor: " + history));
        }
    }

    @Test
    @DisplayName("a state with yes and no links and no kind is asked as a consent with the no default")
    void consentWithoutKindNeverGrantsOnEnter() throws Exception {
        var consent = new StateDialogue.Frame("provider.confirm", "operator_wait", 6, 7, "Confirm this action?",
                            Map.of("summary", "Confirm this action?"),
                            List.of(new StateDialogue.Link("yes", "next", true),
                                                new StateDialogue.Link("no", "alt", false)));
        var source = new RecordingSource(consent, completed());
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var reader = new BufferedReader(new StringReader("\nn\n"));
        var dialogue = new StateDialogue(source, out, "en",
                            stateId -> new ChoicePrompt(reader, out, "en", stateId));

        dialogue.run();

        assertAll(
                            () -> assertEquals(List.of("no"), source.sent),
                            () -> assertTrue(writer.toString().contains("Type y or n."), writer.toString()));
    }

    @Test
    @DisplayName("guard: a state with a kind and only a yes link is asked as a consent, never taken on Enter")
    void kindBearingYesOnlyConsentNeverGrantsOnEnter() throws Exception {
        var consent = new StateDialogue.Frame("settings.verify-providers", "operator_wait", 6, 7,
                            "Check the providers", Map.of("kind", "verify_providers"),
                            List.of(new StateDialogue.Link("yes", "next", true)));
        var source = new RecordingSource(consent, completed());
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var reader = new BufferedReader(new StringReader("\ny\n"));
        var dialogue = new StateDialogue(source, out, "en",
                            stateId -> new ChoicePrompt(reader, out, "en", stateId));

        dialogue.run();

        assertAll(
                            () -> assertEquals(List.of("yes"), source.sent),
                            () -> assertTrue(writer.toString().contains("Type y or n."), writer.toString()));
    }

    @Test
    @DisplayName("CC-040: the working wait goes on under --no-input, without opening a JLine terminal")
    void noInputWorkingWaitGoesOnWithoutTerminal() throws Exception {
        var working = new StateDialogue.Frame("harness.probe", "working", 2, 7,
                            "Checking 2 harnesses", Map.of(), List.of());
        var source = new SlowWorkingSource(3, working, completed());
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var context = new OperatorContext(Map.of(), tempDir, true,
                            new ClientEnvironment("en", false, List.of(), Map.of()),
                            () -> {
                                throw new IOException("no JLine terminal under --no-input");
                            }, null);
        var dialogue = new StateDialogue(source, out, "en",
                            stateId -> new ChoicePrompt(new StartPrompt(context, out, out, "en", true), stateId));

        var last = dialogue.run();

        assertEquals(completed().stateId(), last.stateId());
    }

    @Test
    @DisplayName("the working wait is left as with q when the terminal's reader is at the end of input")
    void closedStdinEndsTheWorkingWait() throws Exception {
        var working = new StateDialogue.Frame("harness.probe", "working", 2, 7,
                            "Checking 2 harnesses", Map.of(), List.of());
        var source = new SlowWorkingSource(3, working, completed());
        var screen = new StringWriter();
        var out = new PrintWriter(screen, true);
        try (var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream())) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var prompt = new ChoicePrompt(reader, out, "en", "harness.probe");
            var dialogue = new StateDialogue(source, out, "en", (loc, stateId) -> prompt);

            assertThrows(StartPrompt.StartLeftException.class, dialogue::run);

            assertAll(
                                () -> assertTrue(screen.toString().contains("Left "), screen.toString()),
                                () -> assertEquals(ChoicePrompt.CancelState.INPUT_CLOSED, prompt.cancelState()));
        }
    }

    @Test
    @DisplayName("CC-134: a state that waits for the operator and offers no link says so, and the dialogue ends")
    void linklessNonWorkingStateExits() {
        var stuck = new StateDialogue.Frame("harness.probe", "operator_wait", 2, 7,
                            "Stuck", Map.of(), List.of());
        var source = new SlowWorkingSource(3, stuck, completed());
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var dialogue = new StateDialogue(source, out, "en",
                            stateId -> new ChoicePrompt(new BufferedReader(new StringReader("\n")), out, "en", stateId));

        var left = assertThrows(StartPrompt.StartLeftException.class, dialogue::run);

        assertAll(
                            () -> assertEquals(3, left.exitCode()),
                            () -> assertTrue(writer.toString().contains("Nothing can be answered here"), writer.toString()));
    }

    @Test
    @DisplayName("the working wait polls with a growing backoff")
    void workingWaitPollsWithBackoff() throws Exception {
        var working = new StateDialogue.Frame("harness.probe", "working", 2, 7,
                            "Checking 2 harnesses", Map.of(), List.of());
        var source = new SlowWorkingSource(6, working, completed());
        var delays = new ArrayList<Long>();
        var clock = new long[]{0};
        StateDialogue.Pacer pacer = nanos -> {
            delays.add(nanos);
            clock[0] += nanos;
        };
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var dialogue = new StateDialogue(source, out, "en",
                            stateId -> new ChoicePrompt(new BufferedReader(new StringReader("x\n")), out, "en", stateId),
                            pacer);

        var last = dialogue.run();

        assertAll(
                            () -> assertEquals(completed().stateId(), last.stateId()),
                            () -> assertTrue(delays.size() >= 6, delays.toString()),
                            () -> assertTrue(delays.getLast() > delays.getFirst(), delays.toString()),
                            () -> assertTrue(delays.get(1) >= delays.get(0), delays.toString()));
    }

    private static final class SlowWorkingSource implements StateDialogue.Source {
        private final int holds;
        private final StateDialogue.Frame working;
        private final StateDialogue.Frame done;
        private int fetched;

        SlowWorkingSource(int holds, StateDialogue.Frame working, StateDialogue.Frame done) {
            this.holds = holds;
            this.working = working;
            this.done = done;
        }

        @Override
        public StateDialogue.Frame fetch() {
            fetched++;
            return fetched <= holds ? working : done;
        }

        @Override
        public StateDialogue.Frame choose(String linkId) {
            return fetch();
        }
    }

    private static StateDialogue.Frame workingProbe() {
        return new StateDialogue.Frame("harness.probe", "working", 2, 7, "Checking 2 harnesses", Map.of(), List.of());
    }

    /** Works for some reads; during one of them the operator types. */
    private static final class TypedAtWork implements StateDialogue.Source {
        private final VirtualScreenTerminal terminal;
        private final String typed;
        private final StateDialogue.Frame then;
        private final List<String> sent = new ArrayList<>();
        private int reads;

        TypedAtWork(VirtualScreenTerminal terminal, String typed, StateDialogue.Frame then) {
            this.terminal = terminal;
            this.typed = typed;
            this.then = then;
        }

        @Override
        public StateDialogue.Frame fetch() {
            reads++;
            if (reads == 2) {
                terminal.type(typed);
            }
            return reads < 8 ? workingProbe() : then;
        }

        @Override
        public StateDialogue.Frame choose(String linkId) {
            sent.add(linkId);
            return completed();
        }
    }

    @ParameterizedTest
    @CsvSource({"en, q", "de, v", "de, q"})
    @Timeout(30)
    @DisplayName("CC-042: the leave key leaves while the server works, without an Enter, and the wait names it")
    void leaveKeyLeavesWhileTheServerWorks(String locale, String key) throws Exception {
        var screen = new StringWriter();
        var out = new PrintWriter(screen, true);
        try (var terminal = VirtualScreenTerminal.create(100, 30)) {
            var reader = LineReaderBuilder.builder().terminal(terminal.terminal()).build();
            var source = new TypedAtWork(terminal, key, completed());
            var dialogue = new StateDialogue(source, out, locale, (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId));

            assertThrows(StartPrompt.StartLeftException.class, dialogue::run);

            assertAll(
                                () -> assertTrue(source.sent.isEmpty(), source.sent.toString()),
                                () -> assertTrue(screen.toString().contains("de".equals(locale) ? "v) verlassen" : "q) leave"),
                                                    screen.toString()));
        }
    }

    @Test
    @Timeout(30)
    @DisplayName("CC-042: what was typed while the server worked is dropped when the state changes")
    void typedWhileTheServerWorksIsDropped() throws Exception {
        var question = new StateDialogue.Frame("harness.choose", "operator_wait", 2, 7, "Which one?", Map.of(),
                            List.of(new StateDialogue.Link("set", "submit", true)));
        var screen = new StringWriter();
        var out = new PrintWriter(screen, true);
        try (var terminal = VirtualScreenTerminal.create(100, 30)) {
            var reader = LineReaderBuilder.builder().terminal(terminal.terminal()).build();
            var source = new TypedAtWork(terminal, "1\n\n", question);
            terminal.typeOnceShown(terminal::rawOutput, "[Enter]", "q\n");
            var dialogue = new StateDialogue(source, out, "en", (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId));

            assertThrows(StartPrompt.StartLeftException.class, dialogue::run);

            assertTrue(source.sent.isEmpty(), source.sent + "\n" + screen);
        }
    }

    @ParameterizedTest
    @CsvSource({"en, an answer", "de, eine Antwort"})
    @DisplayName("CC-128: what a state needs under --no-input is said in the interface language")
    void needIsSaidInTheInterfaceLanguage(String locale, String need) {
        var out = new PrintWriter(new StringWriter(), true);
        var context = new OperatorContext(Map.of(), tempDir, true, new ClientEnvironment(locale, false, List.of(), Map.of()),
                            null, null);
        Function<String, ChoicePrompt> prompts = id -> new ChoicePrompt(new StartPrompt(context, out, out, locale, true), id);
        var unmarked = new StateDialogue.Frame("harness.choose", "operator_wait", 2, 7, null, Map.of(),
                            List.of(new StateDialogue.Link("set", "submit", false)));
        var consent = new StateDialogue.Frame("harness.consent", "operator_wait", 2, 7, null, Map.of("kind", "scan_harnesses"),
                            List.of(new StateDialogue.Link("yes", "next", false), new StateDialogue.Link("no", "alt", false)));

        var choice = assertThrows(StartPrompt.MissingInputException.class,
                            new StateDialogue(new RecordingSource(unmarked), out, locale, prompts)::run);
        var agreed = assertThrows(StartPrompt.MissingInputException.class,
                            new StateDialogue(new RecordingSource(consent), out, locale, prompts)::run);
        var multi = prompts.apply("harness.choose");
        var several = assertThrows(StartPrompt.MissingInputException.class, multi::askMulti);

        assertAll(
                            () -> assertEquals(need, choice.need()),
                            () -> assertEquals("de".equals(locale) ? "deine Zustimmung" : "your consent", agreed.need()),
                            () -> assertEquals("de".equals(locale) ? "eine Auswahl" : "a selection", several.need()));
    }

    @Test
    @DisplayName("CC-125: no control character of the runtime reaches a prompt: of a field's name, its values or an aspect")
    void controlCharactersOfTheRuntimeReachNoPrompt() {
        var escape = "\u001b[31m";
        var name = Generators.letterStrings(4, 8).next();
        var frame = new StateDialogue.Frame("form.choose", "operator_wait", 1, 7, null,
                            Map.of("models", List.of(escape + name)),
                            List.of(new StateDialogue.Link("submit", "submit", true,
                                                Map.of("models", "list<text>")),
                                                new StateDialogue.Link("change:" + escape + name, "alt", false),
                                                new StateDialogue.Link("rename", "alt", false,
                                                                    Map.of(escape + name, "text"))));
        var screen = new StringWriter();
        var out = new PrintWriter(screen, true);

        for (var typed : List.of("\n", "3\n")) {
            var reader = new BufferedReader(new StringReader(typed));
            var dialogue = new StateDialogue(new RecordingSource(frame), out, "en",
                                stateId -> new ChoicePrompt(reader, out, "en", stateId));
            assertThrows(StartPrompt.StartLeftException.class, dialogue::run);
        }

        assertAll(
                            () -> assertFalse(screen.toString().contains(escape), screen.toString().replace("\u001b", "ESC")),
                            () -> assertTrue(screen.toString().contains(name), screen.toString()));
    }

    @Test
    @DisplayName("under --no-input the missing token names the verb that stores it")
    void missingTokenNamesTheVerb() throws Exception {
        var out = new PrintWriter(new StringWriter(), true);
        var context = new OperatorContext(Map.of(), tempDir, true,
                            new ClientEnvironment("en", false, List.of(), Map.of()),
                            () -> {
                                throw new IOException("no JLine terminal under --no-input");
                            }, null);
        var dialogue = new StateDialogue(new RecordingSource(SetupScreens.state("providers.credentials")), out, "en",
                            stateId -> new ChoicePrompt(new StartPrompt(context, out, out, "en", true), stateId));

        var missing = assertThrows(StartPrompt.MissingInputException.class, dialogue::run);

        assertEquals("pm-operator credentials set sonar", missing.need());
    }
}
