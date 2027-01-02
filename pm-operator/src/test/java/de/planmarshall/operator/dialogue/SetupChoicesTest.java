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
import static de.planmarshall.operator.dialogue.SetupScreens.content;
import static de.planmarshall.operator.dialogue.SetupScreens.dialogue;
import static de.planmarshall.operator.dialogue.SetupScreens.run;
import static de.planmarshall.operator.dialogue.SetupScreens.state;
import static de.planmarshall.operator.dialogue.SetupScreens.states;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.StartPrompt;
import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** How the setup asks, over the mock's own states: what Enter records, the keys, the help and the weights. */
@EnableGeneratorController
@DisplayName("the prompts of the setup, over the mock's own states")
class SetupChoicesTest {

    private static final Pattern ANSWER = Pattern.compile("(?:^|   )(\\S+)\\) (\\S+)");

    /** The prompt a state ends with, all its rows in one. */
    private static String prompt(String id, String locale) throws Exception {
        if (state(id).links().isEmpty()) {
            return "";
        }
        var source = new SetupScreens.Served(state(id));
        source.later = id.contains("@later");
        var screen = run(source, locale, "");
        var lines = screen.lines().toList();
        var content = content(id, locale).size();
        return String.join("   ", lines.subList(Math.min(lines.size() - 1, 1 + content), lines.size()));
    }

    private static boolean isSetup(String id) {
        return !id.startsWith("entry.") && !id.startsWith("web.") && !id.startsWith("status.");
    }

    @Nested
    @DisplayName("what Enter records stands above the prompt")
    class Marks {

        @ParameterizedTest
        @CsvSource({
                            "language.choose, 1) Deutsch \u2190   2) English",
                            "language.choose@later, 1) Deutsch   2) English \u2190",
                            "harness.choose, 1) [x] Claude Code",
                            "harness.choose@later, 3) [ ] Codex",
                            "catalogue.select, 3) [x] qwen-coder-32b",
                            "roles.speech, 1) [ ]",
                            "store.choose, recommended   \u2190",
                            "store.choose@later, 1) macOS Keychain \u2190",
                            "providers.select, 2) [x] SonarCloud",
                            "providers.select@later, 2) [ ] SonarCloud",
                            "defaults.review, 1) Pull request \u2190",
                            "defaults.review@later, 10) Standard \u2190"})
        @DisplayName("numbered and marked before anything is typed")
        void standsThereAtOnce(String id, String row) throws Exception {
            var source = new SetupScreens.Served(state(id));
            source.later = id.contains("@later");

            var screen = run(source, "en", "");

            assertAll(
                                () -> assertTrue(screen.contains(row), screen),
                                () -> assertTrue(screen.contains("[Enter]"), screen),
                                () -> assertEquals(List.of(), source.sent));
        }

        @Test
        @DisplayName("one Enter records the languages that are marked")
        void oneEnterRecords() throws Exception {
            var source = new SetupScreens.Served(state("language.choose"), READY);

            var screen = run(source, "en", "\n");

            assertEquals(List.of(Map.of("language_interface", "de", "language_model", "same")), source.bodies, screen);
        }

        @Test
        @DisplayName("one line answers both languages, the changed ones are marked, and Enter records them")
        void oneLineAnswersSeveral() throws Exception {
            var source = new SetupScreens.Served(state("language.choose"), READY);

            var screen = run(source, "en", "2 4\n\n");

            assertAll(
                                () -> assertEquals(List.of(Map.of("language_interface", "en", "language_model", "de")),
                                                    source.bodies, screen),
                                () -> assertTrue(screen.contains("2) English \u270e"), screen),
                                () -> assertTrue(screen.contains("other: 1-5"), screen));
        }

        @Test
        @DisplayName("a number toggles a model, a range several, and the list is printed again")
        void numbersToggle() throws Exception {
            var source = new SetupScreens.Served(state("catalogue.select"), READY);

            var screen = run(source, "en", "1-2\n2\n\n");

            assertAll(
                                () -> assertEquals(List.of(Map.of("models", List.of("sonnet-5.5", "qwen-coder-32b"))),
                                                    source.bodies, screen),
                                () -> assertTrue(screen.contains("1) [ ] opus-5.5 \u270e"), screen),
                                () -> assertTrue(screen.contains("toggle: 1-3"), screen));
        }

