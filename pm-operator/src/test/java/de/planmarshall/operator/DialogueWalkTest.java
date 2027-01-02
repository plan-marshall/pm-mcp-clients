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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.http.MockHttpRequest;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Whole dialogues against the mock runtime's {@code running-work} scenario, each key typed once its question
 * stands on the screen: what a dialogue says before it asks, what it says after an answer and how it ends
 * ({@code doc/design/terminal-client/03-dialogues.adoc}, {@code 14-transcripts-decisions.adoc},
 * {@code 19-actions.adoc} and {@code 28-chat.adoc}).
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@DisplayName("a dialogue says what it does, and what it did")
@Timeout(60)
class DialogueWalkTest {

    private static final String DECISIONS = "decisions.open";
    private static final String REVIEW = "control.review";
    private static final String DECOMPOSITION = "control.decomposition";
    private static final String CTRL_C = "\u0003";
    private static final String CTRL_D = "\u0004";
    /** How long the walk may take to end once its command is over. */
    private static final Duration WORKER_END = Duration.ofSeconds(20);

    /** One walk: the state, the command, the keys and what must and must not stand on the screen. */
    record Walk(String name, @Nullable String state, List<String> command, List<Step> steps, int code,
    List<String> shown, List<String> absent) {

        static Walk of(String name, @Nullable String state, int code, String... command) {
            return new Walk(name, state, List.of(command), List.of(), code, List.of(), List.of());
        }

        /** Types a line once the text stands on the screen, after everything the steps before waited for. */
        Walk at(String text, String line) {
            return key(text, line + "\n");
        }

        Walk key(String text, String keys) {
            return then(text, (_, screen, _) -> screen.type(keys));
        }

        Walk then(String text, Act act) {
            var more = new ArrayList<>(steps);
            more.add(new Step(text, act));
            return new Walk(name, state, command, List.copyOf(more), code, shown, absent);
        }

        Walk shows(String... texts) {
            return new Walk(name, state, command, steps, code, List.of(texts), absent);
        }

        Walk without(String... texts) {
            return new Walk(name, state, command, steps, code, shown, List.of(texts));
        }

        @Override
        public String toString() {
            return name;
        }
    }

    /**
     * What happens once a text stands on the screen: keys are typed, or something changes around the dialogue.
     * An act that goes on for as long as the dialogue asks ends once {@code ended} says that the command is over.
     */
    @FunctionalInterface
    interface Act {
        void on(MockRuntime runtime, VirtualScreenTerminal screen, BooleanSupplier ended);
    }

    record Step(String awaited, Act act) {
    }

    /**
     * @param code      the exit code
     * @param text      what was printed, without control sequences
     * @param requests  what the mock was sent
     */
    record Outcome(int code, String text, List<MockHttpRequest> requests) {
    }

    static Stream<Walk> decisions() {
        return Stream.of(
                            Walk.of("CR2-012: own words given as an option are read back before they are recorded", DECISIONS, 3,
                                                "answer", "Q-007", "--words", words())
                                                .at("Correct? [Enter]", "q")
                                                .shows("I understood:", "Left Q-007. Nothing was sent."),
                            Walk.of("CR2-012: without a terminal to read back on, own words are not recorded", DECISIONS, 3,
                                                "answer", "Q-007", "--words", words(), "--no-input")
                                                .shows("Own words are read back before they are recorded, and --no-input cannot ask."),
                            Walk.of("CR2-014: each option of a decision shows what follows", DECISIONS, 3, "answer", "Q-009")
                                                .at("Choose: 1-3", "q")
                                                .shows("Follows: Breaking change for existing v1 consumers",
                                                                    "Follows: Deprecation header on v1 responses"),
                            Walk.of("CR2-127: the evidence names the command that opens it", DECISIONS, 3, "answer", "Q-007")
                                                .at("other: 1-3", "?")
                                                .at("other: 1-3", "q")
                                                .shows("Open it in the working copy: "),
                            Walk.of("CR2-130: a setup decision without a quorum offers no none fits", DECISIONS, 3, "answer", "Q-031")
                                                .at("w) in my own words", "q")
                                                .without("x) none fits"),
                            Walk.of("CR2-125: a decision of several parts says how it is answered", DECISIONS, 3,
                                                "answer", "Q-012", "--no-input")
                                                .shows("Q-012 has 3 parts"),
                            Walk.of("CR2-125: a waiver says that it needs a reason", DECISIONS, 3, "answer", "WR-2", "--no-input")
                                                .shows("Needs a choice: answer WR-2 waive|decline --reason <text>"),
                            Walk.of("CR2-125: --no-input names no option it refuses", DECISIONS, 3, "answer", "Q-007", "--no-input")
                                                .shows("Needs a choice: answer Q-007 1|2|3|later")
                                                .without("--words"));
    }

