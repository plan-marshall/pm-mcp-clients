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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.PrintWriter;
import java.util.stream.Stream;

import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.http.MockHttpRequest;
import de.planmarshall.operator.DialogueWalkTest.Outcome;
import de.planmarshall.operator.DialogueWalkTest.Walk;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.LineReaders;
import de.planmarshall.operator.dialogue.OnboardingSource;
import de.planmarshall.operator.dialogue.StateDialogue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The machine's setup and its settings against the mock runtime's own states, each key typed once its
 * question stands on the screen ({@code doc/design/terminal-client/07-transcripts-steps-4-7.adoc},
 * {@code 08-transcripts-later.adoc}).
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@DisplayName("the setup and the settings say what they ask, and what they did")
@Timeout(60)
class SetupAndSettingsWalkTest {

    private static final String SETTINGS = "settings.choose";

    /** Runs the setup's dialogue alone, as the console does on its key. */
    private static Outcome setup(String language, Walk walk) throws Exception {
        return DialogueWalkTest.run(StandardScenarios.ONBOARDING, language, walk, SetupAndSettingsWalkTest::openSetup);
    }

    private static int openSetup(OperatorContext context, PrintWriter out) throws Exception {
        var locale = context.clientEnvironment().locale();
        try (var lease = context.openTerminal()) {
            var reader = LineReaders.on(lease.terminal());
            new StateDialogue(new OnboardingSource(context.runtime(true), context.gate()), out, locale,
                                (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId)).run();
            return 0;
        } catch (StartPrompt.StartLeftException left) {
            return left.exitCode();
        }
    }

    @Nested
    @DisplayName("the store of the tokens")
    class Store {

        static Stream<Walk> moves() {
            var moved = "Tokens moved from the operating system's store to files on this machine";
            return Stream.of(
                                Walk.of("CR2-206: another store is a move that names both stores", SETTINGS, 0,
                                                    "config", "credentials", "--store", "file")
                                                    .at("Move 2 tokens? [Enter]", "")
                                                    .shows("Credentials · Move the tokens to files on this machine?",
                                                                        "2 tokens from the operating system's store to files on this machine", moved)
                                                    .without("github", "Current: os"),
                                Walk.of("CR2-234: migrate asks for the same move and says what it did", SETTINGS, 0,
                                                    "credentials", "migrate", "file")
                                                    .at("Move 2 tokens? [Enter]", "")
                                                    .shows("Credentials · Move the tokens to files on this machine?", moved)
                                                    .without("github", "Current: os"),
                                Walk.of("CR2-234: --yes confirms the move", SETTINGS, 0,
                                                    "credentials", "migrate", "file", "--yes", "--no-input").shows(moved),
                                Walk.of("CR2-234: without an answer the move stops and names --yes", SETTINGS, 3,
                                                    "credentials", "migrate", "file", "--no-input")
                                                    .shows("Needs a choice: --yes").without("Tokens moved"),
                                Walk.of("the store the machine keeps already moves nothing, and says so", SETTINGS, 0,
                                                    "credentials", "migrate", "os")
                                                    .shows("The tokens are already kept in the operating system's store; nothing was moved.")
                                                    .without("Tokens moved"),
                                Walk.of("a move that is taken back is not said to have been made, nor that the tokens were there", SETTINGS, 0,
                                                    "credentials", "migrate", "file")
                                                    .at("Move 2 tokens? [Enter]", "b").at("Record this choice? [Enter]", "b")
                                                    .shows("No setting changed.").without("Tokens moved", "already kept"),
                                Walk.of("a run left at the confirmation returns to the settings and changed nothing", SETTINGS, 0,
                                                    "credentials", "migrate", "file")
                                                    .at("Move 2 tokens? [Enter]", "s")
                                                    .shows("b) back", "s) back to the settings", "No setting changed.")
                                                    .without("Tokens moved", "already kept", "Reason"));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("moves")
        @DisplayName("a changed store is named before the move and after it")
        void namesTheMove(Walk walk) throws Exception {
            DialogueWalkTest.assertWalk(walk, DialogueWalkTest.run(StandardScenarios.ONBOARDING, "en", walk));
        }

        @Test
        @DisplayName("CR2-234: the German move names both stores")
        void namesTheMoveInGerman() throws Exception {
            var walk = Walk.of("german", SETTINGS, 0, "credentials", "migrate", "file")
                                .at("Verschiebe 2 Tokens? [Enter]", "")
                                .shows("Tokens in Dateien auf dieser Maschine verschieben?",
                                                    "Tokens verschoben: vom Betriebssystem-Speicher in Dateien auf dieser Maschine");

            DialogueWalkTest.assertWalk(walk, DialogueWalkTest.run(StandardScenarios.ONBOARDING, "de", walk));
        }

        @Test
        @DisplayName("the status of a token names the store it was moved to")
        void statusFollowsTheMove() throws Exception {
            var walk = Walk.of("moved", SETTINGS, 0, "credentials", "status", "github");

            var outcome = DialogueWalkTest.run(StandardScenarios.ONBOARDING, "en", walk, (context, out) -> {
                PmOperator.execute(context, out, out, "credentials", "status", "github");
                out.println("-- moved --");
                PmOperator.execute(context, out, out, "credentials", "migrate", "file", "--yes");
                out.println("-- asked again --");
                return PmOperator.execute(context, out, out, "credentials", "status", "github");
            });

            var text = outcome.text();
            var last = text.substring(text.indexOf("-- asked again --"));
            assertAll(
                                () -> assertEquals(0, outcome.code(), text),
                                () -> assertTrue(text.substring(0, text.indexOf("-- moved --")).contains("macOS Keychain"), text),
                                () -> assertTrue(last.lines().anyMatch(line -> line.strip().matches("Store +files on this machine")), text));
        }
    }

