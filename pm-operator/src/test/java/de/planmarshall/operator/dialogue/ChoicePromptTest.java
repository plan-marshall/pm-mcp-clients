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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.planmarshall.operator.tui.TuiLayout;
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
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Size;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.operator.AsciiOutput;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.StartPrompt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Unit tests for {@link ChoicePrompt} covering every rule of CLI-UC-P-02 / PLAN-10:
 * <ul>
 *   <li>Choice selection by key, number, and range</li>
 *   <li>Enter takes preselection only when declared</li>
 *   <li>Enter without preselection re-asks and never falls through</li>
 *   <li>{@code ?} prints the dialogue explanation and {@code ?n} the item's explanation, both only
 *       where an explanation is declared</li>
 *   <li>{@code q} (and German {@code v}) leaves with "Left &lt;state&gt;. Nothing was sent."</li>
 *   <li>Unknown input re-asks with offered keys</li>
 *   <li>The chosen answer is echoed</li>
 *   <li>Consent and irreversible acts have no Enter default</li>
 *   <li>Options with consequences render in aligned two-column layout with {@code ←}</li>
 * </ul>
 */
@EnableGeneratorController
@DisplayName("ChoicePrompt strict choice dialogue rules")
class ChoicePromptTest {

    private static final String STATE = "control.pause";

    private ChoicePrompt createPrompt(String input, StringWriter out, String locale) {
        var reader = new BufferedReader(new StringReader(input));
        var writer = new PrintWriter(out);
        return new ChoicePrompt(reader, writer, locale, STATE);
    }

    @Test
    @DisplayName("rule 1: picks option by key")
    void picksByKey() {
        var out = new StringWriter();
        var prompt = createPrompt("now\n", out, "en");
        prompt.addChoice("now", "now", "stop now", "immediately", false);
        prompt.addChoice("task", "after the current task", "after task", "after current task finishes", true);

        var result = prompt.ask();
        assertNotNull(result);
        assertEquals("now", result.key());
    }

    @Test
    @DisplayName("rule 2: picks option by 1-based number")
    void picksByNumber() {
        var out = new StringWriter();
        var prompt = createPrompt("2\n", out, "en");
        prompt.addChoice("now", "now", "stop now", null, false);
        prompt.addChoice("task", "after the current task", "finish task", null, false);
        prompt.addChoice("phase", "after the current phase", "finish phase", null, false);

        var result = prompt.ask();
        assertNotNull(result);
        assertEquals("task", result.key());
    }

    @Test
    @DisplayName("rule 2: the chosen answer is echoed by the numbered choice prompt")
    void echoesTheAnswer() {
        var out = new StringWriter();
        var prompt = createPrompt("\n", out, "en");
        prompt.addChoice("now", "now", null, null, false);
        prompt.addChoice("task", "after the current task", null, null, true);

        prompt.ask();
        assertTrue(out.toString().contains("Chosen: after the current task"), out.toString());
    }

    @Test
    @DisplayName("rule 7: the leave message names the human label, never the state id")
    void leaveNamesTheLabel() {
        var out = new StringWriter();
        var prompt = createPrompt("q\n", out, "en").leaveLabel("the pause");
        prompt.addChoice("now", "now");

        assertThrows(StartPrompt.StartLeftException.class, prompt::ask);
        assertTrue(out.toString().contains("Left the pause. Nothing was sent."), out.toString());
        assertFalse(out.toString().contains(STATE), out.toString());
    }

    @Test
    @DisplayName("rule 3: picks multi-selection ranges and toggles")
    void picksMultiSelectionRanges() {
        var out = new StringWriter();
        var prompt = createPrompt("1-2\n\n", out, "en");
        prompt.addChoice("opt1", "Option 1");
        prompt.addChoice("opt2", "Option 2");
        prompt.addChoice("opt3", "Option 3");

        var results = prompt.askMulti();
        assertEquals(2, results.size());
        assertEquals("opt1", results.get(0).key());
        assertEquals("opt2", results.get(1).key());
    }

    @Test
    @DisplayName("rule 4: Enter takes declared preselection")
    void enterTakesDeclaredPreselection() {
        var out = new StringWriter();
        var prompt = createPrompt("\n", out, "en");
        prompt.addChoice("now", "now", "stop now", null, false);
        prompt.addChoice("task", "after the current task", "finish task", null, true);
        prompt.addChoice("phase", "after the current phase", "finish phase", null, false);

        var result = prompt.ask();
        assertNotNull(result);
        assertEquals("task", result.key());
        assertTrue(result.preselected());
    }

    @Test
    @DisplayName("rule 5: Enter without preselection is rejected and re-asks")
    void enterWithoutPreselectionReAsks() {
        var out = new StringWriter();
        // First Enter (rejected), then valid choice "1"
        var prompt = createPrompt("\n1\n", out, "en");
        prompt.addChoice("opt1", "Option 1");
        prompt.addChoice("opt2", "Option 2");

        var result = prompt.ask();
        assertEquals("opt1", result.key());
        var output = out.toString();
        assertTrue(output.contains("Enter does nothing here; type one of the keys."), output);
    }

