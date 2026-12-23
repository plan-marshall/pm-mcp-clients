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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import org.awaitility.Awaitility;
import org.awaitility.core.ConditionTimeoutException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jspecify.annotations.Nullable;

import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * No notice inside a dialogue ({@code 04-console.adoc}, <em>A Question During a Dialogue</em>): the
 * console runs against the mock runtime on a virtual terminal, a dialogue is opened by typing, and
 * what the event stream prints arrives while the dialogue reads.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 120, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@DisplayName("No notice inside a dialogue")
class ConsoleDialogueHoldTest {

    private static final Duration AWAIT = Duration.ofSeconds(20);
    private static final String OSC_9 = "\u001B]9;";
    private static final String CTRL_C = "\u0003";

    /** Every read the console starts, with the keys that open it and the keys that end it. */
    enum Read {
        ENTRY(StandardScenarios.ONBOARDING, null, null, "Where do you want to set it up?", "q\n"),
        ONBOARDING(StandardScenarios.ONBOARDING, "q\n", "\n", "Begin with step 1?", "q\n"),
        PROJECT_SETUP(StandardScenarios.PROJECTS_AND_START + "#projects.being-added", null,
                "project setup cui-parent\n", "cui-parent", "q\n"),
        ANSWER(StandardScenarios.FULLY_ONBOARDED, null, "answer Q-007\n", "Rebase onto main? [Enter]", "\n"),
        PROJECT_SELECTOR(StandardScenarios.FULLY_ONBOARDED, null, "plans --project ?\n", "Project? 1-", "q\n"),
        FIND_FIELD(StandardScenarios.FULLY_ONBOARDED, null, "/\n", "A part of an id or a title", "zzzzzz\n");

        private final String scenario;
        private final @Nullable String entryKeys;
        private final @Nullable String openKeys;
        private final String reads;
        private final String endKeys;

        Read(String scenario, @Nullable String entryKeys, @Nullable String openKeys, String reads, String endKeys) {
            this.scenario = scenario;
            this.entryKeys = entryKeys;
            this.openKeys = openKeys;
            this.reads = reads;
            this.endKeys = endKeys;
        }
    }

    private @Nullable Session session;

    @AfterEach
    void closeSession() throws Exception {
        if (session != null) {
            session.close();
        }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Read.class)
    @DisplayName("a notice that arrives while a dialogue reads is held and stands above the next prompt")
    void noNoticeInsideTheDialogue(Read read) throws Exception {
        var open = open(read);
        var question = Question.generated();

        open.arrives(question);
        var during = open.virtual.rawOutput();
        open.virtual.type(read.endKeys);
        open.awaitRaw(question.command());
        open.awaitPrompt();

        var after = open.virtual.rawOutput();
        var lines = open.virtual.screen().lines();
        assertAll(
                            () -> assertFalse(during.contains(question.command()), "printed into the dialogue: " + during),
                            () -> assertEquals(1, count(during, OSC_9), "the notification is sent when the item arrives"),
                            () -> assertEquals(1, count(after, question.command()), after),
                            () -> assertEquals(1, count(after, OSC_9), "and not again when the notice is released"),
                            () -> assertTrue(lineOf(lines, question.command()) < promptLine(lines),
                                                "the notice stands above the prompt: " + lines)
        );
    }

    @Test
    @DisplayName("the pairing line, the fresh code and the two connection lines are held like a notice")
    void everyLineOfTheEventThreadIsHeld() throws Exception {
        var open = open(Read.ANSWER);
        var device = Generators.letterStrings(6, 12).next();
        var reason = Generators.letterStrings(6, 12).next();

        open.console.applyConsoleEvent("device.paired", Map.of("event", "device.paired",
                            "data", Map.of("label", device)), open.eventReader);
        open.console.printConnectionLost(open.eventReader, reason);
        open.console.printReconnected(open.eventReader);
        var during = open.virtual.rawOutput();
        open.virtual.type(Read.ANSWER.endKeys);
        open.awaitRaw("Reconnected:");
        open.awaitPrompt();

        var after = open.virtual.rawOutput();
        assertAll(
                            () -> assertFalse(during.contains("Paired: " + device), during),
                            () -> assertFalse(during.contains(" code"), during),
                            () -> assertFalse(during.contains("Lost the connection"), during),
                            () -> assertFalse(during.contains("Reconnected:"), during),
                            () -> assertTrue(after.indexOf("Q-007 answered") < after.indexOf("Paired: " + device), after),
                            () -> assertTrue(after.indexOf("Paired: " + device) < after.indexOf(" code"), after),
                            () -> assertTrue(after.indexOf(" code") < after.indexOf("Lost the connection to the runtime ("
                                                + reason + ")"), after),
                            () -> assertTrue(after.indexOf("Lost the connection") < after.indexOf("Reconnected:"), after),
                            () -> assertEquals(1, count(after, "Paired: " + device), after),
                            () -> assertEquals(1, count(after, "Reconnected:"), after)
        );
    }

