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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Findings of PLAN-UI3-18 about what a setup state shows, its choices, keys and help, and the step
 * line: each test checks the repaired behaviour on the state dialogue.
 */
@EnableGeneratorController
@DisplayName("PLAN-UI3-18 setup and settings dialogues")
class SetupSettingsDialogueFindingsTest {

    private static final class FakeSource implements StateDialogue.Source {

        private final List<StateDialogue.Frame> frames;
        private final List<String> sent = new ArrayList<>();
        private boolean later;
        private int index;

        FakeSource(StateDialogue.Frame... frames) {
            this.frames = List.of(frames);
        }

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

    private static StateDialogue dialogue(StateDialogue.Source source, String input, StringWriter writer) {
        var out = new PrintWriter(writer, true);
        var reader = new BufferedReader(new StringReader(input));
        return new StateDialogue(source, out, "en", stateId -> new ChoicePrompt(reader, out, "en", stateId));
    }

    private static StateDialogue.Frame finalFrame() {
        return new StateDialogue.Frame("onboard.completed", "completed", 8, 8, "This machine is ready",
                            Map.of(), List.of());
    }

    private static String content(StateDialogue.Frame frame) {
        var source = new FakeSource(frame, finalFrame());
        return String.join("\n", dialogue(source, "", new StringWriter()).content(frame));
    }

    private static Map<String, Object> map(Object... pairs) {
        var map = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }

    @Test
    @DisplayName("CR2-029: no harness found shows what was searched and what to install")
    void noHarnessFoundShowsSearchedAndInstallHints() {
        var frame = new StateDialogue.Frame("harness.none", "operator_wait", 3, 8,
                            "Looked for claude, opencode, codex, agy in your PATH. Nothing was found.",
                            map("summary", "Looked for claude, opencode, codex, agy in your PATH. Nothing was found.",
                                                "known", List.of(
                                                                    map("harness_id", "claude",
                                                                                        "install_hint", "docs.anthropic.com/en/docs/claude-code/setup"),
                                                                    map("harness_id", "opencode",
                                                                                        "install_hint", "opencode.ai/docs/"))),
                            List.of());

        var content = content(frame);

        assertAll(
                            () -> assertTrue(content.contains("Looked for claude, opencode, codex, agy"), content),
                            () -> assertTrue(content.contains("Install one of them"), content),
                            () -> assertTrue(content.contains("Claude Code"), content),
                            () -> assertTrue(content.contains("docs.anthropic.com/en/docs/claude-code/setup"), content),
                            () -> assertTrue(content.contains("OpenCode"), content));
    }

    @Test
    @DisplayName("CR2-030: a failed harness check shows every stage with its mark, cause and fix")
    void failedHarnessCheckShowsStagesAndFix() {
        var harnessName = Generators.letterStrings(4, 10).next();
        var finding = Generators.letterStrings(4, 10).next();
        var fix = Generators.letterStrings(4, 10).next();
        var verification = map("stages", map("identity", "passed", "usage", "failed"),
                            "findings", List.of(map("stage", "usage",
                                                "finding", finding,
                                                "fix", fix)),
                            "usage", map("coverage", "partial",
                            "figures", map("input", "reported",
                            "cache_write", "not_reported")));
        var frame = new StateDialogue.Frame("harness.verify-profile", "operator_wait", 3, 8,
                            "Verifying " + harnessName,
                            map("summary", "Verifying " + harnessName, "verification", verification), List.of());

        var content = content(frame);

        assertAll(
                            () -> assertTrue(content.contains("\u2713  identity  passed"), content),
                            () -> assertTrue(content.contains("\u2717  usage  failed"), content),
                            () -> assertTrue(content.contains(finding), content),
                            () -> assertTrue(content.contains(fix), content));
    }

