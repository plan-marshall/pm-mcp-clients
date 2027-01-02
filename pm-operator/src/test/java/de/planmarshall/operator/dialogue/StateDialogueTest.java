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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.planmarshall.operator.tui.TuiLayout;
import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.Collections;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.AsciiOutput;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.OperatorRefusedException;
import de.planmarshall.operator.StartPrompt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The one state dialogue ({@code CLI-UC-S-06}): a fake runtime reports three states, and the
 * dialogue renders each frame, reads the choice, sends the link and stops at the final state.
 */
@EnableGeneratorController
@DisplayName("StateDialogue")
class StateDialogueTest {

    private static final String MODE = "onboard.mode";
    private static final String LANGUAGE = "language.choose";
    private static final String COMPLETED = "onboard.completed";

    /**
     * A runtime that replays states and records the links it was sent.
     */
    private static final class FakeSource implements StateDialogue.Source {

        private final List<StateDialogue.Frame> frames;
        private boolean later;
        private final List<String> sent = new ArrayList<>();
        private int index;

        FakeSource(StateDialogue.Frame... frames) {
            this.frames = List.of(frames);
        }

        /** @return this source, reporting its states as a later run of an aspect */
        FakeSource later() {
            later = true;
            return this;
        }

        @Override
        public boolean laterRun() {
            return later;
        }

        @Override
        public StateDialogue.Frame fetch() {
            return frames.get(Math.min(index, frames.size() - 1));
        }

        @Override
        public StateDialogue.Frame choose(String linkId) {
            sent.add(linkId);
            index++;
            return fetch();
        }
    }

    private static StateDialogue.Frame mode() {
        return new StateDialogue.Frame(MODE, "operator_wait", 0, 8,
                            "Set up this machine for plan-marshall", Map.of(),
                            List.of(new StateDialogue.Link("auto", "alt", false),
                                                new StateDialogue.Link("begin", "next", true)));
    }

    private static StateDialogue.Frame language() {
        return new StateDialogue.Frame(LANGUAGE, "operator_wait", 1, 8, "Choose your languages",
                            Map.of("interface", "de", "model", "same"),
                            List.of(new StateDialogue.Link("set", "submit", true)));
    }

    private static StateDialogue.Frame completed() {
        return new StateDialogue.Frame(COMPLETED, "completed", 8, 8, "This machine is ready",
                            Map.of(), List.of());
    }

    private static StateDialogue dialogue(StateDialogue.Source source, String input,
                        StringWriter writer) {
        var out = new PrintWriter(writer, true);
        var reader = new BufferedReader(new StringReader(input));
        return new StateDialogue(source, out, "en",
                            stateId -> new ChoicePrompt(reader, out, "en", stateId));
    }

    @Test
    @DisplayName("a narrow terminal breaks the completion line between its words and never inside its command (CRB-1)")
    void aNarrowTerminalKeepsTheCommandWhole() throws Exception {
        var writer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(writer, true), Map.of("COLUMNS", "40", "LANG", "en_US.UTF-8"));
        var reader = new BufferedReader(new StringReader(""));
        var dialogue = new StateDialogue(new FakeSource(completed()), out, "en",
                            stateId -> new ChoicePrompt(reader, out, "en", stateId));

        dialogue.run();
        out.flush();

