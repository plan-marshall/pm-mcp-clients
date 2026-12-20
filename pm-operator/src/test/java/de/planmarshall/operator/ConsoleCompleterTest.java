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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jline.reader.Candidate;
import org.jline.reader.CompletingParsedLine;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.impl.DefaultParser;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@EnableGeneratorController
@DisplayName("ConsoleCompleter")
class ConsoleCompleterTest {

    @TempDir
    Path tempDir;

    private record Fixture(RuntimeFixture runtime, ConsoleCompleter completer) {
    }

    private Fixture fixture() throws Exception {
        var runtime = RuntimeFixture.create();
        runtime.start((request, response) -> {
            switch (request.target()) {
                case "/api/v1/machine/needs-operator" -> response.json(200, """
                                    {"page":1,"total_pages":1,"has_newer":false,"has_older":false,"total":3,"items":[
                                      {"kind":"decision","link":"/api/v1/decisions/Q-007",
                                       "plan":{"id":"fix-relay","title":"Fix Relay"},"blocks":"plan"},
                                      {"kind":"waiver","link":"/api/v1/waivers/WR-2",
                                       "plan":{"id":"drop-legacy-api","title":"Drop legacy API"},"blocks":"plan"},
                                      {"kind":"stalled","link":"/api/v1/plans/fix-relay",
                                       "plan":{"id":"fix-relay","title":"Fix Relay"},"blocks":"plan"}]}
                                    """);
                case "/api/v1/plans" -> response.json(200, """
                                    {"plans":[
                                      {"id":"drop-legacy-api","title":"Drop legacy API","state":"waiting_for_you"},
                                      {"id":"fix-relay","title":"Fix Relay","state":"running"},
                                      {"id":"docs-typo","title":"Docs typo","state":"paused"}]}
                                    """);
                case "/api/v1/projects" -> response.json(200, """
                                    {"projects":[
                                      {"project_id":"pm-mcp-clients","display_name":"pm-mcp-clients"},
                                      {"project_id":"plan-marshall","display_name":"plan-marshall"}]}
                                    """);
                case "/api/v1/epics" -> response.json(200, """
                                    {"epics":[{"id":"relay-hardening","title":"Relay Hardening"}]}
                                    """);
                case "/api/v1/reports" -> response.json(200, """
                                    {"items":[{"id":"rep-0143","subject":"Ended: no change"}]}
                                    """);
                default -> response.send(404, null, "");
            }
        });
        var terminal = new DumbTerminal("xterm", "xterm-256color", new ByteArrayInputStream(new byte[0]),
                            new ByteArrayOutputStream(), StandardCharsets.UTF_8);
        var context = new OperatorContext(runtime.environment(), tempDir, true,
                            ClientEnvironment.capture(runtime.environment()), () -> terminal, null);
        return new Fixture(runtime, new ConsoleCompleter(context));
    }

    private static List<Candidate> complete(ConsoleCompleter completer, String buffer) {
        var candidates = new ArrayList<Candidate>();
        completer.complete(null, new DefaultParser().parse(buffer, buffer.length()), candidates);
        return candidates;
    }

    private static List<String> values(List<Candidate> candidates) {
        return candidates.stream().map(Candidate::value).toList();
    }

    @Test
    @DisplayName("after a verb the sub-verbs and options come from the model with their descriptions")
    void afterVerb() throws Exception {
        var fx = fixture();
        var runtime = fx.runtime();
        try (runtime) {
            var candidates = complete(fx.completer(), "config ");

            assertAll(
                                () -> assertTrue(values(candidates).contains("language"), values(candidates).toString()),
                                () -> assertTrue(values(candidates).contains("harnesses"), values(candidates).toString()),
                                () -> assertTrue(candidates.stream().allMatch(c -> !c.descr().isBlank()),
                                                    candidates.toString()),
                                () -> assertTrue(candidates.stream().allMatch(c -> c.group() != null
                                                    && c.group().contains("config")), candidates.toString())
            );
        }
    }

    @Test
    @DisplayName("after an option its values are completed with descriptions")
    void afterOption() throws Exception {
        var fx = fixture();
        var runtime = fx.runtime();
        try (runtime) {
            var candidates = complete(fx.completer(), "plans --by ");

            assertAll(
                                () -> assertEquals(List.of("plan", "epic"), values(candidates)),
                                () -> assertTrue(candidates.getFirst().descr().contains("Group"), candidates.toString())
            );
        }
    }

    @Test
    @DisplayName("answer completes the open decision and waiver ids with descriptions")
    void answerIds() throws Exception {
        var fx = fixture();
        var runtime = fx.runtime();
        try (runtime) {
            var candidates = complete(fx.completer(), "answer ");
            var ids = candidates.stream().filter(c -> !c.value().startsWith("-")).toList();

            assertAll(
                                () -> assertTrue(values(candidates).contains("--reason"), values(candidates).toString()),
                                () -> assertEquals(List.of("Q-007", "WR-2"), values(ids)),
                                () -> assertTrue(ids.getFirst().descr().contains("Fix Relay"), candidates.toString()),
                                () -> assertTrue(ids.getFirst().descr().contains("waiting for you"),
                                                    candidates.toString()),
                                () -> assertTrue(ids.getFirst().group().contains("answer <id>"),
                                                    candidates.toString())
            );
        }
    }