    @Test
    @DisplayName("with seven held notices five are printed and one line names two more")
    void sevenNoticesPrintFiveAndNameTwo() throws Exception {
        var open = open(Read.ANSWER);
        var questions = new ArrayList<Question>();
        for (int index = 0; index < 7; index++) {
            questions.add(Question.generated());
        }

        questions.forEach(open::arrives);
        open.virtual.type(Read.ANSWER.endKeys);
        open.awaitRaw("2 more notices arrived during the dialogue");
        open.awaitPrompt();

        var after = open.virtual.rawOutput();
        assertAll(
                            () -> assertEquals(List.of(1, 1, 1, 1, 1, 0, 0),
                                                questions.stream().map(question -> count(after, question.command())).toList(), after),
                            () -> assertTrue(after.contains("2 more notices arrived during the dialogue and are not shown here."
                                                + " needs lists what waits for you."), after),
                            () -> assertEquals(7, count(after, OSC_9), "every item is notified when it arrives")
        );
    }

    @Test
    @DisplayName("only the notice about the decision this dialogue answered is dropped, matched by scope and id")
    void ownAnswerDropsItsNoticeOnly() throws Exception {
        var open = open(Read.ANSWER);
        var answeredHere = new Question("Q-007", "plan fix-relay", someTitle());
        var sameIdElsewhere = new Question("Q-007", "plan " + Generators.letterStrings(5, 10).next(), someTitle());
        var answeredOnAnotherConsole = Question.generated();
        var answeredInTheWebApp = Question.generated();

        open.arrives(answeredHere);
        open.arrives(sameIdElsewhere);
        open.arrives(answeredOnAnotherConsole);
        open.arrives(answeredInTheWebApp);
        open.console.applyConsoleEvent("decision.answered", answered(answeredOnAnotherConsole, "cli"), open.eventReader);
        open.console.applyConsoleEvent("decision.answered", answered(answeredInTheWebApp, "web"), open.eventReader);
        open.virtual.type(Read.ANSWER.endKeys);
        open.awaitRaw(answeredInTheWebApp.title());
        open.awaitPrompt();

        var after = open.virtual.rawOutput();
        assertAll(
                            () -> assertTrue(after.contains("Q-007 answered"), after),
                            () -> assertFalse(after.contains(answeredHere.title()), "the dialogue answered it: " + after),
                            () -> assertEquals(1, count(after, sameIdElsewhere.title()), after),
                            () -> assertEquals(1, count(after, answeredOnAnotherConsole.title()), after),
                            () -> assertEquals(1, count(after, answeredInTheWebApp.title()), after)
        );
    }

    @Test
    @DisplayName("Ctrl+C out of the dialogue releases what was held")
    void interruptReleasesTheHeldNotice() throws Exception {
        var open = open(Read.ANSWER);
        var question = Question.generated();

        open.arrives(question);
        var during = open.virtual.rawOutput();
        open.virtual.type(CTRL_C);
        open.awaitRaw(question.command());
        open.awaitPrompt();

        var after = open.virtual.rawOutput();
        assertAll(
                            () -> assertFalse(during.contains(question.command()), during),
                            () -> assertFalse(after.contains("Q-007 answered"), "the interrupt sent no answer: " + after),
                            () -> assertEquals(1, count(after, question.command()), after)
        );
    }

    @Test
    @DisplayName("an exception out of the dialogue releases what was held, and still reaches the caller")
    void exceptionReleasesTheHeldNotice() throws Exception {
        var open = start(StandardScenarios.FULLY_ONBOARDED);
        var question = Question.generated();
        var message = Generators.letterStrings(6, 12).next();
        var out = new PrintWriter(open.virtual.terminal().writer(), true);
        var during = new StringBuilder();

        var thrown = assertThrows(IOException.class, () -> open.console.inDialogue(open.eventReader, out, () -> {
            open.arrives(question);
            during.append(open.virtual.rawOutput());
            throw new IOException(message);
        }));

        var after = open.virtual.rawOutput();
        assertAll(
                            () -> assertEquals(message, thrown.getMessage()),
                            () -> assertFalse(during.toString().contains(question.command()), during.toString()),
                            () -> assertEquals(1, count(after, question.command()), after)
        );
    }

    /** One question the runtime opens: its id, the subject the runtime names, and its title. */
    private record Question(String id, String subject, String title) {

        static Question generated() {
            return new Question("Q-" + Generators.integers(1000, 9999).next() + Generators.letterStrings(3, 5).next(),
                                "plan " + Generators.letterStrings(5, 10).next(), someTitle());
        }

        /** The command the notice ends with, which only the notice prints. */
        String command() {
            return "answer " + id;
        }