    @Test
    @DisplayName("rule 6: ? prints dialogue explanation and re-asks without changing state")
    void questionMarkExplainsDialogue() {
        var out = new StringWriter();
        // First ?, then valid choice "1"
        var prompt = createPrompt("?\n1\n", out, "en");
        prompt.explanation("Pausing lets you inspect work safely before resuming.");
        prompt.addChoice("now", "now");

        var result = prompt.ask();
        assertEquals("now", result.key());
        var output = out.toString();
        assertTrue(output.contains("Pausing lets you inspect work safely before resuming."), output);
    }

    @Test
    @DisplayName("rule 7: ?n prints item n explanation and re-asks without changing state")
    void questionMarkNumberExplainsItem() {
        var out = new StringWriter();
        // First ?2, then valid choice "2"
        var prompt = createPrompt("?2\n2\n", out, "en");
        prompt.addChoice("now", "now", "immediate stop", "Withdraws running jobs immediately", false);
        prompt.addChoice("task", "after the current task", "clean boundary", "Lets active task finish its build", true);

        var result = prompt.ask();
        assertEquals("task", result.key());
        var output = out.toString();
        assertTrue(output.contains("Lets active task finish its build"), output);
    }

    @Test
    @DisplayName("rule 8a: q leaves with 'Left <state>. Nothing was sent.' in English")
    void qLeavesEnglish() {
        var out = new StringWriter();
        var prompt = createPrompt("q\n", out, "en");
        prompt.addChoice("1", "first");

        assertThrows(StartPrompt.StartLeftException.class, prompt::ask);
        var output = out.toString();
        assertTrue(output.contains("Left control.pause. Nothing was sent."), output);
    }

    @Test
    @DisplayName("rule 8b: v leaves with '<state> verlassen. Es wurde nichts gesendet.' in German")
    void vLeavesGerman() {
        var out = new StringWriter();
        var prompt = createPrompt("v\n", out, "de");
        prompt.addChoice("1", "erstes");

        assertThrows(StartPrompt.StartLeftException.class, prompt::ask);
        var output = out.toString();
        assertTrue(output.contains("Verlassen: control.pause. Es wurde nichts gesendet."), output);
    }

    @Test
    @DisplayName("rule 8c: the German leave message names the human label")
    void vLeavesGermanWithLabel() {
        var out = new StringWriter();
        var prompt = createPrompt("v\n", out, "de").leaveLabel("Das Abbrechen");
        prompt.addChoice("1", "erstes");

        assertThrows(StartPrompt.StartLeftException.class, prompt::ask);
        assertTrue(out.toString().contains("Verlassen: Das Abbrechen. Es wurde nichts gesendet."), out.toString());
    }

    @Test
    @DisplayName("rule 12b: a long consequence wraps into its column and never exceeds 80 columns")
    void wrapsLongConsequenceIntoItsColumn() {
        var out = new StringWriter();
        var prompt = createPrompt("1\n", out, "en");
        prompt.addChoice("now", "now",
                            "laufende Arbeit wird sofort zurueckgezogen; sie laeuft beim Start wieder", null, false);
        prompt.addChoice("task", "after the current task", "der laufende Task schliesst ab, dann haelt der Plan an",
                            null, true);

        prompt.ask();
        for (var line : out.toString().split("\n")) {
            assertTrue(line.length() <= 80, line.length() + ": " + line);
        }
        assertTrue(out.toString().contains("laeuft beim Start wieder"), out.toString());
    }

    @Test
    @DisplayName("rule 9: unknown input prints '{input} is not offered here: {offered}' and re-asks")
    void unknownInputReAsksWithOffered() {
        var out = new StringWriter();
        // Type 9 (unknown), then 1 (valid)
        var prompt = createPrompt("9\n1\n", out, "en");
        prompt.addChoice("now", "now");
        prompt.addChoice("task", "after the current task");

        var result = prompt.ask();
        assertEquals("now", result.key());
        var output = out.toString();
        assertTrue(output.contains("9 is not offered here: 1-2, q, ?"), output);
    }

    @Test
    @DisplayName("rule 9b: every prompt offers ?, and without an explanation it names the keys (CR2-137)")
    void questionMarkIsOfferedByEveryPrompt() {
        var without = new StringWriter();
        var title = Generators.letterStrings(8, 16).next() + "?";
        var plain = createPrompt("?\n1\n", without, "en").title(title);
        plain.addChoice("now", "now");
        assertEquals("now", plain.ask().key());
        assertTrue(without.toString().contains("Nothing more is explained here"), without.toString());

        var with = new StringWriter();
        var explained = createPrompt("9\n\n?\n1\n", with, "en");
        explained.explanation("The pause keeps the work ready to resume.");
        explained.addChoice("now", "now");
        assertEquals("now", explained.ask().key());
        assertTrue(with.toString().contains("9 is not offered here: 1, q, ?"), with.toString());
        assertTrue(with.toString().contains("Enter does nothing here"), with.toString());
        assertTrue(with.toString().contains("The pause keeps the work ready to resume."), with.toString());
    }

