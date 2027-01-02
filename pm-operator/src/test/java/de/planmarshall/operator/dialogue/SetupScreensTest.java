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

import static de.planmarshall.operator.dialogue.SetupScreens.READY;
import static de.planmarshall.operator.dialogue.SetupScreens.STEPS;
import static de.planmarshall.operator.dialogue.SetupScreens.content;
import static de.planmarshall.operator.dialogue.SetupScreens.dialogue;
import static de.planmarshall.operator.dialogue.SetupScreens.run;
import static de.planmarshall.operator.dialogue.SetupScreens.state;
import static de.planmarshall.operator.dialogue.SetupScreens.states;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.Set;
import java.util.TreeSet;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.StartPrompt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What the setup prints and sends at the states the mock itself serves: every frame here is read from its
 * scenario, so a test cannot pass on a frame no runtime reports.
 */
@EnableGeneratorController
@DisplayName("the screens of the setup, over the mock's own states")
class SetupScreensTest {

    private static final String REVIEW = "roles.review";

    private static List<String> choiceRows(String id, String label, int count) throws IOException {
        var lines = content(id, "en");
        var from = lines.indexOf(label);
        return lines.subList(from, from + count);
    }

    @Nested
    @DisplayName("no list prints a raw name of the wire")
    class WireNames {

        /** A name with an underscore, and a placeholder of the catalogue. */
        private static final Pattern RAW = Pattern.compile("[{}]|(?<![\\w/.-])[a-z]{1,40}_[a-z_]");
        /** A name of one word that stands where a label stands, before its value. */
        private static final Pattern LABEL = Pattern.compile("(?:^|   )([a-z]+) \\S");

        @ParameterizedTest
        @ValueSource(strings = {"en", "de"})
        @DisplayName("in any state of the setup, in both languages")
        void noStatePrintsAWireName(String locale) throws Exception {
            var raw = new ArrayList<String>();
            var printed = 0;
            var names = new TreeSet<String>();
            states().values().forEach(frame -> addNames(frame.facts(), names));
            // Two names are words of both languages' texts themselves, which the catalogue writes before a value.
            names.removeAll(List.of("version", "variant"));
            for (var id : states().keySet()) {
                for (var line : content(id, locale)) {
                    printed++;
                    if (RAW.matcher(line).find() || LABEL.matcher(line).results().anyMatch(label -> names.contains(label.group(1)))) {
                        raw.add(id + ": " + line);
                    }
                }
            }

            assertEquals(List.of(), raw);
            assertTrue(printed > 150, "the states were read, lines: " + printed);
        }

        /** The names of one word of every fact the states report, at every depth. */
        private static void addNames(Object value, Set<String> names) {
            if (value instanceof Map<?, ?> map) {
                map.forEach((name, inner) -> {
                    names.add(String.valueOf(name));
                    addNames(inner, names);
                });
            } else if (value instanceof List<?> list) {
                list.forEach(inner -> addNames(inner, names));
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {"en", "de"})
        @DisplayName("no separator stands before two blanks")
        void noDoubleBlank(String locale) throws Exception {
            var doubled = new ArrayList<String>();
            for (var id : states().keySet()) {
                content(id, locale).stream().filter(line -> line.contains("\u00b7  ")).forEach(doubled::add);
            }

            assertEquals(List.of(), doubled);
        }

        @Test
        @DisplayName("a model goes by its id and its harness by its name")
        void modelsGoByIdAndHarnessName() throws Exception {
            assertEquals(List.of("Models", "1) [x] opus-5.5   Claude Code", "2) [x] sonnet-5.5   Claude Code",
                                                    "3) [x] qwen-coder-32b   OpenCode"),
                                choiceRows("catalogue.select", "Models", 4));
        }

        @Test
        @DisplayName("the providers say their variant and whether a token is missing")
        void providersSayTheirVariant() {
            assertAll(
                                () -> assertEquals(List.of("Providers",
                                                                        "1) [x] GitHub   \u2713 available   variant gh   \u2713 token stored",
                                                                        "GitLab   \u2717 not available",
                                                                        "2) [x] SonarCloud   \u2713 available   \u2717 token missing"),
                                                    content("providers.select", "en")),
                                () -> assertEquals("2) [x] SonarCloud   \u2713 verf\u00fcgbar   \u2717 Token fehlt",
                                                    content("providers.select", "de").getLast()));
        }

        @Test
        @DisplayName("the review of the setup numbers the steps and says what each recorded")
        void summaryNumbersTheSteps() throws Exception {
            assertEquals(List.of("Aspects", "1) Language   Deutsch, models English",
                                "3) Harnesses   Claude Code 2.4.1 (default), OpenCode 1.9.0",
                                "4) Models   4 models on 2 harnesses"), content("onboard.summary", "en").subList(0, 4));
        }
    }

