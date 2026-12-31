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

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * A command line the verb can refuse when it reads it is a usage error: exit code 2, one catalogue
 * line on stderr, and nothing was asked of the runtime ({@code 01-commands.adoc}, Exit Codes).
 */
@EnableGeneratorController
@DisplayName("a command line refused when it is read")
class UsageLineTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final CopyOnWriteArrayList<String> requests = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.send(404, null, "");
        });
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private int execute(String... args) {
        var context = new OperatorContext(fixture.environment(), tempDir, true);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    /** Runs the verb where no terminal is, so that the operator checks would refuse it. */
    private int executeWithoutTerminal(String... args) {
        var context = new OperatorContext(fixture.environment(), tempDir, false);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private static String word() {
        return Generators.letterStrings(4, 10).next();
    }

    /** A word no closed set of the verbs holds: none of their values starts with an x. */
    private static String outside() {
        return "x" + Generators.letterStrings(3, 8).next().toLowerCase(Locale.ROOT);
    }

    /** Puts one generated word wherever the line and its expected text leave a place for it. */
    private static String with(String word, String text) {
        return text.replace("%s", word);
    }

    private static String blank() {
        return " ".repeat(Generators.integers(0, 3).next());
    }

    private int executeGerman(String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de_DE.UTF-8");
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment), null,
                            null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private String error() {
        return TestText.plain(err.toString()).replaceAll("\\s+", " ");
    }

    private void assertUsage(int code, String expected) {
        var text = error();
        assertAll(
                            () -> assertEquals(2, code, text + out),
                            () -> assertTrue(text.contains(expected), text),
                            () -> assertEquals(List.of(), List.copyOf(requests)));
    }

    @Nested
    @DisplayName("a value outside a closed set")
    class ClosedSets {

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', textBlock = """
                            status --by %s                                     | %s is no value for --by. \u2192 Use one of: plan, epic.
                            plans --by %s                                      | %s is no value for --by. \u2192 Use one of: plan, epic.
                            system --window %s                                 | %s is no value for --window. \u2192 Use one of: hour, today, 7d.
                            system --by %s                                     | %s is no value for --by. \u2192 Use one of: model, role.
                            config documents --mode %s                         | %s is no value for --mode. \u2192 Use one of: copy, move, ask.
                            credentials migrate %s                             | %s is no value for <store>. \u2192 Use one of: os, file.
                            epic instruct ep-1 --instruction split --action %s | %s is no value for --action. \u2192 Use one of: edit, add, rewrite.
                            answer Q-1 --action %s                             | %s is no value for --action. \u2192 Use one of: answer, later, withdraw, waive, decline.
                            completion %s                                      | %s is no value for <shell>. \u2192 Use one of: bash, zsh.
                            catalogue domains %s                               | %s is no value for <action>. \u2192 Use one of: show, set, unset, enable, disable.
                            epic auto ep-1 %s                                  | '%s is no value for <on|off>. \u2192 Use one of: on, off.'
                            """)
        @DisplayName("is refused with the set, exit code 2, and nothing is asked of the runtime")
        void refusesTheValue(String line, String expected) {
            var word = outside();

            int code = execute(with(word, line).split(" "));

            assertUsage(code, "\u2717 " + with(word, expected));
        }

        @Test
        @DisplayName("is accepted in capitals, as the verbs took it before")
        void takesCapitals() {
            int code = execute("status", "--by", "EPIC");

            assertFalse(error().contains("is no value for"), error());
            assertNotEquals(2, code, error());
        }

        @Test
        @DisplayName("the completion script offers the values of a closed set")
        void completionOffersTheValues() {
            int code = execute("completion", "bash");

            var script = out.toString();
            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(script.contains("\"hour\" \"today\" \"7d\"")
                                                    || script.contains("hour today 7d"), "the window's values"),
                                () -> assertTrue(script.contains("\"bash\" \"zsh\"") || script.contains("bash zsh"),
                                                    "the shells"),
                                () -> assertTrue(script.contains("\"edit\" \"add\" \"rewrite\"")
                                                    || script.contains("edit add rewrite"), "the instruct actions"));
        }
    }

    @Nested
    @DisplayName("options that exclude each other, and a wrong count")
    class Exclusions {

        @ParameterizedTest(name = "cleanup {0}")
        @ValueSource(strings = {"--delete --remind", "--kept --delete", "--remind --ignore", "--kept --release 3"})
        @DisplayName("two modes of cleanup are refused")
        void cleanupTakesOneMode(String form) {
            var args = new ArrayList<>(List.of("cleanup"));
            args.addAll(List.of(form.split(" ")));

            int code = execute(args.toArray(String[]::new));

            assertUsage(code, "\u2717 Give one of --delete, --remind, --ignore, --kept or --release.");
        }

        @ParameterizedTest(name = "cleanup {0}")
        @ValueSource(strings = {"--all", "--release 3 --all", "--release"})
        @DisplayName("--all goes with --release alone, and --release names items or --all")
        void cleanupAllBelongsToRelease(String form) {
            var args = new ArrayList<>(List.of("cleanup"));
            args.addAll(List.of(form.split(" ")));

            int code = execute(args.toArray(String[]::new));

            assertUsage(code, "\u2717 --release takes the items to let go, or --all alone:"
                                + " pm-operator cleanup --release <item>... or pm-operator cleanup --release --all.");
        }

        @Test
        @DisplayName("a refused line names its commands as the console takes them, where the console is open")
        void refusalNamesTheCommandsOfTheConsole() {
            var context = new OperatorContext(fixture.environment(), tempDir, true);
            context.setConsoleActive(true);

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "cleanup", "--all");

            assertUsage(code, "or --all alone: cleanup --release <item>... or cleanup --release --all.");
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', textBlock = """
                            catalogue domains show %s               | The catalogue show action needs its arguments: <key> [<member> <value>]
                            plan P-1 --changes --tokens             | --changes cannot be combined with --tokens, --components, --activity or --watch.
                            plan settings P-1 --set landing         | Give the value as --set aspect=value.
                            plan settings P-1 --set landing=main --remove method | Give --set or --remove, not both: one call changes one value.
                            reports read R-1 --all                  | Give the report ids or --all, not both.
                            config show --machine --plan P-1        | Name one level: --machine, --project or --plan.
                            config set k v --machine --plan P-1     | Name one level: --machine, --project or --plan.
                            config unset k --machine --plan P-1     | Name one level: --machine, --project or --plan.
                            epic cancel ep-1 --with-plans --without-plans | --with-plans and --without-plans are mutually exclusive.
                            find                                    | Type a name to look for.
                            """)
        @DisplayName("are refused with exit code 2 before anything is asked of the runtime")
        void refusesTheLine(String line, String named) {
            int code = execute(with(outside(), line).split(" "));

            var text = error();
            assertAll(
                                () -> assertEquals(2, code, text + out),
                                () -> assertTrue(text.startsWith("\u2717 " + named + " \u2192 "), text),
                                () -> assertEquals(List.of(), List.copyOf(requests)));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"plan %s --json --changes", "plan %s --json --watch", "status --json --watch",
                            "system --json --watch", "status --json --watch --project ?", "status --json --watch --project .",
                            "system --json --watch --project ?", "system --json --watch --project .",
                            "reports --json --project ? read R-1", "reports --json --project . read R-1"})
        @DisplayName("what --json does not go with is a wrong line: exit code 2 and the error document (R2-E2)")
        void jsonConflictsAreUsageErrors(String form) {
            int code = execute(form.formatted(Generators.letterStrings(4, 8).next()).split(" "));

            var text = error();
            assertAll(
                                () -> assertEquals(2, code, text + out),
                                () -> assertTrue(text.startsWith("{\"error\":\"refused\",\"message\":\""), text),
                                () -> assertEquals("", out.toString()),
                                () -> assertEquals(List.of(), List.copyOf(requests)));
        }

        @ParameterizedTest(name = "{0} --copy --move")
        @ValueSource(strings = {"plan add", "epic add", "recipe run audit"})
        @DisplayName("copy and move together are refused with exit code 2 and nothing is sent, also without a terminal")
        void copyAndMoveExcludeEachOther(String verb) {
            var args = (verb + " --copy --move --no-input").split(" ");

            int code = execute(args);
            int none = executeWithoutTerminal(args);

            assertAll(
                                () -> assertUsage(code, "\u2717 --copy and --move exclude each other"),
                                () -> assertEquals(2, none, error()));
        }

        @Test
        @DisplayName("a contradiction is a usage error where no terminal is: exit code 2, not the gate's 4")
        void contradictionComesBeforeTheGate() {
            var context = new OperatorContext(fixture.environment(), tempDir, false);

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "epic", "cancel",
                                "ep-" + Generators.letterStrings(3, 6).next(), "--with-plans", "--without-plans");

            assertEquals(2, code, error());
        }

        @ParameterizedTest(name = "config cleanup {0} <no days>")
        @ValueSource(strings = {"--plans", "--epics", "--logs", "--remind"})
        @DisplayName("a value that is no number of days names its option")
        void daysNameTheirOption(String option) {
            int code = execute("config", "cleanup", option, Generators.letterStrings(3, 8).next() + "x", "--yes");

            assertUsage(code, "\u2717 " + option + " needs a number of days");
        }

        @Test
        @DisplayName("-y is the short form of --yes on cleanup, plan settings and config plan-defaults")
        void shortYes() {
            int cleanup = execute("cleanup", "--delete", "-y");
            int settings = execute("plan", "settings", "P-1", "--set", "landing=main", "-y");
            int defaults = execute("config", "plan-defaults", "--landing", "main", "-y");

            assertAll(
                                () -> assertFalse(error().contains("-y is not an option"), error()),
                                () -> assertNotEquals(2, cleanup, "cleanup " + error()),
                                () -> assertNotEquals(2, settings, "plan settings " + error()),
                                () -> assertNotEquals(2, defaults, "config plan-defaults " + error()));
        }

        @ParameterizedTest(name = "config {0}")
        @CsvSource(delimiter = '|', textBlock = """
                            set k v --machine --plan %s       | Name one level: --machine, --project or --plan.
                            set k v --machine --project %s    | Name one level: --machine, --project or --plan.
                            unset k --project %s --plan %s    | Name one level: --machine, --project or --plan.
                            roles --plan %s --defaults        | --plan cannot be combined with the other options of this verb.
                            providers --plan %s --verify      | --plan cannot be combined with the other options of this verb.
                            roles --plan %s --project %s      | --plan cannot be combined with the other options of this verb.
                            providers --plan %s --project %s  | --plan cannot be combined with the other options of this verb.
                            plan-defaults --plan %s --project %s   | --plan cannot be combined with the other options of this verb.
                            plan-defaults --plan %s --landing main | --plan cannot be combined with the other options of this verb.
                            """)
        @DisplayName("a contradiction of config is a usage error where no terminal is, not the gate's 4")
        void configContradictionsComeBeforeTheGate(String line, String expected) {
            int code = executeWithoutTerminal(("config " + with(word(), line)).split(" "));

            assertUsage(code, "\u2717 " + expected);
        }

        @ParameterizedTest(name = "config {0}")
        @ValueSource(strings = {"set k v --machine", "set k v --plan %s", "unset k --project %s", "roles --plan %s",
                            "roles --defaults"})
        @DisplayName("a line of config without a contradiction still meets the operator checks, exit code 4")
        void configWithoutAContradictionMeetsTheGate(String line) {
            int code = executeWithoutTerminal(("config " + with(word(), line)).split(" "));

            assertEquals(4, code, error());
        }

        @ParameterizedTest(name = "config {0} --plan <plan_id> {1}")
        @CsvSource({"roles,--yes", "roles,-y", "roles,--consent scan_harnesses",
                            "providers,--yes", "providers,-y", "providers,--consent scan_harnesses",
                            "plan-defaults,--yes", "plan-defaults,-y", "plan-defaults,--consent scan_harnesses"})
        @DisplayName("an answer to a later run is refused beside --plan, whose dialogue takes none, also without a terminal")
        void answersOfALaterRunExcludeThePlan(String aspect, String answer) {
            var args = new ArrayList<>(List.of("config", aspect, "--plan", word()));
            args.addAll(List.of(answer.split(" ")));

            int code = executeWithoutTerminal(args.toArray(String[]::new));

            assertUsage(code, "\u2717 --plan cannot be combined with the other options of this verb.");
        }

        @ParameterizedTest(name = "config cleanup {0} <blank>")
        @ValueSource(strings = {"--plans", "--epics", "--logs", "--reports", "--unenrolled", "--remind"})
        @DisplayName("a blank number of days is refused as every other value that is none")
        void blankDaysAreRefused(String option) {
            int code = execute("config", "cleanup", option, blank(), "--yes");

            assertUsage(code, "\u2717 " + option + " needs a number of days of at least");
        }

        @Test
        @DisplayName("a blank kind of a consent is refused with exit code 2, also without a terminal")
        void blankKindIsRefused() {
            int code = executeWithoutTerminal("config", "consents", "--withdraw", blank());

            assertUsage(code, "\u2717 --withdraw needs the kind of a consent.");
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"plan add", "epic add", "recipe run audit"})
        @DisplayName("documents of others without a document are refused with exit code 2 where no terminal is")
        void byOthersNeedsADocument(String verb) {
            int code = executeWithoutTerminal((verb + " --by-others").split(" "));

            assertUsage(code, "\u2717 --by-others needs --document");
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"plan add --document", "epic add --document", "recipe run audit --document",
                            "recipe run audit --source"})
        @DisplayName("documents of others with a document are no contradiction: the operator checks answer")
        void byOthersWithADocumentIsNoContradiction(String line) {
            int code = executeWithoutTerminal((line + " " + word() + " --by-others").split(" "));

            assertEquals(4, code, error());
        }

        @ParameterizedTest(name = "answer Q-1 {0}")
        @CsvSource(delimiter = '|', textBlock = """
                            2 --words %s                  | Give an option or --words, not both. Nothing was sent.
                            2 --action later              | Give an answer or --action later, not both. Nothing was sent.
                            --words %s --action decline   | Give an answer or --action decline, not both. Nothing was sent.
                            """)
        @DisplayName("two answers on one line are refused before the decision is read, also without a terminal")
        void twoAnswersAreRefused(String answers, String expected) {
            int code = executeWithoutTerminal(("answer Q-1 " + with(word(), answers)).split(" "));

            assertUsage(code, "\u2717 " + expected);
        }
    }

    @Nested
    @DisplayName("a line that leaves its project or its plan to the selector")
    class BeforeTheSelector {

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', textBlock = """
                            plans --project . --by %s         | %s is no value for --by.
                            plans --project ? --by %s         | %s is no value for --by.
                            plans --project --by %s           | %s is no value for --by.
                            plans --by %s --project           | %s is no value for --by.
                            plans --project=? --by %s         | %s is no value for --by.
                            plans --project ? --%s      | --%s is not an option for plans.
                            config roles --plan ? --%s  | --%s is not an option for config roles.
                            """)
        @DisplayName("is refused for what the parser finds in it before the selector asks or reads anything")
        void parserComesBeforeTheSelector(String line, String expected) {
            assertRefusedBeforeTheSelector(line, expected);
        }

        private void assertRefusedBeforeTheSelector(String line, String expected) {
            var word = outside();
            var args = with(word, line).split(" ");

            int terminal = execute(args);
            int none = executeWithoutTerminal(args);

            assertAll(
                                () -> assertUsage(terminal, "\u2717 " + with(word, expected)),
                                () -> assertEquals(2, none, error()),
                                () -> assertEquals("", out.toString()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', textBlock = """
                            cleanup --project . --delete --remind        | Give one of --delete, --remind, --ignore, --kept or --release.
                            cleanup --project ? --all                    | --release takes the items to let go, or --all alone:
                            config cleanup --project . --reports 60      | --reports is the machine's only
                            config cleanup --project ? --plans %s        | --plans needs a number of days
                            config roles --plan ? --defaults             | --plan cannot be combined with the other options of this verb.
                            config providers --plan ? --verify           | --plan cannot be combined with the other options of this verb.
                            config plan-defaults --plan ? --yes          | --plan cannot be combined with the other options of this verb.
                            config show --machine --project .            | Name one level: --machine, --project or --plan.
                            config set k v --machine --plan ?            | Name one level: --machine, --project or --plan.
                            config unset k --machine --project ?         | Name one level: --machine, --project or --plan.
                            plan add --project . --copy --move           | --copy and --move exclude each other
                            epic add --project ? --by-others             | --by-others needs --document
                            recipe run audit --project . --copy --move   | --copy and --move exclude each other
                            catalogue domains show %s --project .        | The catalogue show action needs its arguments:
                            answer Q-1 2 --words %s --plan ?             | Give an option or --words, not both.
                            reports --project . read R-1 --all           | Give the report ids or --all, not both.
                            reports --project ? read                     | Give the report ids, or --all.
                            config harnesses --project ?                 | harnesses has only the machine level
                            config credentials --project .               | credentials has only the machine level
                            epic instruct %s --project .                 | What should change? Give it with --instruction.
                            epic instruct %s --project ? --instruction w | --plan is required to edit a staged plan.
                            config roles --plan P-1 --project .          | --plan cannot be combined with the other options of this verb.
                            config providers --plan P-1 --project ?      | --plan cannot be combined with the other options of this verb.
                            config plan-defaults --plan ? --project %s   | --plan cannot be combined with the other options of this verb.
                            """)
        @DisplayName("is refused for what the verb itself finds in it before the selector asks or reads anything")
        void verbComesBeforeTheSelector(String line, String expected) {
            assertRefusedBeforeTheSelector(line, expected);
        }

        @ParameterizedTest(name = "lesson {0} <blank> --project .")
        @ValueSource(strings = {"check", "release --lesson"})
        @DisplayName("is refused for a blank lesson id before the operator checks and before the selector reads the projects")
        void blankLessonComesBeforeTheSelector(String verb) {
            var args = new ArrayList<>(List.of("lesson"));
            args.addAll(List.of(verb.split(" ")));
            args.addAll(List.of(blank(), "--project", "."));

            int code = executeWithoutTerminal(args.toArray(String[]::new));

            assertUsage(code, "\u2717 Lesson id required.");
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"plans --project", "plans --project ?", "plans --project --by plan",
                            "plans --by plan --project=", "plans --project ."})
        @DisplayName("still reaches the selector, which reads the projects, where only the project is missing")
        void aMissingProjectAloneReachesTheSelector(String line) {
            int code = execute(line.split(" "));

            assertAll(
                                () -> assertEquals(1, code, error()),
                                () -> assertEquals(List.of("GET /api/v1/projects"), List.copyOf(requests)));
        }

        @Test
        @DisplayName("still reaches the selector, which reads the plans, where only the plan is missing")
        void aMissingPlanAloneReachesTheSelector() {
            int code = execute("config", "show", "--plan", "?");

            assertAll(
                                () -> assertEquals(1, code, error()),
                                () -> assertEquals(List.of("GET /api/v1/plans"), List.copyOf(requests)));
        }
    }

    @Nested
    @DisplayName("a missing sub-verb or argument")
    class Missing {

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"lesson", "recipe", "client", "roles", "credentials", "accept-edit", "project"})
        @DisplayName("a group verb alone prints its usage on stderr and exits 2")
        void groupVerbAlone(String verb) {
            int code = execute(verb);

            assertAll(
                                () -> assertEquals(2, code, error()),
                                () -> assertTrue(error().contains("Usage: pm-operator " + verb), error()),
                                () -> assertEquals("", out.toString()),
                                () -> assertEquals(List.of(), List.copyOf(requests)));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', textBlock = """
                            lesson check  | lesson check needs <lesson_id>.
                            enrol-harness | enrol-harness needs <harness_id>.
                            reports read  | Give the report ids, or --all.
                            plan pause    | plan pause needs <planId>.
                            status --by --json | --by needs a value.
                            """)
        @DisplayName("a missing argument is refused with exit code 2 in the catalogue's words")
        void missingArgument(String line, String expected) {
            int code = execute(line.split(" "));

            assertUsage(code, "\u2717 " + expected);
        }
    }

    @Nested
    @DisplayName("in German")
    class German {

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', textBlock = """
                            plan pause                  | plan pause braucht <planId>. \u2192 pm-operator plan pause --help zeigt die Form.
                            needs --page %s             | %s ist kein Wert f\u00fcr --page. \u2192 Gib eine ganze Zahl an.
                            status --by                 | --by braucht einen Wert. \u2192 pm-operator status --help zeigt die Form.
                            status --by --json          | --by braucht einen Wert. \u2192 pm-operator status --help zeigt die Form.
                            lesson release              | lesson release braucht --lesson. \u2192 pm-operator lesson release --help zeigt die Form.
                            status --by %s              | %s ist kein Wert f\u00fcr --by. \u2192 Verwende eines von: plan, epic.
                            status --watch --watch      | --watch ist zweimal angegeben. \u2192 pm-operator status --help zeigt, was es nimmt.
                            """)
        @DisplayName("every usage error is a catalogue text, never picocli's English sentence")
        void usageErrorsAreGerman(String line, String expected) {
            var word = outside();

            int code = executeGerman(with(word, line).split(" "));

            var text = error();
            assertAll(
                                () -> assertEquals(2, code, text),
                                () -> assertEquals("\u2717 " + with(word, expected), text.strip()),
                                () -> assertFalse(text.contains("Missing required") || text.contains("Invalid value")
                                                    || text.contains("should be specified"), text));
        }
    }
}