        @Test
        @DisplayName("a model the state says is not the proposal is on offer and not marked")
        void onlyTheProposedModelsAreMarked() throws Exception {
            var proposed = "a" + Generators.letterStrings(4, 10).next();
            var offered = "b" + Generators.letterStrings(4, 10).next();
            var choice = state("catalogue.select");
            var facts = new LinkedHashMap<>(choice.facts());
            facts.put("models", List.of(
                                Map.of("harness_id", "claude", "model_id", proposed, "recommended", true),
                                Map.of("harness_id", "claude", "model_id", offered, "recommended", false)));
            var frame = new StateDialogue.Frame(choice.stateId(), choice.kind(), choice.step(), choice.totalSteps(),
                                choice.summary(), facts, choice.links());
            var kept = new SetupScreens.Served(frame, READY);
            var changed = new SetupScreens.Served(frame, READY);

            var screen = run(kept, "en", "\n");
            run(changed, "en", "2\n\n");

            assertAll(
                                () -> assertEquals(List.of(Map.of("models", List.of(proposed))), kept.bodies, screen),
                                () -> assertTrue(screen.contains("2) [ ] " + offered), screen),
                                () -> assertEquals(List.of(Map.of("models", List.of(proposed, offered))), changed.bodies));
        }

        @Test
        @DisplayName("a harness that cannot run workers has no number, and the default follows the chosen ones")
        void theDefaultIsOneOfTheChosen() throws Exception {
            var source = new SetupScreens.Served(state("harness.choose"), READY);

            var screen = run(source, "en", "1\n\n");

            assertAll(
                                () -> assertEquals(List.of(Map.of("harnesses", List.of("opencode"), "default", "opencode")),
                                                    source.bodies, screen),
                                () -> assertFalse(Pattern.compile("\\d\\) (?:\\[[ x]] )?Codex").matcher(screen).find(), screen),
                                () -> assertTrue(screen.contains("4) OpenCode \u270e"), screen));
        }

        @Test
        @DisplayName("with no harness chosen Enter checks nothing")
        void noHarnessNoEnter() throws Exception {
            var source = new SetupScreens.Served(state("harness.choose"), READY);

            var screen = run(source, "en", "1 2\n\n");

            assertAll(
                                () -> assertEquals(List.of(), source.sent, screen),
                                () -> assertTrue(screen.contains("Enter does nothing here"), screen));
        }

        @Test
        @DisplayName("naming another default chooses that harness too")
        void namingTheDefaultChoosesIt() throws Exception {
            var source = new SetupScreens.Served(state("harness.choose@later"), READY);
            source.later = true;

            var screen = run(source, "en", "6\n\n");

            assertEquals(List.of(Map.of("harnesses", List.of("claude", "opencode", "codex"), "default", "codex")),
                                source.bodies, screen);
        }

        @Test
        @DisplayName("the plan defaults are sent as the state spells them")
        void planDefaultsKeepTheirSpelling() throws Exception {
            var source = new SetupScreens.Served(state("defaults.review"), READY);

            var screen = run(source, "en", "3\n\n");

            assertEquals(List.of(Map.of("landing", "landing.files", "method", "method.test-first", "asking",
                                "ask.key-points")), source.bodies, screen);
        }

        @Test
        @DisplayName("a number nothing has is refused, and nothing is sent")
        void unknownNumberIsRefused() throws Exception {
            var source = new SetupScreens.Served(state("language.choose"), READY);

            var screen = run(source, "en", "6\n0\n4-2\n");

            assertAll(
                                () -> assertEquals(List.of(), source.sent),
                                () -> assertTrue(screen.contains("6 is not offered here: Enter, 1-5, q, ?"), screen),
                                () -> assertTrue(screen.contains("4-2 is not offered here"), screen));
        }

        @ParameterizedTest
        @CsvSource({"store.choose, 2, file, ''", "store.choose@later, 2, set, file"})
        @DisplayName("the one choice of a state is sent with its number")
        void oneChoiceIsSentAtOnce(String id, String typed, String link, String value) throws Exception {
            var source = new SetupScreens.Served(state(id), READY);

            var screen = run(source, "en", typed + "\n");

            assertAll(
                                () -> assertEquals(List.of(link), source.sent, screen),
                                () -> assertEquals(value.isEmpty() ? Map.of() : Map.of("current", value), source.bodies.getFirst()));
        }
    }

