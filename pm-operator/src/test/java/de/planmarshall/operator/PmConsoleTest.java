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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.Reference;
import org.jline.reader.UserInterruptException;
import org.jline.reader.impl.LineReaderImpl;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.http.SseEvent;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.dialogue.OnboardingSource;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("PmConsole")
class PmConsoleTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    /**
     * @param output the console's whole output
     * @param opener the words that begin the sentence naming the verbs
     * @param closer the words that end it
     * @return the words of that sentence, tokenized so a missing one cannot hide inside another;
     *         the sentence may be wrapped over several lines
     */
    private static List<String> helpVerbs(String output, String opener, String closer) {
        var lines = output.lines().toList();
        var start = -1;
        for (int index = 0; index < lines.size(); index++) {
            if (lines.get(index).contains(opener)) {
                start = index;
                break;
            }
        }
        if (start < 0) {
            throw new AssertionError("no help verb line in: " + output);
        }
        var sentence = new StringBuilder();
        var end = -1;
        for (int index = start; index < lines.size(); index++) {
            if (!sentence.isEmpty()) {
                sentence.append(' ');
            }
            sentence.append(lines.get(index));
            if (sentence.indexOf(closer) >= 0) {
                end = index;
                break;
            }
        }
        if (end < 0) {
            throw new AssertionError("no help verb line in: " + output);
        }
        var text = sentence.toString();
        return words(text.substring(0, text.indexOf(closer) + closer.length()));
    }

    private static List<String> words(String line) {
        return Arrays.stream(line.split("[^a-z-]+"))
                            .filter(word -> !word.isBlank())
                            .toList();
    }

    /**
     * @param text   the console's whole output
     * @param needle the text to count
     * @return the number of lines that carry the text
     */
    private static long occurrences(String text, String needle) {
        return text.lines().filter(line -> line.contains(needle)).count();
    }

    @Test
    @DisplayName("exits cleanly with code 0 on 'exit'")
    void exitsOnExitCommand() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                    """);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[{\"label\":\"local browser\",\"paired_by\":\"open\"}]");
            } else {
                response.send(404, null, "");
            }
        });

        var inStream = new ByteArrayInputStream("exit\n".getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();

        var context = new OperatorContext(
                            fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(inStream, outStream),
                            null
        );

        int exitCode = new PmConsole(context).run();

        assertEquals(0, exitCode);
    }

    /**
     * @param locale   the console's language
     * @param commands the lines typed at its prompt, the last one leaving the console
     * @return the console's whole output
     */
    private String executeConsole(String locale, String... commands) throws Exception {
        var release = new CountDownLatch(1);
        try (var _ = (AutoCloseable) release::countDown) {
            fixture.start((request, response) -> {
                var target = request.target();
                if ("/api/v1/status".equals(target)) {
                    response.json(200, """
                                        {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":false,"port":7420}}
                                        """);
                } else if ("/api/v1/web/devices".equals(target)) {
                    response.json(200, "[]");
                } else if ("/api/v1/reports".equals(target)) {
                    response.json(200, "{\"unread_count\":0,\"items\":[]}");
                } else if ("/api/v1/events".equals(target)) {
                    var stream = response.events(200);
                    stream.chunk(": keepalive\n\n");
                    try {
                        release.await();
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                    }
                    stream.close();
                } else {
                    response.send(404, null, "");
                }
            });
            var input = new ByteArrayInputStream((String.join("\n", commands) + "\n")
                                .getBytes(StandardCharsets.UTF_8));
            var rendered = new ByteArrayOutputStream();
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                new ClientEnvironment(locale, false, List.of(), Map.of()),
                                () -> new DumbTerminal(input, rendered), null);

            assertEquals(0, new PmConsole(context).run());

            return rendered.toString(StandardCharsets.UTF_8);
        }
    }

    @Test
    @DisplayName("help names the design's verbs, the designer line once, and one verb's own usage")
    void helpFollowsTheDesign() throws Exception {
        var output = TestText.plain(executeConsole("en_US.UTF-8", "help", "help plan", "help nosuch", "exit"));

        assertAll(
                            () -> assertEquals(1,
                                                occurrences(output,
                                                                    "Design a plan's process in the web app (web shows the ways in)."),
                                                "the designer line is printed once: " + output),
                            () -> assertTrue(helpVerbs(output, "without the program name", "help <verb> shows")
                                                                    .containsAll(OperatorVerbs.registered()),
                                                "help names every registered verb, got: "
                                                                    + helpVerbs(output, "without the program name",
                                                                    "help <verb> shows")),
                            () -> assertTrue(output.contains("tui"), output),
                            () -> assertTrue(output.contains("! is the alias"), output),
                            () -> assertTrue(TestText.plain(output).contains(MessageCatalogue.format("en",
                                                                    "operator.console.help.body", Map.of()).lines()
                                                                    .filter(line -> line.stripLeading().startsWith("plans"))
                                                                    .findFirst().orElseThrow()),
                                                "help preserves the aligned command column: " + output),
                            () -> assertTrue(output.contains("Usage: pm-operator plan"), output),
                            () -> assertTrue(output.contains("--changes"), output),
                            () -> assertFalse(output.contains("Help for plan"), output),
                            () -> assertTrue(output.contains("nosuch is not a command here; help lists them."), output));
    }

    @Test
    @DisplayName("help prints a verb's own usage in German, and the designer line once")
    void helpFollowsTheDesignInGerman() throws Exception {
        var output = TestText.plain(executeConsole("de_DE.UTF-8", "help", "help plan", "help nosuch", "exit"));

        assertAll(
                            () -> assertEquals(1,
                                                occurrences(output,
                                                                    "Entwirf den Prozess eines Plans in der Web-App (web zeigt die Wege hinein)."),
                                                "the designer line is printed once: " + output),
                            () -> assertTrue(helpVerbs(output, "ohne den Programmnamen", "help <verb> zeigt")
                                                                    .containsAll(OperatorVerbs.registered()),
                                                "help names every registered verb, got: "
                                                                    + helpVerbs(output, "ohne den Programmnamen",
                                                                    "help <verb> zeigt")),
                            () -> assertTrue(output.contains("Verwendung: pm-operator plan"), output),
                            () -> assertTrue(output.contains("--changes"), output),
                            () -> assertTrue(output.contains("Gibt die \u00c4nderungen des Plans in den Scrollback aus"),
                                                "the option description is German: " + output),
                            () -> assertFalse(output.contains("Hilfe zu plan"), output),
                            () -> assertTrue(output.contains("nosuch ist hier kein Befehl; help listet sie."), output));
    }

    @ParameterizedTest(name = "{0}: quit is an unknown verb and exit ends the console")
    @CsvSource(delimiter = '|', value = {
                        "en_US.UTF-8 | is not a verb. \u2192 help lists them.",
                        "de_DE.UTF-8 | ist kein Verb. \u2192 help listet sie auf."})
    @DisplayName("quit is an unknown verb while exit leaves the console, in English and German")
    void quitIsUnknownVerbAndExitEndsConsole(String locale, String expectedSuffix) throws Exception {
        var between = "probe-" + Generators.letterStrings(6, 10).next();
        var after = "after-" + Generators.letterStrings(6, 10).next();
        var output = executeConsole(locale, "quit", between, "exit", after);

        assertAll(
                            () -> assertTrue(output.contains("\u2717 quit " + expectedSuffix), output),
                            () -> assertTrue(output.contains("\u2717 " + between + " " + expectedSuffix),
                                                "between command runs after quit: " + output),
                            () -> assertFalse(output.contains(after),
                                                "commands after exit must not run: " + output),
                            () -> assertFalse(output.contains("exit " + expectedSuffix), output));
    }

    @Test
    @DisplayName("help plan prints German header and subcommand descriptions")
    void helpPlanHeaderAndSubcommandsAreGerman() throws Exception {
        var output = executeConsole("de_DE.UTF-8", "help plan", "exit");

        assertAll(
                            () -> assertTrue(output.contains("Pr\u00fcft oder steuert Pl\u00e4ne."), output),
                            () -> assertTrue(output.contains("Startet einen Plan aus seinen Quellen."), output),
                            () -> assertTrue(output.contains("H\u00e4lt einen laufenden Plan an."), output),
                            () -> assertTrue(output.contains("Setzt einen angehaltenen Plan fort."), output),
                            () -> assertTrue(output.contains("Zeigt die Befunde eines Plans an."), output),
                            () -> assertTrue(output.contains("Zeigt Beobachtungen und Listener eines Plans an."), output),
                            () -> assertTrue(output.contains("Bricht einen laufenden Plan ab."), output),
                            () -> assertTrue(output.contains("Gibt einen angehaltenen Plan auf."), output),
                            () -> assertTrue(output.contains("L\u00f6st, was einen Plan aufh\u00e4lt (UC-CTL-4)."), output),
                            () -> assertTrue(output.contains("Zeigt oder \u00e4ndert die eigenen Einstellungen eines Plans (UC-CTL-5)."), output),
                            () -> assertTrue(output.contains("Chattet mit der Planungsrolle eines Plans."), output),
                            () -> assertTrue(output.contains("Gibt den Abschlussbericht eines Plans aus."), output),
                            () -> assertFalse(output.contains("Inspects or controls plans."), output),
                            () -> assertFalse(output.contains("Starts a plan from its sources."), output),
                            () -> assertFalse(output.contains("Pauses a running plan."), output),
                            () -> assertFalse(output.contains("Renders a plan's completion report."), output));
    }

    @Test
    @DisplayName("runs help, status, plans, and web commands in console REPL")
    void replCommandsExecution() throws Exception {
        var title = Generators.letterStrings(6, 12).next();
        var first = "first-" + Generators.letterStrings(6, 10).next();
        var second = "second-" + Generators.letterStrings(6, 10).next();
        fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            if ("/api/v1/status".equals(target)) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                    """);
            } else if ("/api/v1/web/devices".equals(target)) {
                response.json(200, "[{\"label\":\"local browser\",\"paired_by\":\"open\"}]");
            } else if ("/api/v1/plans".equals(target)) {
                response.json(200, "{\"plans\":[{\"id\":\"fix-relay\",\"phase\":\"execute\",\"state\":\"running\",\"title\":\"" + title + "\"}]}");
            } else if ("/api/v1/plans/fix-relay/process".equals(target)) {
                // plan <id> reads the plan's process resource; the runtime has no bare plan resource
                response.json(200, "{\"plan_id\":\"fix-relay\",\"current_phase\":\"execute\","
                                    + "\"phase_state\":\"running\",\"nodes\":[]}");
            } else if ("/api/v1/epics/storage-v2".equals(target)) {
                response.json(200, "{\"epic_id\":\"storage-v2\",\"project_id\":\"pm-mcp-clients\","
                                    + "\"state\":\"running\"}");
            } else if ("/api/v1/plans/fix-relay/decisions/Q-007/answer".equals(target)) {
                response.json(200, "{\"ok\":true}");
            } else if ("/api/v1/plans/fix-relay/decisions/Q-007".equals(target) && "GET".equals(request.method())) {
                // answer reads the decision it answers before it sends the answer.
                response.json(200, "{\"id\":\"Q-007\",\"scope\":\"plan\",\"plan\":\"fix-relay\",\"parts\":[{\"part_id\":\"part-1\","
                                    + "\"options\":[{\"key\":\"1\",\"label\":\"" + first + "\"},{\"key\":\"2\",\"label\":\"" + second + "\"}]}]}");
            } else if ("/api/v1/web/pairings".equals(target)) {
                response.json(201, "{\"code\":\"NEW-CODE1\",\"url\":\"http://127.0.0.1:7420/pair#code=NEW-CODE1\"}");
            } else {
                response.send(404, null, "");
            }
        }, "/api/v1/plans/fix-relay/decisions/Q-007"));

        var commands = String.join("\n",
                            "help",
                            "help status",
                            "status",
                            "plans",
                            "plan fix-relay",
                            "epic storage-v2",
                            "questions",
                            "answer Q-007 2",
                            "web copy ssh",
                            "web qr",
                            "web pair",
                            "exit\n"
        );

        var inStream = new ByteArrayInputStream(commands.getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();

        var context = new OperatorContext(
                            fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(inStream, outStream),
                            null
        );

        int exitCode = new PmConsole(context).run();
        var output = outStream.toString(StandardCharsets.UTF_8);

        assertAll(
                            () -> assertEquals(0, exitCode),
                            () -> assertTrue(output.contains("Commands:"), "Should show help list"),
                            () -> assertTrue(helpVerbs(output, "without the program name", "help <verb> shows")
                                                                    .containsAll(OperatorVerbs.registered()),
                                                "help names every registered verb, got: "
                                                                    + helpVerbs(output, "without the program name",
                                                                    "help <verb> shows")),
                            () -> assertTrue(TestText.plain(output).contains("Usage: pm-operator status"), "Should show help for status"),
                            () -> assertTrue(output.contains("fix-relay  execute  running  " + title), "Should list running plan"),
                            () -> assertTrue(output.contains("fix-relay · execute · running"), "Should show plan details"),
                            () -> assertTrue(output.contains("storage-v2 · epic · running"), () -> "Should show epic details, but was:\n" + output),
                            () -> assertTrue(output.contains("  Q-007  plan "), () -> "Should show questions, but was:\n" + output),
                            () -> assertTrue(TestText.plain(output).contains("✓ Q-007 answered: " + second + ".") || TestText.plain(output).contains("✓ Q-007 beantwortet: " + second + "."), () -> "Should answer question, but was:\n" + output),
                            // The terminal of this test takes no clipboard sequence: the command is printed
                            // and the line claims no copy.
                            () -> assertTrue(output.contains("ssh -L 7420:127.0.0.1:7420 "), "Should print the ssh command"),
                            () -> assertTrue(output.contains("– Not copied: this terminal takes no clipboard sequence."),
                                                "Should say that nothing was copied"),
                            () -> assertTrue(TestText.plain(output).contains("✓ New code: NEW-CODE1"), "Should issue new pairing code")
        );
    }

    @Test
    @DisplayName("tui is an alias of plans and falls back to the status output off a full-screen terminal")
    void tuiAliasDispatchesToPlans() throws Exception {
        var title = Generators.letterStrings(6, 12).next();
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                    """);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[{\"label\":\"local browser\",\"paired_by\":\"open\"}]");
            } else if ("/api/v1/plans".equals(request.target())) {
                response.json(200, "{\"plans\":[{\"id\":\"fix-relay\",\"phase\":\"execute\",\"state\":\"running\",\"title\":\"" + title + "\"}]}");
            } else {
                response.send(404, null, "");
            }
        });

        var inStream = new ByteArrayInputStream("tui\nexit\n".getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();
        var context = new OperatorContext(
                            fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(inStream, outStream),
                            null
        );

        int exitCode = new PmConsole(context).run();

        var output = outStream.toString(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertEquals(0, exitCode),
                            () -> assertTrue(output.contains("fix-relay  execute  running  " + title), output)
        );
    }

    @Test
    @DisplayName("empty Enter continues onboarding when setup badge is present")
    void emptyEnterContinuesSetup() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, """
                                    {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":1},"web":{"enabled":true,"port":7420}}
                                    """);
            } else if (OnboardingSource.STATE_PATH.equals(request.target())) {
                response.json(200, """
                                    {"state":"onboard.mode","summary":"Set up this machine for plan-marshall",
                                     "completed_steps":1,
                                     "links":{"begin":{"href":"/api/v1/onboarding/language","method":"POST","next":"language.choose","preselected":true}}}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        // Entry flow choice: "h", then "q" to enter REPL.
        // Then in REPL: empty Enter (the dialogue), "q" to leave it, then "exit"
        var input = "h\nq\n\nq\nexit\n";
        var inStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();

        var context = new OperatorContext(
                            fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(inStream, outStream),
                            null
        );

        int exitCode = new PmConsole(context).run();
        var output = outStream.toString(StandardCharsets.UTF_8);

        assertAll(
                            () -> assertEquals(0, exitCode),
                            () -> assertTrue(output.contains("Begin with step 1"), output),
                            () -> assertTrue(output.contains("Nothing was sent."), output)
        );
    }

    @Test
    @DisplayName("asks for a fresh code when a device is paired (device.paired)")
    void asksForFreshCodeOnDevicePaired() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/web/pairings".equals(request.target())) {
                response.json(201, "{\"code\":\"FRESH-CODE\",\"url\":\"http://127.0.0.1:7420/pair#code=FRESH-CODE\"}");
            } else {
                response.send(404, null, "");
            }
        });

        var outStream = new ByteArrayOutputStream();
        var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), outStream);
        var reader = LineReaderBuilder.builder().terminal(terminal).build();

        var context = new OperatorContext(
                            fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), outStream),
                            null
        );

        new PmConsole(context).applyConsoleEvent("device.paired",
                            Map.of("device_id", "dev-1", "label", "Firefox on mbp-oliver"), reader);

        var output = TestText.plain(outStream.toString(StandardCharsets.UTF_8));
        assertTrue(TestText.plain(output).contains("✓ Paired: Firefox on mbp-oliver"), "output: " + output);
        assertTrue(output.contains("FRESH-CODE"), "output: " + output);
    }

    @Test
    @DisplayName("a device paired without a label and a fresh code the runtime refuses are both said as they are")
    void unnamedDeviceAndRefusedFreshCode() throws Exception {
        fixture.start((request, response) -> response.send(500, null, ""));
        var outStream = new ByteArrayOutputStream();
        var reader = LineReaderBuilder.builder()
                            .terminal(new DumbTerminal(new ByteArrayInputStream(new byte[0]), outStream)).build();
        var context = new OperatorContext(
                            fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), outStream),
                            null
        );

        new PmConsole(context).applyConsoleEvent("device.paired", Map.of("device_id", "dev-1"), reader);

        var output = TestText.plain(outStream.toString(StandardCharsets.UTF_8));
        var unknown = MessageCatalogue.format("en", "common.unknown", Map.of());
        assertAll(
                            () -> assertTrue(TestText.plain(output).contains("✓ Paired: " + unknown), output),
                            () -> assertFalse(output.contains("Paired: local"), output),
                            () -> assertTrue(output.contains(
                                                "✗ Failed to issue a fresh pairing code: the runtime issued no code"), output)
        );
    }

    @Test
    @DisplayName("web pair at the prompt says the runtime issued no code instead of showing one of its own")
    void webPairWithRefusedCode() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                    """);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[{\"label\":\"Firefox\",\"paired_by\":\"open\"}]");
            } else {
                response.send(500, null, "");
            }
        });
        var inStream = new ByteArrayInputStream("web pair\nexit\n".getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();
        var context = new OperatorContext(
                            fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(inStream, outStream),
                            null
        );

        new PmConsole(context).run();

        var output = outStream.toString(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertTrue(output.contains(
                                                "✗ Failed to issue a new pairing code: the runtime issued no code"), output),
                            () -> assertFalse(output.contains("New code"), output)
        );
    }

    @Test
    @DisplayName("web pair refused by the runtime in German names the German refusal as its reason")
    void webPairRefusedInGermanNamesTheGermanRefusal() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                    """);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[{\"label\":\"Firefox\",\"paired_by\":\"open\"}]");
            } else if ("/api/v1/web/pairings".equals(request.target())) {
                response.json(404, "{\"error\":\"scope_not_found\"}");
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de_DE.UTF-8");
        var inStream = new ByteArrayInputStream("web pair\nexit\n".getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                            () -> new DumbTerminal(inStream, outStream), null);

        new PmConsole(context).run();

        var output = outStream.toString(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertTrue(output.contains("Diesen Eintrag gibt es nicht"), output),
                            () -> assertFalse(output.contains("This entry does not exist"), output));
    }

    @Test
    @DisplayName("web qr in German shows the code's validity from the catalogue, never the English line")
    void webQrInGermanShowsTheGermanValidity() throws Exception {
        var code = Generators.letterStrings(8, 8).next().toUpperCase();
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                    """);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[{\"label\":\"Firefox\",\"paired_by\":\"open\"}]");
            } else if ("/api/v1/web/pairings".equals(request.target())) {
                response.json(201, "{\"code\":\"%s\",\"url\":\"http://127.0.0.1:7420/pair#code=%s\"}"
                                    .formatted(code, code));
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de_DE.UTF-8");
        var inStream = new ByteArrayInputStream("web pair\nweb qr\nexit\n".getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                            () -> new DumbTerminal(inStream, outStream), null);

        new PmConsole(context).run();

        var output = outStream.toString(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertTrue(output.contains("Code " + code + ", gültig bis "), output),
                            () -> assertFalse(output.contains(", valid until "), output));
    }

    @Test
    @DisplayName("the reverse-search widget shows the catalogue label and fills the matched history entry")
    void reverseSearchWidgetFillsTheMatch() throws Exception {
        var rendered = new ByteArrayOutputStream();
        var input = new ByteArrayInputStream("\u0012hel\r\r".getBytes(StandardCharsets.UTF_8));
        try (var terminal = new DumbTerminal(input, rendered)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            reader.getHistory().add("status");
            reader.getHistory().add("help");
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), () -> terminal, null);
            reader.getWidgets().put(ConsoleHistorySearch.NAME, new ConsoleHistorySearch(context, reader));
            var mainKeyMap = reader.getKeyMaps().get(LineReader.MAIN);
            if (mainKeyMap != null) {
                mainKeyMap.bind(new Reference(ConsoleHistorySearch.NAME), "\u0012");
            }

            var line = reader.readLine("pm \u203a ");

            assertAll(
                                () -> assertEquals("help", line),
                                () -> assertTrue(rendered.toString(StandardCharsets.UTF_8).contains("reverse search: "),
                                                    rendered.toString(StandardCharsets.UTF_8)));
        }
    }

    @Test
    @DisplayName("Ctrl+R walks to the older match and Enter selects it")
    void reverseSearchWidgetKeepsTheOlderMatch() throws Exception {
        var rendered = new ByteArrayOutputStream();
        var input = new ByteArrayInputStream("\u0012s\u0012\r\r".getBytes(StandardCharsets.UTF_8));
        try (var terminal = new DumbTerminal(input, rendered)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            reader.getHistory().add("status one");
            reader.getHistory().add("status two");
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), () -> terminal, null);
            reader.getWidgets().put(ConsoleHistorySearch.NAME, new ConsoleHistorySearch(context, reader));
            var mainKeyMap = reader.getKeyMaps().get(LineReader.MAIN);
            if (mainKeyMap != null) {
                mainKeyMap.bind(new Reference(ConsoleHistorySearch.NAME), "\u0012");
            }

            var line = reader.readLine("pm \u203a ");

            assertEquals("status one", line);
        }
    }

    @Test
    @DisplayName("on TERM=dumb Ctrl+R prints the catalogue history-search notice and emits no escape sequence")
    void dumbConsoleHistorySearchPrintsNotice() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"web\":{\"enabled\":false,\"port\":7420}}");
            } else if ("/api/v1/reports".equals(request.target())) {
                response.json(200, "{\"unread_count\":0}");
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("TERM", "dumb");
        environment.put("LANG", "en_US.UTF-8");
        var rendered = new ByteArrayOutputStream();
        var input = new ByteArrayInputStream("help\n\u0012\nexit\n".getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(environment, tempDir, true,
                            ClientEnvironment.capture(environment),
                            () -> new DumbTerminal(input, rendered), null);

        assertEquals(0, new PmConsole(context).run());

        var output = rendered.toString(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertTrue(output.contains(
                                                                    "History search is not available on this terminal; use Up and Down."),
                                                output),
                            () -> assertFalse(output.contains("\u001b["), output));
    }

    @Test
    @DisplayName("a reconnect sends Last-Event-ID and prints the reconnect line")
    void reconnectSendsLastEventIdAndPrintsTheLine() throws Exception {
        var eventsOpened = new AtomicInteger();
        var statusReads = new AtomicInteger();
        var reconnectHeader = new AtomicReference<String>();
        var reconnect = new CountDownLatch(1);
        var reconnectedLine = new CountDownLatch(1);
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                statusReads.incrementAndGet();
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"needs_operator\":{\"question\":1}}");
            } else if ("/api/v1/project-onboardings".equals(request.target())) {
                response.json(200, "{\"onboardings\":[]}");
            } else if ("/api/v1/events".equals(request.target())) {
                if (eventsOpened.getAndIncrement() == 0) {
                    var stream = response.events(200);
                    stream.chunk("id: 41\ndata: {}\n\n");
                    stream.close();
                } else {
                    reconnectHeader.set(request.header("Last-Event-ID"));
                    reconnect.countDown();
                    response.events(200).close();
                }
            } else {
                response.send(404, null, "");
            }
        });
        var rendered = new ByteArrayOutputStream() {
            @Override
            public synchronized void write(byte[] bytes, int offset, int length) {
                super.write(bytes, offset, length);
                if (TestText.plain(toString(StandardCharsets.UTF_8)).contains("Reconnected:")) {
                    reconnectedLine.countDown();
                }
            }

            @Override
            public synchronized void write(int b) {
                super.write(b);
                if (TestText.plain(toString(StandardCharsets.UTF_8)).contains("Reconnected:")) {
                    reconnectedLine.countDown();
                }
            }
        };
        try (var terminal = new DumbTerminal("xterm", "xterm-256color",
                                 new ByteArrayInputStream(new byte[0]), rendered, StandardCharsets.UTF_8)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), () -> terminal, null);
            var console = new PmConsole(context);
            var thread = console.startEventListener(reader, terminal);
            try {
                assertTrue(reconnect.await(5, TimeUnit.SECONDS), "the stream reconnected");
                assertTrue(reconnectedLine.await(5, TimeUnit.SECONDS), "the reconnect line was printed");
            } finally {
                console.stopAndJoin(thread, 5_000L);
            }
            assertFalse(thread.isAlive(), "the SSE thread stopped before closing the terminal");
        }
        assertAll(
                            () -> assertEquals("41", reconnectHeader.get(), "Last-Event-ID on reconnect"),
                            () -> assertTrue(statusReads.get() >= 2, "the reconnect read the status again"),
                            () -> assertTrue(TestText.plain(rendered.toString(StandardCharsets.UTF_8))
                                                                    .contains("Reconnected:"),
                                                rendered.toString(StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("keeps the retry interval the stream named when reading the stream fails")
    void keepsRetryIntervalAfterAStreamFailure() throws Exception {
        var eventsOpened = new AtomicInteger();
        var secondOpen = new CountDownLatch(1);
        var openedAt = new AtomicReference<Long>();
        var reconnectedLine = new CountDownLatch(1);
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"needs_operator\":{}}");
            } else if ("/api/v1/project-onboardings".equals(request.target())) {
                response.json(200, "{\"onboardings\":[]}");
            } else if ("/api/v1/events".equals(request.target())) {
                if (eventsOpened.getAndIncrement() == 0) {
                    openedAt.set(System.nanoTime());
                    var stream = response.events(200);
                    stream.chunk("retry:100\n\n");
                    response.raw("ZZZ\r\n");
                } else {
                    secondOpen.countDown();
                    response.events(200).close();
                }
            } else {
                response.send(404, null, "");
            }
        });
        var rendered = new ByteArrayOutputStream() {
            @Override
            public synchronized void write(byte[] bytes, int offset, int length) {
                super.write(bytes, offset, length);
                if (TestText.plain(toString(StandardCharsets.UTF_8)).contains("Reconnected:")) {
                    reconnectedLine.countDown();
                }
            }

            @Override
            public synchronized void write(int b) {
                super.write(b);
                if (TestText.plain(toString(StandardCharsets.UTF_8)).contains("Reconnected:")) {
                    reconnectedLine.countDown();
                }
            }
        };
        try (var terminal = new DumbTerminal("xterm", "xterm-256color",
                                 new ByteArrayInputStream(new byte[0]), rendered, StandardCharsets.UTF_8)) {
            var reader = LineReaderBuilder.builder().terminal(terminal).build();
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), () -> terminal, null);
            var console = new PmConsole(context);
            var thread = console.startEventListener(reader, terminal);
            try {
                assertTrue(secondOpen.await(5, TimeUnit.SECONDS), "the stream reconnected");
                assertTrue(reconnectedLine.await(5, TimeUnit.SECONDS), "the reconnect line was printed");
                var elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - openedAt.get());
                assertTrue(elapsed < 700, "the named 100 ms retry replaced the 1 s default: " + elapsed + " ms");
            } finally {
                console.stopAndJoin(thread, 5_000L);
            }
            assertFalse(thread.isAlive(), "the SSE thread stopped before closing the terminal");
        }
    }

    @Test
    @DisplayName("a keyed refusal is styled from the active dumb terminal, not from TERM alone")
    void refusalStylingUsesTheActiveTerminal() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"needs_operator\":{},\"web\":{\"enabled\":false}}");
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("TERM", "xterm-256color");
        environment.put("CLAUDECODE", "1");
        environment.put("LANG", "en_US.UTF-8");
        var inStream = new ByteArrayInputStream("web pair\nexit\n".getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();
        var context = new OperatorContext(environment, tempDir, true,
                            ClientEnvironment.capture(environment),
                            () -> new DumbTerminal("dumb", "dumb", inStream, outStream, StandardCharsets.UTF_8),
                            null);

        new PmConsole(context).run();

        var output = outStream.toString(StandardCharsets.UTF_8);
        assertAll(
                            () -> assertTrue(TestText.plain(output).contains("Operator acts are refused here"), output),
                            () -> assertTrue(output.contains("\u2717 Operator acts are refused here: web"), output),
                            () -> assertTrue(output.contains("\n! 0 need you"), output)
        );
    }

    /** What a coding agent's console prints for one line, with every request it sent for a list or a change. */
    private record AgentConsole(String output, List<String> requests) {
    }

    private AgentConsole agentConsole(String line) throws IOException {
        var server = fixture.start((_, response) -> response.json(200, "{\"status\":\"ready\",\"onboarded\":true}"));
        var environment = new HashMap<>(fixture.environment());
        environment.put("CLAUDECODE", "1");
        environment.put("LANG", "en_US.UTF-8");
        var input = new ByteArrayInputStream((line + "\nexit\n").getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                            () -> new DumbTerminal("dumb", "dumb", input, outStream, StandardCharsets.UTF_8), null);

        new PmConsole(context).run();

        return new AgentConsole(TestText.plain(outStream.toString(StandardCharsets.UTF_8)).replaceAll("\\s+", " "),
                            server.requests().stream()
                                                .filter(request -> !"GET".equals(request.method())
                                                                    || request.target().startsWith("/api/v1/projects"))
                                                .map(request -> request.method() + " " + request.target()).toList());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
                        cleanup --delete --remind           | Give one of --delete, --remind, --ignore, --kept or --release.
                        plan add --copy --move              | --copy and --move exclude each other
                        plan add --project ? --copy --move  | --copy and --move exclude each other
                        answer 1 2 --words mine             | Give an option or --words, not both.
                        config set k v --machine --plan P-1 | Name one level: --machine, --project or --plan.
                        plan pause P-1 --frobnicate         | --frobnicate is not an option for plan pause.
                        """)
    @DisplayName("a wrong line of an act is a usage error in the console too, before the operator checks refuse the act")
    void wrongLineOfAnActComesBeforeTheChecks(String line, String expected) throws Exception {
        var console = agentConsole(line);

        assertAll(
                            () -> assertTrue(console.output().contains("\u2717 " + expected), console.output()),
                            () -> assertFalse(console.output().contains("Operator acts are refused here"), console.output()),
                            () -> assertEquals(List.of(), console.requests()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"cleanup --delete", "plan add", "plan add --project ?", "web pair", "config set k v"})
    @DisplayName("a right line of an act still meets the operator checks in the console, and nothing is sent")
    void rightLineOfAnActMeetsTheChecks(String line) throws Exception {
        var console = agentConsole(line);

        assertAll(
                            () -> assertTrue(console.output().contains("\u2717 Operator acts are refused here: "
                                                + line.split(" ")[0]), console.output()),
                            () -> assertEquals(List.of(), console.requests()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"runtime install --help", "runtime uninstall --help", "lesson release --help",
                        "sweep --apply --help", "web pair --help", "web enable --help", "config set --help",
                        "plan add --project ? --help", "plan add --project . --help"})
    @DisplayName("the help of an act is no act: a coding agent's console prints it and sends nothing")
    void helpOfAnActIsNoAct(String line) throws Exception {
        var server = fixture.start((_, response) -> response.json(200, "{\"status\":\"ready\",\"onboarded\":true}"));
        var environment = new HashMap<>(fixture.environment());
        environment.put("CLAUDECODE", "1");
        environment.put("LANG", "en_US.UTF-8");
        var input = new ByteArrayInputStream((line + "\nexit\n").getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                            () -> new DumbTerminal("dumb", "dumb", input, outStream, StandardCharsets.UTF_8), null);

        new PmConsole(context).run();

        var output = TestText.plain(outStream.toString(StandardCharsets.UTF_8));
        assertAll(
                            () -> assertFalse(output.contains("Operator acts are refused here"), output),
                            () -> assertTrue(output.contains("Usage: pm-operator " + line.replaceFirst(" --.*", "")), output),
                            () -> assertEquals(List.of(), server.requests().stream()
                                                .filter(request -> !"GET".equals(request.method())
                                                                    || request.target().startsWith("/api/v1/projects"))
                                                .toList()));
    }

    private OperatorContext consoleContext(String typed, ByteArrayOutputStream outStream) {
        var inStream = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        return new OperatorContext(
                            fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(inStream, outStream),
                            null
        );
    }

    private FakeRuntimeServer serveOnboarded() throws IOException {
        return fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                    """);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[{\"label\":\"Firefox\",\"paired_by\":\"open\"}]");
            } else if (request.target().startsWith("/api/v1/web/devices/")) {
                response.send(200, null, "");
            } else {
                response.send(404, null, "");
            }
        });
    }

    /**
     * A line reader whose answers are scripted: a string is the line read, an exception is what the
     * read throws (the interrupt JLine raises for {@code Ctrl+C}, with the text typed so far).
     */
    private static final class ScriptedReader extends LineReaderImpl {

        private final Deque<Object> answers;

        ScriptedReader(Object... answers) throws IOException {
            super(new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()));
            this.answers = new ArrayDeque<>(List.of(answers));
        }

        @Override
        public String readLine(String prompt) {
            var next = answers.poll();
            if (next instanceof RuntimeException failure) {
                throw failure;
            }
            return (String) next;
        }
    }

    @Test
    @DisplayName("Ctrl+C on typed text clears it without the hint and keeps it for Up")
    void ctrlCOnTypedTextKeepsItInTheHistory() throws Exception {
        var typed = Generators.letterStrings(4, 12).next();
        var next = Generators.letterStrings(4, 12).next();
        var reader = new ScriptedReader(new UserInterruptException(typed), next);
        var out = new StringWriter();

        var line = new PmConsole(consoleContext("", new ByteArrayOutputStream()))
                            .readCommand(reader, new PrintWriter(out), "en");

        var history = new ArrayList<String>();
        reader.getHistory().forEach(entry -> history.add(entry.line()));
        assertAll(
                            () -> assertEquals(next, line, "the prompt is read again after the interrupt"),
                            () -> assertEquals(List.of(typed), history, "Up brings the cleared text back"),
                            () -> assertFalse(out.toString().contains("exit or Ctrl+D leaves the console"), out.toString()));
    }

    @ParameterizedTest(name = "partial line [{0}]")
    @ValueSource(strings = {"", "   ", "\t"})
    @DisplayName("Ctrl+C on the empty prompt prints the hint and keeps nothing for Up")
    void ctrlCOnTheEmptyPromptPrintsTheHint(String partial) throws Exception {
        var reader = new ScriptedReader(new UserInterruptException(partial), "exit");
        var out = new StringWriter();

        var line = new PmConsole(consoleContext("", new ByteArrayOutputStream()))
                            .readCommand(reader, new PrintWriter(out), "en");

        assertAll(
                            () -> assertEquals("exit", line),
                            () -> assertTrue(out.toString().contains("exit or Ctrl+D leaves the console"), out.toString()),
                            () -> assertEquals(0, reader.getHistory().size(), "nothing to bring back"));
    }

    @Test
    @DisplayName("a web verb the console does not answer itself keeps the quoted argument as typed")
    void webVerbKeepsTheTypedArgument() throws Exception {
        var server = serveOnboarded();
        var label = Generators.letterStrings(3, 8).next() + "  " + Generators.letterStrings(3, 8).next();
        var outStream = new ByteArrayOutputStream();

        new PmConsole(consoleContext("web devices rename dev-1 \"" + label + "\"\nexit\n", outStream)).run();

        var output = outStream.toString(StandardCharsets.UTF_8);
        var renamed = server.requests().stream()
                            .filter(recorded -> "PUT".equals(recorded.method())
                                                && "/api/v1/web/devices/dev-1".equals(recorded.target()))
                            .toList();
        assertAll(
                            () -> assertTrue(output.contains("Renamed: " + label), output),
                            () -> assertEquals(1, renamed.size(), server.requests().toString()),
                            () -> assertTrue(renamed.getFirst().bodyText().contains("\"label\":\"" + label + "\""),
                                                renamed.getFirst().bodyText()));
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"C:\\temp\\%s", "C:\\temp\\E%s", "%s!!", "%s!$"})
    @DisplayName("a line with a backslash, also one before E, or an exclamation mark reaches the verb as it was typed")
    void typedLineReachesTheVerbUnchanged(String pattern) throws Exception {
        var server = serveOnboarded();
        var label = pattern.formatted(Generators.letterStrings(3, 8).next());
        // A terminal that names its mouse key, as the operator's own does: a dumb one has no key
        // that begins with a backslash, so the line editor loses none on it.
        try (var virtual = VirtualScreenTerminal.create(120, 40)) {
            virtual.type("status\nweb devices rename dev-1 " + label + "\nexit\n");
            virtual.endOfInput();
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), virtual::terminal, null);

            new PmConsole(context).run();

            var renamed = new ArrayList<Object>();
            for (var recorded : server.requests()) {
                if ("PUT".equals(recorded.method()) && "/api/v1/web/devices/dev-1".equals(recorded.target())
                                    && JsonTree.parse(recorded.bodyText()) instanceof Map<?, ?> body) {
                    renamed.add(body.get("label"));
                }
            }
            assertEquals(List.of(label), renamed, String.join("\n", virtual.lines()));
        }
    }

    @Test
    @DisplayName("an event whose data is no JSON object is dropped and the next one is shown")
    void eventsWithoutAnObjectAreDropped() throws Exception {
        fixture.start((request, response) -> response.send(404, null, ""));
        var outStream = new ByteArrayOutputStream();
        var reader = LineReaderBuilder.builder()
                            .terminal(new DumbTerminal(new ByteArrayInputStream(new byte[0]), outStream)).build();
        var console = new PmConsole(consoleContext("", outStream));
        var label = Generators.letterStrings(4, 10).next();

        for (var data : List.of("", "  ", "{not json", "[1,2]", "42")) {
            console.handleSseEvent(new SseEvent("message", data, "1"), reader);
        }
        var afterDropped = outStream.toString(StandardCharsets.UTF_8);
        console.handleSseEvent(new SseEvent("device.paired", "{\"device_id\":\"dev-1\",\"label\":\"" + label + "\"}", "2"), reader);

        assertAll(
                            () -> assertEquals("", afterDropped, "a dropped event prints nothing"),
                            () -> assertTrue(outStream.toString(StandardCharsets.UTF_8).contains("Paired: " + label),
                                                outStream.toString(StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("readPassword masks input with '*' character")
    void readPasswordMasksInput() throws Exception {
        var inStream = new ByteArrayInputStream("my-secret-token\n".getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();
        var terminal = new DumbTerminal(inStream, outStream);
        var reader = LineReaderBuilder.builder().terminal(terminal).build();

        var secret = PmConsole.readPassword(reader, "Enter token: ");

        assertEquals("my-secret-token", secret);
    }

    @Test
    @DisplayName("creates and persists command history file")
    void createsHistoryFile() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                    """);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[]");
            } else if ("/api/v1/web/pairings".equals(request.target())) {
                response.json(201, "{\"code\":\"HIST-CODE\",\"url\":\"http://127.0.0.1:7420/pair#code=HIST-CODE\"}");
            } else {
                response.send(404, null, "");
            }
        });

        var inStream = new ByteArrayInputStream("exit\n".getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();

        var context = new OperatorContext(
                            fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(inStream, outStream),
                            null
        );

        new PmConsole(context).run();

        var historyFile = context.stateDirectory().historyFile();
        assertTrue(Files.exists(historyFile), "History file should exist");
    }
}

