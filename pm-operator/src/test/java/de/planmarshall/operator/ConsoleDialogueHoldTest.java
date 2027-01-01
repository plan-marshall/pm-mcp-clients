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

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOError;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.mock.StandardScenarios;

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

    private static final String OSC_9 = "\u001B]9;";
    private static final String CTRL_C = "\u0003";

    /** Every read the console starts, with the keys that open it and the keys that end it. */
    enum Read {
        ENTRY(StandardScenarios.ONBOARDING, null, null, "Where do you want to set it up?", "q\n"),
        ONBOARDING(StandardScenarios.ONBOARDING, "q\n", "\n", "Begin with step 1?", "q\n"),
        PROJECT_SETUP(StandardScenarios.PROJECTS_AND_START + "#projects.being-added", null,
                            "project setup cui-parent\n", "Record this choice", "q\n"),
        ANSWER(StandardScenarios.FULLY_ONBOARDED, null, "answer Q-007\n", "Rebase onto main? [Enter]", "\n"),
        PROJECT_SELECTOR(StandardScenarios.FULLY_ONBOARDED, null, "plans --project ?\n", "Project?   1-", "q\n"),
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

    private @Nullable ConsoleSession session;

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

        arrives(open, question);
        var during = open.virtual().rawOutput();
        open.virtual().type(read.endKeys);
        open.awaitRaw(question.command());
        open.awaitPrompt();

        var after = open.virtual().rawOutput();
        var lines = open.virtual().screen().lines();
        assertAll(
                            () -> assertFalse(during.contains(question.command()), "printed into the dialogue: " + during),
                            () -> assertEquals(1, ConsoleSession.count(during, OSC_9), "the notification is sent when the item arrives"),
                            () -> assertEquals(1, ConsoleSession.count(after, question.command()), after),
                            () -> assertEquals(1, ConsoleSession.count(after, OSC_9), "and not again when the notice is released"),
                            () -> assertTrue(lineOf(lines, question.command()) < ConsoleSession.promptLine(lines),
                                                "the notice stands above the prompt: " + lines)
        );
    }

    @Test
    @DisplayName("the pairing line, the fresh code and the two connection lines are held like a notice")
    void everyLineOfTheEventThreadIsHeld() throws Exception {
        var open = open(Read.ANSWER);
        var device = Generators.letterStrings(6, 12).next();
        var reason = Generators.letterStrings(6, 12).next();

        open.console().applyConsoleEvent("device.paired", Map.of("event", "device.paired",
                            "device_id", "dev-1", "label", device), open.eventReader());
        open.console().printConnectionLost(open.eventReader(), reason);
        open.console().printReconnected(open.eventReader());
        var during = open.virtual().rawOutput();
        open.virtual().type(Read.ANSWER.endKeys);
        open.awaitRaw("Reconnected:");
        open.awaitPrompt();

        var after = open.virtual().rawOutput();
        assertAll(
                            () -> assertFalse(during.contains("Paired: " + device), during),
                            () -> assertFalse(during.contains("New code: "), during),
                            () -> assertFalse(during.contains("Lost the connection"), during),
                            () -> assertFalse(during.contains("Reconnected:"), during),
                            () -> assertTrue(after.indexOf("Q-007 answered") < after.indexOf("Paired: " + device), after),
                            () -> assertTrue(after.indexOf("Paired: " + device) < after.indexOf("New code: "), after),
                            () -> assertTrue(after.indexOf("New code: ") < after.indexOf("Lost the connection to the runtime ("
                                                + reason + ")"), after),
                            () -> assertTrue(after.indexOf("Lost the connection") < after.indexOf("Reconnected:"), after),
                            () -> assertTrue(TestText.unwrapped(TestText.plain(after)).contains(
                                                "runtime start starts it if it has stopped."), after),
                            () -> assertEquals(1, ConsoleSession.count(after, "Paired: " + device), after),
                            () -> assertEquals(1, ConsoleSession.count(after, "Reconnected:"), after)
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

        questions.forEach(question -> arrives(open, question));
        open.virtual().type(Read.ANSWER.endKeys);
        open.awaitRaw("2 more notices arrived during the dialogue");
        open.awaitPrompt();

        var after = open.virtual().rawOutput();
        assertAll(
                            () -> assertEquals(List.of(1, 1, 1, 1, 1, 0, 0),
                                                questions.stream().map(question -> ConsoleSession.count(after, question.command())).toList(), after),
                            () -> assertTrue(after.contains("2 more notices arrived during the dialogue and are not shown here."
                                                + " needs lists what waits for you."), after),
                            () -> assertEquals(7, ConsoleSession.count(after, OSC_9), "every item is notified when it arrives")
        );
    }

    @Test
    @DisplayName("only the notice about the decision this dialogue answered is dropped, matched by its scope and id")
    void ownAnswerDropsItsNoticeOnly() throws Exception {
        var open = open(Read.ANSWER);
        var answeredHere = new Question("Q-007", "fix-relay");
        var sameIdElsewhere = new Question("Q-007", Generators.letterStrings(5, 10).next());
        var answeredOnAnotherConsole = Question.generated();
        var answeredInTheWebApp = Question.generated();

        arrives(open, answeredHere);
        arrives(open, sameIdElsewhere);
        arrives(open, answeredOnAnotherConsole);
        arrives(open, answeredInTheWebApp);
        open.console().applyConsoleEvent("decision.answered", answered(answeredOnAnotherConsole, "cli"), open.eventReader());
        open.console().applyConsoleEvent("decision.answered", answered(answeredInTheWebApp, "web"), open.eventReader());
        open.virtual().type(Read.ANSWER.endKeys);
        open.awaitRaw(answeredInTheWebApp.named());
        open.awaitPrompt();

        var after = open.virtual().rawOutput();
        assertAll(
                            () -> assertTrue(after.contains("Q-007 answered"), after),
                            () -> assertEquals(1, ConsoleSession.count(after, "Decide Q-007"),
                                                "the dialogue answered its own, the one elsewhere stays: " + after),
                            () -> assertEquals(1, ConsoleSession.count(after, sameIdElsewhere.named()), after),
                            () -> assertEquals(1, ConsoleSession.count(after, answeredOnAnotherConsole.named()), after),
                            () -> assertEquals(1, ConsoleSession.count(after, answeredInTheWebApp.named()), after)
        );
    }

    @Test
    @DisplayName("a decision this dialogue closed with none fits leaves no notice about it behind")
    void aWithdrawnDecisionDropsItsNotice() throws Exception {
        var open = open(Read.ANSWER);
        var closedHere = new Question("Q-007", "fix-relay");
        var other = Question.generated();

        arrives(open, closedHere);
        arrives(open, other);
        open.virtual().type("x\n");
        open.awaitRaw("thinks again and asks anew. Send?");
        open.virtual().type("\n");
        open.awaitRaw(other.named());
        open.awaitPrompt();

        var after = open.virtual().rawOutput();
        assertAll(
                            () -> assertFalse(after.contains("Decide Q-007"), "the dialogue closed it: " + after),
                            () -> assertEquals(1, ConsoleSession.count(after, other.named()), after)
        );
    }

    @Test
    @DisplayName("a decision the direct command withdrew leaves no notice about it behind either")
    void aDirectWithdrawalDropsItsNotice() throws Exception {
        var open = start(StandardScenarios.FULLY_ONBOARDED);
        var closedHere = new Question("Q-007", "fix-relay");
        var other = Question.generated();
        var written = new StringWriter();
        var out = new PrintWriter(written, true);
        var console = open.console();
        var context = open.context();
        PmConsole.Dialogue<Integer, RuntimeException> dialogue = () -> {
            arrives(open, closedHere);
            arrives(open, other);
            return PmOperator.execute(context, out, out, "answer", closedHere.id(), "--action", "withdraw", "--no-input");
        };

        var exitCode = console.inDialogue(open.eventReader(), out, dialogue);

        var after = written.toString();
        assertAll(
                            () -> assertEquals(0, exitCode, after),
                            () -> assertFalse(after.contains("Decide Q-007"), "the command closed it: " + after),
                            () -> assertEquals(1, ConsoleSession.count(after, other.named()), after)
        );
    }

    @Test
    @DisplayName("Ctrl+C out of the dialogue releases what was held")
    void interruptReleasesTheHeldNotice() throws Exception {
        var open = open(Read.ANSWER);
        var question = Question.generated();

        arrives(open, question);
        var during = open.virtual().rawOutput();
        open.virtual().type(CTRL_C);
        open.awaitRaw(question.command());
        open.awaitPrompt();

        var after = open.virtual().rawOutput();
        assertAll(
                            () -> assertFalse(during.contains(question.command()), during),
                            () -> assertFalse(after.contains("Q-007 answered"), "the interrupt sent no answer: " + after),
                            () -> assertEquals(1, ConsoleSession.count(after, question.command()), after)
        );
    }

    @Test
    @DisplayName("an exception out of the dialogue releases what was held, and still reaches the caller")
    void exceptionReleasesTheHeldNotice() throws Exception {
        var open = start(StandardScenarios.FULLY_ONBOARDED);
        var question = Question.generated();
        var message = Generators.letterStrings(6, 12).next();
        var out = new PrintWriter(open.virtual().terminal().writer(), true);
        var during = new StringBuilder();

        var thrown = assertThrows(IOException.class, () -> open.console().inDialogue(open.eventReader(), out, () -> {
            arrives(open, question);
            during.append(open.virtual().rawOutput());
            throw new IOException(message);
        }));

        var after = open.virtual().rawOutput();
        assertAll(
                            () -> assertEquals(message, thrown.getMessage()),
                            () -> assertFalse(during.toString().contains(question.command()), during.toString()),
                            () -> assertEquals(1, ConsoleSession.count(after, question.command()), after)
        );
    }

    @Test
    @DisplayName("a terminal that fails as the dialogue ends still gets what was held")
    void aFailingTerminalStillReleasesTheHeldNotice() throws Exception {
        var open = start(StandardScenarios.FULLY_ONBOARDED);
        var question = Question.generated();
        var closed = new AtomicBoolean();
        var real = open.virtual().terminal();
        // A terminal whose device is gone answers its attributes with an IOError, as JLine's system terminal does.
        var failing = (Terminal) Proxy.newProxyInstance(Terminal.class.getClassLoader(), new Class<?>[]{Terminal.class},
                            (_, method, arguments) -> {
                                if (closed.get() && "getAttributes".equals(method.getName())) {
                                    throw new IOError(new IOException(question.id()));
                                }
                                return method.invoke(real, arguments);
                            });
        var reader = LineReaderBuilder.builder().terminal(failing).build();
        var written = new StringWriter();
        var out = new PrintWriter(written, true);

        var console = open.console();
        PmConsole.Dialogue<String, RuntimeException> dialogue = () -> {
            arrives(open, question);
            closed.set(true);
            return question.id();
        };

        var thrown = assertThrows(IOError.class, () -> console.inDialogue(reader, out, dialogue));

        assertAll(
                            () -> assertEquals(question.id(), thrown.getCause().getMessage()),
                            () -> assertEquals(1, ConsoleSession.count(written.toString(), question.command()),
                                                written.toString())
        );
    }

    /** One question the runtime opens, by its id and the plan that asks. */
    private record Question(String id, String plan) {

        static Question generated() {
            return new Question("Q-" + Generators.integers(1000, 9999).next() + Generators.letterStrings(3, 5).next(),
                                Generators.letterStrings(5, 10).next());
        }

        /** The command the notice ends with, which only the notice prints. */
        String command() {
            return "answer " + id;
        }

        /**
         * What the notice names the question by, which the notification beside it does not print: the
         * scenario opens none of the generated questions, so their notices say what the event says.
         */
        String named() {
            return "  plan " + plan + "  ";
        }

        Map<String, Object> opened() {
            return Map.of("event", "decision.opened", "scope", Map.of("kind", "plan", "id", plan),
                                "address", plan + "/" + id, "revision", 1);
        }
    }

    /** Lets one question arrive as the event stream's thread applies it. */
    private static void arrives(ConsoleSession open, Question question) {
        open.console().applyConsoleEvent("decision.opened", question.opened(), open.eventReader());
    }

    private static Map<String, Object> answered(Question question, String channel) {
        return Map.of("event", "decision.answered", "scope", Map.of("kind", "plan", "id", question.plan()),
                            "address", question.plan() + "/" + question.id(), "revision", 1, "channel", channel);
    }

    /** Starts the console and leads it into the dialogue of the read, up to its prompt. */
    private ConsoleSession open(Read read) throws Exception {
        var open = start(read.scenario);
        open.run();
        if (read.entryKeys != null) {
            open.awaitScreen(Read.ENTRY.reads);
            open.virtual().type(read.entryKeys);
        }
        if (read.openKeys != null) {
            open.awaitPrompt();
            open.virtual().type(read.openKeys);
        }
        open.awaitScreen(read.reads);
        return open;
    }

    private ConsoleSession start(String scenario) throws IOException {
        session = ConsoleSession.start(scenario);
        return session;
    }

    private static int lineOf(List<String> lines, String text) {
        for (int row = 0; row < lines.size(); row++) {
            if (lines.get(row).contains(text)) {
                return row;
            }
        }
        return Integer.MAX_VALUE;
    }
}