    @Nested
    @DisplayName("roles.review")
    class Roles {

        @ParameterizedTest
        @CsvSource({"en, Assign the 1 open role first, e) adjust roles", "de, Zuerst 1 offene Rolle zuweisen, i) passe Rollen an"})
        @DisplayName("Enter accepts nothing while a role is open, and the prompt says what to do first")
        void enterAcceptsNothing(String locale, String lead, String adjust) throws Exception {
            var source = new SetupScreens.Served(state(REVIEW), READY);

            var screen = run(source, locale, "\n\n");

            assertAll(
                                () -> assertEquals(List.of(), source.sent, screen),
                                () -> assertTrue(screen.contains(lead), screen),
                                () -> assertTrue(screen.contains(adjust), screen),
                                () -> assertFalse(screen.contains("[Enter]"), screen));
        }

        @Test
        @DisplayName("the open role gets a model there, one departure is accepted and one rejected, in one answer")
        void decidesInOneAnswer() throws Exception {
            var source = new SetupScreens.Served(state(REVIEW), READY);

            var screen = run(source, "en", "e\n\n2\n1\n1\n2\n\n");

            assertAll(
                                () -> assertEquals(List.of("accept"), source.sent, screen),
                                () -> assertEquals(Map.of(
                                                                        "departures", List.of(Map.of("role", "qgate", "decision", "accept"),
                                                                                            Map.of("role", "refine", "decision", "reject")),
                                                                        "roles", List.of(Map.of("role", "screener", "harness_id", "opencode",
                                                                                            "model_id", "qwen-coder-32b", "effort", ""))),
                                                    source.bodies.getFirst()),
                                () -> assertTrue(screen.contains("2) refine \u00b7 rejected"), screen),
                                () -> assertTrue(screen.contains("Save 5 roles? [Enter]"), screen));
        }

        @Test
        @DisplayName("a later run asks for the departures too, and says what Enter takes")
        void laterRunDecidesTheDeparture() throws Exception {
            var source = new SetupScreens.Served(state("roles.review@later-proposed"), READY);
            source.later = true;

            var screen = run(source, "en", "1\n1\n1\n\n");

            assertAll(
                                () -> assertEquals(List.of("set"), source.sent, screen),
                                () -> assertEquals(Map.of("departures", List.of(Map.of("role", "outline", "decision", "reject"))),
                                                    source.bodies.getFirst()),
                                () -> assertTrue(screen.contains("Accept the departure? [Enter]   1) accept or reject"), screen),
                                () -> assertTrue(screen.contains("1) outline \u00b7 accepted"), screen),
                                () -> assertTrue(screen.contains("Accept 0, reject 1? [Enter]"), screen));
        }

