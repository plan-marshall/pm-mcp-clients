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
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.StartPrompt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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
    @DisplayName("the working wait exits under --no-input without opening a JLine terminal")
    void noInputWorkingWaitExitsWithoutTerminal() {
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

        var failure = assertThrows(StartPrompt.MissingInputException.class, dialogue::run);

        assertEquals("harness.probe", failure.state());
    }

    @Test
    @DisplayName("the working wait ends when the terminal's reader is at the end of input")
    void closedStdinEndsTheWorkingWait() throws Exception {
        var working = new StateDialogue.Frame("harness.probe", "working", 2, 7,
                            "Checking 2 harnesses", Map.of(), List.of());
        var source = new SlowWorkingSource(3, working, completed());
        var out = new PrintWriter(new StringWriter(), true);
        try (var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream())) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var prompt = new ChoicePrompt(reader, out, "en", "harness.probe");
            var dialogue = new StateDialogue(source, out, "en", (loc, stateId) -> prompt);

            var failure = assertThrows(StartPrompt.MissingInputException.class, dialogue::run);

            assertAll(
                                () -> assertEquals("harness.probe", failure.state()),
                                () -> assertEquals(ChoicePrompt.CancelState.INPUT_CLOSED, prompt.cancelState()));
        }
    }

    @Test
    @DisplayName("a non-final state with no links that is not working exits instead of polling forever")
    void linklessNonWorkingStateExits() {
        var stuck = new StateDialogue.Frame("harness.probe", "operator_wait", 2, 7,
                            "Stuck", Map.of(), List.of());
        var source = new SlowWorkingSource(3, stuck, completed());
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var dialogue = new StateDialogue(source, out, "en",
                            stateId -> new ChoicePrompt(new BufferedReader(new StringReader("\n")), out, "en", stateId));

        var failure = assertThrows(StartPrompt.MissingInputException.class, dialogue::run);

        assertEquals("harness.probe", failure.state());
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
}