        var rows = writer.toString().lines().map(String::strip).toList();
        assertAll(
                            () -> assertTrue(rows.contains("Next: add a project:"), rows.toString()),
                            () -> assertTrue(rows.contains("pm-operator project add, in its"), rows.toString()),
                            () -> assertTrue(rows.contains("checkout."), rows.toString()));
    }

    @Test
    @DisplayName("drives three states, renders each frame and sends the chosen links")
    void drivesThreeStates() throws Exception {
        var source = new FakeSource(mode(), language(), completed());
        var writer = new StringWriter();

        var last = dialogue(source, "\n\n", writer).run();

        var output = writer.toString();
        assertEquals(COMPLETED, last.stateId());
        assertEquals(List.of("begin", "set"), source.sent);
        assertTrue(output.contains("Set up this machine for plan-marshall"), output);
        assertTrue(output.contains("a) decide everything for me\u2026"), output);
        assertTrue(output.contains("Begin with step 1? [Enter]"), output);
        assertTrue(output.contains("[1/8] Language \u00b7 Choose your languages"), output);
        assertTrue(output.contains("Interface language: Deutsch"), output);
        assertTrue(output.contains("Model language: same as above"), output);
        assertTrue(output.contains("The web app asks each browser for its own language."), output);
        assertTrue(output.contains("This machine is ready"), output);
        assertFalse(output.contains(MODE), "a raw state id reached the screen: " + output);
        assertFalse(output.contains(LANGUAGE), "a raw state id reached the screen: " + output);
        assertFalse(output.contains("Chosen:"), "an answer is never echoed: " + output);
    }

    @Test
    @DisplayName("q leaves the dialogue without sending anything")
    void leavingSendsNothing() {
        var source = new FakeSource(mode(), language(), completed());
        var writer = new StringWriter();

        var dialogue = dialogue(source, "q\n", writer);

        assertThrows(StartPrompt.StartLeftException.class, dialogue::run);
        assertTrue(source.sent.isEmpty(), source.sent.toString());
        assertTrue(writer.toString().contains("Nothing was sent."), writer.toString());
    }

    @Test
    @DisplayName("renders only the facts whose field the catalogue labels, and a list's items")
    void rendersOnlyLabelledFacts() {
        var item = new LinkedHashMap<String, Object>();
        item.put("name", "Claude Code");
        item.put("version", "2.4.1");
        item.put("default", true);
        var facts = new LinkedHashMap<String, Object>();
        facts.put("looks_for", "claude, opencode");
        facts.put("unlabelled_field", "raw");
        facts.put("harnesses", List.of(item));
        var frame = new StateDialogue.Frame("harness.consent", "operator_wait", 2, 7, null,
                            facts, List.of());
        var writer = new StringWriter();
        var dialogue = dialogue(new FakeSource(frame), "", writer);

        var content = dialogue.content(frame);

        assertEquals(List.of("Looks for: claude, opencode", "Found harnesses",
                            "1) Claude Code   Version 2.4.1   \u2605 Default"), content);
    }

    @ParameterizedTest
    @CsvSource({"auto.consent, tokens, Model tokens", "project.qualify.consent, runs, Runs", "project.enrich.consent, runs, Runs"})
    @DisplayName("a sentence with a parameter is no label: the fact keeps the common one")
    void sentenceWithAParameterIsNoLabel(String stateId, String fact, String label) {
        var value = Generators.letterStrings(8, 20).next();
        var frame = new StateDialogue.Frame(stateId, "operator_wait", 1, 7, null, Map.of(fact, value), List.of());

        var content = dialogue(new FakeSource(frame), "", new StringWriter()).content(frame);

        assertEquals(List.of(label + ": " + value), content);
    }

    @Test
    @DisplayName("leaves a wire token out unless the catalogue names it")
    void hidesAnUnnamedWireToken() {
        var facts = new LinkedHashMap<String, Object>();
        facts.put("landing", "landing.main");
        facts.put("posture", "posture.unknown");
        var frame = new StateDialogue.Frame("defaults.review", "operator_wait", 7, 7, null, facts,
                            List.of());
        var writer = new StringWriter();
        var dialogue = dialogue(new FakeSource(frame), "", writer);

        assertEquals(List.of("Landing: Main branch"), dialogue.content(frame));
        assertEquals("Main branch", StateDialogue.rendered("en", "landing.main"));
        assertEquals("Main-Branch", StateDialogue.rendered("de", "landing.main"));
        assertNull(StateDialogue.rendered("en", "no.such.unit"));
        assertNull(StateDialogue.rendered("de", "no.such.unit"));
    }

    @Test
    @DisplayName("reads an operator envelope: kind, step, summary, facts and the preselection")
    void readsAnOperatorEnvelope() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"harness.consent","completed_steps":1,
                             "operator":{"state":{"state_id":"harness.consent","kind":"operator_wait"},
                               "facts":{"summary":"Look for harnesses on this machine?","looks_for":"claude"},
                               "links":[{"id":"no","method":"POST"},{"id":"yes","method":"POST","preselected":true}]}}
                            """, 8, false);

        assertAll(
                            () -> assertEquals("harness.consent", frame.stateId()),
                            () -> assertEquals("operator_wait", frame.kind()),
                            // Step 1 is the last one done; the run stands on the next step that has an aspect.
                            () -> assertEquals(3, frame.step()),
                            () -> assertEquals("Look for harnesses on this machine?", frame.summary()),
                            () -> assertEquals("claude", frame.facts().get("looks_for")),
                            () -> assertEquals("yes", frame.primary().id()),
                            () -> assertEquals(2, frame.links().size()));
    }

    @Test
    @DisplayName("names the consent of the provider check as step 7 of 8 where six steps are reported as done")
    void namesAProviderCheckAsTheProvidersStep() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"providers.verify-consent","completed_steps":6,
                             "operator":{"state":{"state_id":"providers.verify-consent","kind":"operator_wait"},
                               "facts":{"summary":"Check the providers with their tokens?","kind":"verify_providers"},
                               "links":[{"id":"no","method":"POST"},{"id":"yes","method":"POST","preselected":true}]}}
                            """, 8, false);

        assertEquals("[7/8] Providers \u00b7 Check the providers with their tokens?",
                            dialogue(new FakeSource(frame), "", new StringWriter()).stepLine(frame));
    }

    @ParameterizedTest
    @ValueSource(strings = {"github.consent", "github.check", "sonar.key"})
    @DisplayName("names no step for a state of a family the engine's catalogue does not have")
    void namesNoStepForAStateOfNoFamily(String stateId) throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"%s","completed_steps":6,"summary":"A state","links":{"yes":{"href":"/yes"}}}
                            """.formatted(stateId), 8, false);

        assertEquals("", dialogue(new FakeSource(frame), "", new StringWriter()).stepName(frame));
    }

    @Test
    @DisplayName("CC-126: reads a flat state and marks no link the runtime does not mark")
    void readsAFlatState() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"onboard.mode","summary":"Set up this machine",
                             "links":{"auto":{"href":"/auto"},"begin":{"href":"/language"}}}
                            """, 7, false);

        assertAll(
                            () -> assertEquals(0, frame.step()),
                            () -> assertEquals(2, frame.links().size()),
                            () -> assertNull(frame.primary()));
    }

    @Test
    @DisplayName("refuses a body without a state")
    void refusesABodyWithoutState() {
        assertAll(
                            () -> assertThrows(IOException.class,
                                                () -> StateDialogue.fromJson("[]", 7, false)),
                            () -> assertThrows(IOException.class,
                                                () -> StateDialogue.fromJson("{}", 7, false)));
    }

    @Test
    @DisplayName("names step lines, titles and labels from the catalogue")
    void namesTheFrameParts() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"harness.consent","completed_steps":1,
                             "operator":{"state":{"state_id":"harness.consent","kind":"operator_wait"},
                               "facts":{"summary":"Look for harnesses on this machine?"},
                               "links":[{"id":"yes","method":"POST","preselected":true}]}}
                            """, 8, false);
        var writer = new StringWriter();
        var dialogue = dialogue(new FakeSource(frame), "", writer);

        assertAll(
                            // The language, step 1, is the last one done; the harnesses are step 3 of
                            // the design's 8, and step 2, the ecosystems, was asked of nobody.
                            () -> assertEquals("[3/8] Harnesses \u00b7 Look for harnesses on this machine?",
                                                dialogue.stepLine(frame)),
                            () -> assertEquals("Look for harnesses on this machine?", dialogue.title(frame)),
                            () -> assertEquals("Yes", dialogue.label(frame, "yes")),
                            () -> assertEquals("Continue", dialogue.label(frame, "unmapped")),
                            () -> assertEquals("Harnesses", dialogue.stepName(frame)),
                            () -> assertEquals("Checkout", dialogue.stepName(new StateDialogue.Frame(
                                                "project.consent", "operator_wait", 1, 10, null,
                                                Map.of(), List.of()))),
                            () -> assertEquals("Checkout", dialogue.stepName(new StateDialogue.Frame(
                                                "project.checkout", "operator_wait", 1, 10, null,
                                                Map.of(), List.of()))),
                            () -> assertEquals("", dialogue.stepName(new StateDialogue.Frame(
                                                "project.unknown", "operator_wait", 1, 10, null,
                                                Map.of(), List.of()))));
    }

    @ParameterizedTest(name = "{0} is {1}")
    @CsvSource({"project.run-consent, checkout", "project.enrol, enrolment", "project.identity, identity", "project.operator, own",
                        "setup.project-settings, team", "setup.detect-domains, architecture", "setup.probe-merge-queue, landing",
                        "setup.qualify-roles, roles", "setup.enrich-architecture, descriptions", "setup.commit-changes, commit",
                        "project.models, own", "project.kit, kit", "project.kit-intake, kit", "setup.seed-build-map, team",
                        "setup.discover-modules, architecture", "setup.configure-finalize, landing", "setup.qualify-consent, roles",
                        "setup.enrich-consent, descriptions", "setup.land-changes, commit", "project.completed, done"})
    @DisplayName("a state of the project's setup belongs to its step")
    void projectStateBelongsToItsStep(String state, String step) {
        assertEquals(step, StateDialogue.projectStepOf(state));
    }

    @Test
    @DisplayName("every step a state of the project's setup maps to has its name in both languages")
    void projectStepsAreNamed() {
        for (var step : StateDialogue.PROJECT_STEP_BY_STATE.values()) {
            assertAll(step,
                                () -> assertTrue(MessageCatalogue.hasKey("en", "project.step." + step)),
                                () -> assertTrue(MessageCatalogue.hasKey("de", "project.step." + step)));
        }
    }

    @Test
    @DisplayName("a being-added run reporting a different total_steps prints that total")
    void beingAddedRunWithCustomTotalStepsPrintsThatTotal() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"identity","step":3,"total_steps":12,
                             "operator":{"state":{"state_id":"project.identity","kind":"operator_wait"},
                               "facts":{"summary":"Choose identity"},
                               "links":[{"id":"next","method":"POST","preselected":true}]}}
                            """, 10, true);

        assertEquals(12, frame.totalSteps());
        assertEquals("[3/12] Identity \u00b7 The project's name",
                            dialogue(new FakeSource(frame), "", new StringWriter()).stepLine(frame));
    }

    @ParameterizedTest(name = "total_steps {0} falls back to {1}")
    @MethodSource("totalStepsVariants")
    @DisplayName("validates StateDialogue.fromJson total_steps variants: missing, zero, negative, fractional, over-range, non-numeric, and custom valid")
    void stateDialogueTotalStepsVariants(String totalSteps, int expected) throws Exception {
        var frame = StateDialogue.fromJson(
                            "{\"state\":\"project.identity\",\"step\":1" + totalSteps + "}", 10, true);

        assertEquals(expected, frame.totalSteps(), "total_steps " + totalSteps);
    }

    private static Stream<Arguments> totalStepsVariants() {
        var valid = Generators.integers(1, 50).next();
        return Stream.of(
                            Arguments.of("", 10),
                            Arguments.of(",\"total_steps\":0", 10),
                            Arguments.of(",\"total_steps\":-5", 10),
                            Arguments.of(",\"total_steps\":3.9", 10),
                            Arguments.of(",\"total_steps\":4294967297", 10),
                            Arguments.of(",\"total_steps\":\"invalid\"", 10),
                            Arguments.of(",\"total_steps\":\"" + valid + "\"", 10),
                            Arguments.of(",\"total_steps\":" + valid, valid));
    }

    @Test
    @DisplayName("a project payload without total_steps renders the step line with default total 10")
    void projectPayloadWithoutTotalStepsRendersStepLine() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"identity","step":1,
                             "operator":{"state":{"state_id":"project.identity","kind":"operator_wait"},
                               "facts":{"summary":"Choose identity"},
                               "links":[{"id":"next","method":"POST","preselected":true}]}}
                            """, 10, true);

        assertEquals(10, frame.totalSteps());
        assertEquals("[1/10] Identity \u00b7 The project's name",
                            dialogue(new FakeSource(frame), "", new StringWriter()).stepLine(frame));
    }

    @Test
    @DisplayName("a dialogue over a two-aspect list keeps the count and the overview of the first run")
    void dialogueKeepsTheFirstRunOverAShorterAspectList() {
        var aspects = List.of(OnboardingAspect.LANGUAGE, OnboardingAspect.HARNESSES);
        var frame = new StateDialogue.Frame(MODE, "operator_wait", 0, OnboardingAspect.FIRST_RUN_STEPS, null, Map.of(),
                            List.of(new StateDialogue.Link("begin", "next", true)));
        var dialogue = new StateDialogue(new FakeSource(frame), new PrintWriter(new StringWriter()), "en",
                            stateId -> new ChoicePrompt(new BufferedReader(new StringReader("")),
                                                new PrintWriter(new StringWriter()), "en", stateId), aspects);

        var content = dialogue.content(frame);
        assertAll(
                            () -> assertTrue(content.getFirst().startsWith("8 steps."), "intro says 8 steps"),
                            () -> assertEquals(9, content.size(), "intro plus one row for every step of the count"),
                            () -> assertTrue(content.get(1).contains(
                                                MessageCatalogue.format("en", OnboardingAspect.LANGUAGE.stepNameKey(),
                                                                    Map.of())), content.toString()),
                            () -> assertTrue(content.get(2).contains("Ecosystems"), content.toString()),
                            () -> assertTrue(content.get(8).contains(
                                                MessageCatalogue.format("en", OnboardingAspect.PLANS.stepNameKey(),
                                                                    Map.of())), content.toString()));
    }

    @Test
    @DisplayName("a state of an aspect the run does not inject names no step, never Done")
    void excludedAspectNamesNoStep() {
        var aspects = List.of(OnboardingAspect.LANGUAGE, OnboardingAspect.HARNESSES);
        var dialogue = new StateDialogue(new FakeSource(mode()), new PrintWriter(new StringWriter()), "en",
                            stateId -> new ChoicePrompt(new BufferedReader(new StringReader("")),
                                                new PrintWriter(new StringWriter()), "en", stateId), aspects);
        var rolesFrame = new StateDialogue.Frame("roles.review", "operator_wait", 3, 2, null, Map.of(), List.of());

        assertAll(
                            () -> assertEquals("", dialogue.stepName(rolesFrame)),
                            () -> assertEquals("[3/2] Give every role a harness and a model",
                                                dialogue.stepLine(rolesFrame)),
                            () -> assertFalse(dialogue.stepLine(rolesFrame).contains("Done"),
                                                dialogue.stepLine(rolesFrame)),
                            () -> assertEquals("Language", dialogue.stepName(new StateDialogue.Frame(
                                                "language.choose", "operator_wait", 1, 2, null, Map.of(), List.of()))),
                            () -> assertEquals("Done", dialogue.stepName(new StateDialogue.Frame(
                                                COMPLETED, "completed", 2, 2, null, Map.of(), List.of()))));
    }

    @Test
    @DisplayName("the intro line says the number of steps the run reports")
    void introFollowsTheRunStepCount() {
        var frame = new StateDialogue.Frame(MODE, "operator_wait", 0, 8, null, Map.of(),
                            List.of(new StateDialogue.Link("begin", "next", true)));

        var content = dialogue(new FakeSource(mode()), "", new StringWriter()).content(frame);

        assertTrue(content.getFirst().startsWith("8 steps."), content.getFirst());
        assertFalse(content.getFirst().contains("Seven"), content.getFirst());
        // One row for every step of the count, the ecosystems among them.
        assertEquals(8, content.stream().filter(line -> line.trim().matches("\\d  .*")).count(), content.toString());
        assertTrue(content.stream().anyMatch(line -> line.trim().startsWith("2  Ecosystems")), content.toString());
    }

    @Test
    @DisplayName("wraps a content line at its width without breaking a word")
    void wrapsContent() {
        assertEquals(List.of("one two", "three"), StateDialogue.wrap("one two three", 8));
        assertEquals(List.of("unbreakable"), StateDialogue.wrap("unbreakable", 5));
    }

    @Test
    @DisplayName("re-reads a linkless working state until the runtime moves on")
    void reReadsAWorkingState() throws Exception {
        var working = new StateDialogue.Frame("harness.probe", "working", 2, 7,
                            "Checking 2 harnesses", Map.of(), List.of());
        var source = new WorkingSource(List.of(working, working, mode(), language(), completed()));
        var writer = new StringWriter();

        var last = dialogue(source, "\n\n", writer).run();

        assertEquals(COMPLETED, last.stateId());
        assertEquals(List.of("begin", "set"), source.sent);
    }

    @Test
    @DisplayName("a working state waits past the former 60 s bound on a fake clock and rewrites one progress line")
    void workingStateWaitsWithoutATimeLimit() throws Exception {
        var working = new StateDialogue.Frame("harness.probe", "working", 2, 7,
                            "Checking 2 harnesses", Map.of(), List.of());
        var source = new SlowWorkingSource(2000, working, completed());
        var clock = new long[]{0};
        StateDialogue.Pacer pacer = nanos -> clock[0] += nanos;
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var dialogue = new StateDialogue(source, out, "en",
                            stateId -> new ChoicePrompt(new BufferedReader(new StringReader("x\n")), out, "en",
                                                stateId),
                            pacer);

        var last = dialogue.run();

        var text = writer.toString();
        assertAll(
                            () -> assertEquals(COMPLETED, last.stateId()),
                            () -> assertTrue(clock[0] > 60_000_000_000L, "held past 60 s: " + clock[0]),
                            () -> assertFalse(text.contains(
                                                                    MessageCatalogue.format("en", "onboard.state.waits", Map.of())),
                                                text),
                            () -> assertTrue(text.contains("\u2839"), "the spinner glyph is drawn: " + text),
                            () -> assertTrue(text.contains("\u2713"), "the finished line carries its check: " + text),
                            () -> assertEquals(2, DialogueOutput.count(text, "\r"),
                                                "one progress line rewritten in place and its finished mark: " + text));
    }

    @Test
    @DisplayName("Ctrl+C during a working state polls before the interrupt, prints where it stopped and resumes")
    void ctrlCLeavesWorkingStateAndReentryResumes() throws Exception {
        var working = new StateDialogue.Frame("harness.probe", "working", 2, 7,
                            "Checking 2 harnesses", Map.of(), List.of());
        var source = new CountingSlowWorkingSource(1_000_000, working, completed());
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var input = new DeferredCtrlCInput(source);
        var dialogue = new StateDialogue(source, out, "en",
                            stateId -> new ChoicePrompt(input, out, "en", stateId));

        assertThrows(StartPrompt.InterruptException.class, dialogue::run);

        var text = writer.toString();
        assertAll(
                            () -> assertTrue(source.fetched >= 2,
                                                "the source was polled before Ctrl+C: " + source.fetched),
                            () -> assertTrue(text.contains("Nothing was sent"), text),
                            () -> assertTrue(text.contains("Enter continues the setup"), text),
                            () -> assertTrue(text.contains("Harnesses"), text));

        var resumed = new WorkingSource(List.of(working, completed()));
        var second = new StateDialogue(resumed, out, "en",
                            stateId -> new ChoicePrompt(new BufferedReader(new StringReader("\n")), out, "en",
                                                stateId)).run();
        assertEquals(COMPLETED, second.stateId());
    }

    /**
     * A runtime whose working state answers a number of fetches before it advances.
     */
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

    private static final class CountingSlowWorkingSource implements StateDialogue.Source {
        private final SlowWorkingSource delegate;
        volatile int fetched;

        CountingSlowWorkingSource(int holds, StateDialogue.Frame working, StateDialogue.Frame done) {
            this.delegate = new SlowWorkingSource(holds, working, done);
        }

        @Override
        public StateDialogue.Frame fetch() {
            fetched++;
            return delegate.fetch();
        }

        @Override
        public StateDialogue.Frame choose(String linkId) {
            return delegate.choose(linkId);
        }
    }

    /** A scripted reader whose ready poll carries Ctrl+C only after the source was polled. */
    private static final class DeferredCtrlCInput extends BufferedReader {
        private final CountingSlowWorkingSource source;
        private boolean armed = true;

        DeferredCtrlCInput(CountingSlowWorkingSource source) {
            super(new StringReader(""));
            this.source = source;
        }

        @Override
        public boolean ready() {
            return armed && source.fetched >= 2;
        }

        @Override
        public void mark(int readAheadLimit) {
            // no-op for the one-shot cancel probe
        }

        @Override
        public void reset() {
            // no-op for the one-shot cancel probe
        }

        @Override
        public int read() {
            armed = false;
            return 3;
        }

        @Override
        public String readLine() {
            return "";
        }
    }

    @Test
    @DisplayName("a value field, a toggle and a secret are entered and sent and echo-off is proven on a terminal reader")
    void valueToggleAndSecretAreSentThroughTheLinkContract() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"form.choose","completed_steps":0,
                             "operator":{"state":{"state_id":"form.choose","kind":"operator_wait"},
                               "facts":{"summary":"Fill the form"},
                               "links":[{"id":"submit","rel":"submit","method":"POST","preselected":true,
                                 "params":{"name":"text[1..40]","toggles":"list<enum[alpha|beta]>",
                                           "token":"text[1..200]"}}]}}
                            """, 7, false);
        var source = new RecordingSource(frame, completed());
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var rendered = new ByteArrayOutputStream();
        try (var terminal = new DumbTerminal(
                                 new ByteArrayInputStream(
                                                     "1\n\nAda\ns3cret\n".getBytes(StandardCharsets.UTF_8)),
                                 rendered)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            new StateDialogue(source, out, "en",
                                (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId)).run();

            assertEquals(List.of("submit"), source.sent);
            assertEquals("Ada", source.bodies.getFirst().get("name"));
            assertEquals(List.of("alpha"), source.bodies.getFirst().get("toggles"));
            assertEquals("s3cret", source.bodies.getFirst().get("token"));
            var output = writer + rendered.toString(StandardCharsets.UTF_8);
            assertAll(
                                () -> assertFalse(output.contains("s3cret"), "the secret was echoed: " + output),
                                () -> assertFalse(output.contains("******"), "the secret length was shown: " + output),
                                () -> assertFalse(output.contains("***"), "the secret length was shown: " + output));
        }
    }

    @ParameterizedTest(name = "letter key {0} selects {1}")
    @CsvSource({"y,yes", "r,yes_remember", "n,no", "b,back", "l,recheck", "x,leave_out", "o,choose_another",
                        "e,edit", "s,ask_steward", "v,speech", "a,add", "w,continue_without"})
    @DisplayName("the letter keys of the design work in an onboarding state")
    void letterKeysWorkInAnOnboardingState(String key, String link) throws Exception {
        var frame = new StateDialogue.Frame("harness.blocked", "operator_wait", 2, 7, null, Map.of(),
                            List.of(new StateDialogue.Link(link, null, false)));
        var source = new RecordingSource(frame, completed());

        dialogue(source, key + "\n", new StringWriter()).run();

        assertEquals(List.of(link), source.sent, "key " + key);
    }

    @Test
    @DisplayName("an unknown key lists the keys offered and asks again")
    void unknownKeyListsOfferedKeys() throws Exception {
        var blocked = new StateDialogue.Frame("harness.blocked", "operator_wait", 2, 7, null, Map.of(),
                            List.of(new StateDialogue.Link("again", "recheck", false),
                                                new StateDialogue.Link("leave", "back", false)));
        var unknownSource = new RecordingSource(blocked, completed());
        var unknownWriter = new StringWriter();
        dialogue(unknownSource, "x\nl\n", unknownWriter).run();

        assertEquals(List.of("again"), unknownSource.sent);
        var output = unknownWriter.toString();
        assertAll(
                            () -> assertTrue(output.contains("x is not offered here: l, b, q, ?"), output),
                            () -> assertTrue(output.contains("l, b, q, ?"), output));
    }

    @Test
    @DisplayName("in German the dictation key d does not collide with the leave key v")
    void germanDictationKeyDoesNotLeave() throws Exception {
        var frame = new StateDialogue.Frame("roles.review", "operator_wait", 4, 7, "Rollen vergeben",
                            Map.of(), List.of(new StateDialogue.Link("speech", "alt", false),
                                                new StateDialogue.Link("accept", "next", true)));
        var source = new RecordingSource(frame, completed());
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var reader = new BufferedReader(new StringReader("d\n"));

        new StateDialogue(source, out, "de", stateId -> new ChoicePrompt(reader, out, "de", stateId)).run();

        assertAll(
                            () -> assertEquals(List.of("speech"), source.sent),
                            () -> assertTrue(writer.toString().contains("d) diktieren"), writer.toString()));
    }

    @Test
    @DisplayName("a consent has no Enter default, names y/n/r and grants only the typed key")
    void consentEnterRePromptsAndNeverGrants() throws Exception {
        var consent = new StateDialogue.Frame("harness.consent", "operator_wait", 2, 7,
                            "Look for harnesses on this machine?",
                            Map.of("kind", "scan_harnesses", "looks_for", "claude, opencode"),
                            List.of(new StateDialogue.Link("no", "alt", false),
                                                new StateDialogue.Link("yes_remember", "alt", false),
                                                new StateDialogue.Link("yes", "next", true)));
        var source = new RecordingSource(consent, completed());
        var writer = new StringWriter();

        dialogue(source, "\nx\nr\n", writer).run();

        var output = writer.toString();
        assertAll(
                            () -> assertEquals(List.of("yes_remember"), source.sent),
                            () -> assertTrue(output.contains("Type y, r or n."), output),
                            () -> assertTrue(output.contains("y) yes"), output),
                            () -> assertTrue(output.contains("r) yes, and don't ask again"), output),
                            () -> assertTrue(output.contains("n) not now"), output));

        var leaving = new RecordingSource(consent);
        var leaveWriter = new StringWriter();
        assertThrows(StartPrompt.StartLeftException.class,
                            () -> dialogue(leaving, "\nq\n", leaveWriter).run());
        assertTrue(leaving.sent.isEmpty(), leaving.sent.toString());
        assertTrue(leaveWriter.toString().contains("Type y, r or n."), leaveWriter.toString());
    }

    @Test
    @DisplayName("consents are asked one by one, whatever their kind, and n redraws with Nothing was done")
    void consentsAreAskedOneByOneAndNoRedraws() throws Exception {
        var paid = new StateDialogue.Frame("providers.consent", "operator_wait", 6, 7, null,
                            Map.of("kind", "verify_providers"), List.of(
                                                new StateDialogue.Link("no", "alt", false),
                                                new StateDialogue.Link("yes", "next", true)));
        var networked = new StateDialogue.Frame("harness.probe-consent", "operator_wait", 2, 7, "Networked consent", Map.of("kind", "probe_harness_login"), List.of(
                            new StateDialogue.Link("no", "alt", false),
                            new StateDialogue.Link("yes", "next", true)));
        var local = new StateDialogue.Frame("store.consent", "operator_wait", 5, 7, "Local consent", Map.of("kind", "check_credential_store"), List.of(
                            new StateDialogue.Link("no", "alt", false),
                            new StateDialogue.Link("yes", "next", true)));
        var staysOnNo = new StateDialogue.Source() {
            @Override
            public StateDialogue.Frame fetch() {
                return paid;
            }

            @Override
            public StateDialogue.Frame choose(String linkId) {
                return paid;
            }
        };
        var writer = new StringWriter();
        var source = new RecordingSource(paid, networked, local, completed());
        dialogue(source, "?\n\ny\ny\ny\n", writer).run();
        var sequential = writer.toString();
        assertAll(
                            () -> assertEquals(List.of("yes", "yes", "yes"), source.sent),
                            () -> assertTrue(sequential.contains("Look for CLI tools and stored tokens?"),
                                                sequential),
                            () -> assertTrue(sequential.contains("Networked consent"), sequential),
                            () -> assertTrue(sequential.contains("Local consent"), sequential),
                            () -> assertTrue(sequential.contains("It reads no token's value."),
                                                sequential),
                            () -> assertTrue(sequential.contains("Type y or n."), sequential),
                            () -> assertTrue(DialogueOutput.count(sequential, "n) not now") >= 3,
                                                "each consent is prompted: " + sequential),
                            () -> assertEquals(1, DialogueOutput.count(sequential, "Networked consent")),
                            () -> assertEquals(1, DialogueOutput.count(sequential, "Local consent")));

        var noWriter = new StringWriter();
        assertThrows(StartPrompt.StartLeftException.class,
                            () -> dialogue(new StaysOnNoSource(staysOnNo), "n\nq\n", noWriter).run());
        var output = noWriter.toString();
        assertAll(
                            () -> assertTrue(output.contains("Nothing was done."), output),
                            () -> assertTrue(DialogueOutput.count(output, "not now") >= 2,
                                                "the consent frame is drawn again: " + output));
    }

    @Test
    @DisplayName("typed parameters: int, schema, enum, toggle and a free list are read and validated")
    void typedParametersCoverAllKinds() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"form.typed","operator":{"state":{"state_id":"form.typed","kind":"operator_wait"},
                              "facts":{"summary":"Typed form"},
                              "links":[{"id":"submit","rel":"submit","method":"POST","preselected":true,
                                "params":{"count":"int[1..10]","payload":"schema[payload]",
                                  "choice":"enum[alpha|beta]","toggles":"list<enum[alpha|beta]>",
                                  "free":"list<text>"}}]}}
                            """, 7, false);
        var source = new RecordingSource(frame, completed());
        var writer = new StringWriter();

        dialogue(source, "\nz\n2\n3\n3\n\nx\n5\n{\"a\":1}\na,b\n", writer).run();

        var body = source.bodies.getFirst();
        assertAll(
                            () -> assertEquals(5, body.get("count")),
                            () -> assertInstanceOf(Map.class, body.get("payload"), body.toString()),
                            () -> assertEquals("beta", body.get("choice")),
                            () -> assertEquals(List.of(), body.get("toggles")),
                            () -> assertEquals(List.of("a", "b"), body.get("free")));
    }

    @Test
    @DisplayName("a list and a value that may stay open say what Enter does (03-dialogues: a prompt without [Enter] has nothing on it)")
    void fieldsNameWhatEnterDoes() throws Exception {
        // The two values of the fields; their first letters keep one from being the other.
        var first = "a" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var second = "b" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var frame = StateDialogue.fromJson("""
                            {"state":"form.enter","operator":{"state":{"state_id":"form.enter","kind":"operator_wait"},
                              "facts":{"summary":"Enter form","marked":["alpha"]},
                              "links":[{"id":"submit","rel":"submit","method":"POST","preselected":true,
                                "params":{"open":"enum[alpha|beta]?","marked":"list<enum[alpha|beta]>",
                                  "none":"list<enum[alpha|beta]>","passed":"list<enum[alpha|beta]>?"}}]}}
                            """.replace("alpha", first).replace("beta", second), 7, false);
        var source = new RecordingSource(frame, completed());
        var writer = new StringWriter();

        dialogue(source, "\n", writer).run();

        var body = source.bodies.getFirst();
        var drawn = writer.toString();
        assertAll(
                            () -> assertFalse(body.containsKey("open"), body.toString()),
                            () -> assertEquals(List.of(first), body.get("marked")),
                            () -> assertEquals(List.of(), body.get("none")),
                            () -> assertFalse(body.containsKey("passed"), body.toString()),
                            () -> assertTrue(drawn.contains(") [x] " + first), drawn),
                            () -> assertEquals(1, drawn.split("\\[x]", -1).length - 1, drawn),
                            () -> assertTrue(drawn.contains("[Enter]   change: 1-8"), drawn));
    }

    @Test
    @DisplayName("typed parameters accept names, optional types, retried toggles and list facts")
    void typedParametersAcceptNamesOptionalTypesAndFacts() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"form.more","operator":{"state":{"state_id":"form.more","kind":"operator_wait"},
                              "facts":{"summary":"More typed fields",
                                "roles":[{"id":"one"},{"name":"two"},{"value":"three"},{"model_id":"four"},
                                  {"role":"five"},{"harness_id":"six"},{"other":"x"},"seven",null],
                                "harnesses":[{"harness_id":"claude","name":"Claude Code"}]},
                              "links":[{"id":"submit","rel":"submit","method":"POST","preselected":true,
                                "params":{"count":"int?","choice":"enum[alpha|beta]",
                                  "toggles":"list<enum[alpha|beta]>","payload":"schema[payload]",
                                  "blank":"list<enum[alpha|beta]>","roles":"list<text>?",
                                  "harnesses":"list<text>"}}]}}
                            """, 7, false);
        var source = new RecordingSource(frame, completed());
        var writer = new StringWriter();

        dialogue(source, "nope\n1 4 8 10-12\n\nxx\n7\n{\n", writer).run();

        var body = source.bodies.getFirst();
        assertAll(
                            () -> assertEquals(7, body.get("count")),
                            () -> assertEquals("alpha", body.get("choice")),
                            () -> assertEquals(List.of("beta"), body.get("toggles")),
                            () -> assertEquals("{", body.get("payload")),
                            () -> assertEquals(List.of(), body.get("blank")),
                            () -> assertEquals(List.of("one", "three", "seven"), body.get("roles")),
                            () -> assertEquals(List.of("claude"), body.get("harnesses")));
    }

    @Test
    @DisplayName("the providers are chosen by their ids, an unavailable one is no option, and one can be left out")
    void providersAreToggledByTheirIds() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"providers.select","operator":{"state":{"state_id":"providers.select",
                              "kind":"operator_wait"},
                              "facts":{"summary":"Choose what this machine works with",
                                "providers":[{"provider":"github","name":"GitHub","available":true},
                                  {"provider":"gitlab","name":"GitLab","available":false},
                                  {"provider":"sonar","name":"SonarCloud","available":true}]},
                              "links":[{"id":"set","rel":"next","method":"POST","preselected":true,
                                "params":{"providers":"list<text>"}}]}}
                            """, 7, false);
        var source = new RecordingSource(frame, completed());
        var writer = new StringWriter();

        dialogue(source, "2\n\n", writer).run();

        var drawn = writer.toString();
        assertAll(
                            // The second option is SonarCloud: GitLab, which is not available, is none.
                            () -> assertEquals(List.of("github"), source.bodies.getFirst().get("providers")),
                            () -> assertFalse(drawn.contains("gitlab"), drawn));
    }

    @Test
    @DisplayName("Enter at the providers takes every available one")
    void providersDefaultToTheAvailableOnes() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"providers.select","operator":{"state":{"state_id":"providers.select",
                              "kind":"operator_wait"},
                              "facts":{"summary":"Choose what this machine works with",
                                "providers":[{"provider":"github","name":"GitHub","available":true},
                                  {"provider":"gitlab","name":"GitLab","available":false},
                                  {"provider":"sonar","name":"SonarCloud","available":true}]},
                              "links":[{"id":"set","rel":"next","method":"POST","preselected":true,
                                "params":{"providers":"list<text>"}}]}}
                            """, 7, false);
        var source = new RecordingSource(frame, completed());

        dialogue(source, "\n\n", new StringWriter()).run();

        assertEquals(List.of("github", "sonar"), source.bodies.getFirst().get("providers"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "text                       | Name   q) leave   ?",
                        "int                        | Name   q) leave   ?",
                        "list<text>                 | Name   Take none? [Enter]   q) leave   ?",
                        "text?                      | Name   Skip? [Enter]   q) leave   ?",
                        "int?                       | Name   Skip? [Enter]   q) leave   ?",
                        "list<text>?                | Name   Skip? [Enter]   q) leave   ?"})
    @DisplayName("CR2-137: a field names leave and ?, and ? explains instead of becoming the value")
    void fieldNamesLeaveAndHelp(String type, String prompt) throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"form.one","operator":{"state":{"state_id":"form.one","kind":"operator_wait"},
                              "facts":{"summary":"One field"},
                              "links":[{"id":"submit","rel":"submit","method":"POST","preselected":true,
                                "params":{"name":"%s"}}]}}
                            """.formatted(type.replace(',', '|')), 7, false);
        var source = new RecordingSource(frame, completed());
        var writer = new StringWriter();

        var dialogue = dialogue(source, "\n?\nq\n", writer);

        assertThrows(StartPrompt.StartLeftException.class, dialogue::run);

        var shown = writer.toString();
        assertAll(
                            () -> assertTrue(shown.contains(prompt), shown),
                            () -> assertTrue(shown.contains("q) leave   ?   \u203a"), shown),
                            () -> assertTrue(shown.contains("Type the value and press Enter"), shown),
                            () -> assertTrue(source.sent.isEmpty(), source.sent.toString()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"enum[alpha,beta]", "list<enum[alpha,beta]>"})
    @DisplayName("CR2-326: an input a list does not offer is answered with every key that works")
    void listNamesEveryKey(String type) throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"form.one","operator":{"state":{"state_id":"form.one","kind":"operator_wait"},
                              "facts":{"summary":"One field"},
                              "links":[{"id":"submit","rel":"submit","method":"POST","preselected":true,
                                "params":{"name":"%s"}}]}}
                            """.formatted(type.replace(',', '|')), 7, false);
        var writer = new StringWriter();
        var input = Generators.letterStrings(8, 12).next();

        var dialogue = dialogue(new RecordingSource(frame, completed()), input + "\nq\n", writer);

        assertThrows(StartPrompt.StartLeftException.class, dialogue::run);

        assertTrue(writer.toString().contains(input + " is not offered here: "
                            + (type.startsWith("list") ? "Enter, 1-2, q, ?" : "1-2, q, ?")), writer.toString());
    }

    @Test
    @DisplayName("q leaves a typed parameter prompt without sending anything")
    void quitLeavesAParameterPrompt() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"form.one","operator":{"state":{"state_id":"form.one","kind":"operator_wait"},
                              "facts":{"summary":"One field"},
                              "links":[{"id":"submit","rel":"submit","method":"POST","preselected":true,
                                "params":{"name":"text"}}]}}
                            """, 7, false);
        var source = new RecordingSource(frame, completed());

        assertThrows(StartPrompt.StartLeftException.class,
                            () -> dialogue(source, "\nq\n", new StringWriter()).run());
        assertTrue(source.sent.isEmpty(), source.sent.toString());
    }

    @Test
    @DisplayName("the automatic run names each change link by its step")
    void automaticResultNamesEachChangeByItsStep() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"auto.result","operator":{"state":{"state_id":"auto.result","kind":"operator_wait"},
                              "facts":{"summary":"Everything is decided."},
                              "links":[{"id":"change:language","rel":"alt","method":"POST"},
                                {"id":"change:harness","rel":"alt","method":"POST"},
                                {"id":"change:roles","rel":"alt","method":"POST"},
                                {"id":"change:defaults","rel":"alt","method":"POST"},
                                {"id":"change:mystery","rel":"alt","method":"POST"},
                                {"id":"done","rel":"next","method":"POST","preselected":true}]}}
                            """, 7, false);
        var dialogue = dialogue(new FakeSource(frame), "", new StringWriter());

        assertAll(
                            () -> assertEquals("Change Language", dialogue.label(frame, "change:language")),
                            () -> assertEquals("Change Harnesses", dialogue.label(frame, "change:harness")),
                            () -> assertEquals("Change Roles", dialogue.label(frame, "change:roles")),
                            () -> assertEquals("Change Plans", dialogue.label(frame, "change:defaults")),
                            () -> assertEquals("Change mystery", dialogue.label(frame, "change:mystery")));
    }

    @Test
    @DisplayName("the primary link is asked as {action}? [Enter], ? explains every state with its title, and a later run has no [1/1]")
    void frameTextsFollowTheDesign() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"language.choose","operator":{"state":{"state_id":"language.choose","kind":"operator_wait"},
                              "facts":{"summary":"The interface and model languages run again","interface":"en","model":"same"},
                              "links":[{"id":"back","rel":"abort","method":"POST"},
                                {"id":"set","rel":"submit","method":"POST","preselected":true}]}}
                            """, 1, false);
        var source = new RecordingSource(frame, completed()).later();
        var writer = new StringWriter();
        dialogue(source, "?\n\n", writer).run();
        var output = writer.toString();

        assertAll(
                            () -> assertTrue(output.contains("Record this choice? [Enter]"), output),
                            () -> assertFalse(output.contains("[1/1]"), output),
                            () -> assertTrue(output.contains("The first language is the one plan-marshall speaks"), output),
                            () -> assertTrue(output.contains("b) back"), output),
                            () -> assertEquals("Language \u00b7 Change the languages again",
                                                dialogue(new FakeSource(frame).later(), "", new StringWriter()).stepLine(frame)));
    }

    @Test
    @DisplayName("a step_out link sends the client's fixed reason without asking the person")
    void stepOutCarriesTheFixedReason() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"language.choose","operator":{"state":{"state_id":"language.choose","kind":"operator_wait"},
                              "facts":{"summary":"Change the languages again","aspect":"language","interface":"en","model":"same"},
                              "links":[{"id":"step_out","rel":"abort","method":"POST",
                                  "params":{"reason":"text[1..2000]"}},
                                {"id":"set","rel":"submit","method":"POST","preselected":true}]}}
                            """, 1, false);
        var source = new RecordingSource(frame, completed()).later();
        var writer = new StringWriter();

        dialogue(source, "b\n", writer).run();

        var output = writer.toString();
        assertAll(
                            () -> assertEquals(List.of("step_out"), source.sent, output),
                            () -> assertEquals("Went back to the settings",
                                                source.bodies.getFirst().get("reason"), output),
                            () -> assertFalse(output.contains("Reason"), output));
    }

    @ParameterizedTest(name = "{0} draws {3} until {2} leads to {4}")
    @CsvSource(delimiter = ';', value = {
                        "change:language;language.choose;set;Change the languages again;auto.result",
                        "change:store;store.choose;set;Change the credential store again;auto.result",
                        "change:defaults;defaults.review;back;Change how plans run;settings.choose"})
    @DisplayName("a change opened from the automatic run's result draws the later run's title until the run returns from it")
    void aChangeOfTheResultDrawsTheLaterTitle(String change, String entered, String leaving, String title,
                        String left, @TempDir Path home) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            answerLinksFromTheResult(fixture, Map.of(change, entered, leaving, left));
            var context = new OperatorContext(fixture.environment(), home, true);
            var source = new OnboardingSource(context.runtime(true), context.gate());
            var dialogue = dialogue(source, "", new StringWriter());

            var result = source.fetch();
            var atTheResult = source.laterRun();
            var changed = source.choose(change);
            var inTheChange = source.laterRun();
            var shown = dialogue.title(changed);
            var returned = source.choose(leaving);

            assertAll(
                                () -> assertEquals("auto.result", result.stateId()),
                                () -> assertFalse(atTheResult, "the result itself is of the first run"),
                                () -> assertEquals(entered, changed.stateId()),
                                () -> assertTrue(inTheChange),
                                () -> assertEquals(title, shown),
                                () -> assertEquals(left, returned.stateId()),
                                () -> assertFalse(source.laterRun(), "the run returned from the change"));
        }
    }

    @Test
    @DisplayName("an aspect opened again from the settings a change of the result stepped out to is a later run as well")
    void anAspectOpenedFromTheSettingsAfterAChangeDrawsTheLaterTitle(@TempDir Path home) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            answerLinksFromTheResult(fixture, Map.of("change:language", LANGUAGE, "back", "settings.choose",
                                "reconfigure:language", LANGUAGE, "set", "settings.choose"));
            var context = new OperatorContext(fixture.environment(), home, true);
            var source = new OnboardingSource(context.runtime(true), context.gate());
            var dialogue = dialogue(source, "", new StringWriter());
            source.fetch();
            source.choose("change:language");
            source.choose("back");
            var atTheSettings = source.laterRun();

            var opened = source.choose("reconfigure:language");
            var inTheAspect = source.laterRun();
            var shown = dialogue.title(opened);
            source.choose("set");

            assertAll(
                                () -> assertFalse(atTheSettings, "the settings are no aspect's run"),
                                () -> assertTrue(inTheAspect),
                                () -> assertEquals("Change the languages again", shown),
                                () -> assertFalse(source.laterRun(), "the aspect returned to the settings"));
        }
    }

    @ParameterizedTest(name = "facts {0}: a later run {1}")
    @CsvSource(delimiter = ';', value = {
                        "{\"aspect\":\"language\"};true;Change the languages again",
                        "{\"aspect\":\" \"};false;Choose your languages",
                        "{};false;Choose your languages"})
    @DisplayName("a setup started again inside a change knows the later run by the aspect the state serves")
    void aSetupStartedAgainInsideAChangeDrawsTheLaterTitle(String facts, boolean later, String title,
                        @TempDir Path home) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            answerLinksFrom(fixture, LANGUAGE, facts, Map.of("set", "auto.result"));
            var context = new OperatorContext(fixture.environment(), home, true);
            var source = new OnboardingSource(context.runtime(true), context.gate());

            var fetched = source.fetch();
            var inTheAspect = source.laterRun();
            var shown = dialogue(source, "", new StringWriter()).title(fetched);
            source.choose("set");

            assertAll(
                                () -> assertEquals(later, inTheAspect),
                                () -> assertEquals(title, shown),
                                () -> assertFalse(source.laterRun(), "the result is of the first run"));
        }
    }

    /**
     * Lets the fixture's runtime stand in {@code auto.result} and answer each link with the state the
     * map names for it.
     *
     * @param fixture the runtime fixture
     * @param states  the state each link leads to
     */
    private static void answerLinksFromTheResult(RuntimeFixture fixture, Map<String, String> states)
                        throws IOException {
        answerLinksFrom(fixture, "auto.result", "{}", states);
    }

    /**
     * @param fixture    the runtime fixture
     * @param start      the state the runtime stands in
     * @param startFacts the facts that state serves, as a JSON object
     * @param states     the state each link leads to
     */
    private static void answerLinksFrom(RuntimeFixture fixture, String start, String startFacts,
                        Map<String, String> states) throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid()
                            + ",\"start_instant\":\"" + self.info().startInstant().orElseThrow() + "\"}");
        fixture.start((request, response) -> {
            var body = request.bodyText().isBlank() ? null : JsonTree.asObject(JsonTree.parse(request.bodyText()));
            var state = body == null ? start : states.get(JsonTree.string(body, "link"));
            response.json(200, ("{\"state\":\"%1$s\",\"operator\":{\"state\":{\"state_id\":\"%1$s\","
                                + "\"kind\":\"operator_wait\"},\"facts\":%2$s,\"links\":[]}}")
                                .formatted(state, body == null ? startFacts : "{}"));
        });
    }

    @Test
    @DisplayName("the language switch takes effect on the next state at once, and the Done frame carries the summary and command")
    void languageSwitchesAtOnceAndDoneFrameCarriesSummary() throws Exception {
        var language = StateDialogue.fromJson("""
                            {"state":"language.choose","operator":{"state":{"state_id":"language.choose","kind":"operator_wait"},
                              "facts":{"summary":"Choose your languages"},
                              "links":[{"id":"set","rel":"submit","method":"POST","preselected":true,
                                "params":{"language_interface":"enum[de|en]","language_model":"enum[same|en|de]"}}]}}
                            """, 7, false);
        var harness = new StateDialogue.Frame("harness.choose", "completed", 2, 7, null,
                            Map.of(), List.of(new StateDialogue.Link("choose", "next", true)));
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var reader = new BufferedReader(new StringReader("\n1 3\n\n"));
        var dialogue = new StateDialogue(new RecordingSource(language, harness, completed()), out, "en",
                            (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId));

        dialogue.run();

        assertTrue(writer.toString().contains("W\u00e4hle die Harnesses zum Eintragen"),
                            "the next state is drawn in the chosen language: " + writer);
        assertEquals("de", dialogue.locale());

        var done = new StateDialogue.Frame("onboard.completed", "completed", 7, 7, null,
                            Map.of("step_summaries", Map.of("1", "Deutsch, models English", "8", "Pull Request",
                                                "x", "Odd", "2", "unknown.value", "99", "Other")),
                            List.of());
        var content = String.join("\n", dialogue(new FakeSource(done), "", new StringWriter()).content(done));
        assertAll(
                            () -> assertTrue(content.contains("Deutsch, models English"), content),
                            () -> assertTrue(content.contains("Plans"), content),
                            () -> assertTrue(content.contains("Odd"), content),
                            () -> assertTrue(content.contains("99  Other"), content),
                            () -> assertFalse(content.contains("unknown.value"), content),
                            () -> assertTrue(content.contains("pm-operator project add"), content));
    }

    @Test
    @DisplayName("a language value the runtime refused with 200 does not switch the locale")
    void refusedLanguageChoiceDoesNotSwitchLocale() throws Exception {
        var language = StateDialogue.fromJson("""
                            {"state":"language.choose","operator":{"state":{"state_id":"language.choose","kind":"operator_wait"},
                              "facts":{"summary":"Choose your languages"},
                              "links":[{"id":"set","rel":"submit","method":"POST","preselected":true,
                                "params":{"language_interface":"enum[de|en]","language_model":"enum[same|en|de]"}}]}}
                            """, 7, false);
        var source = new RecordingSource(language, language);
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var reader = new BufferedReader(new StringReader("\n1\n1\nq\n"));
        var dialogue = new StateDialogue(source, out, "en",
                            (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId));

        assertThrows(StartPrompt.StartLeftException.class, dialogue::run);
        assertEquals("en", dialogue.locale());
    }

    @Test
    @DisplayName("state step labels name Plans without the plans aspect, keep unknown numbers, and refuse no prompts")
    void stepLabelsAndConstructorGuards() {
        var done = new StateDialogue.Frame("onboard.completed", "completed", 7, 7, null,
                            Map.of("step_summaries", Map.of("8", "Summary", "42", "Other")), List.of());
        var writer = new StringWriter();
        var out = new PrintWriter(writer, true);
        var aspects = List.of(OnboardingAspect.LANGUAGE);
        var dialogue = new StateDialogue(new FakeSource(done), out, "en", stateId -> null, aspects);
        var content = String.join("\n", dialogue.content(done));
        assertAll(
                            () -> assertTrue(content.contains("Plans"), content),
                            () -> assertTrue(content.contains("42"), content));
        var noPrompts = (Function<String, ChoicePrompt>) null;
        var noAspects = List.<OnboardingAspect>of();
        var source = new FakeSource(done);
        assertThrows(NullPointerException.class,
                            () -> new StateDialogue(source, out, "en", noPrompts, noAspects));
    }

    @Test
    @DisplayName("auto result items translate their aspect, reason and provider through the catalogue")
    void autoResultItemsTranslateTheirFields() {
        var frame = new StateDialogue.Frame("auto.result", "operator_wait", 0, 7, "Result",
                            Map.of("results", List.of(Map.of("aspect", "language", "reason", "asked",
                                                "provider", "github"))),
                            List.of());
        var content = String.join("\n", dialogue(new FakeSource(frame), "", new StringWriter()).content(frame));
        assertAll(
                            () -> assertTrue(content.contains("Language"), content),
                            () -> assertTrue(content.contains("you were asked"), content),
                            () -> assertTrue(content.contains("GitHub"), content));
    }

    @Test
    @DisplayName("an answer the runtime refuses because the state moved on re-reads the state and shows the new one")
    void refusedAnswerOfAMovedStateReReadsTheState() throws Exception {
        var failed = StateDialogue.fromJson("""
                            {"state":"providers.failed","operator":{"state":{"state_id":"providers.failed","kind":"operator_wait"},
                              "facts":{"summary":"A provider did not answer"},
                              "links":[{"id":"retry","rel":"next","method":"POST","preselected":true}]}}
                            """, 7, false);
        var review = StateDialogue.fromJson("""
                            {"state":"roles.review","operator":{"state":{"state_id":"roles.review","kind":"operator_wait"},
                              "facts":{"summary":"Review the roles"},
                              "links":[{"id":"accept","rel":"submit","method":"POST","preselected":true}]}}
                            """, 7, false);
        var sent = new ArrayList<String>();
        var reads = new ArrayList<String>();
        var source = new StateDialogue.Source() {
            private boolean moved;

            @Override
            public StateDialogue.Frame fetch() {
                var frame = moved ? review : failed;
                reads.add(frame.stateId());
                return frame;
            }

            @Override
            public StateDialogue.Frame choose(String linkId) throws IOException {
                sent.add(linkId);
                if ("retry".equals(linkId)) {
                    // The automatic move left the state while its prompt was open.
                    moved = true;
                    throw new OperatorRefusedException("onboard", ApiErrorCode.ACT_NOT_AVAILABLE);
                }
                return completed();
            }
        };
        var writer = new StringWriter();

        dialogue(source, "\n\n", writer).run();

        assertAll(
                            () -> assertEquals(List.of("retry", "accept"), sent,
                                                "the refused answer is not sent to another link of the new state"),
                            () -> assertEquals(List.of("providers.failed", "roles.review"), reads),
                            // The new state is drawn with its own title of the catalogue.
                            () -> assertTrue(writer.toString().contains("Give every role a harness and a model"),
                                                writer.toString()));
    }

    @Test
    @DisplayName("a refusal of a state that did not move ends the dialogue with the refusal")
    void refusedAnswerOfTheSameStateIsNotSwallowed() throws Exception {
        var review = StateDialogue.fromJson("""
                            {"state":"roles.review","operator":{"state":{"state_id":"roles.review","kind":"operator_wait"},
                              "facts":{"summary":"Review the roles"},
                              "links":[{"id":"accept","rel":"submit","method":"POST","preselected":true}]}}
                            """, 7, false);
        var source = new StateDialogue.Source() {
            @Override
            public StateDialogue.Frame fetch() {
                return review;
            }

            @Override
            public StateDialogue.Frame choose(String linkId) throws IOException {
                throw new OperatorRefusedException("onboard", ApiErrorCode.ACT_NOT_AVAILABLE);
            }
        };

        var asked = dialogue(source, "\n", new StringWriter());

        var refused = assertThrows(OperatorRefusedException.class, asked::run);

        assertEquals(ApiErrorCode.ACT_NOT_AVAILABLE, refused.code());
    }

    @Test
    @DisplayName("the speech role and the steward's proposal render and send their values through the contract")
    void speechRoleAndStewardProposalSendTheirValues() throws Exception {
        var propose = StateDialogue.fromJson("""
                            {"state":"roles.propose","operator":{"state":{"state_id":"roles.propose","kind":"operator_wait"},
                              "facts":{"summary":"The steward proposes 2 departures","departures":[
                                {"role":"qgate","class":"read_only","from":"OpenCode","to":"Claude Code","reason":"fast model"},
                                {"role":"refine","class":"read_only","from":"opus","to":"sonnet","reason":"loops back"}]},
                              "links":[{"id":"back","rel":"abort","method":"POST"},
                                {"id":"accept","rel":"submit","method":"POST","preselected":true,
                                 "params":{"reject":"list<enum[qgate|refine]>"}}]}}
                            """, 7, false);
        var source = new RecordingSource(propose, completed());
        var writer = new StringWriter();
        dialogue(source, "2\n\n", writer).run();
        var proposalOutput = writer.toString();

        var speech = StateDialogue.fromJson("""
                            {"state":"roles.speech-consent","operator":{"state":{"state_id":"roles.speech-consent","kind":"operator_wait"},
                              "facts":{"summary":"Allow these methods for dictation?","kind":"transcribe_browser"},
                              "links":[{"id":"no","rel":"alt","method":"POST"},
                                {"id":"yes_remember","rel":"alt","method":"POST"}]}}
                            """, 7, false);
        var speechSource = new RecordingSource(speech, completed());
        var speechWriter = new StringWriter();
        dialogue(speechSource, "r\n", speechWriter).run();
        var speechOutput = speechWriter.toString();

        assertAll(
                            () -> assertEquals(List.of("accept"), source.sent),
                            () -> assertEquals(List.of("refine"), source.bodies.getFirst().get("reject")),
                            () -> assertTrue(proposalOutput.contains("The steward proposes departures"),
                                                proposalOutput),
                            () -> assertTrue(proposalOutput.contains("Proposed departures"), proposalOutput),
                            () -> assertTrue(proposalOutput.contains("qgate"), proposalOutput),
                            () -> assertTrue(proposalOutput.contains("Accept these? [Enter]"),
                                                proposalOutput),
                            () -> assertEquals(List.of("yes_remember"), speechSource.sent),
                            () -> assertTrue(speechOutput.contains("Allow these methods for dictation?"),
                                                speechOutput),
                            () -> assertTrue(speechOutput.contains("r) yes, and don't ask again"),
                                                speechOutput),
                            () -> assertFalse(speechOutput.contains("y) yes"),
                                                "transcribe_browser is remembered only: " + speechOutput));
    }

    /**
     * A source that stays on the consent state when the operator answers no.
     */
    private static final class StaysOnNoSource implements StateDialogue.Source {
        private final StateDialogue.Source replay;

        StaysOnNoSource(StateDialogue.Source replay) {
            this.replay = replay;
        }

        @Override
        public StateDialogue.Frame fetch() throws IOException {
            return replay.fetch();
        }

        @Override
        public StateDialogue.Frame choose(String linkId) throws IOException {
            return replay.fetch();
        }
    }

    /** Small output helper for counting a produced line. */
    private static final class DialogueOutput {
        static int count(String text, String needle) {
            int count = 0;
            int index = 0;
            while ((index = text.indexOf(needle, index)) >= 0) {
                count++;
                index += needle.length();
            }
            return count;
        }
    }

    /**
     * A runtime that records both the link id and the values the state sent with it.
     */
    private static final class RecordingSource implements StateDialogue.Source {

        private final List<StateDialogue.Frame> frames;
        private boolean later;
        private final List<String> sent = new ArrayList<>();
        private final List<Map<String, Object>> bodies = new ArrayList<>();
        private int index;

        RecordingSource(StateDialogue.Frame... frames) {
            this.frames = List.of(frames);
        }

        /** @return this source, reporting its states as a later run of an aspect */
        RecordingSource later() {
            later = true;
            return this;
        }

        @Override
        public boolean laterRun() {
            return later;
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

    /**
     * A runtime whose linkless state advances on the next read, as a working state does.
     */
    private static final class WorkingSource implements StateDialogue.Source {

        private final List<StateDialogue.Frame> frames;
        private final List<String> sent = new ArrayList<>();
        private int index;

        WorkingSource(List<StateDialogue.Frame> frames) {
            this.frames = frames;
        }

        @Override
        public StateDialogue.Frame fetch() {
            var frame = frames.get(index);
            if (frame.links().isEmpty() && index < frames.size() - 1) {
                index++;
            }
            return frame;
        }

        @Override
        public StateDialogue.Frame choose(String linkId) {
            sent.add(linkId);
            index++;
            return frames.get(index);
        }
    }

    @Test
    @DisplayName("CC-126: Enter takes no link the runtime does not mark, and the state asks again")
    void enterTakesNoUnmarkedLink() throws Exception {
        var frame = StateDialogue.fromJson("""
                            {"state":"onboard.mode","links":{"auto":{"href":"/auto"},"begin":{"href":"/language"}}}
                            """, 8, false);
        var source = new FakeSource(frame, completed());
        var screen = new StringWriter();

        assertThrows(StartPrompt.StartLeftException.class, dialogue(source, "\nq\n", screen)::run);

        assertAll(
                            () -> assertEquals(List.of(), source.sent),
                            () -> assertFalse(screen.toString().contains("[Enter]"), screen.toString()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
                        "{\"error\":\"already_answered\",\"channel\":\"web\",\"answer\":\"Deutsch\"}|Answered in the web app: Deutsch",
                        "{\"error\":\"already_answered\",\"channel\":\"web\"}|Answered in the web app.",
                        "{\"error\":\"already_answered\"}|Answered in the other client."})
    @DisplayName("CC-037: a state answered in the other client says so and shows the new state, never an error")
    void answeredInTheOtherClientGoesOn(String refusal, String line) throws Exception {
        var source = new StateDialogue.Source() {
            private boolean answered;

            @Override
            public StateDialogue.Frame fetch() {
                return answered ? completed() : language();
            }

            @Override
            public StateDialogue.Frame choose(String linkId) throws IOException {
                answered = true;
                throw new OperatorRefusedException("onboard", new HttpResponse(409, "application/json",
                                    refusal.getBytes(StandardCharsets.UTF_8)));
            }
        };
        var screen = new StringWriter();

        var last = dialogue(source, "\n", screen).run();

        assertAll(
                            () -> assertEquals(COMPLETED, last.stateId()),
                            () -> assertTrue(screen.toString().contains(line), screen.toString()),
                            () -> assertTrue(screen.toString().contains("This machine is ready"), screen.toString()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"project.kit", "project.models"})
    @DisplayName("the kit and the models of a project have a title and an explanation in both languages")
    void kitAndModelsAreExplained(String state) {
        assertAll(Stream.of("en", "de").flatMap(locale -> Stream.of(".title", ".explain").map(part ->
                            () -> assertTrue(MessageCatalogue.hasKey(locale, state + part), locale + " " + state + part))));
    }

    @Test
    @DisplayName("CC-129: a paragraph is broken by the cells its characters take, as the views break theirs")
    void wrapCountsCells() {
        var text = String.join(" ", Collections.nCopies(6, "\u8a2d\u5b9a\u5b8c\u4e86"));

        var lines = StateDialogue.wrap(text, 20);

        assertAll(
                            () -> assertEquals(text, String.join(" ", lines)),
                            () -> assertEquals(3, lines.size(), lines.toString()),
                            () -> assertTrue(lines.stream().allMatch(line -> TuiLayout.displayWidth(line) <= 20), lines.toString()));
    }
}