        @Test
        @DisplayName("a role the verb puts back begins with its departure rejected, and Enter records that")
        void rolePutBackBeginsRejected() throws Exception {
            var source = new SetupScreens.Served(
                                RolesReview.begun(state("roles.review@later-proposed"), "outline"::equals, Map.of()), READY);
            source.later = true;

            var screen = run(source, "en", "\n");

            assertAll(
                                () -> assertTrue(screen.contains("Accept 0, reject 1? [Enter]"), screen),
                                () -> assertFalse(screen.contains("put_back"), screen),
                                () -> assertEquals(Map.of("departures", List.of(Map.of("role", "outline", "decision", "reject"))),
                                                    source.bodies.getFirst(), screen));
        }

        @Test
        @DisplayName("accepting a departure takes back the assignment the role was given by hand")
        void acceptingTakesTheAssignmentBack() throws Exception {
            var source = new SetupScreens.Served(state("roles.review@later-proposed"), READY);

            var screen = run(source, "en", "e\n1\n1\n1\n3\n1\n\n");

            assertAll(
                                () -> assertTrue(screen.contains("1) outline \u00b7 accepted"), screen),
                                () -> assertEquals(List.of(Map.of("departures", List.of(Map.of("role", "outline", "decision", "accept")))),
                                                    source.bodies, screen));
        }

        @Test
        @DisplayName("accepting a departure takes back the assignment an option gave the role")
        void acceptingTakesTheAssignmentOfAnOptionBack() throws Exception {
            var given = Map.<String, Object>of("harness_id", "claude", "model_id", "opus-5.5", "effort", "low");
            var source = new SetupScreens.Served(RolesReview.begun(state("roles.review@later-proposed"), "outline"::equals,
                                Map.of("outline", given)), READY);

            var screen = run(source, "en", "1\n\n");

            assertEquals(List.of(Map.of("departures", List.of(Map.of("role", "outline", "decision", "accept")))),
                                source.bodies, screen);
        }

        @Test
        @DisplayName("a role whose rejected departure leaves it without a model is open, whatever its row shows")
        void rejectedDepartureOpensTheRole() throws Exception {
            var model = Generators.letterStrings(4, 9).next();
            var departure = Map.of("harness_id", "claude", "model_id", model, "effort", "low");
            var role = new LinkedHashMap<String, Object>(departure);
            role.putAll(Map.of("role", "screener", "origin", "steward", "default", Map.of(), "departure", departure));
            var review = new StateDialogue.Frame(REVIEW, "operator_wait", 5, STEPS, null, Map.of("roles", List.of(role),
                                                    "models", List.of(Map.of("harness_id", "claude", "model_id", model))),
                                List.of(new StateDialogue.Link("accept", "submit", true)));
            var source = new SetupScreens.Served(review, READY);

            var screen = run(source, "en", "1\n\n");

            assertAll(
                                () -> assertEquals(List.of(), source.sent, screen),
                                () -> assertTrue(screen.contains("Assign the 1 open role first"), screen),
                                () -> assertTrue(run(new SetupScreens.Served(review), "en", "1\ne\nq\n").contains("1) screener \u00b7 no harness"), screen),
                                () -> assertEquals(List.of("screener"), RolesReview.openRoles(review, _ -> false)),
                                () -> assertEquals(List.of(), RolesReview.openRoles(review, _ -> true)));
        }

        @Test
        @DisplayName("a range names several roles, and a number no role has is refused")
        void rangesNameRoles() throws Exception {
            var source = new SetupScreens.Served(state(REVIEW), READY);

            var screen = run(source, "en", "e\n9\n1-2 5\n1\n2\n3\n\n");

            assertAll(
                                () -> assertTrue(screen.contains("9 is not offered here"), screen),
                                () -> assertEquals(List.of("outline", "implement", "screener"),
                                                    ((List<?>) source.bodies.getFirst().get("roles")).stream()
                                                                        .map(row -> ((Map<?, ?>) row).get("role")).toList(), screen),
                                () -> assertTrue(screen.contains("5) screener \u00b7 Claude Code \u00b7 sonnet-5.5 \u00b7 medium"), screen));
        }