    @Test
    @DisplayName("rule 9d: the prompt line says what Enter takes, the numbers, how to leave and ? (CR2-137)")
    void promptLineNamesEveryKey() {
        var out = new StringWriter();
        var prompt = createPrompt("\n", out, "en");
        prompt.addChoice("now", "now", null, null, false);
        prompt.addChoice("task", "after the current task", null, null, true);
        prompt.addChoice("phase", "after the current phase", null, null, false);

        prompt.ask();

        assertTrue(out.toString().contains("after the current task? [Enter]   1-3   q) leave   ?   \u203a "),
                            out.toString());
    }

    @Test
    @DisplayName("rule 9e: the German prompt line names v, and no Enter where nothing is preselected (CR2-137)")
    void germanPromptLineWithoutPreselection() {
        var out = new StringWriter();
        var prompt = createPrompt("1\n", out, "de");
        prompt.addChoice("now", "jetzt");
        prompt.addChoice("task", "nach dem Task");

        prompt.ask();

        assertTrue(out.toString().lines().anyMatch(line -> line.startsWith("1-2   v) verlassen   ?   \u203a ")),
                            out.toString());
    }

    @Test
    @DisplayName("rule 9f: the offered keys name Enter where Enter works (CR2-326)")
    void offeredKeysNameEnter() {
        var out = new StringWriter();
        var typed = Generators.letterStrings(8, 12).next();
        var prompt = createPrompt(typed + "\n\n", out, "en");
        prompt.addChoice("now", "now", null, null, false);
        prompt.addChoice("task", "after the current task", null, null, true);

        prompt.ask();

        assertTrue(out.toString().contains(typed + " is not offered here: Enter, 1-2, q, ?"), out.toString());
    }

    @Test
    @DisplayName("rule 10a: consent has no Enter default and prints 'Type y or n.' when Enter is typed")
    void consentEnterPromptsTypeYn() {
        var out = new StringWriter();
        // First Enter (rejected), then y
        var prompt = createPrompt("\ny\n", out, "en");

        assertTrue(prompt.askConsent());
        var output = out.toString();
        assertTrue(output.contains("Type y or n."), output);
    }

    @Test
    @DisplayName("rule 10b: a consent offers ? also without an explanation, and names its keys")
    void consentWithoutExplanationSaysSo() {
        var out = new StringWriter();
        var prompt = createPrompt("?\ny\n", out, "en").title("End the plan?");

        assertTrue(prompt.askConsent());
        assertTrue(out.toString().contains("y) yes   n) no   q) leave   ?   \u203a "), out.toString());
        assertTrue(out.toString().contains("Nothing more is explained here"), out.toString());
    }

    @Test
    @DisplayName("rule 10c: consent Enter in German prints 'Gib j oder n ein.'")
    void consentGermanEnter() {
        var out = new StringWriter();
        // First Enter (rejected), then j
        var prompt = createPrompt("\nj\n", out, "de");

        assertTrue(prompt.askConsent());
        var output = out.toString();
        assertTrue(output.contains("Gib j oder n ein."), output);
    }

    @Test
    @DisplayName("rule 9c: a single choice offers '1', and an unknown item explanation says there is nothing")
    void singleChoiceOffersOneAndExplainsNothing() {
        var out = new StringWriter();
        var prompt = createPrompt("?9\n9\n1\n", out, "en");
        prompt.addChoice("only", "Only one");

        assertEquals("only", prompt.ask().key());
        assertTrue(out.toString().contains("Nothing more is explained here"), out.toString());
        assertTrue(out.toString().contains("9 is not offered here: 1, q, ?"), out.toString());
    }

    @Test
    @DisplayName("rule 11: consent accepts the language's keys, and nothing else")
    void consentAcceptedKeys() {
        var out1 = new StringWriter();
        var prompt1 = createPrompt("y\n", out1, "en");
        assertTrue(prompt1.askConsent());

        var out2 = new StringWriter();
        var prompt2 = createPrompt("j\n", out2, "de");
        assertTrue(prompt2.askConsent());

        var out3 = new StringWriter();
        var prompt3 = createPrompt("n\n", out3, "de");
        assertFalse(prompt3.askConsent());

        var out4 = new StringWriter();
        var prompt4 = createPrompt("r\nn\n", out4, "en");
        assertFalse(prompt4.askConsent());
        assertTrue(out4.toString().contains("r is not offered here: y, n, q, ?"), out4.toString());
    }

    @ParameterizedTest(name = "{0}: {1} grants nothing")
    @CsvSource(delimiter = '|', textBlock = """
                        en | j | y | y, n, q, ?
                        de | y | j | j, n, v, ?
                        """)
    @DisplayName("rule 11e: the other language's yes key grants no consent (CC-036)")
    void otherLanguagesKeyGrantsNothing(String locale, String foreign, String own, String offered) {
        var out = new StringWriter();
        var prompt = createPrompt(foreign + "\nn\n", out, locale);

        assertFalse(prompt.askConsent(), foreign + " is no yes in " + locale);
        assertTrue(out.toString().contains(offered), out.toString());
        assertTrue(createPrompt(own + "\n", new StringWriter(), locale).askConsent());
    }

