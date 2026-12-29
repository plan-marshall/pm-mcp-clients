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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.EntryResource;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceKindOffer;
import de.planmarshall.api.start.SourceResource;
import de.planmarshall.api.start.SourceState;
import de.planmarshall.api.start.SourceTrust;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("the console and dialogue output under a non-UTF-8 locale")
@EnableGeneratorController
class AsciiOutputTest {

    private static boolean hasHighByte(String text) {
        return text.codePoints().anyMatch(codePoint -> codePoint > 0x7F);
    }

    @Test
    @DisplayName("renders every glyph through the ASCII table, the escape sequences included as they are")
    void rendersTheAsciiTable() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer, true), Map.of("LANG", "C"));

        out.println(Glyphs.CHECK + " done" + Glyphs.SEP + "runtime " + Glyphs.CHEVRON);
        out.flush();

        assertAll(
                            () -> assertEquals("+ done - runtime >\n", buffer.toString()),
                            () -> assertFalse(hasHighByte(buffer.toString()), buffer.toString()),
                            () -> assertTrue(buffer.toString().contains(" - "), buffer.toString())
        );
    }

    @Test
    @DisplayName("keeps the glyphs of a UTF-8 terminal, and takes a writer of printed lines as it is")
    void keepsUtf8() {
        var buffer = new StringWriter();
        var environment = Map.of("LANG", "en_US.UTF-8");

        var out = AsciiOutput.of(new PrintWriter(buffer, true), environment);
        out.println(Glyphs.CHECK + " done" + Glyphs.SEP + "runtime " + Glyphs.CHEVRON);
        out.flush();

        assertAll(
                            () -> assertEquals(Glyphs.CHECK + " done" + Glyphs.SEP + "runtime " + Glyphs.CHEVRON + "\n",
                                                buffer.toString()),
                            () -> assertFalse(AsciiOutput.isConverting(out)),
                            () -> assertSame(out, AsciiOutput.of(out, environment))
        );
    }

    @Test
    @DisplayName("leaves the SGR sequences of a role untouched and converts the text inside them")
    void keepsEscapes() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer, true), Map.of("LANG", "C"));

        out.print("\u001b[32m" + Glyphs.CHECK + "\u001b[0m");
        out.flush();

        assertEquals("\u001b[32m+\u001b[0m", buffer.toString());
    }

    @Test
    @DisplayName("a dialogue's prompt and its choices reach the screen in ASCII under LANG=C")
    void dialogueIsAscii() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer, true), Map.of("LANG", "C"));
        var prompt = new ChoicePrompt(
                            new BufferedReader(new StringReader("1\n")), out, "en", "state")
                            .title("Choose " + Glyphs.CHECK)
                            .addChoice("1", "keep " + Glyphs.SEP + "done")
                            .addChoice("2", "leave");

        var choice = prompt.ask();

        assertAll(
                            () -> assertEquals("1", choice.key()),
                            () -> assertFalse(hasHighByte(buffer.toString()), buffer.toString()),
                            () -> assertTrue(buffer.toString().contains("+"), buffer.toString())
        );
    }

    @Test
    @DisplayName("the prompt's question carries the place weight when the terminal allows it")
    void promptQuestionIsBold() {
        var buffer = new StringWriter();
        var prompt = new ChoicePrompt(new BufferedReader(new StringReader("1\n")), new PrintWriter(buffer, true),
                            "en", "state")
                            .style(Style.enabled())
                            .title("Choose one")
                            .addChoice("1", "keep")
                            .addChoice("2", "leave");

        prompt.ask();

        assertTrue(buffer.toString().contains("\u001b[1mChoose one\u001b[0m"), buffer.toString());
    }

    @Test
    @DisplayName("a refusal paints its title in the danger role and writes no high byte under LANG=C")
    void refusalIsDangerAndAscii() {
        var utf8 = new StringWriter();
        RefusalRenderer.render(new PrintWriter(utf8, true), "en", ApiErrorCode.CONFLICT, null, Map.of(),
                            Style.enabled());
        var ascii = new StringWriter();
        RefusalRenderer.render(AsciiOutput.of(new PrintWriter(ascii, true), Map.of("LANG", "C")), "en",
                            ApiErrorCode.CONFLICT, null, Map.of(), Style.enabled());

        assertAll(
                            () -> assertTrue(utf8.toString().contains("\u001b[31m" + Glyphs.CROSS),
                                                utf8.toString()),
                            () -> assertFalse(hasHighByte(ascii.toString()), ascii.toString()),
                            () -> assertTrue(TestText.plain(ascii.toString()).contains("x "), ascii.toString())
        );
    }

    @Test
    @DisplayName("a single-character write is converted as well")
    void singleCharacterWriteIsConverted() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer, true), Map.of("LANG", "C"));

        out.write(Glyphs.CHECK.charAt(0));
        out.print(Glyphs.CROSS.charAt(0));
        out.flush();

        assertEquals("+x", buffer.toString());
    }

    @Test
    @DisplayName("a machine-readable run bypasses the conversion: a JSON document is never glyph-substituted")
    void machineReadableKeepsTheWriter() {
        var buffer = new StringWriter();
        var writer = new PrintWriter(buffer, true);

        assertAll(
                            () -> assertSame(writer, AsciiOutput.of(writer, Map.of("LANG", "C"), true)),
                            () -> assertNotSame(writer, AsciiOutput.of(writer, Map.of("LANG", "C"), false))
        );
    }

    @Test
    @DisplayName("a machine-readable run unwraps an already-converting writer, as the console hands one over")
    void machineReadableUnwrapsAConvertingWriter() {
        var buffer = new StringWriter();
        var writer = new PrintWriter(buffer, true);
        var converting = AsciiOutput.of(writer, Map.of("LANG", "C"));

        var machineReadable = AsciiOutput.of(converting, Map.of("LANG", "C"), true);
        machineReadable.println(Glyphs.CROSS);
        machineReadable.flush();

        assertAll(
                            () -> assertSame(writer, machineReadable),
                            () -> assertEquals(Glyphs.CROSS + System.lineSeparator(), buffer.toString(),
                                                "the document keeps its glyphs")
        );
    }

    @Test
    @DisplayName("draws a QR code in ASCII under LANG=C and in the half blocks otherwise")
    void qrCodeIsAscii() {
        var ascii = QrCodeRenderer.render("https://example.test/pair", List.of("code"), true);
        var utf8 = QrCodeRenderer.render("https://example.test/pair", List.of("code"));

        assertAll(
                            () -> assertFalse(hasHighByte(ascii), ascii),
                            () -> assertTrue(ascii.contains("##"), ascii),
                            () -> assertTrue(hasHighByte(utf8), "the UTF-8 code keeps its half blocks"),
                            () -> assertEquals(utf8, QrCodeRenderer.render("https://example.test/pair", List.of("code"),
                                                false))
        );
    }

    @Test
    @DisplayName("StartRenderer renders sources and separators in ASCII under LANG=C")
    void startRendererIsAscii(@TempDir Path tempDir) {
        var buffer = new StringWriter();
        var env = Map.of("LANG", "C", "TERM", "dumb", "NO_COLOR", "1");
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env));
        var prompt = new StartPrompt(context, new PrintWriter(buffer, true), "en", true);
        var source = new SourceResource("s-1", SourceKind.DOCUMENTS, "doc/spec.adoc", null,
                            SourceState.STORED, SourceTrust.TRUSTED, null, null, List.of(), null, null,
                            List.of(), "sha256:x");
        var generatedTitle = Generators.letterStrings(4, 10).next();
        var offer = new SourceKindOffer(SourceKind.DESCRIPTION, true, null, Map.of());
        var entry = new EntryResource("E-1", EntryKind.PLAN, "pm-mcp-clients", StartState.SOURCES,
                            generatedTitle, "a-title", List.of(source), List.of(offer), true, true, null, null,
                            List.of(), null);
        var state = StartStateResource.of(entry, null, null, null, List.of());

        new StartRenderer(prompt).sources(state, 1, 2, "pm-mcp-clients", false);

        var rendered = buffer.toString();
        assertAll(
                            () -> assertFalse(hasHighByte(rendered), rendered),
                            () -> assertTrue(rendered.contains("[1/2] Sources - What the plan starts from"),
                                                rendered),
                            () -> assertTrue(rendered.contains("+  Documents"), rendered));
    }

    @Test
    @DisplayName("StartPrompt renders prompts and printAbove in ASCII under LANG=C")
    void startPromptIsAscii(@TempDir Path tempDir) {
        var buffer = new StringWriter();
        var termOut = new ByteArrayOutputStream();
        var env = Map.of("LANG", "C", "TERM", "dumb", "NO_COLOR", "1");
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                            () -> new DumbTerminal(
                                                new ByteArrayInputStream("ok\n".getBytes(StandardCharsets.UTF_8)), termOut),
                            null);
        var prompt = new StartPrompt(context, new PrintWriter(buffer, true), "en", false);

        prompt.above("  " + Glyphs.RUNNING + " working " + Glyphs.CHECK);
        prompt.raw(Glyphs.CHECK + " saved" + Glyphs.SEP + "ready");
        var answer = prompt.askInlineRaw("Choice" + StartPrompt.SUFFIX, "s", "n", null, null);

        var combined = buffer.toString() + termOut.toString(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertEquals("ok", answer),
                            () -> assertFalse(hasHighByte(combined), combined),
                            () -> assertTrue(combined.contains(">> working +"), combined),
                            () -> assertTrue(combined.contains("+ saved - ready"), combined),
                            () -> assertTrue(combined.contains("Choice   > "), combined));
    }

    @Test
    @DisplayName("StartDialogue renders plan add dialogue in ASCII under LANG=C")
    void startDialogueIsAscii(@TempDir Path tempDir) throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0).scenario(StandardScenarios.PROJECTS_AND_START).timing(MockTiming.ORDERED).build())) {
            var termOut = new ByteArrayOutputStream();
            var out = new StringWriter();
            var err = new StringWriter();
            var context = mockLangCContext(runtime, tempDir, "q\n", termOut);

            PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true),
                                "plan", "add", "--project", "pm-mcp-clients");

            var combined = out.toString() + termOut.toString(StandardCharsets.UTF_8);
            assertAll(
                                () -> assertFalse(hasHighByte(combined), combined),
                                () -> assertTrue(combined.contains("[1/2] Sources - What the plan starts from"),
                                                    combined),
                                () -> assertTrue(combined.contains("?   > "), combined));
        }
    }

    @Test
    @DisplayName("ConsolePrompt formats badges and prompt chevron in ASCII under LANG=C")
    void consolePromptIsAscii() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer, true), Map.of("LANG", "C"));

        out.print(ConsolePrompt.format("en", 1, null, false, new Style(false, false)));
        out.flush();

        var rendered = buffer.toString();
        assertAll(
                            () -> assertFalse(hasHighByte(rendered), rendered),
                            () -> assertEquals("pm !1 > ", rendered));
    }

    @Test
    @DisplayName("ReviewDialogue renders findings review in ASCII under LANG=C")
    void reviewDialogueIsAscii(@TempDir Path tempDir) throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0).scenario(StandardScenarios.RUNNING_WORK).timing(MockTiming.ORDERED).build())) {
            var termOut = new ByteArrayOutputStream();
            var out = new StringWriter();
            var err = new StringWriter();
            var context = mockLangCContext(runtime, tempDir, "q\n", termOut);

            PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true),
                                "epic", "findings", "relay-hardening");

            var combined = out.toString() + termOut.toString(StandardCharsets.UTF_8);
            assertAll(
                                () -> assertFalse(hasHighByte(combined), combined),
                                () -> assertTrue(combined.contains("findings review"), combined),
                                () -> assertTrue(combined.contains(" - "), combined),
                                () -> assertTrue(combined.contains("> "), combined));
        }
    }

    @Test
    @DisplayName("WorkActionDialogue renders plan action dialogue in ASCII under LANG=C")
    void workActionDialogueIsAscii(@TempDir Path tempDir) throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0).scenario(StandardScenarios.RUNNING_WORK).timing(MockTiming.ORDERED).build())) {
            var termOut = new ByteArrayOutputStream();
            var out = new StringWriter();
            var context = mockLangCContext(runtime, tempDir, "k\n", termOut);

            WorkActionDialogue.run(context, new PrintWriter(out, true), "plan", "fix-relay", "pause", false, null);

            var combined = out.toString() + termOut.toString(StandardCharsets.UTF_8);
            assertAll(
                                () -> assertFalse(hasHighByte(combined), combined),
                                () -> assertTrue(combined.contains("1) "), combined),
                                () -> assertTrue(combined.contains("  > "), combined));
        }
    }

    @Test
    @DisplayName("RuntimeActDialogue renders runtime stop dialogue in ASCII under LANG=C")
    void runtimeActDialogueIsAscii(@TempDir Path tempDir) throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0).scenario(StandardScenarios.REPORTS_AND_SYSTEM).timing(MockTiming.ORDERED).build())) {
            runtime.goToState("system.running");
            var termOut = new ByteArrayOutputStream();
            var out = new StringWriter();
            var err = new StringWriter();
            var context = mockLangCContext(runtime, tempDir, "k\n", termOut);

            PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), "runtime", "stop");

            var combined = out.toString() + termOut.toString(StandardCharsets.UTF_8);
            assertAll(
                                () -> assertFalse(hasHighByte(combined), combined),
                                () -> assertTrue(combined.contains("1) Stop when done <-"), combined),
                                () -> assertTrue(combined.contains("  > "), combined));
        }
    }

    @Test
    @DisplayName("WorkChatDialogue renders plan chat dialogue in ASCII under LANG=C")
    void workChatDialogueIsAscii(@TempDir Path tempDir) throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0).scenario(StandardScenarios.RUNNING_WORK).timing(MockTiming.ORDERED).build())) {
            var termOut = new ByteArrayOutputStream();
            var out = new StringWriter();
            var err = new StringWriter();
            var context = mockLangCContext(runtime, tempDir, "q\n", termOut);

            PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true),
                                "plan", "chat", "fix-relay");

            var combined = out.toString() + termOut.toString(StandardCharsets.UTF_8);
            assertAll(
                                () -> assertFalse(hasHighByte(combined), combined),
                                () -> assertTrue(combined.contains("Chat"), combined),
                                () -> assertTrue(combined.contains(" - "), combined),
                                () -> assertTrue(combined.contains("> "), combined));
        }
    }

    @Test
    @DisplayName("StateDialogue renders project setup state in ASCII under LANG=C")
    void stateDialogueIsAscii(@TempDir Path tempDir) throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0).scenario(StandardScenarios.PROJECTS_AND_START).timing(MockTiming.ORDERED).build())) {
            runtime.goToState("projects.being-added");
            var termOut = new ByteArrayOutputStream();
            var out = new StringWriter();
            var err = new StringWriter();
            var context = mockLangCContext(runtime, tempDir, "q\n", termOut);

            PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true),
                                "project", "setup", "cui-parent");

            var combined = out.toString() + termOut.toString(StandardCharsets.UTF_8);
            assertAll(
                                () -> assertFalse(hasHighByte(combined), combined),
                                () -> assertTrue(combined.contains("[2/10] Identity - The project's name"),
                                                    combined),
                                () -> assertTrue(combined.contains("Record this choice? [Enter]"), combined),
                                () -> assertTrue(combined.contains("  > "), combined));
        }
    }

    @Test
    @DisplayName("ConsoleNotice renders pushed event notices in ASCII under LANG=C")
    void consoleNoticeIsAscii() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer, true), Map.of("LANG", "C"));

        out.println(ConsoleNotice.formatPairedNotice("Firefox"));
        out.println(ConsoleNotice.formatHoldNotice("stalled", "fix-relay", "check " + Glyphs.CROSS));
        out.println(ConsoleNotice.formatQuestion("Q-7", "plan fix-relay", "Which port?", "Pick 1 or 2", "1"));
        out.flush();

        var rendered = buffer.toString();
        assertAll(
                            () -> assertFalse(hasHighByte(rendered), rendered),
                            () -> assertTrue(rendered.contains("+ Paired: Firefox"), rendered),
                            () -> assertTrue(rendered.contains("<> Plan fix-relay stalled: check x"), rendered),
                            () -> assertTrue(rendered.contains("<> Question Q-7 - plan fix-relay - Which port?"),
                                                rendered));
    }

    @Test
    @DisplayName("Glyphs maps the pencil note marker to '*' as documented in 03-dialogues.adoc")
    void glyphsFallbackMatchesPencilNoteMarkerInDesignDoc() {
        assertEquals("*", Glyphs.ascii("\u270e"));
    }

    @Test
    @DisplayName("the ASCII locale transliterates German umlauts and the UTF-8 locale keeps them")
    void umlautsFollowTheAsciiMode() {
        assertAll(
                            () -> assertEquals("Die Runtime laeuft nicht",
                                                AsciiOutput.text(Map.of("LANG", "C"), "Die Runtime l\u00e4uft nicht")),
                            () -> assertEquals("Die Runtime l\u00e4uft nicht",
                                                AsciiOutput.text(Map.of("LANG", "de_DE.UTF-8"),
                                                                    "Die Runtime l\u00e4uft nicht"))
        );
    }

    private static OperatorContext mockLangCContext(MockRuntime runtime, Path tempDir, String input,
                        ByteArrayOutputStream terminalOut) throws Exception {
        var stateDir = runtime.paths().stateDir();
        Files.createDirectories(stateDir);
        var self = ProcessHandle.current();
        Files.writeString(stateDir.resolve("runtime.json"),
                            "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                                                + self.info().startInstant().orElseThrow() + "\"}");
        Files.writeString(stateDir.resolve("control.token"), "mock-token");
        var env = new HashMap<>(runtime.environment());
        env.remove("LC_ALL");
        env.remove("LC_CTYPE");
        env.remove("LC_MESSAGES");
        env.put("LANG", "C");
        env.put("TERM", "dumb");
        env.put("NO_COLOR", "1");
        return new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                            () -> new DumbTerminal(
                                                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)), terminalOut),
                            null);
    }
}