        @Test
        @DisplayName("a run without input names the open role instead of the act")
        void noInputNamesTheOpenRole(@TempDir Path home) throws Exception {
            var out = new PrintWriter(new StringWriter(), true);
            var start = new StartPrompt(new OperatorContext(Map.of(), home, false), out, "en", true);
            var dialogue = new StateDialogue(new SetupScreens.Served(state(REVIEW)), out, "en", stateId -> new ChoicePrompt(start, stateId));

            var missing = assertThrows(StartPrompt.MissingInputException.class, dialogue::run);

            assertTrue(missing.getMessage().contains("Assign the 1 open role first"), missing.getMessage());
        }

        @Test
        @DisplayName("a departure shows what it replaces behind the arrow, here and at the proposal")
        void arrowsPointToTheProposal() {
            assertAll(
                                () -> assertTrue(content(REVIEW, "en").contains("1) qgate \u00b7 reads only \u00b7 OpenCode \u00b7 "
                                                                        + "qwen-coder-32b \u2190 Claude Code \u00b7 sonnet-5.5 \u00b7 medium"),
                                                    content(REVIEW, "en").toString()),
                                () -> assertTrue(content("roles.propose", "en").contains(
                                                                        "2) refine   reads only   Claude Code \u00b7 opus-5.5 \u2190 Claude Code \u00b7 sonnet-5.5"),
                                                    content("roles.propose", "en").toString()));
        }

        @Test
        @DisplayName("the outcome of the steward's job is no act of the operator")
        void jobOutcomeIsNoAct() throws Exception {
            assertEquals(List.of(), state("roles.propose").links());
        }
    }

    @Nested
    @DisplayName("the client's own words")
    class OwnWords {

        @Test
        @DisplayName("no harness found names what was searched, where, and how to install one")
        void noHarnessNamesTheSearch() {
            assertAll(
                                () -> assertEquals(List.of("Looked for claude, opencode, codex, agy in your PATH, ~/.local/bin, "
                                                    + "/Applications, /opt/homebrew/bin. Nothing was found.",
                                                    "Install one of them, then check again:",
                                                    "Claude Code   docs.anthropic.com/en/docs/claude-code/setup",
                                                    "OpenCode   opencode.ai/docs/"), content("harness.none", "en")),
                                () -> assertTrue(content("harness.none", "de").getFirst().startsWith("Nach claude, opencode, codex, agy wurde gesucht"),
                                                    content("harness.none", "de").toString()));
        }

        @Test
        @DisplayName("a failed verification is titled in the client's language and shows stage, cause and fix")
        void verificationShowsTheFailedStage() throws Exception {
            var frame = state("harness.verify-profile");

            var title = dialogue(new SetupScreens.Served(frame), "de", "", new StringWriter()).title(frame);

            assertAll(
                                () -> assertFalse(title.contains("Verifying"), title),
                                () -> assertTrue(title.contains("Aider"), title),
                                () -> assertTrue(content("harness.verify-profile", "en").containsAll(List.of(
                                                                        "\u2713  identity  passed", "\u2717  usage  failed",
                                                                        "\u2717  usage  no cache figures were reported",
                                                                        "\u2192 name the field that carries the cache figures")),
                                                    content("harness.verify-profile", "en").toString()));
        }

        @Test
        @DisplayName("each store says what speaks for it")
        void storesSayWhy() throws Exception {
            assertEquals(List.of("1) macOS Keychain   \u2605 recommended   \u2190",
                                                    "The system keeps them encrypted and unlocks them with your login; no program reads them from a file.",
                                                    "2) Files in ~/.plan-marshall-mcp/credentials/",
                                                    "Every program you run can read them (mode 0600). Works everywhere, also without a desktop session.",
                                                    "The choice holds until you change it; a change moves the tokens and never leaves a copy behind."),
                                content("store.choose", "en"));
        }