    @Nested
    @DisplayName("keys")
    class Keys {

        @ParameterizedTest
        @ValueSource(strings = {"en", "de"})
        @DisplayName("every act has a letter of its own, and a number only picks from a list")
        void actsHaveLetters(String locale) throws Exception {
            var wrong = new ArrayList<String>();
            for (var id : states().keySet()) {
                if (List.of("auto.result", "settings.choose").contains(id)) {
                    continue;
                }
                var keys = new ArrayList<String>();
                var matcher = ANSWER.matcher(prompt(id, locale));
                while (matcher.find()) {
                    keys.add(matcher.group(1));
                }
                var numbers = keys.stream().filter(key -> key.matches("\\d.*")).toList();
                if (!numbers.isEmpty() && !picksFromAList(id)) {
                    wrong.add(id + " numbers " + numbers);
                }
                if (keys.stream().distinct().count() != keys.size() || keys.stream().anyMatch(key -> key.length() > 1 && !numbers.contains(key))) {
                    wrong.add(id + " keys " + keys);
                }
            }

            assertEquals(List.of(), wrong);
        }

        /** The default harness, the roles with a departure and the stores are rows that carry numbers. */
        private static boolean picksFromAList(String id) {
            return id.startsWith("harness.choose") || "harness.not-logged-in".equals(id)
                                || id.startsWith("roles.review") || "roles.speech".equals(id) || "store.choose".equals(id);
        }

        @ParameterizedTest
        @CsvSource({"en, l) check again", "de, e) erneut pr\u00fcfen"})
        @DisplayName("checking again has one key wherever Enter does not take it")
        void recheckHasOneKey(String locale, String key) {
            assertAll(
                                () -> assertTrue(prompt("providers.failed", locale).contains(key), prompt("providers.failed", locale)),
                                () -> assertTrue(prompt("harness.choose", locale).contains(key), prompt("harness.choose", locale)),
                                () -> assertTrue(prompt("wait.check", locale).contains(key), prompt("wait.check", locale)));
        }

        @ParameterizedTest
        @ValueSource(strings = {"en", "de"})
        @DisplayName("every answer after its key is written in lower case")
        void answersAreLowerCase(String locale) throws Exception {
            var wrong = new ArrayList<String>();
            for (var id : states().keySet()) {
                if (List.of("auto.result", "settings.choose", "settings.conflict").contains(id)) {
                    continue;
                }
                var matcher = ANSWER.matcher(prompt(id, locale));
                while (matcher.find()) {
                    // What a number picks is a name and keeps its capital.
                    if (!matcher.group(1).matches("\\d.*") && Character.isUpperCase(matcher.group(2).charAt(0))) {
                        wrong.add(id + ": " + matcher.group());
                    }
                }
            }

            assertEquals(List.of(), wrong);
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"en | s | step_out | b) back | s) back to the settings", "en | b | back | b) back | s) back to the settings",
                        "de | e | step_out | z) zur\u00fcck | e) zur\u00fcck zu den Einstellungen", "de | z | back | z) zur\u00fcck | e) zur\u00fcck zu den Einstellungen"})
    @DisplayName("beside the numbers of the choices the way back and the way out to the settings have a key each")
    void wayBackAndWayOutHaveAKeyEach(String locale, String typed, String link, String back, String out) throws Exception {
        var speech = state("roles.speech");
        var later = new StateDialogue.Frame(speech.stateId(), speech.kind(), 1, 1, speech.summary(), speech.facts(),
                            speech.links());
        var source = new SetupScreens.Served(later, READY);

        var screen = run(source, locale, typed + "\n");

        assertAll(
                            () -> assertEquals(List.of(link), source.sent, screen),
                            () -> assertTrue(screen.contains(back + " "), screen),
                            () -> assertTrue(screen.contains(out), screen));
    }

    @Nested
    @DisplayName("two consents are two questions")
    class TwoConsents {

        private static final String STATE = "catalogue.consent";