    @Test
    @DisplayName("CR2-220, CR2-229: harness rows carry named marks, the default harness its name and token facts")
    void harnessRowsUseNamedColumnsAndDefaultName() {
        var pathSuffix = Generators.letterStrings(4, 10).next();
        var harnesses = List.of(
                            map("harness_id", "claude", "name", "Claude Code", "path", "/tmp/" + pathSuffix,
                                                "version", "2.4.1", "found", true, "supported", true,
                                                "worker_eligible", true, "token_usage", "complete", "default", true),
                            map("harness_id", "codex", "name", "Codex", "path", "", "version", "0.31.2",
                                                "found", false, "supported", false, "worker_eligible", false,
                                                "token_usage", "not_reported"));
        var frame = new StateDialogue.Frame("harness.confirm", "operator_wait", 3, 8, "Enrol 2 harnesses",
                            map("summary", "Enrol 2 harnesses", "default", "claude", "harnesses", harnesses),
                            List.of());

        var content = content(frame);

        assertAll(
                            () -> assertTrue(content.contains("Default: Claude Code"), content),
                            () -> assertTrue(content.contains("Claude Code"), content),
                            () -> assertTrue(content.contains(pathSuffix), content),
                            () -> assertTrue(content.contains("\u2713 supported"), content),
                            () -> assertTrue(content.contains("can run workers"), content),
                            () -> assertTrue(content.contains("Tokens: complete"), content),
                            () -> assertTrue(content.contains("\u2605 Default"), content),
                            () -> assertFalse(content.contains("found yes"), content),
                            () -> assertFalse(content.contains("Claude Code \u00b7"), content));
    }

    @Test
    @DisplayName("CR2-224: a role proposal renders harness, model and effort in words")
    void roleProposalRendersInWords() {
        var role = map("role", "qgate", "class", "read_only", "phase", "review",
                            "harness_id", "opencode", "model_id", "qwen-coder-32b", "effort", "high",
                            "origin", "steward",
                            "departure", map("harness_id", "claude", "model_id", "opus-5.5", "effort", "medium"));
        var frame = new StateDialogue.Frame("roles.review", "operator_wait", 5, 8, "Give every role a harness and a model",
                            map("summary", "Give every role a harness and a model",
                                                "harnesses", List.of(map("harness_id", "opencode", "name", "OpenCode"),
                                                                    map("harness_id", "claude", "name", "Claude Code")),
                                                "roles", List.of(role)),
                            List.of());

        var content = content(frame);

        assertAll(
                            () -> assertTrue(content.contains("qgate"), content),
                            () -> assertTrue(content.contains("OpenCode"), content),
                            () -> assertTrue(content.contains("qwen-coder-32b"), content),
                            () -> assertTrue(content.contains("high"), content),
                            () -> assertTrue(content.contains("Proposed:"), content),
                            () -> assertTrue(content.contains("Claude Code"), content),
                            () -> assertTrue(content.contains("opus-5.5"), content),
                            () -> assertTrue(content.contains("medium"), content),
                            () -> assertFalse(content.contains("{harness_id="), content));
    }

    @Test
    @DisplayName("CR2-027: a role without a model is marked and not offered for plain acceptance")
    void roleWithoutModelIsMarked() throws Exception {
        var roleName = Generators.letterStrings(4, 10).next();
        var advisory = Generators.letterStrings(4, 10).next();
        var role = map("role", roleName, "class", "zero_tool", "phase", "review",
                            "harness_id", "", "model_id", "", "effort", "", "origin", "unmet",
                            "advisory", map("why", advisory));
        var frame = new StateDialogue.Frame("roles.review", "operator_wait", 5, 8, "Give every role a harness and a model",
                            map("summary", "Give every role a harness and a model", "roles", List.of(role)),
                            List.of(new StateDialogue.Link("set", "submit", true),
                                                new StateDialogue.Link("back", "abort", false)));
        var writer = new StringWriter();
        var dialogue = dialogue(new FakeSource(frame, finalFrame()), "q\n", writer);

        try {
            dialogue.run();
        } catch (Exception _) {
            // leaving is the expected end of the run
        }

        var content = content(frame);
        var output = writer.toString();
        assertAll(
                            () -> assertTrue(content.contains("\u26a0"), content),
                            () -> assertTrue(content.contains(roleName), content),
                            () -> assertTrue(content.contains("no tools"), content),
                            () -> assertTrue(content.contains("no harness"), content),
                            () -> assertTrue(content.contains(advisory), content),
                            () -> assertTrue(output.contains(roleName), output),
                            () -> assertFalse(output.contains("Record this choice"), output));
    }

