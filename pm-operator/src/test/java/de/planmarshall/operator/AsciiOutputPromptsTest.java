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
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.chat.ChatEndedEvent;
import de.planmarshall.api.resource.HarnessEnrolmentResource;
import de.planmarshall.api.resource.StoreDigestComparison;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * Verifies D1 of PLAN-241: every prompt, {@code printAbove}, find-field, OSC title/notification,
 * and too-narrow message converts non-ASCII glyphs and characters through {@link AsciiOutput} under
 * {@code LANG=C} before JLine writes them to the terminal.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@DisplayName("LANG=C converts every JLine prompt, printAbove, find field, and OSC sequence")
@Timeout(30)
class AsciiOutputPromptsTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private Path binRoot;
    private Path bin;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        binRoot = Files.createTempDirectory(Path.of("/tmp"), "pm-ascii-harness");
        bin = Files.createDirectories(binRoot.resolve("bin"));
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
        if (binRoot != null) {
            try (var walk = Files.walk(binRoot)) {
                for (var path : walk.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private Map<String, String> langCEnv() {
        var env = new HashMap<>(fixture.environment());
        env.remove("LC_ALL");
        env.remove("LC_CTYPE");
        env.remove("LC_MESSAGES");
        env.put("LANG", "C");
        env.put("PATH", bin.toString());
        return env;
    }

    private OperatorContext langCContext(String input, ByteArrayOutputStream terminalOut) {
        var env = langCEnv();
        var inStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        return new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                            () -> new DumbTerminal(inStream, terminalOut), null);
    }

    private static void assertAllAscii(byte[] bytes, String label) {
        for (int index = 0; index < bytes.length; index++) {
            int value = bytes[index] & 0xFF;
            if (value >= 0x80) {
                var text = new String(bytes, StandardCharsets.UTF_8);
                throw new AssertionError("%s emitted non-ASCII byte 0x%02X at offset %d: %s"
                                    .formatted(label, value, index, text));
            }
        }
    }

    private Path fakeExecutable(String name, String versionOutput) throws IOException {
        var path = bin.resolve(name);
        Files.writeString(path, "#!/bin/sh\nprintf '%s\\n' \"" + versionOutput + "\"\nexit 0\n");
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rwx------"));
        return path.toRealPath();
    }

    @Test
    @DisplayName("JLine itself never converts chevron or running glyphs to '>' on dumb/US-ASCII or UTF-8 terminals")
    void jlineDoesNotConvertGlyphsOnDumbOrAsciiTerminal() throws Exception {
        var asciiOut = new ByteArrayOutputStream();
        try (var asciiTerm = new DumbTerminal("dumb-ascii", "dumb",
                                 new ByteArrayInputStream("ok\n".getBytes(StandardCharsets.US_ASCII)),
                                 asciiOut, StandardCharsets.US_ASCII)) {
            var reader = LineReaderBuilder.builder().terminal(asciiTerm).build();
            reader.readLine("Ask" + StartPrompt.SUFFIX);
            reader.printAbove("  " + Glyphs.RUNNING + " hello");
        }
        var asciiRendered = asciiOut.toString(StandardCharsets.US_ASCII);

        var utf8Out = new ByteArrayOutputStream();
        try (var utf8Term = new DumbTerminal(
                                 new ByteArrayInputStream("ok\n".getBytes(StandardCharsets.UTF_8)), utf8Out)) {
            var reader = LineReaderBuilder.builder().terminal(utf8Term).build();
            reader.readLine("Ask" + StartPrompt.SUFFIX);
        }

        assertAll(
                            () -> assertFalse(asciiRendered.contains("> "),
                                                "JLine US-ASCII turned chevron into '?', never '>': " + asciiRendered),
                            () -> assertTrue(asciiRendered.contains("?"), asciiRendered),
                            () -> assertTrue(utf8Out.toString(StandardCharsets.UTF_8).contains(Glyphs.CHEVRON),
                                                "Default DumbTerminal keeps UTF-8 chevron unaltered"));
    }

    @Test
    @DisplayName("StartPrompt.askInlineRaw converts SUFFIX chevron to '>' under LANG=C")
    void startPromptReadRawConvertsUnderLangC() {
        var input = Generators.letterStrings(4, 10).next();
        var label = Generators.letterStrings(4, 10).next();
        var termOut = new ByteArrayOutputStream();
        var context = langCContext(input + "\n", termOut);
        var prompt = new StartPrompt(context, new PrintWriter(out), "en", false);

        var answer = prompt.askInlineRaw(label + StartPrompt.SUFFIX, "s", "n", null, null);

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertEquals(input, answer),
                            () -> assertAllAscii(bytes, "StartPrompt.askInlineRaw"),
                            () -> assertTrue(text.contains(label + "   > "), text));
    }

    @Test
    @DisplayName("StartPrompt.above converts printAbove glyphs under LANG=C")
    void startPromptAboveConvertsUnderLangC() {
        var termOut = new ByteArrayOutputStream();
        var context = langCContext("", termOut);
        var prompt = new StartPrompt(context, new PrintWriter(out), "en", false);

        prompt.above("  " + Glyphs.RUNNING + " working " + Glyphs.CHECK);

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertAllAscii(bytes, "StartPrompt.above"),
                            () -> assertTrue(text.contains(">> working +"), text));
    }

    @Test
    @DisplayName("ChoicePrompt created from StartPrompt honours OperatorContext LANG=C")
    void choicePromptHonoursContextLangC() {
        var termOut = new ByteArrayOutputStream();
        var context = langCContext("a\n", termOut);
        var prompt = new StartPrompt(context, new PrintWriter(out), "en", false);
        var choice = new ChoicePrompt(prompt, "state.id").addChoice("a", "Accept");

        var selected = choice.ask();

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertEquals("a", selected.key()),
                            () -> assertAllAscii(bytes, "ChoicePrompt"),
                            () -> assertTrue(text.contains("  > "), text));
    }

    @Test
    @DisplayName("EnrolHarnessCommand confirm prompt converts chevron under LANG=C")
    void enrolHarnessPromptConvertsUnderLangC() throws Exception {
        var executable = fakeExecutable("claude", "2.4.1 (Claude Code)");
        fixture.start((request, response) -> {
            if ("/api/v1/harnesses/claude".equals(request.target())) {
                response.send(404, null, "");
            } else {
                response.json(200, new HarnessEnrolmentResource("claude", executable.toString(),
                                    "2.4.1", "abc", HarnessEnrolmentResource.Status.ENROLLED).toJson());
            }
        });
        var termOut = new ByteArrayOutputStream();
        var context = langCContext("n\n", termOut);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "enrol-harness", "claude");

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertAllAscii(bytes, "EnrolHarnessCommand"),
                            () -> assertTrue(text.contains("> "), text));
    }

    @Test
    @DisplayName("AcceptEditCommand confirm prompt converts chevron under LANG=C")
    void acceptEditPromptConvertsUnderLangC() throws Exception {
        var sha1 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
        var sha2 = "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824";
        fixture.start((request, response) -> {
            if ("GET".equals(request.method()) && request.target().contains("/digest")) {
                response.json(200, new StoreDigestComparison("enrolments/demo.json", 10L, sha1, 20L, sha2,
                                    "changed").toJson());
            } else {
                response.send(404, null, "");
            }
        });
        var termOut = new ByteArrayOutputStream();
        var context = langCContext("n\n", termOut);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                            "accept-edit", "enrolment", "demo");

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertAllAscii(bytes, "AcceptEditCommand"),
                            () -> assertTrue(text.contains("> "), text));
    }

    @Test
    @DisplayName("AnswerCommand readLineSafe converts prompt chevron under LANG=C")
    void answerCommandPromptConvertsUnderLangC() throws Exception {
        fixture.start(OpenDecisions.listing((request, response) -> {
            if ("GET".equals(request.method()) && request.target().startsWith("/api/v1/plans/fix-relay/decisions/WR-7")) {
                response.json(200, """
                                    {"id":"WR-7","is_waiver":true,"subject":"plan fix-relay","plan":"fix-relay",
                                     "waiver_gate":"coverage","waiver_reason":"generated"}
                                    """);
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/WR-7"));
        var termOut = new ByteArrayOutputStream();
        var context = langCContext("q\n", termOut);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "answer", "WR-7");

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertAllAscii(bytes, "AnswerCommand"),
                            () -> assertTrue(text.contains("> "), text));
    }

    @Test
    @DisplayName("ConfigCommand consents withdraw prompt converts chevron under LANG=C")
    void configConsentsPromptConvertsUnderLangC() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, """
                                    {"revision":1,"aspects":[],"language_interface":"en","language_model":"en",
                                     "documents_mode":"ask","consents":[{"kind":"scan_harnesses","status":"remembered",
                                     "remember":true,"channel":"terminal"}],"credentials":[]}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });
        var termOut = new ByteArrayOutputStream();
        var context = langCContext("q\n", termOut);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "config", "consents");

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertAllAscii(bytes, "ConfigCommand"),
                            () -> assertTrue(text.contains("> "), text));
    }

    @Test
    @DisplayName("ProjectCommand release prompt converts chevron under LANG=C")
    void projectReleasePromptConvertsUnderLangC() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/projects/old-app".equals(request.target())) {
                response.json(200, "{\"project_id\":\"old-app\",\"display_name\":\"old-app\"}");
            } else {
                response.json(200, "{}");
            }
        });
        var termOut = new ByteArrayOutputStream();
        var context = langCContext("done\nn\n", termOut);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "project", "release", "old-app");

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertAllAscii(bytes, "ProjectCommand"),
                            () -> assertTrue(text.contains("> "), text));
    }

    @Test
    @DisplayName("ProjectSelector prompt converts chevron under LANG=C")
    void projectSelectorPromptConvertsUnderLangC() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/projects".equals(request.target())) {
                response.json(200, """
                                    {"favourites":[],"recent":[],
                                     "all_projects":[{"project_id":"alpha","display_name":"alpha","readiness":"ready",
                                             "needs_operator_count":0,"active_plans_count":0,"active_epics_count":0,
                                             "is_favourite":false,"is_released":false},
                                            {"project_id":"beta","display_name":"beta","readiness":"ready",
                                             "needs_operator_count":0,"active_plans_count":0,"active_epics_count":0,
                                             "is_favourite":false,"is_released":false}],
                                     "being_added":[]}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });
        var termOut = new ByteArrayOutputStream();
        var env = langCEnv();
        var terminal = new DumbTerminal(
                            new ByteArrayInputStream("1\n".getBytes(StandardCharsets.UTF_8)), termOut);
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                            () -> terminal, null);
        var reader = LineReaderBuilder.builder().terminal(terminal).build();

        var rewritten = ProjectSelector.rewrite(context, AsciiOutput.of(new PrintWriter(out), env),
                            AsciiOutput.of(new PrintWriter(err), env),
                            new String[]{"plans", "--project", "?"}, reader);

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertEquals(3, rewritten.args().size(), "err=" + err + " out=" + out),
                            () -> assertAllAscii(bytes, "ProjectSelector"),
                            () -> assertTrue(text.contains("> "), text + " err=" + err));
    }

    @Test
    @DisplayName("RolesCommand qualify confirmation converts chevron under LANG=C")
    void rolesQualifyPromptConvertsUnderLangC() throws Exception {
        fixture.start((request, response) -> response.json(200, """
                            {"role":"implementer","name":"implementer","summary":"implementer role",
                             "tools":["edit"],"details":{}}
                            """));
        var termOut = new ByteArrayOutputStream();
        var context = langCContext("n\n", termOut);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                            "roles", "qualify", "implementer");

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertAllAscii(bytes, "RolesCommand"),
                            () -> assertTrue(text.contains("> "), text));
    }

    @Test
    @DisplayName("WebCommand devices revoke confirmation converts chevron under LANG=C")
    void webDevicesRevokePromptConvertsUnderLangC() throws Exception {
        var now = Instant.now().toString();
        fixture.start((request, response) -> {
            if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, """
                                    [{"device_id":"dev-1","label":"Firefox","paired_from":"loopback",
                                      "created_at":"%s","last_used_at":"%s"}]
                                    """.formatted(now, now));
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"web\":{\"enabled\":true,\"lan\":false,\"port\":7420}}");
            } else {
                response.send(404, null, "");
            }
        });
        var termOut = new ByteArrayOutputStream();
        var context = langCContext("n\n", termOut);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                            "web", "devices", "revoke", "dev-1");

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertAllAscii(bytes, "WebCommand"),
                            () -> assertTrue(text.contains("> "), text));
    }

    @Test
    @DisplayName("ChatStreamFollower printAbove and writing prompt convert under LANG=C")
    void chatStreamFollowerPrintAboveConvertsUnderLangC() throws Exception {
        var promptShown = new CountDownLatch(1);
        fixture.start((request, response) -> {
            if ("/api/v1/plans/fix-relay/events".equals(request.target())) {
                try (var stream = response.events(200)) {
                    try {
                        promptShown.await(5L, TimeUnit.SECONDS);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                    stream.send("chat.turn.started",
                                        "{\"turn_id\":\"t-1\",\"chat_id\":\"c-1\","
                                                            + "\"kind\":\"message\",\"author\":\"planner\",\"format\":\"markdown\","
                                                            + "\"untrusted\":false,\"model\":\"sonnet\","
                                                            + "\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"}}");
                    stream.send("chat.turn.delta",
                                        "{\"turn_id\":\"t-1\",\"chat_id\":\"c-1\",\"text\":\"b\\u00fcro \\u25b6 ok\\n\"}");
                    stream.send("chat.turn.completed",
                                        "{\"turn_id\":\"t-1\",\"chat_id\":\"c-1\","
                                                            + "\"kind\":\"message\",\"status\":\"complete\",\"untrusted\":false,"
                                                            + "\"text\":\"b\\u00fcro \\u25b6 ok\\n\"}");
                }
            } else {
                response.send(404, null, "");
            }
        });
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var env = langCEnv();
            var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                                virtual::terminal, null);
            var client = new WorkActionsClient(context);
            var follower = ChatStreamFollower.open(client, "plan", "fix-relay", "en", _ -> {
            }, new ChatStreamFollower.Listener() {
                @Override
                public void notice(ChatStreamFollower.NoticeTurn notice) {
                    // Notices are not asserted in followReply's prompt/printAbove test.
                }

                @Override
                public boolean ended(ChatEndedEvent ended) {
                    return false;
                }
            }, true);
            var releaser = CompletableFuture.runAsync(() -> {
                try {
                    assertTrue(virtual.awaitOutput("> ", 1, 5_000L));
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                } finally {
                    promptShown.countDown();
                }
            });
            try (follower) {
                var reader = LineReaderBuilder.builder().terminal(virtual.terminal()).build();
                follower.followReply(reader, "c-1", "t-op", "planner", new HashSet<>());
            }
            releaser.get(5L, TimeUnit.SECONDS);

            var raw = virtual.rawOutput();
            var bytes = raw.getBytes(StandardCharsets.UTF_8);
            assertAll(
                                () -> assertAllAscii(bytes, "ChatStreamFollower"),
                                () -> assertTrue(raw.contains("> "), raw),
                                () -> assertTrue(raw.contains("buero >> ok"), raw));
        }
    }

    @Test
    @DisplayName("FindCommand slash field converts prompt chevron under LANG=C")
    void findCommandSlashFieldConvertsUnderLangC() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var env = langCEnv();
            var reader = LineReaderBuilder.builder().terminal(virtual.terminal()).build();
            virtual.type("a\u001b");

            FindCommand.readField(reader, env, "Query" + StartPrompt.SUFFIX);

            var raw = virtual.rawOutput();
            assertAllAscii(raw.getBytes(StandardCharsets.UTF_8), "FindCommand.readField");
            assertTrue(raw.contains("Query   > "), raw);
        }
    }

    @Test
    @DisplayName("FindCommand slash field echoes non-ASCII keystroke as ASCII under LANG=C")
    void findCommandSlashFieldEchoesNonAsciiKeystrokeAsAsciiUnderLangC() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var env = langCEnv();
            var reader = LineReaderBuilder.builder().terminal(virtual.terminal()).build();
            var enteredFuture = CompletableFuture.supplyAsync(
                                () -> FindCommand.readField(reader, env, "Query" + StartPrompt.SUFFIX));
            assertTrue(virtual.awaitOutput("Query   > ", 1, 5_000L));
            virtual.type("a\u00e4\r");

            var entered = enteredFuture.get(5L, TimeUnit.SECONDS);

            var raw = virtual.rawOutput();
            assertAllAscii(raw.getBytes(StandardCharsets.UTF_8), "FindCommand.readField echo");
            assertAll(
                                () -> assertEquals("a\u00e4", entered),
                                () -> assertTrue(raw.contains("Query   > aae"), raw));
        }
    }

    @Test
    @DisplayName("FindCommand slash field erases only rendered single cell after wide character under LANG=C")
    void findCommandSlashFieldBackspaceAfterWideCharUnderLangC() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var env = langCEnv();
            var reader = LineReaderBuilder.builder().terminal(virtual.terminal()).build();
            var enteredFuture = CompletableFuture.supplyAsync(
                                () -> FindCommand.readField(reader, env, "Query" + StartPrompt.SUFFIX));
            assertTrue(virtual.awaitOutput("Query   > ", 1, 5_000L));
            virtual.type("a\u754c");
            assertTrue(virtual.awaitOutput("a?", 1, 5_000L));
            virtual.type("\b\r");

            var entered = enteredFuture.get(5L, TimeUnit.SECONDS);

            var raw = virtual.rawOutput();
            assertAllAscii(raw.getBytes(StandardCharsets.UTF_8), "FindCommand.readField backspace");
            assertAll(
                                () -> assertEquals("a", entered),
                                () -> assertTrue(raw.contains("a?\b \b"), raw),
                                () -> assertFalse(raw.contains("a?\b \b\b \b"),
                                                    "backspace must erase one cell for '?', not two: " + raw));
        }
    }

    @Test
    @DisplayName("TerminalTitle and PmConsole notification convert OSC payloads under LANG=C")
    void consoleTitleAndNotificationConvertUnderLangC() throws Exception {
        var calls = new AtomicInteger();
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                calls.incrementAndGet();
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,"
                                    + "\"needs_operator\":{\"question\":2,\"decision\":1}}");
            } else {
                response.send(404, null, "");
            }
        });
        var rendered = new ByteArrayOutputStream();
        try (var terminal = new DumbTerminal("xterm", "xterm-256color",
                                 new ByteArrayInputStream(new byte[0]), rendered, StandardCharsets.UTF_8)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var env = langCEnv();
            // A terminal that shows desktop notifications, so that the payload is written at all.
            env.put("TERM_PROGRAM", "WezTerm");
            var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                                () -> terminal, null);
            var console = new PmConsole(context);
            var event = Map.<String, Object>of("event", "decision.opened",
                                "scope", Map.of("kind", "plan", "id", "b\u00fcro"),
                                "address", "b\u00fcro/Q-7", "revision", 1);

            console.applyConsoleEvent("decision.opened", event, reader);
        }

        var bytes = rendered.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertTrue(text.contains("\u001b]0;"), text),
                            () -> assertTrue(text.contains("\u001b]9;"), text),
                            () -> assertAllAscii(bytes, "TerminalTitle and PmConsole.notifyOperator"));
    }

    @Test
    @DisplayName("CredentialsCommand store confirmation converts chevron under LANG=C")
    void credentialsStoreConfirmConvertsUnderLangC() throws Exception {
        fixture.start((request, response) -> {
            if ("GET".equals(request.method()) && "/api/v1/credentials/github".equals(request.target())) {
                response.json(200, "{\"status\":\"present\",\"token_path\":\"os\"}");
            } else {
                response.json(200, "{\"status\":\"stored\"}");
            }
        });
        var token = Generators.letterStrings(8, 12).next();
        var termOut = new ByteArrayOutputStream();
        var context = langCContext(token + "\nb\n", termOut);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "credentials", "rotate", "github");

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertAllAscii(bytes, "CredentialsCommand"),
                            () -> assertTrue(text.contains("> "), text + " err=" + err));
    }

    // Eight verbs run one after the other: on a loaded machine they pass the limit of the class.
    @Test
    @Timeout(120)
    @DisplayName("a --json verb typed in the console writes the one-shot bytes under LANG=C")
    void consoleJsonVerbWritesTheOneShotBytesUnderLangC() throws Exception {
        startMachineWithNonAsciiText();
        var env = langCEnv();

        var oneShotStatus = oneShot(env, "status", "--json");
        var oneShotPlans = oneShot(env, "plans", "--json");
        var oneShotNeeds = oneShot(env, "needs", "--json");
        var oneShotSystem = oneShot(env, "system", "--json");
        var console = consoleRun(env, "status --json", "plans --json", "needs --json", "system --json", "exit");

        assertAll(
                            () -> assertTrue(console.contains(oneShotStatus.strip()),
                                                "status --json in the console is not the one-shot bytes: " + console),
                            () -> assertTrue(console.contains(oneShotPlans.strip()),
                                                "plans --json in the console is not the one-shot bytes: " + console),
                            () -> assertTrue(console.contains(oneShotNeeds.strip()),
                                                "needs --json in the console is not the one-shot bytes: " + console),
                            () -> assertTrue(console.contains(oneShotSystem.strip()),
                                                "system --json in the console is not the one-shot bytes: " + console),
                            () -> assertTrue(console.contains(NON_ASCII_TEXT),
                                                "the machine-readable document keeps its own characters: " + console));
    }

    @Test
    @DisplayName("a refused --json request in the console prints the JSON error body, unconverted, under LANG=C")
    void consoleRefusedJsonPrintsTheErrorBodyUnconvertedUnderLangC() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, READY_STATUS);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[]");
            } else {
                // An unknown code keeps the body's own text, and the text is non-ASCII: a run that
                // glyph-substitutes its error stream would turn the umlaut into the ASCII fallback.
                response.send(404, null, "{\"error\":\"runtime_refused_this\",\"message\":\"B\u00fcro fehlt\"}");
            }
        });
        var env = langCEnv();

        var console = consoleRun(env, "plans --json", "exit");

        // In the console stdout and stderr are one stream, and a machine-readable run's error is the
        // error document there too: no glyph of the human refusal renderer reaches the stream, and
        // the document keeps its own characters.
        assertAll(
                            () -> assertTrue(console.contains(
                                                                    "{\"error\":\"runtime_refused_this\",\"message\":"
                                                                                        + "\"The runtime refused: B\u00fcro fehlt\"}"),
                                                "the refusal of a --json run is the JSON error body, unconverted: " + console),
                            () -> assertFalse(console.contains(Glyphs.CROSS + " "),
                                                "the human refusal renderer does not run beside it: " + console));
    }

    @Test
    @DisplayName("a --json usage error under LANG=C is converted to ASCII on stderr")
    void jsonUsageErrorIsConvertedUnderLangC() {
        var env = langCEnv();
        var standardOut = new StringWriter();
        var standardErr = new StringWriter();
        var context = new OperatorContext(env, tempDir, false, ClientEnvironment.capture(env), null, null);

        var code = PmOperator.execute(context, new PrintWriter(standardOut, true),
                            new PrintWriter(standardErr, true), "status", "--json", "--no-such-option");

        var bytes = standardErr.toString().getBytes(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertEquals(2, code, "a usage error exits 2: " + standardErr),
                            () -> assertAllAscii(bytes, "PmOperator.handleParameterException"),
                            () -> assertTrue(standardErr.toString()
                                                                    .contains("x --no-such-option is not an option for status. -> pm-operator status --help lists them."),
                                                "the cross and the arrow are converted: " + standardErr));
    }

    @Test
    @DisplayName("a --json run that asks for help writes no non-ASCII byte under LANG=C")
    void jsonHelpIsAsciiUnderLangC() {
        var env = langCEnv();
        var context = new OperatorContext(env, tempDir, false, ClientEnvironment.capture(env), null, null);

        var verbOut = new StringWriter();
        var verbErr = new StringWriter();
        var verbCode = PmOperator.execute(context, new PrintWriter(verbOut, true),
                            new PrintWriter(verbErr, true), "status", "--json", "--help");

        var rootOut = new StringWriter();
        var rootErr = new StringWriter();
        var rootCode = PmOperator.execute(context, new PrintWriter(rootOut, true),
                            new PrintWriter(rootErr, true), "--json", "--help");

        assertAll(
                            () -> assertEquals(0, verbCode, "status --help succeeds: " + verbErr),
                            () -> assertTrue(verbOut.toString().contains("--watch"),
                                                "status's usage lists its options: " + verbOut),
                            () -> assertTrue(verbErr.toString().isEmpty(), "no usage error on stderr: " + verbErr),
                            () -> assertAllAscii(verbOut.toString().getBytes(StandardCharsets.UTF_8),
                                                "status --json --help stdout"),
                            () -> assertAllAscii(verbErr.toString().getBytes(StandardCharsets.UTF_8),
                                                "status --json --help stderr"),
                            () -> assertEquals(0, rootCode, "the root's help exits 0: " + rootErr),
                            () -> assertTrue(rootOut.toString().contains("--tui"),
                                                "the root's usage text reached stdout: " + rootOut),
                            () -> assertAllAscii(rootOut.toString().getBytes(StandardCharsets.UTF_8),
                                                "pm-operator --json --help stdout"),
                            () -> assertAllAscii(rootErr.toString().getBytes(StandardCharsets.UTF_8),
                                                "pm-operator --json --help stderr"));
    }

    @Test
    @DisplayName("a --json run whose option value is -h is refused for that value, never answered with the help")
    void jsonRunWithAnOptionValueOfHelpIsRefusedForTheValue() {
        var env = langCEnv();
        var standardOut = new StringWriter();
        var standardErr = new StringWriter();
        var context = new OperatorContext(env, tempDir, false, ClientEnvironment.capture(env), null, null);

        var code = PmOperator.execute(context, new PrintWriter(standardOut, true),
                            new PrintWriter(standardErr, true), "system", "--json", "--by", "-h");

        assertAll(
                            () -> assertEquals(2, code, "a value outside the closed set is a usage error: " + standardErr),
                            () -> assertAllAscii(standardErr.toString().getBytes(StandardCharsets.UTF_8),
                                                "system --json --by -h stderr"),
                            () -> assertTrue(standardErr.toString()
                                                                    .contains("x -h is not a value for --by. -> Use one of: model, role."),
                                                "an option value of -h is data, not a help request: " + standardErr),
                            () -> assertFalse(standardOut.toString().contains("Usage:"), standardOut.toString()));
    }

    @Test
    @DisplayName("WebCommand devices revoke help keeps every byte ASCII under LANG=C and the interface locale de")
    void webDevicesRevokeHelpConvertsUnderLangCAndGerman() throws Exception {
        var now = Instant.now().toString();
        fixture.start((request, response) -> {
            if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, """
                                    [{"device_id":"dev-1","label":"Firefox","paired_from":"loopback",
                                      "created_at":"%s","last_used_at":"%s"}]
                                    """.formatted(now, now));
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"web\":{\"enabled\":true,\"lan\":false,\"port\":7420}}");
            } else {
                response.send(404, null, "");
            }
        });
        var termOut = new ByteArrayOutputStream();
        var env = langCEnv();
        var context = new OperatorContext(env, tempDir, true,
                            new ClientEnvironment("de_DE.UTF-8", false, List.of(), env),
                            () -> new DumbTerminal(
                                                new ByteArrayInputStream("?\nz\n".getBytes(StandardCharsets.UTF_8)), termOut),
                            null);

        PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                            "web", "devices", "revoke", "dev-1");

        var bytes = termOut.toByteArray();
        var text = out.toString();
        assertAll(
                            () -> assertAllAscii(bytes, "WebCommand revoke prompt"),
                            () -> assertAllAscii(text.getBytes(StandardCharsets.UTF_8), "WebCommand revoke help"),
                            () -> assertTrue(text.contains("bestaetigt"),
                                                "the German revoke help reached the terminal, converted: " + text));
    }

    /** The non-ASCII text the machine-readable documents carry. */
    private static final String NON_ASCII_TEXT = "B\u00fcro";

    @Test
    @DisplayName("a --json --help under a non-UTF-8 German locale writes no non-ASCII byte")
    void jsonHelpIsAsciiUnderGermanNonUtf8() {
        var env = new HashMap<>(langCEnv());
        env.put("LANG", "de_DE.ISO-8859-1");
        var context = new OperatorContext(env, tempDir, false, ClientEnvironment.capture(env), null, null);

        var rootOut = new StringWriter();
        var rootErr = new StringWriter();
        var rootCode = PmOperator.execute(context, new PrintWriter(rootOut, true),
                            new PrintWriter(rootErr, true), "--json", "--help");

        assertAll(
                            () -> assertEquals(0, rootCode, "the root's help exits 0: " + rootErr),
                            () -> assertTrue(rootOut.toString().contains("--tui"),
                                                "the root's usage text reached stdout: " + rootOut),
                            () -> assertAllAscii(rootOut.toString().getBytes(StandardCharsets.UTF_8),
                                                "pm-operator --json --help under de_DE.ISO-8859-1 stdout"),
                            () -> assertAllAscii(rootErr.toString().getBytes(StandardCharsets.UTF_8),
                                                "pm-operator --json --help under de_DE.ISO-8859-1 stderr"));
    }

    /** The ready status the console's entry flow reads. */
    private static final String READY_STATUS = "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                        + "\"web\":{\"enabled\":false,\"port\":7420}}";

    private void startMachineWithNonAsciiText() throws IOException {
        fixture.start((request, response) -> {
            var target = request.target();
            if ("/api/v1/status".equals(target)) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"web\":{\"enabled\":false,\"port\":7420},"
                                    + "\"machine\":\"" + NON_ASCII_TEXT + "\"}");
            } else if ("/api/v1/web/devices".equals(target)) {
                response.json(200, "[]");
            } else if ("/api/v1/projects".equals(target)) {
                response.json(200, "{\"projects\":[{\"project_id\":\"p-buro\",\"display_name\":\""
                                    + NON_ASCII_TEXT + " AG\",\"active_plans_count\":1,"
                                    + "\"active_epics_count\":0,\"needs_operator_count\":1,"
                                    + "\"setup_needs_operator\":false}]}");
            } else if ("/api/v1/projects/p-buro".equals(target)) {
                response.json(200, "{\"project_id\":\"p-buro\",\"display_name\":\"" + NON_ASCII_TEXT
                                    + " AG\",\"plans\":[{\"plan_id\":\"buro-plan\",\"title\":\"" + NON_ASCII_TEXT
                                    + " bauen\",\"current_phase\":\"execute\",\"phase_state\":\"running\","
                                    + "\"tasks_done\":1,\"tasks_total\":2}],\"epics\":[],"
                                    + "\"alongside_landings\":[]}");
            } else if (target.startsWith("/api/v1/machine/needs-operator")) {
                response.json(200, "{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,"
                                    + "\"total\":1,\"items\":[{\"kind\":\"decision\",\"blocks\":\"plan\","
                                    + "\"subject\":\"" + NON_ASCII_TEXT + " entscheiden\"}]}");
            } else if ("/api/v1/system".equals(target)) {
                response.json(200, "{\"status\":\"ready\",\"machine\":\"" + NON_ASCII_TEXT + "\"}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    private String oneShot(Map<String, String> env, String... args) {
        var standardOut = new StringWriter();
        var standardErr = new StringWriter();
        var context = new OperatorContext(env, tempDir, false, ClientEnvironment.capture(env), null, null);
        var code = PmOperator.execute(context, new PrintWriter(standardOut, true),
                            new PrintWriter(standardErr, true), args);
        assertEquals(0, code, "one-shot " + String.join(" ", args) + " exited " + code + ": " + standardErr);
        return standardOut.toString();
    }

    private String consoleRun(Map<String, String> env, String... commands) throws Exception {
        var input = new ByteArrayInputStream((String.join("\n", commands) + "\n")
                            .getBytes(StandardCharsets.UTF_8));
        var rendered = new ByteArrayOutputStream();
        var context = new OperatorContext(env, tempDir, true,
                            new ClientEnvironment("en_US.UTF-8", false, List.of(), env),
                            () -> new DumbTerminal(input, rendered), null);
        assertEquals(0, new PmConsole(context).run());
        return rendered.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("EntryFlow where prompt converts chevron under LANG=C")
    void entryFlowWherePromptConvertsUnderLangC() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"onboarding\",\"onboarded\":false,\"version\":\"0.9.0\"}");
            } else if ("/api/v1/project-onboardings".equals(request.target())) {
                response.json(200, "{\"onboardings\":[]}");
            } else {
                response.send(404, null, "");
            }
        });
        var termOut = new ByteArrayOutputStream();
        var env = langCEnv();
        try (var terminal = new DumbTerminal(
                                 new ByteArrayInputStream("e\n".getBytes(StandardCharsets.UTF_8)), termOut)) {
            var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                                () -> terminal, null);
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            new EntryFlow(context).run(AsciiOutput.of(new PrintWriter(out), env), reader);
        }

        var bytes = termOut.toByteArray();
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertAll(
                            () -> assertAllAscii(bytes, "EntryFlow"),
                            () -> assertTrue(text.contains("> "), text));
    }
}