        @Test
        @DisplayName("each with its own tokens, and none of them said for both")
        void eachHasItsTokens() throws Exception {
            assertEquals(List.of("1  List the models of the enrolled harnesses", "Runs: claude models list, opencode models",
                                                    "Model tokens: none", "2  Ask the steward which models suit which work",
                                                    "Runs: steward on Claude Code \u00b7 sonnet-5.5", "Model tokens: not known yet: first run"),
                                content(STATE, "en"));
        }

        @ParameterizedTest
        @CsvSource({"'y\ny\n', yes", "'y\nn\n', no_advice", "'n\n', no"})
        @DisplayName("the answers lead on together, and a no to the first asks no second")
        void answersLeadOn(String typed, String link) throws Exception {
            var source = new SetupScreens.Served(state(STATE), READY);

            var screen = run(source, "en", typed);

            assertAll(
                                () -> assertEquals(List.of(link), source.sent, screen),
                                () -> assertEquals(Map.of(), source.bodies.getFirst()),
                                () -> assertTrue(screen.contains("1  List the models?   y) yes   r) yes, and don't ask again   n) not now"),
                                                    screen),
                                () -> assertEquals(!"no".equals(link), screen.contains("2  Ask the steward?   y) yes"), screen));
        }

        @ParameterizedTest
        @ValueSource(strings = {"b\n", "y\nb\n"})
        @DisplayName("in a later run either question is left by the way back to the settings, with the client's own reason")
        void laterRunIsLeft(String typed) throws Exception {
            var later = StateDialogue.fromJson("""
                                {"state":"catalogue.consent","operator":{"state":{"state_id":"catalogue.consent","kind":"operator_wait"},
                                  "facts":{"consents":[{"kind":"read_models"},{"kind":"model_advice"}]},
                                  "links":[{"id":"step_out","rel":"abort","method":"POST","params":{"reason":"text[1..2000]"}},
                                    {"id":"no","method":"POST"},{"id":"no_advice","method":"POST"},{"id":"yes","method":"POST"}]}}
                                """, 1, false);
            var source = new SetupScreens.Served(later, READY);

            var screen = run(source, "en", typed);

            assertAll(
                                () -> assertEquals(List.of("step_out"), source.sent, screen),
                                () -> assertEquals(List.of(Map.of("reason", "Went back to the settings")), source.bodies),
                                () -> assertTrue(screen.contains("b) back to the settings"), screen));
        }

        @Test
        @DisplayName("each is remembered for itself")
        void eachIsRememberedForItself() throws Exception {
            var source = new SetupScreens.Served(state(STATE), READY);

            run(source, "de", "j\nm\n");

            assertEquals(List.of(Map.of("remember", List.of("model_advice"))), source.bodies);
        }
    }

    @Nested
    @DisplayName("the question mark")
    class Explanations {

        @ParameterizedTest
        @ValueSource(strings = {"en", "de"})
        @DisplayName("explains every state of the setup in words of its own")
        void everyStateIsExplained(String locale) throws Exception {
            var missing = new ArrayList<String>();
            var said = new ArrayList<String>();
            for (var entry : states().entrySet()) {
                if (!isSetup(entry.getKey())) {
                    continue;
                }
                var frame = entry.getValue();
                var key = explanationKey(frame);
                if (!MessageCatalogue.hasKey(locale, key)) {
                    missing.add(entry.getKey());
                } else if (!entry.getKey().contains("@") && !frame.stateId().startsWith("roles.speech-consent")) {
                    said.add(MessageCatalogue.format(locale, key, Map.of()));
                }
            }

            assertAll(
                                () -> assertEquals(List.of(), missing),
                                () -> assertEquals(said.stream().distinct().count(), said.size()),
                                () -> assertTrue(said.size() > 50, "states: " + said.size()));
        }

        private static String explanationKey(StateDialogue.Frame frame) {
            var own = SpeechDialogue.titleKey(frame.stateId());
            return own != null ? own.substring(0, own.length() - "title".length()) + "explain"
                                : "onboard." + StateDialogue.normalise(frame.stateId()) + ".explain";
        }