    @Test
    @DisplayName("CR2-228: failed harness checks carry a cross, the cause and the fix arrow; missing figures are named")
    void failedChecksAndMissingFiguresAreMarked() {
        var cause = Generators.letterStrings(4, 10).next();
        var fix = Generators.letterStrings(4, 10).next();
        var secondCause = Generators.letterStrings(4, 10).next();
        var secondFix = Generators.letterStrings(4, 10).next();
        var checks = List.of(map("harness", "claude", "name", "Claude Code", "result", "fail",
                            "cause", cause, "fix", fix, "command", fix),
                            map("harness", "opencode", "name", "OpenCode", "result", "fail",
                                                "cause", secondCause, "fix", secondFix));
        var failed = new StateDialogue.Frame("harness.probe-failed", "operator_wait", 3, 8, "No harness passed its check",
                            map("summary", "No harness passed its check", "checks", checks), List.of());
        var partial = new StateDialogue.Frame("harness.tokens-partial", "operator_wait", 3, 8,
                            "OpenCode reports its token usage only in part",
                            map("summary", "OpenCode reports its token usage only in part",
                                                "harnesses", List.of(map("harness_id", "opencode", "name", "OpenCode",
                                                                    "token_usage", "partial",
                                                                    "missing_figures", List.of("cache_read", "cache_write")))),
                            List.of());

        var failedContent = content(failed);
        var partialContent = content(partial);

        assertAll(
                            () -> assertTrue(failedContent.contains("\u2717 Claude Code"), failedContent),
                            () -> assertTrue(failedContent.contains(cause), failedContent),
                            () -> assertTrue(failedContent.contains("\u2192 " + fix), failedContent),
                            () -> assertTrue(failedContent.contains(secondCause), failedContent),
                            () -> assertTrue(failedContent.contains("\u2192 " + secondFix), failedContent),
                            () -> assertTrue(partialContent.contains("cache read, cache write"), partialContent),
                            () -> assertTrue(partialContent.contains("not reported: cache read, cache write"), partialContent));
    }

    @Test
    @DisplayName("CR2-243: changing the store again names the store instead of its id")
    void storeReconfigureNamesStore() {
        var frame = new StateDialogue.Frame("store.choose", "operator_wait", 0, 1, "Change the credential store again",
                            map("summary", "Change the credential store again", "current", "os"), List.of());

        var content = content(frame);

        assertAll(
                            () -> assertTrue(content.contains("the operating system's store"), content),
                            () -> assertFalse(content.contains("Current: os"), content));
    }

    @Test
    @DisplayName("CR2-037, CR2-308: a project state names its project level in the step line")
    void projectStepLineNamesItsProject() {
        var frame = new StateDialogue.Frame("project.identity", "operator_wait", 2, 10, null,
                            map("project_id", "cui-parent", "id", "cui-parent", "name", "cui-parent"),
                            List.of());
        var source = new FakeSource(frame, finalFrame());
        var line = dialogue(source, "", new StringWriter()).stepLine(frame);

        assertTrue(line.contains("Identity") && line.contains("project cui-parent"), line);
    }

    @Test
    @DisplayName("CR2-252: leaving a project setup names the project")
    void leavingProjectSetupNamesProject() {
        var frame = new StateDialogue.Frame("project.identity", "operator_wait", 2, 10, null,
                            map("project_id", "cui-parent", "id", "cui-parent", "name", "cui-parent"),
                            List.of(new StateDialogue.Link("set", "submit", true)));
        var writer = new StringWriter();
        var dialogue = dialogue(new FakeSource(frame, finalFrame()), "q\n", writer);

        try {
            dialogue.run();
        } catch (Exception _) {
            // leaving is the expected end of the run
        }

        assertTrue(writer.toString().contains("Left [2/10] Identity of cui-parent. Nothing was sent."),
                            writer.toString());
    }

    @Test
    @DisplayName("CR2-245: leaving a setting promises no continuation of the setup")
    void leavingSettingDoesNotPromiseContinue() {
        var frame = new StateDialogue.Frame("language.choose", "operator_wait", 1, 8, "Choose your languages",
                            map("summary", "Choose your languages", "interface", "de", "model", "same"),
                            List.of(new StateDialogue.Link("set", "submit", true)));
        var writer = new StringWriter();
        var dialogue = dialogue(new FakeSource(frame, finalFrame()).later(), "q\n", writer);

        try {
            dialogue.run();
        } catch (Exception _) {
            // leaving is the expected end of the run
        }

        var output = writer.toString();
        assertAll(
                            () -> assertTrue(output.contains("Nothing further was sent"), output),
                            () -> assertFalse(output.contains("Enter continues the setup"), output));
    }