@DisplayName("PmConsole reconnect backoff")
class PmConsoleReconnectDelayTest {

    @Test
    @DisplayName("starts at one second with at most a quarter jitter and doubles to the cap")
    void exponentialBackoffWithJitter() {
        var zeroJitter = new Random(0) {
            @Override
            public long nextLong(long bound) {
                return 0;
            }
        };
        var maxJitter = new Random(0) {
            @Override
            public long nextLong(long bound) {
                return bound - 1;
            }
        };

        assertEquals(1000L, PmConsole.reconnectDelayMillis(1, 0, zeroJitter));
        assertEquals(2000L, PmConsole.reconnectDelayMillis(2, 0, zeroJitter));
        assertEquals(30_000L, PmConsole.reconnectDelayMillis(10, 0, zeroJitter));
        var jittered = PmConsole.reconnectDelayMillis(1, 0, maxJitter);
        assertTrue(jittered >= 1000L && jittered <= 1250L, "jitter within a quarter: " + jittered);
        var named = PmConsole.reconnectDelayMillis(1, 5000L, zeroJitter);
        assertEquals(5000L, named);
        assertEquals(30_000L, PmConsole.reconnectDelayMillis(2, Long.MAX_VALUE, zeroJitter),
                            "an extreme retry interval is clamped before the shift, never negative");
    }

    @Test
    @DisplayName("the window title takes whole badges that fit and never cuts one mid-word")
    void titleFitsWholeBadges() {
        var badges = List.of("1 question", "2 waiver requests", "setup repo 2/10");

        assertEquals("pm-operator [1 question \u00b7 2 waiver requests \u00b7 setup repo 2/10]",
                            PmConsole.fitTitle(badges, 120));
        var atSixty = PmConsole.fitTitle(badges, 60);
        assertTrue(atSixty.endsWith("]"), atSixty);
        assertTrue(atSixty.length() <= 60, atSixty);
        assertTrue(atSixty.contains("2 waiver requests"), atSixty);
        assertTrue(badges.stream().anyMatch(atSixty::contains), atSixty);
        assertEquals("pm-operator", PmConsole.fitTitle(badges, 12));
    }
}