        @Test
        @DisplayName("the enrolment shows each digest, short in the row and in full on ?n")
        void digestIsShown() throws Exception {
            var source = new SetupScreens.Served(state("harness.confirm"), READY);

            var screen = run(source, "en", "?2\n?7\n");

            assertAll(
                                () -> assertTrue(screen.replaceAll("\\s+", " ").contains("SHA-256 9f2c7d\u20261641ab"), screen),
                                () -> assertTrue(screen.contains("?1 shows it in full"), screen),
                                () -> assertTrue(screen.contains("3b7e5a90c1d24f68b7a3e2d1c0f9e8d7a6b5c4d3e2f1a0b9c8d7e6f5a4b30c92"), screen),
                                () -> assertTrue(screen.contains("?7 is not offered here"), screen));
        }

        @ParameterizedTest
        @ValueSource(strings = {"wait.choose", "wait.check", "wait.moved", "settings.choose", "auto.result"})
        @DisplayName("CR2-246: a state outside the steps of the setup shows no counter")
        void stateWithoutAStepShowsNoCounter(String id) throws Exception {
            var frame = SetupScreens.stateAfter(id, 6);

            var line = dialogue(new SetupScreens.Served(frame), "en", "", new StringWriter()).stepLine(frame);

            assertFalse(line.contains("["), line);
        }

        @ParameterizedTest
        @CsvSource({"en, no method allowed", "de, keine Methode erlaubt"})
        @DisplayName("dictation nobody allowed is not called off")
        void dictationIsNotOff(String locale, String words) {
            var none = new StateDialogue.Frame(REVIEW, "operator_wait", 5, STEPS, null, Map.of("speech", Map.of("methods", List.of())),
                                List.of(new StateDialogue.Link("speech", "alt", false)));

            var line = SpeechDialogue.overviewLine(locale, none);

            assertTrue(line != null && line.endsWith(words), line);
        }
    }

    @Nested
    @DisplayName("finished work")
    class FinishedWork {

        @ParameterizedTest
        @CsvSource({
                            "harness.probe, harness.probe-failed, \u2717 Checking 2 harnesses",
                            "harness.scan, harness.none, \u2717 Looking for harnesses",
                            "providers.verify, providers.failed, \u2717 Checking the providers",
                            "harness.probe, harness.confirm, \u2713 Checking 2 harnesses"})
        @DisplayName("carries the mark of how it ended")
        void carriesItsMark(String working, String next, String line) throws Exception {
            var screen = run(new SetupScreens.Served(state(working), state(next)), "en", "\n");

            assertTrue(screen.contains(line), screen);
        }

        @Test
        @DisplayName("says what was recorded in the client's language, not in the runtime's")
        void recordedInTheClientsLanguage() throws Exception {
            var screen = run(new SetupScreens.Served(state("harness.enrol"), state("catalogue.consent")), "de", "\n");

            assertAll(
                                () -> assertFalse(screen.contains("harnesses enrolled"), screen),
                                () -> assertTrue(screen.contains("Claude Code 2.4.1 (Vorgabe), OpenCode 1.9.0"), screen));
        }

        @Test
        @DisplayName("a passed check between failed ones gets its check mark")
        void passedCheckIsMarked() {
            var passed = Generators.letterStrings(4, 12).next();
            var failed = Generators.letterStrings(4, 12).next();
            var checks = List.of(Map.of("harness", "claude", "name", passed, "result", "pass"),
                                Map.of("harness", "opencode", "name", failed, "result", "fail"));
            var frame = new StateDialogue.Frame("harness.probe-failed", "operator_wait", 3, STEPS, null,
                                Map.of("checks", checks), List.of());

            var content = dialogue(new SetupScreens.Served(frame), "en", "", new StringWriter()).content(frame);

            assertAll(
                                () -> assertTrue(content.contains("\u2713 " + passed), content.toString()),
                                () -> assertTrue(content.stream().anyMatch(line -> line.startsWith("\u2717 " + failed)), content.toString()));
        }
    }
}