    @Test
    @DisplayName("rule 11: a state consent takes the drawn keys only; the wire name of a choice agrees to nothing")
    void wireNameGrantsNothing() {
        var out = new StringWriter();
        var choices = List.of(new ChoicePrompt.StateChoice("yes", "ja", null, false),
                            new ChoicePrompt.StateChoice("no", "nein", null, false));

        assertEquals("no", createPrompt("yes\nn\n", out, "de").askStateConsent(choices), out.toString());
    }

    @ParameterizedTest(name = "{0}: {1} remembers nothing")
    @CsvSource(delimiter = '|', textBlock = """
                        en | m | j
                        de | r | y
                        """)
    @DisplayName("rule 11f: the other language's keys grant and remember nothing (CC-036)")
    void otherLanguagesKeyRemembersNothing(String locale, String remember, String yes) {
        var out = new StringWriter();
        var prompt = createPrompt(remember + "\n" + yes + "\nn\n", out, locale);

        assertEquals(ChoicePrompt.ConsentChoice.NO, prompt.askRememberableConsent(), out.toString());
    }

    @Test
    @DisplayName("rule 16: a number is no answer where the option carries a letter or Enter (CR2-205)")
    void numberIsNotOfferedWhereNoOptionCarriesIt() {
        var out = new StringWriter();
        var choices = List.of(new ChoicePrompt.StateChoice("record", "Record this choice", null, true),
                            new ChoicePrompt.StateChoice("back", "Back", "b", false));

        var chosen = createPrompt("1\n2\nb\n", out, "en").askState(choices, null);

        assertAll(
                            () -> assertEquals("back", chosen, "neither number stands at an option: " + out),
                            () -> assertTrue(out.toString().contains("1 is not offered here: Enter, b, q, ?"),
                                                out.toString()));
    }

    @Test
    @DisplayName("rule 17: a secret without a terminal is refused, never read with the echo on (CC-133)")
    void secretWithoutTerminalIsRefused(@TempDir Path tempDir) {
        var context = new OperatorContext(Map.of(), tempDir, false);
        var prompt = new ChoicePrompt(
                            new StartPrompt(context, new PrintWriter(new StringWriter()), "en", true),
                            "providers.credentials");

        assertThrows(StartPrompt.MissingInputException.class, () -> prompt.readSecretLine("Token"));
    }

