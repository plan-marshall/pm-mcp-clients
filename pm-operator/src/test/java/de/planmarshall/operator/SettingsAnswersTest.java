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
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.operator.dialogue.RecordedChoices;
import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What the settings say to an answer, over the mock's own states: a value the runtime does not offer is
 * refused before anything is sent, and a recorded one is said back once, in words
 * ({@code doc/design/terminal-client/08-transcripts-later.adoc}).
 */
@EnableGeneratorController
@DisplayName("the settings answer what was typed")
class SettingsAnswersTest {

    private static final String EN = "en_US.UTF-8";

    private static StartTestSupport.Outcome run(String locale, String typed, String... args) throws Exception {
        return StartTestSupport.runIn(locale, StandardScenarios.FULLY_ONBOARDED, typed, args);
    }

    private static String plain(StartTestSupport.Outcome outcome) {
        return TestText.plain(outcome.rendered());
    }

    static Stream<Arguments> unknownValues() {
        var unknown = "x" + Generators.letterStrings(4, 9).next();
        return Stream.of(
                            Arguments.of("--allow", "claude:" + unknown, List.of("models", "--allow", "claude:" + unknown)),
                            Arguments.of("--set", "claude:" + unknown,
                                                List.of("roles", "--set", "outline=claude:" + unknown)),
                            Arguments.of("--use", unknown, List.of("providers", "--use", unknown)),
                            Arguments.of("--default", unknown, List.of("harnesses", "--default", unknown, "--consent", "scan_harnesses")),
                            Arguments.of("--interface", unknown, List.of("language", "--interface", unknown)),
                            Arguments.of("--landing", unknown, List.of("plan-defaults", "--landing", unknown)));
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("unknownValues")
    @DisplayName("CR2-024: a value outside what the state offers is refused, and with --no-input the run stops with 3")
    void unknownValueIsRefused(String option, String value, List<String> verb) throws Exception {
        var line = new ArrayList<>(List.of("config"));
        line.addAll(verb);
        line.add("--no-input");

        var outcome = run(EN, "", line.toArray(String[]::new));

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(3, outcome.code(), text),
                            () -> assertTrue(text.contains(option + " does not take " + value), text),
                            () -> assertFalse(text.contains("recorded"), text));
    }