    static Stream<Walk> chats() {
        return Stream.of(
                            Walk.of("CR2-016, CR2-139: the message says how it is sent, and that the reply follows", null, 0,
                                                "plan", "chat", "docs-typo")
                                                .at("you   \u203a", words())
                                                .at("(an empty line sends)   \u203a", "")
                                                .at("Start a plan with it? [Enter]", "q")
                                                .shows("an empty first line leaves it", "Sending to replan; the reply follows here."),
                            Walk.of("CR2-015, CR2-132: at a proposal Enter does not leave, and a rejection is confirmed", null, 0,
                                                "plan", "chat", "fix-relay")
                                                .at("Accept? [Enter]", "r")
                                                .at("you   \u203a", "q")
                                                .shows("rejected: nothing changed", "Left the chat; it stays with fix-relay.")
                                                .without("line leaves it"),
                            Walk.of("CR2-133: a reply that is still being written can be stopped", null, 0,
                                                "plan", "chat", "relay-docs")
                                                .at("s) stop the reply", "s")
                                                .at("you   \u203a", "q")
                                                .shows("Stopped; the reply so far is kept."),
                            Walk.of("CR2-134: changes says that there are no others", null, 0, "plan", "chat", "storage-v2")
                                                .at("you   \u203a", "changes")
                                                .at("you   \u203a", "q")
                                                .shows("No other changes."),
                            Walk.of("CR2-259, CC-031: Ctrl+C says that the chat was left", null, 130, "plan", "chat", "fix-relay")
                                                .key("Accept? [Enter]", CTRL_C)
                                                .shows("Left the chat; it stays with fix-relay."));
    }

    static Stream<Walk> reviews() {
        return Stream.of(
                            Walk.of("CR2-143, CR2-154: finishing says what stays open, behind one prompt mark", REVIEW, 3,
                                                "epic", "findings", "relay-hardening")
                                                .at("f) finish", "f")
                                                .at("y) yes   n) no", "q")
                                                .shows("Finish the review? 1 item stays open.",
                                                                    "Left the review of relay-hardening. What was decided stays; the rest stays open.")
                                                .without("\u203a   \u203a", "\u203a \u203a"),
                            Walk.of("CR2-156: keep names its item and marks its default", REVIEW, 3, "epic", "findings", "relay-hardening")
                                                .at("k) keep", "k")
                                                .at("1) as a finding", "q")
                                                .shows("Keep F-0004   1) as a finding [Enter]   2) to the watches   b) back")
                                                .without("\u203a   \u203a", "\u203a \u203a"),
                            Walk.of("CR2-020: the watches stand before the question to finish", REVIEW, 3, "epic", "watches", "relay-hardening")
                                                .at("Finish the review?", "q")
                                                .shows("The reconnect backoff grows without bound", "The cursor file is not fsynced"));
    }

