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
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
                            status --by epci                                        | epci is no value for --by. \u2192 Use one of: plan, epic.
                            plans --by epci                                         | epci is no value for --by. \u2192 Use one of: plan, epic.
                            system --window week2                                   | week2 is no value for --window. \u2192 Use one of: hour, today, 7d.
                            system --by rol                                         | rol is no value for --by. \u2192 Use one of: model, role.
                            config documents --mode foo                             | foo is no value for --mode. \u2192 Use one of: copy, move, ask.
                            credentials migrate disk                                | disk is no value for <store>. \u2192 Use one of: os, file.
                            epic instruct ep-1 --instruction split --action replace | replace is no value for --action. \u2192 Use one of: edit, add, rewrite.
                            answer Q-1 --action wave                                | wave is no value for --action. \u2192 Use one of: answer, later, withdraw, waive, decline.
                            completion fish                                         | fish is no value for <shell>. \u2192 Use one of: bash, zsh.
                            catalogue domains frobnicate                            | frobnicate is no value for <action>. \u2192 Use one of: show, set, unset, enable, disable.
                            epic auto ep-1 maybe                                    | maybe is no value for <on|off>. \u2192 Use one of: on, off.
                            """)
        @DisplayName("is refused with the set, exit code 2, and nothing is asked of the runtime")
        void refusesTheValue(String line, String expected) {
            int code = execute(line.split(" "));

            assertUsage(code, "\u2717 " + expected);
        }

        @Test
        @DisplayName("is accepted in capitals, as the verbs took it before")
        void takesCapitals() {
            int code = execute("status", "--by", "EPIC");

            assertFalse(error().contains("is no value for"), error());
            assertTrue(code != 2, error());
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

            assertUsage(code, "\u2717 --release takes the items to give back, or --all alone:"
                                + " cleanup --release <item>... or cleanup --release --all.");
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', textBlock = """
                            catalogue domains show extra            | The catalogue show action needs its arguments
                            plan P-1 --changes --tokens             | --changes
                            plan settings P-1 --set landing         | --set
                            config show --machine --plan P-1        | one level
                            config set k v --machine --plan P-1     | one level
                            config unset k --machine --plan P-1     | one level
                            epic cancel ep-1 --with-plans --without-plans | --with-plans
                            find                                    | find
                            """)
        @DisplayName("are refused with exit code 2 before anything is asked of the runtime")
        void refusesTheLine(String line, String named) {
            int code = execute(line.split(" "));

            var text = error();
            assertAll(
                                () -> assertEquals(2, code, text + out),
                                () -> assertTrue(text.startsWith("\u2717 "), text),
                                () -> assertTrue(text.contains(named), text),
                                () -> assertEquals(List.of(), List.copyOf(requests)));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"plan %s --json --changes", "plan %s --json --watch", "status --json --watch",
                            "system --json --watch"})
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
        @ValueSource(strings = {"plan add", "epic add"})
        @DisplayName("copy and move together are refused with exit code 2 and nothing is sent")
        void copyAndMoveExcludeEachOther(String verb) {
            var args = new ArrayList<>(List.of(verb.split(" ")));
            args.addAll(List.of("--copy", "--move", "--no-input"));

            int code = execute(args.toArray(String[]::new));

            assertUsage(code, "--copy and --move exclude each other");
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
                                () -> assertTrue(cleanup != 2, "cleanup " + error()),
                                () -> assertTrue(settings != 2, "plan settings " + error()),
                                () -> assertTrue(defaults != 2, "config plan-defaults " + error()));
        }

        @ParameterizedTest(name = "config {0} --yes --consent scan_harnesses")
        @ValueSource(strings = {"language", "models", "roles", "credentials", "providers", "plan-defaults"})
        @DisplayName("every aspect takes the common options --yes and --consent")
        void aspectsTakeTheCommonOptions(String aspect) {
            int code = execute("config", aspect, "-y", "--consent", "scan_harnesses");

            assertAll(
                                () -> assertFalse(error().contains("is not an option"), error()),
                                () -> assertTrue(code != 2, error()));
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
                            needs --page x              | x ist kein Wert f\u00fcr --page. \u2192 Gib eine ganze Zahl an.
                            status --by                 | --by braucht einen Wert. \u2192 pm-operator status --help zeigt die Form.
                            status --by --json          | --by braucht einen Wert. \u2192 pm-operator status --help zeigt die Form.
                            lesson release              | lesson release braucht --lesson. \u2192 pm-operator lesson release --help zeigt die Form.
                            status --by epci            | epci ist kein Wert f\u00fcr --by. \u2192 Verwende eines von: plan, epic.
                            status --watch --watch      | --watch ist zweimal angegeben. \u2192 pm-operator status --help zeigt, was es nimmt.
                            """)
        @DisplayName("every usage error is a catalogue text, never picocli's English sentence")
        void usageErrorsAreGerman(String line, String expected) {
            int code = executeGerman(line.split(" "));

            var text = error();
            assertAll(
                                () -> assertEquals(2, code, text),
                                () -> assertEquals("\u2717 " + expected, text.strip()),
                                () -> assertFalse(text.contains("Missing required") || text.contains("Invalid value")
                                                    || text.contains("should be specified"), text));
        }
    }
}