        Map<String, Object> opened() {
            var plan = subject.substring("plan ".length());
            return Map.of("event", "decision.opened",
                                "scope", Map.of("kind", "plan", "id", plan),
                                "data", Map.of("decision", Map.of("id", id, "subject", subject, "scope", "plan",
                                                    "blocks", "plan", "title", title)));
        }
    }

    private static String someTitle() {
        return Generators.letterStrings(8, 14).next();
    }

    private static Map<String, Object> answered(Question question, String channel) {
        return Map.of("event", "decision.answered",
                            "scope", Map.of("kind", "plan", "id", question.subject().substring("plan ".length())),
                            "data", Map.of("id", question.id(), "answer", "1", "channel", channel));
    }

    /** Starts the console and leads it into the dialogue of the read, up to its prompt. */
    private Session open(Read read) throws Exception {
        var open = start(read.scenario);
        open.run();
        if (read.entryKeys != null) {
            open.awaitScreen(Read.ENTRY.reads);
            open.virtual.type(read.entryKeys);
        }
        if (read.openKeys != null) {
            open.awaitPrompt();
            open.virtual.type(read.openKeys);
        }
        open.awaitScreen(read.reads);
        return open;
    }

    private Session start(String scenario) throws IOException {
        var runtime = MockRuntime.start(MockRuntimeConfig.builder().scenario(scenario).timing(MockTiming.ORDERED)
                            .build());
        var self = ProcessHandle.current();
        Files.writeString(runtime.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}", StandardCharsets.UTF_8);
        var virtual = VirtualScreenTerminal.create(200, 50);
        var environment = new HashMap<>(runtime.environment());
        environment.put("LANG", "en_US.UTF-8");
        // A terminal that shows desktop notifications, so that their number can be counted.
        environment.put("TERM_PROGRAM", "iTerm.app");
        var context = new OperatorContext(environment, runtime.base().getParent(), true,
                            ClientEnvironment.capture(environment), virtual::terminal, null);
        session = new Session(runtime, virtual, new PmConsole(context),
                            LineReaderBuilder.builder().terminal(virtual.terminal()).build());
        return session;
    }

    /** The console on its virtual terminal, and the reader the event thread would print above. */
    private static final class Session implements AutoCloseable {

        private final MockRuntime runtime;
        private final VirtualScreenTerminal virtual;
        private final PmConsole console;
        private final LineReader eventReader;
        private final AtomicInteger exitCode = new AtomicInteger(-1);
        private @Nullable Thread thread;

        Session(MockRuntime runtime, VirtualScreenTerminal virtual, PmConsole console, LineReader eventReader) {
            this.runtime = runtime;
            this.virtual = virtual;
            this.console = console;
            this.eventReader = eventReader;
        }

        void run() {
            thread = Thread.ofPlatform().start(() -> {
                try {
                    exitCode.set(console.run());
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }

        /** Lets one question arrive as the event stream's thread applies it. */
        void arrives(Question question) {
            console.applyConsoleEvent("decision.opened", question.opened(), eventReader);
        }

        void awaitScreen(String text) {
            await(() -> virtual.screen().lines().stream().anyMatch(line -> line.contains(text)), text);
        }

        void awaitRaw(String text) {
            await(() -> virtual.rawOutput().contains(text), text);
        }

        void awaitPrompt() {
            await(() -> promptLine(virtual.screen().lines()) >= 0, "the console's prompt");
        }

        private void await(BooleanSupplier condition, String what) {
            try {
                Awaitility.await().atMost(AWAIT).pollInterval(Duration.ofMillis(20)).until(condition::getAsBoolean);
            } catch (ConditionTimeoutException _) {
                fail("the console did not show in time: " + what + "\nScreen:\n"
                                    + String.join("\n", virtual.screen().lines()) + "\nRaw:\n" + virtual.rawOutput());
            }
        }

        @Override
        public void close() throws Exception {
            var running = thread;
            if (running != null) {
                console.stop();
                virtual.endOfInput();
                running.join(AWAIT);
            }
            virtual.close();
            runtime.close();
        }
    }

    /**
     * @param lines the screen
     * @return the row of the console's prompt when it is the last thing on the screen and nothing is
     *         typed at it, else {@code -1}
     */
    private static int promptLine(List<String> lines) {
        for (int row = lines.size() - 1; row >= 0; row--) {
            var line = lines.get(row).strip();
            if (!line.isEmpty()) {
                return line.startsWith("pm") && line.endsWith("\u203a") ? row : -1;
            }
        }
        return -1;
    }

    private static int lineOf(List<String> lines, String text) {
        for (int row = 0; row < lines.size(); row++) {
            if (lines.get(row).contains(text)) {
                return row;
            }
        }
        return Integer.MAX_VALUE;
    }

    private static int count(String text, String needle) {
        int found = 0;
        int at = text.indexOf(needle);
        while (at >= 0) {
            found++;
            at = text.indexOf(needle, at + needle.length());
        }
        return found;
    }
}