    static Stream<Walk> acts() {
        return Stream.of(
                            Walk.of("CR2-019: the printed draft names the ways to change and agree it", DECOMPOSITION, 0,
                                                "epic", "review", "relay-hardening", "--no-input")
                                                .shows("Change it: epic instruct relay-hardening --plan <plan_id>",
                                                                    "Agree it: epic review relay-hardening --agree"),
                            Walk.of("CR2-145: an instruction says that the draft holds the change", DECOMPOSITION, 0, "epic", "instruct",
                                                "relay-hardening", "--plan", "relay-cursor-order", "--instruction", words())
                                                .shows("The draft holds this change; nothing is committed yet."),
                            Walk.of("CR2-331, CR2-259: q at the cancellation leaves with 3 and says so", null, 3, "plan", "cancel", "fix-relay")
                                                .at("Reason", "q").shows("Left the cancellation. Nothing was sent."),
                            Walk.of("CR2-331, CR2-259: Ctrl+D at the cancellation leaves with 3 and says so", null, 3,
                                                "plan", "cancel", "fix-relay")
                                                .key("Reason", CTRL_D).shows("Left the cancellation. Nothing was sent."),
                            Walk.of("CR2-331: q at the pause leaves with 3", null, 3, "plan", "pause", "fix-relay")
                                                .at("q) leave", "q").shows("Left the pause. Nothing was sent."),
                            Walk.of("CR2-331: Ctrl+D at the pause leaves with 3", null, 3, "plan", "pause", "fix-relay")
                                                .key("q) leave", CTRL_D).shows("Left the pause. Nothing was sent."),
                            Walk.of("CR2-402: the find prompt explains ? and answers Enter, and q leaves with a word", null, 3, "find", "relay")
                                                .at("q) leave", "?")
                                                .at("q) leave", "")
                                                .at("q) leave", "q")
                                                .shows("The number opens the match where it belongs", "Enter does nothing here; type one of the keys.",
                                                                    "Left the search. Nothing was sent.")
                                                .without("? is not offered", " is not offered here: 1-"),
                            Walk.of("CR2-259: Ctrl+C at the find prompt ends with 130 and says so", null, 130, "find", "relay")
                                                .key("q) leave", CTRL_C).shows("Left the search. Nothing was sent."));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource({"decisions", "chats", "reviews", "acts"})
    @DisplayName("the walk shows its texts and ends with its code")
    void walks(Walk walk) throws Exception {
        assertWalk(walk, run(StandardScenarios.RUNNING_WORK, walk));
    }

    /** Asserts the code a walk ended with, the texts it shows and those it must not show. */
    static void assertWalk(Walk walk, Outcome outcome) {
        var checks = new ArrayList<Executable>();
        checks.add(() -> assertEquals(walk.code(), outcome.code(), outcome.text()));
        walk.shown().forEach(text -> checks.add(() -> assertTrue(folded(outcome.text()).contains(folded(text)),
                            "missing \"" + text + "\" in\n" + outcome.text())));
        walk.absent().forEach(text -> checks.add(() -> assertFalse(outcome.text().contains(text),
                            "\"" + text + "\" in\n" + outcome.text())));
        assertAll(checks);
    }

    @Test
    @DisplayName("CR2-129: going back to an earlier part says that the part that rests on it is open again")
    void reopenedPartIsNamed() throws Exception {
        var walk = Walk.of("reopened", DECISIONS, 3, "answer", "Q-012")
                            .at("[part 1 of 3]", "1").at("[part 2 of 3]", "1").at("[part 3 of 3]", "b")
                            .at("[part 2 of 3]", "b").at("[part 1 of 3]", "2").at("[part 2 of 3]", "q");

        var outcome = run(StandardScenarios.RUNNING_WORK, walk);

        var text = outcome.text();
        var line = "Part 2 was opened again, because part 1 changed.";
        assertAll(
                            () -> assertEquals(3, outcome.code(), text),
                            () -> assertTrue(text.contains(line), text),
                            () -> assertTrue(text.indexOf(line) < text.lastIndexOf("[part 2 of 3]"), text));
    }

    @Test
    @DisplayName("CR2-138: a decision answered elsewhere closes its open prompt and says where, and nothing is sent")
    void answeredElsewhereClosesThePrompt() throws Exception {
        var walk = Walk.of("answered elsewhere", DECISIONS, 0, "answer", "Q-007").then("other: 1-3",
                            DialogueWalkTest::broadcastWhileAsked);

        var outcome = run(StandardScenarios.RUNNING_WORK, walk);

        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.text()),
                            () -> assertTrue(folded(outcome.text()).contains("Q-007 was answered in the web app. Nothing was sent from here."), outcome.text()),
                            () -> assertTrue(outcome.requests().stream().noneMatch(request -> request.path().endsWith("/answer")),
                                                outcome.requests().toString()));
    }

    @Test
    @DisplayName("CR2-138: an answer the command line gave is refused with 1 when the decision was answered elsewhere")
    void answeredElsewhereRefusesTheGivenAnswer() throws Exception {
        var walk = Walk.of("answered elsewhere", DECISIONS, 1, "answer", "Q-007", "--words", words())
                            .then("q) leave", DialogueWalkTest::broadcastWhileAsked);

        var outcome = run(StandardScenarios.RUNNING_WORK, walk);

        assertAll(
                            () -> assertEquals(1, outcome.code(), outcome.text()),
                            () -> assertTrue(folded(outcome.text()).contains("Q-007 was answered in the web app. Nothing was sent from here."), outcome.text()),
                            () -> assertTrue(outcome.requests().stream().noneMatch(request -> request.path().endsWith("/answer")),
                                                outcome.requests().toString()));
    }

    @Test
    @DisplayName("CC-189: what is printed after the terminal became narrower fits its new width")
    void fitsTheNewWidth() throws Exception {
        var walk = Walk.of("resized", DECISIONS, 3, "answer", "Q-012").then("[part 1 of 3]", (_, screen, _) -> {
            screen.resize(60, 40);
            screen.type("1\n");
        }).at("[part 2 of 3]", "q");

        var outcome = run(StandardScenarios.RUNNING_WORK, walk);

        var text = outcome.text();
        assertAll(
                            () -> assertEquals(3, outcome.code(), outcome.text()),
                            // Beside each other where the row has room for both, below each other where it has not.
                            () -> assertTrue(text.matches("(?s).*1\\) A file per plan +\u2190 .*"), text),
                            () -> assertTrue(text.contains("1) At the first start of the new release\n       \u2190 "), text));
    }

    @ParameterizedTest(name = "accept-edit {0}")
    @ValueSource(strings = {"plan fix-relay references.json --project pm-mcp-clients",
                        "epic relay-hardening epic.json --project pm-mcp-clients",
                        "workspace workspace.json --project pm-mcp-clients",
                        "lesson L-0042 --project pm-mcp-clients"})
    @DisplayName("CR2-163: accepting an edit says what goes on, asks with its keys, and no sends nothing")
    void acceptEditSaysWhatFollows(String form) throws Exception {
        var command = Stream.concat(Stream.of("accept-edit"), Stream.of(form.split(" "))).toArray(String[]::new);

        var outcome = run(StandardScenarios.FULLY_ONBOARDED, Walk.of(form, null, 0, command).at("n) no", "n"));

        var text = folded(outcome.text());
        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.text()),
                            () -> assertTrue(text.contains("What the edit holds goes on with the file as it is now. "
                                                + "The earlier content is not kept and cannot be restored."), outcome.text()),
                            () -> assertTrue(text.contains("y) yes n) no q) leave ?"), outcome.text()),
                            () -> assertFalse(outcome.text().contains("[y/N]"), outcome.text()),
                            () -> assertTrue(outcome.requests().stream().noneMatch(request -> request.path().contains("accept-edit")
                                                && "POST".equals(request.method())), outcome.requests().toString()));
    }

    /** Sends the answer of another device again and again: when the prompt's own stream is open is not seen here. */
    private static void broadcastWhileAsked(MockRuntime runtime, VirtualScreenTerminal screen, BooleanSupplier ended) {
        while (!ended.getAsBoolean() && !screen.isClosed()) {
            runtime.engine().broadcast("decision.answered", Map.of("address", "fix-relay/Q-007",
                                "revision", 1, "channel", "web", "scope", Map.of("kind", "plan", "id", "fix-relay")));
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
        }
    }

    /** A free-form text the operator types or gives: nothing in it is a key or a command of a dialogue. */
    private static String words() {
        return "t-" + Generators.letterStrings(6, 12).next();
    }

    /** The text with every run of white space as one blank, so that a wrapped line reads as it was written. */
    static String folded(String text) {
        return text.replaceAll("\\s+", " ");
    }

    /** What is run over the walk's terminal: a command, or a dialogue no command opens alone. */
    @FunctionalInterface
    interface Launch {
        int run(OperatorContext context, PrintWriter out) throws Exception;
    }

    private static Outcome run(String scenario, Walk walk) throws Exception {
        return run(scenario, "en", walk);
    }

    /** Runs a walk's command in one language, {@code en} or {@code de}. */
    static Outcome run(String scenario, String language, Walk walk) throws Exception {
        return run(scenario, language, walk, (context, out) -> PmOperator.execute(context, out, out,
                            walk.command().toArray(String[]::new)));
    }

    /**
     * Runs one walk against a mock of its own.
     *
     * @param scenario the mock's scenario
     * @param language the interface language, {@code en} or {@code de}
     * @param walk     the walk
     * @param launch   what the walk's keys are typed to
     * @return what it ended with, printed and sent
     */
    static Outcome run(String scenario, String language, Walk walk, Launch launch) throws Exception {
        try (var runtime = MockRuntime.start(MockRuntimeConfig.builder().scenario(scenario).timing(MockTiming.ORDERED).build());
             var screen = VirtualScreenTerminal.create(200, 60)) {
            if (walk.state() != null) {
                runtime.goToState(walk.state());
            }
            StartTestSupport.recordLiveRuntime(runtime);
            var environment = new HashMap<>(runtime.environment());
            environment.put("LANG", "de".equals(language) ? "de_DE.UTF-8" : "en_US.UTF-8");
            var out = new StringWriter();
            screen.alsoWriteTo(out);
            var context = new OperatorContext(environment, runtime.base().getParent(), true,
                                ClientEnvironment.capture(environment), screen::terminal, null);
            var missed = new AtomicReference<@Nullable String>();
            var failed = new AtomicReference<@Nullable Throwable>();
            var ended = new AtomicBoolean();
            var worker = Thread.ofPlatform().daemon(true).name("walking-operator").start(() -> {
                try {
                    missed.set(play(runtime, screen, out, walk.steps(), ended::get));
                }
                // cui-rewrite:disable InvalidExceptionUsageRecipe
                catch (RuntimeException | AssertionError failure) {
                    failed.set(failure);
                }
            });
            var writer = new PrintWriter(out, true);
            int code;
            try {
                code = launch.run(context, writer);
            } finally {
                // The command is over: a step that still waits looks once more and gives up, and an act that goes on ends.
                ended.set(true);
                worker.join(WORKER_END);
            }
            var text = TestText.plain(out.toString());
            assertFalse(worker.isAlive(), "the walk did not end with its command\n" + text);
            var failure = failed.get();
            if (failure != null) {
                throw new AssertionError("the walk failed\n" + text, failure);
            }
            assertNull(missed.get(), text);
            return new Outcome(code, text, runtime.requests());
        }
    }

    /**
     * Plays each step once its text was printed behind everything the step before waited for. A step whose text
     * has not come when the command is over is not reached: the walk says which.
     *
     * @return the step that was not reached, or {@code null} when every step was played
     */
    private static @Nullable String play(MockRuntime runtime, VirtualScreenTerminal screen, StringWriter out,
                        List<Step> steps, BooleanSupplier ended) {
        var from = 0;
        for (var step : steps) {
            // A walk ends with its text, not with this time: it bounds a command that never prints it. The first
            // step waits for the start of the mock and of the command too, which takes seconds on a loaded machine.
            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
            var at = -1;
            while (at < 0) {
                // Read before the look, so that the look after the command's end sees all that it printed.
                var over = ended.getAsBoolean();
                at = folded(TestText.plain(out.toString())).indexOf(folded(step.awaited()), from);
                if (at < 0 && over) {
                    return "the command ended before \"" + step.awaited() + "\" was shown";
                }
                if (at < 0 && System.nanoTime() > deadline) {
                    screen.endOfInput();
                    return "\"" + step.awaited() + "\" was not shown";
                }
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
            }
            from = folded(TestText.plain(out.toString())).length();
            step.act().on(runtime, screen, ended);
        }
        return null;
    }
}