    @Test
    @DisplayName("a long question and a long explanation break between their words, never inside one")
    void longSentencesBreakBetweenWords() {
        var words = IntStream.range(0, 30).mapToObj(_ -> Generators.letterStrings(4, 9).next()).toList();
        var sentence = String.join(" ", words);
        var out = new StringWriter();
        var prompt = createPrompt("?\ny\n", out, "en").title(sentence).explanation(sentence);

        assertTrue(prompt.askConsent());

        // The input is no terminal and echoes no line end: what follows a prompt stands on its row.
        var lines = out.toString().replace("\u203a ", "\u203a\n").lines().toList();
        assertAll(
                            () -> assertTrue(lines.stream().allMatch(line -> line.length() <= 80), out.toString()),
                            () -> assertTrue(String.join(" ", lines.stream().map(String::strip).toList())
                                                .contains(sentence), out.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.startsWith("  " + words.getFirst())),
                                                out.toString()));
    }

    @Test
    @DisplayName("rule 11b: a consent with an explanation offers ? and explains it")
    void consentWithExplanationOffersQuestionMark() {
        var out = new StringWriter();
        var prompt = createPrompt("?\ny\n", out, "en");
        prompt.explanation("Saying yes ends the work now.");

        assertTrue(prompt.askConsent());
        assertTrue(out.toString().contains("y) yes   n) no   q) leave   ?   \u203a "), out.toString());
        assertTrue(out.toString().contains("Saying yes ends the work now."), out.toString());
    }

    @Test
    @DisplayName("rule 11c: q leaves a consent, and an unknown German input offers the German keys")
    void consentLeavesAndOffersGermanKeys() {
        var leaving = new StringWriter();
        var quit = createPrompt("q\n", leaving, "en");
        assertThrows(StartPrompt.StartLeftException.class, quit::askConsent);
        assertTrue(leaving.toString().contains("Left control.pause. Nothing was sent."), leaving.toString());

        var out = new StringWriter();
        var prompt = createPrompt("x\nj\n", out, "de");
        assertTrue(prompt.askConsent());
        assertTrue(out.toString().contains("x wird hier nicht angeboten: j, n, v, ?"), out.toString());
    }

    @Test
    @DisplayName("rule 11d: an empty stream leaves the consent instead of blocking")
    void consentLeavesOnEndOfStream() {
        var out = new StringWriter();
        var prompt = createPrompt("", out, "en");

        assertThrows(StartPrompt.StartLeftException.class, prompt::askConsent);
        assertTrue(out.toString().contains("Nothing was sent."), out.toString());
    }

    @Test
    @DisplayName("rule 3b: an empty stream leaves the choice prompt")
    void leavesOnEndOfStream() {
        var out = new StringWriter();
        var prompt = createPrompt("", out, "en").leaveLabel("the pause");
        prompt.addChoice("now", "now");

        assertThrows(StartPrompt.StartLeftException.class, prompt::ask);
        assertTrue(out.toString().contains("Left the pause. Nothing was sent."), out.toString());
    }

    @Test
    @DisplayName("rule 3c: a read failure is reported, never swallowed")
    void readFailureIsReported() {
        var reader = new BufferedReader(new StringReader("")) {
            @Override
            public String readLine() throws IOException {
                throw new IOException("terminal gone");
            }
        };
        var prompt = new ChoicePrompt(reader, new PrintWriter(new StringWriter()), "en", STATE);
        prompt.addChoice("now", "now");

        var failure = assertThrows(IllegalStateException.class, prompt::ask);
        assertTrue(failure.getMessage().contains("terminal gone"), failure.getMessage());
    }

    @Test
    @DisplayName("rule 13: multi-selection toggles keys, ranges and numbers, and re-asks an unknown input")
    void multiSelectionTogglesAndReAsks() {
        var out = new StringWriter();
        var prompt = createPrompt("opt1\n9\n2 2\n3-3\na-b\nEnter\n\n", out, "en");
        prompt.addChoice("opt1", "Option 1");
        prompt.addChoice("opt2", "Option 2");
        prompt.addChoice("opt3", "Option 3");

        var results = prompt.askMulti();
        assertEquals(2, results.size());
        assertEquals("opt1", results.get(0).key());
        assertEquals("opt3", results.get(1).key());
        assertTrue(out.toString().contains("9 is not offered here: Enter, 1-3, q, ?"), out.toString());
        assertTrue(out.toString().contains("a-b is not offered here: Enter, 1-3, q, ?"), out.toString());
        assertTrue(out.toString().contains("Enter is not offered here: Enter, 1-3, q, ?"),
                            "the key is Enter, the typed word is an input nobody offered (CC-195): " + out);
    }

    @Test
    @DisplayName("rule 13b: multi-selection starts from its preselection, explains, and leaves on q")
    void multiSelectionPreselectionExplanationAndLeave() {
        var out = new StringWriter();
        var prompt = createPrompt("?\nq\n", out, "en").leaveLabel("the pause");
        prompt.explanation("Pick the plans to keep.");
        prompt.addChoice("now", "now", null, null, true);
        prompt.addChoice("task", "after the current task");

        assertThrows(StartPrompt.StartLeftException.class, prompt::askMulti);
        assertTrue(out.toString().contains("[\u2713] now"), out.toString());
        assertTrue(out.toString().contains("Pick the plans to keep."), out.toString());
        assertTrue(out.toString().contains("Left the pause. Nothing was sent."), out.toString());
    }

    @Test
    @DisplayName("rule 12: rendering options with consequences in aligned two-column layout with preselection arrow")
    void rendersTwoColumnOptionsWithConsequences() {
        var out = new StringWriter();
        var prompt = createPrompt("1\n", out, "en");
        prompt.title("Pause fix-relay?");
        prompt.addChoice("now", "now", "2 tasks withdrawn, 1 job stopped; they run again on start", null, false);
        prompt.addChoice("task", "after the current task", "implement · 4 min, build · 2 min finish", null, true);
        prompt.addChoice("phase", "after the current phase", "execute runs to its end: 3 of 7 tasks left", null, false);

        prompt.ask();
        var output = out.toString();
        assertTrue(output.contains("1) now"), output);
        assertTrue(output.contains("2) after the current task \u2190"), output);
        assertTrue(output.contains("2 tasks withdrawn, 1 job stopped;"), output);
        assertTrue(output.contains("on start"), output);
        assertTrue(output.contains("implement \u00b7 4 min, build \u00b7 2 min finish"), output);
    }

    @Test
    @DisplayName("rule 12: an ASCII marked option's two-cell arrow keeps the consequence column aligned")
    void asciiMarkedOptionPadsTheArrowCell() {
        var out = new StringWriter();
        var writer = AsciiOutput.of(new PrintWriter(out, true), Map.of("LANG", "C"));
        var prompt = new ChoicePrompt(new BufferedReader(new StringReader("1\n")), writer, "en", STATE);
        prompt.addChoice("now", "now", "first consequence", null, false);
        prompt.addChoice("task", "after the current task", "second consequence", null, true);

        prompt.ask();
        var lines = out.toString().lines().filter(line -> line.contains("consequence")).toList();
        var marked = lines.stream().filter(line -> line.contains("<-")).findFirst().orElseThrow();
        var unmarked = lines.stream().filter(line -> !line.contains("<-")).findFirst().orElseThrow();
        assertEquals(2, lines.size(), out.toString());
        assertEquals(marked.indexOf("second consequence"), unmarked.indexOf("first consequence"),
                            out.toString());
    }

    @Test
    @DisplayName("rule 14: a declared keep key renders below the choices and leaves without printing")
    void keepKeyRendersAndLeavesSilently() {
        var out = new StringWriter();
        var prompt = createPrompt("k\n", out, "en").keepKey("k) keep it running");
        prompt.addChoice("drain", "Stop when done", null, null, true);
        prompt.addChoice("now", "Stop now", null, null, false);

        assertThrows(ChoicePrompt.KeepException.class, prompt::ask);
        var output = out.toString();
        assertTrue(output.contains("k) keep it running"), output);
        assertFalse(output.contains("Nothing was sent."), output);
        assertFalse(output.contains("Chosen:"), output);
    }

    @Test
    @DisplayName("rule 14: the keep key is b in German from the catalogue and is offered with the other keys")
    void keepKeyIsGermanAndOffered() {
        var out = new StringWriter();
        var prompt = createPrompt("9\nb\n", out, "de").keepKey("b) lass sie laufen");
        prompt.addChoice("drain", "Wenn fertig", null, null, true);
        prompt.addChoice("now", "Jetzt", null, null, false);

        assertThrows(ChoicePrompt.KeepException.class, prompt::ask);
        var output = out.toString();
        assertTrue(output.contains("b) lass sie laufen"), output);
        assertTrue(output.contains("Enter, 1-2, b, v, ?"), output);
    }

    @Test
    @DisplayName("rule 15: a keyed prompt draws the bar of keys and answers it by key alone")
    void keyedPromptDrawsTheBarAndAnswersByKey() {
        var out = new StringWriter();
        var prompt = keyedPrompt("d\n", out, "en");

        var chosen = prompt.ask();
        var output = out.toString();
        assertEquals("d", chosen.key());
        assertTrue(output.contains("d) delete…   r) ask me again   i) ignore"), output);
        assertTrue(output.contains("q) leave"), output);
        assertFalse(output.contains("1) "), output);
        assertFalse(output.contains("Chosen:"), output);
    }

    @Test
    @DisplayName("rule 15: a keyed prompt rejects a number and offers its keys, never the numbers")
    void keyedPromptRejectsANumber() {
        var out = new StringWriter();
        var prompt = keyedPrompt("1\nd\n", out, "en");

        prompt.ask();
        var output = out.toString();
        assertTrue(output.contains("1 is not offered here: d, r, i, x, o, q, ?"), output);
    }

    @Test
    @DisplayName("rule 15: the German keyed bar names v as the leave key")
    void keyedPromptIsGerman() {
        var out = new StringWriter();
        var prompt = keyedPrompt("v\n", out, "de");

        assertThrows(StartPrompt.StartLeftException.class, prompt::ask);
        assertTrue(out.toString().contains("v) verlassen"), out.toString());
    }

    @Test
    @DisplayName("rule 15: the keyed bar wraps at 80 columns and never breaks a part")
    void keyedBarWrapsAtTheDialogueWidth() {
        var out = new StringWriter();
        var prompt = createPrompt("q\n", out, "en").keyed().leaveKeyLabel("leave");
        prompt.addChoice("d", "delete…");
        prompt.addChoice("r", "ask me again in some future days");
        prompt.addChoice("i", "ignore");
        prompt.addChoice("x", "leave items out");
        prompt.addChoice("o", "open");

        assertThrows(StartPrompt.StartLeftException.class, prompt::ask);
        var bar = out.toString().lines().filter(line -> line.contains(") ")).toList();
        assertTrue(bar.size() > 1, out.toString());
        bar.forEach(line -> assertTrue(line.length() <= 80, line));
        assertTrue(out.toString().contains("ask me again in some future days"), out.toString());
    }

    @Test
    @DisplayName("rule 15: under LANG=C the keyed bar measures the ASCII fallback before wrapping")
    void keyedBarRendersAsciiBeforeWrapping() throws Exception {
        var out = new StringWriter();
        var writer = AsciiOutput.of(new PrintWriter(out, true), Map.of("LANG", "C"));
        try (var terminal = new DumbTerminal("dumb", "dumb",
                                 new ByteArrayInputStream("x\n".getBytes(StandardCharsets.UTF_8)),
                                 new ByteArrayOutputStream(), StandardCharsets.UTF_8)) {
            terminal.setSize(Size.of(20, 24));
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var prompt = new ChoicePrompt(reader, writer, "de", STATE).keyed()
                                .leaveKeyLabel("verlassen");
            prompt.addChoice("x", "lass Eintr\u00e4ge aus");
            prompt.addChoice("y", "bleib");

            assertEquals("x", prompt.ask().key());

            var output = out.toString();
            var bar = output.lines().filter(line -> line.contains(") ")).toList();
            assertAll(
                                () -> assertTrue(output.contains("x) lass Eintraege"), output),
                                () -> assertTrue(output.contains("aus"), output),
                                () -> assertTrue(bar.stream().allMatch(line -> line.length() <= 20),
                                                    bar.toString()),
                                () -> assertFalse(output.contains("Eintr\u00e4ge"), output));
        }
    }

    @Test
    @DisplayName("rule 15: a part wider than the terminal is broken instead of left to autowrap")
    void keyedBarBreaksAnOversizedPart() {
        var chunked = ChoicePrompt.chunk("r) frag mich in einer wirklich sehr weit entfernten zukunft wieder", 16);

        var lines = chunked.lines().toList();
        assertTrue(lines.size() > 1, chunked);
        lines.forEach(line -> assertTrue(line.length() <= 16, line));
        assertEquals("zukunft wieder", lines.getLast());
    }

    @Test
    @DisplayName("rule 15: a part with no space inside the width is broken mid-word")
    void chunkBreaksMidWordWhenNoSpaceFits() {
        var chunked = ChoicePrompt.chunk("abcdefghij", 4);

        assertEquals(List.of("abcd", "efgh", "ij"), chunked.lines().toList());
    }

    @Test
    @DisplayName("rule 15: a state prompt offers and answers the keep key, explains with ?, and rejects Enter without a primary")
    void statePromptKeepNoPrimaryAndHelp() {
        var out = new StringWriter();
        var choices = List.of(new ChoicePrompt.StateChoice("now", "Now", null, false),
                            new ChoicePrompt.StateChoice("later", "Later", null, false));
        var prompt = createPrompt("?\n9\nk\n", out, "en").keepKey("k) keep it running");
        assertThrows(ChoicePrompt.KeepException.class,
                            () -> prompt.askState(choices, "k) keep it running"));
        var output = out.toString();
        assertAll(
                            () -> assertTrue(output.contains("Nothing more is explained here"), output),
                            () -> assertTrue(output.contains("k"), output),
                            () -> assertTrue(output.contains("9 is not offered here"), output));

        var enterOut = new StringWriter();
        var noPrimary = createPrompt("\n1\n", enterOut, "en");
        assertEquals("now", noPrimary.askState(choices, null));
        assertTrue(enterOut.toString().contains("Enter does nothing here; type one of the keys."),
                            enterOut.toString());
    }

    @Test
    @DisplayName("rule 11: a state consent explains on ?, lists custom keys and accepts them")
    void stateConsentHelpAndCustomKeys() {
        var out = new StringWriter();
        var prompt = createPrompt("?\nm\n", out, "en").explanation("Consent explained.");
        var choices = List.of(new ChoicePrompt.StateChoice("yes", "Yes", null, false),
                            new ChoicePrompt.StateChoice("no", "No", null, false),
                            new ChoicePrompt.StateChoice("maybe", "Maybe", "m", false),
                            new ChoicePrompt.StateChoice("extra", "Extra", null, false));

        assertEquals("maybe", prompt.askStateConsent(choices));
        var output = out.toString();
        assertAll(
                            () -> assertTrue(output.contains("Consent explained."), output),
                            () -> assertFalse(output.contains("Keys:"), output),
                            () -> assertTrue(output.contains("m) Maybe"), output));
    }

    @Test
    @DisplayName("rule 11: a state consent refuses --no-input before asking")
    void stateConsentNoInput(@TempDir Path tempDir) {
        var context = new OperatorContext(Map.of(), tempDir, false);
        var prompt = new ChoicePrompt(
                            new StartPrompt(context, new PrintWriter(new StringWriter()), "en", true),
                            "harness.consent");
        var choices = List.of(new ChoicePrompt.StateChoice("yes", "Yes", null, false));
        assertThrows(StartPrompt.MissingInputException.class,
                            () -> prompt.askStateConsent(choices));
    }

    @Test
    @DisplayName("a stream secret read leaves at EOF and reports a read failure; a prompted line leaves on q")
    void streamSecretAndPromptedLineBranches() {
        assertThrows(StartPrompt.StartLeftException.class,
                            () -> createPrompt("", new StringWriter(), "en").readSecretLine("Token"));
        var failing = new BufferedReader(new StringReader("")) {
            @Override
            public String readLine() throws IOException {
                throw new IOException("stream gone");
            }
        };
        var prompt = new ChoicePrompt(failing, new PrintWriter(new StringWriter()), "en", STATE);
        var failure = assertThrows(IllegalStateException.class, () -> prompt.readSecretLine("Token"));
        assertTrue(failure.getMessage().contains("stream gone"), failure.getMessage());
        assertThrows(StartPrompt.StartLeftException.class,
                            () -> createPrompt("q\n", new StringWriter(), "en").readPromptedLine("Name"));
    }

    @Test
    @DisplayName("a stream checks Ctrl+C without blocking, and reports not-ready input as no cancel")
    void streamCancelRequestedBranches() {
        assertFalse(createPrompt("x\n", new StringWriter(), "en").cancelRequested());
        assertTrue(createPrompt("\u0003\n", new StringWriter(), "en").cancelRequested());
        var neverReady = new BufferedReader(new StringReader("")) {
            @Override
            public boolean ready() throws IOException {
                return false;
            }
        };
        assertFalse(new ChoicePrompt(neverReady, new PrintWriter(new StringWriter()), "en", STATE)
                            .cancelRequested());
    }

    @Test
    @Timeout(10)
    @DisplayName("a working-state wait catches the interrupt signal without consuming typed-ahead input")
    void workingWaitInterruptAttributes() throws Exception {
        try (var terminal = new DumbTerminal(
                                 new ByteArrayInputStream("x".getBytes(StandardCharsets.UTF_8)),
                                 new ByteArrayOutputStream())) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var prompt = new ChoicePrompt(reader, new PrintWriter(new StringWriter(), true), "en", STATE);

            var watch = prompt.interruptAsKey();

            assertFalse(prompt.cancelRequested(), "typed-ahead input is not a cancellation");
            terminal.raise(Terminal.Signal.INT);
            assertTrue(prompt.cancelRequested(), "Ctrl+C reaches the working wait as a cancellation");
            prompt.restoreTerminal(watch);
            // Wait for JLine's pump to deliver the typed-ahead byte; a short timeout
            // expires under CI load before the pump thread runs.
            assertEquals('x', terminal.reader().peek(0L), "typed-ahead input stays for the next prompt");
        }
    }

    @Test
    @DisplayName("a terminal secret read does not echo and Ctrl+C interrupts it")
    void terminalSecretBranches() throws Exception {
        var rendered = new ByteArrayOutputStream();
        try (var terminal = new DumbTerminal(
                                 new ByteArrayInputStream("s3cret\n".getBytes(StandardCharsets.UTF_8)), rendered)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var prompt = new ChoicePrompt(reader, new PrintWriter(new StringWriter(), true), "en", STATE);
            assertEquals("s3cret", prompt.readSecretLine("Token"));
            assertFalse(rendered.toString(StandardCharsets.UTF_8).contains("s3cret"));
        }
        try (var terminal = new DumbTerminal(
                                 new ByteArrayInputStream("abc\u0003".getBytes(StandardCharsets.UTF_8)),
                                 new ByteArrayOutputStream())) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var prompt = new ChoicePrompt(reader, new PrintWriter(new StringWriter(), true), "en", STATE);
            assertThrows(StartPrompt.InterruptException.class, () -> prompt.readSecretLine("Token"));
        }
        try (var terminal = new DumbTerminal(
                                 new ByteArrayInputStream(new byte[0]),
                                 new ByteArrayOutputStream())) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var prompt = new ChoicePrompt(reader, new PrintWriter(new StringWriter(), true), "en", STATE);
            assertThrows(StartPrompt.StartLeftException.class, () -> prompt.readSecretLine("Token"));
        }
    }

    @Test
    @DisplayName("a percent sign in the text of a prompt stands on the terminal as it was written")
    void percentIsNoPattern() throws Exception {
        var action = Generators.letterStrings(4, 8).next() + " 100%done %{x%} 80%";
        var rendered = new ByteArrayOutputStream();
        try (var terminal = new DumbTerminal(new ByteArrayInputStream("\n".getBytes(StandardCharsets.UTF_8)), rendered)) {
            terminal.setSize(Size.of(160, 24));
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var out = new StringWriter();

            var prompt = new ChoicePrompt(reader, new PrintWriter(out, true), "en", STATE);
            prompt.addChoice("a", action, null, null, true);
            var given = prompt.ask();

            var shown = out + rendered.toString(StandardCharsets.UTF_8);
            assertAll(
                                () -> assertEquals("a", given.key(), shown),
                                () -> assertTrue(shown.contains(action + "? [Enter]"), shown));
        }
    }

    private ChoicePrompt keyedPrompt(String input, StringWriter out, String locale) {
        var prompt = createPrompt(input, out, locale).keyed().leaveKeyLabel("de".equals(locale) ? "verlassen" : "leave");
        prompt.addChoice("d", "delete…");
        prompt.addChoice("r", "ask me again");
        prompt.addChoice("i", "ignore");
        prompt.addChoice("x", "leave items out");
        prompt.addChoice("o", "open");
        return prompt;
    }

    @Test
    @DisplayName("CC-129: an oversized part is broken by the cells its characters take")
    void chunkCountsCells() {
        var lines = ChoicePrompt.chunk("\u8a2d\u5b9a\u5b8c\u4e86\u8a2d\u5b9a", 5).lines().toList();

        assertEquals(List.of("\u8a2d\u5b9a", "\u5b8c\u4e86", "\u8a2d\u5b9a"), lines);
    }

    @Test
    @DisplayName("CC-129: the consequences stand in one column behind labels of wide characters")
    void consequencesStandInOneColumn() {
        var out = new StringWriter();
        var prompt = createPrompt("1\n", out, "en");
        prompt.addChoice("wide", "\u8a2d\u5b9a\u5b8c\u4e86\u8a2d\u5b9a\u5b8c\u4e86\u8a2d\u5b9a\u5b8c\u4e86\u8a2d\u5b9a", "first consequence", null, false);
        prompt.addChoice("plain", "plain", "second consequence", null, false);

        prompt.ask();

        var columns = out.toString().lines().filter(line -> line.contains("consequence"))
                            .map(line -> TuiLayout.displayWidth(line.substring(0, line.indexOf(line.contains("first") ? "first" : "second"))))
                            .distinct().toList();
        assertEquals(1, columns.size(), out.toString());
    }

    @Test
    @DisplayName("CC-129: a row of the bar takes no more cells than the terminal has")
    void keyedBarCountsCells() {
        var out = new StringWriter();
        var prompt = createPrompt("a\n", out, "en").keyed();
        for (var key : List.of("a", "b", "c", "d")) {
            prompt.addChoice(key, "\u8a2d\u5b9a\u5b8c\u4e86\u8a2d\u5b9a\u5b8c\u4e86\u8a2d\u5b9a\u5b8c", null, key, false);
        }

        prompt.ask();

        assertTrue(out.toString().lines().allMatch(line -> TuiLayout.displayWidth(line) <= 80), out.toString());
    }
}