    @Nested
    @DisplayName("a run that is left")
    class Left {

        @ParameterizedTest(name = "config {0}")
        @CsvSource({"language, Record this choice? [Enter]", "credentials, Record this choice? [Enter]",
                            "plan-defaults, Record this choice? [Enter]"})
        @DisplayName("says that no setting changed, whatever it was asked about")
        void saysThatNothingChanged(String aspect, String question) throws Exception {
            var walk = Walk.of("left", SETTINGS, 0, "config", aspect).at(question, "b")
                                .shows("No setting changed.").without("run again", "recorded", "✓ No setting changed.");

            DialogueWalkTest.assertWalk(walk, DialogueWalkTest.run(StandardScenarios.ONBOARDING, "en", walk));
        }
    }

    @Test
    @DisplayName("a remembered consent is told where the run is left behind it")
    void rememberedConsentIsTold() throws Exception {
        var walk = Walk.of("left behind a consent", SETTINGS, 0, "config", "harnesses")
                            .at("y) ", "r").at("Record this choice?", "b")
                            .shows("The consent is remembered; no other setting changed.")
                            .without("✓ No setting changed.", "✓ The consent is remembered");

        DialogueWalkTest.assertWalk(walk, DialogueWalkTest.run(StandardScenarios.ONBOARDING, "en", walk));
    }

    @Nested
    @DisplayName("the check of a token")
    class Check {

        @ParameterizedTest(name = "credentials verify {0}")
        @ValueSource(strings = {"github", "sonar"})
        @DisplayName("CR2-207: the check asks whether the providers may be called, and names the credential")
        void asksForTheCheck(String key) throws Exception {
            var walk = Walk.of("verify", SETTINGS, 0, "credentials", "verify", key)
                                .at("y) ", "y")
                                .shows("Check the providers that use " + key + " with their tokens?", "Runs: ", "Never: ",
                                                    key + " verified")
                                .without("Current: os");

            var outcome = DialogueWalkTest.run(StandardScenarios.ONBOARDING, "en", walk);

            DialogueWalkTest.assertWalk(walk, outcome);
            assertTrue(outcome.requests().stream().map(MockHttpRequest::bodyText)
                                .noneMatch(body -> body.contains("current")), "the check sends no store");
        }
    }

    @Nested
    @DisplayName("a missing token")
    class MissingToken {