    @Test
    @DisplayName("CR2-024: a configuration key the runtime does not know is refused and not written")
    void unknownKeyIsRefused() throws Exception {
        var key = "x" + Generators.letterStrings(4, 9).next() + ".value";

        var outcome = run(EN, "", "config", "set", key, "1", "--no-input");

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(1, outcome.code(), text),
                            () -> assertTrue(text.contains(key), text),
                            () -> assertFalse(text.contains("✓"), text));
    }

    @Test
    @DisplayName("CR2-024: a token kind the provider does not accept is refused before the token is asked for")
    void unknownTokenKindIsRefused() throws Exception {
        var kind = "x" + Generators.letterStrings(4, 9).next();

        var outcome = run(EN, "", "credentials", "set", "github", "--kind", kind);

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(1, outcome.code(), text),
                            () -> assertTrue(text.contains("--kind does not take " + kind), text),
                            () -> assertTrue(text.contains("fine-grained, classic"), text),
                            () -> assertFalse(text.contains("not shown while you type"), text));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"en_US.UTF-8, q", "de_DE.UTF-8, v"})
    @DisplayName("?n of the consents prints each script on a line of its own, with its arguments and its digest below")
    void questionMarkListsTheScriptsOfAConsent(String locale, String leave) throws Exception {
        var listed = plain(run(locale, leave + "\n", "config", "consents"));
        var number = listed.lines().filter(line -> line.contains("run_checkout_scripts")).findFirst()
                            .map(line -> line.strip().split("\\)")[0]).orElse("none in " + listed);

        var text = plain(run(locale, "?" + number + "\n" + leave + "\n", "config", "consents"));

        var lines = text.lines().map(String::stripTrailing).toList();
        var first = lines.indexOf("./mvnw verify -Ppre-commit");
        assertAll(
                            () -> assertTrue(listed.contains("?" + number + " "), listed),
                            () -> assertTrue(first > 1, text),
                            () -> assertEquals(List.of("./mvnw verify -Ppre-commit",
                                                                    "  SHA-256 4f1c2e9ab07d3358c6e1f0a92b7d84ce5a630f19d2b8c7e4410f6a3d9be2c571",
                                                                    "./scripts/setup.sh --offline",
                                                                    "  SHA-256 b92d07c3e5f8416a0cd37e1b68fa249d73c05e8f1a6b4d92e7308cf5d14ab6e0"),
                                                lines.subList(Math.max(first, 0), Math.max(first, 0) + 4), text),
                            () -> assertTrue(lines.get(Math.max(first, 2) - 2).contains(number + ") "), text),
                            () -> assertTrue(lines.subList(Math.max(first, 0), Math.max(first, 0) + 4).stream()
                                                .allMatch(line -> line.length() <= 80), text));
    }

    @Test
    @DisplayName("our own advice on a port in use names a command the runtime takes")
    void adviceOnThePortIsTaken() throws Exception {
        var advice = MessageCatalogue.format("en", "operator.web.enable_lan.not_opened.fix", Map.of());
        var port = String.valueOf(Generators.integers(1024, 65_000).next());

        var outcome = run(EN, "", "config", "set", "web.lan_port", port, "--no-input");

        var text = plain(outcome);
        assertAll(
                            () -> assertTrue(advice.contains("pm-operator config set web.lan_port <port>"), advice),
                            () -> assertEquals(0, outcome.code(), text));
    }

    @Test
    @DisplayName("a model language with a region is recorded and not dropped in silence")
    void modelLanguageWithARegionIsRecorded() throws Exception {
        var text = plain(run(EN, "", "config", "language", "--model", "es-419", "--yes"));

        assertTrue(text.lines().anyMatch(line -> line.contains("✓") && line.contains("es-419")), text);
    }

    @Test
    @DisplayName("CR2-239: what a withdrawal means is said once, where it is decided")
    void consequenceOfAWithdrawalIsSaidOnce() throws Exception {
        var text = plain(run(EN, "1\n\nq\n", "config", "consents"));

        assertAll(
                            () -> assertEquals(1, text.split("sked again", -1).length - 1, text),
                            () -> assertTrue(text.contains("✓ 1 consent withdrawn."), text));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
                        auto_run             | dem automatischen Lauf
                        check_updates        | der Suche nach Aktualisierungen
                        update_kit_skill     | der Aktualisierung der Skills des Kits
                        update_kit_server    | der Aktualisierung der MCP-Server des Kits
                        update_project_skill | der Aktualisierung der Projekt-Skills des Kits
                        check_kit_updates    | der Suche nach Kit-Aktualisierungen
                        install_release      | der Aktualisierung von PM-MCP
                        project              | der Projekteinrichtung
                        """)
    @DisplayName("in German the step of a withdrawn consent stands in the dative")
    void germanStepStandsInTheDative(String step, String words) {
        var name = MessageCatalogue.format("de", "operator.consents.step." + step, Map.of());

        assertEquals("Wird in " + words + " beim n\u00e4chsten Lauf ihrer Aktion wieder erfragt."
                            + " Nichts mit ihr Aufgezeichnetes \u00e4ndert sich.",
                            MessageCatalogue.format("de", "operator.consents.withdraw_explain", Map.of("step", name)));
    }

    @Test
    @DisplayName("config documents --mode prints the rows of the choice once")
    void documentsRowsStandOnce() throws Exception {
        var text = plain(run(EN, "", "config", "documents", "--mode", "copy", "--yes"));

        assertEquals(1, text.lines().filter(line -> line.strip().startsWith("1) ")).count(), text);
    }

    @Test
    @DisplayName("CR2-036: a run says each setting with its label and its new value, and that it is recorded")
    void settingIsSaidWithItsLabelOnce() throws Exception {
        var text = plain(run(EN, "", "config", "plan-defaults", "--landing", "main", "--yes"));

        assertAll(
                            () -> assertEquals(1, text.lines().filter(line -> line.startsWith("  ✓ Landing")).count(), text),
                            () -> assertTrue(text.contains("✓ Plan defaults recorded"), text),
                            () -> assertFalse(text.contains("plan_defaults."), text),
                            () -> assertFalse(text.contains("run again"), text));
    }

    @Test
    @DisplayName("CR2-209: the result names the role that was set, its new assignment and the one it replaces")
    void resultNamesTheRoleThatWasSet() throws Exception {
        var text = plain(run(EN, "", "config", "roles", "--set", "outline=claude:sonnet-5.5:high", "--yes"));

        assertAll(
                            () -> assertTrue(text.lines().anyMatch(line -> line.startsWith("  ✓ outline   ")
                                                                    && line.contains("sonnet-5.5") && line.contains("← Claude Code · opus-5.5")),
                                                text),
                            () -> assertTrue(text.contains("✓ Roles recorded"), text));
    }

    @Test
    @DisplayName("CR2-225: checked providers stand with their last check, each check and the expiry of their token")
    void providerChecksStandInLines() throws Exception {
        var text = plain(run(EN, "", "config", "providers", "--verify", "--yes"));

        assertAll(
                            () -> assertTrue(text.contains("GitHub (gh)   ✓ ready"), text),
                            () -> assertTrue(text.contains("last check  ✓ ready, "), text),
                            () -> assertTrue(text.contains("✓  github.com reachable"), text),
                            () -> assertTrue(text.contains("✓  permissions: contents, pull requests, checks (read and write)"),
                                                text),
                            () -> assertTrue(text.contains("✓  sonarcloud.io reachable"), text),
                            () -> assertTrue(text.contains("✓ Providers checked: GitHub (gh) ready, SonarCloud ready."),
                                                text));
    }

    @Test
    @DisplayName("credentials verify shows the checks of the provider that uses the token")
    void credentialCheckStandsInLines() throws Exception {
        var text = plain(run(EN, "y\n", "credentials", "verify", "github"));

        assertAll(
                            () -> assertTrue(text.contains("✓  gh 2.71 is logged in as the same account"), text),
                            () -> assertFalse(text.contains("sonarcloud.io"), text),
                            () -> assertTrue(text.contains("github verified."), text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"consents", "documents", "cleanup"})
    @DisplayName("CR2-241: the title of each part of the settings is bold, as that of the settings")
    void titlesHaveOneWeight(String part) throws Exception {
        var rendered = run(EN, "q\n", "config", part).rendered();

        var title = rendered.lines().filter(line -> !TestText.plain(line).isBlank()).findFirst().orElse("");
        assertTrue(title.contains("\u001b[1m") || title.contains("\u001b[1;"), title);
    }

    @Test
    @DisplayName("CR2-209: a role that was given another model in the dialogue is named in the result")
    void resultNamesTheRoleThatWasChosen() throws Exception {
        var text = plain(run(EN, "e\n1\n1\n2\n4\n\n", "config", "roles"));

        assertAll(
                            () -> assertTrue(text.contains(
                                                "  ✓ outline   Claude Code · sonnet-5.5 · high ← Claude Code · opus-5.5 · high"), text),
                            () -> assertTrue(text.contains("✓ Roles recorded"), text));
    }

    @Test
    @DisplayName("CR2-219: a later run of the models has a number for each, and the result names those that are left")
    void laterRunHasNumbers() throws Exception {
        var text = plain(run(EN, "1\n\n", "config", "models"));

        assertAll(
                            () -> assertTrue(text.contains("1) [x] opus-5.5   Claude Code"), text),
                            () -> assertTrue(text.contains("toggle: 1-3"), text),
                            () -> assertTrue(text.contains("1) [ ] opus-5.5 ✎   Claude Code"), text),
                            () -> assertTrue(text.lines().anyMatch(line -> line.startsWith("  ✓ ") && line.contains("sonnet-5.5")
                                                && !line.contains("opus-5.5")), text));
    }

    @Test
    @DisplayName("CR2-024: a kind GitHub does not accept is refused for its first token too")
    void unknownKindOfANewEntryIsRefused() throws Exception {
        var kind = "x" + Generators.letterStrings(4, 9).next();

        var outcome = run(EN, "", "credentials", "set", "github-" + Generators.letterStrings(3, 6).next(), "--kind", kind);

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(1, outcome.code(), text),
                            () -> assertTrue(text.contains("--kind does not take " + kind + "; it takes fine-grained, classic."),
                                                text),
                            () -> assertFalse(text.contains("not shown while you type"), text));
    }

    @Test
    @DisplayName("CR2-225: a failed check stands with its cause and what to do about it")
    void failedCheckNamesCauseAndFix() {
        var cause = "refused " + Generators.letterStrings(4, 9).next();
        var fix = "enter " + Generators.letterStrings(4, 9).next();
        var facts = Map.<String, Object>of("providers", List.of(Map.of("provider", "sonar", "name", "SonarCloud", "ready", false,
                            "checks", List.of(Map.of("check", "token", "result", "failed", "cause", cause, "fix", fix)))));
        var plain = new Style(false, false);

        assertAll(
                            () -> assertEquals(List.of("  SonarCloud   ✗ not ready", "    ✗  " + cause, "       → " + fix),
                                                ProviderChecks.printed("en", facts, Clock.systemUTC(), plain)),
                            () -> assertEquals("✗ Providers checked: SonarCloud not ready.",
                                                ProviderChecks.printedSummary("en", facts, plain)));
    }

    @Test
    @DisplayName("a check without a provider says that none was checked, and a cause counts only where its check failed")
    void emptyCheckAndCauseOfAFailure() {
        var cause = Generators.letterStrings(4, 9).next();
        var facts = Map.<String, Object>of("providers", List.of(
                            Map.of("provider", "github", "ready", true, "checks", List.of(Map.of("result", "failed", "cause", "other"))),
                            Map.of("provider", "sonar", "checks", List.of(Map.of("result", "ok", "cause", "other"),
                                                Map.of("result", "failed", "cause", cause)))));

        assertAll(
                            () -> assertEquals("No provider was checked: none is chosen.",
                                                ProviderChecks.summary("en", Map.of("providers", List.of()))),
                            () -> assertTrue(ProviderChecks.anyNotReady(facts)),
                            () -> assertEquals(cause, ProviderChecks.cause(facts)));
    }

    @Test
    @DisplayName("a provider recorded by an option is said back by its name, without the row it was sent as")
    void recordedProviderIsNamed() {
        var id = Generators.letterStrings(4, 9).next().toLowerCase();
        var name = "Provider " + Generators.letterStrings(4, 9).next();
        var facts = Map.<String, Object>of("providers", List.of(Map.of("provider", id, "name", name)));

        var choices = RecordedChoices.of("en", facts, Map.of("providers", List.of(Map.of("provider", id, "variant", "native"))));

        assertEquals(List.of(name), choices.stream().map(RecordedChoices.Choice::value).toList());
    }
}
