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

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.source.git.ChangedFile;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.EntryResource;
import de.planmarshall.api.start.ScreeningSpan;
import de.planmarshall.api.start.ScreeningVerdict;
import de.planmarshall.api.start.SourceFailure;
import de.planmarshall.api.start.SourceFailureCause;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceKindOffer;
import de.planmarshall.api.start.SourceResource;
import de.planmarshall.api.start.SourceState;
import de.planmarshall.api.start.SourceTrust;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies colour roles and {@code NO_COLOR} stripping across every string-composing dialogue
 * source and every printed command named by PLAN-241 D3.
 */
@EnableGeneratorController
@DisplayName("Dialogue and printed command roles")
@EnabledOnOs({OS.MAC, OS.LINUX})
class OperatorDialogueAndCommandRolesTest {

    private static final Pattern SGR = Pattern.compile("\u001b\\[[0-9;]*m");
    private static final Pattern OSC = Pattern.compile("\u001b\\][^\u0007]*\u0007");
    private static final Pattern COLOUR_SGR = Pattern.compile("\u001b\\[3[0-7]m");

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("StartRenderer paints the leading state glyphs, place weight, and leaves muted text plain")
    void startRendererCarriesRoles() {
        var failed = new SourceResource("s-1", SourceKind.ISSUE, "https://example.test/1", null,
                            SourceState.FAILED, SourceTrust.UNTRUSTED, null,
                            SourceFailure.of(SourceFailureCause.NOT_FOUND, "1"),
                            List.of(), null, null, List.of(), "sha256:1");
        var flagged = new SourceResource("s-2", SourceKind.ISSUE, "https://example.test/2", null,
                            SourceState.FLAGGED, SourceTrust.UNTRUSTED, ScreeningVerdict.FLAGGED, null,
                            List.of(new ScreeningSpan(0, 4, "ignore", "instruction")), null, null,
                            List.of(), "sha256:2");
        var checking = new SourceResource("s-3", SourceKind.ISSUE, "https://example.test/3", null,
                            SourceState.CHECKING, SourceTrust.TRUSTED, null, null, List.of(), null, null,
                            List.of(), "sha256:3");
        var byOthers = new SourceResource("s-4", SourceKind.DOCUMENTS, "doc/colleague.md", null,
                            SourceState.COPIED, SourceTrust.THIRD_PARTY, ScreeningVerdict.CLEAN, null,
                            List.of(), null, null,
                            List.of(new ChangedFile("a/A.java", 1, 0, true, false)), "sha256:4");
        var entry = new EntryResource("E-1", EntryKind.PLAN, "pm-mcp-clients", StartState.SOURCES,
                            "My title", "my-title", List.of(failed, flagged, checking, byOthers),
                            List.of(SourceKindOffer.available(SourceKind.DESCRIPTION)), true, true, null, null,
                            List.of(), null);
        var state = StartStateResource.of(entry, null, null, null, List.of());

        var coloured = renderStart(state, false, false);
        var noColor = renderStart(state, true, false);
        var dumb = renderStart(state, true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[32m✓\u001b[0m"),
                                                "expected DONE on the check glyph: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[31m✗\u001b[0m"),
                                                "expected DANGER on the cross glyph: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[33m!\u001b[0m"),
                                                "expected ATTENTION on the warning glyph: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[36m▶\u001b[0m"),
                                                "expected RUNNING on the running glyph: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[1m"), "expected PLACE (1m): " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("written by others"),
                                                "muted text stays visible and plain: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("StartPrompt paints the glyphs of done, attention and refusal, and leaves the refusal text plain")
    void startPromptCarriesRoles() throws Exception {
        var coloured = runStartPrompt(false, false);
        var noColor = runStartPrompt(true, false);
        var dumb = runStartPrompt(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[32m✓\u001b[0m"),
                                                "expected DONE on the check glyph: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[33m!\u001b[0m"),
                                                "expected ATTENTION on the warning glyph: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("Question   \u203a "),
                                                "the question stands before the prompt mark: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[31m\u2717\u001b[0m --copy and --move exclude each other"),
                                                "a refusal carries its mark in the danger role, its text stays default: "
                                                                    + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("--copy and --move exclude each other"),
                                                "refusal text stays visible: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("StartDialogue paints the started glyph and place headers, leaving refusal and attention text plain")
    void startDialogueCarriesRoles() throws Exception {
        var coloured = runStartDialogue(false, false);
        var noColor = runStartDialogue(true, false);
        var dumb = runStartDialogue(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[32m✓\u001b[0m"),
                                                "expected DONE on the check glyph: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[1m"), "expected PLACE (1m): " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[31m\u2717\u001b[0m --copy and --move exclude each other"),
                                                "a refusal carries its mark in the danger role, its text stays default: "
                                                                    + coloured),
                            () -> assertFalse(coloured.contains("\u001b[33m"),
                                                "attention text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("--copy and --move exclude each other"),
                                                "refusal text stays visible: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("ConsolePrompt paints pm as place and leaves badges without a leading glyph default")
    void consolePromptCarriesRoles() {
        var coloured = runConsolePrompt(false, false);
        var noColor = runConsolePrompt(true, false);
        var dumb = runConsolePrompt(true, true);

        var textOnly = coloured.replace("\u001b[33m!\u001b[0m", "!").replace("\u001b[31m✗\u001b[0m", "✗");
        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[1mpm\u001b[0m \u001b[33m!\u001b[0m1 › "),
                                                "expected PLACE on pm and ATTENTION on the needs glyph: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[31m✗\u001b[0m reconnecting › "),
                                                "expected DANGER on the lost-connection glyph: " + coloured),
                            () -> assertFalse(COLOUR_SGR.matcher(textOnly).find(),
                                                "only the glyph carries a role colour: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("ConsoleNotice paints paired, landing-failed and question glyphs and leaves details plain")
    void consoleNoticeCarriesRoles() throws Exception {
        var coloured = runConsoleNotice(false, false);
        var noColor = runConsoleNotice(true, false);
        var dumb = runConsoleNotice(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[32m✓\u001b[0m Paired: Firefox"),
                                                "expected DONE on the check glyph: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[33m!\u001b[0m \u001b[1mRetry\u001b[0m  ep-1  "),
                                                "expected ATTENTION on the notice glyph and PLACE on the act: "
                                                                    + coloured),
                            () -> assertTrue(coloured.contains("\u001b[33m!\u001b[0m \u001b[1mDecide Q-7\u001b[0m  plan p-1  "),
                                                "expected ATTENTION on the question glyph: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(coloured.contains("  p-1 · 1 held  "),
                                                "detail stays visible and plain: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("ReviewDialogue keeps the place weight and leaves words without a leading glyph plain")
    void reviewDialogueCarriesRoles() throws Exception {
        var coloured = runReviewDialogue(false, false);
        var noColor = runReviewDialogue(true, false);
        var dumb = runReviewDialogue(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[1mrelay · findings review\u001b[0m"),
                                                "expected PLACE (1m) on the title: " + coloured),
                            () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                "words without a leading glyph stay default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("F-1 kept as a finding"),
                                                "visible text stays: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("WorkActionDialogue paints done and danger glyphs and leaves attention text plain")
    void workActionDialogueCarriesRoles() throws Exception {
        var coloured = runWorkActionDialogue(false, false);
        var noColor = runWorkActionDialogue(true, false);
        var dumb = runWorkActionDialogue(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[32m✓\u001b[0m"),
                                                "expected DONE on the check glyph: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[31m✗\u001b[0m"),
                                                "expected DANGER on the cross glyph: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[33m"),
                                                "attention text without a leading glyph stays default: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[1m"), "expected PLACE (1m): " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("fix paused"),
                                                "visible text stays: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("WorkChatDialogue paints the queued-revision glyph and place text, leaving status words plain")
    void workChatDialogueCarriesRoles() throws Exception {
        var coloured = runWorkChatDialogue(false, false);
        var noColor = runWorkChatDialogue(true, false);
        var dumb = runWorkChatDialogue(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[36m↻\u001b[0m Revision from the chat queued"),
                                                "expected RUNNING on the queued-revision glyph: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[1m"), "expected PLACE (1m): " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[32m"),
                                                "done text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[31m"),
                                                "danger text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[33m"),
                                                "attention text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("Proposed change"),
                                                "visible text stays: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("EpicCommand keeps the place weight and leaves state words without a leading glyph plain")
    void epicCommandCarriesRoles() throws Exception {
        var coloured = runEpicCommand(false, false);
        var noColor = runEpicCommand(true, false);
        var dumb = runEpicCommand(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[1mrelay-hardening · epic\u001b[0m"),
                                                "expected PLACE (1m) on the title: " + coloured),
                            () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                "state words without a leading glyph stay default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("WS-1 Transport"),
                                                "visible text stays: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("ProjectsCommand paints the place header and refusal glyph, leaving state words plain")
    void projectsCommandCarriesRoles() throws Exception {
        var coloured = runProjectsCommand(false, false);
        var noColor = runProjectsCommand(true, false);
        var dumb = runProjectsCommand(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[1mProjects\u001b[0m"),
                                                "expected PLACE (1m) on the header: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[31m✗\u001b[0m"),
                                                "expected DANGER on the refusal cross glyph: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[32m"),
                                                "done text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[33m"),
                                                "attention text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[36m"),
                                                "running text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("ReadyProj"),
                                                "visible text stays: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("SystemCommand keeps the place headers and leaves state words and details plain")
    void systemCommandCarriesRoles() throws Exception {
        var coloured = runSystemCommand(false, false);
        var noColor = runSystemCommand(true, false);
        var dumb = runSystemCommand(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[1mSystem\u001b[0m"),
                                                "expected PLACE (1m) on the title: " + coloured),
                            () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                "state words without a leading glyph stay default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("2 errors"),
                                                "plain counters stay visible: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("ReportsCommand keeps the place weight and leaves report words and hints plain")
    void reportsCommandCarriesRoles() throws Exception {
        var coloured = runReportsCommand(false, false);
        var noColor = runReportsCommand(true, false);
        var dumb = runReportsCommand(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[1mReports · 3 unread\u001b[0m"),
                                                "expected PLACE (1m) on the title: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[31m✗\u001b[0m R-999 is no report"),
                                                "expected DANGER on the mark of the refused id: " + coloured),
                            () -> assertFalse(COLOUR_SGR.matcher(coloured.replace("\u001b[31m✗\u001b[0m", "✗")).find(),
                                                "report words without a leading glyph stay default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("ended: merged"),
                                                "visible report stays: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("SystemCommand leaves localized state words plain and keeps Runtime prose unstyled")
    void systemCommandGermanStatesAndProse() throws Exception {
        var english = runSystemCommand("en_US.UTF-8", false, false);
        var german = runSystemCommand("de_DE.UTF-8", false, false);
        var plainEnglish = TestText.plain(english);
        var plainGerman = TestText.plain(german);

        assertAll(
                            () -> assertFalse(english.contains("\u001b[36mrunning\u001b[0m since"),
                                                "Runtime prose must not be highlighted: " + english),
                            () -> assertTrue(plainEnglish.contains("2 errors"),
                                                "expected English error counter: " + english),
                            () -> assertTrue(plainGerman.contains("2 l\u00e4uft"),
                                                "expected German running count: " + german),
                            () -> assertTrue(plainGerman.contains("1 besch\u00e4ftigt"),
                                                "expected German busy token: " + german),
                            () -> assertTrue(plainGerman.contains("2 Fehler"),
                                                "expected German Fehler counter: " + german),
                            () -> assertFalse(COLOUR_SGR.matcher(english).find(),
                                                "English state words without a leading glyph stay default: " + english),
                            () -> assertFalse(COLOUR_SGR.matcher(german).find(),
                                                "German state words without a leading glyph stay default: " + german),
                            () -> assertFalse(english.contains("\u001b[2m") || german.contains("\u001b[2m"),
                                                "no text is faint: " + german));
    }

    @Test
    @DisplayName("ReportsCommand read refusal body paints DANGER using context style")
    void reportsReadRefusalBodyCarriesDangerRole() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            fixture.start((request, response) -> {
                if ("POST".equals(request.method()) && "/api/v1/reports/R-1/read".equals(request.target())) {
                    response.json(409, "{\"code\":\"conflict\",\"message\":\"locked\"}");
                } else {
                    response.send(404, null, "");
                }
            });
            var env = env(fixture.environment(), false, false);
            var out = new StringWriter();
            var err = new StringWriter();
            var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env));
            PmOperator.execute(ctx, new PrintWriter(out, true), new PrintWriter(err, true),
                                "reports", "read", "R-1");
            assertTrue(err.toString().contains("\u001b[31m\u2717"), "expected DANGER on stderr: " + err);
        }
    }

    @Test
    @DisplayName("PlansCommand paints the attention marker glyph and leaves plan state words plain")
    void plansCommandCarriesRoles() throws Exception {
        var coloured = runPlansCommand(false, false);
        var noColor = runPlansCommand(true, false);
        var dumb = runPlansCommand(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[33m!\u001b[0m stalled"),
                                                "expected ATTENTION on the need marker glyph: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[32m"),
                                                "done text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[31m"),
                                                "danger text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[36m"),
                                                "running text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("Done Plan"),
                                                "visible plan title stays: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("NeedsCommand paints the attention glyph and place header and leaves ages plain")
    void needsCommandCarriesRoles() throws Exception {
        var coloured = runNeedsCommand(false, false);
        var noColor = runNeedsCommand(true, false);
        var dumb = runNeedsCommand(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[1m"), "expected PLACE (1m): " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("Review"),
                                                "the printed act stays visible: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("answer "),
                                                "the printed command stays visible: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("FindCommand keeps the place weight and leaves outcome words and details plain")
    void findCommandCarriesRoles() throws Exception {
        var coloured = runFindCommand(false, false);
        var noColor = runFindCommand(true, false);
        var dumb = runFindCommand(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[1mGo to work by name\u001b[0m"),
                                                "expected PLACE (1m) on the title: " + coloured),
                            () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                "outcome words without a leading glyph stay default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("Relay Merged"),
                                                "visible match stays: " + coloured),
                            () -> assertFalse(dumb.contains("Relay Merged\n\n"),
                                                "must not emit extra blank line between title and detail: " + dumb),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    @Test
    @DisplayName("FindCommand paints outcome role even when location title contains outcome word")
    void findOutcomeRoleSkipsMatchingLocationTitle() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var findJson = """
                                {"query":"q","total":1,"matches":[
                                  {"kind":"plan","id":"p-1","title":"Retry Plan",
                                   "project":{"id":"proj-1","title":"aborted-retry"},
                                   "ended":true,"outcome":"aborted"}]}
                                """;
            fixture.start((request, response) -> {
                if (request.target().startsWith("/api/v1/find")) {
                    response.json(200, findJson);
                } else {
                    response.send(404, null, "");
                }
            });
            var coloured = executePrinted(fixture.environment(), false, false, "find", "q", "--print");
            var plain = TestText.plain(coloured);
            assertAll(
                                () -> assertTrue(plain.contains("aborted-retry"),
                                                    "location title stays visible: " + coloured),
                                () -> assertTrue(plain.contains("ended · aborted by an integrity hold"),
                                                    "outcome token stays visible: " + coloured),
                                () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                    "location title and outcome token without a leading glyph stay default: "
                                                                        + coloured),
                                () -> assertFalse(coloured.contains("\u001b[2m"),
                                                    "muted text draws no faint: " + coloured));
        }
    }

    @Test
    @DisplayName("FindCommand leaves localized German outcome and plan id plain without a leading glyph")
    void findOutcomeRoleMatchesLocalizedGermanOutcome() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var findJson = """
                                {"query":"q","total":1,"matches":[
                                  {"kind":"plan","id":"cancelled-plan","title":"Abbruch",
                                   "project":{"id":"proj-1","title":"Demo"},
                                   "ended":true,"outcome":"cancelled"}]}
                                """;
            fixture.start((request, response) -> {
                if (request.target().startsWith("/api/v1/find")) {
                    response.json(200, findJson);
                } else {
                    response.send(404, null, "");
                }
            });
            var env = env(fixture.environment(), false, false);
            env.put("LANG", "de_DE.UTF-8");
            var out = new StringWriter();
            var err = new StringWriter();
            var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env));
            PmOperator.execute(ctx, new PrintWriter(out, true), new PrintWriter(err, true), "find", "q", "--print");
            var coloured = out.toString() + err.toString();
            var plain = TestText.plain(coloured);
            assertAll(
                                () -> assertTrue(plain.contains("abgebrochen"),
                                                    "localized German outcome stays visible: " + coloured),
                                () -> assertTrue(plain.contains("cancelled-plan"),
                                                    "plan id stays visible: " + coloured),
                                () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                    "outcome and plan id without a leading glyph stay default: " + coloured),
                                () -> assertFalse(coloured.contains("\u001b[2m"),
                                                    "muted text draws no faint: " + coloured));
        }
    }

    @Test
    @DisplayName("ProjectsCommand being_added leaves the step field and path plain without a leading glyph")
    void projectsCommandBeingAddedSkipsMatchingPathSegment() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var explorerJson = """
                                {"favourites":[],"recent":[],
                                 "being_added":[{"checkout_path":"/work/Identity/project",
                                   "current_step":"Identity","step_number":2,"total_steps":5}],
                                 "all_projects":[]}
                                """;
            fixture.start((request, response) -> {
                if ("/api/v1/projects".equals(request.target())) {
                    response.json(200, explorerJson);
                } else {
                    response.send(404, null, "");
                }
            });
            var coloured = executePrinted(fixture.environment(), false, false, "projects", "--list");
            var plain = TestText.plain(coloured);
            assertAll(
                                () -> assertTrue(plain.contains("/work/Identity/project"), coloured),
                                () -> assertFalse(coloured.contains("/work/\u001b[36m"),
                                                    "path must not be coloured RUNNING: " + coloured),
                                () -> assertTrue(plain.contains("Identity (2 of 5)"),
                                                    "step column stays visible: " + coloured),
                                () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                    "step text without a leading glyph stays default: " + coloured),
                                () -> assertFalse(coloured.contains("\u001b[2m"),
                                                    "no text is faint: " + coloured));
        }
    }

    @Test
    @DisplayName("ReportsCommand leaves the subject and timestamp plain and classifies by ReportKind rather than name")
    void reportsCommandSeparatesTimestampAndClassifiesByKind() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var reportsJson = """
                                {"items":[
                                  {"id":"R-10","kind":"project.onboarded","from":{"project_id":"failed-build"},
                                   "subject":"failed-build is onboarded","created_at":"today 10:00"},
                                  {"id":"R-11","kind":"plan.ended","from":{"project_id":"pm","plan_id":"p1"},
                                   "subject":"completed today 11:20","subject_params":{"outcome":"completed"},
                                   "created_at":"today 11:20"}],
                                 "unread_count":2,"has_older":false,"older_count":0}
                                """;
            fixture.start((request, response) -> {
                if (request.target().startsWith("/api/v1/reports")) {
                    response.json(200, reportsJson);
                } else {
                    response.send(404, null, "");
                }
            });
            var coloured = executePrinted(fixture.environment(), false, false, "reports");
            var plain = TestText.plain(coloured);
            assertAll(
                                () -> assertTrue(plain.contains("failed-build is onboarded"),
                                                    "PROJECT_ONBOARDED subject stays visible: " + coloured),
                                () -> assertFalse(coloured.contains("\u001b[31mfailed-build"),
                                                    "PROJECT_ONBOARDED must not turn DANGER: " + coloured),
                                () -> assertTrue(plain.contains("ended: completed"),
                                                    "the subject is rendered from the report's kind: " + coloured),
                                () -> assertTrue(plain.contains("today 10:00") && plain.contains("today 11:20"),
                                                    "trailing timestamps stay visible: " + coloured),
                                () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                    "subjects and timestamps without a leading glyph stay default: " + coloured),
                                () -> assertFalse(coloured.contains("\u001b[2m"),
                                                    "no text is faint: " + coloured));
        }
    }

    @Test
    @DisplayName("SystemCommand leaves error/retry counter words plain next to the model name")
    void systemCommandPaintsCounterFieldAfterModelName() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var snapshot = """
                                {"runtime":{"version":"0.9.1","build":"b1","started_at":"today 08:00",
                                  "uptime_seconds":100,"heap_used_bytes":1000,"heap_max_bytes":2000,
                                  "resident_memory_bytes":3000,"cpu_percent":1.0,"machine_store_bytes":4000,
                                  "disk_free_bytes":5000,"measured_at":"12:00","socket_active":true,
                                  "loopback_listener":"127.0.0.1:7420","network_listener":"off",
                                  "paired_devices_count":0,"sessions_older_version_count":0,
                                  "started_at_iso":"2026-10-16T08:00:00Z"},
                                 "work":{"plans_by_state":{},"epics_by_state":{},"tasks_running":0,"tasks_queued":0,
                                  "active_projects_count":0,"recovering_projects":[]},
                                 "workers":[],"jobs":{},
                                 "models":[{"harness_and_model":"claude:errors-bench","role":"planner","calls_count":10,"tokens_total":1000,
                                  "tokens_in":800,"tokens_out":200,"errors_count":1,"retries_count":1,"is_floor":false,"unmeasured_calls":0}],
                                 "cleanup":{"plans":0,"epics":0,"logs":0,"read_reports":0,"unenrolled":0,"bytes":0,"kept":1,"last_sweep":"today","next_sweep":"tomorrow"},
                                 "window":"hour"}
                                """;
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, "{\"status\":\"ready\",\"version\":\"0.9.1\"}");
                } else if (request.target().startsWith("/api/v1/system")) {
                    response.json(200, snapshot);
                } else {
                    response.send(404, null, "");
                }
            });
            var coloured = executePrinted(fixture.environment(), false, false, "system");
            var plain = TestText.plain(coloured);
            assertAll(
                                () -> assertTrue(plain.contains("claude:errors-bench"), coloured),
                                () -> assertFalse(coloured.contains("claude:\u001b[31merrors\u001b[0m-bench"),
                                                    "model name must not be highlighted: " + coloured),
                                () -> assertTrue(plain.contains("1 error"),
                                                    "error counter stays visible: " + coloured),
                                () -> assertTrue(plain.contains("1 retry"),
                                                    "retry counter stays visible: " + coloured),
                                () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                    "counter words without a leading glyph stay default: " + coloured),
                                () -> assertFalse(coloured.contains("\u001b[2m"),
                                                    "no text is faint: " + coloured));
        }
    }

    @Test
    @DisplayName("SystemCommand keeps starting and restarting worker states plain without a leading glyph")
    void systemCommandPaintsStartingAndRestartingWorkerStates() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var snapshot = """
                                {"runtime":{"version":"0.9.1","build":"b1","started_at":"today 08:00",
                                  "uptime_seconds":100,"heap_used_bytes":1000,"heap_max_bytes":2000,
                                  "resident_memory_bytes":3000,"cpu_percent":1.0,"machine_store_bytes":4000,
                                  "disk_free_bytes":5000,"measured_at":"12:00","socket_active":true,
                                  "loopback_listener":"127.0.0.1:7420","network_listener":"off",
                                  "paired_devices_count":0,"sessions_older_version_count":0,
                                  "started_at_iso":"2026-10-16T08:00:00Z"},
                                 "work":{"plans_by_state":{},"epics_by_state":{},"tasks_running":0,"tasks_queued":0,
                                  "active_projects_count":0,"recovering_projects":[]},
                                 "workers":[
                                   {"role":"planner","harness":"claude","model":"opus","state":"starting","current_plan_title":"s"},
                                   {"role":"implementer","harness":"claude","model":"sonnet","state":"restarting","current_plan_title":"r"}],
                                 "jobs":{},
                                 "models":[],
                                 "cleanup":{"plans":0,"epics":0,"logs":0,"read_reports":0,"unenrolled":0,"bytes":0,"kept":1,"last_sweep":"today","next_sweep":"tomorrow"},
                                 "window":"hour"}
                                """;
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, "{\"status\":\"ready\",\"version\":\"0.9.1\"}");
                } else if (request.target().startsWith("/api/v1/system")) {
                    response.json(200, snapshot);
                } else {
                    response.send(404, null, "");
                }
            });
            var coloured = executePrinted(fixture.environment(), false, false, "system");
            var plain = TestText.plain(coloured);
            assertAll(
                                () -> assertTrue(plain.contains("starting"),
                                                    "starting worker state stays visible: " + coloured),
                                () -> assertTrue(plain.contains("restarting"),
                                                    "restarting worker state stays visible: " + coloured),
                                () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                    "worker state words without a leading glyph stay default: " + coloured),
                                () -> assertFalse(coloured.contains("\u001b[2m"),
                                                    "no text is faint: " + coloured));
        }
    }

    @Test
    @DisplayName("SystemCommand leaves worker model names, plan titles and state words with state tokens plain")
    void systemCommandDoesNotTintModelOrPlanTitleWithStateTokens() throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var snapshot = """
                                {"runtime":{"version":"0.9.1","build":"b1","started_at":"today 08:00",
                                  "uptime_seconds":100,"heap_used_bytes":1000,"heap_max_bytes":2000,
                                  "resident_memory_bytes":3000,"cpu_percent":1.0,"machine_store_bytes":4000,
                                  "disk_free_bytes":5000,"measured_at":"12:00","socket_active":true,
                                  "loopback_listener":"127.0.0.1:7420","network_listener":"off",
                                  "paired_devices_count":0,"sessions_older_version_count":0,
                                  "started_at_iso":"2026-10-16T08:00:00Z"},
                                 "work":{"plans_by_state":{},"epics_by_state":{},"tasks_running":0,"tasks_queued":0,
                                  "active_projects_count":0,"recovering_projects":[]},
                                 "workers":[
                                   {"role":"planner","harness":"claude","model":"held-out","state":"idle","current_plan_title":"held-plan"},
                                   {"role":"implementer","harness":"claude","model":"opus","state":"busy","current_plan_title":"paused-work"}],
                                 "jobs":{},
                                 "models":[],
                                 "cleanup":{"plans":0,"epics":0,"logs":0,"read_reports":0,"unenrolled":0,"bytes":0,"kept":1,"last_sweep":"today","next_sweep":"tomorrow"},
                                 "window":"hour"}
                                """;
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, "{\"status\":\"ready\",\"version\":\"0.9.1\"}");
                } else if (request.target().startsWith("/api/v1/system")) {
                    response.json(200, snapshot);
                } else {
                    response.send(404, null, "");
                }
            });
            var coloured = executePrinted(fixture.environment(), false, false, "system");
            var plain = TestText.plain(coloured);
            assertAll(
                                () -> assertFalse(coloured.contains("\u001b[33mheld\u001b[0m-out"),
                                                    "idle worker model must not tint held: " + coloured),
                                () -> assertFalse(coloured.contains("\u001b[33mheld\u001b[0m-plan"),
                                                    "idle worker plan must not tint held: " + coloured),
                                () -> assertFalse(coloured.contains("\u001b[33mpaused\u001b[0m-work"),
                                                    "busy worker plan must not tint paused: " + coloured),
                                () -> assertTrue(plain.contains("busy"),
                                                    "busy worker state stays visible: " + coloured),
                                () -> assertFalse(COLOUR_SGR.matcher(coloured).find(),
                                                    "state words and titles without a leading glyph stay default: " + coloured),
                                () -> assertFalse(coloured.contains("\u001b[2m"),
                                                    "no text is faint: " + coloured));
        }
    }

    @Test
    @DisplayName("RuntimeCommand paints the check glyph and leaves conflict, stop and running words plain")
    void runtimeCommandCarriesRoles() throws Exception {
        var coloured = runRuntimeCommand(false, false);
        var noColor = runRuntimeCommand(true, false);
        var dumb = runRuntimeCommand(true, true);

        assertAll(
                            () -> assertTrue(coloured.contains("\u001b[32m✓\u001b[0m Version check completed"),
                                                "expected DONE on the check glyph: " + coloured),
                            () -> assertEquals(1, coloured.split("\u001b\\[31m", -1).length - 1,
                                                "danger is on one glyph alone: " + coloured),
                            () -> assertTrue(coloured.contains("\u001b[31m\u2717\u001b[0m --now cannot be combined"),
                                                "the usage error's glyph carries the role, its words stay default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[33m"),
                                                "attention text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[36m"),
                                                "running text without a leading glyph stays default: " + coloured),
                            () -> assertFalse(coloured.contains("\u001b[2m"), "no text is faint: " + coloured),
                            () -> assertTrue(TestText.plain(coloured).contains("\u2713 Runtime pm-mcpd unknown running."),
                                                "visible runtime line stays: " + coloured),
                            () -> assertNoColorAndPlainEqual(coloured, noColor, dumb));
    }

    private String renderStart(StartStateResource state, boolean noColor, boolean dumb) {
        var env = env(Map.of(), noColor, dumb);
        var out = new StringWriter();
        var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env));
        var prompt = new StartPrompt(ctx, new PrintWriter(out, true), "en", true);
        new StartRenderer(prompt).sources(state, 1, 2, "pm-mcp-clients", false);
        return out.toString();
    }

    private String runStartPrompt(boolean noColor, boolean dumb) throws Exception {
        var termOut = new ByteArrayOutputStream();
        var out = new StringWriter();
        var err = new StringWriter();
        var env = env(Map.of(), noColor, dumb);
        try (var terminal = new DumbTerminal(new ByteArrayInputStream("yes\n".getBytes(StandardCharsets.UTF_8)),
                                 termOut)) {
            var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), () -> terminal, null);
            var prompt = new StartPrompt(ctx, new PrintWriter(out, true), new PrintWriter(err, true), "en", false);
            prompt.line("start.adopt.done", Map.of("epic", "ep-1"));
            prompt.raw("! attention");
            prompt.refusalLine("start.documents.mode.conflict", Map.of());
            prompt.askRaw("Question", "state", "need", null);
            return out.toString() + err.toString() + termOut.toString(StandardCharsets.UTF_8);
        }
    }

    private String runStartDialogue(boolean noColor, boolean dumb) throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0).scenario(StandardScenarios.PROJECTS_AND_START).timing(MockTiming.ORDERED)
                                 .build())) {
            writeRecord(runtime);
            var termOut = new ByteArrayOutputStream();
            var out = new StringWriter();
            var err = new StringWriter();
            var env = env(runtime.environment(), noColor, dumb);
            var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                                () -> new DumbTerminal(
                                                    new ByteArrayInputStream("bad\n\n".getBytes(StandardCharsets.UTF_8)),
                                                    termOut),
                                null);
            PmOperator.execute(ctx, new PrintWriter(out, true), new PrintWriter(err, true),
                                "plan", "add", "--project", "pm-mcp-clients", "--description", "Do work");
            PmOperator.execute(ctx, new PrintWriter(out, true), new PrintWriter(err, true),
                                "plan", "add", "--project", "pm-mcp-clients", "--copy", "--move",
                                "--document", "doc/a.md");
            return out.toString() + err.toString() + termOut.toString(StandardCharsets.UTF_8);
        }
    }

    private String runConsolePrompt(boolean noColor, boolean dumb) {
        var env = env(Map.of(), noColor, dumb);
        var style = OperatorStyle.of(new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env)));
        return ConsolePrompt.format("en", 1, null, false, style) + "\n"
                            + ConsolePrompt.format("en", 0, null, true, style);
    }

    private String runConsoleNotice(boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            var out = new StringWriter();
            var termOut = new ByteArrayOutputStream();
            var env = env(fixture.environment(), noColor, dumb);
            var type = dumb ? "dumb" : "xterm-256color";
            try (var terminal = new DumbTerminal(type, type, new ByteArrayInputStream(new byte[0]), termOut,
                                     StandardCharsets.UTF_8)) {
                var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), () -> terminal, null);
                var console = new PmConsole(ctx);
                var reader = LineReaderBuilder.builder().terminal(terminal).build();
                console.applyConsoleEvent("device.paired", Map.of("label", "Firefox"), reader);
                console.applyConsoleEvent("hold.opened",
                                    Map.of("hold_id", "h-1", "kind", "landing_failed",
                                                        "scope", Map.of("kind", "epic", "id", "ep-1")), reader);
                console.applyConsoleEvent("hold.opened",
                                    Map.of("hold_id", "h-2", "kind", "held",
                                                        "scope", Map.of("kind", "plan", "id", "p-1")), reader);
                console.applyConsoleEvent("decision.opened",
                                    Map.of("scope", Map.of("kind", "plan", "id", "p-1"), "address", "p-1/Q-7",
                                                        "revision", 1),
                                    reader);
            }
            return out.toString() + termOut.toString(StandardCharsets.UTF_8);
        }
    }

    private String runReviewDialogue(boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var stage = new AtomicInteger();
            var reviewOne = """
                                {"review_id":"R-1","epic_id":"relay","register":"findings","state":"open",
                                 "decided":0,"total":2,"items":[
                                   {"item_id":"F-1","register":"findings","statement":"Check timeout",
                                    "rules":["R-1"],"origin":"review","trust":"untrusted","disposition":"open"},
                                   {"item_id":"F-2","register":"findings","statement":"Drop duplicate",
                                    "rules":[],"origin":"review","trust":"trusted","disposition":"open"}]}
                                """;
            var reviewTwo = """
                                {"review_id":"R-1","epic_id":"relay","register":"findings","state":"open",
                                 "decided":1,"total":2,"items":[
                                   {"item_id":"F-2","register":"findings","statement":"Drop duplicate",
                                    "rules":[],"origin":"review","trust":"trusted","disposition":"open"}]}
                                """;
            var reviewDone = "{\"review_id\":\"R-1\",\"epic_id\":\"relay\",\"register\":\"findings\","
                                + "\"state\":\"committed\",\"decided\":2,\"total\":2,\"items\":[]}";
            fixture.start((request, response) -> {
                var target = request.target();
                if ("GET".equals(request.method()) && "/api/v1/epics/relay/registers/findings".equals(target)) {
                    int s = stage.get();
                    response.json(200, s == 0 ? reviewOne : s == 1 ? reviewTwo : reviewDone);
                } else if (target.contains("/registers/findings/items/") && "POST".equals(request.method())) {
                    int s = stage.incrementAndGet();
                    response.json(200, s == 1 ? reviewTwo : reviewDone);
                } else if (target.endsWith("/actions/finish") && "POST".equals(request.method())) {
                    response.json(200, reviewDone);
                } else {
                    response.send(404, null, "");
                }
            });
            return executeWithInput(fixture.environment(), noColor, dumb, "k\n1\nd\nnot needed\n\n",
                                "epic", "findings", "relay");
        }
    }

    private String runWorkActionDialogue(boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            fixture.start((request, response) -> {
                var target = request.target();
                if ("/api/v1/epics/relay/actions".equals(target)) {
                    response.json(200, "{\"subject_id\":\"relay\",\"subject_kind\":\"epic\",\"state\":\"paused\","
                                        + "\"actions\":[{\"action\":\"archive\",\"available\":true}]}");
                } else if ("/api/v1/plans/fix/actions".equals(target)) {
                    response.json(200, "{\"subject_id\":\"fix\",\"subject_kind\":\"plan\",\"state\":\"paused\","
                                        + "\"actions\":[{\"action\":\"pause\",\"available\":true},"
                                        + "{\"action\":\"start\",\"available\":true}]}");
                } else if ("/api/v1/epics/relay/archive-check".equals(target)) {
                    response.json(200, "{\"epic_id\":\"relay\",\"passed\":false,\"completion_review_first\":false,"
                                        + "\"lines\":[{\"label\":\"control.archive.no_plan_active\",\"passed\":true},"
                                        + "{\"label\":\"control.archive.open_findings\",\"passed\":false,\"note\":\"2 open\"}],"
                                        + "\"carried_findings\":1,\"carried_watches\":0}");
                } else if (target.endsWith("/actions/pause") || target.endsWith("/actions/start")) {
                    response.json(200, "{\"subject_id\":\"fix\",\"subject_kind\":\"plan\",\"state\":\"paused\","
                                        + "\"actions\":[{\"action\":\"pause\",\"available\":true},"
                                        + "{\"action\":\"start\",\"available\":true}]}");
                } else {
                    response.send(404, null, "");
                }
            });
            var env = env(fixture.environment(), noColor, dumb);
            var out = new StringWriter();
            try (var term = new DumbTerminal(new ByteArrayInputStream("1\n".getBytes(StandardCharsets.UTF_8)),
                                     new ByteArrayOutputStream())) {
                var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), () -> term, null);
                var writer = new PrintWriter(out, true);
                WorkActionDialogue.run(ctx, writer, "plan", "fix", "pause", false, null);
                WorkActionDialogue.run(ctx, writer, "plan", "fix", "start", false, null);
                WorkActionDialogue.run(ctx, writer, "epic", "relay", "archive", false, null);
            }
            return out.toString();
        }
    }

    private String runWorkChatDialogue(boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var chatJson = """
                                {"id":"C-1","subject":{"kind":"plan","id":"fix"},
                                 "role":{"name":"replan","model":"sonnet"},"scope":"plan",
                                 "state":"chat.read-back","context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},
                                 "turns":[{"turn_id":"T-1","kind":"message","author":"replan","status":"complete",
                                   "format":"markdown","untrusted":false,"model":"sonnet","text":"Proposal ready.",
                                   "steps":[],"refs":[],"at":"2026-10-16T10:00:00Z"}],
                                 "proposal":{"turn_id":"T-2","reply_turn_id":"T-1","kind":"revision",
                                   "summary":"Update retry","before":"one try","after":"three tries",
                                   "applies":{"key":"chat.applies.after_task","args":{"task_id":"TASK-4"}},
                                   "state":"open"}}
                                """;
            var appliedChat = chatJson.replace("\"state\":\"open\"", "\"state\":\"accepted\"")
                                .replace("\"state\":\"chat.read-back\"", "\"state\":\"chat.turn\"");
            var applied = new AtomicBoolean();
            fixture.start((request, response) -> {
                if (request.target().endsWith("/actions")) {
                    response.json(200, "{\"subject_id\":\"fix\",\"subject_kind\":\"plan\",\"state\":\"running\","
                                        + "\"actions\":[{\"action\":\"chat\",\"available\":true}]}");
                } else if (request.target().endsWith("/proposal/accept")) {
                    applied.set(true);
                    response.json(200, appliedChat);
                } else if (request.target().endsWith("/chat")) {
                    response.json(200, applied.get() ? appliedChat : chatJson);
                } else if (request.target().endsWith("/events")) {
                    response.send(200, "text/event-stream", "");
                } else {
                    response.send(404, null, "");
                }
            });
            return executeWithInput(fixture.environment(), noColor, dumb, "bad\n\nq\n",
                                "plan", "chat", "fix");
        }
    }

    private String runEpicCommand(boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var json = """
                                {"epic_id":"relay-hardening","project_id":"pm-mcp-clients",
                                 "display_name":"pm-mcp-clients","state":"running","auto_start":true,
                                 "overlap_max_files":0,"scope":3,"running":1,
                                 "workstreams":[
                                   {"id":"WS-1","name":"Transport","open":true,"rows":[
                                     {"plan_id":"plan-done","title":"Done plan","status":"shipped"},
                                     {"plan_id":"plan-fail","title":"Fail plan","status":"returned"},
                                     {"plan_id":"plan-wait","title":"Wait plan","status":"waiting"},
                                     {"plan_id":"plan-run","title":"Run plan","status":"running"}]}],
                                 "sources":[],"landings":0,
                                 "findings":{"new":1,"open":1,"kept":0},
                                 "watches":{"new":0,"open":0,"kept":0},
                                 "events":[{"at":"2026-10-16T12:40:00Z","text":"plan-wait asks a decision"}]}
                                """;
            fixture.start((request, response) -> {
                if ("/api/v1/epics/relay-hardening".equals(request.target())) {
                    response.json(200, json);
                } else {
                    response.send(404, null, "");
                }
            });
            return executePrinted(fixture.environment(), noColor, dumb, "epic", "relay-hardening");
        }
    }

    private String runProjectsCommand(boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var explorerJson = """
                                {"favourites":[],
                                 "recent":[],
                                 "being_added":[{"checkout_path":"/tmp/new-proj","current_step":"Detecting","step_number":2,"total_steps":10}],
                                 "all_projects":[
                                   {"project_id":"p-ready","display_name":"ReadyProj","readiness":"ready",
                                    "needs_operator_count":0,"active_plans_count":1,"active_epics_count":0},
                                   {"project_id":"p-setup","display_name":"SetupProj","readiness":"setup_needs",
                                    "setup_needs_summary":"token","needs_operator_count":2,
                                    "active_plans_count":0,"active_epics_count":0}]}
                                """;
            fixture.start((request, response) -> {
                if ("/api/v1/projects".equals(request.target())) {
                    response.json(200, explorerJson);
                } else {
                    response.send(500, "application/json", "{\"code\":\"internal_fault\",\"message\":\"boom\"}");
                }
            });
            var ok = executePrinted(fixture.environment(), noColor, dumb, "projects", "--list");
            fixture.start((request, response) ->
                                response.json(500, "{\"code\":\"internal_fault\",\"message\":\"boom\"}"));
            var refused = executePrinted(fixture.environment(), noColor, dumb, "projects", "--list");
            return ok + refused;
        }
    }

    private String runSystemCommand(boolean noColor, boolean dumb) throws Exception {
        return runSystemCommand("en_US.UTF-8", noColor, dumb);
    }

    private String runSystemCommand(String lang, boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var snapshot = """
                                {"runtime":{"version":"0.9.1","build":"b1","started_at":"today 08:00",
                                  "uptime_seconds":100,"heap_used_bytes":1000,"heap_max_bytes":2000,
                                  "resident_memory_bytes":3000,"cpu_percent":1.0,"machine_store_bytes":4000,
                                  "disk_free_bytes":5000,"measured_at":"12:00","socket_active":true,
                                  "loopback_listener":"127.0.0.1:7420","network_listener":"off",
                                  "paired_devices_count":0,"sessions_older_version_count":0,
                                  "started_at_iso":"2026-10-16T08:00:00Z"},
                                 "work":{"plans_by_state":{"running":2,"waiting_for_you":1,"held":1},
                                  "epics_by_state":{"running":1},"tasks_running":1,"tasks_queued":2,
                                  "active_projects_count":1,"recovering_projects":[]},
                                 "workers":[{"role":"planner","harness":"claude","model":"opus","state":"busy","current_plan_title":"fix"}],
                                 "jobs":{"locks_held":1,"build":{"slots_used":1,"slots_total":2,"queued":0}},
                                 "models":[{"harness_and_model":"claude:opus","role":"planner","calls_count":10,"tokens_total":1000,"tokens_in":800,
                                  "tokens_out":200,"errors_count":2,"retries_count":1,"is_floor":false,"unmeasured_calls":0}],
                                 "cleanup":{"plans":0,"epics":0,"logs":0,"read_reports":0,"unenrolled":0,"bytes":0,"kept":1,"last_sweep":"today","next_sweep":"tomorrow"},
                                 "window":"hour"}
                                """;
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, "{\"status\":\"ready\",\"version\":\"0.9.1\",\"lifecycle_state\":\"stopping\"}");
                } else if (request.target().startsWith("/api/v1/system")) {
                    response.json(200, snapshot);
                } else {
                    response.send(404, null, "");
                }
            });
            var env = env(fixture.environment(), noColor, dumb);
            env.put("LANG", lang);
            var out = new StringWriter();
            var err = new StringWriter();
            var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env));
            PmOperator.execute(ctx, new PrintWriter(out, true), new PrintWriter(err, true), "system");
            return out.toString() + err.toString();
        }
    }

    private String runReportsCommand(boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var reportsJson = """
                                {"items":[
                                  {"id":"R-1","kind":"plan.ended","from":{"project_id":"pm","plan_id":"p1"},
                                   "subject":"Ended: merged (#1)","subject_params":{"outcome":"merged"},
                                   "body":"All checks passed","detail":"more","created_at":"2026-10-16T10:00:00Z"},
                                  {"id":"R-2","kind":"plan.ended","from":{"project_id":"pm","plan_id":"p2"},
                                   "subject":"Failed: landing failed","subject_params":{"outcome":"failed"},
                                   "created_at":"2026-10-16T10:05:00Z"},
                                  {"id":"R-3","kind":"task.off_track","from":{"project_id":"pm","plan_id":"p3"},
                                   "subject":"Waiting for your decision",
                                   "created_at":"2026-10-16T10:10:00Z"}],
                                 "unread_count":3,"has_older":true,"older_count":1}
                                """;
            fixture.start((request, response) -> {
                if ("GET".equals(request.method()) && request.target().startsWith("/api/v1/reports")) {
                    response.json(200, reportsJson);
                } else if ("POST".equals(request.method()) && "/api/v1/reports/read".equals(request.target())) {
                    response.json(200, "{\"marked\":[\"R-1\"],\"not_found\":[\"R-999\"],\"count\":1}");
                } else {
                    response.send(404, null, "");
                }
            });
            return executePrinted(fixture.environment(), noColor, dumb, "reports")
                                + executePrinted(fixture.environment(), noColor, dumb, "reports", "read", "R-1", "R-999");
        }
    }

    private String runPlansCommand(boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var overviewJson = "{\"projects\":[{\"project_id\":\"pm\",\"display_name\":\"PM\","
                                + "\"active_plans_count\":3,\"active_epics_count\":0,\"needs_operator_count\":1,"
                                + "\"setup_needs_operator\":false}]}";
            var detailJson = """
                                {"project_id":"pm","display_name":"PM",
                                 "plans":[
                                   {"plan_id":"p-done","title":"Done Plan","current_phase":"finalize","phase_state":"completed",
                                    "tasks_done":2,"tasks_total":2,"needs_operator_count":0},
                                   {"plan_id":"p-fail","title":"Fail Plan","current_phase":"execute","phase_state":"failed",
                                    "tasks_done":1,"tasks_total":2,"needs_operator_count":1,"needs_operator_kind":"stalled"},
                                   {"plan_id":"p-run","title":"Run Plan","current_phase":"execute","phase_state":"running",
                                    "tasks_done":1,"tasks_total":2,"needs_operator_count":0}],
                                 "epics":[],"alongside_landings":[]}
                                """;
            fixture.start((request, response) -> {
                var target = request.target();
                if ("/api/v1/projects".equals(target)) {
                    response.json(200, overviewJson);
                } else if ("/api/v1/projects/pm".equals(target)) {
                    response.json(200, detailJson);
                } else if (target.startsWith("/api/v1/status")) {
                    response.json(200, "{\"version\":\"0.9.1\",\"running_since\":\"2026-10-16T08:00:00Z\","
                                        + "\"workers_count\":1,\"build_slots_used\":0,\"build_slots_total\":2}");
                } else {
                    response.send(404, null, "");
                }
            });
            try (var terminal = VirtualScreenTerminal.create(50, 20)) {
                var env = env(fixture.environment(), noColor, dumb);
                var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                                    terminal::terminal, null);
                var out = new StringWriter();
                var err = new StringWriter();
                PmOperator.execute(ctx, new PrintWriter(out, true), new PrintWriter(err, true), "plans");
                return out.toString() + err.toString() + terminal.rawOutput();
            }
        }
    }

    private String runNeedsCommand(boolean noColor, boolean dumb) throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                                 .webPort(0).scenario(StandardScenarios.RUNNING_WORK).timing(MockTiming.ORDERED).build())) {
            writeRecord(runtime);
            return executePrinted(runtime.environment(), noColor, dumb, "needs");
        }
    }

    private String runFindCommand(boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            var findJson = """
                                {"query":"relay","matches":[
                                  {"kind":"plan","id":"p-done","title":"Relay Merged","ended":true,"outcome":"merged"},
                                  {"kind":"plan","id":"p-fail","title":"Relay Failed","ended":true,"outcome":"returned"},
                                  {"kind":"decision","id":"Q-1","title":"Pick Relay Mode","ended":false}]}
                                """;
            fixture.start((request, response) -> {
                if (request.target().startsWith("/api/v1/find")) {
                    response.json(200, findJson);
                } else {
                    response.send(404, null, "");
                }
            });
            return executePrinted(fixture.environment(), noColor, dumb, "find", "relay", "--print");
        }
    }

    private String runRuntimeCommand(boolean noColor, boolean dumb) throws Exception {
        try (var fixture = RuntimeFixture.create()) {
            writeLive(fixture);
            fixture.start((request, response) -> {
                var target = request.target();
                if ("/api/v1/status".equals(target)) {
                    response.json(200, "{\"running\":true,\"pid\":12345}");
                } else if ("POST".equals(request.method()) && target.endsWith("/upgrade/check")) {
                    response.json(200, "{\"checked\":true}");
                } else if ("DELETE".equals(request.method()) && target.endsWith("/stop")) {
                    response.json(200, "{}");
                } else if (target.startsWith("/api/v1/system")) {
                    response.json(200, "{\"runtime\":{\"version\":\"0.9.1\",\"build\":\"b1\",\"started_at\":\"today\","
                                        + "\"uptime_seconds\":10,\"heap_used_bytes\":1,\"heap_max_bytes\":2,"
                                        + "\"resident_memory_bytes\":3,\"machine_store_bytes\":4,\"disk_free_bytes\":5,"
                                        + "\"measured_at\":\"now\",\"socket_active\":true,\"paired_devices_count\":0,"
                                        + "\"sessions_older_version_count\":0},\"work\":{\"plans_by_state\":{\"running\":1},"
                                        + "\"epics_by_state\":{},\"tasks_running\":1,\"tasks_queued\":0,"
                                        + "\"active_projects_count\":1,\"recovering_projects\":[]},"
                                        + "\"workers\":[],\"jobs\":{},\"models\":[],\"window\":\"hour\"}");
                } else {
                    response.send(404, null, "");
                }
            });
            var start = executePrinted(fixture.environment(), noColor, dumb, "runtime", "start");
            var check = executePrinted(fixture.environment(), noColor, dumb, "runtime", "upgrade", "--check",
                                "--consent", "check_updates");
            var withdraw = executePrinted(fixture.environment(), noColor, dumb, "runtime", "stop", "--withdraw");
            var conflict = executePrinted(fixture.environment(), noColor, dumb, "runtime", "stop", "--drain", "--now");
            var stopPrompt = executeWithInput(fixture.environment(), noColor, dumb, "k\n", "runtime", "stop");
            return start + check + withdraw + conflict + stopPrompt;
        }
    }

    private String executePrinted(Map<String, String> baseEnv, boolean noColor, boolean dumb, String... args) {
        var env = env(baseEnv, noColor, dumb);
        var out = new StringWriter();
        var err = new StringWriter();
        var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env));
        PmOperator.execute(ctx, new PrintWriter(out, true), new PrintWriter(err, true), args);
        return out.toString() + err.toString();
    }

    private String executeWithInput(Map<String, String> baseEnv, boolean noColor, boolean dumb, String input,
                        String... args) throws IOException {
        var termOut = new ByteArrayOutputStream();
        var out = new StringWriter();
        var err = new StringWriter();
        var env = env(baseEnv, noColor, dumb);
        try (var terminal = new DumbTerminal(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                                 termOut)) {
            var ctx = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), () -> terminal, null);
            PmOperator.execute(ctx, new PrintWriter(out, true), new PrintWriter(err, true), args);
            return out.toString() + err.toString() + termOut.toString(StandardCharsets.UTF_8);
        }
    }

    private static Map<String, String> env(Map<String, String> baseEnv, boolean noColor, boolean dumb) {
        var env = new HashMap<>(baseEnv);
        env.put("LANG", "en_US.UTF-8");
        env.put("TERM", dumb ? "dumb" : "xterm-256color");
        if (noColor) {
            env.put("NO_COLOR", "1");
        } else {
            env.remove("NO_COLOR");
        }
        return env;
    }

    private static void writeRecord(MockRuntime runtime) throws IOException {
        var stateDir = runtime.paths().stateDir();
        Files.createDirectories(stateDir);
        var self = ProcessHandle.current();
        Files.writeString(stateDir.resolve("runtime.json"), "{\"pid\":" + self.pid()
                            + ",\"start_instant\":\"" + self.info().startInstant().orElseThrow() + "\"}");
        Files.writeString(stateDir.resolve("control.token"), "mock-token");
    }

    private static void writeLive(RuntimeFixture fixture) throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid()
                            + ",\"start_instant\":\"" + self.info().startInstant().orElseThrow() + "\"}");
        fixture.writeToken("mock-token");
    }

    private static void assertNoColorAndPlainEqual(String coloured, String noColor, String dumb) {
        assertAll(
                            () -> assertFalse(COLOUR_SGR.matcher(noColor).find(),
                                                "NO_COLOR must strip colour SGR: " + noColor),
                            () -> assertEquals(stripSgr(coloured), stripSgr(noColor)),
                            () -> assertFalse(OSC.matcher(dumb).find(),
                                                "the dumb rule writes no OSC sequence: " + dumb),
                            () -> assertEquals(stripOsc(stripSgr(coloured)), stripSgr(dumb)));
    }

    private static String stripSgr(String text) {
        return SGR.matcher(text).replaceAll("");
    }

    private static String stripOsc(String text) {
        return OSC.matcher(text).replaceAll("");
    }
}