        @ParameterizedTest
        @ValueSource(strings = {"project.identity", "project.operator", "setup.project-settings", "setup.seed-build-map",
                            "setup.detect-domains", "setup.discover-modules", "setup.select-providers", "setup.configure-finalize",
                            "setup.qualify-consent", "setup.enrich-consent", "setup.commit-changes", "project.completed"})
        @DisplayName("explains every step of a project's setup in both languages")
        void projectStepsAreExplained(String id) throws Exception {
            var frame = new StateDialogue.Frame(id, "operator_wait", 2, 10, "the summary", Map.of(), List.of(
                                new StateDialogue.Link("continue", null, true)));
            for (var locale : List.of("en", "de")) {
                var screen = run(new SetupScreens.Served(frame), locale, "?\n");

                assertFalse(screen.substring(screen.indexOf('\n')).contains("the summary"), screen);
                assertFalse(screen.contains(MessageCatalogue.get(locale, "onboard.state.explain_generic").substring(0, 30)), screen);
            }
        }

        @Test
        @DisplayName("says nothing of the keys, which the prompt shows")
        void keysAreNotListed() throws Exception {
            var screen = run(new SetupScreens.Served(state("auto.consent")), "en", "?\n");

            assertAll(
                                () -> assertFalse(screen.contains("Keys:"), screen),
                                () -> assertTrue(screen.contains("The consent holds for this one run"), screen));
        }

        @ParameterizedTest
        @ValueSource(strings = {"en", "de"})
        @DisplayName("promises neither an item nor a default where a state has no words of its own")
        void genericPromisesNothing(String locale) {
            var generic = MessageCatalogue.get(locale, "onboard.state.explain_generic");

            assertAll(
                                () -> assertFalse(generic.contains("?<"), generic),
                                () -> assertFalse(generic.contains("Enter"), generic));
        }
    }

    @Nested
    @DisplayName("names and weights")
    class Weights {

        @ParameterizedTest
        @ValueSource(strings = {"en", "de"})
        @DisplayName("the line after leaving names the dialogue, never a sentence or a question")
        void leavingNamesTheDialogue(String locale) throws Exception {
            var wrong = new ArrayList<String>();
            for (var id : states().keySet()) {
                var source = new SetupScreens.Served(state(id));
                source.later = id.contains("@later");
                if (state(id).links().isEmpty() || "onboard.completed".equals(id)) {
                    // The end of the setup asks nothing, so nothing is left there.
                    continue;
                }
                var left = run(source, locale, "de".equals(locale) ? "v\n" : "q\n").lines().toList().getLast();
                left = left.substring(Math.max(0, left.lastIndexOf('\u203a') + 1)).strip();
                if (!left.startsWith("de".equals(locale) ? "Verlassen: " : "Left ") || left.contains("?") || left.contains("..") || left.contains("\u2026")) {
                    wrong.add(id + ": " + left);
                }
            }

            assertEquals(List.of(), wrong);
        }

        private static String painted(String id, String typed) throws Exception {
            var screen = new StringWriter();
            var out = new PrintWriter(screen, true);
            var in = new BufferedReader(new StringReader(typed));
            try {
                new StateDialogue(new SetupScreens.Served(state(id), READY), out, "en",
                                    stateId -> new ChoicePrompt(in, out, "en", stateId), _ -> {
                                    }).style(Style.enabled()).run();
            } catch (StartPrompt.StartLeftException _) {
                // The end of the input leaves.
            }
            return screen.toString();
        }

        @ParameterizedTest
        @ValueSource(strings = {"language.choose", "harness.consent", "providers.failed", "store.choose"})
        @DisplayName("the title line has one weight from its first letter to its last")
        void titleHasOneWeight(String id) throws Exception {
            var frame = state(id);
            var title = dialogue(new SetupScreens.Served(frame), "en", "", new StringWriter()).stepLine(frame);

            var screen = painted(id, "");

            assertTrue(screen.contains(Style.enabled().paint(Style.Role.PLACE, title)), screen);
        }

        @ParameterizedTest
        @CsvSource({"language.choose, Record this choice? [Enter]", "harness.blocked, Check again? [Enter]",
                            "store.choose, Use the operating system's store? [Enter]"})
        @DisplayName("the act Enter takes is bold with its key, and no other key of the prompt")
        void primaryActIsBold(String id, String act) throws Exception {
            var screen = painted(id, "");
            var bold = Style.enabled().paint(Style.Role.PLACE, act);

            assertAll(
                                () -> assertTrue(screen.contains(bold + "   "), screen),
                                () -> assertFalse(screen.substring(screen.indexOf(bold) + bold.length()).contains("\u001b["), screen));
        }
    }