    @Test
    @DisplayName("plan completes its sub-verbs and live plan ids, what waits first, then what runs, then the rest")
    void planIdsWaitingFirst() throws Exception {
        var fx = fixture();
        var runtime = fx.runtime();
        try (runtime) {
            var candidates = complete(fx.completer(), "plan ");
            var live = candidates.stream().filter(c -> List.of("drop-legacy-api", "fix-relay", "docs-typo")
                                .contains(c.value())).toList();

            assertAll(
                                () -> assertTrue(values(candidates).contains("add"), values(candidates).toString()),
                                () -> assertTrue(values(candidates).contains("--print"), values(candidates).toString()),
                                () -> assertEquals(List.of("drop-legacy-api", "fix-relay", "docs-typo"),
                                                    live.stream().map(Candidate::value).toList()),
                                () -> assertEquals("Drop legacy API \u00b7 waiting for you", live.get(0).descr()),
                                () -> assertEquals("Fix Relay \u00b7 running", live.get(1).descr()),
                                () -> assertEquals("Docs typo \u00b7 paused", live.get(2).descr()),
                                () -> assertTrue(live.getFirst().group().contains("waiting first"),
                                                    live.getFirst().group())
            );
        }
    }

    @Test
    @DisplayName("--project completes the enrolled projects, the working directory and the list")
    void projectValues() throws Exception {
        var fx = fixture();
        var runtime = fx.runtime();
        try (runtime) {
            var candidates = complete(fx.completer(), "plans --project ");

            assertAll(
                                () -> assertEquals(List.of("pm-mcp-clients", "plan-marshall", ".", "?"),
                                                    values(candidates)),
                                () -> assertTrue(candidates.stream().allMatch(c -> !c.descr().isBlank()),
                                                    candidates.toString()),
                                () -> assertEquals(MessageCatalogue.format("en", "operator.completion.project.dot",
                                                    Map.of()), candidates.get(2).descr())
            );
        }
    }

    @Test
    @DisplayName("the typo menu headings come from the catalogue and carry no colour")
    void typoMenuHeadingsAndNoColour() {
        var en = PmConsole.completionVariables("en");
        var de = PmConsole.completionVariables("de");

        assertAll(
                            () -> assertEquals("did you mean", en.get(LineReader.OTHERS_GROUP_NAME)),
                            () -> assertEquals("did you mean", en.get(LineReader.ORIGINAL_GROUP_NAME)),
                            () -> assertEquals("meintest du", de.get(LineReader.OTHERS_GROUP_NAME)),
                            () -> assertEquals("meintest du", de.get(LineReader.ORIGINAL_GROUP_NAME)),
                            () -> assertFalse(String.valueOf(en.get(LineReader.COMPLETION_STYLE_GROUP)).contains("fg:")),
                            () -> assertFalse(String.valueOf(en.get(LineReader.COMPLETION_STYLE_LIST_GROUP))
                                                .contains("fg:"))
        );
    }

    @Test
    @DisplayName("the typo matcher drops the typed word itself and keeps the catalogue verbs")
    void typoMatcherDropsTheTypedWord() {
        var matcher = new ConsoleCompletionMatcher();
        var line = new CompletingParsedLine() {
            @Override
            public String word() {
                return "plsn";
            }

            @Override
            public int wordCursor() {
                return 4;
            }

            @Override
            public int wordIndex() {
                return 0;
            }

            @Override
            public List<String> words() {
                return List.of("plsn");
            }

            @Override
            public String line() {
                return "plsn";
            }

            @Override
            public int cursor() {
                return 4;
            }

            @Override
            public CharSequence escape(CharSequence candidate, boolean quote) {
                return candidate;
            }

            @Override
            public int rawWordCursor() {
                return 4;
            }

            @Override
            public int rawWordLength() {
                return 4;
            }
        };
        matcher.compile(Map.of(LineReader.Option.COMPLETE_MATCHER_TYPO, true), true, line, false, 3,
                            LineReader.ORIGINAL_GROUP_NAME);

        var matches = matcher.matches(List.of(
                            new Candidate("plan", "plan", "verbs", "sub-verbs", null, null, true),
                            new Candidate("plans", "plans", "verbs", "overview", null, null, true)));

        assertEquals(List.of("plan", "plans"),
                            matches.stream().map(Candidate::value).sorted().toList());
    }

    @Test
    @DisplayName("dialogue reads disable history and completion, and the console prompt turns both back on")
    void dialogueReadsDisableHistoryAndCompletion() throws Exception {
        var rendered = new ByteArrayOutputStream();
        try (var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), rendered)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            PmConsole.setDialogueMode(reader, true);
            assertAll(
                                () -> assertEquals(Boolean.TRUE, reader.getVariable(LineReader.DISABLE_HISTORY)),
                                () -> assertEquals(Boolean.TRUE, reader.getVariable(LineReader.DISABLE_COMPLETION))
            );
            PmConsole.setDialogueMode(reader, false);
            assertAll(
                                () -> assertNotEquals(Boolean.TRUE, reader.getVariable(LineReader.DISABLE_HISTORY)),
                                () -> assertNotEquals(Boolean.TRUE, reader.getVariable(LineReader.DISABLE_COMPLETION))
            );
        }
    }

    @Test
    @DisplayName("the reverse-search label is the catalogue text in both languages")
    void reverseSearchLabel() {
        assertAll(
                            () -> assertEquals("reverse search: ",
                                                MessageCatalogue.format("en", "operator.console.history.search", Map.of())),
                            () -> assertEquals("R\u00fcckw\u00e4rtssuche: ",
                                                MessageCatalogue.format("de", "operator.console.history.search", Map.of()))
        );
    }
}