        private static final String STATE = "providers.credentials";
        private static final String TOKEN_PROMPT = "Token (not shown while you type): ›";
        private static final String STORE_PROMPT = "Store and check it? [Enter]";

        @Test
        @DisplayName("CR2-235: the state asks for the token first, and the next question repeats no input")
        void asksTheTokenFirst() throws Exception {
            var token = Generators.letterStrings(20, 30).next();
            var mistyped = Generators.letterStrings(20, 30).next();
            var walk = Walk.of("token first", STATE, 3)
                                .at(TOKEN_PROMPT, token)
                                .at(STORE_PROMPT, mistyped)
                                .at(STORE_PROMPT, "")
                                .at("Check the providers with their tokens?", "q")
                                .shows("That is not offered here: Enter, ")
                                .without(token, mistyped + " is not offered");

            DialogueWalkTest.assertWalk(walk, setup("en", walk));
        }

        @ParameterizedTest(name = "{0}: {1}")
        @CsvSource({"en, q, Left ", "de, v, 'Verlassen: '", "de, q, 'Verlassen: '"})
        @DisplayName("the leave key leaves where the token is asked for, and is no token")
        void leaveKeyIsNoToken(String language, String key, String left) throws Exception {
            var walk = Walk.of("leave at the token", STATE, 3)
                                .at("de".equals(language) ? "Token (wird beim Tippen nicht angezeigt): ›" : TOKEN_PROMPT, key)
                                .shows(left);

            var outcome = setup(language, walk);

            assertAll(
                                () -> DialogueWalkTest.assertWalk(walk, outcome),
                                () -> assertTrue(outcome.requests().stream().noneMatch(request -> "POST".equals(request.method())),
                                                    outcome.requests().toString()));
        }

        @Test
        @DisplayName("? explains where the token is asked for, and one character is no token")
        void questionMarkAndOneCharacterAreNoToken() throws Exception {
            var one = Generators.letterStrings(1, 1).next().replace('q', 'x').replace('Q', 'X');
            var walk = Walk.of("help at the token", STATE, 3)
                                .at(TOKEN_PROMPT, "?").at(TOKEN_PROMPT, one)
                                .at(TOKEN_PROMPT, Generators.letterStrings(12, 20).next())
                                .at(STORE_PROMPT, "q")
                                .shows("Type the value and press Enter.", "One character is no token. It was not sent.");

            DialogueWalkTest.assertWalk(walk, setup("en", walk));
        }

        @Test
        @DisplayName("CR2-235: an empty token leads to the ways on, and Enter asks for the token again")
        void emptyTokenLeadsToTheWaysOn() throws Exception {
            var walk = Walk.of("empty", STATE, 3)
                                .at(TOKEN_PROMPT, "").at(STORE_PROMPT, "")
                                .at(TOKEN_PROMPT, "").at(STORE_PROMPT, "q");

            var outcome = setup("en", walk);

            assertAll(
                                () -> assertEquals(3, outcome.code(), outcome.text()),
                                () -> assertTrue(outcome.requests().stream().noneMatch(request -> "POST".equals(request.method())),
                                                    outcome.requests().toString()));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"en", "de"})
        @DisplayName("CR2-232: nothing is called stored before it is stored")
        void saysThatTheTokenWillBeStored(String language) throws Exception {
            var german = "de".equals(language);
            var walk = Walk.of("future", STATE, 3)
                                .at(german ? "Token (wird beim Tippen nicht angezeigt): ›" : TOKEN_PROMPT, "")
                                .at(german ? "Speichere und prüfe es? [Enter]" : STORE_PROMPT, german ? "v" : "q");

            var text = DialogueWalkTest.folded(setup(language, walk).text());

            assertAll(
                                () -> assertTrue(text.contains(german ? "Wird im Zugangsdaten-Speicher dieser Maschine (macOS Keychain) gespeichert;"
                                                    : "Will be stored in the credential store of this machine (macOS Keychain);"), text),
                                () -> assertFalse(text.contains(" Stored in "), text),
                                () -> assertFalse(text.contains(" Im Zugangsdaten-Speicher dieser Maschine"), text));
        }
    }
}