    @Test
    @DisplayName("CR2-251: ? explains the state instead of only repeating its title")
    void questionMarkExplainsTheState() {
        var frame = new StateDialogue.Frame("language.choose", "operator_wait", 1, 8,
                            "The interface and model languages run again",
                            map("summary", "The interface and model languages run again", "interface", "en", "model", "same"),
                            List.of(new StateDialogue.Link("set", "submit", true)));
        var writer = new StringWriter();
        var dialogue = dialogue(new FakeSource(frame, finalFrame()), "?\nq\n", writer);

        try {
            dialogue.run();
        } catch (Exception _) {
            // leaving is the expected end of the run
        }

        assertTrue(writer.toString().contains("The interface and model languages run again"),
                            writer.toString());
    }

    @Test
    @DisplayName("CR2-221: check again carries its own letter key in providers.failed")
    void retryLinkCarriesItsLetterKey() {
        var frame = new StateDialogue.Frame("providers.failed", "operator_wait", 7, 8, "The provider could not be verified",
                            map("summary", "The provider could not be verified", "provider", "SonarCloud",
                                                "cause", "401 \"Invalid token\"", "fix", "enter the token again"),
                            List.of(new StateDialogue.Link("fix_credential", "next", true),
                                                new StateDialogue.Link("check_again", "retry", false),
                                                new StateDialogue.Link("continue_without", "alt", false)));
        var writer = new StringWriter();
        var dialogue = dialogue(new FakeSource(frame, finalFrame()), "q\n", writer);

        try {
            dialogue.run();
        } catch (Exception _) {
            // leaving is the expected end of the run
        }

        var output = writer.toString();
        assertAll(
                            () -> assertTrue(output.contains("l) Check again"), output),
                            () -> assertTrue(output.contains("w) Continue without"), output));
    }

    @Test
    @DisplayName("CR2-222: a consent lists its answers in the order yes, remember, no")
    void consentChoicesAreInDesignOrder() {
        var frame = new StateDialogue.Frame("catalogue.consent", "operator_wait", 4, 8,
                            "Ask the harnesses for their models, and a model for advice?",
                            map("summary", "Ask the harnesses for their models, and a model for advice?",
                                                "kind", "model_advice"),
                            List.of(new StateDialogue.Link("no", "alt", false),
                                                new StateDialogue.Link("yes_remember", "alt", false),
                                                new StateDialogue.Link("yes", "next", true)));
        var writer = new StringWriter();
        var dialogue = dialogue(new FakeSource(frame, finalFrame()), "q\n", writer);

        try {
            dialogue.run();
        } catch (Exception _) {
            // leaving is the expected end of the run
        }

        var output = writer.toString();
        var yes = output.indexOf("y) Yes");
        var remember = output.indexOf("r) Yes, and don't ask again");
        var no = output.indexOf("n) Not now");
        assertAll(
                            () -> assertTrue(yes >= 0, output),
                            () -> assertTrue(remember > yes, output),
                            () -> assertTrue(no > remember, output));
    }

    @Test
    @DisplayName("CR2-249: finished working work ends with a check mark instead of its spinner")
    void finishedWorkingLineCarriesCheckMark() throws Exception {
        var working = new StateDialogue.Frame("harness.scan", "working", 3, 8, "Looking for harnesses", Map.of(), List.of());
        var source = new StateDialogue.Source() {
            private int reads;

            @Override
            public StateDialogue.Frame fetch() {
                return reads++ == 0 ? working : finalFrame();
            }

            @Override
            public StateDialogue.Frame choose(String linkId) {
                return finalFrame();
            }
        };
        var writer = new StringWriter();
        var dialogue = new StateDialogue(source, new PrintWriter(writer, true), "en",
                            (locale, stateId) -> new ChoicePrompt(new BufferedReader(new StringReader("x\n")),
                                                new PrintWriter(writer, true), locale, stateId),
                            _ -> {
                            });

        dialogue.run();

        var output = writer.toString();
        assertAll(
                            () -> assertTrue(output.contains("\u2713 Looking for harnesses"), output),
                            () -> assertFalse(output.contains("\u2839 Looking for harnesses\n"), output));
    }

    @Test
    @DisplayName("CR2-232: the token step says where the token is stored before it is asked")
    void tokenStepSaysWhereItIsStored() {
        var frame = new StateDialogue.Frame("providers.credentials", "operator_wait", 7, 8, "SonarCloud needs a token",
                            map("summary", "SonarCloud needs a token", "provider", "SonarCloud",
                                                "store", "macOS Keychain", "loopback_only", true),
                            List.of(new StateDialogue.Link("set:sonar", "submit", true,
                                                Map.of("token", "secret[1..2000]"))));

        var content = content(frame);

        assertTrue(content.contains("Will be stored in the credential store of this machine (macOS Keychain)"), content);
    }
}