    @Test
    @DisplayName("a link whose type this client does not know is refused beside the choices, and the state asks again")
    void unknownTypeBesideTheChoicesIsRefused() throws Exception {
        var choice = SetupScreens.state("catalogue.select");
        var links = new ArrayList<>(choice.links());
        links.add(new StateDialogue.Link("import", "alt", false, Map.of("list", "blob")));
        var source = new SetupScreens.Served(new StateDialogue.Frame(choice.stateId(), choice.kind(), choice.step(),
                            choice.totalSteps(), choice.summary(), choice.facts(), links), SetupScreens.READY);

        var screen = SetupScreens.run(source, "en", "import\n\n");

        assertAll(
                            () -> assertEquals(List.of("set"), source.sent, screen),
                            () -> assertTrue(screen.contains("cannot be entered here"), screen));
    }

    @Test
    @DisplayName("a role without a model is open no longer once its departure gives it one")
    void departureClosesAnOpenRole() throws Exception {
        var role = Map.of("role", "screener", "class", "no_tools", "origin", "unmet", "departure",
                            Map.of("harness_id", "claude", "model_id", "sonnet-5.5", "effort", "low", "reason", Generators.letterStrings(4, 20).next()));
        var review = new StateDialogue.Frame("roles.review", "operator_wait", 5, SetupScreens.STEPS, null,
                            Map.of("roles", List.of(role), "models", List.of(Map.of("harness_id", "claude", "model_id", "sonnet-5.5"))),
                            List.of(new StateDialogue.Link("accept", "submit", true)));
        var accepted = new SetupScreens.Served(review, SetupScreens.READY);
        var rejected = new SetupScreens.Served(review, SetupScreens.READY);

        SetupScreens.run(accepted, "en", "\n");
        SetupScreens.run(rejected, "en", "1\n\n");

        assertAll(
                            () -> assertEquals(List.of("accept"), accepted.sent),
                            () -> assertEquals(List.of(), rejected.sent));
    }

    @Test
    @DisplayName("a link whose type this client does not know is refused in the overview of the roles too")
    void unknownTypeBesideTheRolesIsRefused() throws Exception {
        var roles = List.of(Map.of("role", "outline", "harness_id", "claude", "model_id", "opus-5.5"));
        var source = new SetupScreens.Served(new StateDialogue.Frame("roles.review", "operator_wait", 5, SetupScreens.STEPS,
                                                null, Map.of("roles", roles), List.of(new StateDialogue.Link("accept", "submit", true),
                                                                    new StateDialogue.Link("back", "abort", false, Map.of("list", "blob")))),
                            SetupScreens.READY);

        var screen = SetupScreens.run(source, "en", "b\n\n");

        assertAll(
                            () -> assertEquals(List.of("accept"), source.sent, screen),
                            () -> assertTrue(screen.contains("cannot be entered here"), screen));
    }

    @Test
    @DisplayName("every number the prompt offers is taken, also one of four digits")
    void fourDigitNumberIsTaken() throws Exception {
        var choice = SetupScreens.state("catalogue.select");
        var prefix = Generators.letterStrings(3, 6).next();
        var facts = new LinkedHashMap<>(choice.facts());
        facts.put("models", IntStream.rangeClosed(1, 1000).mapToObj(number -> Map.of("harness_id", "claude", "model_id", prefix + number))
                            .toList());
        var source = new SetupScreens.Served(new StateDialogue.Frame(choice.stateId(), choice.kind(), choice.step(),
                            choice.totalSteps(), choice.summary(), facts, choice.links()), SetupScreens.READY);

        var screen = SetupScreens.run(source, "en", "1000\n1001\n\n");

        assertAll(
                            () -> assertEquals(List.of("set"), source.sent),
                            () -> assertTrue(screen.contains("1001 is not offered here")),
                            () -> assertTrue(screen.contains(prefix + "1000 \u270e")));
    }
}
